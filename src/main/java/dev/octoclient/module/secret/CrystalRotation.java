package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

public class CrystalRotation extends Module implements Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "How far to look for a rotation target.", 6.0, 1.0, 12.0, 0.5);
   private final NumberSetting speed = new NumberSetting("speed", "How much of the remaining angle is turned per tick.", 0.45, 0.05, 1.0, 0.05);
   private final BooleanSetting vertical = new BooleanSetting("vertical", "Also turns up and down.", true);
   private final BooleanSetting onlyAura = new BooleanSetting("only-aura", "Only rotates while CrystalAura is enabled.", false);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between rotations.", 0.0, 0.0, 10.0, 1.0);
   private int timer;

   public CrystalRotation() {
      super("CrystalRotation", "Aims at crystals and crystal bases for you.", 'C');
      this.addSetting(this.range);
      this.addSetting(this.speed);
      this.addSetting(this.vertical);
      this.addSetting(this.onlyAura);
      this.addSetting(this.delay);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         if (!this.onlyAura.isEnabled() || ModuleManager.get().byName("CrystalAura").map(Module::isEnabled).orElse(false)) {
            if (this.timer > 0) {
               this.timer--;
            } else {
               this.timer = this.delay.getInt();
               List<EndCrystal> crystals = CrystalUtil.crystals(client, this.range.getValue());
               if (!crystals.isEmpty()) {
                  AuraUtil.smoothLookAt(client.player, crystals.getFirst().position().add(0.0, 0.5, 0.0), this.speed.getValue(), this.vertical.isEnabled());
               } else {
                  LivingEntity target = CrystalTarget.lockedTarget(client);
                  if (target == null) {
                     target = AuraUtil.target(client, this.range.getValue(), "Players", true, true);
                  }

                  if (target != null) {
                     BlockPos base = CrystalUtil.bestBase(client, target, this.range.getValue(), 0.0, 20.0, 0);
                     if (base != null) {
                        AuraUtil.smoothLookAt(client.player, Vec3.atCenterOf(base.above()), this.speed.getValue(), this.vertical.isEnabled());
                     } else {
                        AuraUtil.smoothLookAt(client.player, target.getBoundingBox().getCenter(), this.speed.getValue(), this.vertical.isEnabled());
                     }
                  }
               }
            }
         }
      }
   }
}
