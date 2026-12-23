package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public class ComboCounter extends HudModule {
   private final BooleanSetting background = new BooleanSetting("Background", "Show the counter panel", true);
   private final NumberSetting corners = new NumberSetting("Corners", "Counter panel corner radius", 10.0, 0.0, 24.0, 1.0);
   private final TextSetting text = new TextSetting("Text", "Text template; supports {combo}", "Combo ×{combo}", 64);
   private final ColorSetting color = new ColorSetting("Color", "Combo text color", -1);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Fit the panel to the text", true);
   private final NumberSetting panelWidth = new NumberSetting("Width", "Fixed panel width when dynamic padding is off", 100.0, 40.0, 300.0, 2.0);
   private final NumberSetting panelHeight = new NumberSetting("Height", "Fixed panel height when dynamic padding is off", 20.0, 12.0, 80.0, 1.0);
   private final NumberSetting activeTime = new NumberSetting("Active Time", "Seconds the combo stays on screen", 2.0, 0.5, 5.0, 0.5);
   private int combo;
   private long lastHit;

   public ComboCounter() {
      super("Combo", "Hits in a row on a target", 'K');
      this.addSetting(this.background);
      this.addSetting(this.corners);
      this.addSetting(this.text);
      this.addSetting(this.color);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.panelWidth);
      this.addSetting(this.panelHeight);
      this.addSetting(this.activeTime);
      this.x = 4.0F;
      this.y = 180.0F;
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hitResult) -> {
         if (this.isEnabled() && player != null && entity instanceof LivingEntity && entity != player) {
            long now = System.currentTimeMillis();
            this.combo = now - this.lastHit <= 1500L ? this.combo + 1 : 1;
            this.lastHit = now;
         }

         return InteractionResult.PASS;
      });
   }

   @Override
   protected void onDisable() {
      this.combo = 0;
      this.lastHit = 0L;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      long elapsed = System.currentTimeMillis() - this.lastHit;
      if (this.combo > 0 && elapsed <= (long)(this.activeTime.getFloat() * 1000.0F)) {
         String label = this.text.getValue().replace("{combo}", Integer.toString(this.combo));
         int textW = ctx.textWidth(label);
         int panelW = this.dynamicPadding.isEnabled() ? textW + 29 : this.panelWidth.getInt();
         int panelH = this.dynamicPadding.isEnabled() ? 20 : this.panelHeight.getInt();
         this.width = (float)panelW;
         this.height = (float)panelH;
         if (this.background.isEnabled()) {
            this.pxPanel(ctx, (int)this.x, (int)this.y, panelW, panelH);
         }

         float iconSize = Math.min(10.0F, Math.max(6.0F, (float)panelH - 8.0F));
         pxIcon(ctx, "sword", this.x + 12.0F, this.y + (float)panelH / 2.0F, iconSize, this.color());
         int textColor = this.color.getValue() == -1 ? PX_TEXT : this.color.getValue();
         float textX = Math.max(this.x + 22.0F, this.x + (float)(panelW - textW) / 2.0F);
         float textY = this.y + (float)(panelH - ctx.textHeight()) / 2.0F;
         pxText(ctx, label, textX, textY, textColor);
      } else {
         this.combo = 0;
      }
   }
}
