package els.inuz.platform.notification.config;

import els.inuz.platform.iam.contract.permission.PermissionProvider;

import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Reading one's inbox includes recording its read receipts; it never authorizes sending/editing.
 */
@Component
final class NotificationPermissions implements PermissionProvider {
    /** {@inheritDoc} */
    public Set<String> permissions() {
        return Set.of("notification:read");
    }
}
