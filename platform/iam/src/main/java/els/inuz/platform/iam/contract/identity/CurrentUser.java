package els.inuz.platform.iam.contract.identity;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.error.IamError;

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
