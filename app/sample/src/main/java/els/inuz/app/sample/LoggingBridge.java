package els.inuz.app.sample;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;

import els.inuz.tools.runtime.configuration.Settings;
import els.inuz.tools.runtime.error.RuntimeFailure;
import els.inuz.tools.runtime.logging.LogEvent;
import els.inuz.tools.runtime.logging.LogTransport;

/** Logback sends safe framework events through the same writer as the CLI. */
public final class LoggingBridge extends AppenderBase<ILoggingEvent> {
    private static volatile Settings settings;
    private static volatile Runnable failureHandler = () -> {};

    static void onFailure(Runnable handler) {
        failureHandler = handler;
    }

    public static void configure(Settings selected) {
        settings = selected;
    }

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
                        "platform.tenancy", "platform.iam", "platform.graphql", "feature.sample")) {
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
