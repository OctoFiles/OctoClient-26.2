package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import net.minecraft.client.Minecraft;

public class CompassHud extends HudModule {
   private final BooleanSetting showDegrees = new BooleanSetting("Degrees", "Show the yaw angle", true);
   private static final String[] DIRECTIONS = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
   private float appearAnim;

   public CompassHud() {
      super("Direction Compass", "Compass strip with facing direction", 'C');
      this.addSetting(this.showDegrees);
      this.x = 120.0F;
      this.y = 2.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      if (mc.player != null) {
         this.appearAnim = Anim.approach(this.appearAnim, 1.0F, 0.4F, tickDelta);
         float yaw = mc.player.getYRot();
         int deg = (Math.round(yaw) % 360 + 360) % 360;
         int idx = ((int)Math.round((double)yaw / 45.0) % 8 + 8) % 8;
         int pad = 8;
         int chipPad = 6;
         int gap = 8;
         int lineH = ctx.textHeight();
         String[] slots = new String[5];
         boolean[] center = new boolean[5];

         for (int i = 0; i < 5; i++) {
            int d = ((idx - 2 + i) % 8 + 8) % 8;
            slots[i] = DIRECTIONS[d];
            center[i] = i == 2;
         }

         String centerText = slots[2] + (this.showDegrees.isEnabled() ? " (" + deg + "°)" : "");
         int width = pad * 2;

         for (int i = 0; i < 5; i++) {
            width += (center[i] ? ctx.textWidth(centerText) + chipPad * 2 : ctx.textWidth(slots[i])) + gap;
         }

         width -= gap;
         int height = lineH + pad * 2;
         this.width = (float)width;
         this.height = (float)height;
         float alphaF = Anim.clamp01(this.appearAnim);
         int alpha = (int)(alphaF * 255.0F);
         this.drawPanel(ctx, (int)this.x, (int)this.y, width, height, 7, 9344964, 0.94F, 0.0F, 70);
         ctx.enableScissor(this.x, this.y, this.x + (float)width, this.y + (float)height);
         float cx = this.x + (float)pad;
         float cy = this.y + (float)pad;

         for (int i = 0; i < 5; i++) {
            if (center[i]) {
               int chipW = ctx.textWidth(centerText) + chipPad * 2;
               Draw.shapeF(ctx.gfx, cx, cy - 2.0F, (float)chipW, (float)lineH + 4.0F, (float)(lineH + 4) / 2.0F, Theme.withAlpha(this.color(), (int)(0.9F * (float)alpha)));
               pxText(ctx, centerText, cx + (float)chipPad, cy, Theme.withAlpha(PX_TEXT, alpha));
               cx += (float)(chipW + gap);
            } else {
               pxText(ctx, slots[i], cx, cy, Theme.withAlpha(PX_LABEL, alpha));
               cx += (float)(ctx.textWidth(slots[i]) + gap);
            }
         }

         ctx.disableScissor();
      }
   }
}
