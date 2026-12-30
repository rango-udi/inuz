package els.inuz.tools.runtime.logging;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.configuration.Settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.*;
import java.time.*;
import java.util.Map;

/**
 * Uses explicit wall and monotonic clocks to check rotation boundaries independently of real time.
 */
class LogScheduleTest {
    /** JUnit-owned directory for synthetic rotation settings. */
    @TempDir Path directory;

    /** Builds a fixture snapshot with only rotation mode and time-zone choices changed. */
    private Settings settings(String mode, String interval, String zone) throws Exception {
        Path template = Path.of(System.getProperty("inuz.test.root"), "inuz.settings.template");
        String text =
                Files.readString(template)
                        .replace("INUZ_LOG_ROTATION_MODE=daily", "INUZ_LOG_ROTATION_MODE=" + mode)
                        .replace(
                                "INUZ_LOG_TIME_ZONE=Asia/Ho_Chi_Minh",
                                "INUZ_LOG_TIME_ZONE=" + zone);
        if (mode.equals("elapsed_hours"))
            text =
                    text.replace(
                            "INUZ_LOG_ROTATION_HOURS=24", "INUZ_LOG_ROTATION_HOURS=" + interval);
        if (mode.equals("elapsed_days"))
            text = text.replace("INUZ_LOG_ROTATION_DAYS=1", "INUZ_LOG_ROTATION_DAYS=" + interval);
        Path file = directory.resolve("inuz.settings");
        Files.writeString(file, text);
        Files.setPosixFilePermissions(
                file, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        return Settings.load(file, template, Map.of());
    }

    /**
     * Advances both clocks and verifies each supported elapsed-hour schedule remains anchored to
     * the initial run.
     *
     * @param hours the supported elapsed-hour interval supplied by the parameterized test
     */
    @ParameterizedTest
    @ValueSource(ints = {4, 8, 12, 16, 20, 24})
    void everyHourIntervalStaysAnchoredToTheRun(int hours) throws Exception {
        Instant start = Instant.parse("2026-12-28T01:00:00Z");
        LogSchedule schedule =
                new LogSchedule(settings("elapsed_hours", "" + hours, "UTC"), "", start, 0);
        assertEquals(start.plus(Duration.ofHours(hours)), schedule.next());
        long late = Duration.ofHours(hours * 2 + 1).toNanos();
        schedule.advance(start.plusNanos(late), late);
        assertEquals(start.plus(Duration.ofHours(hours * 3)), schedule.next());
        assertTrue(schedule.filenamePrefix().startsWith("2026-"));
    }

    /**
     * Checks elapsed-day durations in real hours rather than assuming local calendar days have
     * fixed duration.
     *
     * @param days the supported elapsed-day interval supplied by the parameterized test
     */
    @ParameterizedTest
    @ValueSource(ints = {1, 3, 5, 7})
    void everyElapsedDayIsExactlyTwentyFourHours(int days) throws Exception {
        Instant start = Instant.parse("2026-03-08T05:00:00Z");
        LogSchedule schedule =
                new LogSchedule(
                        settings("elapsed_days", "" + days, "America/New_York"), "", start, 0);
        assertEquals(Duration.ofDays(days), Duration.between(start, schedule.next()));
    }

    /**
     * Verifies calendar day/week/month boundaries against DST, leap-month and ISO-week cases in
     * explicit zones.
     */
    @Test
    void calendarModesUseLocalLeapMonthIsoWeekAndDstBoundaries() throws Exception {
        Instant leap = Instant.parse("2028-02-28T12:00:00Z");
        assertEquals(
                Instant.parse("2028-03-01T00:00:00Z"),
                new LogSchedule(settings("monthly", "", "UTC"), "", leap, 0).next());
        Instant iso = Instant.parse("2026-12-31T12:00:00Z");
        assertEquals(
                Instant.parse("2027-01-04T00:00:00Z"),
                new LogSchedule(settings("weekly", "", "UTC"), "", iso, 0).next());
        Instant autumn = Instant.parse("2026-11-01T04:00:00Z");
        assertEquals(
                Duration.ofHours(25),
                Duration.between(
                        autumn,
                        new LogSchedule(settings("daily", "", "America/New_York"), "", autumn, 0)
                                .next()));
    }
}
