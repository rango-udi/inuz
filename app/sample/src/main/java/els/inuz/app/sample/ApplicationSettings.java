package els.inuz.app.sample;

import els.inuz.tools.runtime.configuration.Settings;

import java.util.*;

/**
 * Maps one validated settings snapshot into the Spring properties consumed by the sample
 * application.
 *
 * <p>Values containing passwords are returned for framework configuration only, never for display.
 * The mapping disables implicit schema writes and loads module message/scalar settings explicitly.
 */
final class ApplicationSettings {
    /** Prevents construction of this static settings-to-framework mapper. */
    private ApplicationSettings() {}

    /**
     * Builds an immutable property map without connecting to the database. Reading configured
     * password files may still perform filesystem I/O.
     *
     * @param s the validated selected settings snapshot
     * @return framework properties, including secret values; do not log this map
     */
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
        p.put("spring.datasource.hikari.data-source-properties.currentSchema", "inuz");
        if (!s.get("INUZ_DB_SSL_ROOT_CERT").isEmpty())
            p.put(
                    "spring.datasource.hikari.data-source-properties.sslrootcert",
                    s.path("INUZ_DB_SSL_ROOT_CERT").toString());
        // The explicit offline migration operation owns schema changes.
        p.put("spring.flyway.enabled", false);
        p.put("spring.jpa.hibernate.ddl-auto", "validate");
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
        p.put("spring.graphql.schema.locations", "classpath*:graphql/**/");
        p.put("spring.modulith.events.completion-mode", "UPDATE");
        p.put("spring.modulith.events.republish-outstanding-events-on-restart", true);
        p.put("spring.modulith.events.jdbc.schema-initialization.enabled", false);
        p.put("inuz.graphql.max-page-size", s.integer("INUZ_GRAPHQL_MAX_PAGE_SIZE"));
        p.put("inuz.graphql.timeout-seconds", s.integer("INUZ_GRAPHQL_TIMEOUT_SECONDS"));
        p.put("inuz.graphql.max-query-bytes", s.integer("INUZ_GRAPHQL_MAX_QUERY_BYTES"));
        p.put(
                "inuz.tenancy.transaction-timeout-seconds",
                s.integer("INUZ_GRAPHQL_TIMEOUT_SECONDS"));
        p.put("inuz.tenancy.mode", s.get("INUZ_TENANCY_MODE"));
        p.put("inuz.tenancy.fixed-id", s.get("INUZ_FIXED_TENANT_ID"));
        p.put("inuz.iam.issuer", s.get("INUZ_JWT_ISSUER"));
        p.put("inuz.iam.audience", s.get("INUZ_JWT_AUDIENCE"));
        p.put("inuz.iam.key-id", s.get("INUZ_JWT_KEY_ID"));
        p.put("inuz.iam.private-key", s.path("INUZ_JWT_PRIVATE_KEY_FILE").toString());
        p.put("inuz.iam.public-key", s.path("INUZ_JWT_PUBLIC_KEY_FILE").toString());
        p.put("inuz.iam.access-ttl", s.number("INUZ_ACCESS_TOKEN_TTL_SECONDS"));
        p.put("inuz.iam.refresh-ttl", s.number("INUZ_REFRESH_TOKEN_TTL_SECONDS"));
        p.put("inuz.iam.password-min", s.integer("INUZ_PASSWORD_MIN_LENGTH"));
        p.put("inuz.iam.password-max", s.integer("INUZ_PASSWORD_MAX_LENGTH"));
        p.put("inuz.iam.bcrypt-strength", s.integer("INUZ_BCRYPT_STRENGTH"));
        p.put("inuz.iam.registration-enabled", s.bool("INUZ_IAM_REGISTRATION_ENABLED"));
        p.put("inuz.iam.login-requests", s.number("INUZ_LOGIN_RATE_LIMIT_REQUESTS"));
        p.put("inuz.iam.login-window", s.number("INUZ_LOGIN_RATE_LIMIT_WINDOW_SECONDS"));
        p.put("inuz.iam.api-requests", s.number("INUZ_API_RATE_LIMIT_REQUESTS"));
        p.put("inuz.iam.api-window", s.number("INUZ_API_RATE_LIMIT_WINDOW_SECONDS"));
        p.put("inuz.graphql.max-depth", s.integer("INUZ_GRAPHQL_MAX_DEPTH"));
        p.put("inuz.graphql.max-complexity", s.integer("INUZ_GRAPHQL_MAX_COMPLEXITY"));
        p.put("server.shutdown", "graceful");
        p.put(
                "spring.lifecycle.timeout-per-shutdown-phase",
                s.integer("INUZ_STOP_TIMEOUT_SECONDS") + "s");
        p.put(
                "spring.messages.basename",
                "inuz.core.messages,inuz.iam.messages,inuz.tenancy.messages,inuz.graphql.messages,inuz.settings.messages,inuz.notification.messages,inuz.sample.messages");
        p.put("spring.messages.fallback-to-system-locale", false);
        return Map.copyOf(p);
    }
}
