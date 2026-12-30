package els.inuz.tools.runtime.logging;

import els.inuz.tools.runtime.configuration.Settings;

import java.time.*;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;

/**
 * Per-stream rotation schedule separating local calendar boundaries from elapsed monotonic time.
 *
 * <p>Call expired with both the current wall instant and System.nanoTime. After closing an expired
 * segment, advance to the current period before constructing the next filename. Elapsed modes
 * remain anchored to this run; daily/weekly/monthly use the configured zone, Monday ISO weeks and
 * real local boundaries rather than assuming every calendar day is 24 hours.
 */
public final class LogSchedule {
    /** The validated global/per-package rotation settings. */
    private final Settings settings;

    /** The registered owner selecting overrides, or empty for global policy. */
    private final String stream;

    /** The validated elapsed-hours, elapsed-days or calendar policy name. */
    private final String mode;

    /** The configured IANA zone or explicit UTC offset used for calendar boundaries and names. */
    private final ZoneId zone;

    /** The current period's projected wall-clock start instant. */
    private Instant start;

    /** The wall-clock projection of the next boundary. */
    private Instant next;

    /** The monotonic deadline used only by elapsed modes. */
    private long nextNanos;

    /** The first observed wall instant of this run for elapsed-period filename projection. */
    private Instant anchor;

    /** The matching initial monotonic reading, never a wall-clock epoch value. */
    private long anchorNanos;

    /**
     * Selects the stream policy and initializes its current period without writing files.
     *
     * @param settings the validated log configuration
     * @param stream the registered owner or empty global selection
     * @param now the current wall-clock instant
     * @param nanos the corresponding monotonic nanosecond reading
     */
    public LogSchedule(Settings settings, String stream, Instant now, long nanos) {
        this.settings = settings;
        this.stream = stream;
        mode = settings.log(stream, "ROTATION_MODE");
        zone = settings.logZone(stream);
        advance(now, nanos);
    }

    /**
     * Checks the appropriate clock without changing the schedule.
     *
     * @param now the current wall-clock instant
     * @param nanos the current monotonic reading
     * @return true at or after the selected period's next boundary
     */
    public boolean expired(Instant now, long nanos) {
        return mode.startsWith("elapsed_") ? nanos >= nextNanos : !now.isBefore(next);
    }

    /**
     * Compares a wall instant with the current period's projected start.
     *
     * @param now the wall-clock instant to compare
     * @return true when the instant precedes that start
     */
    public boolean backwards(Instant now) {
        return now.isBefore(start);
    }

    /**
     * Moves the schedule to the period containing the supplied clock readings, retaining the
     * elapsed-run anchor.
     *
     * @param now the observed wall instant
     * @param nanos the matching monotonic reading
     */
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

    /**
     * Selects the day-level directory for the current period.
     *
     * @return the period-start local date as yyyy-MM-dd
     */
    public String date() {
        return start.atZone(zone).toLocalDate().toString();
    }

    /**
     * Builds a day-first prefix and adds the configured hour/day/week/month period marker.
     *
     * @return the prefix before writer run and sequence suffixes; the actual zone/offset is
     *     respected
     */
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

    /**
     * Exposes the next wall-clock boundary projection for inspection.
     *
     * @return the next boundary instant; elapsed expiration itself uses nextNanos
     */
    public Instant next() {
        return next;
    }
}
