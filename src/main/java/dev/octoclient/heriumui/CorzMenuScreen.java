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

public final class CorzMenuScreen extends Screen {
   private static final ExactImage OCTO = new ExactImage("textures/brand/octoclient.png");
   private static final HCategory[] SIDEBAR = new HCategory[]{
      HCategory.ALL, HCategory.COMBAT, HCategory.MOVEMENT, HCategory.RENDER, HCategory.PLAYER,
      HCategory.WORLD, HCategory.UTILITY, HCategory.HUD, HCategory.COSMETICS, HCategory.CLIENT, HCategory.SECRET
   };
   private static final int TOP_H = 30;
   private static final int SIDE_W = 122;
   private static final int CARD_H = 26;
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
   private static CorzMenuScreen.Tab tab = CorzMenuScreen.Tab.MODULES;
   private static HCategory category = HCategory.ALL;
   private static boolean acUnlocked;
   private final List<CorzMenuScreen.Hit> hits = new ArrayList<>();
   private final Map<CorzMenuScreen.Key, Float> animations = new HashMap<>();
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
   private double resizeX;
   private double resizeY;
   private int resizeW;
   private int resizeH;
   private String tooltip;
   private CosmeticKind cosmeticFilter;

   private final Screen parent;

   public CorzMenuScreen() {
      this(null, false);
   }

   public CorzMenuScreen(Screen parent) {
      this(parent, false);
   }

   public CorzMenuScreen(Screen parent, boolean openSecret) {
      super(Component.literal("Corz"));
      this.parent = parent;
      tab = CorzMenuScreen.Tab.MODULES;
      if (openSecret && SecretTabUnlock.isUnlocked()) {
         category = HCategory.SECRET;
      }
   }

   private static HeriumConfig options() {
      return HeriumConfig.INSTANCE;
   }

   public void openSettings(HModule var1) {
      tab = CorzMenuScreen.Tab.MODULES;
      this.selected = var1;
      this.pane.show(var1);
   }

