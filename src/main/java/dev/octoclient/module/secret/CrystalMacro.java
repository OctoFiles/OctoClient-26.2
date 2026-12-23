package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

public class CrystalMacro extends Module implements Module.Tickable {
   private final ModeSetting trigger = new ModeSetting("trigger", "Which key starts the macro.", "Use", List.of("Use", "Attack", "Always"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the base block.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the base block.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to end crystals automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between macro steps.", 1.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public CrystalMacro() {
      super("CrystalMacro", "Places and breaks a crystal on the block you look at.", 'C');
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
            BlockPos var7 = hit.getBlockPos();
            if (CrystalUtil.isBase(client.level.getBlockState(var7))) {
               if (!(
                  client.player.distanceToSqr((double)var7.getX() + 0.5, (double)var7.getY() + 0.5, (double)var7.getZ() + 0.5)
                     > this.range.getValue() * this.range.getValue()
               )) {
                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, var7.above());
                  }

                  AABB area = new AABB(
                     (double)var7.getX(),
                     (double)(var7.getY() + 1),
                     (double)var7.getZ(),
                     (double)(var7.getX() + 1),
                     (double)(var7.getY() + 2),
                     (double)(var7.getZ() + 1)
                  );
                  List<EndCrystal> crystals = client.level.getEntitiesOfClass(EndCrystal.class, area);
                  if (!crystals.isEmpty()) {
                     EndCrystal crystal = crystals.getFirst();
                     if (!(CrystalUtil.selfDamage(client, crystal.position()) > this.maxSelfDamage.getValue())) {
                        if (CrystalUtil.breakCrystal(client, crystal)) {
                           this.timer = Math.max(1, this.delay.getInt());
                        }
                     }
                  } else {
                     if (CrystalUtil.place(client, this.swap, var7)) {
                        this.timer = Math.max(1, this.delay.getInt());
                     }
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
