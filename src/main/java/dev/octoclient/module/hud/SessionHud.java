package dev.octoclient.module.hud;

import java.util.Locale;

public class SessionHud extends HudModule {
   private long start = System.currentTimeMillis();

   public SessionHud() {
      super("Session", "How long you have been playing", 'T');
      this.x = 4.0F;
      this.y = 4.0F;
   }

   @Override
   protected void onEnable() {
      this.start = System.currentTimeMillis();
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      long seconds = Math.max(0L, (System.currentTimeMillis() - this.start) / 1000L);
      String text = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600L, seconds % 3600L / 60L, seconds % 60L);
      this.pxStat(ctx, "clock", text, "Session", PX_TEXT);
   }
}
