package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class AimAssist extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to aim at.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting priority = new ModeSetting("priority", "How the aim target is chosen.", "Angle", List.of("Angle", "Closest", "LowestHealth"));
   private final NumberSetting range = new NumberSetting("range", "Maximum aim distance.", 4.5, 0.0, 8.0, 0.1);
   private final NumberSetting fov = new NumberSetting("fov", "Only aims at targets inside this cone (degrees). 360 disables it.", 120.0, 10.0, 360.0, 5.0);
   private final NumberSetting speed = new NumberSetting("speed", "How much of the remaining angle is turned per tick.", 0.35, 0.05, 1.0, 0.05);
   private final BooleanSetting vertical = new BooleanSetting("vertical", "Also turns up and down.", true);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only aims while you hold the attack key.", false);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between aim updates.", 0.0, 0.0, 10.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never aims at friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int timer;

   public AimAssist() {
      super("AimAssist", "Smoothly aims at nearby targets without attacking.", 'A');
      this.addSetting(this.targets);
      this.addSetting(this.priority);
      this.addSetting(this.range);
      this.addSetting(this.fov);
      this.addSetting(this.speed);
      this.addSetting(this.vertical);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gui.screen() == null) {
         if (!this.onlyOnClick.isEnabled() || client.options.keyAttack.isDown()) {
            if (this.timer > 0) {
               this.timer--;
            } else {
               this.timer = this.delay.getInt();
               List<LivingEntity> list = AuraUtil.targets(
                  client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
               );
               double cone = Math.toRadians(this.fov.getValue() / 2.0);
               list.removeIf(entity -> this.fov.getValue() < 360.0 && AuraUtil.angleTo(client.player, entity) > cone);
               if (!list.isEmpty()) {
                  String var6 = this.priority.getValue();

                  LivingEntity target = switch (var6) {
                     case "Closest" -> (LivingEntity)list.stream().min(Comparator.comparingDouble(e -> client.player.distanceToSqr(e))).orElse(null);
                     case "LowestHealth" -> (LivingEntity)list.stream().min(Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
                     default -> (LivingEntity)list.stream().min(Comparator.comparingDouble(e -> AuraUtil.angleTo(client.player, e))).orElse(null);
                  };
                  if (target != null) {
                     AuraUtil.smoothLookAt(client.player, target.getBoundingBox().getCenter(), this.speed.getValue(), this.vertical.isEnabled());
                  }
               }
            }
         }
      }
   }
}
