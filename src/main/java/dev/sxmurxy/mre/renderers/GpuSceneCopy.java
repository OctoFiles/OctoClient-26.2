package dev.sxmurxy.mre.renderers;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;

public final class GpuSceneCopy {
   private static TextureTarget copy;

   private GpuSceneCopy() {
   }

   private static TextureTarget target() {
      RenderSystem.assertOnRenderThread();
      RenderTarget source = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (copy == null) {
         copy = new TextureTarget("Astolfo scene copy", source.width, source.height, false, source.getColorTexture().getFormat());
      } else if (copy.width != source.width || copy.height != source.height) {
         copy.resize(source.width, source.height);
      }

      return copy;
   }

   public static TextureTarget capture() {
      TextureTarget result = target();
      RenderTarget source = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      RenderSystem.getDevice()
         .createCommandEncoder()
         .copyTextureToTexture(source.getColorTexture(), result.getColorTexture(), 0, 0, 0, 0, 0, source.width, source.height);
      return result;
   }

   public static TextureTarget gui() {
      if (GuiContext.current() == null) {
         return capture();
      } else {
         GuiContext.requestScene();
         return target();
      }
   }

   static {
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         if (copy != null) {
            copy.destroyBuffers();
            copy = null;
         }
      });
   }
}
