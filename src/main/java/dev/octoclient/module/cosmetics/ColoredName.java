package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;

public class ColoredName extends Module implements CosmeticPart {
   private static ColoredName instance;
   private final ModeSetting mode = new ModeSetting(
      "Color Mode", "Choose a solid color, gradient, or rainbow", "Solid", List.of("Solid", "Gradient", "Rainbow")
   );
   private final ModeSetting effect = new ModeSetting(
      "Color Effect", "Extra animated effect on your name color", "None", List.of("None", "Wave", "Pulse", "Shimmer")
   );
   private final BooleanSetting animate = new BooleanSetting("Animate Rainbow", "Cycle rainbow colors over time", true);
   private final NumberSetting effectSpeed = new NumberSetting("Effect Speed", "Speed of the color effect", 1.0, 0.2, 4.0, 0.1);
   private final ColorSetting startColor = new ColorSetting("Name Color", "Solid color or gradient start color", -1);
   private final ColorSetting endColor = new ColorSetting("Gradient End", "Gradient end color", -7432252);

   public ColoredName() {
      super("Colored Name", "Set a solid color or gradient on your name", 'C');
      this.addSetting(this.mode);
      this.addSetting(this.effect);
      this.addSetting(this.animate);
      this.addSetting(this.effectSpeed);
      this.addSetting(this.startColor);
      this.addSetting(this.endColor);
      instance = this;
   }

   public static boolean isActive() {
      return instance != null && instance.isEnabled();
   }

   public static boolean appliesTo(Player player) {
      return isActive() && player == Minecraft.getInstance().player;
   }

   public static Component apply(Player player, Component name) {
      ColoredName module = instance;
      if (module != null && appliesTo(player) && name != null) {
         String text = name.getString();
         MutableComponent coloredName = Component.empty();
         String colorMode = module.mode.getValue();
         String colorEffect = module.effect.getValue();
         float time = (float)(System.currentTimeMillis() % 300000L) / 1000.0F * module.effectSpeed.getFloat();
         int length = Math.max(1, text.length());
         int from = module.startColor.getRgb();
         int to = module.endColor.getRgb();

         for (int index = 0; index < text.length(); index++) {
            float amount = length <= 1 ? 0.0F : (float)index / (float)(length - 1);
            int color;
            if ("Rainbow".equals(colorMode)) {
               float timeOffset = module.animate.isEnabled() ? time * 0.33F : 0.0F;
               color = rainbowColor((amount + timeOffset) % 1.0F);
            } else if ("Gradient".equals(colorMode)) {
               color = lerp(from, to, amount);
            } else {
               color = from;
            }

            color = applyEffect(color, from, to, amount, time, colorEffect);
            coloredName.append(Component.literal(text.substring(index, index + 1)).withStyle(name.getStyle().withColor(TextColor.fromRgb(color & 0xFFFFFF))));
         }

         return coloredName;
      } else {
         return name;
      }
   }

   private static int applyEffect(int color, int from, int to, float amount, float time, String effect) {
      if (effect == null || "None".equals(effect)) {
         return color;
      }

      return switch (effect) {
         case "Wave" -> lerp(from, to, 0.5F + 0.5F * (float)Math.sin(amount * 6.2831855F + time * 2.5F));
         case "Pulse" -> scale(color, 0.62F + 0.38F * (float)Math.sin(time * 3.0F));
         case "Shimmer" -> lerp(color, 0xFFFFFF, 0.25F + 0.25F * (float)Math.sin(amount * 9.0F - time * 4.0F));
         default -> color;
      };
   }

   private static int lerp(int from, int to, float amount) {
      amount = Math.max(0.0F, Math.min(1.0F, amount));
      int red = channel(from >> 16, to >> 16, amount);
      int green = channel(from >> 8, to >> 8, amount);
      int blue = channel(from, to, amount);
      return red << 16 | green << 8 | blue;
   }

   private static int scale(int color, float factor) {
      int red = Math.min(255, Math.max(0, Math.round((float)(color >> 16 & 0xFF) * factor)));
      int green = Math.min(255, Math.max(0, Math.round((float)(color >> 8 & 0xFF) * factor)));
      int blue = Math.min(255, Math.max(0, Math.round((float)(color & 0xFF) * factor)));
      return red << 16 | green << 8 | blue;
   }

   private static int rainbowColor(float hue) {
      float sector = (hue - (float)Math.floor(hue)) * 6.0F;
      int index = (int)sector;
      float fraction = sector - (float)index;

      return switch (index % 6) {
         case 0 -> 0xFF0000 | Math.round(fraction * 255.0F) << 8;
         case 1 -> 16776960 - (Math.round(fraction * 255.0F) << 16);
         case 2 -> 0xFF00 | Math.round(fraction * 255.0F);
         case 3 -> 65535 - (Math.round(fraction * 255.0F) << 8);
         case 4 -> 0xFF | Math.round(fraction * 255.0F) << 16;
         default -> 16711935 - Math.round(fraction * 255.0F);
      };
   }

   private static int channel(int from, int to, float amount) {
      return Math.round((float)(from & 0xFF) * (1.0F - amount) + (float)(to & 0xFF) * amount);
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.NAMETAG;
   }
}
