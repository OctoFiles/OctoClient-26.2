package dev.octoclient.module.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class CreatorCodeDashboard extends HudModule implements Module.Tickable {
   private final TextSetting[] codes = new TextSetting[3];
   private final NumberSetting[] views = new NumberSetting[3];
   private final NumberSetting[] clicks = new NumberSetting[3];
   private final NumberSetting[] redemptions = new NumberSetting[3];
   private final ModeSetting activeCode = new ModeSetting("Selected Code", "Code receiving hotkey events", "1", List.of("1", "2", "3"));
   private final KeybindSetting viewKey = new KeybindSetting("Record View Key", "Record one view manually", 0);
   private final KeybindSetting clickKey = new KeybindSetting("Record Click Key", "Record one click manually", 0);
   private final KeybindSetting redemptionKey = new KeybindSetting("Record Redemption Key", "Record one redemption manually", 0);
   private final boolean[] wasDown = new boolean[3];

   public CreatorCodeDashboard() {
      super("Creator Code Dashboard", "Manage creator codes and manually record their performance", 'C');
      this.addSetting(this.activeCode);
      this.addSetting(this.viewKey);
      this.addSetting(this.clickKey);
      this.addSetting(this.redemptionKey);

      for (int i = 0; i < this.codes.length; i++) {
         this.codes[i] = new TextSetting("Code " + (i + 1), "Creator code for entry " + (i + 1), "", 48);
         this.views[i] = new NumberSetting("Views " + (i + 1), "Manually tracked views", 0.0, 0.0, 1.0E9, 1.0);
         this.clicks[i] = new NumberSetting("Clicks " + (i + 1), "Manually tracked clicks", 0.0, 0.0, 1.0E9, 1.0);
         this.redemptions[i] = new NumberSetting("Redemptions " + (i + 1), "Manually tracked redemptions", 0.0, 0.0, 1.0E9, 1.0);
         this.addSetting(this.codes[i]);
         this.addSetting(this.views[i]);
         this.addSetting(this.clicks[i]);
         this.addSetting(this.redemptions[i]);
      }

      this.x = 10.0F;
      this.y = 250.0F;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.gui.screen() == null && client.player != null) {
         long window = client.getWindow().handle();
         NumberSetting[] counters = new NumberSetting[]{this.views[this.activeIndex()], this.clicks[this.activeIndex()], this.redemptions[this.activeIndex()]};
         KeybindSetting[] bindings = new KeybindSetting[]{this.viewKey, this.clickKey, this.redemptionKey};

         for (int i = 0; i < bindings.length; i++) {
            int key = bindings[i].getKeyCode();
            boolean down = key != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
            if (down && !this.wasDown[i]) {
               counters[i].setRaw(counters[i].getSnapped() + 1.0);
            }

            this.wasDown[i] = down;
         }
      } else {
         this.wasDown[0] = this.wasDown[1] = this.wasDown[2] = false;
      }
   }

   private int activeIndex() {
      String var1 = this.activeCode.getValue();

      return switch (var1) {
         case "2" -> 1;
         case "3" -> 2;
         default -> 0;
      };
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      ArrayList<String> rows = new ArrayList<>();
      rows.add("Creator Codes");

      for (int i = 0; i < this.codes.length; i++) {
         String code = this.codes[i].getValue().trim();
         if (!code.isEmpty()) {
            double clickRate = this.views[i].getSnapped() == 0.0 ? 0.0 : this.clicks[i].getSnapped() * 100.0 / this.views[i].getSnapped();
            double redemptionRate = this.clicks[i].getSnapped() == 0.0 ? 0.0 : this.redemptions[i].getSnapped() * 100.0 / this.clicks[i].getSnapped();
            rows.add(
               String.format(
                  Locale.ROOT,
                  "%s  V:%d C:%d R:%d  CTR %.1f%% / CVR %.1f%%",
                  code,
                  this.views[i].getInt(),
                  this.clicks[i].getInt(),
                  this.redemptions[i].getInt(),
                  clickRate,
                  redemptionRate
               )
            );
         }
      }

      if (rows.size() == 1) {
         rows.add("Set codes in module settings");
      }

      int pad = 7;
      int rowHeight = 13;
      int textWidth = rows.stream().mapToInt(ctx::textWidth).max().orElse(100);
      int panelWidth = textWidth + pad * 2 + 12;
      int panelHeight = pad * 2 + rows.size() * rowHeight + 2;
      this.width = (float)panelWidth;
      this.height = (float)panelHeight;
      this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
      pxIcon(ctx, "diamond", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
      pxText(ctx, rows.get(0), this.x + (float)pad + 12.0F, this.y + (float)pad, this.color());
      ctx.fill(this.x + (float)pad, this.y + (float)pad + 11.0F, this.x + (float)panelWidth - (float)pad, this.y + (float)pad + 12.0F, PX_DIVIDER);
      float textY = this.y + (float)pad + 14.0F;

      for (int ix = 1; ix < rows.size(); ix++) {
         pxText(ctx, rows.get(ix), this.x + (float)pad + 12.0F, textY, ix == 1 && rows.size() == 2 ? PX_LABEL : PX_TEXT);
         textY += (float)rowHeight;
      }
   }
}
