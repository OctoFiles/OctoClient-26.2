package dev.octoclient.perf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import jdk.jfr.Recording;

public final class JfrRecorder {
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);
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

   public static synchronized String start(Path directory, String label) {
      if (recording != null) {
         return "a JFR recording is already running";
      } else {
         try {
            Files.createDirectories(directory);
            Path target = directory.resolve("jfr-" + label + "-" + STAMP.format(LocalDateTime.now()) + ".jfr");
            Recording started = new Recording();
            started.setName("octoclient-" + label);
            started.setDumpOnExit(false);
            enablePeriod(started, "jdk.ExecutionSample", Duration.ofMillis(10L));
            enablePeriod(started, "jdk.NativeMethodSample", Duration.ofMillis(10L));
            enableThrottled(started, "jdk.ObjectAllocationSample", "300/s");
            enablePlain(started, "jdk.ObjectAllocationInNewTLAB");
            enablePlain(started, "jdk.ObjectAllocationOutsideTLAB");
            enablePlain(started, "jdk.GCPhasePause");
            enablePlain(started, "jdk.GCPhasePauseLevel1");
            enablePlain(started, "jdk.GCHeapSummary");
            enablePlain(started, "jdk.YoungGarbageCollection");
            enablePlain(started, "jdk.OldGarbageCollection");
            started.start();
            recording = started;
            file = target;
            return null;
         } catch (Throwable var4) {
            recording = null;
            return "could not start JFR: " + var4;
         }
      }
   }

   public static synchronized Path stop() {
      Recording running = recording;
      recording = null;
      if (running == null) {
         return null;
      } else {
         Path target = file;

         try {
            running.stop();
            if (target != null) {
               running.dump(target);
            }
         } catch (IOException var11) {
            System.err.println("[OctoPerf] could not dump the JFR recording: " + var11);
            target = null;
         } finally {
            try {
               running.close();
            } catch (Throwable var10) {
            }
         }

         return target;
      }
   }

   private static void enablePeriod(Recording target, String event, Duration period) {
      try {
         target.enable(event).withPeriod(period).withStackTrace();
      } catch (Throwable var6) {
         try {
            target.enable(event).withStackTrace();
         } catch (Throwable var5) {
            System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + var5);
         }
      }
   }

   private static void enableThrottled(Recording target, String event, String throttle) {
      try {
         target.enable(event).with("throttle", throttle);
      } catch (Throwable var4) {
         System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + var4);
      }
   }

   private static void enablePlain(Recording target, String event) {
      try {
         target.enable(event);
      } catch (Throwable var3) {
         System.err.println("[OctoPerf] JFR event " + event + " unavailable: " + var3);
      }
   }
}
