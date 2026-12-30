package els.inuz.platform.iam.contract.identity;

import java.util.UUID;

/**
 * Initial provisioning is called only by the offline operator command using migration credentials.
 */
public interface IdentityAdministration {
    UUID bootstrap(String tenant, String username, String password);
}
