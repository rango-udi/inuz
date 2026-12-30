package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;

import java.time.*;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

/** Calendar periods use local boundaries; elapsed periods use a monotonic clock. */
public final class LogSchedule {
    private final Settings settings;
    private final String stream;
    private final String mode;
    private final ZoneId zone;
    private Instant start;
    private Instant next;
    private long nextNanos;
    private Instant anchor;
    private long anchorNanos;

    public LogSchedule(Settings settings, String stream, Instant now, long nanos) {
        this.settings = settings;
        this.stream = stream;
        mode = settings.log(stream, "ROTATION_MODE");
        zone = settings.logZone(stream);
        advance(now, nanos);
    }

    public boolean expired(Instant now, long nanos) {
        return mode.startsWith("elapsed_") ? nanos >= nextNanos : !now.isBefore(next);
    }

    public boolean backwards(Instant now) {
        return now.isBefore(start);
    }

    public void advance(Instant now, long nanos) {
        ZonedDateTime local = now.atZone(zone);
        switch (mode) {
            case "daily" -> {
                start = local.toLocalDate().atStartOfDay(zone).toInstant();
                next = local.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant();
            }
            case "weekly" -> {
                var day =
                        local.toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                start = day.atStartOfDay(zone).toInstant();
                next = day.plusWeeks(1).atStartOfDay(zone).toInstant();
            }
            case "monthly" -> {
                var day = local.toLocalDate().withDayOfMonth(1);
                start = day.atStartOfDay(zone).toInstant();
                next = day.plusMonths(1).atStartOfDay(zone).toInstant();
            }
            default -> {
                if (anchor == null) {
                    anchor = now;
                    anchorNanos = nanos;
                }
                long hours =
                        mode.equals("elapsed_hours")
                                ? settings.logNumber(stream, "ROTATION_HOURS")
                                : settings.logNumber(stream, "ROTATION_DAYS") * 24;
                long interval = Duration.ofHours(hours).toNanos();
                long period = Math.max(0, (nanos - anchorNanos) / interval);
                start = anchor.plusNanos(Math.multiplyExact(period, interval));
                nextNanos = Math.addExact(anchorNanos, Math.multiplyExact(period + 1, interval));
                next = start.plus(Duration.ofHours(hours));
            }
        }
    }

    public String date() {
        return start.atZone(zone).toLocalDate().toString();
    }

    public String filenamePrefix() {
        var local = start.atZone(zone);
        return switch (mode) {
            case "elapsed_hours" ->
                    date() + "_" + local.format(DateTimeFormatter.ofPattern("HHmmssxx"));
            case "elapsed_days" -> date() + "_days-" + settings.logNumber(stream, "ROTATION_DAYS");
            case "weekly" ->
                    date()
                            + "_week-"
                            + local.format(
                                    DateTimeFormatter.ofPattern("YYYY-'W'ww", java.util.Locale.UK));
            case "monthly" ->
                    date() + "_month-" + local.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            default -> date();
        };
    }

    public Instant next() {
        return next;
    }
}
