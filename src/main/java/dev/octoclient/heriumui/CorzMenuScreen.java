package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.OctoClient;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.settings.ClientSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

/**
 * Corz menu style of the Right Shift menu.
 * Layout and animations follow the CorzClient RShift menu: 620x360 panel, left icon sidebar,
 * search bar and two-column module cards with inline settings. Only OctoClient modules are shown.
 */
public final class CorzMenuScreen extends Screen {
   private static final int PW = 620;
   private static final int PH = 360;
   private static final int PR = 12;
   private static final int SIDE_X = 6;
   private static final int SIDE_Y = 6;
   private static final int SIDE_W = 128;
   private static final int SIDE_H = 348;
   private static final int CONT_X = 140;
   private static final int CONT_Y = 6;
   private static final int CONT_W = 474;
   private static final int SEARCH_H = 28;
   private static final int GRID_OFS = 38;
   private static final int GRID_H = 316;
   private static final int CARD_H = 44;
   private static final int CARD_GAP = 4;
   private static final int CARD_W = (CONT_W - CARD_GAP) / 2;
   private static final int SIDE_ROWS_Y = 43;
   private static final int SIDE_PITCH = 21;
   private static final int SIDE_ROW_H = 19;

   private static final int TEXT = -723723;
   private static final int MUTED = -7630437;
   private static final int DIM = -10724252;

   private static final ExactImage OCTO = new ExactImage("textures/brand/octoclient.png");
   private static final ExactImage SEARCH_ICON = new ExactImage("textures/corz/search.png");
   private static final ExactImage CHECK_ICON = new ExactImage("textures/corz/check.png");
   private static final ExactImage LOCK_ICON = new ExactImage("textures/corz/lock.png");

   private static final HCategory[] CATS = new HCategory[]{
      HCategory.ALL, HCategory.COMBAT, HCategory.MOVEMENT, HCategory.RENDER, HCategory.PLAYER,
      HCategory.WORLD, HCategory.UTILITY, HCategory.HUD, HCategory.COSMETICS, HCategory.CLIENT, HCategory.SECRET
   };
   private static final String[] CAT_ICONS = new String[]{
      "misc", "combat", "movement", "visual", "socials", "network", "command", "info", "star", "configs", "lock"
   };
   private static final ExactImage[] SIDE_ICONS = new ExactImage[CATS.length + 2];

   static {
      for (int i = 0; i < CATS.length; i++) {
         SIDE_ICONS[i] = new ExactImage("textures/corz/" + CAT_ICONS[i] + ".png");
      }
      SIDE_ICONS[CATS.length] = new ExactImage("textures/corz/theme.png");
      SIDE_ICONS[CATS.length + 1] = new ExactImage("textures/corz/settings.png");
   }

   private enum Page {
      MODULES,
      THEME,
      SETTINGS
   }

   private static final class CardPos {
      final HModule module;
      final float x;
      final float y;
      final float w;
      final float h;
      final float expand;
      final float paneH;

      CardPos(HModule module, float x, float y, float w, float h, float expand, float paneH) {
         this.module = module;
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
         this.expand = expand;
         this.paneH = paneH;
      }
   }

   private record Hit(String kind, float x, float y, float w, float h, Object target) {
      boolean contains(double mx, double my) {
         return mx >= this.x && my >= this.y && mx < this.x + this.w && my < this.y + this.h;
      }
   }

   private final Screen parent;
   private final HeriumPane pane = new HeriumPane();
   private final List<Hit> hits = new ArrayList<>();
   private final Map<String, Float> anims = new HashMap<>();
   private final Map<String, Long> born = new HashMap<>();
   private final List<CardPos> cards = new ArrayList<>();

   private Page page = Page.MODULES;
   private static HCategory category = HCategory.ALL;

   public boolean isSecretTabOpen() {
      return this.page == Page.MODULES && category == HCategory.SECRET;
   }
   private List<HModule> modules = new ArrayList<>();
   private HCategory builtCategory;
   private String builtSearch = "";
   private boolean builtLocked;
   private HModule selected;
   private HModule binding;
   private String search = "";
   private boolean searchActive;
   private long swallowUntil;

   private float scroll;
   private float scrollTarget;
   private float content;
   private float maxScroll;
   private float gridX;
   private float gridY;
   private float gridW;
   private float gridH;

   private int wx;
   private int wy;
   private int vw;
   private int vh;
   private float z = 1.0F;
   private float panelScale = 1.0F;
   private long lastFrame = System.nanoTime();
   private long openStart = System.nanoTime();
   private long lastScrollNanos;
   private long pageBorn = System.nanoTime();
   private long builtPageBorn;
   private float delta;
   private float open;
   private float alpha;
   private float localAlpha = 1.0F;
   private boolean closing;
   private boolean highlightInit;
   private float highlightY;
   private String tooltip;

   private float paneX;
   private float paneY;
   private float paneW;
   private float paneH;
   private HModule paneModule;
   private float borderAnim;

   public CorzMenuScreen() {
      this(null, false);
   }

   public CorzMenuScreen(Screen parent) {
      this(parent, false);
   }

   public CorzMenuScreen(Screen parent, boolean openSecret) {
      super(Component.literal("Corz"));
      this.parent = parent;
      this.page = Page.MODULES;
      this.searchActive = true;
      this.openStart = System.nanoTime();
      this.pageBorn = System.nanoTime();
      if (openSecret && SecretTabUnlock.isUnlocked()) {
         category = HCategory.SECRET;
      }
   }

   public void openSettings(HModule module) {
      this.page = Page.MODULES;
      this.selected = module;
      this.pane.show(module);
      this.scrollTarget = 0.0F;
      this.scroll = 0.0F;
      this.born.clear();
      this.modules = new ArrayList<>();
   }

