package dev.beli.skylyrics.dev;

import java.util.Locale;

final class VideoOption {
   private VideoOption() {
   }

   static VideoOption.Setting parse(String arg) {
      String[] parts = arg.strip().split("\\s+");
      if (parts.length != 2) {
         throw new IllegalArgumentException("option needs a name and a value, like 'option renderDistance 4': '" + arg + "'");
      } else {
         for (VideoOption.Kind kind : VideoOption.Kind.values()) {
            if (kind.word.equals(parts[0])) {
               return kind == VideoOption.Kind.CLOUDS
                  ? new VideoOption.Setting(kind, 0, clouds(parts[1]))
                  : new VideoOption.Setting(kind, chunks(kind, parts[1]), null);
            }
         }

         throw new IllegalArgumentException("unknown option '" + parts[0] + "' (renderDistance, clouds or cloudRange)");
      }
   }

   private static String clouds(String value) {
      String upper = value.toUpperCase(Locale.ROOT);
      if (!upper.equals("OFF") && !upper.equals("FAST") && !upper.equals("FANCY")) {
         throw new IllegalArgumentException("clouds are off, fast or fancy: '" + value + "'");
      } else {
         return upper;
      }
   }

   private static int chunks(VideoOption.Kind kind, String value) {
      int n;
      try {
         n = Integer.parseInt(value);
      } catch (NumberFormatException var4) {
         throw new IllegalArgumentException(kind.word + " needs a whole number of chunks: '" + value + "'", var4);
      }

      if (n >= kind.min && n <= kind.max) {
         return n;
      } else {
         throw new IllegalArgumentException(kind.word + " is " + kind.min + " to " + kind.max + " chunks: " + n);
      }
   }

   static enum Kind {
      RENDER_DISTANCE("renderDistance", 2, 32),
      CLOUDS("clouds", 0, 0),
      CLOUD_RANGE("cloudRange", 2, 128);

      final String word;
      final int min;
      final int max;

      private Kind(String word, int min, int max) {
         this.word = word;
         this.min = min;
         this.max = max;
      }
   }

   static record Setting(VideoOption.Kind kind, int chunks, String clouds) {
   }
}
