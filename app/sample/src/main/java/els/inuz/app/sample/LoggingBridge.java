package els.inuz.app.sample;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;

import els.inuz.tools.runtime.*;

/** Logback sends safe framework events through the same writer as the CLI. */
public final class LoggingBridge extends AppenderBase<ILoggingEvent> {
    private static volatile Settings settings;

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
        String owner =
                event.getLoggerName().startsWith("els.inuz.platform.graphql")
                        ? "platform.graphql"
                        : "platform.core";
        try {
            LogTransport.send(
                    settings,
                    LogEvent.create("backend", owner, severity, "", event.getFormattedMessage()));
        } catch (RuntimeFailure e) {
            System.err.println(
                    "[LOGGING-ERR] " + e.code() + " Backend file logging is unavailable.");
        }
    }
}
