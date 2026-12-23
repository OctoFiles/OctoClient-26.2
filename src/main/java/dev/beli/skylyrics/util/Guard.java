package dev.beli.skylyrics.util;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Guard {
   public static final long MUTE_NANOS = 5000000000L;
   public static final long COUNT_EVERY_NANOS = 60000000000L;
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final Guard SHARED = new Guard(System::nanoTime, new Guard.Sink() {
      @Override
      public void first(String what, Throwable error) {
         Guard.LOG.error(Guard.firstMessage(what, error));
      }

      @Override
      public void count(String what, int errors) {
         Guard.LOG.error("{} more error(s) in {} in the last minute", errors, what);
      }
   });
   private static volatile Supplier<String> context = () -> "";
   private static final BiConsumer<Runnable, Object> RUN = (body, unused) -> body.run();
   private final LongSupplier clock;
   private final Guard.Sink sink;
   private final Map<String, Guard.State> states = new HashMap<>();

   public static void setContext(Supplier<String> tag) {
      context = tag == null ? () -> "" : tag;
   }

   public static String contextTag() {
      try {
         String tag = context.get();
         return tag == null ? "" : tag;
      } catch (Throwable var1) {
         return "";
      }
   }

   public static String firstMessage(String what, Throwable error) {
      String tag = contextTag();
      return (tag.isEmpty() ? "" : tag + " ")
         + "Error in "
         + what
         + "; its drawing pauses for a few seconds (later ones are only counted)\n"
         + scrubbedTrace(error);
   }

   public static String scrubbedTrace(Throwable error) {
      StringWriter text = new StringWriter();
      error.printStackTrace(new PrintWriter(text));
      return LogText.scrub(text.toString());
   }

   public Guard(LongSupplier clock, Guard.Sink sink) {
      this.clock = clock;
      this.sink = sink;
   }

   public static void run(String what, Runnable body) {
      SHARED.attempt(what, body);
   }

   public static <A, B> void run(String what, BiConsumer<A, B> body, A a, B b) {
      SHARED.attempt(what, body, a, b);
   }

   public static boolean test(String what, BooleanSupplier body) {
      boolean[] result = new boolean[]{false};
      SHARED.attempt(what, () -> result[0] = body.getAsBoolean());
      return result[0];
   }

   public boolean attempt(String what, Runnable body) {
      return this.attempt(what, RUN, body, null);
   }

   public <A, B> boolean attempt(String what, BiConsumer<A, B> body, A a, B b) {
      Guard.State state;
      synchronized (this.states) {
         state = this.states.computeIfAbsent(what, k -> new Guard.State());
         if (state.muted && this.clock.getAsLong() - state.mutedUntil < 0L) {
            return false;
         }

         state.muted = false;
      }

      try {
         body.accept(a, b);
         return true;
      } catch (Throwable var8) {
         if (isFatal(var8)) {
            throw var8;
         } else {
            this.failed(what, state, var8);
            return false;
         }
      }
   }

   public static boolean isFatal(Throwable e) {
      return e instanceof VirtualMachineError && !(e instanceof StackOverflowError);
   }

   private void failed(String what, Guard.State state, Throwable e) {
      long now = this.clock.getAsLong();
      boolean first = false;
      int count = 0;
      synchronized (this.states) {
         state.muted = true;
         state.mutedUntil = now + 5000000000L;
         if (!state.logged) {
            state.logged = true;
            state.lastLog = now;
            first = true;
         } else {
            state.unreported++;
            if (now - state.lastLog >= 60000000000L) {
               count = state.unreported;
               state.unreported = 0;
               state.lastLog = now;
            }
         }
      }

      try {
         if (first) {
            this.sink.first(what, e);
         } else if (count > 0) {
            this.sink.count(what, count);
         }
      } catch (Throwable var11) {
         if (isFatal(var11)) {
            throw var11;
         }
      }
   }

   public interface Sink {
      void first(String var1, Throwable var2);

      void count(String var1, int var2);
   }

   private static final class State {
      long mutedUntil;
      boolean muted;
      boolean logged;
      long lastLog;
      int unreported;
   }
}
