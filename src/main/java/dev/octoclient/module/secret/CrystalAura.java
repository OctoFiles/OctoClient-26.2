package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;

public class CrystalAura extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting placeRange = new NumberSetting("place-range", "Maximum distance for placing crystals.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting breakRange = new NumberSetting("break-range", "Maximum distance for breaking crystals.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting minDamage = new NumberSetting(
      "min-damage", "Only detonates when the crystal deals at least this much damage.", 6.0, 0.0, 40.0, 0.5
   );
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final NumberSetting predictTicks = new NumberSetting(
      "predict-ticks", "Aims the explosion where the target will be in this many ticks.", 2.0, 0.0, 20.0, 1.0
   );
   private final BooleanSetting place = new BooleanSetting("place", "Places end crystals.", true);
   private final BooleanSetting breakCrystals = new BooleanSetting("break", "Breaks placed end crystals.", true);
   private final BooleanSetting optimizer = new BooleanSetting("optimizer", "Breaks crystals every tick without a delay.", true);
   private final BooleanSetting surround = new BooleanSetting("surround", "Places obsidian around the target before attacking.", false);
   private final BooleanSetting trap = new BooleanSetting("trap", "Places obsidian above the target.", false);
   private final BooleanSetting antiTotem = new BooleanSetting("anti-totem", "Repeats the cycle immediately when the target is about to pop a totem.", true);
   private final NumberSetting antiTotemHits = new NumberSetting("anti-totem-hits", "Extra place/break cycles after a totem pop.", 2.0, 1.0, 5.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the crystal or base block.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to crystals and obsidian automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only works while you hold the attack key.", false);
   private final NumberSetting placeDelay = new NumberSetting("place-delay", "Ticks between placements.", 1.0, 0.0, 20.0, 1.0);
   private final NumberSetting breakDelay = new NumberSetting("break-delay", "Ticks between detonations when the optimizer is off.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Never attacks creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int delay;
   private int extraHits;
   private int idleTicks;

   public CrystalAura() {
      super("CrystalAura", "Places and breaks end crystals around your target.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.placeRange);
      this.addSetting(this.breakRange);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.predictTicks);
      this.addSetting(this.place);
      this.addSetting(this.breakCrystals);
      this.addSetting(this.optimizer);
      this.addSetting(this.surround);
      this.addSetting(this.trap);
      this.addSetting(this.antiTotem);
      this.addSetting(this.antiTotemHits);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.placeDelay);
      this.addSetting(this.breakDelay);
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
               client, this.placeRange.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target == null) {
               this.idle(client);
            } else {
               this.idleTicks = 0;
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, target);
               }

               if (this.surround.isEnabled() && AuraUtil.slotOf(client, Items.OBSIDIAN) >= 0) {
                  for (AnchorUtil.Spot spot : AnchorUtil.surroundSpots(client, target, this.placeRange.getValue())) {
                     if (AnchorUtil.placeWith(client, this.swap, Items.OBSIDIAN, spot)) {
                        this.delay = Math.max(1, this.placeDelay.getInt());
                        return;
                     }
                  }
               }

               if (this.trap.isEnabled() && AuraUtil.slotOf(client, Items.OBSIDIAN) >= 0) {
                  AnchorUtil.Spot spotx = AnchorUtil.trapSpot(client, target, this.placeRange.getValue());
                  if (spotx != null && AnchorUtil.placeWith(client, this.swap, Items.OBSIDIAN, spotx)) {
                     this.delay = Math.max(1, this.placeDelay.getInt());
                     return;
                  }
               }

               if (this.breakCrystals.isEnabled()) {
                  EndCrystal crystal = CrystalUtil.bestCrystal(
                     client, target, this.breakRange.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
                  );
                  if (crystal != null && CrystalUtil.breakCrystal(client, crystal)) {
                     boolean popping = (double)(target.getHealth() + target.getAbsorptionAmount())
                        <= CrystalUtil.damageTo(target, crystal.position(), this.predictTicks.getInt());
                     this.extraHits = this.antiTotem.isEnabled() && popping ? this.antiTotemHits.getInt() : 0;
                     this.delay = !this.optimizer.isEnabled() && this.extraHits <= 0 ? Math.max(1, this.breakDelay.getInt()) : 0;
                     return;
                  }
               }

               if (this.place.isEnabled()) {
                  BlockPos base = CrystalUtil.bestBase(
                     client, target, this.placeRange.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
                  );
                  if (CrystalUtil.place(client, this.swap, base)) {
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
