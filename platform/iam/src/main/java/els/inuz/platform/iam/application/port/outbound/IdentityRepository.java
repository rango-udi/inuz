package els.inuz.platform.iam.application.port.outbound;

import java.time.Instant;
import java.util.*;

/**
 * Persistence port for global identity control tables, before business RLS scope is selected.
 *
 * <p>All writes and lock operations run in the identity service's transaction. Single read
 * operations may be used before that boundary to locate a login account. Returned password hashes
 * and token data must not enter request logs. Adapters must not open an unrelated transaction for
 * an individual call.
 */
public interface IdentityRepository {
    /**
     * Internal authentication lookup result; do not log the record or its generated toString value.
     *
     * @param id the active account identity
     * @param passwordHash the stored delegating-encoder hash, never a plaintext password
     */
    record Account(UUID id, String passwordHash) {}

    /**
     * Stored session-family state used under the caller's transaction and row lock when rotating or
     * revoking.
     *
     * @param id the stable family ID placed in access-token sid claims
     * @param userId the account owning the family
     * @param tenantId the selected organization of this login session
     * @param expiresAt the absolute refresh-family expiry instant; rotation does not extend it
     * @param revoked whether the family can no longer authenticate requests
     */
    record Family(UUID id, UUID userId, String tenantId, Instant expiresAt, boolean revoked) {}

    /**
     * Looks up an enabled account by its normalized username.
     *
     * @param username the lower-case account name
     * @return the identity and password hash, or null when the account is absent/disabled
     */
    Account activeAccount(String username);

    /**
     * Attempts a new account insert without overwriting an existing normalized username.
     *
     * @param id the new account ID
     * @param username the normalized unique username
     * @param passwordHash the encoder-produced hash, never plaintext
     * @return true if inserted, false on username conflict
     */
    boolean createAccount(UUID id, String username, String passwordHash);

    /**
     * Checks whether the referenced account is enabled.
     *
     * @param id the account identity
     * @return true only for an existing active account
     */
    boolean activeAccount(UUID id);

    /**
     * Takes the transaction-scoped provisioning lock so concurrent initial-tenant commands
     * serialize. The caller must already be in a transaction.
     */
    void lockBootstrap();

    /**
     * Checks whether provisioning would collide with an existing tenant, including disabled
     * tenants.
     *
     * @param tenant the tenant identifier
     * @return true when a tenant row already exists
     */
    boolean tenantExists(String tenant);

    /**
     * Inserts a new active tenant inside initial provisioning.
     *
     * @param tenant the validated new tenant ID
     */
    void createTenant(String tenant);

    /**
     * Creates one tenant-local role without altering an existing role.
     *
     * @param tenant the tenant being provisioned
     * @param role the new role name
     */
    void createRole(String tenant, String role);

    /**
     * Adds an exact declared permission to the tenant-local role during provisioning.
     *
     * @param tenant the role's tenant
     * @param role the role name
     * @param permission the registered resource:action name
     */
    void addPermission(String tenant, String role, String permission);

    /**
     * Enables the membership and replaces its role assignments with one selected role. All
     * statements must share the caller's transaction.
     *
     * @param tenant the administrator's verified tenant
     * @param user the active target account
     * @param role the existing tenant-local role name
     */
    void replaceMembership(String tenant, UUID user, String role);

    /**
     * Checks active account, tenant and membership in one lookup.
     *
     * @param user the account identity
     * @param tenant the selected tenant
     * @return true only when all three are active
     */
    boolean activeMember(UUID user, String tenant);

    /**
     * Loads distinct exact permission strings from the member's assigned tenant roles.
     *
     * @param user the member account
     * @param tenant the selected tenant
     * @return the permission set, which may be empty; the caller separately checks active
     *     membership
     */
    Set<String> permissions(UUID user, String tenant);

    /**
     * Persists a newly authenticated session family.
     *
     * @param family the new family with its account, tenant and absolute expiry
     */
    void createFamily(Family family);

    /**
     * Finds the family associated with a stored token hash.
     *
     * @param tokenHash the hexadecimal SHA-256 of the supplied opaque token
     * @return the family ID, or an empty optional for an unknown hash
     */
    Optional<UUID> refreshFamily(String tokenHash);

    /**
     * Selects an existing family with a row lock held until the surrounding transaction ends.
     *
     * @param id the known family ID
     * @return the locked family state; absence is a storage failure
     */
    Family lockFamily(UUID id);

    /**
     * Checks consumption status for a token hash already known to exist. Call while holding its
     * family lock.
     *
     * @param tokenHash the stored token hash
     * @return true if the token was consumed; unknown hashes are not a false result
     */
    boolean refreshUsed(String tokenHash);

    /**
     * Stores a new unused refresh-token hash for the family.
     *
     * @param tokenHash the new token's hexadecimal SHA-256, not the raw token
     * @param family the family whose lock or creation is owned by the transaction
     */
    void addRefresh(String tokenHash, UUID family);

    /**
     * Marks the known refresh token consumed while its family is locked.
     *
     * @param tokenHash the token hash whose single use is being committed
     */
    void markRefreshUsed(String tokenHash);

    /**
     * Marks a family revoked so its access and refresh tokens fail subsequent checks.
     *
     * @param family the family identity to revoke
     */
    void revokeFamily(UUID family);

    /**
     * Checks family ownership, tenant, expiry and revocation without granting membership itself.
     *
     * @param family the validated JWT family claim
     * @param user the validated JWT subject
     * @param tenant the validated JWT tenant
     * @return true only for the matching unexpired, unrevoked family
     */
    boolean activeFamily(UUID family, UUID user, String tenant);
}
