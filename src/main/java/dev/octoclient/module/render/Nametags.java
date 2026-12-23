package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.cosmetics.ColoredName;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.network.CosmeticLoadout;
import dev.octoclient.network.CosmeticSyncClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Nametag effects: colors, gradients and motion applied to the player name tag only.
 * It never adds icons, health numbers or distance text.
 */
public class Nametags extends Module {
   private static Nametags instance;
   private final NumberSetting range = new NumberSetting("Range", "Maximum nametag distance", 64.0, 8.0, 128.0, 1.0);
   private final BooleanSetting showSelf = new BooleanSetting("Own Nametag", "Show your own name tag above your head (visible in third person)", false);
   private final ModeSetting effect = new ModeSetting(
      "Color Effect", "Animated color effect on player name tags", "None", List.of("None", "Gradient", "Wave", "Pulse", "Rainbow", "Aurora")
   );
   private final ColorSetting startColor = new ColorSetting("Start Color", "Base color or gradient start", -1);
   private final ColorSetting endColor = new ColorSetting("End Color", "Gradient end color", -7432252);
   private final NumberSetting effectSpeed = new NumberSetting("Effect Speed", "Speed of the animated color effect", 1.0, 0.2, 4.0, 0.1);
   private final ModeSetting animation = new ModeSetting(
      "Animation", "Movement played on player name tags", "None", List.of("None", "Bounce", "Float", "Wave")
   );
   private final NumberSetting animationHeight = new NumberSetting("Animation Height", "How far the name tag travels", 0.18, 0.02, 0.6, 0.01);

   public Nametags() {
      super("Nametags-Effekte", "Color effects and movement for nametags, without icons or extra text", ModuleCategory.RENDER, 'N');
      this.addSetting(this.range);
      this.addSetting(this.showSelf);
      this.addSetting(this.effect);
      this.addSetting(this.startColor);
      this.addSetting(this.endColor);
      this.addSetting(this.effectSpeed);
      this.addSetting(this.animation);
      this.addSetting(this.animationHeight);
      instance = this;
   }

   public static boolean isEnabledForSync() {
      return instance != null && instance.isEnabled();
   }

   public static boolean showHealthForSync() {
      return false;
   }

   public static boolean showDistanceForSync() {
      return false;
   }

   public static int colorForSync() {
      return instance == null ? -1 : instance.startColor.getRgb();
   }

   public static String animationForSync() {
      return instance == null ? "None" : instance.animation.getValue();
   }

   public static float animationHeightForSync() {
      return instance == null ? 0.18F : instance.animationHeight.getFloat();
   }

   public static Vec3 animationOffset(LivingEntity entity) {
      if (instance != null && instance.isEnabled() && entity instanceof Player && entity != Minecraft.getInstance().player) {
         CosmeticLoadout remote = CosmeticSyncClient.remoteLoadout(entity.getUUID());
         boolean shared = remote != null && remote.nametagEnabled();
         String mode = shared ? remote.nametagAnimation() : instance.animation.getValue();
         if (mode != null && !"None".equals(mode)) {
            float amount = shared ? remote.nametagAnimationHeight() : instance.animationHeight.getFloat();
            if (amount <= 0.0F) {
               return null;
            }

            double t = (double)System.nanoTime() / 1.0E9 + (double)entity.getId() * 0.37;
            return switch (mode) {
               case "Bounce" -> new Vec3(0.0, Math.abs(Math.sin(t * 2.4)) * (double)amount, 0.0);
               case "Float" -> new Vec3(0.0, Math.sin(t * 1.5) * (double)amount * 0.5, 0.0);
               case "Wave" -> new Vec3(Math.sin(t * 1.8) * (double)amount * 0.6, 0.0, 0.0);
               default -> null;
            };
         }
      }

      return null;
   }

   public static boolean shouldShow(LivingEntity entity, double distanceToCameraSq) {
      if (instance == null || !instance.isEnabled() || !(entity instanceof Player)) {
         return false;
      }

      return entity == Minecraft.getInstance().player && !instance.showSelf.isEnabled()
         ? false
         : distanceToCameraSq <= instance.range.getSnapped() * instance.range.getSnapped();
   }

   public static Component customize(Player player, Component name) {
      if (name == null || instance == null || !instance.isEnabled()) {
         return name;
      }

      // Colored Name has priority: it colors only the name and nothing else.
      if (ColoredName.appliesTo(player)) {
         return name;
      }

      String mode = instance.effect.getValue();
      if (mode == null || "None".equals(mode)) {
         return name;
      }

      String text = name.getString();
      if (text.isEmpty()) {
         return name;
      }

      int from = instance.startColor.getRgb();
      int to = instance.endColor.getRgb();
      float seconds = (float)(System.currentTimeMillis() % 600000L) / 1000.0F * instance.effectSpeed.getFloat();
      int length = Math.max(1, text.length());
      MutableComponent result = Component.empty();
      for (int index = 0; index < text.length(); index++) {
         float amount = length <= 1 ? 0.0F : (float)index / (float)(length - 1);
         int color = switch (mode) {
            case "Gradient" -> lerp(from, to, amount);
            case "Wave" -> lerp(from, to, 0.5F + 0.5F * (float)Math.sin(amount * 6.2831855F + seconds * 2.5F));
            case "Pulse" -> scale(instance.startColor.getRgb(), 0.62F + 0.38F * (float)Math.sin(seconds * 3.0F));
            case "Rainbow" -> rainbow((amount + seconds * 0.15F) % 1.0F);
            case "Aurora" -> lerp(from, to, 0.5F + 0.5F * (float)Math.sin(amount * 4.2F + seconds * 1.4F));
            default -> from;
         };
         Style style = name.getStyle().withColor(TextColor.fromRgb(color & 0xFFFFFF));
         result.append(Component.literal(text.substring(index, index + 1)).withStyle(style));
      }
      return result;
   }

   private static int lerp(int from, int to, float amount) {
      amount = Math.max(0.0F, Math.min(1.0F, amount));
      int red = Math.round((float)(from >> 16 & 0xFF) * (1.0F - amount) + (float)(to >> 16 & 0xFF) * amount);
      int green = Math.round((float)(from >> 8 & 0xFF) * (1.0F - amount) + (float)(to >> 8 & 0xFF) * amount);
      int blue = Math.round((float)(from & 0xFF) * (1.0F - amount) + (float)(to & 0xFF) * amount);
      return red << 16 | green << 8 | blue;
   }

   private static int scale(int color, float factor) {
      int red = Math.min(255, Math.max(0, Math.round((float)(color >> 16 & 0xFF) * factor)));
      int green = Math.min(255, Math.max(0, Math.round((float)(color >> 8 & 0xFF) * factor)));
      int blue = Math.min(255, Math.max(0, Math.round((float)(color & 0xFF) * factor)));
      return red << 16 | green << 8 | blue;
   }

   private static int rainbow(float hue) {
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
}
