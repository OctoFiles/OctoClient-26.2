package dev.beli.skylyrics.lyrics;

import dev.beli.skylyrics.media.Track;
import java.io.IOException;
import java.nio.channels.ClosedByInterruptException;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

public final class FallbackSource implements LyricsSource {
   static final long SKIP_MAIN_MS = 120000L;
   private final LyricsSource main;
   private final LyricsSource backup;
   private final LongSupplier clockMs;
   private volatile long skipMainUntil;
   private volatile boolean skipping;

   public FallbackSource(LyricsSource main, LyricsSource backup) {
      this(main, backup, () -> System.nanoTime() / 1000000L);
   }

   FallbackSource(LyricsSource main, LyricsSource backup, LongSupplier clockMs) {
      this.main = main;
      this.backup = backup;
      this.clockMs = clockMs;
   }

   @Override
   public LrclibClient.Result find(Track track) throws IOException, InterruptedException {
      return this.find(track, () -> true);
   }

   @Override
   public LrclibClient.Result find(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      if (this.skipping && this.clockMs.getAsLong() - this.skipMainUntil < 0L) {
         return this.whileSkipping(track, wanted);
      } else {
         LrclibClient.Result result;
         try {
            result = ask(this.main, track, wanted);
         } catch (RuntimeException | IOException var6) {
            cancelledOrThrow(var6);
            if (saysSiteIsDown(var6)) {
               this.startSkip();
            }

            return this.fromBackup(track, var6 instanceof IOException io ? io : new IOException(var6), wanted);
         }

         return this.withBackup(track, result, wanted);
      }
   }

   public LrclibClient.Result findBackup(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      return ask(this.backup, track, wanted);
   }

   private static LrclibClient.Result ask(LyricsSource site, Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      if (!Thread.currentThread().isInterrupted() && wanted.getAsBoolean()) {
         return site.find(track, wanted);
      } else {
         throw new InterruptedException("Lyrics lookup stopped");
      }
   }

   private void startSkip() {
      this.skipMainUntil = this.clockMs.getAsLong() + 120000L;
      this.skipping = true;
   }

   private LrclibClient.Result whileSkipping(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      Exception backupFailure = null;

      try {
         LrclibClient.Result result = ask(this.backup, track, wanted);
         if (result.found()) {
            return result.asStopgap();
         }
      } catch (RuntimeException | IOException var8) {
         cancelledOrThrow(var8);
         backupFailure = var8;
      }

      LrclibClient.Result result;
      try {
         result = ask(this.main, track, wanted);
      } catch (RuntimeException | IOException var9) {
         cancelledOrThrow(var9);
         if (saysSiteIsDown(var9)) {
            this.startSkip();
         }

         IOException failure = var9 instanceof IOException io ? io : new IOException(var9);
         if (backupFailure != null) {
            failure.addSuppressed(backupFailure);
         }

         throw failure;
      }

      boolean backupFailed = backupFailure != null;
      this.skipping = false;
      return backupFailed && !result.found() ? result.asStopgap() : result;
   }

   private LrclibClient.Result withBackup(Track track, LrclibClient.Result result, BooleanSupplier wanted) throws InterruptedException {
      boolean plainOnly = result.found() && !result.hasTimedLines() && !result.instrumental();
      if (result.found() && !plainOnly) {
         return result;
      } else {
         try {
            LrclibClient.Result other = ask(this.backup, track, wanted);
            if (plainOnly) {
               return other.hasTimedLines() ? other.asFromBackup() : result;
            } else {
               return other.found() ? other.asFromBackup() : other;
            }
         } catch (RuntimeException | IOException var6) {
            cancelledOrThrow(var6);
            return plainOnly ? result : result.asStopgap();
         }
      }
   }

   static boolean saysSiteIsDown(Exception failure) {
      return !(failure instanceof LrclibClient.StatusException s)
         ? failure instanceof IOException
         : s.status() >= 500 || s.status() == 429 || s.status() == 408;
   }

   private LrclibClient.Result fromBackup(Track track, IOException mainDown, BooleanSupplier wanted) throws IOException, InterruptedException {
      try {
         LrclibClient.Result result = ask(this.backup, track, wanted);
         if (result.found()) {
            return result.asStopgap();
         }
      } catch (RuntimeException | IOException var5) {
         cancelledOrThrow(var5);
         mainDown.addSuppressed(var5);
      }

      throw mainDown;
   }

   private static void cancelledOrThrow(Exception failure) throws InterruptedException {
      boolean cancelled = Thread.currentThread().isInterrupted();

      for (Throwable t = failure; t != null && !cancelled; t = t.getCause() == t ? null : t.getCause()) {
         cancelled = t instanceof InterruptedException || t instanceof ClosedByInterruptException;
      }

      if (cancelled) {
         Thread.currentThread().interrupt();
         throw new InterruptedException("Lyrics lookup cancelled");
      }
   }
}