   public void openSettingsTab() {
      this.switchPage(Page.SETTINGS);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   protected void init() {
      this.layout();
      this.pane.show(this.selected);
   }

   @Override
   public void removed() {
      ConfigManager.save();
   }

   private void layout() {
      float fit = Math.min(this.width / (float)(PW + 28), this.height / (float)(PH + 28));
      float size = ClientSettings.rshiftMenuSize();
      this.z = Math.max(0.35F, Math.min(size, fit));
      this.vw = Math.round(this.width / this.z);
      this.vh = Math.round(this.height / this.z);
      this.wx = (this.vw - PW) / 2;
      this.wy = (this.vh - PH) / 2;
      this.gridX = this.wx + CONT_X;
      this.gridY = this.wy + CONT_Y + GRID_OFS;
      this.gridW = CONT_W;
      this.gridH = GRID_H;
   }

   public void onClose() {
      if (!this.closing) {
         this.pane.commit();
         this.binding = null;
         this.closing = true;
         UiSounds.close();
      }
   }

   private void switchPage(Page next) {
      this.pane.commit();
      this.pane.show(null);
      this.selected = null;
      this.binding = null;
      this.page = next;
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
      this.pageBorn = System.nanoTime();
      this.born.clear();
      this.modules = new ArrayList<>();
      UiSounds.click();
   }

   private float anim(String tag, Object target, boolean on, float speed) {
      String key = tag + "|" + (target instanceof HModule module ? module.name : String.valueOf(target));
      float current = this.anims.getOrDefault(key, on ? 1.0F : 0.0F);
      float next = MenuKit.approach(current, on ? 1.0F : 0.0F, speed, this.delta);
      this.anims.put(key, next);
      return next;
   }

   private int c(int color) {
      return MenuKit.alpha(color, this.alpha * this.localAlpha);
   }

   private void text(GuiGraphics context, String value, String font, float x, float y, float size, int color) {
      CrispText.draw(context, value, font, x, y, size, 0.0F, this.c(color));
   }

   private void textA(GuiGraphics context, String value, String font, float x, float y, float size, int color, float opacity) {
      CrispText.draw(context, value, font, x, y, size, 0.0F, this.c(MenuKit.alpha(color, opacity)));
   }

   private static float width(String value, String font, float size) {
      return CrispText.width(value, font, size, 0.0F);
   }

   private static float clamp01(float value) {
      return value < 0.0F ? 0.0F : (value > 1.0F ? 1.0F : value);
   }

   private static float cubicOut(float t) {
      t = clamp01(t);
      float f = 1.0F - t;
      return 1.0F - f * f * f;
   }

   private static float intro(long bornAt, long now, int index, float stepMs) {
      if (bornAt <= 0L) {
         return 1.0F;
      }
      double elapsed = (double)(now - bornAt) / 1000000.0 - index * stepMs;
      return cubicOut((float)(elapsed / 200.0));
   }

   private void hit(String kind, float x, float y, float w, float h, Object target) {
      if (w > 0.0F && h > 0.0F) {
         this.hits.add(new Hit(kind, x, y, w, h, target));
      }
   }

   private Hit hitAt(double mx, double my) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit hit = this.hits.get(i);
         if (hit.contains(mx, my)) {
            return hit;
         }
      }
      return null;
   }

   private long lastDebugLog;

   private static void dbg(String msg) {
      try {
         Path dir = FabricLoader.getInstance().getConfigDir();
         Files.writeString(dir.resolve("octoclient-corz-debug.log"), msg + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (Throwable ignored) {
      }
   }

   private static int onAccent() {
      int accent = CorzTheme.accent();
      int lum = ((accent >> 16 & 0xFF) * 3 + (accent >> 8 & 0xFF) * 6 + (accent & 0xFF)) / 10;
      return lum > 150 ? -15856110 : -1;
   }

   private static float lighten(int from, int to, float t) {
      return MenuKit.lerp(from, to, t);
   }

   private void rebuildModules() {
      this.modules = HeriumModules.forTab(category, this.search);
      this.born.clear();
      long now = System.nanoTime();
      for (int i = 0; i < this.modules.size(); i++) {
         this.born.put(this.modules.get(i).name, now + (long)(Math.min(i, 16) * 24.0 * 1000000.0));
      }
      this.builtCategory = category;
      this.builtSearch = this.search;
      this.builtLocked = SecretTabUnlock.isUnlocked();
      dbg("rebuild cat=" + (category == null ? "null" : category.title) + " search='" + this.search + "' modules=" + this.modules.size() + " locked=" + this.builtLocked);
   }

   private float paneHeight(HModule module) {
      int rows = module.settings().size();
      return Math.max(48.0F, rows * 28.0F + 28.0F);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      GuiGraphics context = new GuiGraphics(gfx);
      if (this.minecraft.level == null) {
         context.fill(0, 0, this.width, this.height, 0xFF101014);
      } else {
         MenuKit.virtualBackground(context, this.minecraft, this.width, this.height, this.alpha);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      this.render(new GuiGraphics(gfx), mouseX, mouseY, partial);
   }

   private void render(GuiGraphics context, int mouseX, int mouseY, float partial) {
      long now = System.nanoTime();
      this.delta = Math.min(0.06F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      this.open = MenuKit.approach(this.open, this.closing ? 0.0F : 1.0F, this.closing ? 15.0F : 14.0F, this.delta);
      if (this.closing && this.open < 0.03F) {
         this.minecraft.gui.setScreen(this.parent);
         return;
      }
      this.alpha = 1.0F - (float)Math.pow(1.0F - this.open, 3.0);
      super.extractRenderState(context.extractor, mouseX, mouseY, partial);
      this.hits.clear();
      this.tooltip = null;
      this.paneModule = null;
      this.layout();

      float e = cubicOut(this.open);
      this.panelScale = 0.96F + 0.04F * e;
      float rawX = (float)mouseX / this.z;
      float rawY = (float)mouseY / this.z;
      float centerX = this.wx + PW / 2.0F;
      float centerY = this.wy + PH / 2.0F;
      float mx = (rawX - centerX) / this.panelScale + centerX;
      float my = (rawY - centerY) / this.panelScale + centerY;

      Matrix3x2fStack pose = context.pose();
      pose.pushMatrix();
      pose.scale(this.z, this.z);
      pose.translate(centerX, centerY);
      pose.scale(this.panelScale, this.panelScale);
      pose.translate(-centerX, -centerY);

      int accent = CorzTheme.accent();
      MenuKit.shadow(context, this.wx, this.wy, PW, PH, PR, this.alpha);
      Smooth.rect(context, this.wx, this.wy, PW, PH, PR, this.c(0xF40C0C12));
      Smooth.rect(context, this.wx + 1, this.wy + 1, PW - 2, PH - 2, PR - 1, this.c(0x10FFFFFF));
      context.enableScissor(this.wx, this.wy, this.wx + PW, this.wy + PH);
      Smooth.glow(context, this.wx + PW / 2 - 130, this.wy - 96, 260, this.c(MenuKit.withAlpha(accent, 34)));
      Smooth.glow(context, this.wx + 60, this.wy + PH + 60, 160, this.c(MenuKit.withAlpha(accent, 20)));
      context.disableScissor();
      Smooth.outline(context, this.wx, this.wy, PW, PH, PR, this.c(0x2AFFFFFF));

      this.drawSidebar(context, mx, my, now);
      this.drawContent(context, mx, my, now);

      String tip = this.pane.tooltip();
      if (tip == null || tip.isEmpty()) {
         tip = this.tooltip;
      }
      if (tip != null && !tip.isEmpty()) {
         MenuKit.tooltip(context, tip, Math.round(mx), Math.round(my), this.vw, this.vh, this.alpha);
      }

      pose.popMatrix();
   }

   // ---------------------------------------------------------------- sidebar

   private int activeRow() {
      if (this.page == Page.MODULES) {
         for (int i = 0; i < CATS.length; i++) {
            if (CATS[i] == category) {
               return i;
            }
         }
         return 0;
      }
      return this.page == Page.THEME ? CATS.length : CATS.length + 1;
   }

   private void drawSidebar(GuiGraphics context, float mx, float my, long now) {
      int sx = this.wx + SIDE_X;
      int sy = this.wy + SIDE_Y;
      int accent = CorzTheme.accent();
      Smooth.rect(context, sx, sy, SIDE_W, SIDE_H, 7, this.c(0xCC08080D));
      Smooth.outline(context, sx, sy, SIDE_W, SIDE_H, 7, this.c(0x16FFFFFF));

      // header: logo, name, version
      OCTO.draw(context, sx + 12.0F, sy + 9.0F, 20.0F, this.c(Theme.logo()));
      this.text(context, "OctoClient", "geist-semibold.ttf", sx + 38.0F, sy + 19.5F, 8.4F, TEXT);
      this.text(context, "v26.2", "geist-medium.ttf", sx + 38.5F, sy + 28.5F, 5.6F, MUTED);
      context.fill(sx + 1, sy + 37, sx + SIDE_W - 1, sy + 38, this.c(0x1AFFFFFF));

      int rowX = sx + 8;
      int rowW = SIDE_W - 16;
      int active = this.activeRow();
      float targetY = sy + SIDE_ROWS_Y + active * SIDE_PITCH;
      if (!this.highlightInit) {
         this.highlightInit = true;
         this.highlightY = targetY;
      } else {
         this.highlightY = MenuKit.approach(this.highlightY, targetY, 16.0F, this.delta);
      }
      int hy = Math.round(this.highlightY);
      Smooth.rect(context, rowX, hy, rowW, SIDE_ROW_H, 6, this.c(MenuKit.withAlpha(accent, 44)));
      Smooth.outline(context, rowX, hy, rowW, SIDE_ROW_H, 6, this.c(MenuKit.withAlpha(accent, 130)));
      Smooth.circle(context, rowX + rowW - 9, hy + SIDE_ROW_H / 2, 2, this.c(accent));

      for (int i = 0; i < SIDE_ICONS.length; i++) {
         int rowY = sy + SIDE_ROWS_Y + i * SIDE_PITCH;
         float t = intro(this.openStart + (long)((30 + i * 16) * 1000000.0), now, 0, 0.0F);
         if (t <= 0.001F) {
            continue;
         }
         boolean isActive = i == active;
         boolean isHover = !isActive && mx >= rowX && mx < rowX + rowW && my >= rowY && my < rowY + SIDE_ROW_H;
         float hov = this.anim("row", "s" + i, isHover, 14.0F);
         float xoff = (1.0F - t) * -6.0F;
         if (hov > 0.01F && !isActive) {
            Smooth.rect(context, rowX, rowY, rowW, SIDE_ROW_H, 6, this.c(MenuKit.withAlpha(16777215, Math.round(14.0F * hov) * 255 / 255 * 100 / 100)));
         }
         String label;
         if (i < CATS.length) {
            label = CATS[i].title;
         } else if (i == CATS.length) {
            label = "Theme";
         } else {
            label = "Settings";
         }
         int iconColor = isActive ? accent : MenuKit.lerp(MUTED, TEXT, hov);
         this.localAlpha = t;
         SIDE_ICONS[i].draw(context, rowX + 7.0F + xoff, rowY + 4.5F, 10.0F, this.c(iconColor));
         this.text(context, label, "geist-semibold.ttf", rowX + 23.0F + xoff, rowY + 13.2F, 7.3F, isActive ? TEXT : MenuKit.lerp(MUTED, TEXT, hov));
         this.localAlpha = 1.0F;
         if (t > 0.5F) {
            if (i < CATS.length) {
               this.hit("cat", rowX, rowY, rowW, SIDE_ROW_H, CATS[i]);
            } else if (i == CATS.length) {
               this.hit("navTheme", rowX, rowY, rowW, SIDE_ROW_H, null);
            } else {
               this.hit("navSettings", rowX, rowY, rowW, SIDE_ROW_H, null);
            }
         }
      }

      // footer key hint
      String hint = "Right Shift";
      float hw = width(hint, "geist-semibold.ttf", 5.6F);
      this.text(context, hint, "geist-semibold.ttf", sx + (SIDE_W - hw) / 2.0F, sy + SIDE_H - 8.0F, 5.6F, MenuKit.alpha(MUTED, 0.7F));
   }

   // ---------------------------------------------------------------- content

   private void drawContent(GuiGraphics context, float mx, float my, long now) {
      int cx = this.wx + CONT_X;
      int cy = this.wy + CONT_Y;
      this.gridX = cx;
      this.gridY = cy + GRID_OFS;
      this.gridW = CONT_W;
      this.gridH = GRID_H;

      if (this.page == Page.MODULES) {
         this.drawSearchBar(context, cx, cy, mx, my);
         this.drawModules(context, mx, my, now);
      } else {
         String title = this.page == Page.THEME ? "Theme" : "Settings";
         String sub = this.page == Page.THEME ? "Accent palettes for the Corz menu" : "Right Shift menu options";
         float t = intro(this.pageBorn, now, 0, 0.0F);
         this.localAlpha = t;
         this.text(context, title, "geist-semibold.ttf", cx + 2.0F, cy + 18.5F, 9.0F, TEXT);
         float tw = width(title, "geist-semibold.ttf", 9.0F);
         this.text(context, sub, "geist-medium.ttf", cx + 2.0F + tw + 10.0F, cy + 18.0F, 6.2F, MUTED);
         this.localAlpha = 1.0F;
         context.fill(cx, cy + 26, cx + CONT_W, cy + 27, this.c(0x14FFFFFF));
         if (!this.highlightInit) {
            this.highlightInit = true;
            this.highlightY = this.wy + SIDE_Y + SIDE_ROWS_Y + this.activeRow() * SIDE_PITCH;
         }
         if (this.page == Page.THEME) {
            this.drawThemePage(context, mx, my, now);
         } else {
            this.drawSettingsPage(context, mx, my, now);
         }
      }
      this.drawScrollbar(context, now);
   }

   private void drawSearchBar(GuiGraphics context, int x, int y, float mx, float my) {
      int accent = CorzTheme.accent();
      float focus = this.anim("focus", this, this.searchActive, 12.0F);
      boolean hover = mx >= x && mx < x + CONT_W && my >= y && my < y + SEARCH_H;
      Smooth.rect(context, x, y, CONT_W, SEARCH_H, 7, this.c(MenuKit.lerp(0x14FFFFFF, 0x1CFFFFFF, focus)));
      Smooth.outline(context, x, y, CONT_W, SEARCH_H, 7, this.c(MenuKit.lerp(hover ? 0x2EFFFFFF : 0x1FFFFFFF, MenuKit.withAlpha(accent, 170), focus)));
      SEARCH_ICON.draw(context, x + 10.0F, y + 9.0F, 10.0F, this.c(this.searchActive || !this.search.isEmpty() ? TEXT : MUTED));
      if (this.search.isEmpty()) {
         this.text(context, "Search modules...", "geist-medium.ttf", x + 26.0F, y + 17.2F, 7.4F, MUTED);
      } else {
         boolean blink = System.currentTimeMillis() / 530L % 2L == 0L;
         String shown = this.search + (this.searchActive && blink ? "|" : "");
         this.text(context, MenuKit.fit(shown, CONT_W - 62.0F, 7.4F, false), "geist-medium.ttf", x + 26.0F, y + 17.2F, 7.4F, TEXT);
         Icons.draw(context, Icons.Icon.CLOSE, x + CONT_W - 20, y + 9, 10, this.c(hover ? TEXT : MUTED));
         this.hit("searchClear", x + CONT_W - 28, y, 28, SEARCH_H, null);
      }
      this.hit("search", x, y, CONT_W, SEARCH_H, null);
   }

   private void drawModules(GuiGraphics context, float mx, float my, long now) {
      if (category == HCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
         category = HCategory.ALL;
         this.selected = null;
         this.pane.show(null);
      }
      if (this.builtCategory != category || !this.builtSearch.equals(this.search) || this.builtLocked != SecretTabUnlock.isUnlocked()) {
         this.rebuildModules();
      }
      if (category == HCategory.SECRET) {
         this.drawLock(context, mx, my);
         return;
      }

      // layout with animated expand heights
      this.cards.clear();
      float colY0 = this.gridY;
      float colY1 = this.gridY;
      for (int i = 0; i < this.modules.size(); i++) {
         HModule module = this.modules.get(i);
         boolean expanded = module == this.selected;
         float ea = this.anim("exp", module, expanded, 13.0F);
         float paneH = this.paneHeight(module);
         float h = CARD_H + paneH * ea;
         int col = i % 2;
         float x = this.gridX + col * (CARD_W + CARD_GAP);
         float y = col == 0 ? colY0 : colY1;
         if (col == 0) {
            colY0 += h + CARD_GAP;
         } else {
            colY1 += h + CARD_GAP;
         }
         this.cards.add(new CardPos(module, x, y, CARD_W, h, ea, paneH));
      }
      this.content = Math.max(0.0F, Math.max(colY0, colY1) - this.gridY - CARD_GAP);
      if (!Float.isFinite(this.content)) {
         this.content = 0.0F;
         for (CardPos cp : this.cards) {
            dbg("bad card height " + cp.module.name + " h=" + cp.h + " expand=" + cp.expand + " paneH=" + cp.paneH + " y=" + cp.y);
            break;
         }
      }
      this.maxScroll = Math.max(0.0F, this.content - this.gridH);
      if (!Float.isFinite(this.maxScroll)) {
         this.maxScroll = 0.0F;
      }
      if (!Float.isFinite(this.scrollTarget)) {
         this.scrollTarget = 0.0F;
      }
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, this.maxScroll));
      this.scroll = MenuKit.approach(this.scroll, this.scrollTarget, 16.0F, this.delta);
      if (!Float.isFinite(this.scroll)) {
         this.scroll = this.scrollTarget;
      }
      if (now - this.lastDebugLog > 2000000000L) {
         this.lastDebugLog = now;
         dbg("frame page=" + this.page + " cat=" + (category == null ? "null" : category.title) + " modules=" + this.modules.size() + " cards=" + this.cards.size()
            + " grid=" + this.gridX + "," + this.gridY + "," + this.gridW + "," + this.gridH + " wx=" + this.wx + "," + this.wy + " screen=" + this.width + "x" + this.height
            + " z=" + this.z + " panelScale=" + this.panelScale + " alpha=" + this.alpha + " open=" + this.open + " scroll=" + this.scroll + " content=" + this.content
            + " card0=" + (this.cards.isEmpty() ? "none" : this.cards.get(0).module.name + "@" + this.cards.get(0).x + "," + this.cards.get(0).y + " h=" + this.cards.get(0).h));
      }
      if (Math.abs(this.scroll - this.scrollTarget) < 0.05F) {
         this.scroll = this.scrollTarget;
      }

      context.enableScissor(Math.round(this.gridX) - 2, Math.round(this.gridY), Math.round(this.gridX + this.gridW) + 8, Math.round(this.gridY + this.gridH));
      for (CardPos card : this.cards) {
         float drawY = card.y - this.scroll;
         if (drawY > this.gridY + this.gridH + 8.0F || drawY + card.h < this.gridY - 8.0F) {
            continue;
         }
         if (!Float.isFinite(drawY) || !Float.isFinite(card.h)) {
            continue;
         }
         try {
            this.drawCard(context, card, drawY, mx, my, 1.0F);
         } catch (Throwable failure) {
            dbg("drawCard failed for " + card.module.name + ": " + failure);
            failure.printStackTrace();
         }
      }
      context.disableScissor();
   }

   private void drawCard(GuiGraphics context, CardPos card, float drawY, float mx, float my, float t) {
      HModule module = card.module;
      float x = card.x;
      float w = card.w;
      boolean inGrid = mx >= this.gridX && mx < this.gridX + this.gridW + 6.0F && my >= this.gridY && my < this.gridY + this.gridH;
      boolean hover = t > 0.6F && inGrid && mx >= x && mx < x + w && my >= drawY && my < drawY + Math.max(CARD_H, card.h);
      float hov = this.anim("hov", module, hover, 15.0F);
      float on = this.anim("on", module, module.isActive(), 12.0F);
      boolean expanded = card.expand > 0.001F || module == this.selected;
      int accent = CorzTheme.accent();

      Matrix3x2fStack pose = context.pose();
      boolean transformed = t < 0.999F;
      if (transformed) {
         float ccx = x + w / 2.0F;
         float ccy = drawY + CARD_H / 2.0F;
         float sc = 0.96F + 0.04F * t;
         pose.pushMatrix();
         pose.translate(ccx, ccy);
         pose.scale(sc, sc);
         pose.translate(-ccx, -ccy);
      }
      this.localAlpha = t;

      int x0 = Math.round(x);
      int y0 = Math.round(drawY);
      int w0 = Math.round(w);
      int h0 = Math.round(Math.max(CARD_H, card.h));
      int fill = MenuKit.lerp(0x14FFFFFF, 0x26FFFFFF, hov);
      if (expanded) {
         fill = MenuKit.lerp(fill, 0x1AFFFFFF, 1.0F);
      }
      Smooth.rect(context, x0, y0, w0, h0, 7, this.c(fill));
      if (on > 0.01F) {
         Smooth.rect(context, x0, y0, w0, h0, 7, this.c(MenuKit.withAlpha(accent, Math.round(26.0F * on))));
         Smooth.rect(context, x0 + 1, y0 + 9, 2, Math.round(26.0F * on), 1, this.c(MenuKit.withAlpha(accent, Math.round(210.0F * on))));
      }
      int outline = MenuKit.lerp(MenuKit.lerp(0x1FFFFFFF, 0x3AFFFFFF, hov), MenuKit.withAlpha(accent, 170), on);
      if (expanded) {
         outline = MenuKit.lerp(outline, MenuKit.withAlpha(accent, 210), clamp01(card.expand));
         Smooth.rect(context, x0, y0, w0, h0, 7, this.c(MenuKit.withAlpha(accent, Math.round(14.0F * clamp01(card.expand)))));
      }
      Smooth.outline(context, x0, y0, w0, h0, 7, this.c(outline));

      // toggle
      int tx = Math.round(x + w - 32.0F);
      int ty = Math.round(drawY + 10.0F);
      this.drawToggle(context, tx, ty, on, accent);

      // bind pill
      int key = module.getKey();
      boolean bindMe = this.binding == module;
      float rightLimit = tx - 6.0F;
      if (bindMe || key != -1) {
         String label = bindMe ? "..." : MenuKit.keyName(key).toUpperCase(Locale.ROOT);
         float kw = width(label, "geist-semibold.ttf", 6.2F) + 10.0F;
         int bx = Math.round(tx - 6.0F - kw);
         int by = Math.round(drawY + 9.0F);
         Smooth.rect(context, bx, by, Math.round(kw), 14, 4, this.c(bindMe ? MenuKit.withAlpha(accent, 96) : 0x24FFFFFF));
         Smooth.outline(context, bx, by, Math.round(kw), 14, 4, this.c(bindMe ? MenuKit.withAlpha(accent, 210) : 0x30FFFFFF));
         this.text(context, label, "geist-semibold.ttf", bx + 5.0F, by + 9.6F, 6.2F, bindMe ? TEXT : MUTED);
         rightLimit = tx - 6.0F - kw - 6.0F;
         if (t > 0.5F) {
            this.hit("bindPill", bx, by, Math.round(kw), 14, module);
         }
      }

      // name and description
      float nameMax = Math.max(30.0F, rightLimit - (x + 12.0F));
      String name = MenuKit.fit(module.name, nameMax, 7.8F, true);
      this.text(context, name, "geist-semibold.ttf", x + 12.0F, drawY + 16.5F, 7.8F, MenuKit.lerp(MUTED, TEXT, Math.max(on, hov * 0.75F)));
      String desc = MenuKit.fit(module.description, w - 24.0F, 6.2F, false);
      if (!desc.isEmpty()) {
         this.text(context, desc, "geist-medium.ttf", x + 12.0F, drawY + 28.5F, 6.2F, MUTED);
      }

      // inline settings
      if (expanded && card.expand > 0.02F) {
         context.fill(x0 + 10, y0 + 41, x0 + w0 - 10, y0 + 42, this.c(0x1CFFFFFF));
         float clipBottom = y0 + CARD_H + card.paneH * card.expand;
         int clipY0 = (int)Math.max(this.gridY, y0 + CARD_H);
         int clipY1 = (int)Math.min(this.gridY + this.gridH, clipBottom);
         if (clipY1 > clipY0) {
            context.enableScissor(x0 + 2, clipY0, x0 + w0 - 2, clipY1);
            HeriumPane.accentOverride = accent;
            this.paneModule = module;
            this.paneX = x + 8.0F;
            this.paneY = drawY + CARD_H;
            this.paneW = w - 16.0F;
            this.paneH = card.paneH;
            this.pane.show(module == this.selected ? module : this.paneModule);
            this.localAlpha = 1.0F;
            this.pane.render(context, x0 + 8, y0 + CARD_H, w0 - 16, Math.round(card.paneH), Math.round(mx), Math.round(my), this.alpha, this.delta);
            context.disableScissor();
         }
      }

      this.localAlpha = 1.0F;
      if (transformed) {
         pose.popMatrix();
      }

      // group hit (visible part of card)
      float vy0 = Math.max(drawY, this.gridY);
      float vy1 = Math.min(drawY + card.h, this.gridY + this.gridH);
      if (t > 0.5F && vy1 > vy0) {
         this.hit("card", x, vy0, w, vy1 - vy0, module);
      }
   }

   private void drawToggle(GuiGraphics context, int x, int y, float on, int accent) {
      if (on > 0.05F) {
         Smooth.glow(context, x + 11, y + 6, 16, this.c(MenuKit.withAlpha(accent, Math.round(90.0F * on))));
      }
      Smooth.rect(context, x, y, 22, 12, 6, this.c(MenuKit.lerp(0x26FFFFFF, accent, on)));
      Smooth.outline(context, x, y, 22, 12, 6, this.c(MenuKit.lerp(0x1FFFFFFF, MenuKit.withAlpha(accent, 220), on)));
      int knobX = x + 2 + Math.round(10.0F * on);
      Smooth.rect(context, knobX, y + 2, 8, 8, 4, this.c(MenuKit.lerp(0xFF8E8E9A, -1, on)));
   }

   private void drawLock(GuiGraphics context, float mx, float my) {
      float cx = this.gridX + this.gridW / 2.0F;
      float cy = this.gridY + this.gridH / 2.0F - 26.0F;
      LOCK_ICON.draw(context, cx - 13.0F, cy - 38.0F, 26.0F, this.c(TEXT));
      String title = "??? is locked";
      float tw = width(title, "geist-semibold.ttf", 10.0F);
      this.text(context, title, "geist-semibold.ttf", cx - tw / 2.0F, cy + 6.0F, 10.0F, TEXT);
      String[] lines = new String[]{"Secret modules are hidden in this tab.", "Press Up, Down, Right, Left to unlock it."};
      for (int i = 0; i < lines.length; i++) {
         float lw = width(lines[i], "geist-medium.ttf", 6.8F);
         this.text(context, lines[i], "geist-medium.ttf", cx - lw / 2.0F, cy + 20.0F + i * 10.0F, 6.8F, MUTED);
      }
      float bw = 96.0F;
      float bh = 22.0F;
      float gap = 8.0F;
      float bx0 = cx - bw - gap / 2.0F;
      float bx1 = cx + gap / 2.0F;
      float by = cy + 48.0F;
      boolean h0 = mx >= bx0 && mx < bx0 + bw && my >= by && my < by + bh;
      boolean h1 = mx >= bx1 && mx < bx1 + bw && my >= by && my < by + bh;
      float a0 = this.anim("lock", "c", h0, 12.0F);
      float a1 = this.anim("lock", "u", h1, 12.0F);
      Smooth.rect(context, Math.round(bx0), Math.round(by), Math.round(bw), Math.round(bh), 6, this.c(MenuKit.lerp(0x14FFFFFF, 0x2AFFFFFF, a0)));
      Smooth.outline(context, Math.round(bx0), Math.round(by), Math.round(bw), Math.round(bh), 6, this.c(0x2AFFFFFF));
      Smooth.rect(context, Math.round(bx1), Math.round(by), Math.round(bw), Math.round(bh), 6, this.c(MenuKit.lerp(CorzTheme.accent(), -1, 0.2F * a1)));
      String s0 = "Cancel";
      String s1 = "Unlock";
      this.text(context, s0, "geist-semibold.ttf", bx0 + (bw - width(s0, "geist-semibold.ttf", 7.2F)) / 2.0F, by + 14.0F, 7.2F, TEXT);
      this.text(context, s1, "geist-semibold.ttf", bx1 + (bw - width(s1, "geist-semibold.ttf", 7.2F)) / 2.0F, by + 14.0F, 7.2F, onAccent());
      this.hit("lockCancel", bx0, by, bw, bh, null);
      this.hit("lockOpen", bx1, by, bw, bh, null);
   }

   // ---------------------------------------------------------------- theme page

   private void drawThemePage(GuiGraphics context, float mx, float my, long now) {
      int cw = (CONT_W - 6) / 2;
      int ch = 44;
      int gap = 6;
      for (int i = 0; i < CorzTheme.NAMES.length; i++) {
         int col = i % 2;
         int row = i / 2;
         float x = this.gridX + col * (cw + 6);
         float y = this.gridY + row * (ch + 6);
         float t = intro(this.pageBorn + (long)(i * 22.0 * 1000000.0), now, 0, 0.0F);
         if (t <= 0.002F) {
            continue;
         }
         boolean sel = CorzTheme.selected() == i;
         boolean hover = t > 0.6F && mx >= x && mx < x + cw && my >= y && my < y + ch;
         float hov = this.anim("tcard", i, hover, 14.0F);
         float selA = this.anim("tsel", i, sel, 12.0F);
         int accent = CorzTheme.colorAt(i);
         this.localAlpha = t;
         Smooth.rect(context, Math.round(x), Math.round(y), cw, ch, 7, this.c(MenuKit.lerp(0x14FFFFFF, 0x26FFFFFF, hov)));
         if (selA > 0.01F) {
            Smooth.rect(context, Math.round(x), Math.round(y), cw, ch, 7, this.c(MenuKit.withAlpha(accent, Math.round(24.0F * selA))));
         }
         int ol = MenuKit.lerp(MenuKit.lerp(0x1FFFFFFF, 0x3AFFFFFF, hov), accent, selA);
         Smooth.outline(context, Math.round(x), Math.round(y), cw, ch, 7, this.c(ol));
         this.text(context, CorzTheme.NAMES[i], "geist-semibold.ttf", x + 11.0F, y + 15.5F, 7.8F, MenuKit.lerp(MUTED, TEXT, Math.max(hov, selA)));
         Smooth.circle(context, Math.round(x + cw - 17), Math.round(y + 11), 6, this.c(MenuKit.lerp(0x1FFFFFFF, accent, selA)));
         if (selA > 0.05F) {
            CHECK_ICON.draw(context, x + cw - 21.0F, y + 7.0F, 8.0F, this.c(MenuKit.lerp(0x00FFFFFF, 0xFFFFFFFF, selA)));
         }
         int[] sw = new int[]{
            MenuKit.lerp(accent, 0xFF000000, 0.55F), accent, MenuKit.lerp(accent, 0xFFFFFFFF, 0.32F), MenuKit.lerp(accent, 0xFFFFFFFF, 0.68F)
         };
         float barX = x + 11.0F;
         float barY = y + 23.0F;
         float barW = cw - 22.0F;
         float seg = (barW - 6.0F) / 4.0F;
         for (int s = 0; s < 4; s++) {
            Smooth.rect(context, Math.round(barX + s * (seg + 2.0F)), Math.round(barY), Math.round(seg), 10, 3, this.c(sw[s]));
         }
         this.localAlpha = 1.0F;
         if (t > 0.5F) {
            this.hit("palette", x, y, cw, ch, i);
         }
      }
      this.content = 0.0F;
      this.maxScroll = 0.0F;
      this.scroll = 0.0F;
      this.scrollTarget = 0.0F;
   }

   // ---------------------------------------------------------------- settings page

   private void drawSettingsPage(GuiGraphics context, float mx, float my, long now) {
      int x = Math.round(this.gridX);
      int w = CONT_W;
      float y = this.gridY - this.scroll;
      int accent = CorzTheme.accent();

      // total height
      float total = 96 + 6 + 64 + 6 + 60 + 6 + 60 + 6 + 60;
      this.content = total;
      this.maxScroll = Math.max(0.0F, total - this.gridH);
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, this.maxScroll));
      this.scroll = MenuKit.approach(this.scroll, this.scrollTarget, 16.0F, this.delta);
      if (Math.abs(this.scroll - this.scrollTarget) < 0.05F) {
         this.scroll = this.scrollTarget;
      }
      y = this.gridY - this.scroll;

      context.enableScissor(x - 2, Math.round(this.gridY), x + w + 8, Math.round(this.gridY + this.gridH));

      float t0 = intro(this.pageBorn, now, 0, 0.0F);
      if (y + 96.0F > this.gridY && y < this.gridY + this.gridH) {
         this.localAlpha = t0;
         this.settingsCard(context, x, y, w, 96, "Menu Style", "Choose which menu opens when you press Right Shift.");
         String current = ClientSettings.rshiftMenuStyle();
         List<String> styles = ClientSettings.RSHIFT_MENU_STYLES;
         int cols = 3;
         int gap = 6;
         int bw = (w - 20 - gap * (cols - 1)) / cols;
         int bh = 24;
         for (int i = 0; i < styles.size(); i++) {
            int bx = x + 10 + (i % cols) * (bw + gap);
            int by = Math.round(y + 40.0F) + (i / cols) * (bh + 5);
            boolean sel = styles.get(i).equals(current);
            boolean hov = t0 > 0.6F && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
            float ha = this.anim("style", styles.get(i), hov, 14.0F);
            float sa = this.anim("styleSel", styles.get(i), sel, 12.0F);
            Smooth.rect(context, bx, by, bw, bh, 6, this.c(MenuKit.lerp(MenuKit.lerp(0x16FFFFFF, 0x2EFFFFFF, ha), accent, sa)));
            Smooth.outline(context, bx, by, bw, bh, 6, this.c(MenuKit.lerp(MenuKit.lerp(0x22FFFFFF, 0x44FFFFFF, ha), accent, sa)));
            String label = MenuKit.fit(styles.get(i), bw - 12.0F, 6.8F, true);
            this.text(context, label, "geist-semibold.ttf", bx + 8.0F, by + 15.6F, 6.8F, sel ? onAccent() : MenuKit.lerp(MUTED, TEXT, ha));
            if (t0 > 0.5F) {
               this.hit("styleOpt", bx, by, bw, bh, styles.get(i));
            }
         }
         this.localAlpha = 1.0F;
      }
      y += 102.0F;

      float t1 = intro(this.pageBorn, now, 1, 40.0F);
      if (y + 64.0F > this.gridY && y < this.gridY + this.gridH) {
         this.localAlpha = t1;
         this.settingsCard(context, x, y, w, 64, "Menu Size", "How big the Right Shift menu is. Works in every menu style.");
         int my0 = Math.round(y + 36.0F);
         int minusX = x + 10;
         int plusX = minusX + 28 + 78;
         boolean mh = t1 > 0.6F && mx >= minusX && mx < minusX + 24 && my >= my0 && my < my0 + 22;
         boolean ph = t1 > 0.6F && mx >= plusX && mx < plusX + 24 && my >= my0 && my < my0 + 22;
         float ma = this.anim("sz", "m", mh, 14.0F);
         float pa = this.anim("sz", "p", ph, 14.0F);
         Smooth.rect(context, minusX, my0, 24, 22, 6, this.c(MenuKit.lerp(0x16FFFFFF, 0x30FFFFFF, ma)));
         Smooth.rect(context, plusX, my0, 24, 22, 6, this.c(MenuKit.lerp(0x16FFFFFF, 0x30FFFFFF, pa)));
         Smooth.outline(context, minusX, my0, 24, 22, 6, this.c(0x22FFFFFF));
         Smooth.outline(context, plusX, my0, 24, 22, 6, this.c(0x22FFFFFF));
         this.text(context, "-", "geist-semibold.ttf", minusX + 9.5F, my0 + 15.0F, 8.0F, MenuKit.lerp(MUTED, TEXT, ma));
         this.text(context, "+", "geist-semibold.ttf", plusX + 8.5F, my0 + 15.0F, 8.0F, MenuKit.lerp(MUTED, TEXT, pa));
         this.text(context, Math.round(ClientSettings.rshiftMenuSize() * 100.0F) + "%", "geist-medium.ttf", minusX + 34.0F, my0 + 15.0F, 6.8F, TEXT);
         if (t1 > 0.5F) {
            this.hit("sizeMinus", minusX, my0, 24, 22, null);
            this.hit("sizePlus", plusX, my0, 24, 22, null);
         }
         this.localAlpha = 1.0F;
      }
      y += 70.0F;

      float t2 = intro(this.pageBorn, now, 2, 80.0F);
      if (y + 60.0F > this.gridY && y < this.gridY + this.gridH) {
         this.localAlpha = t2;
         this.settingsCard(context, x, y, w, 60, "Client Settings", "Open the full OctoClient settings page.");
         this.buttonRow(context, "Open Settings", x + 10, Math.round(y + 34.0F), 132, 22, "openSettings", mx, my, t2, accent);
         this.localAlpha = 1.0F;
      }
      y += 66.0F;

      float t3 = intro(this.pageBorn, now, 3, 120.0F);
      if (y + 60.0F > this.gridY && y < this.gridY + this.gridH) {
         this.localAlpha = t3;
         this.settingsCard(context, x, y, w, 60, "Configs", "Open the OctoClient config manager.");
         this.buttonRow(context, "Open Configs", x + 10, Math.round(y + 34.0F), 132, 22, "openConfigs", mx, my, t3, accent);
         this.localAlpha = 1.0F;
      }
      y += 66.0F;

      float t4 = intro(this.pageBorn, now, 4, 160.0F);
      if (y + 60.0F > this.gridY && y < this.gridY + this.gridH) {
         this.localAlpha = t4;
         this.settingsCard(context, x, y, w, 60, "Edit HUD", "Move and edit the HUD panels.");
         this.buttonRow(context, "Edit HUD", x + 10, Math.round(y + 34.0F), 132, 22, "editHud", mx, my, t4, accent);
         this.localAlpha = 1.0F;
      }

      context.disableScissor();
   }

   private void settingsCard(GuiGraphics context, int x, float y, int w, int h, String title, String desc) {
      int y0 = Math.round(y);
      Smooth.rect(context, x, y0, w, h, 7, this.c(0x12FFFFFF));
      Smooth.outline(context, x, y0, w, h, 7, this.c(0x1FFFFFFF));
      this.text(context, title, "geist-semibold.ttf", x + 11.0F, y + 16.0F, 8.0F, TEXT);
      this.text(context, MenuKit.fit(desc, w - 22.0F, 6.2F, false), "geist-medium.ttf", x + 11.0F, y + 27.5F, 6.2F, MUTED);
   }

   private void buttonRow(GuiGraphics context, String label, int bx, int by, int bw, int bh, String kind, float mx, float my, float t, int accent) {
      boolean hover = t > 0.6F && mx >= bx && mx < bx + bw && my >= by && my < by + bh;
      float a = this.anim("btn", kind, hover, 14.0F);
      Smooth.rect(context, bx, by, bw, bh, 6, this.c(MenuKit.lerp(0x16FFFFFF, MenuKit.withAlpha(accent, 96), a)));
      Smooth.outline(context, bx, by, bw, bh, 6, this.c(MenuKit.lerp(0x22FFFFFF, MenuKit.withAlpha(accent, 190), a)));
      this.text(context, label, "geist-semibold.ttf", bx + 10.0F, by + 14.6F, 6.8F, MenuKit.lerp(MUTED, TEXT, a));
      if (t > 0.5F) {
         this.hit(kind, bx, by, bw, bh, null);
      }
   }

   private void drawScrollbar(GuiGraphics context, long now) {
      if (this.maxScroll <= 0.5F) {
         return;
      }
      boolean active = now - this.lastScrollNanos < 900000000L;
      float progress = this.anims.getOrDefault("sbar", active ? 1.0F : 0.0F);
      float next = MenuKit.approach(progress, active ? 1.0F : 0.0F, active ? 16.0F : 7.0F, this.delta);
      this.anims.put("sbar", next);
      if (next < 0.01F) {
         return;
      }
      float trackH = this.gridH - 4.0F;
      float thumbH = Math.max(20.0F, trackH * this.gridH / Math.max(1.0F, this.content));
      float thumbY = this.gridY + 2.0F + (trackH - thumbH) * (this.scroll / Math.max(1.0F, this.maxScroll));
      int x = Math.round(this.gridX + this.gridW + 6.0F);
      Smooth.rect(context, x, Math.round(thumbY), 2, Math.round(thumbH), 1, this.c(MenuKit.withAlpha(0xFFFFFF, Math.round(110.0F * next))));
   }

   // ---------------------------------------------------------------- input

   private boolean inPane(double mx, double my) {
      if (this.paneModule == null || this.page != Page.MODULES) {
         return false;
      }
      return mx >= this.paneX && mx < this.paneX + this.paneW && my >= this.paneY && my < this.paneY + this.paneH
         && my >= this.gridY && my < this.gridY + this.gridH;
   }

   private float toVirtualX(double raw) {
      float mx = (float)raw / this.z;
      float center = this.wx + PW / 2.0F;
      return (mx - center) / this.panelScale + center;
   }

   private float toVirtualY(double raw) {
      float my = (float)raw / this.z;
      float center = this.wy + PH / 2.0F;
      return (my - center) / this.panelScale + center;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return true;
      }
      float mx = this.toVirtualX(event.x());
      float my = this.toVirtualY(event.y());
      int button = event.button();

      if (this.binding != null) {
         int mouseKey = dev.octoclient.util.KeyState.mouseCode(button);
         if (mouseKey != 0) {
            this.binding.setKey(mouseKey);
            UiSounds.keybind(true);
         } else {
            UiSounds.keybind(false);
         }
         this.binding = null;
         this.swallowUntil = System.currentTimeMillis() + 150L;
         ConfigManager.save();
         return true;
      }

      if (this.inPane(mx, my)) {
         if (this.selected != null) {
            this.pane.click(mx, my, button, doubleClick);
         }
         return true;
      }

      Hit hit = this.hitAt(mx, my);
      if (hit == null) {
         boolean outside = mx < this.wx || mx > this.wx + PW || my < this.wy || my > this.wy + PH;
         if (outside && this.open > 0.9F && button == 0) {
            this.onClose();
         }
         return true;
      }

      switch (hit.kind()) {
         case "cat": {
            HCategory picked = (HCategory)hit.target();
            if (picked != category || this.page != Page.MODULES) {
               category = picked;
               this.page = Page.MODULES;
               this.search = "";
               this.selected = null;
               this.pane.show(null);
               this.scroll = 0.0F;
               this.scrollTarget = 0.0F;
               this.highlightInit = false;
               UiSounds.click();
            }
            break;
         }
         case "navTheme":
            if (this.page != Page.THEME) {
               this.switchPage(Page.THEME);
               this.highlightInit = false;
            }
            break;
         case "navSettings":
            if (this.page != Page.SETTINGS) {
               this.switchPage(Page.SETTINGS);
               this.highlightInit = false;
            }
            break;
         case "search":
            this.searchActive = true;
            break;
         case "searchClear":
            this.search = "";
            this.searchActive = true;
            this.selected = null;
            this.pane.show(null);
            this.scroll = 0.0F;
            this.scrollTarget = 0.0F;
            UiSounds.key(0.7F);
            break;
         case "close":
            this.onClose();
            break;
         case "card":
            this.clickCard((HModule)hit.target(), button);
            break;
         case "bindPill":
            this.binding = (HModule)hit.target();
            UiSounds.click();
            break;
         case "palette":
            CorzTheme.select((Integer)hit.target());
            UiSounds.click();
            break;
         case "styleOpt": {
            String picked = (String)hit.target();
            ClientSettings.setRshiftMenuStyle(picked);
            UiSounds.click();
            if (ClientSettings.isHeriumMenuStyle(picked)) {
               this.pane.commit();
               Minecraft.getInstance().setScreenAndShow(new HeriumPanelScreen(this.parent, false));
               return true;
            }
            if (!ClientSettings.isCorzMenuStyle(picked)) {
               this.pane.commit();
               Minecraft.getInstance().setScreenAndShow(null);
               return true;
            }
            break;
         }
         case "sizeMinus":
            ClientSettings.setRshiftMenuSize(ClientSettings.rshiftMenuSize() - 0.05F);
            UiSounds.click();
            break;
         case "sizePlus":
            ClientSettings.setRshiftMenuSize(ClientSettings.rshiftMenuSize() + 0.05F);
            UiSounds.click();
            break;
         case "openSettings":
            this.pane.commit();
            OctoMenuState.openSettings();
            Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this.parent));
            break;
         case "openConfigs":
            this.pane.commit();
            OctoMenuState.openConfigs();
            Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this.parent));
            break;
         case "editHud":
            this.pane.commit();
            this.openPurxiyHudEditor();
            break;
         case "lockCancel":
            category = HCategory.ALL;
            this.highlightInit = false;
            UiSounds.click();
            break;
         case "lockOpen":
            SecretTabUnlock.unlock();
            UiSounds.click();
            break;
      }
      return true;
   }

   private void clickCard(HModule module, int button) {
      if (button == 2) {
         this.binding = module.bindable() ? module : null;
         UiSounds.click();
      } else if (button == 1) {
         this.selected = this.selected == module ? null : module;
         this.pane.show(this.selected);
         UiSounds.click();
      } else {
         module.toggle();
         MenuKit.touch(module);
         UiSounds.moduleToggle(module.isActive());
         ConfigManager.save();
      }
   }

   private void openPurxiyHudEditor() {
      try {
         Class<?> editor = Class.forName("dev.purxiy.hud.HudEditorScreen");
         Object screen = editor.getConstructor(Screen.class).newInstance(this.parent);
         Minecraft.getInstance().gui.setScreen((Screen)screen);
      } catch (Throwable failure) {
         System.err.println("[OctoClient] could not open the Purxiy HUD editor: " + failure);
         Minecraft.getInstance().gui.setScreen(this.parent);
         OctoClient.openOneConfigHudEditor();
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      float mx = this.toVirtualX(event.x());
      float my = this.toVirtualY(event.y());
      return this.pane.drag(mx, my) || super.mouseDragged(event, dragX, dragY);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      return this.pane.release() || super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.closing) {
         return true;
      }
      float mx = this.toVirtualX(mouseX);
      float my = this.toVirtualY(mouseY);
      boolean ctrl = InputConstants.isKeyDown(this.minecraft.getWindow(), 341) || InputConstants.isKeyDown(this.minecraft.getWindow(), 345);
      if (ctrl && scrollY != 0.0) {
         ClientSettings.setRshiftMenuSize(ClientSettings.rshiftMenuSize() + (scrollY > 0.0 ? 0.05F : -0.05F));
         return true;
      }
      if (mx >= this.gridX && mx < this.gridX + this.gridW + 8.0F && my >= this.gridY && my < this.gridY + this.gridH) {
         float step = 30.0F;
         this.scrollTarget = Math.max(0.0F, Math.min(this.maxScroll, this.scrollTarget - (float)scrollY * step));
         this.lastScrollNanos = System.nanoTime();
         return true;
      }
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (this.closing) {
         return true;
      }
      int key = event.key();
      if (this.binding == null) {
         if (this.selected != null && this.pane.key(event)) {
            return true;
         }
         if (key == 259 && !this.search.isEmpty()) {
            this.search = this.search.substring(0, this.search.length() - 1);
            this.selected = null;
            this.pane.show(null);
            this.scroll = 0.0F;
            this.scrollTarget = 0.0F;
            UiSounds.key(0.7F);
            return true;
         }
         if (key == 256) {
            if (!this.search.isEmpty()) {
               this.search = "";
               this.scroll = 0.0F;
               this.scrollTarget = 0.0F;
            } else if (this.selected != null) {
               this.selected = null;
               this.pane.show(null);
            } else if (this.page != Page.MODULES) {
               this.switchPage(Page.MODULES);
               this.highlightInit = false;
            } else {
               this.onClose();
            }
            return true;
         }
         if (key == 344 && this.search.isEmpty() && !this.pane.typing()) {
            if (this.selected == null && this.page == Page.MODULES) {
               this.onClose();
            } else {
               this.selected = null;
               this.pane.show(null);
               if (this.page != Page.MODULES) {
                  this.switchPage(Page.MODULES);
                  this.highlightInit = false;
               }
            }
            return true;
         }
         return super.keyPressed(event);
      }
      this.binding.setKey(key != 256 && key != 259 && key != 261 ? key : -1);
      UiSounds.keybind(this.binding.getKey() != -1);
      this.binding = null;
      this.swallowUntil = System.currentTimeMillis() + 150L;
      ConfigManager.save();
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (this.closing || !event.isAllowedChatCharacter()) {
         return true;
      }
      if (System.currentTimeMillis() < this.swallowUntil) {
         this.swallowUntil = 0L;
         return true;
      }
      if (this.selected != null && this.pane.typed(event)) {
         return true;
      }
      if (this.page != Page.MODULES) {
         return true;
      }
      String value = event.codepointAsString();
      if (this.search.isEmpty() && value.isBlank()) {
         return true;
      }
      if (this.search.length() < 40) {
         this.search = this.search + value;
         this.searchActive = true;
         this.selected = null;
         this.pane.show(null);
         this.scroll = 0.0F;
         this.scrollTarget = 0.0F;
         UiSounds.key(1.0F);
      }
      return true;
   }
}
