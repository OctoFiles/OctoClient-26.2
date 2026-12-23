package dev.beli.skylyrics.dev;

final class SetValue {
   private SetValue() {
   }

   static String string(String raw) {
      return "\"\"".equals(raw) ? "" : raw;
   }
}
