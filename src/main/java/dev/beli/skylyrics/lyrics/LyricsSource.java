package dev.beli.skylyrics.lyrics;

import dev.beli.skylyrics.media.Track;
import java.io.IOException;
import java.util.function.BooleanSupplier;

public interface LyricsSource {
   LrclibClient.Result find(Track var1) throws IOException, InterruptedException;

   default LrclibClient.Result find(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      return this.find(track);
   }

   static void stopUnlessWanted(BooleanSupplier wanted) throws InterruptedException {
      if (Thread.currentThread().isInterrupted() || !wanted.getAsBoolean()) {
         throw new InterruptedException("Lyrics lookup stopped");
      }
   }
}
