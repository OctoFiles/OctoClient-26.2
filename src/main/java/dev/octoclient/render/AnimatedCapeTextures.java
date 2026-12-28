package dev.octoclient.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Cape;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.w3c.dom.Node;

public final class AnimatedCapeTextures {
   private static final int MAX_FRAME_DIMENSION = 256;
   private static final boolean DEBUG = Boolean.getBoolean("octoclient.debugCapeAnim");
   private static boolean initialized;
   private static boolean texturesLoaded;
   private static final List<AnimatedCapeTextures.AnimatedCape> capeTextures = new ArrayList<>();
   private static final Map<String, String> CATALOG_GIFS = Map.of(
      "source/cloak/175/cloak_175.png",
      "68f25dab817305fac760fc8e.gif",
      "source/cloak/109/cloak_109.png",
      "68f25e6a817305fac760fed9.gif",
      "source/cloak/688/cloak_688.png",
      "6a236be691b47a1fbef95266.gif",
      "source/cloak/1015/cloak_1015.png",
      "68fe6fbe8ac4a645dc529ee7.gif"
   );

   private AnimatedCapeTextures() {
   }

   public static Identifier textureId(String fileName) {
      if (fileName.toLowerCase(Locale.ROOT).endsWith(".gif")) {
         String baseName = fileName.substring(0, fileName.length() - 4);
         return Identifier.fromNamespaceAndPath("octoclient", "dynamic/capes/" + baseName);
      } else {
         return Identifier.fromNamespaceAndPath("octoclient", "textures/cosmetic/capes/" + fileName);
      }
   }

   public static String catalogGif(String texturePath) {
      return CATALOG_GIFS.get(texturePath);
   }

