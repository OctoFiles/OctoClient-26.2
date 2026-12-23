package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.util.BorderlessWindow;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public class BorderlessFullscreen extends Module {
   private static final String[][] COMPETING_MODS = new String[][]{
      {"cwb", "Cubes Without Borders"},
      {"fullscreenfix", "Better-Fullscreen"},
      {"borderless-mining", "Borderless Mining"},
      {"fullscreenwindowed", "Fullscreen Windowed Mode"},
      {"sk1er_fullscreen", "Windowed Fullscreen"}
   };
   private static BorderlessFullscreen instance;
   private final String competingModName = findCompetingMod();

   public BorderlessFullscreen() {
      super("Borderless Fullscreen", "Fullscreen without exclusive mode, so the window mode never changes", 'F');
      instance = this;
   }

   private static String findCompetingMod() {
      for (String[] entry : COMPETING_MODS) {
         try {
            if (FabricLoader.getInstance().isModLoaded(entry[0])) {
               return entry[1];
            }
         } catch (Throwable var5) {
         }
      }

      return null;
   }

   private static void reapply() {
      if (!isCompetingModLoaded()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null) {
            minecraft.execute(() -> {
               if (minecraft.getWindow() instanceof BorderlessWindow borderless) {
                  borderless.octoclient$reapplyFullscreenMode();
               }
            });
         }
      }
   }

   @Override
   protected void onEnable() {
      reapply();
   }

   @Override
   protected void onDisable() {
      reapply();
   }

   public static boolean isActive() {
      return instance != null && instance.isEnabled() && !isCompetingModLoaded();
   }

   public static boolean isCompetingModLoaded() {
      return instance != null && instance.competingModName != null;
   }

   @Override
   public String statusLine() {
      return this.competingModName != null ? "Handled by " + this.competingModName : super.statusLine();
   }
}
