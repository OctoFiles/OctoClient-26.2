package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public class CrystalAntiTotem extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum placement and breaking distance.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting extraHits = new NumberSetting("extra-hits", "Extra place/break cycles after a totem pop.", 2.0, 1.0, 5.0, 1.0);
   private final NumberSetting minDamage = new NumberSetting("min-damage", "Only detonates crystals above this predicted damage.", 4.0, 0.0, 40.0, 0.5);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "Predicts the target position this many ticks ahead.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows a message when a totem pop is predicted.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the crystal.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to crystals and obsidian automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between normal cycles.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private int extra;

   public CrystalAntiTotem() {
      super("CrystalAntiTotem", "Keeps hitting right after the target pops a totem.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.extraHits);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.predictTicks);
      this.addSetting(this.announce);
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
      this.extra = 0;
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

            if (target != null) {
               if (this.extra > 0) {
                  this.extra--;
               }

               EndCrystal crystal = CrystalUtil.bestCrystal(
                  client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
               );
               if (crystal != null) {
                  double damage = CrystalUtil.damageTo(target, crystal.position(), this.predictTicks.getInt());
                  boolean popping = (double)(target.getHealth() + target.getAbsorptionAmount()) <= damage;
                  if (CrystalUtil.breakCrystal(client, crystal)) {
                     if (this.rotate.isEnabled()) {
                        AuraUtil.lookAt(client.player, crystal);
                     }

                     if (popping) {
                        this.extra = this.extraHits.getInt();
                        if (this.announce.isEnabled()) {
                           client.player.sendOverlayMessage(Component.literal("Totem pop predicted!"));
                        }
                     }

                     this.timer = this.extra > 0 ? 0 : Math.max(1, this.delay.getInt());
                     return;
                  }
               }

               BlockPos base = CrystalUtil.bestBase(
                  client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
               );
               if (CrystalUtil.place(client, this.swap, base)) {
                  this.timer = this.extra > 0 ? 0 : Math.max(1, this.delay.getInt());
               }
            }
         }
      }
   }
}
