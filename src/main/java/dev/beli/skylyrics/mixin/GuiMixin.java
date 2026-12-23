package dev.beli.skylyrics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.render.CrosshairShape;
import dev.beli.skylyrics.util.Guard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Hud.class})
abstract class GuiMixin {
   @WrapOperation(
      method = {"extractCrosshair"},
      at = {@At(
         value = "INVOKE",
         ordinal = 0,
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
      )},
      require = 0
   )
   private void skylyrics$crosshair(
      GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, Operation<Void> original
   ) {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      SkyLyricsConfig.Crosshair style = cfg.crosshair;
      SkyLyricsClient mod = SkyLyricsClient.get();
      if (style != SkyLyricsConfig.Crosshair.NORMAL && mod != null && mod.renderer() != null) {
         boolean drawn = Guard.test("crosshair", () -> {
            int rgb = mod.renderer().color();
            if (cfg.crosshairPulse) {
               rgb = CrosshairShape.flash(rgb, mod.renderer().secondsSinceLineChange());
            }

            CrosshairShape.draw(g, x + width / 2, y + height / 2, style, rgb);
            return true;
         });
         if (!drawn) {
            original.call(new Object[]{g, pipeline, sprite, x, y, width, height});
         }
      } else {
         original.call(new Object[]{g, pipeline, sprite, x, y, width, height});
      }
   }
}
