package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;

/** Port of the Totem Tweaks mod (eleqz/totem-tweaks): handheld totem size and pop animation tweaks. */
public class TotemTweaks extends Module {
   private static TotemTweaks instance;

   private final NumberSetting totemSize = new NumberSetting("Totem Size", "Size of the totem in your hand", 1.0, 0.1, 3.0, 0.05);
   private final NumberSetting popSize = new NumberSetting("Pop Size", "Size of the totem pop animation", 0.3, 0.05, 3.0, 0.05);
   private final BooleanSetting disableEquipAnimation = new BooleanSetting("Disable Equip Animation", "Skips the lowering animation when you hold a totem", false);
   private final BooleanSetting popAnimation = new BooleanSetting("Pop Animation", "Show the totem pop animation. Off hides it", true);
   private final NumberSetting animationSpeed = new NumberSetting("Animation Speed", "Length of the totem pop animation in ticks", 40.0, 1.0, 200.0, 1.0);
   private final BooleanSetting lockRotationPosition = new BooleanSetting("Lock Rotation Position", "Keeps the totem in the middle while it spins", false);
   private final BooleanSetting disableRotations = new BooleanSetting("Disable Rotations", "Stops the totem from spinning during the pop animation", false);
   private final BooleanSetting staticSize = new BooleanSetting("Static Size", "Keeps the popped totem at its largest size", false);
   private final BooleanSetting enableTotemSizeChange = new BooleanSetting("Enable Size Change", "Lets the held totem grow and shrink over time", false);
   private final NumberSetting totemSizeChangeSpeed = new NumberSetting("Size Change Speed", "Speed of the grow and shrink wave", 1.0, 0.1, 10.0, 0.1);
   private final NumberSetting minTotemSize = new NumberSetting("Min Totem Size", "Smallest size of the grow and shrink wave", 0.5, 0.1, 2.0, 0.05);
   private final NumberSetting maxTotemSize = new NumberSetting("Max Totem Size", "Largest size of the grow and shrink wave", 1.0, 0.1, 3.0, 0.05);

   public TotemTweaks() {
      super("Totem Tweaks", "Totem Tweaks: handheld totem size, pop animation speed, pop size and rotation", ModuleCategory.RENDER, 'K');
      this.addSetting(this.totemSize);
      this.addSetting(this.popSize);
      this.addSetting(this.disableEquipAnimation);
      this.addSetting(this.popAnimation);
      this.addSetting(this.animationSpeed);
      this.addSetting(this.lockRotationPosition);
      this.addSetting(this.disableRotations);
      this.addSetting(this.staticSize);
      this.addSetting(this.enableTotemSizeChange);
      this.addSetting(this.totemSizeChangeSpeed);
      this.addSetting(this.minTotemSize);
      this.addSetting(this.maxTotemSize);
      instance = this;
      this.setEnabled(true);
   }

   public static TotemTweaks get() {
      return instance;
   }

   public float totemSize() {
      return this.totemSize.getFloat();
   }

   public float popSize() {
      return this.popSize.getFloat();
   }

   public boolean disableEquipAnimation() {
      return this.disableEquipAnimation.isEnabled();
   }

   public boolean popAnimation() {
      return this.popAnimation.isEnabled();
   }

   public int animationSpeedTicks() {
      return this.animationSpeed.getInt();
   }

   public boolean lockRotationPosition() {
      return this.lockRotationPosition.isEnabled();
   }

   public boolean disableRotations() {
      return this.disableRotations.isEnabled();
   }

   public boolean staticSize() {
      return this.staticSize.isEnabled();
   }

   public boolean enableTotemSizeChange() {
      return this.enableTotemSizeChange.isEnabled();
   }

   /** Held totem size, optionally animated with a sine wave like the original mod. */
   public float heldTotemSize() {
      if (!this.enableTotemSizeChange.isEnabled()) {
         return this.totemSize.getFloat();
      }

      double wave = Math.sin(System.currentTimeMillis() / 1000.0 * this.totemSizeChangeSpeed.getFloat()) / 2.0 + 0.5;
      return (float)(this.minTotemSize.getFloat() + wave * (this.maxTotemSize.getFloat() - this.minTotemSize.getFloat()));
   }
}