   public void openSettingsTab() {
      this.switchTab(CorzMenuScreen.Tab.SETTINGS);
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      if (tab != CorzMenuScreen.Tab.SETTINGS) {
         tab = CorzMenuScreen.Tab.MODULES;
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
      this.ww = Math.clamp(Math.round(this.vw * var1.panelWidth.get() / 100.0F), Math.min(380, this.vw - 8), this.vw - 8);
      this.wh = Math.clamp(Math.round(this.vh * var1.panelHeight.get() / 100.0F), Math.min(250, this.vh - 8), this.vh - 8);
      this.wx = (this.vw - this.ww) / 2;
      this.wy = (this.vh - this.wh) / 2;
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

   private void switchTab(CorzMenuScreen.Tab var1) {
      tab = var1;
      this.selected = null;
      this.binding = null;
      this.scrollTarget = 0.0F;
      this.scroll = 0.0F;
      this.pane.show(null);
   }

   private float anim(String var1, Object var2, boolean var3, float var4) {
      CorzMenuScreen.Key var5 = new CorzMenuScreen.Key(var1, var2);
      float var6 = MenuKit.approach(this.animations.getOrDefault(var5, var3 ? 1.0F : 0.0F), var3 ? 1.0F : 0.0F, var4, this.delta);
      this.animations.put(var5, var6);
      return var6;
   }

   private int c(int var1) {
      return MenuKit.alpha(var1, this.alpha);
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
      this.hits.add(new CorzMenuScreen.Hit(var1, var2, var3, var4, var5, var6));
   }

   private void toggle(GuiGraphics var1, float var2, float var3, float var4) {
      int var5 = Math.round(var2);
      int var6 = Math.round(var3);
      int var7 = CorzTheme.accent();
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
         super.extractRenderState(var1.extractor, var2, var3, var4);
         this.hits.clear();
         this.tooltip = null;
         this.layout();
         var1.pose().pushMatrix();
         var1.pose().scale(this.z, this.z);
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
         int var14 = CorzTheme.accent();
         int var15 = Math.round(Math.min(170.0F, this.ww * 0.3F));
         MenuKit.shadow(var1, this.wx, this.wy, this.ww, this.wh, 8, this.alpha);
         Smooth.rect(var1, this.wx, this.wy, this.ww, this.wh, 8, this.c(Theme.opacity(-166982382)));
         var1.enableScissor(this.wx + 1, this.wy + 1, this.wx + this.ww - 1, this.wy + this.wh - 1);
         Smooth.glow(var1, this.wx + Math.round(this.ww * 0.32F), this.wy, var15, this.c(MenuKit.withAlpha(var14, 52)));
         Smooth.glow(var1, this.wx + Math.round(this.ww * 0.68F), this.wy + this.wh, var15, this.c(MenuKit.withAlpha(var14, 30)));
         var1.disableScissor();
         Smooth.outline(var1, this.wx, this.wy, this.ww, this.wh, 8, this.c(654311423));
         float var16 = this.wh * 0.24F;
         Mono.watermark(var1, this.wx + this.ww - 40.0F - Mono.watermarkWidth(var16), this.wy + this.wh - var16 - 16.0F, var16, Math.round(13.0F * this.alpha));
         this.drawTop(var1, var12, var13);
         var1.fill(this.wx + 1, this.wy + 30, this.wx + this.ww - 1, this.wy + 30 + 1, this.c(385875967));
         if (tab == CorzMenuScreen.Tab.MODULES) {
            this.drawModules(var1, var12, var13);
         } else {
            this.drawTabSettings(var1, var12, var13);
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

      for (CorzMenuScreen.Tab var9 : CorzMenuScreen.Tab.values()) {
         if (var9 == CorzMenuScreen.Tab.HUD) {
            continue;
         }

         float var10 = width(var9.label, "geist-semibold.ttf", 7.2F) + 18.0F;
         float var11 = 18.0F;
         float var12 = this.wy + 6;
         boolean var13 = var2 >= var5 && var2 < var5 + var10 && var3 >= var12 && var3 < var12 + var11;
         float var14 = this.anim("tab", var9, var13, 8.0F);
         float var15 = this.anim("tabOn", var9, var9 == tab, 8.0F);
         int var16 = CorzTheme.accent();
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

      String editLabel = "Edit HUD";
      float editW = width(editLabel, "geist-semibold.ttf", 7.0F) + 26.0F;
      float closeX = this.wx + this.ww - 22;
      float editX = closeX - 6.0F - editW;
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
         int var18 = CorzTheme.accent();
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
      int var30 = category == HCategory.COSMETICS || this.selected == null ? var29 : Math.round(var29 * 0.46F - 4.0F);
      int var31 = Math.min(170, var30);
      Smooth.rect(var1, var28, var5 + 10, var31, 18, 9, this.c(251658239));
      Smooth.outline(var1, var28, var5 + 10, var31, 18, 9, this.c(this.search.isEmpty() ? 452984831 : MenuKit.withAlpha(CorzTheme.accent(), 200)));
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
            Smooth.rect(var1, chipX, chipY, cw, chipH, 7, this.c(sel ? CorzTheme.accent() : (hover ? MenuKit.withAlpha(16777215, 36) : MenuKit.withAlpha(16777215, 14))));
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
         if (category != HCategory.COSMETICS && this.selected != null) {
            this.drawDrawer(var1, var28 + var30 + 10, var5 + 10, var29 - var30 - 10, this.wy + this.wh - 10 - (var5 + 10), var2, var3);
         }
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
      int var5 = this.selected == null || cosmetics ? 2 : 1;
      float var6 = (float)(this.gridW - 5 * (var5 - 1)) / var5;
      int var7 = (var2.size() + var5 - 1) / var5;
      int cardH = cosmetics ? 58 : 26;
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

         for (int var9 = 0; var9 < var2.size(); var9++) {
            HModule var10 = (HModule)var2.get(var9);
            float var11 = this.gridX + var9 % var5 * (var6 + 5.0F);
            float var12 = this.gridY + var9 / var5 * step - this.scroll;
            if (!(var12 + cardH < this.gridY) && !(var12 > this.gridY + this.gridH)) {
               boolean var13 = var8 && var3 >= var11 && var3 < var11 + var6 && var4 >= var12 && var4 < var12 + cardH;
               if (cosmetics) {
                  this.drawCosmeticCard(var1, var10, var11, var12, var6, var13);
               } else {
                  this.drawCard(var1, var10, var11, var12, var6, var13);
               }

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
      int var13 = CorzTheme.accent();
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
      int var11 = Math.round(var4);
      int var12 = Math.round(var5);
      int var13 = CorzTheme.accent();
      if (var2.cardBackgroundEnabled()) {
         Smooth.rect(var1, var10, var11, var12, 26, 6, this.c(MenuKit.lerp(201326591, 452984831, var8)));
         if (var9 > 0.01F) {
            Smooth.rect(var1, var10, var11, var12, 26, 6, this.c(MenuKit.withAlpha(var13, Math.round(36.0F * var9))));
         }
      }

      Smooth.outline(var1, var10, var11, var12, 26, 6, this.c(MenuKit.lerp(MenuKit.lerp(318767103, 822083583, var8), MenuKit.withAlpha(var13, 160), var9)));
      if (var2 == this.selected) {
         Smooth.outline(var1, var10, var11, var12, 26, 6, this.c(-655035147));
      }

      float var14 = var3 + var5 - 30.0F;
      this.toggle(var1, var14, var4 + 7.0F, var9);
      float var15 = var14 - 8.0F;
      boolean var7 = var2 == this.binding;
      if (var7 || var2.getKey() != -1) {
         String var17 = var7 ? "..." : MenuKit.keyName(var2.getKey()).toUpperCase(Locale.ROOT);
         float var18 = width(var17, "geist-semibold.ttf", 6.4F) + 10.0F;
         Smooth.rect(var1, Math.round(var15 - var18), var11 + 7, Math.round(var18), 12, 4, this.c(var7 ? MenuKit.withAlpha(var13, 90) : 352321535));
         Smooth.outline(var1, Math.round(var15 - var18), var11 + 7, Math.round(var18), 12, 4, this.c(var7 ? MenuKit.withAlpha(var13, 210) : 486539263));
         this.text(var1, var17, "geist-semibold.ttf", var15 - var18 + 5.0F, var11 + 15.6F, 6.4F, var7 ? -723723 : -7434602);
         var15 -= var18 + 8.0F;
      }

      String var22 = Theme.label(var2.name);
      float var23 = Math.max(30.0F, var15 - var3 - 12.0F);
      String var19 = fit(var22, "geist-semibold.ttf", var23, 7.6F);
      this.text(var1, var19, "geist-semibold.ttf", var3 + 10.0F, var4 + 16.6F, 7.6F, MenuKit.lerp(-2829096, -723723, Math.max(var9, var8)));
      float var20 = var3 + 10.0F + width(var19, "geist-semibold.ttf", 7.6F) + 9.0F;
      String var21 = fit(var2.description, "geist-medium.ttf", var15 - var20, 6.4F);
      if (!var21.isEmpty()) {
         this.text(var1, var21, "geist-medium.ttf", var20, var4 + 16.2F, 6.4F, -10724252);
      }
   }

   private void drawDrawer(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      Smooth.rect(var1, var2, var3, var4, var5, 7, this.c(201326591));
      Smooth.outline(var1, var2, var3, var4, var5, 7, this.c(452984831));
      this.text(var1, fit(Theme.label(this.selected.name), "geist-semibold.ttf", var4 - 40, 8.6F), "geist-semibold.ttf", var2 + 10, var3 + 17.0F, 8.6F, -723723);
      this.text(var1, fit(this.selected.description, "geist-medium.ttf", var4 - 20, 6.4F), "geist-medium.ttf", var2 + 10, var3 + 29.0F, 6.4F, -10724252);
      float var8 = var2 + var4 - 18;
      boolean var9 = var6 >= var8 - 4.0F && var6 < var8 + 14.0F && var7 >= var3 + 6 && var7 < var3 + 22;
      Icons.draw(var1, Icons.Icon.CLOSE, Math.round(var8), var3 + 9, 8, this.c(var9 ? -723723 : -10724252));
      this.hit("drawerClose", var8 - 4.0F, var3 + 6, 18.0F, 16.0F, null);
      var1.fill(var2 + 1, var3 + 37, var2 + var4 - 1, var3 + 38, this.c(385875967));
      this.pane.render(var1, var2 + 10, var3 + 44, var4 - 22, var5 - 50, var6, var7, this.alpha, this.delta);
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
         this.c(MenuKit.lerp(CorzTheme.accent(), -1, 0.35F * this.anim("lockOpen", this, var17, 8.0F)))
      );
      String var18 = "Cancel";
      String var19 = "Unlock";
      this.text(var1, var18, "geist-semibold.ttf", var14 + (var20 - width(var18, "geist-semibold.ttf", 7.2F)) / 2.0F, var12 + 13.2F, 7.2F, -723723);
      this.text(var1, var19, "geist-semibold.ttf", var15 + (var20 - width(var19, "geist-semibold.ttf", 7.2F)) / 2.0F, var12 + 13.2F, 7.2F, -15856112);
      this.hit("lockCancel", var14, var12, var20, var11, null);
      this.hit("lockOpen", var15, var12, var20, var11, null);
   }

   private void drawTabSettings(GuiGraphics var1, int var2, int var3) {
      int left = this.wx + 24;
      int right = this.wx + this.ww - 24;
      int width = right - left;
      int y = this.wy + 30 + 1;
      this.text(var1, "Settings", "geist-semibold.ttf", left, y + 22.0F, 10.0F, -723723);
      this.text(var1, fit("RightShift menu and client options", "geist-medium.ttf", width, 6.8F), "geist-medium.ttf", left, y + 35.0F, 6.8F, -7434602);
      var1.fill(left, y + 43, right, y + 44, this.c(385875967));
      int cardY = y + 54;
      int cardH = 118;
      Smooth.rect(var1, left, cardY, width, cardH, 7, this.c(201326591));
      Smooth.outline(var1, left, cardY, width, cardH, 7, this.c(452984831));
      this.text(var1, "RShift Menu", "geist-semibold.ttf", left + 12, cardY + 16.0F, 8.0F, -723723);
      this.text(var1, "Choose which menu opens when you press Right Shift.", "geist-medium.ttf", left + 12, cardY + 28.0F, 6.4F, -10724252);
      String current = ClientSettings.rshiftMenuStyle();
      String[] styles = ClientSettings.RSHIFT_MENU_STYLES.toArray(new String[0]);
      int gap = 6;
      int bw = Math.max(70, (width - 24 - gap * 2) / 3);
      int bh = 24;
      int bx0 = left + 12;
      int by0 = cardY + 42;
      for (int i = 0; i < styles.length; i++) {
         int bx = bx0 + (i % 3) * (bw + gap);
         int by = by0 + (i / 3) * (bh + 6);
         boolean selected = styles[i].equals(current);
         boolean hover = var2 >= bx && var2 < bx + bw && var3 >= by && var3 < by + bh;
         Smooth.rect(var1, bx, by, bw, bh, 6, this.c(selected ? CorzTheme.accent() : (hover ? MenuKit.withAlpha(16777215, 22) : MenuKit.withAlpha(16777215, 10))));
         Smooth.outline(var1, bx, by, bw, bh, 6, this.c(selected ? 0xFFD6C7FF : 0x338B5CF6));
         this.text(var1, styles[i], "geist-semibold.ttf", bx + 10, by + 15.0F, 6.8F, selected ? -15856112 : (hover ? -723723 : -4012338));
         this.hit("styleOpt", bx, by, bw, bh, styles[i]);
      }

      int card2Y = cardY + cardH + 10;
      Smooth.rect(var1, left, card2Y, width, 78, 7, this.c(201326591));
      Smooth.outline(var1, left, card2Y, width, 78, 7, this.c(452984831));
      this.text(var1, "Menu Size", "geist-semibold.ttf", left + 12, card2Y + 16.0F, 8.0F, -723723);
      this.text(var1, "How big the RightShift menu is in every menu style.", "geist-medium.ttf", left + 12, card2Y + 28.0F, 6.4F, -10724252);
      int minusX = left + 12;
      int plusX = minusX + 28 + 72;
      int sizeY = card2Y + 40;
      boolean minusHover = var2 >= minusX && var2 < minusX + 24 && var3 >= sizeY && var3 < sizeY + 22;
      boolean plusHover = var2 >= plusX && var2 < plusX + 24 && var3 >= sizeY && var3 < sizeY + 22;
      Smooth.rect(var1, minusX, sizeY, 24, 22, 6, this.c(minusHover ? MenuKit.withAlpha(16777215, 28) : MenuKit.withAlpha(16777215, 12)));
      Smooth.rect(var1, plusX, sizeY, 24, 22, 6, this.c(plusHover ? MenuKit.withAlpha(16777215, 28) : MenuKit.withAlpha(16777215, 12)));
      Smooth.outline(var1, minusX, sizeY, 24, 22, 6, this.c(0x338B5CF6));
      Smooth.outline(var1, plusX, sizeY, 24, 22, 6, this.c(0x338B5CF6));
      this.text(var1, "-", "geist-semibold.ttf", minusX + 10, sizeY + 15.0F, 7.5F, -723723);
      this.text(var1, "+", "geist-semibold.ttf", plusX + 9, sizeY + 15.0F, 7.5F, -723723);
      this.text(var1, Math.round(ClientSettings.rshiftMenuSize() * 100.0F) + "%", "geist-medium.ttf", minusX + 34, sizeY + 15.0F, 6.8F, -723723);
      this.hit("sizeMinus", minusX, sizeY, 24, 22, null);
      this.hit("sizePlus", plusX, sizeY, 24, 22, null);

      int card3Y = card2Y + 88;
      Smooth.rect(var1, left, card3Y, width, 76, 7, this.c(201326591));
      Smooth.outline(var1, left, card3Y, width, 76, 7, this.c(452984831));
      this.text(var1, "Client Settings", "geist-semibold.ttf", left + 12, card3Y + 16.0F, 8.0F, -723723);
      this.text(var1, "Open the full OctoClient settings page.", "geist-medium.ttf", left + 12, card3Y + 28.0F, 6.4F, -10724252);
      boolean hover = var2 >= left + 12 && var2 < left + 12 + 150 && var3 >= card3Y + 40 && var3 < card3Y + 62;
      Smooth.rect(var1, left + 12, card3Y + 40, 150, 22, 6, this.c(hover ? MenuKit.withAlpha(CorzTheme.accent(), 90) : MenuKit.withAlpha(16777215, 12)));
      Smooth.outline(var1, left + 12, card3Y + 40, 150, 22, 6, this.c(0x338B5CF6));
      this.text(var1, "Open Settings", "geist-semibold.ttf", left + 22, card3Y + 54.0F, 6.8F, -723723);
      this.hit("openSettings", left + 12, card3Y + 40, 150, 22, null);
      int card4Y = card3Y + 86;
      Smooth.rect(var1, left, card4Y, width, 64, 7, this.c(201326591));
      Smooth.outline(var1, left, card4Y, width, 64, 7, this.c(452984831));
      this.text(var1, "Theme Palettes", "geist-semibold.ttf", left + 12, card4Y + 16.0F, 8.0F, -723723);
      this.text(var1, "Click a palette to theme the Corz menu.", "geist-medium.ttf", left + 12, card4Y + 28.0F, 6.4F, -10724252);
      int sw = Math.max(24, (width - 24 - 18) / 4);
      for (int i = 0; i < CorzTheme.NAMES.length; i++) {
         int px = left + 12 + (i % 4) * (sw + 6);
         int py = card4Y + 34 + (i / 4) * 13;
         int ph = 11;
         int color = CorzTheme.colorAt(i);
         boolean sel = CorzTheme.selected() == i;
         boolean hov = var2 >= px && var2 < px + sw && var3 >= py && var3 < py + ph;
         Smooth.rect(var1, px, py, sw, ph, 5, this.c(color));
         if (sel || hov) {
            Smooth.outline(var1, px, py, sw, ph, 5, this.c(sel ? -1 : 654311423));
         }
         this.hit("palette", px, py, sw, ph, i);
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

   private CorzMenuScreen.Hit hitAt(double var1, double var3) {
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

      boolean var3 = tab != CorzMenuScreen.Tab.MODULES || this.selected != null;
      if (var3 && this.pane.click(var4, var6, var8, var2)) {
         return true;
      }

      CorzMenuScreen.Hit var10 = this.hitAt(var4, var6);
      if (var10 == null) {
         return true;
      }

      switch (var10.kind()) {
         case "tab":
            CorzMenuScreen.Tab wanted = (CorzMenuScreen.Tab)var10.target();
            if (wanted == CorzMenuScreen.Tab.HUD) {
               this.switchTab(CorzMenuScreen.Tab.MODULES);
               category = HCategory.HUD;
               this.search = "";
               this.selected = null;
               this.pane.show(null);
            } else if (wanted == CorzMenuScreen.Tab.CONFIGS) {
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
         case "palette":
            CorzTheme.select((Integer)var10.target());
            UiSounds.click();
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
            OctoMenuState.openSettings();
            Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this.parent));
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

   public boolean mouseDragged(MouseButtonEvent var1, double var2, double var4) {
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
      if ((tab != CorzMenuScreen.Tab.MODULES || this.selected != null) && this.pane.scroll(var1 /= this.z, var3 /= this.z, var7, var9, var10)) {
         return true;
      }

      if (var9 && var7 != 0.0) {
         options().panelScale.set(options().panelScale.get() + (var7 > 0.0 ? 10 : -10));
         ConfigManager.save();
         return true;
      }

      if (tab == CorzMenuScreen.Tab.MODULES && var1 >= this.gridX && var1 < this.gridX + this.gridW + 6 && var3 >= this.gridY && var3 < this.gridY + this.gridH) {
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

         if (tab != CorzMenuScreen.Tab.MODULES) {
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