   public static Identifier catalogTextureId(String texturePath) {
      String gif = CATALOG_GIFS.get(texturePath);
      return gif != null ? textureId(gif) : CatalogCapeAnimations.textureId(texturePath);
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
            if (!texturesLoaded) {
               loadAnimatedTextures(client);
            }

            if (client.gui.screen() != null && client.gui.screen().isPauseScreen()) {
               return;
            }

            for (AnimatedCapeTextures.AnimatedCape animatedCape : capeTextures) {
               animatedCape.tick(client);
            }
         });
      }
   }

   private static void loadAnimatedTextures(Minecraft client) {
      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Cape) {
            Cape cape = (Cape)module;
            if (cape.isAnimated()) {
               try {
                  AnimatedCapeTextures.AnimatedCape texture = load(cape.fileName(), cape.texture());
                  client.getTextureManager().register(cape.texture(), texture.texture);
                  capeTextures.add(texture);
                  if (DEBUG) {
                     System.out.printf("[OctoClient] cape animation %s: %d frames%n", cape.fileName(), texture.frames.size());
                  }
               } catch (IOException var5) {
                  throw new IllegalStateException("Failed to load cape animation " + cape.fileName(), var5);
               }
            }
         }
      }

      texturesLoaded = true;
   }

   private static AnimatedCapeTextures.AnimatedCape load(String fileName, Identifier id) throws IOException {
      String resource = "/assets/octoclient/textures/cosmetic/capes/" + fileName;

      AnimatedCapeTextures.AnimatedCape var10;
      try (InputStream stream = AnimatedCapeTextures.class.getResourceAsStream(resource)) {
         if (stream == null) {
            throw new IOException("Missing bundled resource " + resource);
         }

         try (ImageInputStream input = ImageIO.createImageInputStream(stream)) {
            if (input == null) {
               throw new IOException("Could not read GIF stream " + resource);
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
               throw new IOException("No GIF reader for " + resource);
            }

            ImageReader reader = readers.next();

            try {
               reader.setInput(input, false, false);
               List<AnimatedCapeTextures.Frame> frames = decode(reader, resource);
               NativeImage firstFrame = toNativeImage(frames.getFirst());
               DynamicTexture texture = new DynamicTexture(() -> "OctoClient " + fileName, firstFrame);
               var10 = new AnimatedCapeTextures.AnimatedCape(fileName, id, texture, frames);
            } finally {
               reader.dispose();
            }
         }
      }

      return var10;
   }

   private static List<AnimatedCapeTextures.Frame> decode(ImageReader reader, String resource) throws IOException {
      int width = reader.getWidth(0);
      int height = reader.getHeight(0);
      int frameCount = reader.getNumImages(true);
      if (width > 0 && height > 0 && frameCount > 0) {
         BufferedImage canvas = new BufferedImage(width, height, 2);
         Graphics2D graphics = canvas.createGraphics();
         List<AnimatedCapeTextures.Frame> frames = new ArrayList<>(frameCount);
         BufferedImage restorePrevious = null;
         String previousDisposal = "none";
         int previousLeft = 0;
         int previousTop = 0;
         int previousWidth = 0;
         int previousHeight = 0;

         try {
            for (int i = 0; i < frameCount; i++) {
               if (previousDisposal.equals("restoreToBackgroundColor")) {
                  graphics.setComposite(AlphaComposite.Clear);
                  graphics.fillRect(previousLeft, previousTop, previousWidth, previousHeight);
                  graphics.setComposite(AlphaComposite.SrcOver);
               } else if (previousDisposal.equals("restoreToPrevious") && restorePrevious != null) {
                  graphics.setComposite(AlphaComposite.Src);
                  graphics.drawImage(restorePrevious, 0, 0, null);
                  graphics.setComposite(AlphaComposite.SrcOver);
               }

               IIOMetadata metadata = reader.getImageMetadata(i);
               Node root = metadata.getAsTree("javax_imageio_gif_image_1.0");
               Node descriptor = child(root, "ImageDescriptor");
               int left = intAttribute(descriptor, "imageLeftPosition", 0);
               int top = intAttribute(descriptor, "imageTopPosition", 0);
               BufferedImage image = reader.read(i);
               String disposal = stringAttribute(child(root, "GraphicControlExtension"), "disposalMethod", "none");
               if (disposal.equals("restoreToPrevious")) {
                  restorePrevious = copy(canvas);
               } else {
                  restorePrevious = null;
               }

               graphics.drawImage(image, left, top, null);
               BufferedImage scaled = scale(canvas);
               int delay = intAttribute(child(root, "GraphicControlExtension"), "delayTime", 10) * 10;
               frames.add(
                  new AnimatedCapeTextures.Frame(
                     scaled.getWidth(),
                     scaled.getHeight(),
                     scaled.getRGB(0, 0, scaled.getWidth(), scaled.getHeight(), null, 0, scaled.getWidth()),
                     Math.max(20, delay)
                  )
               );
               previousDisposal = disposal;
               previousLeft = left;
               previousTop = top;
               previousWidth = image.getWidth();
               previousHeight = image.getHeight();
            }
         } finally {
            graphics.dispose();
         }

         return frames;
      } else {
         throw new IOException("Invalid GIF dimensions or frame count for " + resource);
      }
   }

   private static BufferedImage scale(BufferedImage source) {
      float scale = Math.min(1.0F, 256.0F / (float)Math.max(source.getWidth(), source.getHeight()));
      int width = Math.max(1, Math.round((float)source.getWidth() * scale));
      int height = Math.max(1, Math.round((float)source.getHeight() * scale));
      BufferedImage result = new BufferedImage(width, height, 2);
      Graphics2D graphics = result.createGraphics();

      try {
         graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         graphics.drawImage(source, 0, 0, width, height, null);
      } finally {
         graphics.dispose();
      }

      return result;
   }

   private static BufferedImage copy(BufferedImage source) {
      BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), 2);
      Graphics2D graphics = result.createGraphics();

      try {
         graphics.drawImage(source, 0, 0, null);
      } finally {
         graphics.dispose();
      }

      return result;
   }

   private static NativeImage toNativeImage(AnimatedCapeTextures.Frame frame) {
      NativeImage image = new NativeImage(frame.width, frame.height, false);

      for (int y = 0; y < frame.height; y++) {
         for (int x = 0; x < frame.width; x++) {
            int argb = frame.pixels[y * frame.width + x];
            int abgr = argb & -16711936 | (argb & 0xFF) << 16 | argb >>> 16 & 0xFF;
            image.setPixelABGR(x, y, abgr);
         }
      }

      return image;
   }

   private static Node child(Node node, String name) {
      if (node == null) {
         return null;
      } else {
         for (Node current = node.getFirstChild(); current != null; current = current.getNextSibling()) {
            if (current.getNodeName().equals(name)) {
               return current;
            }
         }

         return null;
      }
   }

   private static int intAttribute(Node node, String name, int fallback) {
      String value = stringAttribute(node, name, null);
      return value == null ? fallback : Integer.parseInt(value);
   }

   private static String stringAttribute(Node node, String name, String fallback) {
      return node != null && node.getAttributes() != null && node.getAttributes().getNamedItem(name) != null
         ? node.getAttributes().getNamedItem(name).getNodeValue()
         : fallback;
   }

   private static final class AnimatedCape {
      private final String fileName;
      private final Identifier id;
      private DynamicTexture texture;
      private final List<AnimatedCapeTextures.Frame> frames;
      private int frameIndex;
      private long lastFrameTime = System.currentTimeMillis();

      private AnimatedCape(String fileName, Identifier id, DynamicTexture texture, List<AnimatedCapeTextures.Frame> frames) {
         this.fileName = fileName;
         this.id = id;
         this.texture = texture;
         this.frames = frames;
      }

      private void ensureTexture(Minecraft client) {
         boolean detached = client.getTextureManager().getTexture(this.id) != this.texture;
         boolean disposed = false;
         if (!detached) {
            try {
               this.texture.getTextureView();
            } catch (IllegalStateException var5) {
               disposed = true;
            }
         }

         if (detached || disposed) {
            DynamicTexture replacement = new DynamicTexture(
               () -> "OctoClient " + this.fileName, AnimatedCapeTextures.toNativeImage(this.frames.get(this.frameIndex))
            );
            client.getTextureManager().register(this.id, replacement);
            this.texture = replacement;
            if (AnimatedCapeTextures.DEBUG) {
               System.out.printf("[OctoClient] cape texture %s re-registered (%s)%n", this.fileName, detached ? "detached" : "disposed");
            }
         }
      }

      private void tick(Minecraft client) {
         this.ensureTexture(client);
         long now = System.currentTimeMillis();
         AnimatedCapeTextures.Frame frame = this.frames.get(this.frameIndex);
         if (now - this.lastFrameTime >= (long)CatalogCapeAnimations.slowDelay(frame.delayMillis)) {
            this.lastFrameTime = now;
            this.frameIndex = (this.frameIndex + 1) % this.frames.size();
            this.texture.setPixels(AnimatedCapeTextures.toNativeImage(this.frames.get(this.frameIndex)));
            this.texture.upload();
            if (AnimatedCapeTextures.DEBUG) {
               System.out.printf("[OctoClient] cape frame %s %d/%d%n", this.fileName, this.frameIndex + 1, this.frames.size());
            }
         }
      }
   }

   private static record Frame(int width, int height, int[] pixels, int delayMillis) {
   }
}
