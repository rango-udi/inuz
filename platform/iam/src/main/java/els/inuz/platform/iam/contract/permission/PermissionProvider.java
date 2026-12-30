package els.inuz.platform.iam.contract.permission;

import java.util.Set;

/**
 * Declares the stable permissions offered by a selected module, without granting them to accounts.
 *
 * <pre>{@code
 * public Set<String> permissions() {
 *     return Set.of("sample:read", "sample:write");
 * }
 * }</pre>
 *
 * <p>Initial provisioning collects these declarations. Adding a declaration does not modify roles
 * that already exist in the database.
 */
public interface PermissionProvider {
    /**
     * Lists resource:action identifiers that may be assigned to roles.
     *
     * @return the declared permission names, using lower-case letters/digits/hyphens on each side
     *     of one colon
     */
    Set<String> permissions();
}
