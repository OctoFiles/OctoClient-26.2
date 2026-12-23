package dev.beli.skylyrics;

import dev.beli.skylyrics.lyrics.LyricLine;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.media.Track;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

final class SayLine {
   private final KeyPresses presses;

   SayLine(KeyPresses presses) {
      this.presses = presses;
   }

   void tick(int clicks, boolean down, Supplier<Component> phrase, Consumer<Component> narrator) {
      if (this.presses.acts(clicks, down) > 0) {
         narrator.accept(phrase.get());
      }
   }

   static Component phrase(boolean lyricsOn, Track track, Lyrics lyrics, long timeMs) {
      if (!lyricsOn) {
         return Component.translatable("skylyrics.lyrics.off");
      } else if (track.title().isBlank() && track.artist().isBlank()) {
         return Component.translatable("skylyrics.timing.none");
      } else {
         Component song = track.artist().isBlank()
            ? Component.literal(track.title())
            : (track.title().isBlank() ? Component.literal(track.artist()) : Component.translatable("skylyrics.say.song", track.title(), track.artist()));
         LyricLine sung = lyrics.get(lyrics.sungIndexAt(timeMs));
         if (sung != null) {
            return Component.translatable("skylyrics.say.line", sung.text().strip(), song);
         } else {
            LyricLine next = lyrics.nextLineAfter(timeMs);
            return next != null
               ? Component.translatable("skylyrics.say.next", next.text().strip(), song)
               : Component.translatable("skylyrics.say.silent", song);
         }
      }
   }
}
