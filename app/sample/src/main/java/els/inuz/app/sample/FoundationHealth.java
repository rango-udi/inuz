package els.inuz.app.sample;

import els.inuz.tools.runtime.*;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class FoundationHealth {
    @Bean
    HealthIndicator instanceIdentityHealthIndicator() {
        return () -> {
            // Health indicators run inside either MVC listener, including a separate management
            // context.
            var request =
                    org.springframework.web.context.request.RequestContextHolder
                            .getRequestAttributes();
            if (request
                            instanceof
                            org.springframework.web.context.request.ServletRequestAttributes servlet
                    && servlet.getResponse() != null) {
                servlet.getResponse()
                        .setHeader(
                                "X-Inuz-Instance",
                                System.getProperty("inuz.instanceId", "unmanaged"));
            }
            return Health.up().build();
        };
    }

    @Bean
    HealthIndicator dbAccessHealthIndicator(DataSource source, Settings settings) {
        return () -> {
            try (var connection = source.getConnection();
                    var statement =
                            connection.prepareStatement(
                                    "select r.rolsuper, r.rolbypassrls, pg_has_role(current_user,"
                                        + " ?, 'MEMBER'), exists (select 1 from pg_tables where"
                                        + " schemaname not like 'pg_%' and schemaname <>"
                                        + " 'information_schema' and tableowner=current_user) from"
                                        + " pg_roles r where r.rolname=current_user")) {
                statement.setString(1, settings.get("INUZ_DB_MIGRATION_USER"));
                statement.setQueryTimeout(settings.integer("INUZ_DB_CONNECT_TIMEOUT_SECONDS"));
                try (var result = statement.executeQuery()) {
                    if (!result.next()
                            || result.getBoolean(1)
                            || result.getBoolean(2)
                            || result.getBoolean(3)
                            || result.getBoolean(4)) return Health.down().build();
                }
                return Health.up().build();
            } catch (Exception e) {
                return Health.down().build();
            }
        };
    }

    @Bean
    HealthIndicator fileLoggingHealthIndicator(Settings settings) {
        return () -> {
            try {
                boolean persisted =
                        LogTransport.send(
                                settings,
                                LogEvent.create(
                                        "backend",
                                        "platform.core",
                                        "INFO",
                                        "",
                                        "Readiness log persistence check."));
                return persisted || settings.get("INUZ_LOG_FAILURE_ACTION").equals("stderr")
                        ? Health.up().build()
                        : Health.down().build();
            } catch (RuntimeFailure e) {
                return Health.down().build();
            }
        };
    }
}
