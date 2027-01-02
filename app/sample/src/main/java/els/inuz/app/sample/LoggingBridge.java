package els.inuz.app.sample;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;

/**
 * Logback appender forwarding framework messages to the shared local collector.
 *
 * <p>Configure settings before Spring startup. Logger namespace selects the registered owner; the
 * appender forwards formatted text, not raw throwable stacks or entire request bodies. The
 * collector applies redaction before persisting events.
 */
public final class LoggingBridge extends AppenderBase<ILoggingEvent> {
    /** The selected process-wide snapshot, set before framework logging is initialized. */
    private static volatile Settings settings;

    /**
     * The application shutdown callback, initially a no-op until the operational guard is
     * registered.
     */
    private static volatile Runnable failureHandler = () -> {};

    /** Registers the callback used when required file logging fails under stop policy. */
    static void onFailure(Runnable handler) {
        failureHandler = handler;
    }

    /**
     * Selects the settings used by this JVM's appender.
     *
     * @param selected the validated protected snapshot; do not replace it during a running
     *     operation
     */
    public static void configure(Settings selected) {
        settings = selected;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Maps level and owning module into one event. Failure invokes the configured stop callback
     * and emits only a safe logging diagnostic to stderr.
     */
    @Override
    protected void append(ILoggingEvent event) {
        if (settings == null) return;
        String severity =
                event.getLevel().toInt() >= 40000
                        ? "ERROR"
                        : event.getLevel().toInt() >= 30000 ? "WARN" : "INFO";
        String owner = "platform.core";
        for (String candidate :
                java.util.List.of(
                        "platform.tenancy",
                        "platform.iam",
                        "platform.graphql",
                        "platform.settings",
                        "platform.notification",
                        "feature.sample")) {
            if (event.getLoggerName().startsWith("els.inuz." + candidate + ".")) {
                owner = candidate;
                break;
            }
        }
        try {
            LogTransport.send(
                    settings,
                    LogEvent.create("backend", owner, severity, "", event.getFormattedMessage()));
        } catch (RuntimeFailure e) {
            if (settings.get("INUZ_LOG_FAILURE_ACTION").equals("stop")) failureHandler.run();
            System.err.println(
                    "[LOGGING-ERR] " + e.code() + " Backend file logging is unavailable.");
        }
    }
}
