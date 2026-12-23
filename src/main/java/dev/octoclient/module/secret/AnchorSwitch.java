package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class AnchorSwitch extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "Which item to keep in the hand.", "Auto", List.of("Auto", "Anchor", "Glowstone", "Detonator"));
   private final NumberSetting range = new NumberSetting("range", "How far to look for anchors.", 5.0, 0.0, 8.0, 0.1);
   private final BooleanSetting targetOnly = new BooleanSetting("target-only", "Only switches when a target is nearby.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between checks.", 2.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AnchorSwitch() {
      super("AnchorSwitch", "Automatically holds anchors, glowstone or a detonator.", 'A');
      this.addSetting(this.mode);
      this.addSetting(this.range);
      this.addSetting(this.targetOnly);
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
            this.timer = Math.max(1, this.delay.getInt());
            LivingEntity target = AnchorTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, 8.0, "Players", true, true);
            }

            if (target != null || !this.targetOnly.isEnabled()) {
               String var3 = this.mode.getValue();
               switch (var3) {
                  case "Anchor":
                     this.swap.ensure(client, Items.RESPAWN_ANCHOR);
                     break;
                  case "Glowstone":
                     this.swap.ensure(client, Items.GLOWSTONE);
                     break;
                  case "Detonator":
                     this.swap.ensure(client, stack -> stack.isEmpty() || !stack.is(Items.GLOWSTONE) && !stack.is(Items.RESPAWN_ANCHOR));
                     break;
                  default:
                     BlockPos charged = target != null ? AnchorUtil.bestCharged(client, target, this.range.getValue(), 0.0, 20.0, 0) : null;
                     BlockPos uncharged = target != null ? AnchorUtil.bestUncharged(client, target, this.range.getValue()) : null;
                     if (charged != null) {
                        this.swap.ensure(client, stack -> stack.isEmpty() || !stack.is(Items.GLOWSTONE) && !stack.is(Items.RESPAWN_ANCHOR));
                     } else if (uncharged != null) {
                        this.swap.ensure(client, Items.GLOWSTONE);
                     } else {
                        this.swap.ensure(client, Items.RESPAWN_ANCHOR);
                     }
               }
            }
         }
      }
   }

   static Item preferred(boolean charged, boolean uncharged) {
      if (charged) {
         return Items.AIR;
      } else {
         return uncharged ? Items.GLOWSTONE : Items.RESPAWN_ANCHOR;
      }
   }
}
