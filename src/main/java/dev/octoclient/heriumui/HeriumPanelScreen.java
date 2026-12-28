package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.OctoClient;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.cosmetics.CosmeticKind;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.settings.ClientSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public final class HeriumPanelScreen extends Screen {
   private static final ExactImage OCTO = new ExactImage("textures/brand/octoclient.png");
   private static final HCategory[] SIDEBAR = new HCategory[]{
      HCategory.ALL, HCategory.COMBAT, HCategory.MOVEMENT, HCategory.RENDER, HCategory.PLAYER,
      HCategory.WORLD, HCategory.UTILITY, HCategory.HUD, HCategory.COSMETICS, HCategory.CLIENT, HCategory.SECRET
   };
   private static final int TOP_H = 30;
   private static final int SIDE_W = 122;
   private static final int CARD_H = 32;
   private static final int GAP = 5;
   private static final int SEARCH_W = 170;
   private static final int FOOTER_H = 16;
   private static final int MIN_W = 380;
   private static final int MIN_H = 250;
   private static final int GRIP = 12;
   private static final String HINT = "Left click toggles  ·  Right click opens settings  ·  Middle click binds a key";
   private static final float NAME_EM = 7.6F;
   private static final float SMALL_EM = 6.4F;
   private static final float TAB_EM = 7.2F;
   private static HeriumPanelScreen.Tab tab = HeriumPanelScreen.Tab.MODULES;
   private static HCategory category = HCategory.ALL;

   public static boolean isSecretTabOpen() {
      return category == HCategory.SECRET;
   }
   private static boolean acUnlocked;
   private final List<HeriumPanelScreen.Hit> hits = new ArrayList<>();
   private final Map<HeriumPanelScreen.Key, Float> animations = new HashMap<>();
   private final HeriumPane pane = new HeriumPane();
   private HModule selected;
   private HModule binding;
   private String search = "";
   private float scroll;
   private float scrollTarget;
   private float content;
   private float view;
   private long lastFrame = System.nanoTime();
   private long swallowUntil;
   private float delta;
   private float open;
   private float alpha;
   private float tabAnim = 1.0F;
   private float localAlpha = 1.0F;
   private String lastGridKey = "";
   private long gridAt = System.nanoTime();
   private float settingsScroll;
   private float settingsScrollTarget;
   private float settingsContent;
   private float settingsView;
   private HModule drawerModule;
   private int drawerX;
   private int drawerY;
   private int drawerW;
   private int drawerBaseX;
   private int drawerOffX;
   private int drawerOffY;
   private boolean draggingDrawer;
   private double dragGrabX;
   private double dragGrabY;
   private float drawerAnim;
   private boolean drawerClosing;
   private boolean closing;
   private int wx;
   private int wy;
   private int ww;
   private int wh;
   private int gridX;
   private int gridY;
   private int gridW;
   private int gridH;
   private float z = 1.0F;
   private int vw;
   private int vh;
   private boolean resizing;
   private int draggingColor;
   private int pickRgb = -1;
   private float pickHue = 0.75F;
   private float pickBri = 1.0F;
   private int hueX;
   private int hueY;
   private int hueW;
   private int briX;
   private int briY;
   private int briW;
   private double resizeX;
   private double resizeY;
   private int resizeW;
   private int resizeH;
   private String tooltip;
   private CosmeticKind cosmeticFilter;

   private final Screen parent;

   public HeriumPanelScreen() {
      this(null, false);
   }

   public HeriumPanelScreen(Screen parent) {
      this(parent, false);
   }

   public HeriumPanelScreen(Screen parent, boolean openSecret) {
      super(Component.literal("Herium"));
      this.parent = parent;
      tab = HeriumPanelScreen.Tab.MODULES;
      if (openSecret && SecretTabUnlock.isUnlocked()) {
         category = HCategory.SECRET;
      }
   }

   private static HeriumConfig options() {
      return HeriumConfig.INSTANCE;
   }

   public void openSettings(HModule var1) {
      tab = HeriumPanelScreen.Tab.MODULES;
      this.selected = var1;
      this.pane.show(var1);
   }

   public void openSettingsTab() {
      this.switchTab(HeriumPanelScreen.Tab.SETTINGS);
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      if (tab != HeriumPanelScreen.Tab.SETTINGS) {
         tab = HeriumPanelScreen.Tab.MODULES;
      }
      this.layout();
      if (this.selected != null) {
         this.pane.show(this.selected);
      } else {
         this.pane.show(null);
      }
   }

   private static java.util.EnumSet<CosmeticKind> ALL_COSMETIC_KINDS;
   private HCategory cachedCategory;
   private String cachedSearch;
   private boolean cachedSecretUnlocked;
   private List<HModule> cachedModules;

   private static java.util.EnumSet<CosmeticKind> allCosmeticKinds() {
      if (ALL_COSMETIC_KINDS == null) {
         java.util.EnumSet<CosmeticKind> present = java.util.EnumSet.noneOf(CosmeticKind.class);
         for (HModule item : HeriumModules.forTab(HCategory.COSMETICS, "")) {
            CosmeticKind kind = CosmeticPreview.kindFor(item);
            if (kind != null) {
               present.add(kind);
            }
         }
         ALL_COSMETIC_KINDS = present;
      }
      return ALL_COSMETIC_KINDS;
   }

   private void layout() {
      HeriumConfig var1 = options();
      float var2 = Math.max(0.5F, Math.min(this.width / 388.0F, this.height / 258.0F));
      this.z = Math.max(0.5F, Math.min(var1.panelScale.get() / 100.0F, var2));
      this.vw = Math.round(this.width / this.z);
      this.vh = Math.round(this.height / this.z);
      // Floating panel sized by the resize grip (panelWidth/panelHeight) and by the shared Menu Size.
      float menuSize = Math.max(0.5F, Math.min(1.5F, ClientSettings.rshiftMenuSize()));
      int baseW = Math.clamp(Math.round(this.vw * var1.panelWidth.get() / 100.0F * menuSize), Math.min(380, this.vw - 8), this.vw - 8);
      int baseH = Math.clamp(Math.round(this.vh * var1.panelHeight.get() / 100.0F * menuSize), Math.min(250, this.vh - 8), this.vh - 8);
      this.wh = baseH;
      this.wy = (this.vh - baseH) / 2;
      float side = easeOut(this.drawerAnim);
      if (this.drawerModule != null && side > 0.001F) {
         int gap = 8;
         int avail = Math.max(200, this.vw - 16);
         int sideW = Math.max(Math.min(200, avail - gap - 120), Math.round(avail * 0.34F));
         int mainW = Math.min(baseW, avail - gap - sideW);
         int left = Math.max(4, (this.vw - (mainW + gap + sideW)) / 2);
         this.drawerW = sideW;
         this.drawerBaseX = left + mainW + gap;
         this.drawerX = Math.round(MenuKit.lerp(this.vw + 8, this.drawerBaseX + this.drawerOffX, side));
         this.drawerY = Math.round(this.wy + this.drawerOffY * side);
         this.ww = MenuKit.lerp(baseW, mainW, side);
         this.wx = MenuKit.lerp((this.vw - baseW) / 2, left, side);
      } else {
         this.ww = baseW;
         this.wx = (this.vw - baseW) / 2;
         this.drawerW = 0;
         this.drawerX = this.vw + 8;
         this.drawerY = this.wy;
      }
   }

   public void onClose() {
      if (!this.closing) {
         this.pane.commit();
         this.binding = null;
         this.closing = true;
         UiSounds.close();
      }
   }

   public void removed() {
      ConfigManager.save();
   }

   private void switchTab(HeriumPanelScreen.Tab var1) {
      tab = var1;
      this.tabAnim = 0.0F;
      this.settingsScroll = 0.0F;
      this.settingsScrollTarget = 0.0F;
      this.selected = null;
      this.binding = null;
      this.scrollTarget = 0.0F;
      this.scroll = 0.0F;
      this.pane.show(null);
   }

   private float anim(String var1, Object var2, boolean var3, float var4) {
      HeriumPanelScreen.Key var5 = new HeriumPanelScreen.Key(var1, var2);
      float var6 = MenuKit.approach(this.animations.getOrDefault(var5, var3 ? 1.0F : 0.0F), var3 ? 1.0F : 0.0F, var4, this.delta);
      this.animations.put(var5, var6);
      return var6;
   }

   private int c(int var1) {
      return MenuKit.alpha(var1, this.alpha * this.localAlpha);
   }

   private static float easeOut(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static float easeInOut(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   private void text(GuiGraphics var1, String var2, String var3, float var4, float var5, float var6, int var7) {
      CrispText.draw(var1, var2, var3, var4, var5, var6, 0.0F, this.c(var7));
   }

   private static float width(String var0, String var1, float var2) {
      return CrispText.width(var0, var1, var2, 0.0F);
   }

   private static String fit(String var0, String var1, float var2, float var3) {
      if (var0 != null && !(var2 < 8.0F)) {
         if (width(var0, var1, var3) <= var2) {
            return var0;
         }

         String var4 = var0;

         while (var4.length() > 1 && width(var4 + "...", var1, var3) > var2) {
            var4 = var4.substring(0, var4.length() - 1);
         }

         return var4.stripTrailing() + "...";
      } else {
         return "";
      }
   }

   private void hit(String var1, float var2, float var3, float var4, float var5, Object var6) {
      this.hits.add(new HeriumPanelScreen.Hit(var1, var2, var3, var4, var5, var6));
   }

   private void toggle(GuiGraphics var1, float var2, float var3, float var4) {
      int var5 = Math.round(var2);
      int var6 = Math.round(var3);
      int var7 = Theme.accent();
      int var8 = ((var7 >> 16 & 0xFF) * 3 + (var7 >> 8 & 0xFF) * 6 + (var7 & 0xFF)) / 10;
      int var9 = var5 + 2 + Math.round(10.0F * var4);
      if (var4 > 0.01F) {
         Smooth.glow(var1, var5 + 11, var6 + 6, 15, this.c(MenuKit.withAlpha(var7, Math.round(80.0F * var4))));
      }

      Smooth.rect(var1, var5, var6, 22, 12, 6, this.c(MenuKit.lerp(754974719, var7, var4)));
      Smooth.rect(var1, var9, var6 + 2, 8, 8, 4, this.c(MenuKit.lerp(-4934468, var8 > 205 ? -15724524 : -1, var4)));
   }

   private void soft(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, float var7) {
      Smooth.rect(var1, var2, var3, var4, var5, var6, this.c(MenuKit.lerp(218103807, 520093695, var7)));
      Smooth.outline(var1, var2, var3, var4, var5, var6, this.c(MenuKit.lerp(385875967, 889192447, var7)));
   }

   private static int active(HCategory var0) {
      return HeriumModules.active(var0);
   }

   private void lock(GuiGraphics var1, float var2, float var3, float var4, int var5) {
      int var7 = Math.round(var4);
      int var8 = Math.round(var4 * 0.68F);
      int var9 = Math.round(var2 - var7 / 2.0F);
      int var10 = Math.round(var3 - var8 / 2.0F + var4 * 0.2F);
      Smooth.rect(var1, var9, var10, var7, var8, 1, this.c(var5));
      byte var11 = 11;
      float var12 = var4 * 0.3F;
      float var13 = var10 - 0.5F;
      float[] var14 = new float[var11 + 2];
      float[] var15 = new float[var11 + 2];
      float[] var16 = new float[var11 + 2];
      int[] var17 = new int[var11 + 2];
      var14[0] = var2 - var12;
      var15[0] = var10 + 1.0F;

      for (int var6 = 0; var6 < var11; var6++) {
         double var18 = Math.PI + Math.PI * var6 / (var11 - 1);
         var14[var6 + 1] = var2 + (float)Math.cos(var18) * var12;
         var15[var6 + 1] = var13 + (float)Math.sin(var18) * var12;
      }

      var14[var11 + 1] = var2 + var12;
      var15[var11 + 1] = var10 + 1.0F;

      for (int var20 = 0; var20 < var11 + 2; var20++) {
         var16[var20] = Math.max(1.0F, var4 * 0.14F);
         var17[var20] = this.c(var5);
      }

      Smooth.polyline(var1, var14, var15, var16, var17, var11 + 2);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      GuiGraphics var1 = new GuiGraphics(gfx);
      if (this.minecraft.level == null) {
         var1.fill(0, 0, this.width, this.height, 0xFF101014);
      } else {
         MenuKit.virtualBackground(var1, this.minecraft, this.width, this.height, this.alpha);
      }
   }

   private void renderPanel(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.nanoTime();
      this.delta = Math.min(0.06F, (float)(var5 - this.lastFrame) / 1.0E9F);
      this.lastFrame = var5;
      this.open = MenuKit.approach(this.open, this.closing ? 0.0F : 1.0F, this.closing ? 11.0F : 6.5F, this.delta);
      if (this.closing && this.open < 0.03F) {
         this.minecraft.gui.setScreen(this.parent);
      } else {
         this.alpha = 1.0F - (float)Math.pow(1.0F - this.open, 3.0);
         this.tabAnim = MenuKit.approach(this.tabAnim, 1.0F, 16.0F, this.delta);
         this.tabAnim = Math.max(0.0F, Math.min(1.0F, this.tabAnim));
         this.localAlpha = 1.0F;
         String contentKey = tab + "|" + category + "|" + this.search + "|" + this.cosmeticFilter;
         if (!contentKey.equals(this.lastGridKey)) {
            this.lastGridKey = contentKey;
            this.gridAt = System.nanoTime();
         }
         if (this.selected != null && this.selected != this.drawerModule) {
            this.drawerModule = this.selected;
            this.drawerAnim = 0.0F;
            this.drawerClosing = false;
         }
         if (this.selected == null && this.drawerModule != null) {
            this.drawerClosing = true;
         }
         this.drawerAnim = MenuKit.approach(this.drawerAnim, this.selected != null ? 1.0F : 0.0F, this.selected != null ? 6.5F : 8.0F, this.delta);
         if (this.drawerClosing && this.drawerAnim < 0.01F) {
            this.drawerModule = null;
            this.drawerClosing = false;
         }
         super.extractRenderState(var1.extractor, var2, var3, var4);
         this.hits.clear();
         this.tooltip = null;
         this.layout();
         var1.pose().pushMatrix();
         var1.pose().scale(this.z, this.z);
         var1.pose().translate(0.0F, (1.0F - this.open) * (this.closing ? -1.0F : 1.0F) * 18.0F);
         float var7 = this.open - 1.0F;
         float var8 = this.closing ? this.open : 1.0F + 2.1F * var7 * var7 * var7 + 1.1F * var7 * var7;
         float var9 = 0.88F + 0.12F * var8;
         float var10 = this.wx + this.ww / 2.0F;
         float var11 = this.wy + this.wh / 2.0F;
         var1.pose().translate(var10, var11);
         var1.pose().scale(var9, var9);
         var1.pose().translate(-var10, -var11);
         int var12 = Math.round(var2 / this.z);
         int var13 = Math.round(var3 / this.z);
         int var15 = Math.round(Math.min(220.0F, this.ww * 0.36F));
         boolean fullscreen = this.wx == 0 && this.wy == 0 && this.ww == this.vw && this.wh == this.vh;
         int panelRadius = fullscreen ? 0 : 8;
         if (!fullscreen) {
            MenuKit.shadow(var1, this.wx, this.wy, this.ww, this.wh, panelRadius, this.alpha);
         }

         Smooth.rect(var1, this.wx, this.wy, this.ww, this.wh, panelRadius, this.c(fullscreen ? 0xE60B0C11 : 0xC40B0C11));
         var1.enableScissor(this.wx + 1, this.wy + 1, this.wx + this.ww - 1, this.wy + this.wh - 1);
         if (!fullscreen) {
            Smooth.glow(var1, this.wx + Math.round(this.ww * 0.5F), this.wy - 26, var15, this.c(MenuKit.withAlpha(16777215, 26)));
            Smooth.glow(var1, this.wx + Math.round(this.ww * 0.5F), this.wy + this.wh + 26, var15, this.c(MenuKit.withAlpha(16777215, 14)));
         }

         var1.disableScissor();
         Smooth.rect(var1, this.wx + 1, this.wy + 1, this.ww - 2, 22, panelRadius, this.c(MenuKit.withAlpha(16777215, 10)));
         if (!fullscreen) {
            Smooth.outline(var1, this.wx, this.wy, this.ww, this.wh, panelRadius, this.c(0x33FFFFFF));
         }
         float var16 = this.wh * 0.24F;
         Mono.watermark(var1, this.wx + this.ww - 40.0F - Mono.watermarkWidth(var16), this.wy + this.wh - var16 - 16.0F, var16, Math.round(13.0F * this.alpha));
         this.drawTop(var1, var12, var13);
         var1.fill(this.wx + 1, this.wy + 30, this.wx + this.ww - 1, this.wy + 30 + 1, this.c(385875967));
         if (tab == HeriumPanelScreen.Tab.MODULES) {
            this.drawModules(var1, var12, var13);
         } else {
            this.drawTabSettings(var1, var12, var13);
         }

         if (tab == HeriumPanelScreen.Tab.MODULES && category != HCategory.COSMETICS && this.drawerModule != null && (this.selected != null || this.drawerAnim > 0.01F)) {
            this.drawSideDrawer(var1, var12, var13);
         }

         this.drawGrip(var1, var12, var13);
         String var17 = this.pane.tooltip();
         if (var17 == null || var17.isEmpty()) {
            var17 = this.tooltip;
         }

         if (var17 != null && !var17.isEmpty()) {
            MenuKit.tooltip(var1, var17, var12, var13, this.vw, this.vh, this.alpha);
         }

         var1.pose().popMatrix();
      }
   }

   private boolean overGrip(double var1, double var3) {
      return var1 >= this.wx + this.ww - 12 && var1 < this.wx + this.ww + 2 && var3 >= this.wy + this.wh - 12 && var3 < this.wy + this.wh + 2;
   }

   private void drawGrip(GuiGraphics var1, int var2, int var3) {
      float var4 = this.anim("grip", this, this.resizing || this.overGrip(var2, var3), 8.0F);
      int var5 = this.c(MenuKit.lerp(-10724252, -723723, var4));
      float var6 = this.wx + this.ww - 3.0F;
      float var7 = this.wy + this.wh - 3.0F;

      for (int var8 = 0; var8 < 3; var8++) {
         float var9 = 3.0F + var8 * 3.0F;
         Smooth.polyline(var1, new float[]{var6 - var9, var6}, new float[]{var7, var7 - var9}, new float[]{1.0F, 1.0F}, new int[]{var5, var5}, 2);
      }

      if (this.overGrip(var2, var3) && !this.resizing) {
         this.tooltip = "Drag to resize";
      }
   }

   private void drawTop(GuiGraphics var1, int var2, int var3) {
      float logoSize = 18.0F;
      OCTO.draw(var1, this.wx + 10, this.wy + 6, logoSize, this.c(-1));
      String brand = "OctoClient";
      this.text(var1, brand, "geist-semibold.ttf", this.wx + 32.0F, this.wy + 18.4F, 9.5F, -1);
      float var5 = this.wx + 32.0F + width(brand, "geist-semibold.ttf", 9.5F) + 10.0F;
      String editLabel = "Edit HUD";
      float editW = width(editLabel, "geist-semibold.ttf", 7.0F) + 26.0F;
      float closeX = this.wx + this.ww - 22;
      float editX = closeX - 6.0F - editW;

      for (HeriumPanelScreen.Tab var9 : HeriumPanelScreen.Tab.values()) {
         if (var9 == HeriumPanelScreen.Tab.HUD) {
            continue;
         }

         float var10 = width(var9.label, "geist-semibold.ttf", 7.2F) + 18.0F;
         if (var5 + var10 > editX - 6.0F) {
            break;
         }
         float var11 = 18.0F;
         float var12 = this.wy + 6;
         boolean var13 = var2 >= var5 && var2 < var5 + var10 && var3 >= var12 && var3 < var12 + var11;
         float var14 = this.anim("tab", var9, var13, 8.0F);
         float var15 = this.anim("tabOn", var9, var9 == tab, 8.0F);
         int var16 = Theme.accent();
         int var17 = ((var16 >> 16 & 0xFF) * 3 + (var16 >> 8 & 0xFF) * 6 + (var16 & 0xFF)) / 10;
         if (var14 > 0.01F && var15 < 0.99F) {
            Smooth.rect(
               var1,
               Math.round(var5),
               Math.round(var12),
               Math.round(var10),
               Math.round(var11),
               9,
               this.c(MenuKit.withAlpha(16777215, Math.round(18.0F * var14 * (1.0F - var15))))
            );
         }

         if (var15 > 0.01F) {
            Smooth.rect(
               var1, Math.round(var5), Math.round(var12), Math.round(var10), Math.round(var11), 9, this.c(MenuKit.withAlpha(var16, Math.round(255.0F * var15)))
            );
         }

         this.text(
            var1,
            var9.label,
            "geist-semibold.ttf",
            var5 + 9.0F,
            var12 + 12.2F,
            7.2F,
            MenuKit.lerp(MenuKit.lerp(-6184534, -723723, var14), var17 > 150 ? -15856110 : -1, var15)
         );
         this.hit("tab", var5, var12, var10, var11, var9);
         var5 += var10 + 5.0F;
      }

      float editY = this.wy + 5.0F;
      float editH = 18.0F;
      boolean editHover = var2 >= editX && var2 < editX + editW && var3 >= editY && var3 < editY + editH;
      Smooth.rect(var1, Math.round(editX), Math.round(editY), Math.round(editW), Math.round(editH), 9, this.c(editHover ? MenuKit.withAlpha(16777215, 42) : MenuKit.withAlpha(16777215, 18)));
      Smooth.outline(var1, Math.round(editX), Math.round(editY), Math.round(editW), Math.round(editH), 9, this.c(editHover ? 872415231 : 452984831));
      Icons.draw(var1, Icons.Icon.RINGS, Math.round(editX + 8.0F), Math.round(editY + 5.0F), 8, this.c(editHover ? -1 : -7434602));
      this.text(var1, editLabel, "geist-semibold.ttf", editX + 19.0F, editY + 12.2F, 7.0F, editHover ? -1 : -723723);
      this.hit("editHud", editX, editY, editW, editH, null);
      float var18 = this.wx + this.ww - 22;
      boolean var19 = var2 >= var18 - 4.0F && var2 < var18 + 14.0F && var3 >= this.wy + 6 && var3 < this.wy + 24;
      Icons.draw(var1, Icons.Icon.CLOSE, Math.round(var18), this.wy + 10, 9, this.c(var19 ? -723723 : -10724252));
      this.hit("close", var18 - 4.0F, this.wy + 6, 18.0F, 18.0F, null);
   }

   private void drawModules(GuiGraphics var1, int var2, int var3) {
      if (category == HCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
         category = HCategory.ALL;
         this.selected = null;
         this.pane.show(null);
      }

      int var5 = this.wy + 22 + 1;
      float var6 = var5 + 10;

      for (HCategory var10 : SIDEBAR) {
         if (var10 == HCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
            continue;
         }

         float var11 = this.wx + 10;
         float var12 = 102.0F;
         float var13 = 18.0F;
         boolean var14 = var2 >= var11 && var2 < var11 + var12 && var3 >= var6 && var3 < var6 + var13;
         boolean var15 = var10 == category && this.search.isEmpty();
         float var16 = this.anim("cat", var10, var14, 8.0F);
         float var17 = this.anim("catOn", var10, var15, 8.0F);
         int var18 = Theme.accent();
         int var19 = Math.round(var11);
         int var20 = Math.round(var6);
         int var21 = Math.round(var12);
         int var22 = Math.round(var13);
         if (var16 > 0.01F) {
            Smooth.rect(var1, var19, var20, var21, var22, 6, this.c(MenuKit.withAlpha(16777215, Math.round(15.0F * var16))));
         }

         if (var17 > 0.01F) {
            Smooth.rect(var1, var19, var20, var21, var22, 6, this.c(MenuKit.withAlpha(var18, Math.round(42.0F * var17))));
            Smooth.outline(var1, var19, var20, var21, var22, 6, this.c(MenuKit.withAlpha(var18, Math.round(96.0F * var17))));
            Smooth.rect(var1, var19 + 3, var20 + 6, 2, var22 - 12, 1, this.c(MenuKit.withAlpha(var18, Math.round(255.0F * var17))));
         }

         int var23 = MenuKit.lerp(-6184534, -723723, Math.max(var17, var16 * 0.7F));
         Icons.draw(var1, MenuKit.icon(var10), Math.round(var11 + 9.0F), Math.round(var6 + 4.9F), 10, this.c(MenuKit.lerp(var23, var18, var17)));
         String var24 = var10 == null ? "AC Off" : var10.title;
         this.text(var1, var24, "geist-semibold.ttf", var11 + 25.0F, var6 + 11.8F, 7.2F, var23);
         if (var10 == HCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
            this.lock(var1, var11 + var12 - 11.0F, var6 + var13 / 2.0F - 1.5F, 6.5F, -7434602);
         } else {
            String var25 = Integer.toString(count(var10));
            float var26 = width(var25, "geist-medium.ttf", 6.4F);
            boolean var27 = active(var10) > 0;
            this.text(var1, var25, "geist-medium.ttf", var11 + var12 - 8.0F - var26, var6 + 11.6F, 6.4F, var27 ? -2829096 : -9342598);
            if (var27) {
               Smooth.circle(var1, Math.round(var11 + var12 - 8.0F - var26 - 6.0F), Math.round(var6 + 9.0F), 2, this.c(var18));
            }
         }

         this.hit("cat", var11, var6, var12, var13, var10);
         var6 += var13 + 3.0F;
      }

      var1.fill(this.wx + 122, var5, this.wx + 122 + 1, this.wy + this.wh - 1, this.c(385875967));
      int var28 = this.wx + 122 + 11;
      int var29 = this.ww - 122 - 22;
      int var30 = var29;
      int var31 = Math.min(170, var30);
      Smooth.rect(var1, var28, var5 + 10, var31, 18, 9, this.c(251658239));
      Smooth.outline(var1, var28, var5 + 10, var31, 18, 9, this.c(this.search.isEmpty() ? 452984831 : MenuKit.withAlpha(Theme.accent(), 200)));
      Icons.draw(var1, Icons.Icon.SEARCH, var28 + 7, var5 + 15, 9, this.c(-10724252));
      boolean var4 = !this.search.isEmpty();
      String var32 = var4
         ? fit(this.search, "geist-medium.ttf", var31 - 30, 6.8F) + (System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "")
         : fit("Search modules", "geist-medium.ttf", var31 - 26, 6.8F);
      this.text(var1, var32, "geist-medium.ttf", var28 + 21, var5 + 22.2F, 6.8F, var4 ? -723723 : -10724252);
      List var33 = this.modules();
      int cosmeticRows = 0;
      if (category == HCategory.COSMETICS) {
         var33 = this.filterCosmetics(var33);
         java.util.EnumSet<CosmeticKind> present = allCosmeticKinds();

         int chipX = var28;
         int chipY = var5 + 34;
         int chipH = 15;
         int maxX = var28 + var30;
         cosmeticRows = 1;
         String[] labels = new String[CosmeticKind.values().length + 1];
         CosmeticKind[] targets = new CosmeticKind[labels.length];
         labels[0] = "All";
         int count = 1;
         for (CosmeticKind kind : CosmeticKind.values()) {
            if (present.contains(kind)) {
               labels[count] = kind.title;
               targets[count] = kind;
               count++;
            }
         }

         for (int i = 0; i < count; i++) {
            String label = labels[i];
            int cw = Math.round(width(label, "geist-semibold.ttf", 6.2F)) + 16;
            if (chipX + cw > maxX && chipX > var28) {
               chipX = var28;
               chipY += chipH + 4;
               cosmeticRows++;
            }
            boolean sel = targets[i] == this.cosmeticFilter;
            boolean hover = var2 >= chipX && var2 < chipX + cw && var3 >= chipY && var3 < chipY + chipH;
            Smooth.rect(var1, chipX, chipY, cw, chipH, 7, this.c(sel ? Theme.accent() : (hover ? MenuKit.withAlpha(16777215, 36) : MenuKit.withAlpha(16777215, 14))));
            Smooth.outline(var1, chipX, chipY, cw, chipH, 7, this.c(sel ? 0xFFD6C7FF : 452984831));
            this.text(var1, label, "geist-semibold.ttf", chipX + 8.0F, chipY + 10.2F, 6.2F, sel ? -15856112 : -723723);
            this.hit("cosKind", chipX, chipY, cw, chipH, targets[i]);
            chipX += cw + 5;
         }
      }

      String var34 = var33.size() + (var33.size() == 1 ? " module" : " modules");
      float var35 = width(var34, "geist-medium.ttf", 6.4F);
      if (var30 - var31 >= var35 + 10.0F) {
         this.text(var1, var34, "geist-medium.ttf", var28 + var30 - var35, var5 + 21.5F, 6.4F, -10724252);
      }

      boolean var36 = category == HCategory.SECRET && !SecretTabUnlock.isUnlocked();
      this.gridX = var28;
      this.gridY = var5 + 36 + cosmeticRows * 19;
      this.gridW = var30;
      this.gridH = this.wy + this.wh - 10 - 16 - this.gridY;
      String footer = category == HCategory.COSMETICS
         ? "Use the switch to turn it on or off"
         : "Left click toggles  ·  Right click opens settings  ·  Middle click binds a key";
      String var37 = fit(footer, "geist-medium.ttf", var30, 6.4F);
      this.text(var1, var37, "geist-medium.ttf", var28, this.wy + this.wh - 10, 6.4F, -10724252);
      if (var36) {
         this.drawLock(var1, var28, var29, var2, var3);
      } else {
         this.drawGrid(var1, var33, var2, var3);
      }
   }

   private List<HModule> modules() {
      boolean unlocked = SecretTabUnlock.isUnlocked();
      if (this.cachedModules != null
         && this.cachedCategory == category
         && this.cachedSecretUnlocked == unlocked
         && (this.cachedSearch == null ? this.search.isEmpty() : this.cachedSearch.equals(this.search))) {
         return this.cachedModules;
      }
      this.cachedCategory = category;
      this.cachedSecretUnlocked = unlocked;
      this.cachedSearch = this.search;
      this.cachedModules = HeriumModules.forTab(category, this.search);
      return this.cachedModules;
   }

   private static int count(HCategory var0) {
      return HeriumModules.count(var0);
   }

   private List<HModule> filterCosmetics(List<HModule> modules) {
      if (this.cosmeticFilter == null) {
         return modules;
      }

      List<HModule> out = new ArrayList<>();

      for (HModule module : modules) {
         if (CosmeticPreview.kindFor(module) == this.cosmeticFilter) {
            out.add(module);
         }
      }

      return out;
   }

   private void drawGrid(GuiGraphics var1, List<HModule> var2, int var3, int var4) {
      boolean cosmetics = category == HCategory.COSMETICS;
      int var5 = this.gridW >= 280 ? 2 : 1;
      float var6 = (float)(this.gridW - 5 * (var5 - 1)) / var5;
      int var7 = (var2.size() + var5 - 1) / var5;
      int cardH = cosmetics ? 58 : CARD_H;
      int step = cardH + 5;
      this.content = var7 * step - 5;
      this.view = this.gridH;
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, Math.max(0.0F, this.content - this.view)));
      this.scroll = MenuKit.approach(this.scroll, this.scrollTarget, 10.0F, this.delta);
      if (var2.isEmpty()) {
         this.text(var1, cosmetics ? "No cosmetics found" : "No modules found", "geist-medium.ttf", this.gridX + 2, this.gridY + 12, 7.0F, -7434602);
      } else {
         boolean var8 = var3 >= this.gridX && var3 < this.gridX + this.gridW && var4 >= this.gridY && var4 < this.gridY + this.gridH;
         if (cosmetics) {
            CosmeticPreview.pump();
         }
         var1.enableScissor(this.gridX - 2, this.gridY - 2, this.gridX + this.gridW + 2, this.gridY + this.gridH);

         long now = System.nanoTime();
         int stagger = Math.min(var2.size(), 24);

         for (int var9 = 0; var9 < var2.size(); var9++) {
            HModule var10 = (HModule)var2.get(var9);
            float appear = easeOut((float)(now - this.gridAt - (long)(Math.min(var9, stagger) * 14) * 1000000L) / 220000000.0F);
            if (appear <= 0.001F) {
               continue;
            }

            float rise = (1.0F - appear) * 14.0F;
            float var11 = this.gridX + var9 % var5 * (var6 + 5.0F);
            float var12 = this.gridY + var9 / var5 * step - this.scroll + rise;
            if (!(var12 + cardH < this.gridY) && !(var12 > this.gridY + this.gridH)) {
               boolean var13 = var8 && var3 >= var11 && var3 < var11 + var6 && var4 >= var12 && var4 < var12 + cardH;
               float prevAlpha = this.localAlpha;
               this.localAlpha = prevAlpha * appear;
               if (cosmetics) {
                  this.drawCosmeticCard(var1, var10, var11, var12, var6, var13);
               } else {
                  this.drawCard(var1, var10, var11, var12, var6, var13);
               }
               this.localAlpha = prevAlpha;

               float var14 = Math.max(var12, this.gridY);
               float var15 = Math.min(var12 + cardH, this.gridY + this.gridH);
               if (var15 > var14) {
                  if (!cosmetics) {
                     this.hit("card", var11, var14, var6, var15 - var14, var10);
                  } else {
                     float toggleX = var11 + var6 - 30.0F;
                     float toggleY = Math.max(var12 + 22.0F, this.gridY);
                     float toggleBottom = Math.min(var12 + 38.0F, this.gridY + this.gridH);
                     if (toggleBottom > toggleY) {
                        this.hit("cosToggle", toggleX, toggleY, 24.0F, toggleBottom - toggleY, var10);
                     }
                  }
               }
            }
         }

         var1.disableScissor();
         if (this.content > this.view + 1.0F) {
            float var16 = this.gridH - 4.0F;
            float var17 = Math.max(18.0F, var16 * this.view / this.content);
            float var18 = this.gridY + 2.0F + (var16 - var17) * (this.scroll / Math.max(1.0F, this.content - this.view));
            Smooth.rect(var1, this.gridX + this.gridW + 3, Math.round(var18), 2, Math.round(var17), 1, this.c(989855743));
         }
      }
   }

   private void drawCosmeticCard(GuiGraphics var1, HModule var2, float var3, float var4, float var5, boolean var6) {
      float var8 = this.anim("card", var2, var6, 8.0F);
      float var9 = this.anim("on", var2, var2.isActive(), 8.0F);
      int var10 = Math.round(var3);
      int var11 = Math.round(var4);
      int var12 = Math.round(var5);
      int var13 = Theme.accent();
      if (var2.cardBackgroundEnabled()) {
         Smooth.rect(var1, var10, var11, var12, 58, 7, this.c(MenuKit.lerp(201326591, 452984831, var8)));
         if (var9 > 0.01F) {
            Smooth.rect(var1, var10, var11, var12, 58, 7, this.c(MenuKit.withAlpha(var13, Math.round(30.0F * var9))));
         }
      }

      Smooth.outline(var1, var10, var11, var12, 58, 7, this.c(MenuKit.lerp(MenuKit.lerp(318767103, 822083583, var8), MenuKit.withAlpha(var13, 160), var9)));

      int thumb = 44;
      int tx = var10 + 7;
      int ty = var11 + 7;
      Smooth.rect(var1, tx, ty, thumb, thumb, 6, this.c(167772160));
      Smooth.outline(var1, tx, ty, thumb, thumb, 6, this.c(318767103));
      if (var9 > 0.01F) {
         Smooth.outline(var1, tx, ty, thumb, thumb, 6, this.c(MenuKit.withAlpha(var13, Math.round(170.0F * var9))));
      }
      CosmeticPreview.Preview preview = CosmeticPreview.forModule(var2, 96);
      if (preview != null) {
         int dw = preview.width();
         int dh = preview.height();
         float scale = Math.min((float)(thumb - 4) / dw, (float)(thumb - 4) / dh);
         if (scale > 1.0F) {
            scale = 1.0F;
         }
         dw = Math.max(1, Math.round(dw * scale));
         dh = Math.max(1, Math.round(dh * scale));
         var1.blit(
            RenderPipelines.GUI_TEXTURED,
            preview.id(),
            tx + (thumb - dw) / 2,
            ty + (thumb - dh) / 2,
            0.0F,
            0.0F,
            dw,
            dh,
            preview.width(),
            preview.height(),
            preview.width(),
            preview.height(),
            this.c(-1)
         );
      } else {
         Icons.draw(var1, Icons.Icon.SPARKLE, tx + thumb / 2 - 7, ty + thumb / 2 - 7, 14, this.c(-10724252));
      }

      float toggleX = var3 + var5 - 30.0F;
      this.toggle(var1, toggleX, var4 + 23.0F, var9);
      float textX = tx + thumb + 8.0F;
      float textW = Math.max(24.0F, toggleX - 6.0F - textX);
      String title = fit(Theme.label(var2.name), "geist-semibold.ttf", textW, 7.4F);
      this.text(var1, title, "geist-semibold.ttf", textX, var4 + 17.0F, 7.4F, MenuKit.lerp(-2829096, -723723, Math.max(var9, var8)));
      CosmeticKind cardKind = CosmeticPreview.kindFor(var2);
      String sub = cardKind != null ? cardKind.title : "Cosmetic";
      this.text(var1, fit(sub, "geist-medium.ttf", textW, 6.2F), "geist-medium.ttf", textX, var4 + 29.0F, 6.2F, -10724252);
      String state = var2.isActive() ? "On" : "Off";
      this.text(var1, state, "geist-semibold.ttf", var10 + 10.0F, var11 + 50.0F, 6.2F, var2.isActive() ? var13 : -10724252);
   }

   private void drawCard(GuiGraphics var1, HModule var2, float var3, float var4, float var5, boolean var6) {
      float var8 = this.anim("card", var2, var6, 8.0F);
      float var9 = this.anim("on", var2, var2.isActive(), 8.0F);
      int var10 = Math.round(var3);
      int var11 = Math.round(var4 - var8 * 1.5F);
      int var12 = Math.round(var5);
      int var13 = Theme.accent();
      if (var8 > 0.01F) {
         Smooth.glow(var1, var10 + var12 / 2, var11 + CARD_H / 2, Math.round(var12 * 0.55F), this.c(MenuKit.withAlpha(16777215, Math.round(14.0F * var8))));
      }

      if (var2.cardBackgroundEnabled()) {
         Smooth.rect(var1, var10, var11, var12, CARD_H, 6, this.c(MenuKit.lerp(201326591, 452984831, var8)));
         if (var9 > 0.01F) {
            Smooth.rect(var1, var10, var11, var12, CARD_H, 6, this.c(MenuKit.withAlpha(var13, Math.round(36.0F * var9))));
         }
      }

      Smooth.outline(var1, var10, var11, var12, CARD_H, 6, this.c(MenuKit.lerp(MenuKit.lerp(318767103, 822083583, var8), MenuKit.withAlpha(var13, 160), var9)));
      if (var2 == this.selected) {
         Smooth.outline(var1, var10, var11, var12, CARD_H, 6, this.c(-655035147));
      }

      float var14 = var3 + var5 - 30.0F;
      this.toggle(var1, var14, var11 + 10.0F, var9);
      float var15 = var14 - 8.0F;
      boolean var7 = var2 == this.binding;
      if (var7 || var2.getKey() != -1) {
         String var17 = var7 ? "..." : MenuKit.keyName(var2.getKey()).toUpperCase(Locale.ROOT);
         float var18 = width(var17, "geist-semibold.ttf", 6.8F) + 10.0F;
         Smooth.rect(var1, Math.round(var15 - var18), var11 + 9, Math.round(var18), 14, 4, this.c(var7 ? MenuKit.withAlpha(var13, 90) : 352321535));
         Smooth.outline(var1, Math.round(var15 - var18), var11 + 9, Math.round(var18), 14, 4, this.c(var7 ? MenuKit.withAlpha(var13, 210) : 486539263));
         this.text(var1, var17, "geist-semibold.ttf", var15 - var18 + 5.0F, var11 + 18.8F, 6.8F, var7 ? -723723 : -7434602);
         var15 -= var18 + 8.0F;
      }

      int iconColor = MenuKit.lerp(MenuKit.lerp(-9342598, -723723, Math.max(var9, var8)), var13, var9);
      HeriumItemIcons.draw(var1, var2, Math.round(var3 + 8.0F), Math.round(var11 + 8.0F), 16);
      String var22 = Theme.label(var2.name);
      float textX = var3 + 28.0F;
      float textW = Math.max(20.0F, var15 - textX);
      String var19 = fit(var22, "geist-semibold.ttf", textW, 10.5F);
      this.text(var1, var19, "geist-semibold.ttf", textX, var11 + 15.0F, 10.5F, MenuKit.lerp(-2829096, -723723, Math.max(var9, var8)));
      String var21 = fit(var2.description, "geist-medium.ttf", textW, 7.5F);
      if (!var21.isEmpty()) {
         this.text(var1, var21, "geist-medium.ttf", textX, var11 + 26.5F, 7.5F, -10724252);
      }
   }

   private void drawSideDrawer(GuiGraphics var1, int var2, int var3) {
      HModule shown = this.drawerModule;
      if (shown == null || this.drawerW <= 0) {
         return;
      }

      float e = easeOut(this.drawerAnim);
      int x = this.drawerX;
      int y = this.drawerY;
      int w = this.drawerW;
      int h = this.wh;
      float prevAlpha = this.localAlpha;
      this.localAlpha = prevAlpha * e;
      MenuKit.shadow(var1, x, y, w, h, 8, this.alpha * this.localAlpha);
      Smooth.rect(var1, x, y, w, h, 8, this.c(0xC40B0C11));
      var1.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
      int glowR = Math.round(Math.min(220.0F, w * 0.4F));
      Smooth.glow(var1, x + Math.round(w * 0.5F), y - 26, glowR, this.c(MenuKit.withAlpha(16777215, 26)));
      Smooth.glow(var1, x + Math.round(w * 0.5F), y + h + 26, glowR, this.c(MenuKit.withAlpha(16777215, 14)));
      var1.disableScissor();
      Smooth.rect(var1, x + 1, y + 1, w - 2, 22, 8, this.c(MenuKit.withAlpha(16777215, 10)));
      Smooth.outline(var1, x, y, w, h, 8, this.c(0x33FFFFFF));
      this.text(var1, fit(Theme.label(shown.name), "geist-semibold.ttf", w - 52, 9.0F), "geist-semibold.ttf", x + 14, y + 20.0F, 9.0F, -723723);
      this.text(var1, fit(shown.description, "geist-medium.ttf", w - 34, 6.3F), "geist-medium.ttf", x + 14, y + 33.0F, 6.3F, -10724252);
      float var8 = x + w - 22;
      boolean var9 = var2 >= var8 - 6.0F && var2 < var8 + 14.0F && var3 >= y + 6 && var3 < y + 26;
      if (!var9 && var2 >= x && var2 < x + w - 26 && var3 >= y && var3 < y + 22) {
         this.tooltip = "Drag to move";
      }
      Icons.draw(var1, Icons.Icon.CLOSE, Math.round(var8), y + 11, 8, this.c(var9 ? -723723 : -10724252));
      this.hit("drawerClose", var8 - 6.0F, y + 6, 20.0F, 20.0F, null);
      var1.fill(x + 1, y + 42, x + w - 1, y + 43, this.c(385875967));
      this.pane.render(var1, x + 12, y + 50, w - 24, h - 50 - 12, var2, var3, this.alpha * this.localAlpha, this.delta);
      this.localAlpha = prevAlpha;
   }

   private void drawLock(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      float var6 = var2 + var3 / 2.0F;
      float var7 = this.gridY + Math.max(16.0F, this.gridH * 0.22F);
      this.lock(var1, var6, var7, 13.0F, -723723);
      String var8 = "??? is locked";
      this.text(var1, var8, "geist-semibold.ttf", var6 - width(var8, "geist-semibold.ttf", 10.0F) / 2.0F, var7 + 26.0F, 10.0F, -723723);
      String[] var9 = new String[]{"Secret modules are hidden in this tab.", "Press Up, Down, Right, Left to unlock it."};

      for (int var10 = 0; var10 < var9.length; var10++) {
         this.text(var1, var9[var10], "geist-medium.ttf", var6 - width(var9[var10], "geist-medium.ttf", 6.8F) / 2.0F, var7 + 42.0F + var10 * 11, 6.8F, -7434602);
      }

      float var20 = 96.0F;
      float var11 = 20.0F;
      float var12 = var7 + 70.0F;
      float var13 = 8.0F;
      float var14 = var6 - var20 - var13 / 2.0F;
      float var15 = var6 + var13 / 2.0F;
      boolean var16 = var4 >= var14 && var4 < var14 + var20 && var5 >= var12 && var5 < var12 + var11;
      boolean var17 = var4 >= var15 && var4 < var15 + var20 && var5 >= var12 && var5 < var12 + var11;
      this.soft(var1, Math.round(var14), Math.round(var12), Math.round(var20), Math.round(var11), 7, this.anim("lockCancel", this, var16, 8.0F));
      Smooth.rect(
         var1,
         Math.round(var15),
         Math.round(var12),
         Math.round(var20),
         Math.round(var11),
         7,
         this.c(MenuKit.lerp(Theme.accent(), -1, 0.35F * this.anim("lockOpen", this, var17, 8.0F)))
      );
      String var18 = "Cancel";
      String var19 = "Unlock";
      this.text(var1, var18, "geist-semibold.ttf", var14 + (var20 - width(var18, "geist-semibold.ttf", 7.2F)) / 2.0F, var12 + 13.2F, 7.2F, -723723);
      this.text(var1, var19, "geist-semibold.ttf", var15 + (var20 - width(var19, "geist-semibold.ttf", 7.2F)) / 2.0F, var12 + 13.2F, 7.2F, -15856112);
      this.hit("lockCancel", var14, var12, var20, var11, null);
      this.hit("lockOpen", var15, var12, var20, var11, null);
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

   private void settingsHit(String kind, float x, float y, float w, float h, Object target) {
      float top = this.wy + 37.0F;
      float bottom = this.wy + this.wh - 8.0F;
      float y0 = Math.max(y, top);
      float y1 = Math.min(y + h, bottom);
      if (y1 > y0) {
         this.hit(kind, x, y0, w, y1 - y0, target);
      }
   }

   private void settingsCard(GuiGraphics context, int left, int width, float y, int height) {
      Smooth.rect(context, left, Math.round(y), width, height, 8, this.c(0x1C0C0D11));
      Smooth.outline(context, left, Math.round(y), width, height, 8, this.c(0x22FFFFFF));
   }

   private void drawTabSettings(GuiGraphics var1, int var2, int var3) {
      int left = this.wx + 24;
      int right = this.wx + this.ww - 24;
      int width = right - left;
      int areaTop = this.wy + 37;
      int areaBottom = this.wy + this.wh - 8;
      this.settingsView = areaBottom - areaTop;
      this.settingsScroll = MenuKit.approach(this.settingsScroll, this.settingsScrollTarget, 12.0F, this.delta);
      int accent = Theme.accent();
      float tabIn = easeOut(this.tabAnim);
      float prevAlpha = this.localAlpha;
      this.localAlpha = prevAlpha * tabIn;
      var1.enableScissor(left - 4, areaTop, right + 4, areaBottom);
      HModule clientSettings = null;
      for (HModule item : HeriumModules.all()) {
         if ("Client Settings".equals(item.name)) {
            clientSettings = item;
            break;
         }
      }
      if (clientSettings != null) {
         this.pane.show(clientSettings);
      }
      float y = areaTop + 6 - this.settingsScroll + (1.0F - tabIn) * 10.0F;
      this.text(var1, "Settings", "geist-semibold.ttf", left, y + 14.0F, 11.0F, -723723);
      this.text(var1, fit("RightShift menu, colors and client options", "geist-medium.ttf", width, 6.6F), "geist-medium.ttf", left, y + 28.0F, 6.6F, -7434602);
      var1.fill(left, Math.round(y + 38), right, Math.round(y + 39), this.c(385875967));
      y += 48.0F;

      // Menu style picker
      String current = ClientSettings.rshiftMenuStyle();
      List<String> styles = ClientSettings.RSHIFT_MENU_STYLES;
      int cols = 2;
      int gap = 6;
      int optW = (width - 24 - gap) / cols;
      int optH = 38;
      int optionRows = (styles.size() + cols - 1) / cols;
      int styleCardH = 46 + optionRows * (optH + gap) - gap + 12;
      this.settingsCard(var1, left, width, y, styleCardH);
      this.text(var1, "Menu Style", "geist-semibold.ttf", left + 12, y + 16.0F, 8.4F, -723723);
      this.text(var1, "Choose which menu opens when you press Right Shift.", "geist-medium.ttf", left + 12, y + 28.0F, 6.2F, -10724252);
      int gridX = left + 12;
      int gridY = Math.round(y + 40.0F);
      for (int i = 0; i < styles.size(); i++) {
         String name = styles.get(i);
         int bx = gridX + i % cols * (optW + gap);
         int by = gridY + i / cols * (optH + gap);
         boolean selected = name.equals(current);
         boolean inside = var3 >= areaTop && var3 < areaBottom;
         boolean hover = inside && var2 >= bx && var2 < bx + optW && var3 >= by && var3 < by + optH;
         float hv = this.anim("styleHover", name, hover, 12.0F);
         float sel = this.anim("styleSel", name, selected, 12.0F);
         Smooth.rect(var1, bx, by, optW, optH, 7, this.c(MenuKit.lerp(MenuKit.lerp(0x14FFFFFF, 0x2AFFFFFF, hv), MenuKit.withAlpha(accent, 46), sel)));
         Smooth.outline(var1, bx, by, optW, optH, 7, this.c(MenuKit.lerp(MenuKit.lerp(0x22FFFFFF, 0x40FFFFFF, hv), MenuKit.withAlpha(accent, 190), sel)));
         Smooth.rect(var1, bx + 2, by + 8, 3, optH - 16, 2, this.c(MenuKit.withAlpha(accent, Math.round(255.0F * sel))));
         this.text(var1, name, "geist-semibold.ttf", bx + 12, by + 16.0F, 7.4F, MenuKit.lerp(-4012338, -723723, Math.max(hv, sel)));
         this.text(var1, styleDescription(name), "geist-medium.ttf", bx + 12, by + 28.0F, 5.9F, -10724252);
         if (sel > 0.01F) {
            Smooth.circle(var1, bx + optW - 13, by + 13, 3, this.c(MenuKit.withAlpha(accent, Math.round(255.0F * sel))));
         }

         this.settingsHit("styleOpt", bx, by, optW, optH, name);
      }

      y += styleCardH + 10.0F;

      // Menu accent color
      int[] palette = new int[]{0xFF8B5CF6, 0xFF3B82F6, 0xFF22C55E, 0xFFEC4899, 0xFFEF4444, 0xFFF59E0B, 0xFF06B6D4, 0xFFE2E8F0};
      int colorCardH = 120;
      this.settingsCard(var1, left, width, y, colorCardH);
      this.text(var1, "Menu Color", "geist-semibold.ttf", left + 12, y + 16.0F, 8.4F, -723723);
      int curRgb = ClientSettings.accentRgb() & 0xFFFFFF;
      if (this.draggingColor == 0 && this.pickRgb != curRgb) {
         this.syncPick(curRgb);
      }
      String hex = String.format("#%06X", curRgb);
      this.text(var1, "Accent color of the Herium menu  ·  " + hex, "geist-medium.ttf", left + 12, y + 28.0F, 6.2F, -10724252);
      int sw = Math.max(14, Math.min(24, (width - 24 - 42) / 8));
      int swGap = 6;
      int swX = left + 12;
      int swY = Math.round(y + 38.0F);
      boolean inColor = var3 >= areaTop && var3 < areaBottom;
      for (int i = 0; i < palette.length; i++) {
         int color = palette[i];
         int sx = swX + i * (sw + swGap);
         boolean selected = curRgb == (color & 0xFFFFFF);
         boolean hover = inColor && var2 >= sx && var2 < sx + sw && var3 >= swY && var3 < swY + sw;
         float hv = this.anim("colorHover", color, hover, 12.0F);
         float sel = this.anim("colorSel", color, selected, 12.0F);
         if (hv > 0.01F) {
            Smooth.glow(var1, sx + sw / 2, swY + sw / 2, Math.round(sw * (0.9F + 0.35F * hv)), this.c(MenuKit.withAlpha(color, Math.round(80.0F * hv))));
         }

         Smooth.rect(var1, sx, swY, sw, sw, 6, this.c(color));
         if (sel > 0.01F) {
            Smooth.outline(var1, sx - 3, swY - 3, sw + 6, sw + 6, 9, this.c(0xFF0A0B10));
         }
         Smooth.outline(var1, sx - 2, swY - 2, sw + 4, sw + 4, 8, this.c(MenuKit.lerp(0x33FFFFFF, -1, sel)));
         if (sel > 0.05F) {
            float cx = sx + sw * 0.5F;
            float cy = swY + sw * 0.5F;
            float chk = sw * 0.26F;
            float lum = (float)(((color >> 16) & 0xFF) * 3 + ((color >> 8) & 0xFF) * 6 + (color & 0xFF)) / 2550.0F;
            int cc = lum > 0.6F ? 0xFF14151A : -1;
            Smooth.polyline(
               var1,
               new float[]{cx - chk, cx - chk * 0.15F, cx + chk},
               new float[]{cy, cy + chk * 0.75F, cy - chk * 0.65F},
               new float[]{1.6F, 1.6F, 1.6F},
               new int[]{this.c(MenuKit.withAlpha(cc, Math.round(255.0F * Math.min(1.0F, sel)))), this.c(MenuKit.withAlpha(cc, Math.round(255.0F * Math.min(1.0F, sel)))), this.c(MenuKit.withAlpha(cc, Math.round(255.0F * Math.min(1.0F, sel))))},
               3
            );
         }
         this.settingsHit("accentOpt", sx, swY, sw, sw, color);
      }

      // Hue bar
      int barX = left + 12;
      int barW = width - 24;
      int barH = 10;
      this.hueX = barX;
      this.hueY = Math.round(y + 74.0F);
      this.hueW = barW;
      int segs = 48;
      for (int i = 0; i < segs; i++) {
         int x0 = barX + (int)Math.round((double)i * barW / segs);
         int x1 = barX + (int)Math.round((double)(i + 1) * barW / segs);
         Smooth.rect(var1, x0, this.hueY, Math.max(1, x1 - x0), barH, 0, this.c(hsvToRgb((float)i / segs, 1.0F, 1.0F)));
      }
      Smooth.outline(var1, barX - 1, this.hueY - 1, barW + 2, barH + 2, 3, this.c(0x33FFFFFF));
      int hueKnob = barX + Math.round(this.pickHue * (barW - 1));
      Smooth.circle(var1, hueKnob, this.hueY + barH / 2, 6, this.c(0xD9000000));
      Smooth.circle(var1, hueKnob, this.hueY + barH / 2, 4, this.c(-1));
      this.settingsHit("colorHue", barX, this.hueY - 4, barW, barH + 8, null);

      // Brightness bar
      this.briX = barX;
      this.briY = Math.round(y + 94.0F);
      this.briW = barW;
      for (int i = 0; i < segs; i++) {
         int x0 = barX + (int)Math.round((double)i * barW / segs);
         int x1 = barX + (int)Math.round((double)(i + 1) * barW / segs);
         Smooth.rect(var1, x0, this.briY, Math.max(1, x1 - x0), barH, 0, this.c(hsvToRgb(this.pickHue, 1.0F, 0.06F + 0.94F * ((float)i / (segs - 1)))));
      }
      Smooth.outline(var1, barX - 1, this.briY - 1, barW + 2, barH + 2, 3, this.c(0x33FFFFFF));
      int briKnob = barX + Math.round(this.pickBri * (barW - 1));
      Smooth.circle(var1, briKnob, this.briY + barH / 2, 6, this.c(0xD9000000));
      Smooth.circle(var1, briKnob, this.briY + barH / 2, 4, this.c(-1));
      this.settingsHit("colorBri", barX, this.briY - 4, barW, barH + 8, null);

      y += colorCardH + 10.0F;

      // Menu size
      int sizeCardH = 66;
      this.settingsCard(var1, left, width, y, sizeCardH);
      this.text(var1, "Menu Size", "geist-semibold.ttf", left + 12, y + 16.0F, 8.4F, -723723);
      this.text(var1, "How big the RightShift menu is in every menu style.", "geist-medium.ttf", left + 12, y + 28.0F, 6.2F, -10724252);
      int stepW = 26;
      int stepH = 22;
      int sizeY = Math.round(y + 38.0F);
      int minusX = left + 12;
      int plusX = minusX + stepW + 76;
      boolean inSize = var3 >= areaTop && var3 < areaBottom;
      boolean minusHover = inSize && var2 >= minusX && var2 < minusX + stepW && var3 >= sizeY && var3 < sizeY + stepH;
      boolean plusHover = inSize && var2 >= plusX && var2 < plusX + stepW && var3 >= sizeY && var3 < sizeY + stepH;
      float mh = this.anim("sizeHover", "m", minusHover, 12.0F);
      float ph = this.anim("sizeHover", "p", plusHover, 12.0F);
      Smooth.rect(var1, minusX, sizeY, stepW, stepH, 6, this.c(MenuKit.lerp(0x16FFFFFF, 0x32FFFFFF, mh)));
      Smooth.rect(var1, plusX, sizeY, stepW, stepH, 6, this.c(MenuKit.lerp(0x16FFFFFF, 0x32FFFFFF, ph)));
      Smooth.outline(var1, minusX, sizeY, stepW, stepH, 6, this.c(MenuKit.withAlpha(accent, 60)));
      Smooth.outline(var1, plusX, sizeY, stepW, stepH, 6, this.c(MenuKit.withAlpha(accent, 60)));
      this.text(var1, "-", "geist-semibold.ttf", minusX + 11.0F, sizeY + 15.0F, 8.0F, MenuKit.lerp(-7434602, -723723, mh));
      this.text(var1, "+", "geist-semibold.ttf", plusX + 10.0F, sizeY + 15.0F, 8.0F, MenuKit.lerp(-7434602, -723723, ph));
      String pct = Math.round(ClientSettings.rshiftMenuSize() * 100.0F) + "%";
      float pctW = width(pct, "geist-semibold.ttf", 7.4F);
      this.text(var1, pct, "geist-semibold.ttf", (minusX + stepW + plusX - pctW) / 2.0F, sizeY + 15.0F, 7.4F, -723723);
      this.settingsHit("sizeMinus", minusX, sizeY, stepW, stepH, null);
      this.settingsHit("sizePlus", plusX, sizeY, stepW, stepH, null);

      y += sizeCardH + 10.0F;

      // Every client setting directly in this tab
      if (clientSettings != null) {
         int rowsH = clientSettings.settings().size() * 28 + 24;
         int csCardH = 48 + rowsH + 6;
         this.settingsCard(var1, left, width, y, csCardH);
         this.text(var1, "Client Settings", "geist-semibold.ttf", left + 12, y + 16.0F, 8.4F, -723723);
         this.text(var1, "Every client option, right inside this menu.", "geist-medium.ttf", left + 12, y + 28.0F, 6.2F, -10724252);
         var1.fill(left + 12, Math.round(y + 36.0F), right - 12, Math.round(y + 37.0F), this.c(385875967));
         this.pane.render(var1, left + 14, Math.round(y + 42.0F), width - 28, rowsH, var2, var3, this.alpha * this.localAlpha, this.delta);
         y += csCardH + 8.0F;
      } else {
         y += 8.0F;
      }
      var1.disableScissor();
      this.localAlpha = prevAlpha;
      this.settingsContent = y - areaTop + this.settingsScroll;
      float maxScroll = Math.max(0.0F, this.settingsContent - this.settingsView);
      this.settingsScrollTarget = Math.max(0.0F, Math.min(this.settingsScrollTarget, maxScroll));
      if (maxScroll > 1.0F) {
         float track = this.settingsView - 4.0F;
         float thumb = Math.max(20.0F, track * this.settingsView / this.settingsContent);
         float thumbY = areaTop + 2.0F + (track - thumb) * (this.settingsScroll / maxScroll);
         Smooth.rect(var1, right + 3, Math.round(thumbY), 2, Math.round(thumb), 1, this.c(989855743));
      }
   }

   private void openClientSettings() {
      HModule target = null;
      for (HModule item : HeriumModules.all()) {
         if ("Client Settings".equals(item.name)) {
            target = item;
            break;
         }
      }

      if (target == null) {
         this.switchTab(HeriumPanelScreen.Tab.SETTINGS);
         return;
      }

      tab = HeriumPanelScreen.Tab.MODULES;
      category = target.category;
      this.search = "";
      this.selected = target;
      this.pane.show(target);
      this.scrollTarget = 0.0F;
      this.scroll = 0.0F;
      UiSounds.click();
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

   private HeriumPanelScreen.Hit hitAt(double var1, double var3) {
      for (int var5 = this.hits.size() - 1; var5 >= 0; var5--) {
         if (this.hits.get(var5).contains(var1, var3)) {
            return this.hits.get(var5);
         }
      }

      return null;
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (this.closing) {
         return true;
      }

      double var4 = var1.x() / this.z;
      double var6 = var1.y() / this.z;
      int var8 = var1.button();
      if (var8 == 0 && this.overGrip(var4, var6)) {
         this.resizing = true;
         this.resizeX = var4;
         this.resizeY = var6;
         this.resizeW = this.ww;
         this.resizeH = this.wh;
         return true;
      }

      if (var8 == 0 && this.draggingDrawerHit(var4, var6)) {
         this.draggingDrawer = true;
         this.dragGrabX = var4 - this.drawerX;
         this.dragGrabY = var6 - this.drawerY;
         return true;
      }

      if (this.binding != null) {
         int mouseKey = dev.octoclient.util.KeyState.mouseCode(var8);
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

      boolean var3 = tab != HeriumPanelScreen.Tab.MODULES || this.selected != null;
      if (var3 && this.pane.click(var4, var6, var8, var2)) {
         return true;
      }

      HeriumPanelScreen.Hit var10 = this.hitAt(var4, var6);
      if (var10 == null) {
         return true;
      }

      switch (var10.kind()) {
         case "tab":
            HeriumPanelScreen.Tab wanted = (HeriumPanelScreen.Tab)var10.target();
            if (wanted == HeriumPanelScreen.Tab.HUD) {
               this.switchTab(HeriumPanelScreen.Tab.MODULES);
               category = HCategory.HUD;
               this.search = "";
               this.selected = null;
               this.pane.show(null);
            } else if (wanted == HeriumPanelScreen.Tab.CONFIGS) {
               this.pane.commit();
               OctoMenuState.openConfigs();
               Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this.parent));
            } else if (wanted != tab) {
               this.switchTab(wanted);
            }

            UiSounds.click();
            break;
         case "close":
            this.onClose();
            break;
         case "editHud":
            this.pane.commit();
            this.openPurxiyHudEditor();
            break;
         case "styleOpt":
            String picked = (String)var10.target();
            ClientSettings.setRshiftMenuStyle(picked);
            UiSounds.click();
            if (ClientSettings.isCorzMenuStyle(picked)) {
               this.pane.commit();
               Minecraft.getInstance().setScreenAndShow(new CorzMenuScreen(this.parent, false));
               return true;
            }
            break;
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
            this.openClientSettings();
            break;
         case "colorHue":
            this.draggingColor = 1;
            this.applyColorDrag(var4, var6, false);
            break;
         case "colorBri":
            this.draggingColor = 2;
            this.applyColorDrag(var4, var6, false);
            break;
         case "accentOpt":
            int pickedColor = (Integer)var10.target();
            dev.octoclient.module.setting.ColorSetting accentTheme = ClientSettings.accentThemeSetting();
            if (accentTheme != null) {
               accentTheme.setRgba((pickedColor >> 16) & 0xFF, (pickedColor >> 8) & 0xFF, pickedColor & 0xFF, 255);
               ConfigManager.save();
            }

            UiSounds.click();
            break;
         case "cosKind":
            this.cosmeticFilter = (CosmeticKind)var10.target();
            this.selected = null;
            this.pane.show(null);
            this.scrollTarget = 0.0F;
            this.scroll = 0.0F;
            UiSounds.click();
            break;
         case "cat":
            category = (HCategory)var10.target();
            if (category != HCategory.COSMETICS) {
               this.cosmeticFilter = null;
            } else {
               this.selected = null;
               this.pane.show(null);
            }
            this.search = "";
            this.selected = null;
            this.pane.show(null);
            this.scrollTarget = 0.0F;
            this.scroll = 0.0F;
            UiSounds.click();
            break;
         case "cosToggle":
            HModule toggled = (HModule)var10.target();
            toggled.toggle();
            MenuKit.touch(toggled);
            UiSounds.moduleToggle(toggled.isActive());
            ConfigManager.save();
            break;
         case "card":
            this.clickCard((HModule)var10.target(), var8);
            break;
         case "drawerClose":
            this.selected = null;
            this.pane.show(null);
            UiSounds.click();
            break;
         case "lockCancel":
            category = HCategory.ALL;
            UiSounds.click();
            break;
         case "lockOpen":
            SecretTabUnlock.unlock();
            UiSounds.click();
      }

      return true;
   }

   private void clickCard(HModule var1, int var2) {
      if (var2 == 2) {
         this.binding = var1.bindable() ? var1 : null;
         UiSounds.click();
      } else if ("Client Settings".equals(var1.name)) {
         this.selected = this.selected == var1 ? null : var1;
         this.pane.show(this.selected);
         UiSounds.click();
      } else if (var2 != 1 && !MenuKit.opensMenu(var1)) {
         var1.toggle();
         MenuKit.touch(var1);
         UiSounds.moduleToggle(var1.isActive());
         ConfigManager.save();
      } else {
         this.selected = this.selected == var1 ? null : var1;
         this.pane.show(this.selected);
         UiSounds.click();
      }
   }

   private void syncPick(int rgb) {
      float r = (float)((rgb >> 16) & 0xFF) / 255.0F;
      float g = (float)((rgb >> 8) & 0xFF) / 255.0F;
      float b = (float)(rgb & 0xFF) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float d = max - min;
      float h = this.pickHue;
      if (d > 1.0E-5F) {
         if (max == r) {
            h = ((g - b) / d + 6.0F) % 6.0F;
         } else if (max == g) {
            h = (b - r) / d + 2.0F;
         } else {
            h = (r - g) / d + 4.0F;
         }
         h /= 6.0F;
      }
      this.pickHue = h;
      this.pickBri = max;
      this.pickRgb = rgb;
   }

   private static int hsvToRgb(float h, float s, float v) {
      h = ((h % 1.0F) + 1.0F) % 1.0F;
      float hf = h * 6.0F;
      int i = (int)hf % 6;
      float f = hf - (float)(int)hf;
      float p = v * (1.0F - s);
      float q = v * (1.0F - f * s);
      float t = v * (1.0F - (1.0F - f) * s);
      float r;
      float g;
      float b;
      switch (i) {
         case 0: r = v; g = t; b = p; break;
         case 1: r = q; g = v; b = p; break;
         case 2: r = p; g = v; b = t; break;
         case 3: r = p; g = q; b = v; break;
         case 4: r = t; g = p; b = v; break;
         default: r = v; g = p; b = q;
      }
      return 0xFF000000 | Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   private void applyColorDrag(double mx, double my, boolean save) {
      if (this.draggingColor == 1) {
         this.pickHue = Math.max(0.0F, Math.min(1.0F, (float)((mx - this.hueX) / Math.max(1, this.hueW - 1))));
      } else if (this.draggingColor == 2) {
         this.pickBri = Math.max(0.06F, Math.min(1.0F, (float)((mx - this.briX) / Math.max(1, this.briW - 1))));
      } else {
         return;
      }
      int rgb = hsvToRgb(this.pickHue, 1.0F, this.pickBri) & 0xFFFFFF;
      this.pickRgb = rgb;
      dev.octoclient.module.setting.ColorSetting accentTheme = ClientSettings.accentThemeSetting();
      if (accentTheme != null) {
         accentTheme.setRgba((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
      }
      if (save) {
         ConfigManager.save();
      }
   }

   private boolean draggingDrawerHit(double var1, double var3) {
      return tab == HeriumPanelScreen.Tab.MODULES
         && category != HCategory.COSMETICS
         && this.drawerModule != null
         && this.drawerW > 0
         && this.drawerAnim > 0.05F
         && var1 >= this.drawerX
         && var1 < this.drawerX + this.drawerW - 26
         && var3 >= this.drawerY
         && var3 < this.drawerY + 22;
   }

   public boolean mouseDragged(MouseButtonEvent var1, double var2, double var4) {
      if (this.draggingColor != 0) {
         this.applyColorDrag(var1.x() / this.z, var1.y() / this.z, false);
         return true;
      }

      if (this.draggingDrawer) {
         double var6 = var1.x() / this.z - this.dragGrabX;
         double var8 = var1.y() / this.z - this.dragGrabY;
         int maxX = Math.max(4, this.vw - this.drawerW - 4);
         int maxY = Math.max(4, this.vh - this.wh - 4);
         int nx = (int)Math.round(Math.clamp(var6, 4.0, maxX));
         int ny = (int)Math.round(Math.clamp(var8, 4.0, maxY));
         this.drawerOffX = nx - this.drawerBaseX;
         this.drawerOffY = ny - this.wy;
         return true;
      }

      if (this.resizing) {
         double var6 = var1.x() / this.z;
         double var8 = var1.y() / this.z;
         int var10 = (int)Math.round(this.resizeW + (var6 - this.resizeX) * 2.0);
         int var11 = (int)Math.round(this.resizeH + (var8 - this.resizeY) * 2.0);
         options().panelWidth.set(Math.round(Math.clamp(var10, 380, this.vw - 8) * 100.0F / this.vw));
         options().panelHeight.set(Math.round(Math.clamp(var11, 250, this.vh - 8) * 100.0F / this.vh));
         return true;
      } else {
         return this.pane.drag(var1.x() / this.z, var1.y() / this.z) || super.mouseDragged(var1, var2, var4);
      }
   }

   public boolean mouseReleased(MouseButtonEvent var1) {
      if (this.draggingColor != 0) {
         this.draggingColor = 0;
         ConfigManager.save();
         return true;
      }

      if (this.draggingDrawer) {
         this.draggingDrawer = false;
         return true;
      }

      if (this.resizing) {
         this.resizing = false;
         ConfigManager.save();
         return true;
      } else {
         return this.pane.release() || super.mouseReleased(var1);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      boolean var9 = InputConstants.isKeyDown(this.minecraft.getWindow(), 341) || InputConstants.isKeyDown(this.minecraft.getWindow(), 345);
      boolean var10 = InputConstants.isKeyDown(this.minecraft.getWindow(), 340);
      if ((tab != HeriumPanelScreen.Tab.MODULES || this.selected != null) && this.pane.scroll(var1 /= this.z, var3 /= this.z, var7, var9, var10)) {
         return true;
      }

      if (tab != HeriumPanelScreen.Tab.MODULES) {
         this.settingsScrollTarget = Math.max(0.0F, this.settingsScrollTarget - (float)var7 * 26.0F);
         return true;
      }

      if (var9 && var7 != 0.0) {
         options().panelScale.set(options().panelScale.get() + (var7 > 0.0 ? 10 : -10));
         ConfigManager.save();
         return true;
      }

      if (tab == HeriumPanelScreen.Tab.MODULES && var1 >= this.gridX && var1 < this.gridX + this.gridW + 6 && var3 >= this.gridY && var3 < this.gridY + this.gridH) {
         float step = category == HCategory.COSMETICS ? 63.0F : 31.0F;
         this.scrollTarget = Math.max(0.0F, Math.min(Math.max(0.0F, this.content - this.view), this.scrollTarget - (float)var7 * step));
      }

      return true;
   }

   public boolean keyPressed(KeyEvent var1) {
      if (this.closing) {
         return true;
      }

      int var2 = var1.key();
      if (this.binding == null) {
         if (this.pane.key(var1)) {
            return true;
         }

         if (var2 == 259 && !this.search.isEmpty()) {
            this.search = this.search.substring(0, this.search.length() - 1);
            UiSounds.key(0.7F);
            return true;
         }

         if (var2 == 256) {
            if (!this.search.isEmpty()) {
               this.search = "";
            } else if (this.selected != null) {
               this.selected = null;
               this.pane.show(null);
            } else {
               this.onClose();
            }

            return true;
         } else if (var2 == options().getKey() && this.search.isEmpty() && !this.pane.typing()) {
            this.onClose();
            return true;
         } else {
            return super.keyPressed(var1);
         }
      } else {
         this.binding.setKey(var2 != 256 && var2 != 259 && var2 != 261 ? var2 : -1);
         UiSounds.keybind(this.binding.getKey() != -1);
         this.binding = null;
         this.swallowUntil = System.currentTimeMillis() + 150L;
         ConfigManager.save();
         return true;
      }
   }

   public boolean charTyped(CharacterEvent var1) {
      if (!this.closing && var1.isAllowedChatCharacter()) {
         if (System.currentTimeMillis() < this.swallowUntil) {
            this.swallowUntil = 0L;
            return true;
         }

         if (this.pane.typed(var1)) {
            return true;
         }

         if (tab != HeriumPanelScreen.Tab.MODULES) {
            return true;
         }

         String var2 = var1.codepointAsString();
         if (this.search.isEmpty() && var2.isBlank()) {
            return true;
         }

         if (this.search.length() < 40) {
            this.search = this.search + var2;
            this.selected = null;
            this.pane.show(null);
            this.scrollTarget = 0.0F;
            this.scroll = 0.0F;
            UiSounds.key(1.0F);
         }

         return true;
      } else {
         return true;
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      this.renderPanel(new GuiGraphics(gfx), mouseX, mouseY, partial);
   }

   private record Hit(String kind, float x, float y, float w, float h, Object target) {
      boolean contains(double var1, double var3) {
         return var1 >= this.x && var3 >= this.y && var1 < this.x + this.w && var3 < this.y + this.h;
      }
   }

   private record Key(String tag, Object target) {
   }

   private enum Tab {
      MODULES("Modules"),
      HUD("HUD"),
      CONFIGS("Configs"),
      SETTINGS("Settings");

      final String label;

      Tab(String nullxx) {
         this.label = nullxx;
      }
   }
}