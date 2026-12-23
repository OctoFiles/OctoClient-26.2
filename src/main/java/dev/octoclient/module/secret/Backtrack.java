package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class Backtrack extends Module implements Module.Tickable {
   private static Backtrack instance;
   private final ModeSetting targets = new ModeSetting("targets", "Which entities trigger the lag window.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "How close a target has to be for the lag window.", 6.0, 1.0, 16.0, 0.5);
   private final NumberSetting lagTicks = new NumberSetting("lag-ticks", "Movement packets withheld in a row.", 2.0, 1.0, 10.0, 1.0);
   private final NumberSetting releaseTicks = new NumberSetting("release-ticks", "Ticks of normal movement after each lag window.", 1.0, 0.0, 10.0, 1.0);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only lags while you hold the attack key.", false);
   private final BooleanSetting requireVisible = new BooleanSetting("require-visible", "Only lags for targets you can see.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never lags for friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int holding;
   private int releasing;
   private LivingEntity target;

   public Backtrack() {
      super("Backtrack", "Withholds movement packets briefly to widen the hit window.", 'B');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.lagTicks);
      this.addSetting(this.releaseTicks);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.requireVisible);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
      instance = this;
   }

   @Override
   protected void onDisable() {
      this.holding = 0;
      this.releasing = 0;
      this.target = null;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gui.screen() == null) {
         this.target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
         boolean active = this.target != null
            && this.target.isAlive()
            && (!this.onlyOnClick.isEnabled() || client.options.keyAttack.isDown())
            && (!this.requireVisible.isEnabled() || client.player.hasLineOfSight(this.target));
         if (!active) {
            this.holding = 0;
            this.releasing = 0;
         } else if (this.releasing > 0) {
            this.releasing--;
         } else {
            this.holding++;
            if (this.holding > this.lagTicks.getInt()) {
               this.holding = 0;
               this.releasing = this.releaseTicks.getInt();
            }
         }
      } else {
         this.holding = 0;
         this.releasing = 0;
         this.target = null;
      }
   }

   public static boolean hold() {
      Backtrack module = instance;
      if (module != null && module.isEnabled() && module.holding > 0) {
         Minecraft client = Minecraft.getInstance();
         return client.player != null && !client.player.isPassenger() && !client.player.isFallFlying();
      } else {
         return false;
      }
   }
}
