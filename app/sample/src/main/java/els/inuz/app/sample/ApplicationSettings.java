package els.inuz.app.sample;

import els.inuz.tools.runtime.Settings;

import java.util.*;

final class ApplicationSettings {
    private ApplicationSettings() {}

    static Map<String, Object> properties(Settings s) {
        Map<String, Object> p = new HashMap<>();
        p.put("spring.application.name", s.get("INUZ_PROJECT_NAME"));
        p.put("server.address", s.get("INUZ_APP_BIND_ADDRESS"));
        p.put("server.port", s.integer("INUZ_API_PORT"));
        if (s.bool("INUZ_MANAGEMENT_SEPARATE_PORT")) {
            p.put("management.server.address", s.get("INUZ_APP_BIND_ADDRESS"));
            p.put("management.server.port", s.integer("INUZ_MANAGEMENT_PORT"));
        }
        String host = s.get("INUZ_DB_HOST");
        if (host.contains(":")) host = "[" + host + "]";
        p.put(
                "spring.datasource.url",
                "jdbc:postgresql://"
                        + host
                        + ":"
                        + s.integer("INUZ_DB_PORT")
                        + "/"
                        + s.get("INUZ_DB_NAME"));
        p.put("spring.datasource.username", s.get("INUZ_DB_USER"));
        p.put("spring.datasource.password", s.password("INUZ_DB"));
        p.put("spring.datasource.hikari.maximum-pool-size", s.integer("INUZ_DB_POOL_MAX_SIZE"));
        p.put(
                "spring.datasource.hikari.connection-timeout",
                s.number("INUZ_DB_CONNECT_TIMEOUT_SECONDS") * 1000);
        p.put(
                "spring.datasource.hikari.data-source-properties.connectTimeout",
                s.integer("INUZ_DB_CONNECT_TIMEOUT_SECONDS"));
        p.put("spring.datasource.hikari.data-source-properties.sslmode", s.get("INUZ_DB_SSL_MODE"));
        if (!s.get("INUZ_DB_SSL_ROOT_CERT").isEmpty())
            p.put(
                    "spring.datasource.hikari.data-source-properties.sslrootcert",
                    s.path("INUZ_DB_SSL_ROOT_CERT").toString());
        // No schema is created implicitly. A separate migration operation will own schema changes.
        p.put("spring.flyway.enabled", false);
        p.put("spring.jpa.hibernate.ddl-auto", "none");
        p.put("spring.jpa.open-in-view", false);
        p.put("spring.sql.init.mode", "never");
        p.put("spring.jpa.show-sql", false);
        p.put("management.endpoints.web.exposure.include", "health");
        p.put("management.endpoint.health.show-details", "never");
        p.put("management.endpoint.health.probes.enabled", true);
        p.put(
                "management.endpoint.health.group.readiness.include",
                "readinessState,dbAccess,fileLogging,instanceIdentity");
        p.put("spring.graphql.graphiql.enabled", false);
        p.put("inuz.graphql.max-depth", s.integer("INUZ_GRAPHQL_MAX_DEPTH"));
        p.put("inuz.graphql.max-complexity", s.integer("INUZ_GRAPHQL_MAX_COMPLEXITY"));
        p.put("server.shutdown", "graceful");
        p.put(
                "spring.lifecycle.timeout-per-shutdown-phase",
                s.integer("INUZ_STOP_TIMEOUT_SECONDS") + "s");
        p.put("spring.messages.basename", "messages");
        p.put("spring.messages.fallback-to-system-locale", false);
        return Map.copyOf(p);
    }
}
