package els.inuz.tools.runtime.process;

import static org.junit.jupiter.api.Assertions.*;

import els.inuz.tools.runtime.error.RuntimeFailure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Checks process exit races and rejects live processes whose ownership cannot be verified. */
class ProcessStateTest {
    /** Unallocated synthetic PID keeps deterministic checks independent of host /proc entries. */
    private static final long PID = Long.MAX_VALUE;

    /** Stable synthetic start instant used to detect a reused PID. */
    private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");

    /** Non-secret invocation identity required by the synthetic state record. */
    private static final String IDENTITY = "-Dinuz.instanceId=verification-fixture";

    /** Returns a state whose identity is independent of the actual test runner process. */
    private ProcessState state() {
        return new ProcessState(PID, START, "fixture", IDENTITY);
    }

    /**
     * Builds a read-only handle whose metadata may disappear as it exits. No test handle can signal
     * a process; unexpected operations fail immediately.
     *
     * @param live mutable observed liveness
     * @param mismatch identity field to invalidate, empty for a match, or delayed-exit for teardown
     * @param exitDuringInfo whether metadata observation also ends the synthetic process
     * @return the controlled handle for this fixture PID
     */
    private ProcessHandle handle(AtomicBoolean live, String mismatch, boolean exitDuringInfo) {
        var observations = new AtomicInteger();
        var info =
                (ProcessHandle.Info)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {ProcessHandle.Info.class},
                                (proxy, method, args) -> {
                                    if (exitDuringInfo
                                            || mismatch.equals("missing")
                                            || mismatch.equals("delayed-exit"))
                                        return Optional.empty();
                                    return switch (method.getName()) {
                                        case "startInstant" ->
                                                Optional.of(
                                                        mismatch.equals("start")
                                                                ? Instant.EPOCH
                                                                : START);
                                        case "arguments" ->
                                                Optional.of(
                                                        new String[] {
                                                            mismatch.equals("arguments")
                                                                    ? "different-invocation"
                                                                    : IDENTITY
                                                        });
                                        case "user" ->
                                                Optional.of(
                                                        mismatch.equals("user")
                                                                ? "different-user"
                                                                : System.getProperty("user.name"));
                                        default -> throw new AssertionError(method.getName());
                                    };
                                });
        return (ProcessHandle)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {ProcessHandle.class},
                        (proxy, method, args) -> {
                            return switch (method.getName()) {
                                case "pid" -> PID;
                                case "isAlive" -> {
                                    if (mismatch.equals("delayed-exit")
                                            && observations.incrementAndGet() >= 3) live.set(false);
                                    yield live.get();
                                }
                                case "info" -> {
                                    if (exitDuringInfo) live.set(false);
                                    yield info;
                                }
                                default -> throw new AssertionError(method.getName());
                            };
                        });
    }

    /** Complete matching metadata is required before returning a live handle. */
    @Test
    void returnsOnlyMatchingLiveInvocation() {
        var selected = handle(new AtomicBoolean(true), "", false);
        assertSame(selected, state().verified(selected).orElseThrow());
    }

    /** A process that ends during metadata observation is stopped, not a foreign live process. */
    @Test
    void exitBetweenLivenessAndMetadataDoesNotProduceOwnershipFailure() {
        assertTrue(state().verified(handle(new AtomicBoolean(true), "", true)).isEmpty());
    }

    /** Metadata may disappear before the kernel exposes the process as stopped. */
    @Test
    void missingMetadataCanPrecedeObservableExit() {
        assertTrue(
                state().verified(handle(new AtomicBoolean(true), "delayed-exit", false)).isEmpty());
    }

    /** Passive observation does not clear interruption or authorize a live process. */
    @Test
    void interruptionIsPreservedWhenIdentityRemainsUnavailable() {
        try {
            Thread.currentThread().interrupt();
            assertEquals(
                    "INUZ-CLI-E0004",
                    assertThrows(
                                    RuntimeFailure.class,
                                    () ->
                                            state().verified(
                                                            handle(
                                                                    new AtomicBoolean(true),
                                                                    "missing",
                                                                    false)))
                            .code());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    /** A stopped process requires no metadata and never yields a signal-capable handle. */
    @Test
    void alreadyStoppedProcessReturnsEmpty() {
        assertTrue(state().verified(handle(new AtomicBoolean(false), "missing", false)).isEmpty());
    }

    /**
     * Missing or mismatched metadata on a still-running process remains a hard refusal.
     *
     * @param mismatch the identity field to invalidate while liveness stays true
     */
    @ParameterizedTest
    @ValueSource(strings = {"start", "arguments", "user", "missing"})
    void rejectsUnverifiedLiveInvocation(String mismatch) {
        var failure =
                assertThrows(
                        RuntimeFailure.class,
                        () -> state().verified(handle(new AtomicBoolean(true), mismatch, false)));
        assertEquals("INUZ-CLI-E0004", failure.code());
    }

    /** An observation for another PID cannot authorize access through this record. */
    @Test
    void rejectsHandleForAnotherPid() {
        var selected = handle(new AtomicBoolean(true), "", false);
        var another = new ProcessState(PID - 1, START, "fixture", IDENTITY);
        assertEquals(
                "INUZ-CLI-E0004",
                assertThrows(RuntimeFailure.class, () -> another.verified(selected)).code());
    }

    /** The public lookup treats an unallocated PID as stopped. */
    @Test
    void absentPidReturnsEmpty() {
        assertTrue(state().verified().isEmpty());
    }

    /**
     * Polls actual owned child processes through graceful exit; cleanup only signals children
     * created by this test and never uses unrelated host PIDs.
     */
    @Test
    void ownedChildrenCanExitWhileVerificationIsPolling() throws Exception {
        for (int i = 0; i < 25; i++) {
            String identity = "-Dinuz.instanceId=" + UUID.randomUUID();
            Process child = new ProcessBuilder("sh", "-c", "read value", identity).start();
            try {
                var selected =
                        new ProcessState(
                                child.pid(),
                                child.info().startInstant().orElseThrow(),
                                "fixture",
                                identity);
                assertTrue(selected.verified().isPresent());
                child.destroy();
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (selected.verified().isPresent()) {
                    assertTrue(System.nanoTime() < deadline, "Owned child did not exit");
                }
            } finally {
                child.destroy();
                assertTrue(child.waitFor(5, TimeUnit.SECONDS));
            }
        }
    }
}
