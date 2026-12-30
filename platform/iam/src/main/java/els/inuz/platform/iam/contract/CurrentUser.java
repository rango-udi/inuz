package els.inuz.platform.iam.contract;

import els.inuz.platform.core.contract.BusinessException;

import java.util.*;

/** Membership and permissions are loaded from the server, never accepted from a client claim. */
public record CurrentUser(UUID id, String tenantId, Set<String> permissions) {
    public CurrentUser {
        Objects.requireNonNull(id);
        Objects.requireNonNull(tenantId);
        permissions = Set.copyOf(permissions);
    }

    public void require(String permission) {
        if (!permissions.contains(permission)) throw new BusinessException(IamError.DENIED);
    }
}
