package dev.beli.skylyrics.mixin;

import dev.beli.skylyrics.render.DebugText;
import dev.beli.skylyrics.util.Guard;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({DebugScreenOverlay.class})
abstract class DebugScreenOverlayMixin {
   @Inject(
      method = {"extractLines"},
      at = {@At("HEAD")},
      require = 0
   )
   private void skylyrics$lines(GuiGraphicsExtractor g, List<String> lines, boolean left, CallbackInfo ci) {
      int width = g.guiWidth();
      Guard.run("debug screen text", () -> DebugText.drawn(lines, left, width, Minecraft.getInstance().font::width));
   }
}
