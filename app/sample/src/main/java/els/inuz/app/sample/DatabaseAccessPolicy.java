package els.inuz.app.sample;

import els.inuz.tools.runtime.configuration.Settings;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Component
final class DatabaseAccessPolicy {
    private final DataSource source;
    private final Settings settings;

    DatabaseAccessPolicy(DataSource source, Settings settings) {
        this.source = source;
        this.settings = settings;
    }

    boolean ready() {
        String sql =
                """
select r.rolsuper or r.rolbypassrls or pg_has_role(current_user, ?, 'MEMBER')
  or has_schema_privilege(current_user, 'inuz', 'CREATE')
  or exists (
    select 1 from pg_class c join pg_namespace n on n.oid=c.relnamespace
    where n.nspname='inuz' and c.relkind in ('r','p') and (
      pg_has_role(current_user,c.relowner,'MEMBER')
      or has_table_privilege(current_user,c.oid,'TRUNCATE')
      or (c.relname='audit_log' and (has_table_privilege(current_user,c.oid,'UPDATE') or has_table_privilege(current_user,c.oid,'DELETE')))
      or (c.relname not in ('iam_membership','iam_role','iam_role_permission','iam_member_role','iam_token_family')
        and exists (select 1 from pg_attribute a where a.attrelid=c.oid and a.attname='tenant_id' and not a.attisdropped)
        and (not c.relrowsecurity or not c.relforcerowsecurity))
    )
  )
from pg_roles r where r.rolname=current_user
""";
        try (var connection = source.getConnection();
                var statement = connection.prepareStatement(sql)) {
            statement.setString(1, settings.get("INUZ_DB_MIGRATION_USER"));
            statement.setQueryTimeout(settings.integer("INUZ_DB_CONNECT_TIMEOUT_SECONDS"));
            try (var result = statement.executeQuery()) {
                return result.next() && !result.getBoolean(1);
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
