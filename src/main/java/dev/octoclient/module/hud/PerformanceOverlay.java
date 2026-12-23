package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.perf.FrametimeStats;
import dev.octoclient.util.FpsCounter;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class PerformanceOverlay extends HudModule {
   private static final int WINDOW = 1024;
   private static final long SAMPLE_NANOS = 250000000L;
   private static volatile PerformanceOverlay instance;
   private static volatile boolean active;
   private static volatile double hudMillis;
   private static volatile double tickMillis;
   private static final String HARDWARE = hardwareLine();
   private final BooleanSetting showHardware = new BooleanSetting("Hardware", "Show CPU threads, heap and Java version once per line", false);
   private final BooleanSetting showGc = new BooleanSetting("GC", "Show garbage collector pauses", true);
   private final long[] frames = new long[1024];
   private final long[] scratch = new long[1024];
   private int head;
   private int count;
   private long lastFrameNanos;
   private long lastSampleNanos;
   private FrametimeStats stats;
   private long gcCollections;
   private long gcMillis;

   public PerformanceOverlay() {
      super("Performance", "Frametimes, 1%/0.1% lows and GC activity", '%');
      this.addSetting(this.showHardware);
      this.addSetting(this.showGc);
      this.x = 4.0F;
      this.y = 200.0F;
      instance = this;
   }

   public static boolean active() {
      return active;
   }

   public static void sampleFrame() {
      if (active) {
         PerformanceOverlay overlay = instance;
         if (overlay != null) {
            long now = System.nanoTime();
            long previous = overlay.lastFrameNanos;
            overlay.lastFrameNanos = now;
            if (previous != 0L) {
               overlay.frames[overlay.head] = now - previous;
               overlay.head = (overlay.head + 1) % 1024;
               if (overlay.count < 1024) {
                  overlay.count++;
               }
            }
         }
      }
   }

   public static void recordHudMillis(double millis) {
      hudMillis = millis;
   }

   public static void recordTickMillis(double millis) {
      tickMillis = millis;
   }

   @Override
   protected void onEnable() {
      active = true;
      this.lastFrameNanos = 0L;
      this.lastSampleNanos = 0L;
      this.count = 0;
      this.head = 0;
   }

   @Override
   protected void onDisable() {
      active = false;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      long now = System.nanoTime();
      if (now - this.lastSampleNanos >= 250000000L) {
         this.lastSampleNanos = now;
         this.refresh(now);
      }

      if (this.stats != null) {
         String[] lines = this.text();
         int lineH = 13;
         int pad = 7;
         int widest = 0;

         for (String line : lines) {
            widest = Math.max(widest, ctx.textWidth(line));
         }

         int w = widest + pad * 2 + 12;
         int h = lines.length * lineH + 2 + pad * 2 + 2;
         this.width = (float)w;
         this.height = (float)h;
         this.pxPanel(ctx, (int)this.x, (int)this.y, w, h);
         pxIcon(ctx, "chip", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
         pxText(ctx, lines[0], this.x + (float)pad + 12.0F, this.y + (float)pad, PX_TEXT);
         ctx.fill(this.x + (float)pad, this.y + (float)pad + 11.0F, this.x + (float)w - (float)pad, this.y + (float)pad + 12.0F, PX_DIVIDER);
         float lineY = this.y + (float)pad + 14.0F;

         for (int i = 1; i < lines.length; i++) {
            pxText(ctx, lines[i], this.x + (float)pad + 12.0F, lineY, i == 1 ? PX_TEXT : PX_LABEL);
            lineY += (float)lineH;
         }
      }
   }

   private void refresh(long now) {
      if (this.count > 0) {
         for (int i = 0; i < this.count; i++) {
            this.scratch[i] = this.frames[(this.head - this.count + i + 2048) % 1024];
         }

         this.stats = FrametimeStats.of(this.scratch, this.count, 0);
         if (this.showGc.isEnabled()) {
            this.gcCollections = 0L;
            this.gcMillis = 0L;

            for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
               long gcCount = bean.getCollectionCount();
               long gcTime = bean.getCollectionTime();
               if (gcCount > 0L) {
                  this.gcCollections += gcCount;
               }

               if (gcTime > 0L) {
                  this.gcMillis += gcTime;
               }
            }
         }

         this.lastSampleNanos = now;
      }
   }

   private String[] text() {
      Minecraft client = Minecraft.getInstance();
      int entities = client.level == null ? 0 : client.level.getEntityCount();
      Runtime runtime = Runtime.getRuntime();
      long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / 1048576L;
      long maxMb = runtime.maxMemory() / 1048576L;
      return this.showGc.isEnabled()
         ? new String[]{
            String.format(Locale.ROOT, "FPS %d   avg %.1f ms", FpsCounter.get().getFps(), this.stats.meanMs),
            String.format(Locale.ROOT, "1%% low %.0f fps   0.1%% low %.0f fps", this.stats.low1Fps, this.stats.low01Fps),
            String.format(Locale.ROOT, "HUD %.2f ms   tick %.2f ms", hudMillis, tickMillis),
            String.format(Locale.ROOT, "GC %d pauses, %d ms   entities %d", this.gcCollections, this.gcMillis, entities),
            this.showHardware.isEnabled() ? HARDWARE : String.format(Locale.ROOT, "heap %d/%d MB", usedMb, maxMb)
         }
         : new String[]{
            String.format(Locale.ROOT, "FPS %d   avg %.1f ms", FpsCounter.get().getFps(), this.stats.meanMs),
            String.format(Locale.ROOT, "1%% low %.0f fps   0.1%% low %.0f fps", this.stats.low1Fps, this.stats.low01Fps),
            String.format(Locale.ROOT, "HUD %.2f ms   tick %.2f ms", hudMillis, tickMillis),
            this.showHardware.isEnabled() ? HARDWARE : String.format(Locale.ROOT, "heap %d/%d MB", usedMb, maxMb)
         };
   }

   private static String hardwareLine() {
      return "CPU " + Runtime.getRuntime().availableProcessors() + " threads   Java " + System.getProperty("java.version", "?");
   }
}
