package els.inuz.app.sample;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Readiness contributors shared by the API listener and a separate management listener.
 *
 * <p>A live process alone is insufficient: readiness includes restricted database access, required
 * log persistence and an instance nonce used by the CLI. Health responses do not expose connection
 * details.
 */
@Configuration(proxyBeanMethods = false)
public class FoundationHealth {
    /**
     * Creates a contributor that adds X-Inuz-Instance to the current servlet response and reports
     * identity availability, including on the management listener.
     */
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

    /**
     * Creates the readiness contributor that delegates restricted-role/RLS checks to
     * DatabaseAccessPolicy.
     */
    @Bean
    HealthIndicator dbAccessHealthIndicator(DatabaseAccessPolicy policy) {
        return () -> policy.ready() ? Health.up().build() : Health.down().build();
    }

    /**
     * Creates a contributor that sends an acknowledged log probe. Explicit stderr fallback may
     * report up without claiming a file write; other failures report down.
     */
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
