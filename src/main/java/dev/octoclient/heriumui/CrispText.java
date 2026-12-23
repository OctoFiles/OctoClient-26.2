package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

final class CrispText {
   private static final int PHASES = 4;
   private static final int PAD = 1;
   private static final int MAX_ATLASES = 24;
   private static final FontRenderContext RENDER = new FontRenderContext(null, true, true);
   private static final Map<String, Font> FONTS = new HashMap<>();
   private static final Map<String, CrispText.Atlas> ATLASES = new HashMap<>();
   private static final Map<String, CrispText.Atlas> METRICS = new HashMap<>();
   private static final GuiBatch BATCH = new GuiBatch();
   private static int counter;

   private CrispText() {
   }

   private static Font base(String file) {
      return FONTS.computeIfAbsent(file, name -> {
         try (InputStream stream = Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("sober", "font/" + name))) {
            return Font.createFont(0, stream);
         } catch (Exception e) {
            System.err.println("HeriumUI: could not load font " + name + ": " + e);
            return new Font("SansSerif", 1, 12);
         }
      });
   }

   private static CrispText.Atlas atlas(String file, int pixels, float tracking) {
      String key = file + "|" + pixels + "|" + tracking;
      CrispText.Atlas atlas = ATLASES.get(key);
      if (atlas == null) {
         if (ATLASES.size() >= 24) {
            evict();
         }

         atlas = new CrispText.Atlas(base(file).deriveFont((float)pixels), pixels, tracking);
         ATLASES.put(key, atlas);
      }

      atlas.used = System.currentTimeMillis();
      return atlas;
   }

   private static void evict() {
      long now = System.currentTimeMillis();
      Iterator<Entry<String, CrispText.Atlas>> iterator = ATLASES.entrySet().iterator();

      while (iterator.hasNext() && ATLASES.size() >= 24) {
         CrispText.Atlas atlas = iterator.next().getValue();
         if (now - atlas.used >= 2000L) {
            atlas.close();
            iterator.remove();
         }
      }
   }

   private static CrispText.Atlas metrics(String file, float tracking) {
      return METRICS.computeIfAbsent(file + "|" + tracking, key -> new CrispText.Atlas(base(file).deriveFont(100.0F), 100, tracking));
   }

   static boolean canDisplay(String text, String file) {
      return text.isEmpty() || base(file).canDisplayUpTo(text) == -1;
   }

   static float width(String text, String file, float em, float tracking) {
      if (text.isEmpty()) {
         return 0.0F;
      }

      CrispText.Atlas atlas = metrics(file, tracking);
      float total = 0.0F;
      int i = 0;

      while (i < text.length()) {
         int codePoint = text.codePointAt(i);
         total += atlas.advance(codePoint);
         i += Character.charCount(codePoint);
      }

      return total / 100.0F * em;
   }

   static void draw(GuiGraphics context, String text, String file, float x, float y, float em, float tracking, int color) {
      if (!text.isEmpty() && color >>> 24 != 0) {
         Matrix3x2fStack matrices = context.pose();
         float ppu = Smooth.pixelsPerUnit(context);
         int pixels = Math.max(6, Math.round(em * ppu));
         CrispText.Atlas atlas = atlas(file, pixels, tracking);
         Window window = Minecraft.getInstance().getWindow();
         float ratio = (float)window.getHeight() / Math.max(1, window.getGuiScaledHeight());
         Vector2f origin = matrices.transformPosition(x, y, new Vector2f());
         float start = origin.x * ratio;
         int baseline = Math.round(origin.y * ratio);
         int length = text.codePointCount(0, text.length());
         CrispText.Glyph[] glyphs = new CrispText.Glyph[length];
         int[] lefts = new int[length];
         float pen = start;
         int n = 0;

         for (int i = 0; i < text.length(); n++) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            int whole = (int)Math.floor(pen);
            int phase = Math.min(3, (int)((pen - whole) * 4.0F));
            glyphs[n] = atlas.glyph(codePoint, phase);
            lefts[n] = whole;
            pen += atlas.advance(codePoint);
         }

         for (CrispText.Page page : atlas.pages) {
            if (page.dirty) {
               page.texture.upload();
               page.dirty = false;
            }
         }

         matrices.pushMatrix();
         matrices.identity();
         matrices.scale(1.0F / ratio, 1.0F / ratio);

         float invSize = 1.0F / (float)atlas.size;
         for (int pageIndex = 0; pageIndex < atlas.pages.size(); pageIndex++) {
            CrispText.Page page = atlas.pages.get(pageIndex);
            GuiBatch batch = BATCH.reset();
            boolean any = false;

            for (int i = 0; i < n; i++) {
               CrispText.Glyph glyph = glyphs[i];
               if (glyph.page() != pageIndex) {
                  continue;
               }

               int gx = lefts[i] + glyph.left();
               int gy = baseline + glyph.top();
               float u1 = glyph.u() * invSize;
               float v1 = glyph.v() * invSize;
               float u2 = (glyph.u() + glyph.w()) * invSize;
               float v2 = (glyph.v() + glyph.h()) * invSize;
               batch.quad(gx, gy, gx + glyph.w(), gy + glyph.h(), u1, v1, u2, v2, 0);
               any = true;
            }

            if (any) {
               batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, page.id, color);
            }
         }

         matrices.popMatrix();
      }
   }

   private static final class Atlas {
      final Font font;
      final int pixels;
      final int size;
      final float extra;
      final int[] boost = new int[256];
      final List<CrispText.Page> pages = new ArrayList<>();
      final Int2ObjectOpenHashMap<CrispText.Glyph> glyphs = new Int2ObjectOpenHashMap();
      final Int2FloatOpenHashMap advances = new Int2FloatOpenHashMap();
      int x;
      int y;
      int row;
      long used;

      Atlas(Font font, int pixels, float tracking) {
         this.font = font;
         this.pixels = pixels;
         this.size = pixels <= 20 ? 256 : (pixels <= 48 ? 512 : 1024);
         this.extra = tracking * pixels;
         double gamma = pixels <= 12 ? 0.6 : (pixels <= 24 ? 0.72 : (pixels <= 40 ? 0.84 : 1.0));

         for (int a = 0; a < 256; a++) {
            this.boost[a] = (int)Math.round(255.0 * Math.pow(a / 255.0, gamma));
         }
      }

      float advance(int codePoint) {
         if (this.advances.containsKey(codePoint)) {
            return this.advances.get(codePoint);
         }

         GlyphVector vector = this.font.createGlyphVector(CrispText.RENDER, Character.toChars(codePoint));
         float advance = vector.getNumGlyphs() == 0 ? 0.0F : vector.getGlyphMetrics(0).getAdvance();
         this.advances.put(codePoint, advance + this.extra);
         return advance + this.extra;
      }

      CrispText.Glyph glyph(int codePoint, int phase) {
         int key = codePoint * 4 + phase;
         CrispText.Glyph glyph = (CrispText.Glyph)this.glyphs.get(key);
         if (glyph != null) {
            return glyph;
         }

         glyph = this.rasterize(codePoint, phase);
         this.glyphs.put(key, glyph);
         return glyph;
      }

      private CrispText.Glyph rasterize(int codePoint, int phase) {
         GlyphVector vector = this.font.createGlyphVector(CrispText.RENDER, Character.toChars(codePoint));
         float shift = phase / 4.0F;
         Rectangle bounds = vector.getPixelBounds(CrispText.RENDER, shift, 0.0F);
         if (bounds.width > 0 && bounds.height > 0) {
            int w = bounds.width + 2;
            int h = bounds.height + 2;
            if (w <= this.size && h <= this.size) {
               BufferedImage image = new BufferedImage(w, h, 2);
               Graphics2D graphics = image.createGraphics();
               graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
               graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
               graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
               graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
               graphics.setColor(Color.WHITE);
               graphics.drawGlyphVector(vector, shift + 1.0F - bounds.x, 1 - bounds.y);
               graphics.dispose();
               if (this.x + w > this.size) {
                  this.x = 0;
                  this.y = this.y + this.row;
                  this.row = 0;
               }

               if (this.pages.isEmpty() || this.y + h > this.size) {
                  this.pages.add(new CrispText.Page(Identifier.fromNamespaceAndPath("sober", "dynamic/crisp_atlas_" + CrispText.counter++), this.size));
                  this.x = 0;
                  this.y = 0;
                  this.row = 0;
               }

               CrispText.Page page = this.pages.get(this.pages.size() - 1);

               for (int py = 0; py < h; py++) {
                  for (int px = 0; px < w; px++) {
                     page.image.setPixel(this.x + px, this.y + py, this.boost[image.getRGB(px, py) >>> 24] << 24 | 16777215);
                  }
               }

               page.dirty = true;
               CrispText.Glyph glyph = new CrispText.Glyph(this.pages.size() - 1, this.x, this.y, w, h, bounds.x - 1, bounds.y - 1);
               this.x += w;
               this.row = Math.max(this.row, h);
               return glyph;
            } else {
               return new CrispText.Glyph(-1, 0, 0, 0, 0, 0, 0);
            }
         } else {
            return new CrispText.Glyph(-1, 0, 0, 0, 0, 0, 0);
         }
      }

      void close() {
         for (CrispText.Page page : this.pages) {
            Minecraft.getInstance().getTextureManager().release(page.id);
         }

         this.pages.clear();
      }
   }

   private record Glyph(int page, int u, int v, int w, int h, int left, int top) {
   }

   private static final class Page {
      final Identifier id;
      final NativeImage image;
      final CrispText.Texture texture;
      boolean dirty;

      Page(Identifier id, int size) {
         this.id = id;
         this.image = new NativeImage(size, size, true);
         this.texture = new CrispText.Texture(id, this.image);
         Minecraft.getInstance().getTextureManager().register(id, this.texture);
      }
   }

   private static final class Texture extends DynamicTexture {
      Texture(Identifier id, NativeImage image) {
         super(id::toString, image);
      }

      public GpuSampler getSampler() {
         return RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
      }
   }
}
