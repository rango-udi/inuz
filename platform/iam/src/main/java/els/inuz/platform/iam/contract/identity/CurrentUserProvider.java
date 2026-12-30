package els.inuz.platform.iam.contract.identity;

/**
 * Retrieves the account established by the security adapter for the current operation.
 *
 * <p>Inject this interface into a feature service and call {@code provider.required()} before
 * selecting the tenant or owner for data access. It must not fall back to a caller-supplied
 * account.
 */
public interface CurrentUserProvider {
    /**
     * Requires the security adapter to have established a CurrentUser.
     *
     * @return the current authenticated account and its verified tenant/permissions
     * @throws els.inuz.platform.core.contract.error.BusinessException when no supported
     *     authenticated principal exists
     */
    CurrentUser required();
}
