package dev.beli.skylyrics.media;

import org.jspecify.annotations.Nullable;

public interface MediaSource extends AutoCloseable {
   Snapshot poll() throws Exception;

   void playPause();

   void next();

   void previous();

   default void seek(long positionMs) {
   }

   @Nullable
   default Throwable failing() {
      return null;
   }

   default void standBy() {
   }

   String displayName();

   @Override
   default void close() {
   }
}
