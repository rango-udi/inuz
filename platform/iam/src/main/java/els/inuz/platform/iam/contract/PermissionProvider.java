package els.inuz.platform.iam.contract;

import java.util.Set;

/** Permissions supplied by a selected module. Names are stable resource:action identifiers. */
public interface PermissionProvider {
    Set<String> permissions();
}
