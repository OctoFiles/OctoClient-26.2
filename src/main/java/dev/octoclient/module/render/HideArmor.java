package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

public class HideArmor extends Module implements Module.Tickable {
   private static HideArmor instance;
   private final NumberSetting helmetOpacity = new NumberSetting("Helmet Opacity", "How much of the helmet shows; 0 hides it completely", 0.0, 0.0, 100.0, 1.0);
   private final NumberSetting chestplateOpacity = new NumberSetting(
      "Chestplate Opacity", "How much of the chestplate shows; 0 hides it completely", 0.0, 0.0, 100.0, 1.0
   );
   private final NumberSetting leggingsOpacity = new NumberSetting(
      "Leggings Opacity", "How much of the leggings shows; 0 hides them completely", 0.0, 0.0, 100.0, 1.0
   );
   private final NumberSetting bootsOpacity = new NumberSetting("Boots Opacity", "How much of the boots shows; 0 hides them completely", 0.0, 0.0, 100.0, 1.0);
   private final BooleanSetting showOnDamage = new BooleanSetting("Show On Damage", "Show the armour again for a moment after you take damage", false);
   private final NumberSetting showOnDamageSeconds = new NumberSetting(
      "Show On Damage Seconds", "Seconds the armour stays visible after a hit", 3.0, 0.5, 10.0, 0.5
   );
   private final ModeSetting scope = new ModeSetting("Scope", "Hide only your own armour, or everyone's", "My Own", List.of("My Own", "Everyone"));
   private static float activeAlpha = 1.0F;
   private static boolean faded;
   private long revealedUntil;

   public HideArmor() {
      super("Hide Armor", "Fade your armour out and show it again when you get hit", 'A');
      this.addSetting(this.helmetOpacity);
      this.addSetting(this.chestplateOpacity);
      this.addSetting(this.leggingsOpacity);
      this.addSetting(this.bootsOpacity);
      this.addSetting(this.showOnDamage);
      this.addSetting(this.showOnDamageSeconds);
      this.addSetting(this.scope);
      instance = this;
   }

   public static HideArmor get() {
      return instance;
   }

   @Override
   public void onTick(Minecraft client) {
      if (this.isEnabled() && this.showOnDamage.isEnabled()) {
         if (client.player != null && client.player.hurtTime > 0) {
            this.revealedUntil = System.currentTimeMillis() + (long)(this.showOnDamageSeconds.getFloat() * 1000.0F);
         }
      } else {
         this.revealedUntil = 0L;
      }
   }

   private float opacityOf(EquipmentSlot slot) {
      NumberSetting setting = switch (slot) {
         case HEAD -> this.helmetOpacity;
         case CHEST -> this.chestplateOpacity;
         case LEGS -> this.leggingsOpacity;
         case FEET -> this.bootsOpacity;
         default -> null;
      };
      return setting == null ? 1.0F : (float)(setting.getSnapped() / 100.0);
   }

   public static float alphaFor(HumanoidRenderState state, EquipmentSlot slot) {
      HideArmor module = instance;
      if (module == null || !module.isEnabled()) {
         return 1.0F;
      } else if (!module.affects(state)) {
         return 1.0F;
      } else {
         return module.revealedUntil != 0L && System.currentTimeMillis() < module.revealedUntil ? 1.0F : module.opacityOf(slot);
      }
   }

   private boolean affects(HumanoidRenderState state) {
      if ("Everyone".equals(this.scope.getValue())) {
         return true;
      } else {
         Minecraft client = Minecraft.getInstance();
         return client.player != null && state instanceof AvatarRenderState avatar ? avatar.id == client.player.getId() : false;
      }
   }

   public static void beginPiece(float alpha) {
      activeAlpha = alpha;
      faded = alpha < 0.999F;
   }

   public static void endPiece() {
      activeAlpha = 1.0F;
      faded = false;
   }

   public static boolean isFaded() {
      return faded;
   }

   public static int fadeColor(int color) {
      if (!faded) {
         return color;
      } else {
         int alpha = Math.max(0, Math.min(255, Math.round(activeAlpha * 255.0F)));
         return color & 16777215 | alpha << 24;
      }
   }

   @Override
   protected void onDisable() {
      this.revealedUntil = 0L;
   }
}
