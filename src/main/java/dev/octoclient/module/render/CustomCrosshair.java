package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.CrosshairEditorScreen;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public class CustomCrosshair extends Module {
   private static final int MAX_UNDO = 32;
   private static CustomCrosshair.State clipboard;
   private final ModeSetting style = new ModeSetting("Style", "Reticle style", "Cross", List.of("Cross", "Dot", "Circle", "T"));
   private final ModeSetting presets = new ModeSetting(
      "Presets", "Apply a built-in reticle preset", "Custom", List.of("Custom", "Classic", "Minimal", "Dot", "Circle")
   );
   private final NumberSetting size = new NumberSetting("Size", "Overall stroke length", 9.0, 2.0, 24.0, 1.0);
   private final NumberSetting thickness = new NumberSetting("Thickness", "Reticle stroke thickness", 2.0, 1.0, 8.0, 1.0);
   private final NumberSetting gap = new NumberSetting("Gap", "Space between the center and strokes", 3.0, 0.0, 16.0, 1.0);
   private final NumberSetting rotation = new NumberSetting("Rotation", "Rotate the reticle in degrees", 0.0, -180.0, 180.0, 1.0);
   private final NumberSetting scale = new NumberSetting("Scale", "Reticle size multiplier", 1.0, 0.25, 3.0, 0.05);
   private final ColorSetting color = new ColorSetting("Color", "Reticle stroke color", -1);
   private final BooleanSetting dynamicColor = new BooleanSetting("Dynamic Color", "Change color when aiming at an entity", false);
   private final BooleanSetting invertedColor = new BooleanSetting("Inverted Color", "Invert the final reticle RGB color", false);
   private final BooleanSetting scaleIndicator = new BooleanSetting("Scale Indicator", "Show the configured multiplier beside the reticle", false);
   private final BooleanSetting showInF5 = new BooleanSetting("F5", "Show the custom reticle in third-person view", false);
   private final BooleanSetting dot = new BooleanSetting("Dot", "Draw a center dot in addition to the selected style", false);
   private final BooleanSetting outline = new BooleanSetting("Outline", "Draw an outline around the strokes", true);
   private final ColorSetting outlineColor = new ColorSetting("Outline Color", "Color of the stroke outline", -16777216);
   private final NumberSetting outlineThickness = new NumberSetting("Outline Thickness", "Outline width in pixels", 1.0, 0.0, 5.0, 1.0);
   private final BooleanSetting grid = new BooleanSetting("Grid", "Show alignment grid in the crosshair editor", true);
   private final Deque<CustomCrosshair.State> undo = new ArrayDeque<>();
   private String previousPreset;

   public CustomCrosshair() {
      super("Custom Crosshair", "Create and configure your own crosshair", 'X');
      this.addSetting(this.style);
      this.addSetting(this.presets);
      this.addSetting(this.dynamicColor);
      this.addSetting(this.invertedColor);
      this.addSetting(this.scaleIndicator);
      this.addSetting(this.showInF5);
      this.addSetting(this.dot);
      this.addSetting(this.size);
      this.addSetting(this.thickness);
      this.addSetting(this.gap);
      this.addSetting(this.rotation);
      this.addSetting(this.scale);
      this.addSetting(this.color);
      this.addSetting(this.outline);
      this.addSetting(this.outlineColor);
      this.addSetting(this.outlineThickness);
      this.addSetting(this.grid);
      this.addSetting(new ActionSetting("Crosshair Editor", "Open the live crosshair editor", "Open Editor", () -> {
         Screen parent = Minecraft.getInstance().gui.screen();
         Minecraft.getInstance().setScreenAndShow(new CrosshairEditorScreen(parent, this));
      }));
      this.addSetting(new ActionSetting("Undo", "Restore the previous crosshair edit", "Undo", this::undo));
      this.addSetting(new ActionSetting("Clear", "Reset every crosshair option to its default", "Clear", this::clear));
      this.addSetting(new ActionSetting("Copy", "Copy this crosshair to the internal client clipboard", "Copy", this::copy));
      this.addSetting(new ActionSetting("Paste", "Apply the copied crosshair", "Paste", this::paste));
   }

   public void render(GuiGraphicsExtractor gfx, Minecraft client) {
      this.syncPreset();
      int centerX = gfx.guiWidth() / 2;
      int centerY = gfx.guiHeight() / 2;
      int arm = this.size.getInt();
      int line = this.thickness.getInt();
      int spacing = this.gap.getInt();
      int foreground = this.effectiveColor(client);
      int edge = this.outline.isEnabled() ? this.outlineThickness.getInt() : 0;
      int edgeColor = this.outlineColor.getValue();
      gfx.pose().pushMatrix();
      gfx.pose().translate((float)centerX, (float)centerY);
      gfx.pose().rotate((float)Math.toRadians((double)this.rotation.getFloat()));
      gfx.pose().scale(this.scale.getFloat(), this.scale.getFloat());
      String label = this.style.getValue();
      switch (label) {
         case "Dot":
            drawDot(gfx, 0, 0, line, foreground, edgeColor, edge);
            break;
         case "Circle":
            drawCircle(gfx, 0, 0, Math.max(2, arm / 2), line, foreground, edgeColor, edge);
            break;
         case "T":
            drawRect(gfx, -line / 2, -spacing - arm, line, arm, foreground, edgeColor, edge);
            drawRect(gfx, -arm / 2, spacing, arm, line, foreground, edgeColor, edge);
            break;
         default:
            drawRect(gfx, -line / 2, -spacing - arm, line, arm, foreground, edgeColor, edge);
            drawRect(gfx, -line / 2, spacing + 1, line, arm, foreground, edgeColor, edge);
            drawRect(gfx, -spacing - arm, -line / 2, arm, line, foreground, edgeColor, edge);
            drawRect(gfx, spacing + 1, -line / 2, arm, line, foreground, edgeColor, edge);
      }

      if (this.dot.isEnabled() && !this.style.getValue().equals("Dot")) {
         drawDot(gfx, 0, 0, line, foreground, edgeColor, edge);
      }

      gfx.pose().popMatrix();
      if (this.scaleIndicator.isEnabled()) {
         label = String.format(Locale.ROOT, "x%.2f", this.scale.getFloat());
         gfx.text(client.font, label, centerX + Math.round((float)(arm + spacing + 6) * this.scale.getFloat()), centerY + 2, foreground, true);
      }
   }

   private int effectiveColor(Minecraft client) {
      int value = this.color.getValue();
      HitResult hit = client.hitResult;
      if (this.dynamicColor.isEnabled() && hit != null && hit.getType() == Type.ENTITY && hit instanceof EntityHitResult) {
         value = -11147638;
      }

      if (this.invertedColor.isEnabled()) {
         value = value & 0xFF000000 | ~value & 16777215;
      }

      return value;
   }

   private static void drawRect(GuiGraphicsExtractor gfx, int x, int y, int width, int height, int foreground, int edgeColor, int edge) {
      if (edge > 0) {
         gfx.fill(x - edge, y - edge, x + width + edge, y + height + edge, edgeColor);
      }

      gfx.fill(x, y, x + width, y + height, foreground);
   }

   private static void drawDot(GuiGraphicsExtractor gfx, int x, int y, int size, int foreground, int edgeColor, int edge) {
      drawRect(gfx, x - size / 2, y - size / 2, size, size, foreground, edgeColor, edge);
   }

   private static void drawCircle(GuiGraphicsExtractor gfx, int centerX, int centerY, int radius, int stroke, int foreground, int edgeColor, int edge) {
      if (edge > 0) {
         int outer = radius + edge;
         int inner = Math.max(0, radius - edge);

         for (int dy = -outer; dy <= outer; dy++) {
            for (int dx = -outer; dx <= outer; dx++) {
               double distance = Math.sqrt((double)(dx * dx + dy * dy));
               if (distance <= (double)outer && distance >= (double)inner) {
                  gfx.fill(centerX + dx, centerY + dy, centerX + dx + 1, centerY + dy + 1, edgeColor);
               }
            }
         }
      }

      int fillInner = Math.max(0, radius - stroke);

      for (int dy = -radius; dy <= radius; dy++) {
         for (int dxx = -radius; dxx <= radius; dxx++) {
            double distance = Math.sqrt((double)(dxx * dxx + dy * dy));
            if (distance <= (double)radius && distance >= (double)fillInner) {
               gfx.fill(centerX + dxx, centerY + dy, centerX + dxx + 1, centerY + dy + 1, foreground);
            }
         }
      }
   }

   public boolean shouldReplaceVanillaCrosshair() {
      this.syncPreset();
      return this.isEnabled() && (this.showInF5.isEnabled() || Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON);
   }

   public boolean gridEnabled() {
      return this.grid.isEnabled();
   }

   public void rememberEdit() {
      if (this.undo.size() == 32) {
         this.undo.removeLast();
      }

      this.undo.addFirst(this.snapshot());
   }

   public void undo() {
      if (!this.undo.isEmpty()) {
         this.restore(this.undo.removeFirst());
      }
   }

   public void clear() {
      this.rememberEdit();
      this.style.reset();
      this.presets.setValue("Custom");
      this.size.reset();
      this.thickness.reset();
      this.gap.reset();
      this.rotation.reset();
      this.scale.reset();
      this.color.reset();
      this.dynamicColor.reset();
      this.invertedColor.reset();
      this.scaleIndicator.reset();
      this.showInF5.reset();
      this.dot.reset();
      this.outline.reset();
      this.outlineColor.reset();
      this.outlineThickness.reset();
      this.previousPreset = "Custom";
   }

   public void copy() {
      clipboard = this.snapshot();
   }

   public void paste() {
      if (clipboard != null) {
         this.rememberEdit();
         this.restore(clipboard);
         this.presets.setValue("Custom");
         this.previousPreset = "Custom";
      }
   }

   private void syncPreset() {
      String selected = this.presets.getValue();
      if (this.previousPreset == null) {
         this.previousPreset = selected;
      } else if (!this.previousPreset.equals(selected)) {
         this.rememberEdit();
         switch (selected) {
            case "Classic":
               this.style.setValue("Cross");
               this.size.setRaw(8.0);
               this.thickness.setRaw(2.0);
               this.gap.setRaw(3.0);
               this.scale.setRaw(1.0);
               this.color.setValue(Integer.valueOf(-1));
               this.outline.setValue(Boolean.valueOf(true));
               break;
            case "Minimal":
               this.style.setValue("Cross");
               this.size.setRaw(5.0);
               this.thickness.setRaw(1.0);
               this.gap.setRaw(4.0);
               this.scale.setRaw(0.9);
               this.outline.setValue(Boolean.valueOf(false));
               break;
            case "Dot":
               this.style.setValue("Dot");
               this.size.setRaw(4.0);
               this.thickness.setRaw(2.0);
               this.gap.setRaw(0.0);
               break;
            case "Circle":
               this.style.setValue("Circle");
               this.size.setRaw(12.0);
               this.thickness.setRaw(2.0);
               this.gap.setRaw(3.0);
         }

         this.previousPreset = selected;
      }
   }

   private CustomCrosshair.State snapshot() {
      return new CustomCrosshair.State(
         this.style.getValue(),
         this.size.getValue(),
         this.thickness.getValue(),
         this.gap.getValue(),
         this.rotation.getValue(),
         this.scale.getValue(),
         this.color.getValue(),
         this.dynamicColor.getValue(),
         this.invertedColor.getValue(),
         this.scaleIndicator.getValue(),
         this.showInF5.getValue(),
         this.dot.getValue(),
         this.outline.getValue(),
         this.outlineColor.getValue(),
         this.outlineThickness.getValue(),
         this.presets.getValue()
      );
   }

   private void restore(CustomCrosshair.State state) {
      this.style.setValue(state.style());
      this.size.setValue(Double.valueOf(state.size()));
      this.thickness.setValue(Double.valueOf(state.thickness()));
      this.gap.setValue(Double.valueOf(state.gap()));
      this.rotation.setValue(Double.valueOf(state.rotation()));
      this.scale.setValue(Double.valueOf(state.scale()));
      this.color.setValue(Integer.valueOf(state.color()));
      this.dynamicColor.setValue(Boolean.valueOf(state.dynamicColor()));
      this.invertedColor.setValue(Boolean.valueOf(state.invertedColor()));
      this.scaleIndicator.setValue(Boolean.valueOf(state.scaleIndicator()));
      this.showInF5.setValue(Boolean.valueOf(state.showInF5()));
      this.dot.setValue(Boolean.valueOf(state.dot()));
      this.outline.setValue(Boolean.valueOf(state.outline()));
      this.outlineColor.setValue(Integer.valueOf(state.outlineColor()));
      this.outlineThickness.setValue(Double.valueOf(state.outlineThickness()));
      this.presets.setValue(state.preset());
      this.previousPreset = state.preset();
   }

   private static record State(
      String style,
      double size,
      double thickness,
      double gap,
      double rotation,
      double scale,
      int color,
      boolean dynamicColor,
      boolean invertedColor,
      boolean scaleIndicator,
      boolean showInF5,
      boolean dot,
      boolean outline,
      int outlineColor,
      double outlineThickness,
      String preset
   ) {
   }
}
