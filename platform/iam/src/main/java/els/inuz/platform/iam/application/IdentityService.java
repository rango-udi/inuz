package els.inuz.platform.iam.application;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.iam.application.port.outbound.IdentityRepository;
import els.inuz.platform.iam.application.port.outbound.IdentityRepository.Family;
import els.inuz.platform.iam.contract.error.IamError;
import els.inuz.platform.iam.contract.identity.CurrentUser;
import els.inuz.platform.iam.contract.identity.IdentityAdministration;
import els.inuz.platform.iam.contract.permission.PermissionProvider;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;

/**
 * Coordinates identity persistence, password checks, token families and transactional audit writes.
 *
 * <p>Spring supplies the repository, password policy, token encoder and transaction manager. The
 * HTTP adapter calls {@code login("local-owner", submittedPassword, "tenant-a")} with a password
 * taken from the protected request body. A successful login returns access/refresh tokens;
 * subsequent calls must use the newly rotated refresh token, not retry a consumed one. Do not log
 * requests or Tokens records. Registration creates an account only; membership administration
 * requires an authorized tenant owner.
 */
@Service
public class IdentityService implements IdentityAdministration {
    /** The persistence port for accounts, memberships, roles and token-family row locks. */
    private final IdentityRepository repository;

    /** Password hashing and verification policy, including dummy matching for unknown accounts. */
    private final PasswordPolicy passwords;

    /** The access-token signer; permissions are not embedded as authorization evidence. */
    private final TokenService tokens;

    /** Validated token, registration, tenant-mode and password settings. */
    private final IdentityOptions options;

    /** The caller-side transaction boundary shared by identity changes and audit writes. */
    private final TransactionTemplate tx;

    /** Immutable union of module-declared permission names plus member administration. */
    private final Set<String> permissions;

    /** Append-only metadata writer participating in each identity transaction. */
    private final AuditTrail audit;

    /** The JDK secure random source for independent opaque refresh-token values. */
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Credentials returned by login or refresh; never log this record or its generated toString
     * value.
     *
     * @param accessToken the signed bearer credential for subsequent protected HTTP requests
     * @param refreshToken the single-use opaque credential; replace the old value after refresh
     * @param expiresIn the access-token lifetime in seconds, not the refresh-family lifetime
     */
    public record Tokens(String accessToken, String refreshToken, long expiresIn) {}

    /**
     * Wires identity operations and validates the union of declared permission names; it does not
     * provision roles yet.
     *
     * @param repository the identity persistence adapter
     * @param passwords the application password policy
     * @param tokens the configured access-token issuer
     * @param options the validated identity settings
     * @param manager the transaction manager for identity and audit writes
     * @param providers the selected modules' permission declarations
     * @param audit the transaction-bound audit writer
     * @throws IllegalStateException if a declared permission has an invalid resource:action form
     */
    public IdentityService(
            IdentityRepository repository,
            PasswordPolicy passwords,
            TokenService tokens,
            IdentityOptions options,
            PlatformTransactionManager manager,
            List<PermissionProvider> providers,
            AuditTrail audit) {
        this.audit = audit;
        this.repository = repository;
        this.passwords = passwords;
        this.tokens = tokens;
        this.options = options;
        this.tx = new TransactionTemplate(manager);
        Set<String> all = new TreeSet<>(Set.of("iam:manage-members"));
        providers.forEach(p -> all.addAll(p.permissions()));
        if (all.stream().anyMatch(p -> !p.matches("[a-z][a-z0-9-]*:[a-z][a-z0-9-]*")))
            throw new IllegalStateException("Invalid registered permission");
        permissions = Set.copyOf(all);
    }

