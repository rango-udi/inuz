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

@Service
public class IdentityService implements IdentityAdministration {
    private final IdentityRepository repository;
    private final PasswordPolicy passwords;
    private final TokenService tokens;
    private final IdentityOptions options;
    private final TransactionTemplate tx;
    private final Set<String> permissions;
    private final AuditTrail audit;
    private static final SecureRandom RANDOM = new SecureRandom();

    public record Tokens(String accessToken, String refreshToken, long expiresIn) {}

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

    private static String username(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_.@-]{2,127}"))
            throw new BusinessException(CoreError.INVALID_DATA);
        return value.toLowerCase(Locale.ROOT);
    }

    private void tenant(String tenant) {
        if (tenant == null || !tenant.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,127}"))
            throw new BusinessException(IamError.AUTHENTICATION);
        if (options.tenantMode().equals("single") && !tenant.equals(options.fixedTenant()))
            throw new BusinessException(IamError.DENIED);
    }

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

    public CurrentUser member(UUID user, String tenant) {
        tenant(tenant);
        if (!repository.activeMember(user, tenant)) throw new BusinessException(IamError.DENIED);
        return new CurrentUser(user, tenant, repository.permissions(user, tenant));
    }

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

    private Tokens rotate(CurrentUser user, UUID family, Instant expires) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.addRefresh(hash(raw), family);
        return new Tokens(tokens.issue(user, family), raw, options.accessTtl());
    }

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

    public CurrentUser authenticate(UUID user, String tenant, UUID family) {
        if (!repository.activeFamily(family, user, tenant))
            throw new BusinessException(IamError.TOKEN);
        return member(user, tenant);
    }

    private void audit(String tenant, UUID actor, String operation, UUID resource) {
        audit.append(UUID.randomUUID(), tenant, actor, operation, resource);
    }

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
