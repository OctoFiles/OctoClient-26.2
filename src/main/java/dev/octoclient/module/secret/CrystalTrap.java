package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public class CrystalTrap extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to trap.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum placement distance.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting blocks = new NumberSetting("blocks", "How many obsidian layers to place above the target.", 1.0, 1.0, 3.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards each block.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to obsidian automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between blocks.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never traps friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private int layer;

   public CrystalTrap() {
      super("CrystalTrap", "Places an obsidian roof above your target.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.blocks);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
      this.layer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            LivingEntity target = CrystalTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
            }

            if (target == null) {
               this.layer = 0;
            } else {
               BlockPos head = target.blockPosition().above(2 + this.layer);

               for (int dy = 0; dy <= 2; dy++) {
                  BlockPos pos = head.above(dy);
                  if (AuraUtil.replaceable(client.level, pos)) {
                     AnchorUtil.Spot spot = new AnchorUtil.Spot(pos.immutable(), AnchorUtil.supportFace(client.level, pos));
                     if (spot.face() != null) {
                        if (this.rotate.isEnabled()) {
                           AuraUtil.lookAt(client.player, spot.pos());
                        }

                        if (AnchorUtil.placeWith(client, this.swap, Items.OBSIDIAN, spot)) {
                           this.layer = (this.layer + 1) % Math.max(1, this.blocks.getInt());
                           this.timer = Math.max(1, this.delay.getInt());
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
