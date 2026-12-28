package dev.octoclient.mixin;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The bundled Purxiy effects (Ambience, Mist, Haze, Radiance, Shockwave, Glass, Xray,
 * Cyberspace, Chroma, Garage) are GLSL 330 shaders that need the OpenGL backend.
 * On the Vulkan backend they draw nothing or render wrong, so force OpenGL.
 */
@Mixin({Options.class})
public class GraphicsApiOpenGlMixin {
   @Shadow
   @Final
   private OptionInstance<PreferredGraphicsApi> preferredGraphicsBackend;

   @Inject(
      method = {"<init>(Lnet/minecraft/client/Minecraft;Ljava/io/File;)V"},
      at = {@At("RETURN")}
   )
   private void octoclient$forceOpenGl(CallbackInfo ci) {
      try {
         if (this.preferredGraphicsBackend.get() != PreferredGraphicsApi.OPENGL) {
            this.preferredGraphicsBackend.set(PreferredGraphicsApi.OPENGL);
         }
      } catch (Throwable ignored) {
      }
   }
}
