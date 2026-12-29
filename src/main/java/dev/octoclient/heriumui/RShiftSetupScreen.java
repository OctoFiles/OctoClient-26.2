package dev.octoclient.heriumui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.integration.oneconfig.MenuAccent;
import dev.octoclient.menu.PurxiyBridge;
import dev.octoclient.module.settings.ClientSettings;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * First-start setup in the style of the Purxiy welcome popup.
 * Step 1: the player picks which real Right Shift menu opens and sees a preview of it.
 * Step 2: the player picks the client colour (Right Shift menu) and the logo colour.
 */
public final class RShiftSetupScreen extends Screen {
   private static final String MARKER = "octoclient.setup-done";
   private static final String[] STYLES = new String[]{"Herium", "Corz", "OctoClient", "Purxiy", "Purxiy Screen"};
   private static final String[] KEYS = new String[]{"herium", "corz", "octoclient", "purxiy", "purxiy_screen"};
   private static final int[] SHOT_W = new int[]{1280, 1280, 1280, 1280, 1280};
   private static final int[] SHOT_H = new int[]{660, 660, 660, 660, 660};
   private static final int[] PRESETS = new int[]{
      0x8B5CF6, 0xEC4899, 0xEF4444, 0xF97316, 0xF59E0B, 0x22C55E, 0x14B8A6, 0x38BDF8, 0x3B82F6, 0x6366F1, 0xFFFFFF, 0xE2E8F0
   };
   private static final String SEMI = "geist-semibold.ttf";
   private static final String MED = "geist-medium.ttf";
   private static final int TEXT = 0xFFF4F4F5;
   private static final int MUTED = 0xFF8E9199;
   private static final int DIM = 0xFF5D6068;

   private final Screen parent;
   private int step;
   private String selected;
   private int clientColor;
   private int logoColor;
   private float clientHue;
   private float logoHue;
   private boolean clientDirty;
   private boolean logoDirty;
   private boolean draggingHue;
   private String dragId = "client";
   private int clientHueY;
   private int logoHueY;
   private int hueX;
   private int hueW;
   private boolean closing;
   private boolean finished;
   private float open;
   private float alpha = 1.0F;
   private float delta = 0.016F;
   private long lastFrame = System.nanoTime();
   private float z = 1.0F;
   private int vw;
   private int vh;
   private final List<SetupHit> hits = new ArrayList<>();
   private final Map<String, Float> anims = new HashMap<>();

   public RShiftSetupScreen(Screen parent) {
      super(Component.literal("OctoClient Setup"));
      this.parent = parent;
      String saved = ClientSettings.rshiftMenuStyle();
      this.selected = isStyle(saved) ? saved : ClientSettings.RSHIFT_HERIUM;
      this.clientColor = ClientSettings.accentRgb() & 0xFFFFFF;
      this.clientHue = hueOf(this.clientColor);
      this.logoColor = ClientSettings.logoColorArgb() & 0xFFFFFF;
      this.logoHue = hueOf(this.logoColor);
   }

   public static boolean isDone() {
      try {
         return Files.exists(FabricLoader.getInstance().getConfigDir().resolve(MARKER));
      } catch (Throwable failure) {
         return true;
      }
   }

   private static void markDone() {
      try {
         Path marker = FabricLoader.getInstance().getConfigDir().resolve(MARKER);
         Files.writeString(marker, "1");
      } catch (Throwable ignored) {
      }
   }

   private static boolean isStyle(String style) {
      if (style == null) {
         return false;
      }

      for (String item : STYLES) {
         if (item.equals(style)) {
            return true;
         }
      }

      return false;
   }

   private static int styleIndex(String style) {
      for (int i = 0; i < STYLES.length; i++) {
         if (STYLES[i].equals(style)) {
            return i;
         }
      }

      return 0;
   }

   private static String styleDescription(String style) {
      return switch (style) {
         case "OctoClient" -> "Classic dashboard";
         case "Purxiy" -> "Purxiy module list";
         case "Purxiy Screen" -> "Purxiy category screen";
         case "Herium" -> "Blurred glass panel";
         case "Corz" -> "Sidebar with themes";
         default -> "";
      };
   }

