package els.inuz.feature.sample.config;

import els.inuz.platform.iam.contract.permission.PermissionProvider;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
final class SamplePermissions implements PermissionProvider {
    public Set<String> permissions() {
        return Set.of("sample:read", "sample:write");
    }
}
