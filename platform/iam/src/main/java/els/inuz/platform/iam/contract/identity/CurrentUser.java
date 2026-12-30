package els.inuz.platform.iam.contract.identity;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.error.IamError;

import java.util.*;

/**
 * An authenticated account selected for one tenant with permissions loaded by the server.
 *
 * <pre>{@code
 * CurrentUser example = new CurrentUser(
 *     UUID.fromString("00000000-0000-0000-0000-000000000001"),
 *     "tenant-a", Set.of("sample:read"));
 * example.require("sample:read"); // succeeds
 * // example.require("sample:write") would throw the permission-denied business error
 * }</pre>
 *
 * <p>This synthetic example is not an authentication mechanism. Production callers obtain the value
 * from CurrentUserProvider; do not build it from client-supplied roles.
 *
 * @param id the non-null account identity, not a resource-owner parameter supplied by the client
 * @param tenantId the non-null organization already verified by IAM
 * @param permissions the non-null exact permission names; copied to an immutable set
 */
public record CurrentUser(UUID id, String tenantId, Set<String> permissions) {
    /**
     * Requires non-null components and defensively copies the permission set; tenant syntax is the
     * verifying caller's responsibility.
     *
     * @param id the account identity
     * @param tenantId the verified tenant
     * @param permissions the server-loaded permission names
     * @throws NullPointerException if a component or permission element is null
     */
    public CurrentUser {
        Objects.requireNonNull(id);
        Objects.requireNonNull(tenantId);
        permissions = Set.copyOf(permissions);
    }

    /**
     * Checks an exact permission name without wildcard or role-name expansion.
     *
     * @param permission the registered resource:action name, for example {@code sample:read}
     * @throws BusinessException with the denied code when the permission is absent
     */
    public void require(String permission) {
        if (!permissions.contains(permission)) throw new BusinessException(IamError.DENIED);
    }
}