   private static float hueOf(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      int max = Math.max(r, Math.max(g, b));
      int min = Math.min(r, Math.min(g, b));
      if (max == min) {
         return 0.0F;
      }

      float h;
      if (max == r) {
         h = (g - b) / (float)(max - min) / 6.0F;
      } else if (max == g) {
         h = (2.0F + (b - r) / (float)(max - min)) / 6.0F;
      } else {
         h = (4.0F + (r - g) / (float)(max - min)) / 6.0F;
      }

      if (h < 0.0F) {
         h += 1.0F;
      }

      return h * 360.0F;
   }

   private static int hsvToRgb(float hue, float sat, float val) {
      float h = ((hue % 360.0F) + 360.0F) % 360.0F / 60.0F;
      int sector = (int)Math.floor(h);
      float f = h - sector;
      float p = val * (1.0F - sat);
      float q = val * (1.0F - sat * f);
      float t = val * (1.0F - sat * (1.0F - f));
      float r;
      float g;
      float b;
      switch (sector % 6) {
         case 0 -> {
            r = val;
            g = t;
            b = p;
         }
         case 1 -> {
            r = q;
            g = val;
            b = p;
         }
         case 2 -> {
            r = p;
            g = val;
            b = t;
         }
         case 3 -> {
            r = p;
            g = q;
            b = val;
         }
         case 4 -> {
            r = t;
            g = p;
            b = val;
         }
         default -> {
            r = val;
            g = p;
            b = q;
         }
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      new GuiGraphics(gfx).fill(0, 0, this.width, this.height, 0xFF0A0B10);
   }

   @Override
   public void removed() {
      ConfigManager.save();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      GuiGraphics var1 = new GuiGraphics(gfx);
      long now = System.nanoTime();
      this.delta = Math.min(0.06F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      this.open = MenuKit.approach(this.open, this.closing ? 0.0F : 1.0F, this.closing ? 11.0F : 6.5F, this.delta);
      if (this.closing && this.open < 0.03F) {
         this.minecraft.gui.setScreen(this.parent);
         return;
      }

      this.alpha = 1.0F - (float)Math.pow(1.0F - this.open, 3.0);
      super.extractRenderState(gfx, mouseX, mouseY, partial);
      this.z = Math.max(0.5F, Math.min(1.0F, Math.min(this.width / 388.0F, this.height / 258.0F)));
      this.vw = Math.round(this.width / this.z);
      this.vh = Math.round(this.height / this.z);
      int mx = Math.round(mouseX / this.z);
      int my = Math.round(mouseY / this.z);
      var1.pose().pushMatrix();
      var1.pose().scale(this.z, this.z);
      var1.pose().translate(0.0F, (1.0F - this.open) * 16.0F);
      this.hits.clear();
      int accent = Theme.accent();
      var1.fill(0, 0, this.vw, this.vh, this.c(0xF00A0B10));
      Smooth.glow(var1, Math.round(this.vw * 0.62F), Math.round(this.vh * 0.3F), Math.round(this.vw * 0.34F), this.c(MenuKit.withAlpha(accent, 40)));
      Smooth.glow(var1, Math.round(this.vw * 0.3F), Math.round(this.vh * 0.9F), Math.round(this.vw * 0.28F), this.c(MenuKit.withAlpha(0x6C63F5, 20)));
      this.drawContent(var1, mx, my, accent);
      var1.pose().popMatrix();
   }

   private void drawContent(GuiGraphics var1, int mx, int my, int accent) {
      int margin = 20;
      int totalW = this.vw - margin * 2;
      int colW = Math.max(210, Math.min(300, Math.round(totalW * 0.34F)));
      int xL = margin;
      int xR = xL + colW + 16;
      int prevW = this.vw - margin - xR;
      int footerY = this.vh - margin - 30;
      int boxTop = 74;
      int boxBottom = footerY - 26;

      // Header
      String eyebrow = "OCTOCLIENT";
      CrispText.draw(var1, eyebrow, SEMI, xL + 2.0F, 21.0F, 8.2F, 0.8F, this.c(TEXT));
      float eyebrowW = CrispText.width(eyebrow, SEMI, 8.2F, 0.8F);
      CrispText.draw(var1, "SETUP", SEMI, xL + 2.0F + eyebrowW + 9.0F, 21.0F, 8.2F, 0.8F, this.c(MenuKit.withAlpha(accent, 255)));
      String stepLabel = "STEP " + (this.step + 1) + " / 2";
      float sw = CrispText.width(stepLabel, SEMI, 6.2F, 1.2F);
      CrispText.draw(var1, stepLabel, SEMI, this.vw - margin - 28.0F - sw, 22.0F, 6.2F, 1.2F, this.c(DIM));
      String title = this.step == 0 ? "Choose your menu" : "Choose your colors";
      this.text(var1, title, SEMI, xL, 46.0F, 18.5F, TEXT);
      float titleW = width(title, SEMI, 18.5F);
      Smooth.circle(var1, this.vw - margin - 6, 22, 3, this.c(this.step == 0 ? accent : 0x44FFFFFF));
      Smooth.circle(var1, this.vw - margin - 18, 22, 3, this.c(this.step == 0 ? 0x44FFFFFF : accent));
      String sub = this.step == 0
         ? "Pick what opens when you press Right Shift. You can change it any time in the Settings tab."
         : "Client colour tints the Right Shift menu. Logo colour paints the OctoClient octopus in the menus.";
      this.text(var1, fit(sub, MED, this.vw - margin * 2 - 6, 7.2F), MED, xL, 62.0F, 7.2F, MUTED);

      // Left column
      if (this.step == 0) {
         this.drawStyles(var1, xL, boxTop, colW, boxBottom - boxTop, mx, my, accent);
      } else {
         this.drawColors(var1, xL, boxTop, colW, boxBottom - boxTop, mx, my, accent);
      }

      // Real menu preview
      this.drawPreview(var1, xR, boxTop, prevW, boxBottom - boxTop, accent);

      // Caption under the preview
      int capY = footerY - 9;
      float capX = xR + 2.0F;
      if (this.step == 1) {
         capX += this.colorChip(var1, Math.round(capX), capY - 3, this.clientColor, "Client") + 9.0F;
         capX += this.colorChip(var1, Math.round(capX), capY - 3, this.logoColor, "Logo") + 11.0F;
      }

      this.text(var1, this.selected, SEMI, capX, capY, 8.0F, TEXT);
      float nameW = width(this.selected, SEMI, 8.0F);
      float descX = capX + nameW + 5.0F;
      String desc = "·  " + styleDescription(this.selected);
      float descW = width(desc, MED, 7.0F);
      float rightEdge = xR + prevW - 2.0F;
      String message = this.step == 1 ? "Real " + this.selected + " menu" : "← → or click a style";
      float messageW = width(message, MED, 6.6F);
      if (descX + descW + 10.0F < rightEdge - messageW) {
         this.text(var1, desc, MED, descX, capY, 7.0F, MUTED);
      }

      if (descX + descW + 10.0F < rightEdge - messageW || capX + nameW + 10.0F < rightEdge - messageW) {
         this.textRight(var1, message, MED, rightEdge, capY, 6.6F, DIM);
      }

      // Footer buttons
      int by = footerY;
      int bh = 30;
      if (this.step == 0) {
         this.button(var1, "next", "Continue", xL + colW - 122, by, 122, bh, true, mx, my, accent);
      } else {
         this.button(var1, "back", "Back", xL + colW - 122 - 8 - 76, by, 76, bh, false, mx, my, accent);
         this.button(var1, "done", "Done", xL + colW - 122, by, 122, bh, true, mx, my, accent);
      }
   }

   private void drawStyles(GuiGraphics var1, int x, int y, int w, int h, int mx, int my, int accent) {
      int gap = 6;
      int cardH = Math.max(28, (h - gap * (STYLES.length - 1)) / STYLES.length);
      cardH = Math.min(cardH, 54);

      for (int i = 0; i < STYLES.length; i++) {
         String name = STYLES[i];
         int bx = x;
         int by = y + i * (cardH + gap);
         boolean sel = name.equals(this.selected);
         boolean hover = mx >= bx && mx < bx + w && my >= by && my < by + cardH;
         float hv = this.anim("opt:" + name, hover, 12.0F);
         float sv = this.anim("sel:" + name, sel, 12.0F);
         int fill = MenuKit.lerp(MenuKit.lerp(0x14FFFFFF, 0x28FFFFFF, hv), MenuKit.withAlpha(accent, 46), sv);
         int rim = MenuKit.lerp(MenuKit.lerp(0x22FFFFFF, 0x44FFFFFF, hv), MenuKit.withAlpha(accent, 200), sv);
         Smooth.rect(var1, bx, by, w, cardH, 7, this.c(fill));
         Smooth.outline(var1, bx, by, w, cardH, 7, this.c(rim));
         this.text(var1, name, SEMI, bx + 10.0F, by + 18.5F, 8.4F, MenuKit.lerp(MUTED, TEXT, Math.max(hv, sv)));
         if (cardH >= 42) {
            this.text(var1, fit(styleDescription(name), MED, w - 34, 6.0F), MED, bx + 10.0F, by + 30.5F, 6.0F, DIM);
         }

         if (sv > 0.01F) {
            Smooth.circle(var1, bx + w - 11, by + 12, 2, this.c(MenuKit.withAlpha(accent, Math.round(255.0F * sv))));
         }

         this.hit("style", name, bx, by, w, cardH);
      }
   }

   private void drawColors(GuiGraphics var1, int x, int y, int w, int h, int mx, int my, int accent) {
      int sectionH = h / 2;
      this.drawColorSection(var1, x, y, w, sectionH, "client", "CLIENT COLOUR", "Colour of the Right Shift menu", this.clientColor, this.clientHue, accent, mx, my);
      this.drawColorSection(var1, x, y + sectionH, w, sectionH, "logo", "LOGO COLOUR", "Colour of the OctoClient octopus", this.logoColor, this.logoHue, accent, mx, my);
   }

   private void drawColorSection(
      GuiGraphics var1, int x, int y, int w, int h, String id, String label, String note, int color, float hue, int accent, int mx, int my
   ) {
      Smooth.rect(var1, x, y + 2, w, h - 4, 8, this.c(0x12FFFFFF));
      Smooth.outline(var1, x, y + 2, w, h - 4, 8, this.c(0x1FFFFFFF));
      // current colour swatch + hex
      int sw = 18;
      int sx = x + w - 9 - sw;
      int sy = y + 7;
      Smooth.rect(var1, sx - 1, sy - 1, sw + 2, sw + 2, 6, this.c(0x66FFFFFF));
      Smooth.rect(var1, sx, sy, sw, sw, 5, this.c(0xFF000000 | color));
      String hex = String.format("#%06X", color);
      float hw = width(hex, MED, 6.2F);
      this.text(var1, hex, MED, sx - 6.0F - hw, y + 17.0F, 6.2F, MUTED);
      CrispText.draw(var1, label, SEMI, x + 9.0F, y + 17.0F, 5.8F, 0.9F, this.c(0xFFFFFFFF));

      // hue bar
      int hx = x + 9;
      int hy = y + 25;
      int hw2 = w - 18;
      int barH = 8;
      this.hueX = hx;
      this.hueW = hw2;
      if (id.equals("client")) {
         this.clientHueY = hy;
      } else {
         this.logoHueY = hy;
      }
      int segments = 48;

      for (int i = 0; i < segments; i++) {
         int col = 0xFF000000 | hsvToRgb(i * 360.0F / segments, 0.8F, 1.0F);
         int segW = hw2 / segments + 1;
         Smooth.rect(var1, hx + i * hw2 / segments, hy, segW, barH, 0, this.c(col));
      }

      Smooth.outline(var1, hx, hy, hw2, barH, 5, this.c(0x33FFFFFF));
      int knobX = hx + Math.round(hue / 360.0F * (hw2 - 6));
      Smooth.rect(var1, knobX, hy - 2, 6, barH + 4, 3, this.c(0xFFFFFFFF));
      Smooth.outline(var1, knobX, hy - 2, 6, barH + 4, 3, this.c(0xAA0A0B10));
      this.hit("hue", id, hx, hy - 5, hw2, barH + 10);

      // preset swatches
      int count = PRESETS.length;
      int gap = 4;
      int size = Math.max(10, Math.min(14, (w - 18 - gap * (count - 1)) / count));
      int rowW = count * size + gap * (count - 1);
      int px = x + (w - rowW) / 2;
      int py = y + 39;

      for (int i = 0; i < count; i++) {
         int bx = px + i * (size + gap);
         int col = 0xFF000000 | PRESETS[i];
         boolean hover = mx >= bx && mx < bx + size && my >= py && my < py + size;
         boolean current = (color & 0xFFFFFF) == PRESETS[i];
         Smooth.rect(var1, bx, py, size, size, 4, this.c(col));
         Smooth.outline(var1, bx, py, size, size, 4, this.c(hover || current ? 0xFFFFFFFF : 0x33FFFFFF));
         this.hit("preset", id + ":" + i, bx - 1, py - 1, size + 2, size + 2);
      }
   }

   private void drawPreview(GuiGraphics var1, int x, int y, int w, int h, int accent) {
      Smooth.rect(var1, x, y, w, h, 12, this.c(0xCC0B0C11));
      Smooth.outline(var1, x, y, w, h, 12, this.c(0x2AFFFFFF));
      Smooth.glow(var1, x + w / 2, y + h / 2, Math.max(w, h) / 2 + 4, this.c(MenuKit.withAlpha(accent, 22)));
      int idx = styleIndex(this.selected);
      int sw = SHOT_W[idx];
      int sh = SHOT_H[idx];
      float scale = Math.min((w - 6) / (float)sw, (h - 6) / (float)sh);
      int dw = Math.round(sw * scale);
      int dh = Math.round(sh * scale);
      int dx = x + (w - dw) / 2;
      int dy = y + (h - dh) / 2;
      Identifier tex = Identifier.fromNamespaceAndPath("octoclient", "textures/setup/" + KEYS[idx] + ".png");
      var1.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
      var1.pose().pushMatrix();
      var1.pose().translate(dx, dy);
      var1.pose().scale(dw / (float)sw, dh / (float)sh);

      try {
         var1.blit(RenderPipelines.GUI_TEXTURED, tex, 0, 0, 0.0F, 0.0F, sw, sh, sw, sh, this.c(-1));
      } catch (Throwable ignored) {
      }

      var1.pose().popMatrix();
      var1.disableScissor();
   }

   private void button(GuiGraphics var1, String kind, String label, int x, int y, int w, int h, boolean primary, int mx, int my, int accent) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      float hv = this.anim("btn:" + kind, hover, 12.0F);
      if (primary) {
         int fill = MenuKit.lerp(accent, -1, 0.1F + 0.25F * hv);
         Smooth.rect(var1, x, y, w, h, 8, this.c(fill));
         this.textCenter(var1, label, SEMI, x + w / 2.0F, y + 19.5F, 8.4F, 0xFF14151A);
      } else {
         Smooth.rect(var1, x, y, w, h, 8, this.c(MenuKit.lerp(0x1AFFFFFF, 0x30FFFFFF, hv)));
         Smooth.outline(var1, x, y, w, h, 8, this.c(0x33FFFFFF));
         this.textCenter(var1, label, SEMI, x + w / 2.0F, y + 19.5F, 8.0F, TEXT);
      }

      this.hit(kind, "", x, y, w, h);
   }

   private float colorChip(GuiGraphics var1, int x, float baseline, int color, String label) {
      Smooth.circle(var1, x + 4, Math.round(baseline) + 1, 3, this.c(0xFF000000 | color));
      Smooth.ring(var1, x + 4, Math.round(baseline) + 1, 3, this.c(0x55FFFFFF));
      this.text(var1, label, MED, x + 11.0F, baseline, 6.8F, MUTED);
      return 11.0F + width(label, MED, 6.8F);
   }

   private void setClientColor(int rgb, float hue) {
      this.clientColor = rgb & 0xFFFFFF;
      this.clientHue = hue;
      this.clientDirty = true;
      ClientSettings.setAccentRgb(this.clientColor);
      ClientSettings.setMenuButtonAccentRgb(this.clientColor);
      MenuAccent.apply();
      PurxiyBridge.applyAccent(this.clientColor);
   }

   private void setLogoColor(int rgb, float hue) {
      this.logoColor = rgb & 0xFFFFFF;
      this.logoHue = hue;
      this.logoDirty = true;
      ClientSettings.setLogoColorRgb(this.logoColor);
      PurxiyBridge.applyLogo(this.logoColor);
   }

   private void setHueFromMouse(String id, double mx) {
      float hue = (float)Math.max(0.0, Math.min(1.0, (mx - this.hueX) / Math.max(1, this.hueW - 6))) * 360.0F;
      int rgb = hsvToRgb(hue, 0.8F, 1.0F);
      if (id.equals("client")) {
         this.setClientColor(rgb, hue);
      } else {
         this.setLogoColor(rgb, hue);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (this.closing) {
         return true;
      }

      double mx = var1.x() / this.z;
      double my = var1.y() / this.z;
      if (var1.button() == 0) {
         for (SetupHit hit : this.hits) {
            if (hit.contains(mx, my)) {
               switch (hit.kind) {
                  case "style":
                     if (!hit.value.equals(this.selected)) {
                        this.selected = hit.value;
                        UiSounds.click();
                     }
                     break;
                  case "next":
                     this.step = 1;
                     UiSounds.click();
                     break;
                  case "back":
                     this.step = 0;
                     UiSounds.click();
                     break;
                  case "done":
                     this.finish();
                     break;
                  case "hue":
                     this.draggingHue = true;
                     this.dragId = hit.value;
                     this.setHueFromMouse(hit.value, mx);
                     break;
                  case "preset":
                     String[] parts = hit.value.split(":");
                     int index = Integer.parseInt(parts[1]);
                     int rgb = PRESETS[Math.max(0, Math.min(PRESETS.length - 1, index))];
                     float hue = hueOf(rgb);
                     if (parts[0].equals("client")) {
                        this.setClientColor(rgb, hue);
                     } else {
                        this.setLogoColor(rgb, hue);
                     }

                     UiSounds.click();
               }

               return true;
            }
         }
      }

      return super.mouseClicked(var1, var2);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent var1, double var3, double var5) {
      if (this.draggingHue) {
         this.setHueFromMouse(this.dragId, var1.x() / this.z);
         return true;
      }

      return super.mouseDragged(var1, var3, var5);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent var1) {
      if (this.draggingHue) {
         this.draggingHue = false;
         return true;
      }

      return super.mouseReleased(var1);
   }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (this.closing) {
         return true;
      }

      int key = var1.key();
      if (key == 256) {
         if (this.step == 1) {
            this.step = 0;
            UiSounds.click();
         } else {
            this.finish();
         }

         return true;
      }

      if (key == 257 || key == 335) {
         if (this.step == 0) {
            this.step = 1;
            UiSounds.click();
         } else {
            this.finish();
         }

         return true;
      }

      if (this.step == 0 && (key == 262 || key == 263)) {
         int index = styleIndex(this.selected);
         index = (index + (key == 262 ? 1 : STYLES.length - 1)) % STYLES.length;
         this.selected = STYLES[index];
         UiSounds.click();
         return true;
      }

      return super.keyPressed(var1);
   }

   private void finish() {
      if (this.finished) {
         return;
      }

      this.finished = true;
      ClientSettings.setRshiftMenuStyle(this.selected);
      PurxiyBridge.syncMenuStyle(this.selected);
      if (this.clientDirty) {
         ClientSettings.setAccentRgb(this.clientColor);
         ClientSettings.setMenuButtonAccentRgb(this.clientColor);
         MenuAccent.apply();
         PurxiyBridge.applyAccent(this.clientColor);
      }

      if (this.logoDirty) {
         ClientSettings.setLogoColorRgb(this.logoColor);
         PurxiyBridge.applyLogo(this.logoColor);
      }

      if (this.clientDirty || this.logoDirty) {
         PurxiyBridge.saveConfig();
      }

      markDone();
      ConfigManager.save();
      UiSounds.close();
      this.closing = true;
   }

   private float anim(String key, boolean on, float speed) {
      float value = MenuKit.approach(this.anims.getOrDefault(key, on ? 1.0F : 0.0F), on ? 1.0F : 0.0F, speed, this.delta);
      this.anims.put(key, value);
      return value;
   }

   private int c(int color) {
      return MenuKit.alpha(color, this.alpha);
   }

   private void text(GuiGraphics var1, String value, String font, float x, float baseline, float size, int color) {
      CrispText.draw(var1, value, font, x, baseline, size, 0.0F, this.c(color));
   }

   private void textCenter(GuiGraphics var1, String value, String font, float cx, float baseline, float size, int color) {
      this.text(var1, value, font, cx - width(value, font, size) / 2.0F, baseline, size, color);
   }

   private void textRight(GuiGraphics var1, String value, String font, float right, float baseline, float size, int color) {
      this.text(var1, value, font, right - width(value, font, size), baseline, size, color);
   }

   private static float width(String value, String font, float size) {
      return CrispText.width(value, font, size, 0.0F);
   }

   private static String fit(String value, String font, float maxWidth, float size) {
      if (value != null && !(maxWidth < 8.0F)) {
         if (width(value, font, size) <= maxWidth) {
            return value;
         }

         String cut = value;

         while (cut.length() > 1 && width(cut + "...", font, size) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
         }

         return cut.stripTrailing() + "...";
      } else {
         return "";
      }
   }

   private void hit(String kind, String value, float x, float y, float w, float h) {
      this.hits.add(new SetupHit(kind, value, x, y, w, h));
   }

   private record SetupHit(String kind, String value, float x, float y, float w, float h) {
      boolean contains(double mx, double my) {
         return mx >= this.x && my >= this.y && mx < this.x + this.w && my < this.y + this.h;
      }
   }
}
