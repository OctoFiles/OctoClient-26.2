package dev.octoclient.perf;

import jdk.jfr.Recording;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Thin JFR wrapper for the measurement harness: CPU samples, allocation
 * samples and GC events, written to {@code <game dir>/perf}.
 *
 * <p>Events are enabled one by one and a missing or non-configurable event is
 * skipped instead of failing the recording, so a different JDK cannot break
 * the harness.</p>
 */
public final class JfrRecorder {
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);

    private static Recording recording;
    private static Path file;

    private JfrRecorder() {
    }

    public static synchronized boolean isRunning() {
        return recording != null;
    }

    public static synchronized Path lastFile() {
        return file;
    }

    /**
     * Starts a recording. Returns an error message, or {@code null} on success.
     */
    public static synchronized String start(Path directory, String label) {
        if (recording != null) {
            return "a JFR recording is already running";
        }
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve("jfr-" + label + "-" + STAMP.format(LocalDateTime.now()) + ".jfr");
            Recording started = new Recording();
            started.setName("octoclient-" + label);
            started.setDumpOnExit(false);

            // CPU: 10 ms sampling with stacks (this is what "cpu samples" means in JFR).
            enablePeriod(started, "jdk.ExecutionSample", Duration.ofMillis(10));
            enablePeriod(started, "jdk.NativeMethodSample", Duration.ofMillis(10));
            // Allocations: sampled, throttled, so the buffer is not flooded.
            enableThrottled(started, "jdk.ObjectAllocationSample", "300/s");
            enablePlain(started, "jdk.ObjectAllocationInNewTLAB");
            enablePlain(started, "jdk.ObjectAllocationOutsideTLAB");
            // GC activity and pauses.
            enablePlain(started, "jdk.GCPhasePause");
            enablePlain(started, "jdk.GCPhasePauseLevel1");
            enablePlain(started, "jdk.GCHeapSummary");
            enablePlain(started, "jdk.YoungGarbageCollection");
            enablePlain(started, "jdk.OldGarbageCollection");

            started.start();
            recording = started;
            file = target;
            return null;
        } catch (Throwable t) {
            recording = null;
            return "could not start JFR: " + t;
        }
    }

    /**
     * Stops the running recording and dumps it. Returns the file, or
     * {@code null} when nothing was running.
     */
    public static synchronized Path stop() {
        Recording running = recording;
        recording = null;
        if (running == null) {
            return null;
        }
        Path target = file;
        try {
            running.stop();
            if (target != null) {
                running.dump(target);
            }
        } catch (IOException e) {
            System.err.println("[OctoPerf] could not dump the JFR recording: " + e);
            target = null;
        } finally {
            try {
                running.close();
            } catch (Throwable ignored) {
                // Closing a stopped recording only releases memory.
            }
        }
        return target;
    }

    private static void enablePeriod(Recording target, String event, Duration period) {
        try {
            target.enable(event).withPeriod(period).withStackTrace();
        } catch (Throwable first) {
            try {
                target.enable(event).withStackTrace();
            } catch (Throwable second) {
                System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + second);
            }
        }
    }

    private static void enableThrottled(Recording target, String event, String throttle) {
        try {
            target.enable(event).with("throttle", throttle);
        } catch (Throwable t) {
            System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + t);
        }
    }

    private static void enablePlain(Recording target, String event) {
        try {
            target.enable(event);
        } catch (Throwable t) {
            System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + t);
        }
    }
}
