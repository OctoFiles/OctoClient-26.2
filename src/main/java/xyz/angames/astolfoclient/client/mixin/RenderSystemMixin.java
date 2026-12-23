package xyz.angames.astolfoclient.client.mixin;

import java.awt.Color;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.modules.render.AmbientsModule;

@Mixin({FogRenderer.class})
public class RenderSystemMixin {
   private static AmbientsModule astolfo$ambient() {
      if (AstolfoclientClient.moduleManager == null) {
         return null;
      } else {
         if (AstolfoclientClient.moduleManager.getModuleByName("Ambients") instanceof AmbientsModule ambient && ambient.isEnabled() && ambient.customFog.get()) {
            return ambient;
         }

         return null;
      }
   }

   @ModifyVariable(
      method = {"updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"},
      at = {@At("HEAD")},
      argsOnly = true,
      ordinal = 0
   )
   private float astolfo$start(float value) {
      AmbientsModule ambient = astolfo$ambient();
      return ambient == null ? value : ambient.fogStart.getFloat();
   }

   @ModifyVariable(
      method = {"updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"},
      at = {@At("HEAD")},
      argsOnly = true,
      ordinal = 1
   )
   private float astolfo$end(float value) {
      AmbientsModule ambient = astolfo$ambient();
      return ambient == null ? value : ambient.fogEnd.getFloat();
   }

   @ModifyVariable(
      method = {"updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private Vector4f astolfo$color(Vector4f original) {
      AmbientsModule ambient = astolfo$ambient();
      if (ambient != null && ambient.fogColorEnabled.get() && ambient.themeSync.get()) {
         Color color = new Color(ThemeManager.getThemedColor(0L));
         float strength = ambient.fogStrength.getFloat();
         return new Vector4f(original)
            .lerp(new Vector4f((float)color.getRed() / 255.0F, (float)color.getGreen() / 255.0F, (float)color.getBlue() / 255.0F, original.w), strength);
      } else {
         return original;
      }
   }
}
