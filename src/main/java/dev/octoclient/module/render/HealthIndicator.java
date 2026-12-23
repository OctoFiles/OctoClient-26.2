package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class HealthIndicator extends Module {
   private static HealthIndicator instance;
   private final NumberSetting range = new NumberSetting("Range", "Maximum distance for overhead health", 32.0, 4.0, 128.0, 1.0);
   private final BooleanSetting players = new BooleanSetting("Players", "Show health for other players", true);
   private final BooleanSetting mobs = new BooleanSetting("Mobs", "Show health for non-player living entities", true);
   private final ModeSetting display = new ModeSetting("Display", "Health label style", "Numeric", List.of("Numeric", "Bar"));
   private final ColorSetting color = new ColorSetting("Color", "Color of the health indicator", -41107);

   public HealthIndicator() {
      super("Health Indicator", "Display health above nearby living entities", 'H');
      this.addSetting(this.range);
      this.addSetting(this.players);
      this.addSetting(this.mobs);
      this.addSetting(this.display);
      this.addSetting(this.color);
      instance = this;
   }

   public static boolean shouldShow(LivingEntity entity, double distanceToCameraSq) {
      if (instance == null || !instance.isEnabled() || distanceToCameraSq > instance.range.getSnapped() * instance.range.getSnapped()) {
         return false;
      } else if (entity == Minecraft.getInstance().player) {
         return false;
      } else {
         return entity instanceof Player ? instance.players.isEnabled() : instance.mobs.isEnabled();
      }
   }

   public static Component appendHealth(LivingEntity entity, Component name) {
      float maxHealth = Math.max(1.0F, entity.getMaxHealth());
      float health = Math.max(0.0F, Math.min(entity.getHealth(), maxHealth));
      String label;
      if (instance.display.getValue().equals("Bar")) {
         int filled = Math.round(health / maxHealth * 10.0F);
         label = "HP [" + "#".repeat(filled) + "-".repeat(10 - filled) + "]";
      } else {
         label = String.format(Locale.ROOT, "HP %.1f/%.1f", health, maxHealth);
      }

      Component healthText = Component.literal(label).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(instance.color.getRgb())));
      return (Component)(name == null ? healthText : Component.empty().append(name).append(Component.literal(" ")).append(healthText));
   }
}
