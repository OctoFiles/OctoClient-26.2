package dev.octoclient.module.hud;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class JumpResetHud extends HudModule implements Module.Tickable {
   private final NumberSetting cueTicks = new NumberSetting("Cue Duration", "How long to show the jump cue in ticks", 4.0, 1.0, 12.0, 1.0);
   private final BooleanSetting movingOnly = new BooleanSetting("Moving Only", "Only show the cue while moving", true);
   private final ColorSetting cueColor = new ColorSetting("Cue Color", "Color of the jump cue", -14249);
   private float previousHealth = Float.NaN;
   private int remainingCueTicks;

   public JumpResetHud() {
      super("Jump Reset", "Shows a manual cue when incoming damage may be reset with a timed jump", 'J');
      this.addSetting(this.cueTicks);
      this.addSetting(this.movingOnly);
      this.addSetting(this.cueColor);
      this.x = 4.0F;
      this.y = 64.0F;
   }

   @Override
   protected void onEnable() {
      this.previousHealth = Float.NaN;
      this.remainingCueTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         float health = client.player.getHealth();
         if (Float.isNaN(this.previousHealth)
            || !(health < this.previousHealth)
            || this.movingOnly.isEnabled() && !(client.player.getDeltaMovement().horizontalDistanceSqr() > 0.0025)) {
            if (this.remainingCueTicks > 0) {
               this.remainingCueTicks--;
            }
         } else {
            this.remainingCueTicks = this.cueTicks.getInt();
         }

         this.previousHealth = health;
      } else {
         this.previousHealth = Float.NaN;
         this.remainingCueTicks = 0;
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (this.remainingCueTicks > 0) {
         this.pxStat(ctx, "up", "JUMP!", "Jump Reset", this.cueColor.getValue());
      } else {
         this.pxStat(ctx, "up", "Ready", "Jump Reset", PX_TEXT);
      }
   }
}
