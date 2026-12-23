package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ShieldHud extends HudModule {
   private final BooleanSetting percent = new BooleanSetting("Percent", "Show the remaining percentage", true);

   public ShieldHud() {
      super("Shield Status", "Shield durability while blocking", 'S');
      this.addSetting(this.percent);
      this.x = 4.0F;
      this.y = 195.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.mc.player != null && ctx.mc.player.isBlocking()) {
         ItemStack use = ctx.mc.player.getUseItem();
         if (!use.isEmpty() && use.is(Items.SHIELD) && use.getMaxDamage() > 0) {
            int max = use.getMaxDamage();
            int left = Math.max(0, max - use.getDamageValue());
            int remaining = Math.round(100.0F * (float)left / (float)max);
            int color = remaining < 30 ? PX_PINK : PX_TEXT;
            if (this.percent.isEnabled()) {
               this.pxStat(ctx, "shield", remaining + "%", "Shield", color);
            } else {
               this.pxStat(ctx, "shield", "Shield", null, color);
            }
         }
      }
   }
}