    /**
     * Requires 3–128 ASCII username characters with an alphanumeric first character, then
     * lowercases using Locale.ROOT. Invalid input is a business validation failure.
     */
    private static String username(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_.@-]{2,127}"))
            throw new BusinessException(CoreError.INVALID_DATA);
        return value.toLowerCase(Locale.ROOT);
    }

    /**
     * Checks the tenant format and fixed-tenant rule; this check alone does not establish
     * membership.
     */
    private void tenant(String tenant) {
        if (tenant == null || !tenant.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,127}"))
            throw new BusinessException(IamError.AUTHENTICATION);
        if (options.tenantMode().equals("single") && !tenant.equals(options.fixedTenant()))
            throw new BusinessException(IamError.DENIED);
    }

    /**
     * Creates an account without a tenant or role and audits the global identity event in the same
     * transaction.
     *
     * @param name the account name to normalize
     * @param password the submitted new password; never log it
     * @return the new account ID
     * @throws BusinessException if registration is disabled, the input/password is invalid, or the
     *     name already exists
     */
    public UUID register(String name, String password) {
        if (!options.registrationEnabled()) throw new BusinessException(IamError.DENIED);
        String normalized = username(name), hash = passwords.encode(password);
        UUID id = UUID.randomUUID();
        // Registration grants neither tenant membership nor an application role.
        return tx.execute(
                status -> {
                    if (!repository.createAccount(id, normalized, hash))
                        throw new BusinessException(CoreError.CONFLICT);
                    audit.append(UUID.randomUUID(), null, id, "iam.identity.registered", id);
                    return id;
                });
    }

    /** {@inheritDoc} */
    public UUID bootstrap(String tenant, String name, String password) {
        tenant(tenant);
        String normalized = username(name), hash = passwords.encode(password);
        return tx.execute(
                status -> {
                    repository.lockBootstrap();
                    if (repository.tenantExists(tenant))
                        throw new BusinessException(CoreError.CONFLICT);
                    UUID id = UUID.randomUUID();
                    if (!repository.createAccount(id, normalized, hash))
                        throw new BusinessException(CoreError.CONFLICT);
                    repository.createTenant(tenant);
                    for (String role : List.of("owner", "viewer")) {
                        repository.createRole(tenant, role);
                        for (String permission : permissions)
                            if (role.equals("owner") || permission.endsWith(":read"))
                                repository.addPermission(tenant, role, permission);
                    }
                    repository.replaceMembership(tenant, id, "owner");
                    audit(tenant, id, "iam.owner.bootstrapped", id);
                    return id;
                });
    }

    /**
     * Replaces a target account's membership role in the actor's tenant, rechecking the actor's
     * current server-side administration permission inside the transaction.
     *
     * @param actor the authenticated actor; the target tenant comes only from this value
     * @param target the active target account ID
     * @param role exactly {@code owner} or {@code viewer}
     * @throws BusinessException if permission, membership, target or role checks fail
     */
    public void grant(CurrentUser actor, UUID target, String role) {
        actor.require("iam:manage-members");
        if (target == null || role == null || !Set.of("owner", "viewer").contains(role))
            throw new BusinessException(CoreError.INVALID_DATA);
        tx.executeWithoutResult(
                status -> {
                    member(actor.id(), actor.tenantId()).require("iam:manage-members");
                    if (!repository.activeAccount(target))
                        throw new BusinessException(CoreError.NOT_AVAILABLE);
                    repository.replaceMembership(actor.tenantId(), target, role);
                    audit(actor.tenantId(), actor.id(), "iam.membership.granted", target);
                });
    }

    /**
     * Reloads active membership and exact role permissions from storage.
     *
     * @param user the account to verify
     * @param tenant the selected tenant to verify
     * @return the current server-authorized identity
     * @throws BusinessException if tenant mode or active membership disallows access
     */
    public CurrentUser member(UUID user, String tenant) {
        tenant(tenant);
        if (!repository.activeMember(user, tenant)) throw new BusinessException(IamError.DENIED);
        return new CurrentUser(user, tenant, repository.permissions(user, tenant));
    }

    /**
     * Verifies the password and membership, then creates and audits a fresh token family.
     *
     * @param name the account name, compared in normalized lower case
     * @param password the submitted secret, kept out of diagnostics
     * @param tenant the organization the user intends to access
     * @return new access and refresh tokens, with access lifetime in seconds
     * @throws BusinessException if credentials, tenant selection or membership are rejected
     */
    public Tokens login(String name, String password, String tenant) {
        tenant(tenant);
        var account = repository.activeAccount(username(name));
        if (!passwords.matches(password, account == null ? null : account.passwordHash()))
            throw new BusinessException(IamError.AUTHENTICATION);
        return tx.execute(
                status -> {
                    CurrentUser user = member(account.id(), tenant);
                    UUID family = UUID.randomUUID();
                    Instant expires = Instant.now().plusSeconds(options.refreshTtl());
                    repository.createFamily(
                            new Family(family, account.id(), tenant, expires, false));
                    audit(tenant, account.id(), "iam.login.succeeded", family);
                    return rotate(user, family, expires);
                });
    }

    /**
     * Generates 32 random bytes, persists only their SHA-256 token hash and returns new
     * access/refresh credentials inside the caller transaction. The expires argument is not read;
     * absolute expiry remains owned by the persisted family.
     */
    private Tokens rotate(CurrentUser user, UUID family, Instant expires) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.addRefresh(hash(raw), family);
        return new Tokens(tokens.issue(user, family), raw, options.accessTtl());
    }

    /**
     * Consumes one refresh token and issues its replacement under the family row lock. Reuse
     * revokes the entire family in a committed transaction even though the response is a failure.
     *
     * @param raw the single opaque refresh token being consumed; never log it
     * @return the replacement tokens; the family's absolute expiry is not extended
     * @throws BusinessException if the token, family or membership is rejected
     */
    public Tokens refresh(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{43}"))
            throw new BusinessException(IamError.REFRESH);
        // The family lock serializes rotation, logout and replay. Replay revocation commits even
        // though the request fails.
        Tokens outcome =
                tx.execute(
                        status -> {
                            var id = repository.refreshFamily(hash(raw));
                            if (id.isEmpty()) return null;
                            var family = repository.lockFamily(id.get());
                            if (family.revoked() || !family.expiresAt().isAfter(Instant.now()))
                                return null;
                            if (repository.refreshUsed(hash(raw))) {
                                repository.revokeFamily(family.id());
                                audit(
                                        family.tenantId(),
                                        family.userId(),
                                        "iam.refresh.replay",
                                        family.id());
                                return null;
                            }
                            CurrentUser user;
                            try {
                                user = member(family.userId(), family.tenantId());
                            } catch (BusinessException ex) {
                                repository.revokeFamily(family.id());
                                return null;
                            }
                            repository.markRefreshUsed(hash(raw));
                            audit(user.tenantId(), user.id(), "iam.refresh.rotated", family.id());
                            return rotate(user, family.id(), family.expiresAt());
                        });
        if (outcome == null) throw new BusinessException(IamError.REFRESH);
        return outcome;
    }

    /**
     * Revokes the family identified by a refresh token and audits the change when needed. Unknown
     * or malformed tokens are ignored without revealing existence.
     *
     * @param raw the refresh token identifying the session family; never log it
     */
    public void logout(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{43}")) return;
        tx.executeWithoutResult(
                status -> {
                    var id = repository.refreshFamily(hash(raw));
                    if (id.isEmpty()) return;
                    var family = repository.lockFamily(id.get());
                    if (!family.revoked()) {
                        repository.revokeFamily(family.id());
                        audit(family.tenantId(), family.userId(), "iam.logout", family.id());
                    }
                });
    }

    /**
     * Verifies that a validated access token's family is still active and reloads
     * membership/permissions. Call only after cryptographic JWT validation.
     *
     * @param user the validated subject claim
     * @param tenant the validated tenant claim
     * @param family the validated session-family claim
     * @return the current authorized account
     * @throws BusinessException if the family or membership is no longer valid
     */
    public CurrentUser authenticate(UUID user, String tenant, UUID family) {
        if (!repository.activeFamily(family, user, tenant))
            throw new BusinessException(IamError.TOKEN);
        return member(user, tenant);
    }

    /**
     * Adds identity-operation metadata with a new audit ID inside the already active identity
     * transaction.
     */
    private void audit(String tenant, UUID actor, String operation, UUID resource) {
        audit.append(UUID.randomUUID(), tenant, actor, operation, resource);
    }

    /**
     * Returns the hexadecimal SHA-256 of an opaque refresh token for storage lookup; raw token
     * values are never stored in the identity tables.
     */
    private static String hash(String raw) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
