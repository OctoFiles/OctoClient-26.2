package dev.octoclient.module.hud;

import dev.octoclient.module.setting.NumberSetting;
import java.util.Locale;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class ReachDisplay extends HudModule {
   private final NumberSetting showFor = new NumberSetting("Show For", "Seconds the distance stays visible", 3.0, 1.0, 10.0, 0.5);
   private double reach;
   private long lastHit;

   public ReachDisplay() {
      super("Reach", "Distance of your last hit", 'R');
      this.addSetting(this.showFor);
      this.x = 4.0F;
      this.y = 210.0F;
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hitResult) -> {
         if (this.isEnabled() && player != null && entity instanceof LivingEntity && entity != player) {
            this.reach = (double)player.distanceTo(entity);
            this.lastHit = System.currentTimeMillis();
         }

         return InteractionResult.PASS;
      });
   }

   @Override
   protected void onDisable() {
      this.lastHit = 0L;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (this.lastHit != 0L && System.currentTimeMillis() - this.lastHit <= (long)(this.showFor.getFloat() * 1000.0F)) {
         this.pxStat(ctx, "target", String.format(Locale.ROOT, "%.2f", this.reach), "m", PX_TEXT);
      }
   }
}
