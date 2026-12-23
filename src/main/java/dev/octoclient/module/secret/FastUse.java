package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

public class FastUse extends Module implements Module.Tickable {
   private final ModeSetting items = new ModeSetting("items", "Which items are used repeatedly.", "Consumables", List.of("Consumables", "Projectiles", "All"));
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between uses.", 1.0, 0.0, 10.0, 1.0);
   private final BooleanSetting requireUseKey = new BooleanSetting("require-use-key", "Only while the use key is held.", true);
   private int timer;

   public FastUse() {
      super("FastUse", "Uses items faster than the click rate allows.", 'F');
      this.addSetting(this.items);
      this.addSetting(this.delay);
      this.addSetting(this.requireUseKey);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.gameMode != null && client.gui.screen() == null) {
         if (this.requireUseKey.isEnabled() && !client.options.keyUse.isDown()) {
            this.timer = 0;
         } else if (this.timer > 0) {
            this.timer--;
         } else {
            String path = AuraUtil.pathOf(client.player.getMainHandItem());
            String var4 = this.items.getValue();

            boolean allowed = switch (var4) {
               case "Consumables" -> path.contains("_apple")
               || path.contains("potion")
               || path.contains("stew")
               || path.contains("bread")
               || path.contains("meat")
               || path.contains("cooked")
               || path.contains("carrot")
               || path.contains("totem");
               case "Projectiles" -> path.equals("bow")
               || path.equals("crossbow")
               || path.equals("snowball")
               || path.equals("egg")
               || path.equals("ender_pearl");
               default -> !path.isEmpty();
            };
            if (allowed) {
               client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
               client.player.swing(InteractionHand.MAIN_HAND, false);
               this.timer = Math.max(0, this.delay.getInt());
            }
         }
      }
   }
}
