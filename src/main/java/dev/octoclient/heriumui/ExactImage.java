package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

final class ExactImage {
   private final Identifier source;
   private final String key;
   private NativeImage image;
   private boolean failed;
   private Identifier current;
   private int shownW;
   private int texW;
   private int texH;
   private static int instances;

   ExactImage(String path) {
      this.source = Identifier.fromNamespaceAndPath("sober", path);
      this.key = path.replace('/', '_').replace(".png", "") + "_" + instances++;
   }

   private boolean load() {
      if (this.image != null) {
         return true;
      }

      if (this.failed) {
         return false;
      }

      try (InputStream stream = Minecraft.getInstance().getResourceManager().open(this.source)) {
         this.image = NativeImage.read(stream);
         return true;
      } catch (Exception e) {
         this.failed = true;
         System.err.println("HeriumUI: could not load " + this.source + ": " + e);
         return false;
      }
   }

   float aspect() {
      return this.load() ? (float)this.image.getHeight() / this.image.getWidth() : 1.0F;
   }

   void draw(GuiGraphics context, float x, float y, float w, int color) {
      if (color >>> 24 != 0 && !(w <= 0.0F) && this.load()) {
         Matrix3x2fStack matrices = context.pose();
         Window window = Minecraft.getInstance().getWindow();
         float ratio = (float)window.getHeight() / Math.max(1, window.getGuiScaledHeight());
         float zoom = (float)Math.sqrt(matrices.m00() * matrices.m00() + matrices.m01() * matrices.m01());
         int pw = Math.max(1, Math.round(w * zoom * ratio));
         int ph = Math.max(1, Math.round((float)(pw * this.image.getHeight()) / this.image.getWidth()));
         if (this.current == null || pw != this.shownW) {
            this.rebuild(pw, ph);
         }

         Vector2f origin = matrices.transformPosition(x, y, new Vector2f());
         int px = Math.round(origin.x * ratio);
         int py = Math.round(origin.y * ratio);
         matrices.pushMatrix();
         matrices.identity();
         matrices.scale(1.0F / ratio, 1.0F / ratio);
         context.blit(RenderPipelines.GUI_TEXTURED, this.current, px, py, 0.0F, 0.0F, pw, ph, this.texW, this.texH, this.texW, this.texH, color);
         matrices.popMatrix();
      }
   }

   private void rebuild(int pw, int ph) {
      NativeImage scaled;
      if (pw >= this.image.getWidth()) {
         scaled = new NativeImage(this.image.getWidth(), this.image.getHeight(), false);
         scaled.copyFrom(this.image);
      } else {
         scaled = SharpTexture.downscale(this.image, pw, ph);
      }

      if (this.current != null) {
         Minecraft.getInstance().getTextureManager().release(this.current);
      }

      this.current = Identifier.fromNamespaceAndPath("sober", "dynamic/exact_" + this.key + "_" + pw);
      Smooth.register(this.current, scaled);
      this.shownW = pw;
      this.texW = scaled.getWidth();
      this.texH = scaled.getHeight();
   }
}
