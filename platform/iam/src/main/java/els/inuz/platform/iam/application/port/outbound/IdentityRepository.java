package els.inuz.platform.iam.application.port.outbound;

import java.time.Instant;
import java.util.*;

public interface IdentityRepository {
    record Account(UUID id, String passwordHash) {}

    record Family(UUID id, UUID userId, String tenantId, Instant expiresAt, boolean revoked) {}

    Account activeAccount(String username);

    boolean createAccount(UUID id, String username, String passwordHash);

    boolean activeAccount(UUID id);

    void lockBootstrap();

    boolean tenantExists(String tenant);

    void createTenant(String tenant);

    void createRole(String tenant, String role);

    void addPermission(String tenant, String role, String permission);

    void replaceMembership(String tenant, UUID user, String role);

    boolean activeMember(UUID user, String tenant);

    Set<String> permissions(UUID user, String tenant);

    void createFamily(Family family);

    Optional<UUID> refreshFamily(String tokenHash);

    Family lockFamily(UUID id);

    boolean refreshUsed(String tokenHash);

    void addRefresh(String tokenHash, UUID family);

    void markRefreshUsed(String tokenHash);

    void revokeFamily(UUID family);

    boolean activeFamily(UUID family, UUID user, String tenant);
}
