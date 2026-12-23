package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class AnchorCharge extends Module implements Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the anchor.", 4.0, 0.0, 6.0, 0.1);
   private final BooleanSetting targetOnly = new BooleanSetting("target-only", "Only charges anchors that are close to another player or mob.", true);
   private final NumberSetting targetRange = new NumberSetting("target-range", "How close an anchor has to be to a target.", 4.0, 1.0, 8.0, 0.5);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the anchor.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to glowstone automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between charges.", 1.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AnchorCharge() {
      super("AnchorCharge", "Charges nearby respawn anchors with glowstone.", 'A');
      this.addSetting(this.range);
      this.addSetting(this.targetOnly);
      this.addSetting(this.targetRange);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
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
            LivingEntity target = AnchorTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, this.targetRange.getValue(), "Players", true, true);
            }

            if (target != null || !this.targetOnly.isEnabled()) {
               BlockPos anchor = AnchorUtil.bestUncharged(client, (Entity)(target != null ? target : client.player), this.range.getValue());
               if (anchor != null && AnchorUtil.chargeAnchor(client, this.swap, anchor)) {
                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, anchor);
                  }

                  this.timer = Math.max(1, this.delay.getInt());
               }
            }
         }
      }
   }
}
