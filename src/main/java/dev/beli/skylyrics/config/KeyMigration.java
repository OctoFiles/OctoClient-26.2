package dev.beli.skylyrics.config;

public final class KeyMigration {
   static final String UNBOUND = "key.keyboard.unknown";

   private KeyMigration() {
   }

   public static boolean due(boolean alreadyMigrated) {
      return !alreadyMigrated;
   }

   public static boolean shouldMove(boolean alreadyMigrated, String ourKey, String defaultKey, String shaderToggleKey) {
      return due(alreadyMigrated) && !ourKey.equals("key.keyboard.unknown") && ourKey.equals(shaderToggleKey) && !ourKey.equals(defaultKey);
   }
}
