package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;

public class ActionBar extends Module {
   private static ActionBar instance;
   private final NumberSetting xOffset = new NumberSetting("X Offset", "Horizontal position offset", 0.0, -300.0, 300.0, 1.0);
   private final NumberSetting yOffset = new NumberSetting("Y Offset", "Vertical position offset", 0.0, -150.0, 150.0, 1.0);
   private final NumberSetting scale = new NumberSetting("HUD Scale", "Action-bar message scale", 1.0, 0.5, 2.0, 0.05);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Fit the action-bar text to its natural size", true);
   private final NumberSetting width = new NumberSetting("Width", "Target width in GUI pixels; zero uses text width", 0.0, 0.0, 500.0, 1.0);
   private final NumberSetting height = new NumberSetting("Height", "Target height in GUI pixels; zero uses text height", 0.0, 0.0, 100.0, 1.0);
   private final ColorSetting textColor = new ColorSetting("Text Color", "Action-bar text color", -1);

   public ActionBar() {
      super("Action Bar", "Move and style item and status messages", 'B');
      this.addSetting(this.xOffset);
      this.addSetting(this.yOffset);
      this.addSetting(this.scale);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.width);
      this.addSetting(this.height);
      this.addSetting(this.textColor);
      instance = this;
   }

   public static ActionBar active() {
      return instance != null && instance.isEnabled() ? instance : null;
   }

   public int xOffset() {
      return this.xOffset.getInt();
   }

   public int yOffset() {
      return this.yOffset.getInt();
   }

   public float scale() {
      return this.scale.getFloat();
   }

   public float scaleX(int textWidth) {
      return this.scale.getFloat() * this.targetScale(this.width.getInt(), textWidth, this.dynamicPadding.isEnabled());
   }

   public float scaleY(int textHeight) {
      return this.scale.getFloat() * this.targetScale(this.height.getInt(), textHeight, this.dynamicPadding.isEnabled());
   }

   private float targetScale(int target, int naturalSize, boolean useNaturalSize) {
      return !useNaturalSize && target > 0 && naturalSize > 0 ? Math.max(0.25F, Math.min(4.0F, (float)target / (float)naturalSize)) : 1.0F;
   }

   public int textColor() {
      return this.textColor.getValue();
   }
}
