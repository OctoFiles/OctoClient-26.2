package dev.beli.skylyrics.media;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.jspecify.annotations.Nullable;

final class PlayerPicker {
   private PlayerPicker() {
   }

   @Nullable
   static <T> T choose(List<T> players, Function<T, String> id, Function<T, String> player, Predicate<T> playing, String preferred, @Nullable String current) {
      return choose(players, id, player, playing, preferred, current, p -> 0);
   }

   @Nullable
   static <T> T choose(
      List<T> players,
      Function<T, String> id,
      Function<T, String> player,
      Predicate<T> playing,
      String preferred,
      @Nullable String current,
      ToIntFunction<T> rank
   ) {
      if (players.isEmpty()) {
         return null;
      } else {
         preferred = preferred.toLowerCase(Locale.ROOT).trim();
         if (!preferred.isEmpty()) {
            List<T> matching = new ArrayList<>();

            for (T p : players) {
               if (player.apply(p).toLowerCase(Locale.ROOT).contains(preferred)) {
                  matching.add(p);
               }
            }

            if (!matching.isEmpty()) {
               players = matching;
            }
         }

         T bestPlaying = null;
         int bestRank = Integer.MIN_VALUE;

         for (T px : players) {
            if (playing.test(px)) {
               int pRank = rank.applyAsInt(px);
               if (bestPlaying == null || pRank > bestRank) {
                  bestPlaying = px;
                  bestRank = pRank;
               }
            }
         }

         if (bestPlaying != null) {
            for (T pxx : players) {
               if (playing.test(pxx) && id.apply(pxx).equals(current) && rank.applyAsInt(pxx) >= bestRank) {
                  return pxx;
               }
            }

            return bestPlaying;
         } else {
            for (T pxxx : players) {
               if (id.apply(pxxx).equals(current)) {
                  return pxxx;
               }
            }

            return players.getFirst();
         }
      }
   }
}
