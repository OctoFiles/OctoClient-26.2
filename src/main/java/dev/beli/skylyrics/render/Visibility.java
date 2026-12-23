package dev.beli.skylyrics.render;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.gui.SkyLyricsScreen;
import java.util.function.IntSupplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.jspecify.annotations.Nullable;

public final class Visibility {
   static final int HIDE_AT = 6;
   static final int SHOW_AT = 9;
   private static final long CHECK_NS = 250000000L;
   private static long checkedAt;
   private static boolean underground;
   private static final int SURFACE_SEARCH = 64;

   private Visibility() {
   }

   static void forget() {
      checkedAt = System.nanoTime() - 250000000L;
      underground = false;
   }

   static boolean inMenu(@Nullable Screen screen) {
      return screen != null
         && !(screen instanceof SkyLyricsScreen)
         && !(screen instanceof DeathScreen)
         && (!(screen instanceof PauseScreen pause) || pause.showsPauseMenu());
   }

   static boolean hiddenByChoice(SkyLyricsConfig cfg, @Nullable Screen screen, boolean musicPlaying) {
      return cfg.hideInMenus && inMenu(screen) || cfg.hideWhenPaused && !musicPlaying;
   }

   static boolean hiddenByChoice(Minecraft mc, SkyLyricsConfig cfg, boolean musicPlaying) {
      return hiddenByChoice(cfg, mc.gui.screen(), musicPlaying);
   }

   public static boolean hidden(Minecraft mc, SkyLyricsConfig cfg) {
      ClientLevel level = mc.level;
      if (level == null) {
         return false;
      } else if ((!cfg.hideInMultiplayer || mc.hasSingleplayerServer())
         && (!cfg.hideInNether || !nether(level.dimension(), level.dimensionTypeRegistration()))
         && (!cfg.hideInEnd || !end(level.dimension(), level.dimensionTypeRegistration()))) {
         Camera camera = mc.gameRenderer.mainCamera();
         return cfg.hideUnderwater && camera.getFluidInCamera() == FogType.WATER
            ? true
            : cfg.hideInCaves && level.dimensionType().hasSkyLight() && underground(level, camera);
      } else {
         return true;
      }
   }

   static boolean nether(ResourceKey<Level> dimension, Holder<DimensionType> type) {
      return Level.NETHER.equals(dimension) || type.is(BuiltinDimensionTypes.NETHER);
   }

   static boolean end(ResourceKey<Level> dimension, Holder<DimensionType> type) {
      return Level.END.equals(dimension) || type.is(BuiltinDimensionTypes.END);
   }

   public static boolean underground(Minecraft mc) {
      ClientLevel level = mc.level;
      if (level != null && canBeUnderground(level.dimensionType().hasSkyLight(), level.dimensionType().hasCeiling())) {
         Camera camera = mc.gameRenderer.mainCamera();
         return underground(level, camera);
      } else {
         return false;
      }
   }

   private static boolean underground(ClientLevel level, Camera camera) {
      long now = System.nanoTime();
      if (now - checkedAt >= 250000000L) {
         checkedAt = now;
         BlockPos at = camera.blockPosition();
         boolean inWater = camera.getFluidInCamera() == FogType.WATER;
         underground = underground(underground, skyLight(level, at), inWater, inWater ? surfaceSkyLight(level, at) : 0);
      }

      return underground;
   }

   private static int surfaceSkyLight(ClientLevel level, BlockPos camera) {
      MutableBlockPos pos = camera.mutable();

      for (int i = 0; i < 64 && level.getFluidState(pos).is(FluidTags.WATER); i++) {
         pos.move(Direction.UP);
      }

      return skyLight(level, pos);
   }

   private static int skyLight(ClientLevel level, BlockPos at) {
      int top = level.getMaxY();
      return skyLight(at.getY(), top, () -> level.getBrightness(LightLayer.SKY, at));
   }

   static int skyLight(int y, int top, IntSupplier read) {
      return y > top ? 15 : read.getAsInt();
   }

   static boolean canBeUnderground(boolean hasSkyLight, boolean hasCeiling) {
      return hasSkyLight || hasCeiling;
   }

   static boolean underground(boolean was, int skyLight, boolean inWater, int surfaceSkyLight) {
      return (!inWater || surfaceSkyLight < 9) && underground(was, skyLight, inWater);
   }

   static boolean underground(boolean was, int skyLight, boolean inWater) {
      return inWater ? was && skyLight < 9 : underground(was, skyLight);
   }

   static boolean underground(boolean was, int skyLight) {
      return skyLight <= 6 || was && skyLight < 9;
   }
}
