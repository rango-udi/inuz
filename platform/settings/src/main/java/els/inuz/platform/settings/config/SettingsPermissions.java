package els.inuz.platform.settings.config;

import els.inuz.platform.iam.contract.permission.PermissionProvider;

import org.springframework.stereotype.Component;

import java.util.Set;

/** Declares read/write administration permissions; existing roles are not silently modified. */
@Component
final class SettingsPermissions implements PermissionProvider {
    /** {@inheritDoc} */
    public Set<String> permissions() {
        return Set.of("settings:read", "settings:write");
    }
}
