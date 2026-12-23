package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.util.Draw;
import java.util.Locale;

public class MemoryHud extends HudModule {
   private final BooleanSetting bar = new BooleanSetting("Bar", "Show usage bar", true);
   private final BooleanSetting mb = new BooleanSetting("In MB", "Show MB instead of GB", false);

   public MemoryHud() {
      super("Memory", "JVM heap usage", 'M');
      this.x = 4.0F;
      this.y = 4.0F;
      this.addSetting(this.bar);
      this.addSetting(this.mb);
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Runtime rt = Runtime.getRuntime();
      long used = rt.totalMemory() - rt.freeMemory();
      long max = rt.maxMemory();
      float ratio = max <= 0L ? 0.0F : (float)used / (float)max;
      String value = Math.round(ratio * 100.0F) + "%";
      String label = this.mb.isEnabled()
         ? String.format(Locale.ROOT, "%d / %d MB", used >> 20, max >> 20)
         : String.format(Locale.ROOT, "%.1f / %.1f GB", (double)used / 1.073741824E9, (double)max / 1.073741824E9);
      float extra = this.bar.isEnabled() ? 26.0F : 0.0F;
      float w = this.pxStatWidth(ctx, value, label, extra);
      int ix = (int)this.x;
      int iy = (int)this.y;
      this.width = w;
      this.height = 20.0F;
      this.pxPanel(ctx, ix, iy, (int)Math.ceil(w), 20);
      pxIcon(ctx, "chip", this.x + 12.0F, this.y + 10.0F, 10.0F, this.color());
      pxText(ctx, value, this.x + 22.0F, this.y + 5.5F, PX_TEXT);
      float labelX = this.x + 22.0F + (float)ctx.textWidth(value) + 3.5F;
      pxTextScaled(ctx, label, labelX, this.y + 6.8F, PX_LABEL, 0.85F);
      if (this.bar.isEnabled()) {
         float bx = labelX + (float)ctx.textWidth(label) + 7.0F;
         float bw = 26.0F;
         float bh = 3.5F;
         float by = this.y + 10.0F - bh / 2.0F;
         Draw.shapeF(ctx.gfx, bx, by, bw, bh, bh / 2.0F, 654311423);
         Draw.shapeF(ctx.gfx, bx, by, Math.max(bh, bw * Math.min(1.0F, ratio)), bh, bh / 2.0F, ratio > 0.85F ? PX_PINK : PX_VIOLET);
      }
   }
}
