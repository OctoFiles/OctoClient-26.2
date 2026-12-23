package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;

public class AutoEat extends Module implements Module.Tickable {
   private final NumberSetting hungerThreshold = new NumberSetting("Hunger Threshold", "Start eating at or below this hunger level", 14.0, 1.0, 19.0, 1.0);
   private final BooleanSetting allowOffhand = new BooleanSetting("Allow Offhand", "Use food held in the offhand if needed", true);
   private final BooleanSetting eatWhenFull = new BooleanSetting("Eat When Full", "Allow food with the always-edible property", false);

   public AutoEat() {
      super("Auto Eat", "Eat food automatically when hunger is low", 'E');
      this.addSetting(this.hungerThreshold);
      this.addSetting(this.allowOffhand);
      this.addSetting(this.eatWhenFull);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null
         && client.level != null
         && client.gui.screen() == null
         && !client.player.isUsingItem()
         && client.player.getFoodData().getFoodLevel() <= this.hungerThreshold.getInt()
         && client.player.canEat(this.eatWhenFull.isEnabled())) {
         if (client.player.getMainHandItem().get(DataComponents.FOOD) != null) {
            client.player.startUsingItem(InteractionHand.MAIN_HAND);
         } else if (this.allowOffhand.isEnabled() && client.player.getOffhandItem().get(DataComponents.FOOD) != null) {
            client.player.startUsingItem(InteractionHand.OFF_HAND);
         }
      }
   }
}
