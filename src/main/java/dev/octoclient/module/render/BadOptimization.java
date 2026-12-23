package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class BadOptimization extends Module implements Module.Tickable {
   private static BadOptimization instance;
   private final BooleanSetting hideClouds = new BooleanSetting("Hide Clouds", "Skip cloud rendering", false);
   private final BooleanSetting hideWeather = new BooleanSetting("Hide Weather", "Skip rain and snow rendering", false);
   private final BooleanSetting hideShadows = new BooleanSetting("Hide Entity Shadows", "Skip entity shadow rendering", false);
   private final BooleanSetting limitParticles = new BooleanSetting("Limit Particles", "Limit particles created per tick", false);
   private final BooleanSetting skinAtlas = new BooleanSetting("Skin Atlas", "Pack player skins into a shared GPU texture", false);
   private final BooleanSetting iconAtlas = new BooleanSetting("Icon Atlas", "Render nametag icons from a shared icon texture", false);
   private final BooleanSetting renderPassBindSkip = new BooleanSetting(
      "Render Pass Bind Skip", "Skip repeated binds of the same pipeline in a render pass", false
   );
   private final NumberSetting particlesPerTick = new NumberSetting("Particles Per Tick", "Maximum non-important particles per tick", 40.0, 0.0, 200.0, 5.0);
   private static int particlesThisTick;

   public BadOptimization() {
      super("Bad Optimization", "Experimental per-feature rendering and particle limits", 'B');
      this.addSetting(this.hideClouds);
      this.addSetting(this.hideWeather);
      this.addSetting(this.hideShadows);
      this.addSetting(this.limitParticles);
      this.addSetting(this.particlesPerTick);
      this.addSetting(this.skinAtlas);
      this.addSetting(this.iconAtlas);
      this.addSetting(this.renderPassBindSkip);
      instance = this;
   }

   @Override
   public void onTick(Minecraft client) {
      particlesThisTick = 0;
   }

   public void applyPreset(boolean hideClouds, boolean hideWeather, boolean limitParticles, int particleLimit) {
      this.hideClouds.setValue(Boolean.valueOf(hideClouds));
      this.hideWeather.setValue(Boolean.valueOf(hideWeather));
      this.limitParticles.setValue(Boolean.valueOf(limitParticles));
      this.particlesPerTick.setRaw((double)particleLimit);
   }

   public static boolean hidesClouds() {
      return instance != null && instance.isEnabled() && instance.hideClouds.isEnabled();
   }

   public static boolean hidesWeather() {
      return instance != null && instance.isEnabled() && instance.hideWeather.isEnabled();
   }

   public static boolean hidesShadows() {
      return instance != null && instance.isEnabled() && instance.hideShadows.isEnabled();
   }

   public static boolean skipsRepeatedRenderPassBinds() {
      return instance != null && instance.isEnabled() && instance.renderPassBindSkip.isEnabled();
   }

   public static boolean usesSkinAtlas() {
      return instance != null && instance.isEnabled() && instance.skinAtlas.isEnabled();
   }

   public static boolean usesIconAtlas() {
      return instance != null && instance.isEnabled() && instance.iconAtlas.isEnabled();
   }

   public static boolean suppressParticle(boolean force, boolean important) {
      return instance != null && instance.isEnabled() && instance.limitParticles.isEnabled() && !force && !important
         ? particlesThisTick++ >= instance.particlesPerTick.getInt()
         : false;
   }
}
