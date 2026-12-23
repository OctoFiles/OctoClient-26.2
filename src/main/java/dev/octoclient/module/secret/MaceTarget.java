package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class MaceTarget extends Module implements Module.Tickable {
   private static MaceTarget instance;
   private final ModeSetting targets = new ModeSetting("targets", "Which entities can be locked.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to lock a target.", 6.0, 0.0, 12.0, 0.5);
   private final NumberSetting holdRange = new NumberSetting("hold-range", "A locked target is kept up to this distance.", 9.0, 0.0, 16.0, 0.5);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never locks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows target changes in the action bar.", false);
   private int lockedId = -1;
   private int lostTicks;

   public MaceTarget() {
      super("MaceTarget", "Manages the selected target for mace attacks.", 'T');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.holdRange);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
      this.addSetting(this.announce);
      this.requiresItem("mace");
      instance = this;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         LivingEntity current = lockedTarget(client);
         if (current != null) {
            this.lostTicks = 0;
         } else if (this.lockedId < 0 || ++this.lostTicks >= 12) {
            LivingEntity best = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (best == null) {
               if (this.lostTicks > 24) {
                  this.lockedId = -1;
               }
            } else {
               boolean changed = best.getId() != this.lockedId;
               this.lockedId = best.getId();
               this.lostTicks = 0;
               if (changed && this.announce.isEnabled()) {
                  client.player.sendOverlayMessage(Component.literal("Mace target: " + best.getName().getString()));
               }
            }
         }
      } else {
         this.lockedId = -1;
      }
   }

   @Override
   protected void onDisable() {
      this.lockedId = -1;
      this.lostTicks = 0;
   }

   static LivingEntity lockedTarget(Minecraft client) {
      MaceTarget module = instance;
      if (module != null && module.isEnabled() && client.player != null && client.level != null && module.lockedId >= 0) {
         if (!(client.level.getEntity(module.lockedId) instanceof LivingEntity living) || !living.isAlive() || living.isDeadOrDying()) {
            return null;
         }

         return AuraUtil.hitboxDistance(client.player, living) > module.holdRange.getValue() ? null : living;
      } else {
         return null;
      }
   }
}
