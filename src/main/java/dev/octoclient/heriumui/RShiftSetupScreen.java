package dev.octoclient.heriumui;

import dev.octoclient.config.ConfigManager;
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
import net.minecraft.network.chat.Component;

/**
 * First-start setup in the style of the Purxiy welcome popup.
 * The player picks which menu opens with Right Shift and sees a live preview.
 */
public final class RShiftSetupScreen extends Screen {
   private static final String MARKER = "octoclient.setup-done";
   private static final String[] STYLES = new String[]{"Herium", "Corz", "OctoClient", "Purxiy", "Purxiy Screen"};
   private static final String SEMI = "geist-semibold.ttf";
   private static final String MED = "geist-medium.ttf";
   private static final int TEXT = 0xFFF4F4F5;
   private static final int MUTED = 0xFF8E9199;
   private static final int DIM = 0xFF5D6068;

   private final Screen parent;
   private String selected;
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
      Smooth.glow(var1, Math.round(this.vw * 0.5F), Math.round(this.vh * 0.32F), Math.round(this.vw * 0.33F), this.c(MenuKit.withAlpha(accent, 44)));
      Smooth.glow(var1, Math.round(this.vw * 0.5F), Math.round(this.vh * 0.86F), Math.round(this.vw * 0.3F), this.c(MenuKit.withAlpha(0x6C63F5, 22)));
      this.drawContent(var1, mx, my, accent);
      var1.pose().popMatrix();
   }

   private void drawContent(GuiGraphics var1, int mx, int my, int accent) {
      int colW = Math.min(640, this.vw - 48);
      int cx = this.vw / 2;
      int x0 = cx - colW / 2;
      int previewH = Math.max(74, Math.min(220, this.vh - 196));
      int block = 116 + previewH + 65;
      int y0 = Math.max(10, (this.vh - block) / 2);

      // Header
      String eyebrow = "OCTOCLIENT SETUP";
      float ew = CrispText.width(eyebrow, SEMI, 6.2F, 1.4F);
      CrispText.draw(
         var1, eyebrow, SEMI, cx - ew / 2.0F, y0 + 7.0F, 6.2F, 1.4F, this.c(MenuKit.withAlpha(accent, 255))
      );
      String title = "Choose your menu";
      float tw = width(title, SEMI, 18.5F);
      this.text(var1, title, SEMI, cx - tw / 2.0F, y0 + 31.0F, 18.5F, TEXT);
      this.text(
         var1,
         fit("Pick what opens when you press Right Shift. You can change it any time in the Settings tab.", MED, colW - 20, 7.2F),
         MED,
         cx - width(fit("Pick what opens when you press Right Shift. You can change it any time in the Settings tab.", MED, colW - 20, 7.2F), MED, 7.2F) / 2.0F,
         y0 + 47.0F,
         7.2F,
         MUTED
      );

      // Style options
      int gap = 8;
      int optW = (colW - gap * (STYLES.length - 1)) / STYLES.length;
      int optH = 44;
      int oy = y0 + 60;

      for (int i = 0; i < STYLES.length; i++) {
         String name = STYLES[i];
         int bx = x0 + i * (optW + gap);
         int by = oy;
         boolean sel = name.equals(this.selected);
         boolean hover = mx >= bx && mx < bx + optW && my >= by && my < by + optH;
         float hv = this.anim("opt:" + name, hover, 12.0F);
         float sv = this.anim("sel:" + name, sel, 12.0F);
         int fill = MenuKit.lerp(MenuKit.lerp(0x14FFFFFF, 0x28FFFFFF, hv), MenuKit.withAlpha(accent, 46), sv);
         int rim = MenuKit.lerp(MenuKit.lerp(0x22FFFFFF, 0x44FFFFFF, hv), MenuKit.withAlpha(accent, 200), sv);
         Smooth.rect(var1, bx, by, optW, optH, 7, this.c(fill));
         Smooth.outline(var1, bx, by, optW, optH, 7, this.c(rim));
         this.textCenter(var1, name, SEMI, bx + optW / 2.0F, by + 19.0F, 8.0F, MenuKit.lerp(MUTED, TEXT, Math.max(hv, sv)));
         this.textCenter(var1, fit(styleDescription(name), MED, optW - 10, 5.8F), MED, bx + optW / 2.0F, by + 32.0F, 5.8F, DIM);
         if (sv > 0.01F) {
            Smooth.circle(var1, bx + optW - 10, by + 10, 2, this.c(MenuKit.withAlpha(accent, Math.round(255.0F * sv))));
         }

         this.hit("style", name, bx, by, optW, optH);
      }

      // Preview box
      int px = x0;
      int py = oy + optH + 14;
      int pw = colW;
      Smooth.rect(var1, px, py, pw, previewH, 12, this.c(0xCC0B0C11));
      Smooth.outline(var1, px, py, pw, previewH, 12, this.c(0x2AFFFFFF));
      var1.enableScissor(px + 1, py + 1, px + pw - 1, py + previewH - 1);
      this.drawMock(var1, px + 14, py + 8, pw - 28, previewH - 16, accent);
      var1.disableScissor();

      // Caption
      int cy = py + previewH + 15;
      this.text(var1, this.selected, SEMI, x0 + 4.0F, cy, 8.0F, TEXT);
      float nameW = width(this.selected, SEMI, 8.0F);
      this.text(var1, "·  " + styleDescription(this.selected), MED, x0 + 4.0F + nameW + 5.0F, cy, 7.0F, MUTED);
      String hint = "Use ← → or click a style";
      this.textRight(var1, hint, MED, x0 + colW - 4.0F, cy - 0.5F, 6.6F, DIM);

      // Continue button
      int by = cy + 13;
      int bh = 30;
      int bw = 122;
      int bx = x0 + colW - bw;
      boolean hover = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
      float hv = this.anim("continue", hover, 12.0F);
      int btnFill = MenuKit.lerp(accent, -1, 0.1F + 0.25F * hv);
      Smooth.rect(var1, bx, by, bw, bh, 8, this.c(btnFill));
      this.textCenter(var1, "Continue", SEMI, bx + bw / 2.0F, by + 19.5F, 8.4F, 0xFF14151A);
      this.text(var1, "Press Enter to continue", MED, x0 + 4.0F, by + 19.0F, 6.8F, DIM);
      this.hit("continue", "", bx, by, bw, bh);
   }

   private void drawMock(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      switch (this.selected) {
         case "Corz":
            this.mockCorz(var1, rx, ry, rw, rh, accent);
            break;
         case "OctoClient":
            this.mockOcto(var1, rx, ry, rw, rh, accent);
            break;
         case "Purxiy":
            this.mockPurxiy(var1, rx, ry, rw, rh, accent);
            break;
         case "Purxiy Screen":
            this.mockPurxiyScreen(var1, rx, ry, rw, rh, accent);
            break;
         default:
            this.mockHerium(var1, rx, ry, rw, rh, accent);
      }
   }

   private void mockHerium(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      int pw = Math.max(180, rw - 110);
      int ph = Math.max(90, rh - 18);
      int px = rx + (rw - pw) / 2;
      int py = ry + (rh - ph) / 2;
      Smooth.glow(var1, px + pw / 2, py + ph / 2, Math.max(pw, ph) / 2 + 6, this.c(MenuKit.withAlpha(accent, 30)));
      Smooth.rect(var1, px, py, pw, ph, 8, this.c(0xE00C0D12));
      Smooth.outline(var1, px, py, pw, ph, 8, this.c(0x33FFFFFF));
      Smooth.circle(var1, px + 10, py + 10, 2, this.c(accent));
      this.text(var1, "OctoClient", SEMI, px + 15.0F, py + 12.0F, 5.6F, TEXT);
      int tabsX = px + pw / 2 - 38;
      Smooth.rect(var1, tabsX, py + 5, 26, 9, 4, this.c(0x2EFFFFFF));
      Smooth.rect(var1, tabsX + 29, py + 5, 18, 9, 4, this.c(0x14FFFFFF));
      Smooth.rect(var1, tabsX + 50, py + 5, 20, 9, 4, this.c(0x14FFFFFF));
      Smooth.rect(var1, px + pw - 46, py + 5, 38, 9, 4, this.c(0x1FFFFFFF));
      var1.fill(px + 1, py + 19, px + pw - 1, py + 20, this.c(0x26FFFFFF));
      int sideW = Math.round(pw * 0.22F);

      for (int i = 0; i < 7; i++) {
         int sy = py + 25 + i * 13;
         if (sy + 8 > py + ph) {
            break;
         }

         boolean sel = i == 0;
         if (sel) {
            Smooth.rect(var1, px + 6, sy - 1, sideW - 10, 11, 4, this.c(MenuKit.withAlpha(accent, 44)));
         }

         Smooth.rect(var1, px + 10, sy + 2, 6, 6, 2, this.c(sel ? accent : 0x55FFFFFF));
         Smooth.rect(var1, px + 20, sy + 3, 26 - i % 3 * 4, 3, 1, this.c(sel ? 0xCCFFFFFF : 0x44FFFFFF));
         Smooth.rect(var1, px + sideW - 10, sy + 3, 8, 3, 1, this.c(0x33FFFFFF));
      }

      int divX = px + sideW + 4;
      if (divX < px + pw - 4) {
         var1.fill(divX, py + 20, divX + 1, py + ph - 1, this.c(0x22FFFFFF));
      }

      int mx0 = px + sideW + 9;
      int mainW = pw - sideW - 17;
      if (mainW < 40) {
         return;
      }

      Smooth.rect(var1, mx0, py + 25, Math.round(mainW * 0.42F), 9, 4, this.c(0x1AFFFFFF));
      Smooth.circle(var1, mx0 + 8, py + 29, 1, this.c(0x55FFFFFF));
      int cw = (mainW - 6) / 2;
      int ch = 26;

      for (int r = 0; r < 4; r++) {
         for (int c = 0; c < 2; c++) {
            int cx0 = mx0 + c * (cw + 6);
            int cy0 = py + 40 + r * (ch + 5);
            if (cy0 + ch > py + ph - 6) {
               continue;
            }

            boolean first = r == 0 && c == 0;
            Smooth.rect(var1, cx0, cy0, cw, ch, 6, this.c(first ? MenuKit.withAlpha(accent, 30) : 0x14FFFFFF));
            Smooth.outline(var1, cx0, cy0, cw, ch, 6, this.c(first ? MenuKit.withAlpha(accent, 120) : 0x1FFFFFFF));
            Smooth.rect(var1, cx0 + 8, cy0 + 8, 9, 9, 3, this.c(first ? accent : 0x66FFFFFF));
            Smooth.rect(var1, cx0 + 22, cy0 + 8, Math.round(cw * 0.34F), 3, 1, this.c(0xCCFFFFFF));
            Smooth.rect(var1, cx0 + 22, cy0 + 14, Math.round(cw * 0.5F), 2, 1, this.c(0x44FFFFFF));
            Smooth.rect(var1, cx0 + cw - 21, cy0 + 10, 13, 6, 3, this.c(r == 0 ? accent : 0x2EFFFFFF));
         }
      }
   }

   private void mockCorz(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      int pw = Math.max(180, rw - 150);
      int ph = Math.max(90, rh - 22);
      int px = rx + (rw - pw) / 2;
      int py = ry + (rh - ph) / 2;
      Smooth.glow(var1, px + pw / 2, py + ph / 2, Math.max(pw, ph) / 2 + 6, this.c(MenuKit.withAlpha(accent, 28)));
      Smooth.rect(var1, px, py, pw, ph, 9, this.c(0xE60D0E13));
      Smooth.outline(var1, px, py, pw, ph, 9, this.c(0x33FFFFFF));
      Smooth.circle(var1, px + 11, py + 10, 2, this.c(accent));
      this.text(var1, "Corz", SEMI, px + 17.0F, py + 12.0F, 6.0F, TEXT);
      int[] dots = new int[]{0xFF8B5CF6, 0xFFEC4899, 0xFF22C55E, 0xFFF59E0B};
      for (int i = 0; i < dots.length; i++) {
         Smooth.circle(var1, px + pw - 46 + i * 9, py + 9, 2, this.c(dots[i]));
      }

      var1.fill(px + 1, py + 19, px + pw - 1, py + 20, this.c(0x26FFFFFF));
      int sideW = Math.round(pw * 0.22F);
      for (int i = 0; i < 6; i++) {
         int sy = py + 27 + i * 14;
         if (sy + 8 > py + ph) {
            break;
         }

         boolean sel = i == 1;
         if (sel) {
            Smooth.rect(var1, px + 5, sy - 2, sideW - 9, 12, 5, this.c(0x1FFFFFFF));
         }

         Smooth.rect(var1, px + 8, sy, 2, 8, 1, this.c(sel ? accent : 0x44FFFFFF));
         Smooth.rect(var1, px + 15, sy + 1, 30 - i % 3 * 5, 3, 1, this.c(sel ? 0xF2FFFFFF : 0x55FFFFFF));
         Smooth.rect(var1, px + 15, sy + 6, 18, 2, 1, this.c(0x33FFFFFF));
      }

      int divX = px + sideW + 4;
      if (divX < px + pw - 4) {
         var1.fill(divX, py + 20, divX + 1, py + ph - 1, this.c(0x22FFFFFF));
      }

      int mx0 = px + sideW + 10;
      int mainW = pw - sideW - 20;
      if (mainW < 40) {
         return;
      }

      for (int r = 0; r < 4; r++) {
         int cy0 = py + 26 + r * (26 + 5);
         if (cy0 + 26 > py + ph - 6) {
            break;
         }

         Smooth.rect(var1, mx0, cy0, mainW, 26, 7, this.c(r == 1 ? 0x22FFFFFF : 0x12FFFFFF));
         Smooth.outline(var1, mx0, cy0, mainW, 26, 7, this.c(0x1FFFFFFF));
         Smooth.rect(var1, mx0 + 2, cy0 + 7, 3, 12, 2, this.c(r == 0 ? accent : 0x55FFFFFF));
         Smooth.rect(var1, mx0 + 13, cy0 + 8, Math.round(mainW * 0.3F), 3, 1, this.c(0xCCFFFFFF));
         Smooth.rect(var1, mx0 + 13, cy0 + 14, Math.round(mainW * 0.5F), 2, 1, this.c(0x44FFFFFF));
         Smooth.rect(var1, mx0 + mainW - 22, cy0 + 10, 13, 6, 3, this.c(r == 1 ? accent : 0x2EFFFFFF));
      }
   }

   private void mockOcto(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      int cx = rx + rw / 2;
      int cy = ry + rh / 2 - 6;
      int radius = Math.max(30, Math.min(rw, rh) / 4);
      Smooth.glow(var1, cx, cy, radius + 34, this.c(MenuKit.withAlpha(accent, 46)));
      Smooth.circle(var1, cx, cy, Math.max(14, radius / 2), this.c(0xDD12131A));
      Smooth.ring(var1, cx, cy, Math.max(14, radius / 2), this.c(MenuKit.withAlpha(accent, 210)));
      Smooth.circle(var1, cx, cy, 5, this.c(0xFFFFFFFF));
      Smooth.circle(var1, cx + 4, cy - 3, 2, this.c(MenuKit.withAlpha(accent, 255)));

      for (int i = 0; i < 10; i++) {
         double a = Math.PI * 2.0 * i / 10.0 - Math.PI / 2.0;
         int sx = cx + (int)Math.round(Math.cos(a) * radius);
         int sy = cy + (int)Math.round(Math.sin(a) * radius);
         boolean hot = i == 0 || i == 4;
         Smooth.circle(var1, sx, sy, 8, this.c(hot ? MenuKit.withAlpha(accent, 70) : 0x1FFFFFFF));
         Smooth.ring(var1, sx, sy, 8, this.c(hot ? MenuKit.withAlpha(accent, 200) : 0x38FFFFFF));
         Smooth.circle(var1, sx, sy, 2, this.c(hot ? accent : 0x99FFFFFF));
      }

      Smooth.rect(var1, rx + 14, ry + 12, 40, 10, 5, this.c(0x1FFFFFFF));
      Smooth.rect(var1, rx + 20, ry + 16, 20, 2, 1, this.c(0x77FFFFFF));
      int pillW = 44;
      Smooth.rect(var1, rx + rw - 14 - pillW, ry + 12, pillW, 10, 5, this.c(0x1FFFFFFF));
      Smooth.circle(var1, rx + rw - 14 - pillW + 8, ry + 17, 1, this.c(accent));
      Smooth.rect(var1, rx + rw - 14 - pillW + 13, ry + 16, 22, 2, 1, this.c(0x88FFFFFF));
      this.textCenter(var1, "OctoClient", SEMI, cx, cy + radius + 26.0F, 8.0F, TEXT);
      this.textCenter(var1, "Classic orbit dashboard", MED, cx, cy + radius + 38.0F, 6.2F, DIM);
   }

   private void mockPurxiy(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      int pw = Math.max(190, rw - 70);
      int ph = Math.max(90, rh - 18);
      int px = rx + (rw - pw) / 2;
      int py = ry + (rh - ph) / 2;
      Smooth.glow(var1, px + pw / 2, py + ph / 2, Math.max(pw, ph) / 2 + 6, this.c(MenuKit.withAlpha(accent, 26)));
      Smooth.rect(var1, px, py, pw, ph, 8, this.c(0xE60C0D12));
      Smooth.outline(var1, px, py, pw, ph, 8, this.c(0x33FFFFFF));
      Smooth.rect(var1, px + 1, py + 1, 26, ph - 2, 8, this.c(0x14FFFFFF));
      for (int i = 0; i < 5; i++) {
         int sy = py + 16 + i * 20;
         if (sy + 8 > py + ph - 4) {
            break;
         }

         boolean sel = i == 1;
         Smooth.circle(var1, px + 14, sy, 5, this.c(sel ? accent : 0x22FFFFFF));
         if (sel) {
            Smooth.ring(var1, px + 14, sy, 6, this.c(MenuKit.withAlpha(accent, 140)));
         }
      }

      int lx = px + 36;
      int listW = Math.round(pw * 0.25F);
      this.text(var1, "Purxiy", SEMI, lx + 2.0F, py + 15.0F, 6.2F, TEXT);
      Smooth.rect(var1, lx + 2, py + 22, listW - 8, 8, 4, this.c(0x1AFFFFFF));

      for (int i = 0; i < 6; i++) {
         int sy = py + 36 + i * 13;
         if (sy + 8 > py + ph - 6) {
            break;
         }

         boolean sel = i == 0;
         if (sel) {
            Smooth.rect(var1, lx - 2, sy - 2, listW - 4, 11, 4, this.c(MenuKit.withAlpha(accent, 40)));
         }

         Smooth.rect(var1, lx + 2, sy + 2, 5, 5, 2, this.c(sel ? accent : 0x55FFFFFF));
         Smooth.rect(var1, lx + 11, sy + 3, listW - 34, 3, 1, this.c(sel ? 0xCCFFFFFF : 0x44FFFFFF));
      }

      int gx = lx + listW + 4;
      int gw = pw - (gx - px) - 12;
      if (gw < 50) {
         return;
      }

      int cw = (gw - 10) / 3;
      int ch = 32;
      int[] palette = new int[]{accent, 0xFF22C55E, 0xFFF59E0B, 0xFFEC4899, 0xFF38BDF8, 0xFFA855F7};

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 3; c++) {
            int cx0 = gx + c * (cw + 5);
            int cy0 = py + 26 + r * (ch + 5);
            if (cy0 + ch > py + ph - 6) {
               continue;
            }

            Smooth.rect(var1, cx0, cy0, cw, ch, 6, this.c(0x14FFFFFF));
            Smooth.outline(var1, cx0, cy0, cw, ch, 6, this.c(0x22FFFFFF));
            Smooth.circle(var1, cx0 + cw / 2, cy0 + 12, 6, this.c(MenuKit.withAlpha(palette[(r * 3 + c) % palette.length], 190)));
            Smooth.rect(var1, cx0 + cw / 2 - 10, cy0 + 23, 20, 2, 1, this.c(0x77FFFFFF));
         }
      }
   }

   private void mockPurxiyScreen(GuiGraphics var1, int rx, int ry, int rw, int rh, int accent) {
      int pw = Math.max(190, rw - 70);
      int ph = Math.max(90, rh - 18);
      int px = rx + (rw - pw) / 2;
      int py = ry + (rh - ph) / 2;
      Smooth.glow(var1, px + pw / 2, py + ph / 2, Math.max(pw, ph) / 2 + 6, this.c(MenuKit.withAlpha(accent, 26)));
      Smooth.rect(var1, px, py, pw, ph, 8, this.c(0xE60C0D12));
      Smooth.outline(var1, px, py, pw, ph, 8, this.c(0x33FFFFFF));
      this.text(var1, "Purxiy", SEMI, px + 16.0F, py + 20.0F, 9.0F, TEXT);
      Smooth.rect(var1, px + 16, py + 25, 34, 2, 1, this.c(accent));
      Smooth.rect(var1, px + pw - 58, py + 10, 44, 9, 4, this.c(0x1FFFFFFF));
      Smooth.circle(var1, px + pw - 24, py + 14, 2, this.c(0x77FFFFFF));
      int gw = pw - 32;
      int cw = (gw - 18) / 4;
      int ch = Math.min(44, (ph - 46) / 2 - 6);
      if (ch < 16) {
         return;
      }

      int[] palette = new int[]{accent, 0xFF22C55E, 0xFFF59E0B, 0xFFEC4899, 0xFF38BDF8, 0xFFA855F7, 0xFFEF4444, 0xFF14B8A6};

      for (int r = 0; r < 2; r++) {
         for (int c = 0; c < 4; c++) {
            int cx0 = px + 16 + c * (cw + 6);
            int cy0 = py + 34 + r * (ch + 6);
            if (cy0 + ch > py + ph - 6) {
               continue;
            }

            Smooth.rect(var1, cx0, cy0, cw, ch, 7, this.c(0x16FFFFFF));
            Smooth.outline(var1, cx0, cy0, cw, ch, 7, this.c(0x22FFFFFF));
            Smooth.circle(var1, cx0 + 12, cy0 + 13, 5, this.c(MenuKit.withAlpha(palette[r * 4 + c], 200)));
            Smooth.rect(var1, cx0 + 8, cy0 + ch - 10, cw - 16, 2, 1, this.c(0x88FFFFFF));
            Smooth.rect(var1, cx0 + 8, cy0 + ch - 6, Math.round((cw - 16) * 0.6F), 2, 1, this.c(0x33FFFFFF));
         }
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
               if (hit.kind.equals("style")) {
                  if (!hit.value.equals(this.selected)) {
                     this.selected = hit.value;
                     UiSounds.click();
                  }
               } else if (hit.kind.equals("continue")) {
                  this.finish();
               }

               return true;
            }
         }
      }

      return super.mouseClicked(var1, var2);
   }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (this.closing) {
         return true;
      }

      int key = var1.key();
      if (key == 256 || key == 257 || key == 335) {
         this.finish();
         return true;
      }

      if (key == 262 || key == 263) {
         int index = 0;

         for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equals(this.selected)) {
               index = i;
               break;
            }
         }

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
