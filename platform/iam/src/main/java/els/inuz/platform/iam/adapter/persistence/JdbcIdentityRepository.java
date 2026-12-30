package els.inuz.platform.iam.adapter.persistence;

import els.inuz.platform.iam.application.port.outbound.IdentityRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

/**
 * Parameterized JDBC implementation of the identity persistence port.
 *
 * <p>Writes and row locks join the transaction created by IdentityService. The global control
 * tables are used to establish identity before business data is accessed under tenant RLS.
 */
@Repository
class JdbcIdentityRepository implements IdentityRepository {
    /**
     * The template for the same DataSource and transaction manager used by IAM and audit writes.
     */
    private final JdbcTemplate jdbc;

    /**
     * Receives transaction-aware JDBC access to the identity tables.
     *
     * @param jdbc the template for the application DataSource
     */
    JdbcIdentityRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** {@inheritDoc} */
    public Account activeAccount(String username) {
        var rows =
                jdbc.query(
                        "select id,password_hash from iam_user where username=? and active",
                        (rs, n) -> new Account(rs.getObject(1, UUID.class), rs.getString(2)),
                        username);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    /** {@inheritDoc} */
    public boolean createAccount(UUID id, String username, String hash) {
        return jdbc.update(
                        "insert into iam_user(id,username,password_hash,active) values (?,?,?,true)"
                                + " on conflict(username) do nothing",
                        id,
                        username,
                        hash)
                == 1;
    }

    /** {@inheritDoc} */
    public boolean activeAccount(UUID id) {
        return !jdbc.queryForList("select id from iam_user where id=? and active", id).isEmpty();
    }

    /** {@inheritDoc} */
    public void lockBootstrap() {
        jdbc.queryForObject("select pg_advisory_xact_lock(18720,1)", Object.class);
    }

    /** {@inheritDoc} */
    public boolean tenantExists(String tenant) {
        return !jdbc.queryForList("select id from iam_tenant where id=?", tenant).isEmpty();
    }

    /** {@inheritDoc} */
    public void createTenant(String tenant) {
        jdbc.update("insert into iam_tenant(id,active) values (?,true)", tenant);
    }

    /** {@inheritDoc} */
    public void createRole(String tenant, String role) {
        jdbc.update("insert into iam_role(tenant_id,name) values (?,?)", tenant, role);
    }

    /** {@inheritDoc} */
    public void addPermission(String tenant, String role, String permission) {
        jdbc.update(
                "insert into iam_role_permission(tenant_id,role_name,permission) values (?,?,?)",
                tenant,
                role,
                permission);
    }

    /** {@inheritDoc} */
    public void replaceMembership(String tenant, UUID user, String role) {
        jdbc.update(
                "insert into iam_membership(tenant_id,user_id,active) values (?,?,true) on"
                        + " conflict(tenant_id,user_id) do update set active=true",
                tenant,
                user);
        jdbc.update("delete from iam_member_role where tenant_id=? and user_id=?", tenant, user);
        jdbc.update(
                "insert into iam_member_role(tenant_id,user_id,role_name) values (?,?,?)",
                tenant,
                user,
                role);
    }

    /** {@inheritDoc} */
    public boolean activeMember(UUID user, String tenant) {
        return !jdbc.queryForList(
                        "select m.user_id from iam_membership m join iam_user u on u.id=m.user_id"
                                + " join iam_tenant t on t.id=m.tenant_id where m.user_id=? and"
                                + " m.tenant_id=? and m.active and u.active and t.active",
                        user,
                        tenant)
                .isEmpty();
    }

    /** {@inheritDoc} */
    public Set<String> permissions(UUID user, String tenant) {
        return new HashSet<>(
                jdbc.queryForList(
                        "select distinct p.permission from iam_member_role r join"
                                + " iam_role_permission p on p.tenant_id=r.tenant_id and"
                                + " p.role_name=r.role_name where r.user_id=? and r.tenant_id=?",
                        String.class,
                        user,
                        tenant));
    }

    /** {@inheritDoc} */
    public void createFamily(Family family) {
        jdbc.update(
                "insert into iam_token_family(id,user_id,tenant_id,expires_at,revoked) values"
                        + " (?,?,?,?,false)",
                family.id(),
                family.userId(),
                family.tenantId(),
                java.sql.Timestamp.from(family.expiresAt()));
    }

    /** {@inheritDoc} */
    public Optional<UUID> refreshFamily(String hash) {
        return jdbc
                .queryForList(
                        "select family_id from iam_refresh_token where token_hash=?",
                        UUID.class,
                        hash)
                .stream()
                .findFirst();
    }

    /** {@inheritDoc} */
    public Family lockFamily(UUID id) {
        return jdbc.queryForObject(
                "select id,user_id,tenant_id,expires_at,revoked from iam_token_family where id=?"
                        + " for update",
                (rs, n) ->
                        new Family(
                                rs.getObject(1, UUID.class),
                                rs.getObject(2, UUID.class),
                                rs.getString(3),
                                rs.getTimestamp(4).toInstant(),
                                rs.getBoolean(5)),
                id);
    }

    /** {@inheritDoc} */
    public boolean refreshUsed(String hash) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "select used from iam_refresh_token where token_hash=?",
                        Boolean.class,
                        hash));
    }

    /** {@inheritDoc} */
    public void addRefresh(String hash, UUID family) {
        jdbc.update(
                "insert into iam_refresh_token(token_hash,family_id,used) values (?,?,false)",
                hash,
                family);
    }

    /** {@inheritDoc} */
    public void markRefreshUsed(String hash) {
        jdbc.update("update iam_refresh_token set used=true where token_hash=?", hash);
    }

    /** {@inheritDoc} */
    public void revokeFamily(UUID family) {
        jdbc.update("update iam_token_family set revoked=true where id=?", family);
    }

    /** {@inheritDoc} */
    public boolean activeFamily(UUID family, UUID user, String tenant) {
        return !jdbc.queryForList(
                        "select id from iam_token_family where id=? and user_id=? and tenant_id=?"
                                + " and not revoked and expires_at>current_timestamp",
                        family,
                        user,
                        tenant)
                .isEmpty();
    }
}
