package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;

public class FpsBoost extends Module {
   public static final String BALANCED = "Balanced";
   public static final String MAX_FPS = "MAX FPS";
   private static final long CONFIRM_NANOS = 20000000000L;
   private final ModeSetting preset = new ModeSetting("Preset", "How aggressive the recommendation is", "MAX FPS", List.of("Balanced", "MAX FPS"));
   private final BooleanSetting clientEffects = new BooleanSetting(
      "Client Effects", "Also switch the client's own render levers (clouds, weather, particle cap)", true
   );
   private final NumberSetting particleCap = new NumberSetting(
      "Particle Cap", "Non-important particles allowed per tick when client effects apply", 40.0, 0.0, 200.0, 10.0
   );
   private final ActionSetting apply = new ActionSetting(
      "Recommend & Apply", "Preview the recommended settings, then apply them on the second press", "Preview / Apply", this::recommendAndApply
   );
   private long confirmUntil;

   public FpsBoost() {
      super("FPS Boost", "Preset-based rendering recommendations, applied on request", 'P');
      this.addSetting(this.preset);
      this.addSetting(this.clientEffects);
      this.addSetting(this.particleCap);
      this.addSetting(this.apply);
   }

   private boolean aggressive() {
      return "MAX FPS".equals(this.preset.getValue());
   }

   private void recommendAndApply() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.options != null) {
         long now = System.nanoTime();
         if (now <= this.confirmUntil) {
            this.confirmUntil = 0L;
            this.apply(client.options);
            client.player.sendSystemMessage(Component.literal("[FPS Boost] applied (" + this.preset.getValue() + "), no restart needed"));
         } else {
            this.confirmUntil = now + 20000000000L;

            for (String line : this.plan(client.options)) {
               client.player.sendSystemMessage(Component.literal("[FPS Boost] " + line));
            }

            client.player.sendSystemMessage(Component.literal("[FPS Boost] press \"Preview / Apply\" again within 20 s to apply these values"));
         }
      }
   }

   private int targetRenderDistance(Options options) {
      return Math.min(options.renderDistance().get(), this.aggressive() ? 12 : 16);
   }

   private int targetSimulationDistance(Options options) {
      return Math.min(options.simulationDistance().get(), this.aggressive() ? 8 : 10);
   }

   private double targetEntityDistance() {
      return this.aggressive() ? 0.75 : 1.0;
   }

   private int targetBiomeBlend() {
      return this.aggressive() ? 0 : 2;
   }

   private ParticleStatus targetParticles() {
      return this.aggressive() ? ParticleStatus.MINIMAL : ParticleStatus.DECREASED;
   }

   private List<String> plan(Options options) {
      List<String> lines = new ArrayList<>(10);
      lines.add(String.format(Locale.ROOT, "Render Distance %d -> %d", options.renderDistance().get(), this.targetRenderDistance(options)));
      lines.add(String.format(Locale.ROOT, "Simulation Distance %d -> %d", options.simulationDistance().get(), this.targetSimulationDistance(options)));
      lines.add("Graphics " + options.graphicsPreset().get() + " -> FAST");
      lines.add("Particles " + options.particles().get() + " -> " + this.targetParticles());
      lines.add("Entity Shadows " + options.entityShadows().get() + " -> false");
      lines.add(String.format(Locale.ROOT, "Entity Distance %.2f -> %.2f", options.entityDistanceScaling().get(), this.targetEntityDistance()));
      lines.add("Biome Blend " + options.biomeBlendRadius().get() + " -> " + this.targetBiomeBlend());
      lines.add("VSync " + options.enableVsync().get() + " -> false");
      lines.add("FPS Limit " + options.framerateLimit().get() + " -> 260");
      if (this.clientEffects.isEnabled()) {
         lines.add(
            "Client effects -> clouds "
               + (this.aggressive() ? "off" : "unchanged")
               + ", weather "
               + (this.aggressive() ? "off" : "unchanged")
               + ", particle cap "
               + this.particleCap.getInt()
         );
      }

      return lines;
   }

   private void apply(Options options) {
      clampSet(options.renderDistance(), this.targetRenderDistance(options), 2, 32);
      clampSet(options.simulationDistance(), this.targetSimulationDistance(options), 2, 32);
      options.applyGraphicsPreset(GraphicsPreset.FAST);
      options.particles().set(this.targetParticles());
      options.entityShadows().set(false);
      options.entityDistanceScaling().set(this.targetEntityDistance());
      clampSet(options.biomeBlendRadius(), this.targetBiomeBlend(), 0, 14);
      options.enableVsync().set(false);
      clampSet(options.framerateLimit(), 260, 10, 260);
      options.save();
      if (this.clientEffects.isEnabled()) {
         BadOptimization optimization = ModuleManager.get().cached(BadOptimization.class);
         if (optimization != null) {
            optimization.applyPreset(this.aggressive(), this.aggressive(), this.aggressive(), this.particleCap.getInt());
         }
      }
   }

   private static void clampSet(OptionInstance<Integer> option, int value, int min, int max) {
      option.set(Mth.clamp(value, min, max));
   }
}
