package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class WindChargeAura extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to aim at.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting aim = new ModeSetting("aim", "Where to aim the charge.", "Feet", List.of("Feet", "Body", "Above"));
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance.", 4.0, 0.0, 8.0, 0.1);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to wind charges automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks at the aim point.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between throws.", 12.0, 0.0, 40.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public WindChargeAura() {
      super("WindChargeAura", "Automates wind charge attacks at the selected target.", 'W');
      this.addSetting(this.targets);
      this.addSetting(this.aim);
      this.addSetting(this.range);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.rotate);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.delay);
      this.requiresItem("wind_charge");
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            LivingEntity target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), true);
            if (target != null) {
               if (this.autoSwitch.isEnabled()) {
                  this.swap.ensure(client, Items.WIND_CHARGE);
               }

               if (client.player.getMainHandItem().is(Items.WIND_CHARGE)) {
                  String var4 = this.aim.getValue();

                  Vec3 point = switch (var4) {
                     case "Body" -> target.getBoundingBox().getCenter();
                     case "Above" -> target.getBoundingBox().getCenter().add(0.0, 1.0, 0.0);
                     default -> target.position();
                  };
                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, point);
                  }

                  client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(1, this.delay.getInt());
               }
            }
         }
      }
   }
}
