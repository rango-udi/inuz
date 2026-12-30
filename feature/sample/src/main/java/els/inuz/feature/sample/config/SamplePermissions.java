package els.inuz.feature.sample.config;

import els.inuz.platform.iam.contract.permission.PermissionProvider;

import org.springframework.stereotype.Component;

import java.util.Set;

/** Declares sample read/write capability names collected during initial tenant provisioning. */
@Component
final class SamplePermissions implements PermissionProvider {
    /** {@inheritDoc} */
    public Set<String> permissions() {
        return Set.of("sample:read", "sample:write");
    }
}
