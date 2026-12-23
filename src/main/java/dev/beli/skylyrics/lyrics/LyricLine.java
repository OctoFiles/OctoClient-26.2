package dev.beli.skylyrics.lyrics;

public record LyricLine(long timeMs, String text, String romaji) {
   public LyricLine(long timeMs, String text) {
      this(timeMs, text, "");
   }

   public String latin() {
      if (!this.romaji.isEmpty()) {
         return this.romaji;
      } else {
         return HangulRomanizer.hasHangul(this.text) ? HangulRomanizer.romanize(this.text) : "";
      }
   }

   public boolean isBreak() {
      return this.text.isBlank();
   }
}
