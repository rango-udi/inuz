package els.inuz.app.sample;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.operation.OperationalGuard;
import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;

import org.springframework.boot.availability.*;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks required logging and restricted database protections before protected HTTP work.
 *
 * <p>Under stop policy, logging failure transitions readiness once and closes the context on a
 * virtual thread. Database-policy failure rejects new work but can recover after
 * privileges/policies are fixed.
 */
@Component
final class PlatformOperationalGuard implements OperationalGuard {
    /** The selected logging failure policy and collector settings. */
    private final Settings settings;

    /** The same restricted-role/RLS policy used by readiness. */
    private final DatabaseAccessPolicy database;

    /** The application context closed on required-logging failure. */
    private final ConfigurableApplicationContext context;

    /**
     * Atomic one-way guard preventing duplicate shutdown tasks and accepting work while stopping.
     */
    private final AtomicBoolean stopping = new AtomicBoolean();

    /** Wires dependency checks and registers its required-logging failure callback with Logback. */
    PlatformOperationalGuard(
            Settings settings,
            ConfigurableApplicationContext context,
            DatabaseAccessPolicy database) {
        this.settings = settings;
        this.database = database;
        this.context = context;
        LoggingBridge.onFailure(this::unavailable);
    }

    /**
     * Under stop policy, publishes refusing-traffic once and closes the context asynchronously;
     * stderr policy does not request shutdown.
     */
    private void unavailable() {
        if (!settings.get("INUZ_LOG_FAILURE_ACTION").equals("stop")) return;
        if (stopping.compareAndSet(false, true)) {
            AvailabilityChangeEvent.publish(context, ReadinessState.REFUSING_TRAFFIC);
            Thread.startVirtualThread(context::close);
        }
    }

    /** {@inheritDoc} */
    public void check() {
        if (stopping.get()) throw new BusinessException(() -> "INUZ-LOGGING-E0006");
        try {
            boolean persisted =
                    LogTransport.send(
                            settings,
                            LogEvent.create(
                                    "backend",
                                    "platform.core",
                                    "INFO",
                                    "",
                                    "Required file logging check before request."));
            if (!persisted && settings.get("INUZ_LOG_FAILURE_ACTION").equals("stop"))
                throw new RuntimeFailure("INUZ-LOGGING-E0006", 3, "");
        } catch (RuntimeFailure failure) {
            unavailable();
            throw new BusinessException(failure::code);
        }
        if (!database.ready()) throw new BusinessException(() -> "INUZ-TENANCY-E0006");
    }
}
