package dev.octoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.module.hud.PerformanceOverlay;
import dev.octoclient.module.render.ColorSaturation;
import dev.octoclient.module.render.NoHurtCam;
import dev.octoclient.module.render.OldAnimations;
import dev.octoclient.perf.FrametimeRecorder;
import dev.octoclient.render.ColorSaturationPost;
import dev.octoclient.render.DevCapture;
import dev.octoclient.render.LiquidGlass;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class GameRendererMixin {
   @Inject(
      method = {"bobHurt(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$damageAnimation(CameraRenderState camera, PoseStack pose, CallbackInfo ci) {
      if (NoHurtCam.shouldDisable() || !OldAnimations.damageAnimationEnabled()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"render(Lnet/minecraft/client/DeltaTracker;Z)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V",
         shift = Shift.BEFORE
      )}
   )
   private void octoclient$captureLiquidGlassBackdrop(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      LiquidGlass.captureBackdrop();
   }

   @Inject(
      method = {"render(Lnet/minecraft/client/DeltaTracker;Z)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V",
         shift = Shift.AFTER
      )}
   )
   private void octoclient$applyColorSaturation(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !mc.isGameLoadFinished()) {
         return;
      }

      ColorSaturation saturation = ColorSaturation.active();
      boolean pauseMenuOpen = mc.gui.screen() != null && mc.gui.screen().isPauseScreen();
      if (saturation != null && !pauseMenuOpen) {
         ColorSaturationPost.apply(saturation.saturationStrength(), saturation.contrast(), saturation.brightness(), saturation.hueShift());
      }
   }

   @Inject(
      method = {"render(Lnet/minecraft/client/DeltaTracker;Z)V"},
      at = {@At("RETURN")}
   )
   private void octoclient$devCapture(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      DevCapture.tick();
   }

   @Inject(
      method = {"render(Lnet/minecraft/client/DeltaTracker;Z)V"},
      at = {@At("HEAD")}
   )
   private void octoclient$sampleFrame(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      FrametimeRecorder.get().onFrame(Minecraft.getInstance());
      PerformanceOverlay.sampleFrame();
   }
}
