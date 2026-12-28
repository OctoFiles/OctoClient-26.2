package dev.octoclient.module.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.OctoClient;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.Draw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

public class KeystrokesHud extends HudModule {
   private static final int CAP_IDLE = -16119788;
   private static final int CAP_PRESSED = -4907020;
   private static final int CAP_RIM = 520093695;
   private static final int CAP_RIM_PRESSED = -592897;
   private static final int TEXT_IDLE = -4936494;
   private static final int TEXT_PRESSED = -592897;
   private static final boolean FORCE_PRESSED = Boolean.getBoolean("octoclient.keystrokesPressed");
   private static volatile KeystrokesHud instance;
   private static volatile long leftClickUntilNanos;
   private static volatile long rightClickUntilNanos;
   private final NumberSetting scale = new NumberSetting("HUD Scale", "Size of the widget", 1.0, 0.7, 2.5, 0.1);
   private final ModeSetting layout = new ModeSetting("Layout", "Choose key cap density", "Grid", List.of("Grid", "Compact"));
   private final ModeSetting mode = new ModeSetting(
      "Mode", "Standard: WASD and mouse; Hotkeys: only keys with a keybind; Keyboard: full layout", "Standard", List.of("Standard", "Hotkeys", "Keyboard")
   );
   private final NumberSetting corners = new NumberSetting("Corners", "Key cap corner radius", 6.0, 0.0, 18.0, 1.0);
   private final NumberSetting fontSize = new NumberSetting("Font Size", "Key label size", 1.0, 0.7, 2.0, 0.1);
   private final NumberSetting keyGap = new NumberSetting("Key Gap", "Space between key caps", 3.0, 0.0, 10.0, 1.0);
   private final BooleanSetting showMouse = new BooleanSetting("Mouse", "Show LMB / RMB with CPS", true);
   private final BooleanSetting showSpace = new BooleanSetting("Space", "Show the space bar row", false);
   private final BooleanSetting showCps = new BooleanSetting("Show CPS", "Show clicks per second below mouse buttons", true);
   private final NumberSetting fadeDelay = new NumberSetting("Key Fade Delay", "Pressed-key animation duration in milliseconds", 100.0, 0.0, 500.0, 10.0);
   private final ColorSetting idleColor = new ColorSetting("Idle Color", "Unpressed key color", -1525805292);
   private final ColorSetting pressBackground = new ColorSetting("Press Background", "Pressed key fill color", 12896980);
   private final ColorSetting pressTextColor = new ColorSetting("Press Text Color", "Pressed key label color", -1512206);
   private float wAnim;
   private float aAnim;
   private float sAnim;
   private float dAnim;
   private float spaceAnim;
   private float lmbAnim;
   private float rmbAnim;
   private final Map<KeyMapping, Float> hotkeyAnims = new IdentityHashMap<>();
   private final Map<Integer, Float> keyboardAnims = new HashMap<>();
   private final List<KeyMapping> hotkeyBound = new ArrayList<>();
   private final List<String> hotkeyLabels = new ArrayList<>();
   private long hotkeyCacheNanos;
   private boolean hotkeyCacheValid;
   private static final String[][] KEYBOARD_LABELS = new String[][]{
      {"Esc", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=", "Bksp"},
      {"Tab", "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "[", "]", "\\"},
      {"Caps", "A", "S", "D", "F", "G", "H", "J", "K", "L", ";", "'", "Enter"},
      {"Shift", "Z", "X", "C", "V", "B", "N", "M", ",", ".", "/", "Shift"},
      {"Ctrl", "Win", "Alt", "Space", "Alt", "Fn", "Ctrl"}
   };
   private static final int[][] KEYBOARD_CODES = new int[][]{
      {256, 49, 50, 51, 52, 53, 54, 55, 56, 57, 48, 45, 61, 259},
      {258, 81, 87, 69, 82, 84, 89, 85, 73, 79, 80, 91, 93, 92},
      {280, 65, 83, 68, 70, 71, 72, 74, 75, 76, 59, 39, 257},
      {340, 90, 88, 67, 86, 66, 78, 77, 44, 46, 47, 344},
      {341, 343, 342, 32, 346, 347, 345}
   };
   private static final float[][] KEYBOARD_WEIGHTS = new float[][]{
      {1.3F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.7F},
      {1.6F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.6F},
      {1.9F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.9F},
      {2.4F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 2.4F},
      {1.5F, 1.1F, 1.1F, 6.0F, 1.1F, 1.1F, 1.5F}
   };

   public KeystrokesHud() {
      super("Keystrokes", "WASD and mouse buttons with CPS", 'K');
      instance = this;
      this.addSetting(this.scale);
      this.addSetting(this.mode);
      this.addSetting(this.layout);
      this.addSetting(this.corners);
      this.addSetting(this.fontSize);
      this.addSetting(this.keyGap);
      this.addSetting(this.showMouse);
      this.addSetting(this.showSpace);
      this.addSetting(this.showCps);
      this.addSetting(this.fadeDelay);
      this.addSetting(this.idleColor);
      this.addSetting(this.pressBackground);
      this.addSetting(this.pressTextColor);
      this.addSetting(
         new ActionSetting("Customize", "Open the HUD layout editor with a live Keystrokes preview", "Open Layout Editor", OctoClient::openOneConfigHudEditor)
      );
      this.x = 160.0F;
      this.y = 92.0F;
   }

   public static void recordMousePress(int button, int action) {
      if (action == 1 && Minecraft.getInstance().player != null && Minecraft.getInstance().gui.screen() == null && instance != null && instance.isEnabled()) {
         long pulseNanos = (long)(Math.max(180.0F, instance.fadeDelay.getFloat()) * 1000000.0F);
         long until = System.nanoTime() + pulseNanos;
         if (button == 0) {
            leftClickUntilNanos = until;
         } else if (button == 1) {
            rightClickUntilNanos = until;
         }
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      LocalPlayer player = mc.player;
      if (player != null) {
         String currentMode = this.mode.getValue();
         if ("Hotkeys".equals(currentMode)) {
            this.renderHotkeys(ctx, mc, tickDelta);
         } else if ("Keyboard".equals(currentMode)) {
            this.renderKeyboard(ctx, mc, tickDelta);
         } else {
            Options options = mc.options;
            float s = this.scale.getFloat();
            boolean compact = this.layout.getValue().equals("Compact");
            int key = (int)((float)(compact ? 14 : 18) * s);
            int gap = Math.max(0, Math.round(this.keyGap.getFloat() * s));
            int pad = Math.max(2, (int)((float)(compact ? 3 : 5) * s));
            int radius = 6;
            float animationStep = this.fadeDelay.getFloat() <= 0.0F ? 1.0F : Math.max(0.35F, Math.min(1.0F, 50.0F / this.fadeDelay.getFloat()));
            float dt = Math.max(tickDelta, 0.05F);
            this.wAnim = Anim.approach(this.wAnim, options.keyUp.isDown() ? 1.0F : 0.0F, animationStep, dt);
            this.aAnim = Anim.approach(this.aAnim, options.keyLeft.isDown() ? 1.0F : 0.0F, animationStep, dt);
            this.sAnim = Anim.approach(this.sAnim, options.keyDown.isDown() ? 1.0F : 0.0F, animationStep, dt);
            this.dAnim = Anim.approach(this.dAnim, options.keyRight.isDown() ? 1.0F : 0.0F, animationStep, dt);
            this.spaceAnim = Anim.approach(this.spaceAnim, options.keyJump.isDown() ? 1.0F : 0.0F, animationStep, dt);
            long now = System.nanoTime();
            boolean leftPressed = mc.mouseHandler.isLeftPressed() || now < leftClickUntilNanos;
            boolean rightPressed = mc.mouseHandler.isRightPressed() || now < rightClickUntilNanos;
            this.lmbAnim = Anim.approach(this.lmbAnim, leftPressed ? 1.0F : 0.0F, animationStep, dt);
            this.rmbAnim = Anim.approach(this.rmbAnim, rightPressed ? 1.0F : 0.0F, animationStep, dt);
            if (FORCE_PRESSED) {
               this.wAnim = this.aAnim = this.sAnim = this.dAnim = this.spaceAnim = this.lmbAnim = this.rmbAnim = 1.0F;
            }

            int width = key * 3 + gap * 2 + pad * 2;
            int height = key * 2 + gap + pad * 2;
            if (this.showSpace.isEnabled()) {
               height += gap + (int)((float)(compact ? 5 : 7) * s);
            }

            if (this.showMouse.isEnabled()) {
               height += gap + (int)((float)(compact ? 17 : 20) * s);
            }

            this.width = (float)width;
            this.height = (float)height;
            int panelR = Math.min(Math.min(width, height) / 2, Math.max(2, radius));
            this.drawPanel(ctx, (int)this.x, (int)this.y, width, height, panelR, 9344964, 0.94F, 0.0F, 70);
            float kx = this.x + (float)pad;
            float ky = this.y + (float)pad;
            this.drawKey(ctx, kx + (float)key + (float)gap, ky, key, key, "W", this.wAnim, radius, s, false, null);
            this.drawKey(ctx, kx, ky + (float)key + (float)gap, key, key, "A", this.aAnim, radius, s, false, null);
            this.drawKey(ctx, kx + (float)key + (float)gap, ky + (float)key + (float)gap, key, key, "S", this.sAnim, radius, s, false, null);
            this.drawKey(ctx, kx + (float)((key + gap) * 2), ky + (float)key + (float)gap, key, key, "D", this.dAnim, radius, s, false, null);
            float rowY = ky + (float)((key + gap) * 2);
            if (this.showSpace.isEnabled()) {
               int spaceH = (int)((float)(compact ? 5 : 7) * s);
               this.drawKey(ctx, kx, rowY, width - pad * 2, spaceH, "", this.spaceAnim, radius, s, false, null);
               rowY += (float)(spaceH + gap);
            }

            if (this.showMouse.isEnabled()) {
               int mouseH = (int)((float)(compact ? 17 : 20) * s);
               int halfW = (width - pad * 2 - gap) / 2;
               ClickCounter clicks = ClickCounter.get();
               this.drawKey(
                  ctx,
                  kx,
                  rowY,
                  halfW,
                  mouseH,
                  "LMB",
                  this.lmbAnim,
                  radius,
                  s,
                  this.showCps.isEnabled(),
                  this.showCps.isEnabled() ? clicks.getLeftCps() + " CPS" : null
               );
               this.drawKey(
                  ctx,
                  kx + (float)halfW + (float)gap,
                  rowY,
                  halfW,
                  mouseH,
                  "RMB",
                  this.rmbAnim,
                  radius,
                  s,
                  this.showCps.isEnabled(),
                  this.showCps.isEnabled() ? clicks.getRightCps() + " CPS" : null
               );
            }
         }
      }
   }

   private void rebuildHotkeyCache(Minecraft mc) {
      this.hotkeyBound.clear();
      this.hotkeyLabels.clear();

      for (KeyMapping mapping : mc.options.keyMappings) {
         if (mapping != null && !mapping.isUnbound()) {
            this.hotkeyBound.add(mapping);
         }
      }

      this.hotkeyBound.sort(Comparator.comparing(m -> m.getTranslatedKeyMessage().getString()));

      for (KeyMapping mappingx : this.hotkeyBound) {
         this.hotkeyLabels.add(labelFor(mappingx));
      }

      this.hotkeyCacheValid = true;
      this.hotkeyCacheNanos = System.nanoTime();
   }

   private void renderHotkeys(HudDrawContext ctx, Minecraft mc, float tickDelta) {
      float s = this.scale.getFloat();
      boolean compact = this.layout.getValue().equals("Compact");
      int keyH = (int)((float)(compact ? 14 : 18) * s);
      int gap = Math.max(0, Math.round(this.keyGap.getFloat() * s));
      int pad = Math.max(2, (int)((float)(compact ? 3 : 5) * s));
      int radius = 6;
      float step = this.fadeDelay.getFloat() <= 0.0F ? 1.0F : Math.max(0.35F, Math.min(1.0F, 50.0F / this.fadeDelay.getFloat()));
      float dt = Math.max(tickDelta, 0.05F);
      if (!this.hotkeyCacheValid || System.nanoTime() - this.hotkeyCacheNanos > 1000000000L) {
         this.rebuildHotkeyCache(mc);
      }

      List<KeyMapping> bound = this.hotkeyBound;
      int shown = Math.min(bound.size(), 30);
      if (shown == 0) {
         this.width = 0.0F;
         this.height = 0.0F;
      } else {
         int cols = Math.max(1, Math.min(3, (int)Math.ceil(Math.sqrt((double)shown))));
         int rows = (shown + cols - 1) / cols;
         int labelW = 0;

         for (int i = 0; i < shown; i++) {
            labelW = Math.max(labelW, ctx.textWidth(this.hotkeyLabels.get(i)));
         }

         int cellW = Math.max((int)((float)keyH * 1.6F), labelW + pad * 2);
         int sheetW = cols * cellW + (cols - 1) * gap + pad * 2;
         int sheetH = rows * keyH + (rows - 1) * gap + pad * 2;
         this.width = (float)sheetW;
         this.height = (float)sheetH;
         this.drawPanel(ctx, (int)this.x, (int)this.y, sheetW, sheetH, Math.min(Math.min(sheetW, sheetH) / 2, Math.max(2, radius)), 9344964, 0.94F, 0.0F, 70);

         for (int i = 0; i < shown; i++) {
            KeyMapping mapping = bound.get(i);
            float a = this.hotkeyAnims.getOrDefault(mapping, 0.0F);
            a = Anim.approach(a, mapping.isDown() ? 1.0F : 0.0F, step, dt);
            this.hotkeyAnims.put(mapping, a);
            int col = i % cols;
            int row = i / cols;
            this.drawKey(
               ctx,
               this.x + (float)pad + (float)(col * (cellW + gap)),
               this.y + (float)pad + (float)(row * (keyH + gap)),
               cellW,
               keyH,
               this.hotkeyLabels.get(i),
               a,
               radius,
               s,
               false,
               null
            );
         }
      }
   }

   private static String labelFor(KeyMapping mapping) {
      String label = mapping.getTranslatedKeyMessage().getString();
      return label.isEmpty() ? "?" : label;
   }

   private void renderKeyboard(HudDrawContext ctx, Minecraft mc, float tickDelta) {
      float s = this.scale.getFloat();
      int keyH = (int)(16.0F * s);
      int gap = Math.max(1, Math.round(2.0F * s));
      int pad = Math.max(2, (int)(5.0F * s));
      int radius = 6;
      float step = this.fadeDelay.getFloat() <= 0.0F ? 1.0F : Math.max(0.35F, Math.min(1.0F, 50.0F / this.fadeDelay.getFloat()));
      float dt = Math.max(tickDelta, 0.05F);
      float unit = Math.max(8.0F, 11.0F * s);
      float widest = 0.0F;

      for (int row = 0; row < KEYBOARD_WEIGHTS.length; row++) {
         float total = 0.0F;

         for (float weight : KEYBOARD_WEIGHTS[row]) {
            total += weight;
         }

         widest = Math.max(widest, total * unit + (float)((KEYBOARD_WEIGHTS[row].length - 1) * gap));
      }

      int sheetW = Math.round(widest) + pad * 2;
      int sheetH = KEYBOARD_CODES.length * keyH + (KEYBOARD_CODES.length - 1) * gap + pad * 2;
      this.width = (float)sheetW;
      this.height = (float)sheetH;
      this.drawPanel(ctx, (int)this.x, (int)this.y, sheetW, sheetH, Math.min(Math.min(sheetW, sheetH) / 2, Math.max(2, radius)), 9344964, 0.94F, 0.0F, 70);
      long window = mc.getWindow().handle();

      for (int row = 0; row < KEYBOARD_CODES.length; row++) {
         float rowY = this.y + (float)pad + (float)(row * (keyH + gap));
         float rowW = 0.0F;

         for (float weight : KEYBOARD_WEIGHTS[row]) {
            rowW += weight * unit;
         }

         rowW += (float)((KEYBOARD_WEIGHTS[row].length - 1) * gap);
         float cx = this.x + (float)pad + (widest - rowW) / 2.0F;

         for (int col = 0; col < KEYBOARD_CODES[row].length; col++) {
            int code = KEYBOARD_CODES[row][col];
            int kw = Math.round(KEYBOARD_WEIGHTS[row][col] * unit);
            boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
            float a = this.keyboardAnims.getOrDefault(code, 0.0F);
            a = Anim.approach(a, down ? 1.0F : 0.0F, step, dt);
            this.keyboardAnims.put(code, a);
            this.drawKey(ctx, cx, rowY, kw, keyH, KEYBOARD_LABELS[row][col], a, radius, s, false, null);
            cx += (float)(kw + gap);
         }
      }
   }

   private void drawKey(
      HudDrawContext ctx, float kx, float ky, int kw, int kh, String label, float pressed, int radius, float s, boolean withCps, String cpsText
   ) {
      int ix = Math.round(kx);
      int iy = Math.round(ky + pressed);
      int r = Math.max(0, Math.min(radius, Math.min(kw, kh) / 2));
      int fill = Theme.mix(CAP_IDLE, CAP_PRESSED, pressed);
      int rim = Theme.mix(CAP_RIM, CAP_RIM_PRESSED, pressed);
      int ink = Theme.mix(TEXT_IDLE, TEXT_PRESSED, pressed);
      Draw.shapeF(ctx.gfx, (float)ix, (float)iy, (float)kw, (float)kh, (float)r, fill);
      Draw.roundedOutline(ctx.gfx, ix, iy, kw, kh, r, rim);
      if (!label.isEmpty()) {
                     float labelScale = Math.max(0.6F, Math.min(2.0F, s * this.fontSize.getFloat()));
         if (withCps) {
            float blockH = (float)ctx.textHeight() * labelScale + 1.0F + (float)ctx.textHeight() * Math.max(1.0F, labelScale * 0.85F);
            float labelY = ky + ((float)kh - blockH) / 2.0F;
            float labelW = (float)ctx.textWidth(label) * labelScale;
            pxTextScaled(ctx, label, kx + ((float)kw - labelW) / 2.0F, labelY, ink, labelScale);
            if (cpsText != null) {
               float cpsScale = Math.max(1.0F, labelScale * 0.85F);
               float cpsW = (float)ctx.textWidth(cpsText) * cpsScale;
               pxTextScaled(
                  ctx,
                  cpsText,
                  kx + ((float)kw - cpsW) / 2.0F,
                  labelY + (float)ctx.textHeight() * labelScale + 1.0F,
                  Theme.withAlpha(PX_LABEL, 210),
                  cpsScale
               );
            }
         } else {
            float labelW = (float)ctx.textWidth(label) * labelScale;
            float labelY = ky + ((float)kh - (float)ctx.textHeight() * labelScale) / 2.0F;
            pxTextScaled(ctx, label, kx + ((float)kw - labelW) / 2.0F, labelY, ink, labelScale);
         }
      }
   }

}
