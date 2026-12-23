package xyz.angames.astolfoclient.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.hud.LogoRenderer;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.modules.render.InterfaceModule;

@Environment(EnvType.CLIENT)
@Mixin({Hud.class})
public class InGameHudMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(
      method = {"extractEffects"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderStatusEffectOverlay(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      InterfaceModule iface;
      Module interfaceMod;
      if (AstolfoclientClient.moduleManager != null
         && (interfaceMod = AstolfoclientClient.moduleManager.getModuleByName("Interface")) instanceof InterfaceModule
         && (iface = (InterfaceModule)interfaceMod).isEnabled()
         && iface.effectHud.get()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"extractCrosshair"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderCrosshair(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      Module crosshairModule = AstolfoclientClient.moduleManager.getModuleByName("Crosshair");
      if (crosshairModule != null && crosshairModule.isEnabled()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"extractItemHotbar"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRenderHotbar(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      Module hotbarModule = AstolfoclientClient.moduleManager.getModuleByName("CustomHotbar");
      if (hotbarModule != null && hotbarModule.isEnabled()) {
         ci.cancel();
      } else {
         float offset = LogoRenderer.getHotbarYOffset();
         if (offset > 0.01F) {
            context.pose().pushMatrix();
            context.pose().translate(0.0F, -offset);
         }
      }
   }

   @Inject(
      method = {"extractItemHotbar"},
      at = {@At("RETURN")}
   )
   private void onAfterRenderHotbar(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      Module hotbarModule = AstolfoclientClient.moduleManager.getModuleByName("CustomHotbar");
      if (hotbarModule == null || !hotbarModule.isEnabled()) {
         float offset = LogoRenderer.getHotbarYOffset();
         if (offset > 0.01F) {
            context.pose().popMatrix();
         }
      }
   }

   @Inject(
      method = {"extractPlayerHealth"},
      at = {@At("HEAD")}
   )
   private void onBeforeRenderStatusBars(GuiGraphicsExtractor context, CallbackInfo ci) {
      float offset = LogoRenderer.getHotbarYOffset();
      if (offset > 0.01F) {
         context.pose().pushMatrix();
         context.pose().translate(0.0F, -offset);
      }
   }

   @Inject(
      method = {"extractPlayerHealth"},
      at = {@At("RETURN")}
   )
   private void onAfterRenderStatusBars(GuiGraphicsExtractor context, CallbackInfo ci) {
      float offset = LogoRenderer.getHotbarYOffset();
      if (offset > 0.01F) {
         context.pose().popMatrix();
      }
   }

   @Inject(
      method = {"extractSelectedItemName"},
      at = {@At("HEAD")}
   )
   private void onBeforeRenderHeldItemTooltip(GuiGraphicsExtractor context, CallbackInfo ci) {
      float offset = LogoRenderer.getHotbarYOffset();
      if (offset > 0.01F) {
         context.pose().pushMatrix();
         context.pose().translate(0.0F, -offset);
      }
   }

   @Inject(
      method = {"extractSelectedItemName"},
      at = {@At("RETURN")}
   )
   private void onAfterRenderHeldItemTooltip(GuiGraphicsExtractor context, CallbackInfo ci) {
      float offset = LogoRenderer.getHotbarYOffset();
      if (offset > 0.01F) {
         context.pose().popMatrix();
      }
   }
}
