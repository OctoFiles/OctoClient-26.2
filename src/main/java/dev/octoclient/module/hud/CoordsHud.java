package dev.octoclient.module.hud;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

public class CoordsHud extends HudModule {
   private static final String SPRINT_LABEL = "Sprint: ";
   private static final long BIOME_INTERVAL_NANOS = 100000000L;
   private final BooleanSetting showBiome = new BooleanSetting("Biome", "Show the current biome", true);
   private final BooleanSetting showSprint = new BooleanSetting("Sprint", "Show sprint status", true);
   private float appearAnim;
   private StreamerMode streamer;
   private String xyz = "XYZ: ";
   private int cachedX = Integer.MIN_VALUE;
   private int cachedY = Integer.MIN_VALUE;
   private int cachedZ = Integer.MIN_VALUE;
   private boolean cachedHidden;
   private boolean xyzValid;
   private String biome;
   private long biomeSampleNanos;

   public CoordsHud() {
      super("Coordinates", "XYZ, biome and sprint state", 'X');
      this.addSetting(this.showBiome);
      this.addSetting(this.showSprint);
      this.x = 4.0F;
      this.y = 96.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      if (mc.player != null) {
         this.appearAnim = Anim.approach(this.appearAnim, 1.0F, 0.4F, tickDelta);
         if (this.streamer == null) {
            this.streamer = ModuleManager.get().cached(StreamerMode.class);
         }

         boolean hideXyz = this.streamer != null && this.streamer.hidesCoords();
         int bx = (int)Math.floor(mc.player.getX());
         int by = (int)Math.floor(mc.player.getY());
         int bz = (int)Math.floor(mc.player.getZ());
         if (!this.xyzValid || hideXyz != this.cachedHidden || !hideXyz && (bx != this.cachedX || by != this.cachedY || bz != this.cachedZ)) {
            this.xyz = hideXyz ? "XYZ: Hidden" : "XYZ: " + bx + " / " + by + " / " + bz;
            this.cachedX = bx;
            this.cachedY = by;
            this.cachedZ = bz;
            this.cachedHidden = hideXyz;
            this.xyzValid = true;
         }

         String biomeValue = null;
         if (this.showBiome.isEnabled()) {
            long now = System.nanoTime();
            if (this.biome == null || now - this.biomeSampleNanos >= 100000000L) {
               this.biome = biomeName(mc);
               this.biomeSampleNanos = now;
            }

            biomeValue = this.biome;
         }

         String xyzValue = hideXyz ? "Hidden" : bx + " / " + by + " / " + bz;
         String sprintValue = this.showSprint.isEnabled() ? "[Toggled]" : null;
         int pad = 7;
         int rowH = 13;
         int labelW = ctx.textWidth("XYZ");
         if (biomeValue != null) {
            labelW = Math.max(labelW, ctx.textWidth("Biome"));
         }

         if (sprintValue != null) {
            labelW = Math.max(labelW, ctx.textWidth("Sprint"));
         }

         int valueW = ctx.textWidth(xyzValue);
         if (biomeValue != null) {
            valueW = Math.max(valueW, ctx.textWidth(biomeValue));
         }

         if (sprintValue != null) {
            valueW = Math.max(valueW, ctx.textWidth(sprintValue));
         }

         int rows = 1 + (biomeValue == null ? 0 : 1) + (sprintValue == null ? 0 : 1);
         int w = pad * 2 + 12 + labelW + 8 + valueW;
         int h = pad * 2 + rows * rowH + 2;
         this.width = (float)w;
         this.height = (float)h;
         this.pxPanel(ctx, (int)this.x, (int)this.y, w, h);
         pxIcon(ctx, "compass", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
         float lx = this.x + (float)pad + 12.0F;
         float vx = lx + (float)labelW + 8.0F;
         float cy = this.y + (float)pad + 1.0F;
         pxText(ctx, "XYZ", lx, cy, this.color());
         pxText(ctx, xyzValue, vx, cy, hideXyz ? PX_LABEL : PX_TEXT);
         cy += (float)rowH;
         if (biomeValue != null || sprintValue != null) {
            ctx.fill(this.x + (float)pad, cy - 2.0F, this.x + (float)w - (float)pad, cy - 1.0F, PX_DIVIDER);
         }

         if (biomeValue != null) {
            pxText(ctx, "Biome", lx, cy, this.color());
            pxText(ctx, biomeValue, vx, cy, PX_TEXT);
            cy += (float)rowH;
         }

         if (sprintValue != null) {
            pxText(ctx, "Sprint", lx, cy, this.color());
            boolean sprinting = mc.player.isSprinting();
            pxText(ctx, sprintValue, vx, cy, sprinting ? this.color() : PX_LABEL);
         }
      }
   }

   private static String biomeName(Minecraft mc) {
      try {
         Identifier id = mc.level.registryAccess().lookupOrThrow(Registries.BIOME).getKey(mc.level.getBiome(mc.player.blockPosition()).value());
         if (id != null) {
            String path = id.getPath();
            return Character.toUpperCase(path.charAt(0)) + path.substring(1).replace('_', ' ');
         }
      } catch (Exception var3) {
      }

      return "Unknown";
   }
}
