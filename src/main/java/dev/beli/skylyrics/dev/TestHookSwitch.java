package dev.beli.skylyrics.dev;

import net.fabricmc.loader.api.FabricLoader;

public final class TestHookSwitch {
   private TestHookSwitch() {
   }

   public static boolean enabled() {
      return FabricLoader.getInstance().isDevelopmentEnvironment() || Boolean.getBoolean("skylyrics.testHook");
   }
}
