package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;

public class AnchorMacro extends Module implements Module.Tickable {
   private final ModeSetting trigger = new ModeSetting("trigger", "Which key starts the macro.", "Use", List.of("Use", "Attack", "Always"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the clicked block.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates an anchor that would hurt you more than this.", 6.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the block.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to anchors and glowstone automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between macro steps.", 1.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AnchorMacro() {
      super("AnchorMacro", "Runs the full anchor sequence on the block you look at.", 'A');
      this.addSetting(this.trigger);
      this.addSetting(this.range);
      this.addSetting(this.maxSelfDamage);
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
         if (!this.triggered(client)) {
            this.timer = 0;
         } else if (this.timer > 0) {
            this.timer--;
         } else if (client.hitResult instanceof BlockHitResult hit) {
            ClientLevel var6 = client.level;
            BlockPos clicked = hit.getBlockPos();
            if (!(
               client.player.distanceToSqr((double)clicked.getX() + 0.5, (double)clicked.getY() + 0.5, (double)clicked.getZ() + 0.5)
                  > this.range.getValue() * this.range.getValue()
            )) {
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, clicked);
               }

               if (AnchorUtil.isAnchor(var6, clicked)) {
                  if (AnchorUtil.charge(var6, clicked) > 0) {
                     if (AnchorUtil.selfDamage(client, clicked) > this.maxSelfDamage.getValue()) {
                        return;
                     }

                     if (AnchorUtil.detonate(client, this.swap, clicked)) {
                        this.timer = Math.max(1, this.delay.getInt());
                     }
                  } else if (AnchorUtil.chargeAnchor(client, this.swap, clicked)) {
                     this.timer = Math.max(1, this.delay.getInt());
                  }
               } else {
                  BlockPos placePos = clicked.relative(hit.getDirection());
                  if (AuraUtil.replaceable(var6, placePos)
                     && AuraUtil.solid(var6, clicked)
                     && AnchorUtil.placeWith(client, this.swap, Items.RESPAWN_ANCHOR, new AnchorUtil.Spot(placePos, hit.getDirection()))) {
                     this.timer = Math.max(1, this.delay.getInt());
                  }
               }
            }
         }
      }
   }

   private boolean triggered(Minecraft client) {
      String var2 = this.trigger.getValue();

      return switch (var2) {
         case "Attack" -> client.options.keyAttack.isDown();
         case "Always" -> true;
         default -> client.options.keyUse.isDown();
      };
   }
}
