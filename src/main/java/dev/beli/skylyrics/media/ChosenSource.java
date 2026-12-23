package dev.beli.skylyrics.media;

import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

public final class ChosenSource implements MediaSource {
   private final MediaSource local;
   private final SpotifyWebSource web;
   private final Supplier<String> preferredPlayer;
   @Nullable
   private volatile MediaSource polled;

   public ChosenSource(MediaSource local, SpotifyWebSource web, Supplier<String> preferredPlayer) {
      this.local = local;
      this.web = web;
      this.preferredPlayer = preferredPlayer;
   }

   private MediaSource current() {
      return (MediaSource)("spotify-web".equals(this.preferredPlayer.get()) ? this.web : this.local);
   }

   @Override
   public Snapshot poll() throws Exception {
      MediaSource source = this.current();
      MediaSource last = this.polled;
      this.polled = source;
      if (last == this.local && source != this.local) {
         this.local.standBy();
      }

      return source.poll();
   }

   @Override
   public void playPause() {
      this.current().playPause();
   }

   @Override
   public void next() {
      this.current().next();
   }

   @Override
   public void previous() {
      this.current().previous();
   }

   @Override
   public void seek(long positionMs) {
      this.current().seek(positionMs);
   }

   @Override
   public void standBy() {
      MediaSource source = this.polled;
      if (source != null) {
         source.standBy();
      }
   }

   @Nullable
   @Override
   public Throwable failing() {
      MediaSource source = this.polled;
      return (source != null ? source : this.current()).failing();
   }

   @Override
   public String displayName() {
      return this.current().displayName();
   }

   @Override
   public void close() {
      try {
         this.local.close();
      } finally {
         this.web.close();
      }
   }
}
