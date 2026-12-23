package dev.octoclient.module.hud;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.render.NameProtect;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import dev.octoclient.util.TargetTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class TargetHud extends HudModule {
   private final NumberSetting scale = new NumberSetting("Scale", "Widget size", 1.0, 0.7, 2.0, 0.1);
   private final BooleanSetting showDistance = new BooleanSetting("Distance", "Show distance to target", true);
   private final BooleanSetting showItem = new BooleanSetting("Held Item", "Show target's held item", true);
   private float healthAnim = 1.0F;
   private float appearAnim;

   public TargetHud() {
      super("Target HUD", "Info about your last attack target", 'T');
      this.addSetting(this.scale);
      this.addSetting(this.showDistance);
      this.addSetting(this.showItem);
      this.x = 76.0F;
      this.y = 40.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      LivingEntity target = TargetTracker.get().getTarget(mc);
      if (target != null && mc.player != null) {
         this.appearAnim = Anim.approach(this.appearAnim, 1.0F, 0.4F, tickDelta);
         if (!(this.appearAnim < 0.02F)) {
            int alpha = (int)(Anim.clamp01(this.appearAnim) * 255.0F);
            float s = this.scale.getFloat();
            int w = (int)(110.0F * s);
            int h = (int)(38.0F * s);
            int pad = 8;
            int barH = (int)(5.0F * s);
            this.width = (float)w;
            this.height = (float)h;
            this.drawPanel(ctx, (int)this.x, (int)this.y, w, h, 9, 9344964, 0.94F, 0.0F, 70);
            String name = target.getName().getString();
            Module nameProtect = ModuleManager.get().byName("Name Protect").orElse(null);
            if (nameProtect != null && nameProtect.isEnabled() && nameProtect instanceof NameProtect np) {
               name = np.protect(name);
            }

            float hp = Math.max(0.0F, target.getHealth());
            float maxHp = Math.max(1.0F, target.getMaxHealth());
            String hpText = String.format("%.1f HP (%d%%)", hp, Math.round(100.0F * hp / maxHp));
            if (this.showDistance.isEnabled() && ctx.player() != null) {
               hpText = hpText + String.format("  %.1fm", ctx.player().distanceTo(target));
            }

            int hpWidth = ctx.textWidth(hpText);
            int nameMax = Math.max(12, w - pad * 3 - hpWidth);
            pxText(ctx, fitWidth(ctx, name, nameMax), this.x + (float)pad, this.y + (float)pad, Theme.withAlpha(PX_TEXT, alpha));
            pxText(ctx, hpText, this.x + (float)w - (float)pad - (float)hpWidth, this.y + (float)pad, Theme.withAlpha(PX_LABEL, alpha));
            this.healthAnim = Anim.approach(this.healthAnim, hp / maxHp, 0.35F, tickDelta);
            int barX = (int)(this.x + (float)pad);
            int barW = w - pad * 2 - (this.showItem.isEnabled() ? (int)(16.0F * s) : 0);
            int barY = (int)(this.y + (float)h - (float)pad - (float)barH);
            Draw.progressBar(
               ctx.gfx, barX, barY, barW, barH, this.healthAnim, Theme.withAlpha(PX_PANEL_TINT, (int)(0.85F * (float)alpha)), Theme.withAlpha(healthColor(this.healthAnim), alpha)
            );
            if (this.showItem.isEnabled()) {
               ItemStack held = target.getMainHandItem();
               if (!held.isEmpty()) {
                  ctx.drawItem(held, this.x + (float)w - (float)((int)(20.0F * s)), this.y + (float)h - (float)((int)(20.0F * s)));
               }
            }
         }
      } else {
         this.appearAnim = Anim.approach(this.appearAnim, 0.0F, 0.35F, tickDelta);
      }
   }

   private static String fitWidth(HudDrawContext ctx, String text, int maxWidth) {
      if (ctx.textWidth(text) <= maxWidth) {
         return text;
      } else {
         String ellipsis = "...";
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < text.length() && ctx.textWidth(sb.toString() + text.charAt(i) + ellipsis) <= maxWidth; i++) {
            sb.append(text.charAt(i));
         }

         return sb + ellipsis;
      }
   }

   private static int healthColor(float fraction) {
      float f = Anim.clamp01(fraction);
      return Theme.mix(PX_PINK, PX_VIOLET, f);
   }
}
