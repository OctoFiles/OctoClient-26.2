package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;

public class TntTimerHud extends HudModule {
   private final NumberSetting range = new NumberSetting("Range", "Maximum distance to show primed TNT", 32.0, 4.0, 128.0, 1.0);
   private final NumberSetting maxEntries = new NumberSetting("Maximum Entries", "Maximum number of nearby TNT timers", 4.0, 1.0, 8.0, 1.0);
   private final BooleanSetting coloredLabel = new BooleanSetting("Colored Label", "Color TNT countdowns by remaining fuse", true);
   private final BooleanSetting showBackground = new BooleanSetting("Show Background", "Draw the timer panel background", true);
   private final BooleanSetting textShadow = new BooleanSetting("Text Shadow", "Draw text shadows", true);

   public TntTimerHud() {
      super("TNT Timer", "Show fuse countdowns for nearby primed TNT", 'T');
      this.addSetting(this.range);
      this.addSetting(this.maxEntries);
      this.addSetting(this.coloredLabel);
      this.addSetting(this.showBackground);
      this.addSetting(this.textShadow);
      this.x = 10.0F;
      this.y = 150.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      if (mc.player != null && mc.level != null) {
         double maxDistance = this.range.getSnapped();
         List<PrimedTnt> nearby = new ArrayList<>();

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof PrimedTnt) {
               PrimedTnt tnt = (PrimedTnt)entity;
               if (tnt.getFuse() >= 0 && mc.player.distanceToSqr(tnt) <= maxDistance * maxDistance) {
                  nearby.add(tnt);
               }
            }
         }

         nearby.sort(Comparator.comparingDouble(mc.player::distanceToSqr));
         if (nearby.size() > this.maxEntries.getInt()) {
            nearby = nearby.subList(0, this.maxEntries.getInt());
         }

         List<String> rows = new ArrayList<>();
         rows.add("Primed TNT");

         for (PrimedTnt tnt : nearby) {
            double distance = (double)mc.player.distanceTo(tnt);
            String fuse = String.format(Locale.ROOT, "%.1fs", Math.max(0.0, (double)tnt.getFuse() / 20.0));
            rows.add(String.format(Locale.ROOT, "%s  %.0fm", fuse, distance));
         }

         if (nearby.isEmpty()) {
            rows.add("None nearby");
         }

         int pad = 7;
         int rowHeight = 13;
         int textWidth = rows.stream().mapToInt(ctx::textWidth).max().orElse(60);
         int panelWidth = textWidth + pad * 2 + 12;
         int panelHeight = pad * 2 + rows.size() * rowHeight + 2;
         this.width = (float)panelWidth;
         this.height = (float)panelHeight;
         if (this.showBackground.isEnabled()) {
            this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
         }

         pxIcon(ctx, "zap", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
         pxText(ctx, rows.get(0), this.x + (float)pad + 12.0F, this.y + (float)pad, this.color());
         ctx.fill(this.x + (float)pad, this.y + (float)pad + 11.0F, this.x + (float)panelWidth - (float)pad, this.y + (float)pad + 12.0F, PX_DIVIDER);
         float textY = this.y + (float)pad + 12.0F + 2.0F;

         for (int i = 1; i < rows.size(); i++) {
            int color = PX_TEXT;
            if (this.coloredLabel.isEnabled() && !nearby.isEmpty()) {
               int fuse = nearby.get(i - 1).getFuse();
               color = fuse <= 20 ? PX_PINK : (fuse <= 60 ? PX_VIOLET : PX_TEXT);
            }

            if (nearby.isEmpty()) {
               color = PX_LABEL;
            }

            pxText(ctx, rows.get(i), this.x + (float)pad + 12.0F, textY + 1.0F, color);
            textY += (float)rowHeight;
         }
      } else {
         this.width = 60.0F;
         this.height = 18.0F;
      }
   }
}
