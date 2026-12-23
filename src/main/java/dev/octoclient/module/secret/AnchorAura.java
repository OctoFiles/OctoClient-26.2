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

public class AnchorAura extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance for placing and using anchors.", 4.0, 0.0, 6.0, 0.1);
   private final NumberSetting minDamage = new NumberSetting(
      "min-damage", "Only detonates when the anchor deals at least this much damage.", 6.0, 0.0, 40.0, 0.5
   );
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates an anchor that would hurt you more than this.", 6.0, 0.0, 20.0, 0.5
   );
   private final NumberSetting predictTicks = new NumberSetting(
      "predict-ticks", "Aims the explosion where the target will be in this many ticks.", 2.0, 0.0, 20.0, 1.0
   );
   private final BooleanSetting place = new BooleanSetting("place", "Places new respawn anchors.", true);
   private final BooleanSetting charge = new BooleanSetting("charge", "Charges placed anchors with glowstone.", true);
   private final BooleanSetting explode = new BooleanSetting("explode", "Detonates charged anchors.", true);
   private final BooleanSetting surround = new BooleanSetting("surround", "Places obsidian around the target before attacking.", false);
   private final BooleanSetting trap = new BooleanSetting("trap", "Places obsidian above the target.", false);
   private final BooleanSetting antiTotem = new BooleanSetting("anti-totem", "Repeats the cycle immediately when the target is about to pop a totem.", true);
   private final NumberSetting antiTotemHits = new NumberSetting("anti-totem-hits", "Extra place/charge/detonate cycles after a totem pop.", 2.0, 1.0, 5.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the anchor.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to anchors, glowstone and obsidian automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only works while you hold the attack key.", false);
   private final NumberSetting placeDelay = new NumberSetting("place-delay", "Ticks between placing and charging.", 2.0, 0.0, 20.0, 1.0);
   private final NumberSetting hitDelay = new NumberSetting("hit-delay", "Ticks between detonations.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Never attacks creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int delay;
   private int extraHits;
   private int idleTicks;

   public AnchorAura() {
      super("AnchorAura", "Places, charges and detonates respawn anchors around your target.", 'A');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.predictTicks);
      this.addSetting(this.place);
      this.addSetting(this.charge);
      this.addSetting(this.explode);
      this.addSetting(this.surround);
      this.addSetting(this.trap);
      this.addSetting(this.antiTotem);
      this.addSetting(this.antiTotemHits);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.placeDelay);
      this.addSetting(this.hitDelay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.delay = 0;
      this.extraHits = 0;
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         if (!this.autoSwitch.isEnabled()) {
            this.swap.release(client, false);
         }

         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
            this.idle(client);
         } else if (this.delay > 0) {
            this.delay--;
         } else {
            LivingEntity target = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target == null) {
               this.idle(client);
            } else {
               this.idleTicks = 0;
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, target);
               }

               if (this.surround.isEnabled() && AuraUtil.slotOf(client, Items.OBSIDIAN) >= 0) {
                  for (AnchorUtil.Spot spot : AnchorUtil.surroundSpots(client, target, this.range.getValue())) {
                     if (AnchorUtil.placeWith(client, this.swap, Items.OBSIDIAN, spot)) {
                        this.delay = Math.max(1, this.placeDelay.getInt());
                        return;
                     }
                  }
               }

               if (this.trap.isEnabled() && AuraUtil.slotOf(client, Items.OBSIDIAN) >= 0) {
                  AnchorUtil.Spot spotx = AnchorUtil.trapSpot(client, target, this.range.getValue());
                  if (spotx != null && AnchorUtil.placeWith(client, this.swap, Items.OBSIDIAN, spotx)) {
                     this.delay = Math.max(1, this.placeDelay.getInt());
                     return;
                  }
               }

               if (this.explode.isEnabled()) {
                  BlockPos charged = AnchorUtil.bestCharged(
                     client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
                  );
                  if (charged != null && AnchorUtil.detonate(client, this.swap, charged)) {
                     boolean popping = (double)(target.getHealth() + target.getAbsorptionAmount())
                        <= AnchorUtil.damageTo(target, charged, this.predictTicks.getInt());
                     this.extraHits = this.antiTotem.isEnabled() && popping ? this.antiTotemHits.getInt() : 0;
                     this.delay = this.extraHits > 0 ? 0 : Math.max(1, this.hitDelay.getInt());
                     return;
                  }
               }

               if (this.charge.isEnabled()) {
                  BlockPos uncharged = AnchorUtil.bestUncharged(client, target, this.range.getValue());
                  if (uncharged != null && AnchorUtil.chargeAnchor(client, this.swap, uncharged)) {
                     this.delay = Math.max(1, this.placeDelay.getInt());
                     return;
                  }
               }

               if (this.place.isEnabled()) {
                  AnchorUtil.Spot spotx = AnchorUtil.findSpot(
                     client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
                  );
                  if (AnchorUtil.place(client, this.swap, spotx)) {
                     this.delay = Math.max(1, this.placeDelay.getInt());
                     return;
                  }
               }

               if (this.extraHits > 0) {
                  this.extraHits--;
               }
            }
         }
      }
   }

   private void idle(Minecraft client) {
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
