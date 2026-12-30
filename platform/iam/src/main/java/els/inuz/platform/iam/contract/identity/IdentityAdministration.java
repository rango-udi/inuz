package els.inuz.platform.iam.contract.identity;

import java.util.UUID;

/**
 * Offline initial-tenant provisioning, called by the operator CLI with the migration account.
 *
 * <p>After applying the initial migrations and stopping the owned application, run {@code ./inuz
 * iam bootstrap --tenant local --username local-owner --password-file /private/owner-password}. The
 * file is supplied by the operator with private permissions. This operation does not reset an
 * existing account or grant privileges through public registration.
 */
public interface IdentityAdministration {
    /**
     * Creates a new tenant, a new owner account and initial roles in one transaction. An existing
     * tenant or normalized username is a conflict.
     *
     * @param tenant the new verified-format tenant ID; single mode requires the configured fixed ID
     * @param username the new account name, normalized to lower case by the implementation
     * @param password the operator-supplied password; never include it in logs
     * @return the newly created account ID
     * @throws els.inuz.platform.core.contract.error.BusinessException if identifiers, mode,
     *     password or uniqueness preconditions fail
     */
    UUID bootstrap(String tenant, String username, String password);
}
