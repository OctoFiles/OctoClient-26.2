package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class CrystalTarget extends Module implements Module.Tickable {
   private static CrystalTarget instance;
   private final ModeSetting targets = new ModeSetting("targets", "Which entities can be locked.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting priority = new ModeSetting("priority", "How the locked target is chosen.", "Closest", List.of("Closest", "LowestHealth", "Angle"));
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance.", 8.0, 1.0, 16.0, 0.5);
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows the locked target in the action bar.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never locks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private LivingEntity locked;
   private int announceTicks;

   public CrystalTarget() {
      super("CrystalTarget", "Locks a single target for all crystal modules.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.priority);
      this.addSetting(this.range);
      this.addSetting(this.announce);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
      instance = this;
   }

   @Override
   protected void onDisable() {
      this.locked = null;
      this.announceTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         List<LivingEntity> list = AuraUtil.targets(
            client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
         );
         if (list.isEmpty()) {
            this.locked = null;
         } else {
            String var3 = this.priority.getValue();

            this.locked = switch (var3) {
               case "LowestHealth" -> (LivingEntity)list.stream().min(Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
               case "Angle" -> (LivingEntity)list.stream().min(Comparator.comparingDouble(e -> AuraUtil.angleTo(client.player, e))).orElse(null);
               default -> (LivingEntity)list.getFirst();
            };
            if (this.announce.isEnabled() && this.locked != null && --this.announceTicks <= 0) {
               this.announceTicks = 10;
               client.player
                  .sendOverlayMessage(
                     Component.literal("Crystal target: " + this.locked.getName().getString() + " (" + Math.round(this.locked.getHealth()) + " HP)")
                  );
            }
         }
      } else {
         this.locked = null;
      }
   }

   static LivingEntity lockedTarget(Minecraft client) {
      CrystalTarget module = instance;
      return module != null && module.isEnabled() ? module.locked : null;
   }
}
