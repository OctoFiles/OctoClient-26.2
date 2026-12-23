package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.renderer.Renderer2D;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RegionMap extends Module {
   private static final Logger LOG = LoggerFactory.getLogger("Glazed");
   private final SettingGroup displaySettings = this.settings.createGroup("Display");
   private final SettingGroup positionSettings = this.settings.createGroup("Position");
   private final SettingGroup visualSettings = this.settings.createGroup("Visual");
   private final SettingGroup themeSettings = this.settings.createGroup("Theme");
   private final Setting<Integer> mapPosX = this.positionSettings
      .add(
         new IntSetting.Builder()
            .name("position-x")
            .description("Horizontal position of the region map.")
            .defaultValue(Integer.valueOf(15))
            .min(0)
            .sliderMax(1920)
            .build()
      );
   private final Setting<Integer> mapPosY = this.positionSettings
      .add(
         new IntSetting.Builder()
            .name("position-y")
            .description("Vertical position of the region map.")
            .defaultValue(Integer.valueOf(15))
            .min(0)
            .sliderMax(1080)
            .build()
      );
   private final Setting<Integer> cellDimension = this.positionSettings
      .add(
         new IntSetting.Builder()
            .name("cell-size")
            .description("Size of each map cell.")
            .defaultValue(Integer.valueOf(22))
            .range(12, 50)
            .sliderRange(12, 50)
            .build()
      );
   private final Setting<Boolean> enableCoordinates = this.displaySettings
      .add(
         new BoolSetting.Builder().name("enable-coordinates").description("Display player coordinates below map.").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Boolean> enableRegionLabels = this.displaySettings
      .add(
         new BoolSetting.Builder()
            .name("enable-region-labels")
            .description("Show the region labels below the map.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> enableMapGrid = this.displaySettings
      .add(new BoolSetting.Builder().name("enable-grid").description("Draw grid lines between regions.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> enablePlayerIndicator = this.displaySettings
      .add(
         new BoolSetting.Builder()
            .name("enable-player-indicator")
            .description("Show player position and direction on map.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> advancedMap = this.displaySettings
      .add(
         new BoolSetting.Builder().name("advanced-region-map").description("Use the new baltop/media region map").defaultValue(Boolean.valueOf(false)).build()
      );
   private final Setting<Double> mapTransparency = this.visualSettings
      .add(
         new DoubleSetting.Builder()
            .name("transparency")
            .description("Map background transparency level.")
            .defaultValue(0.75)
            .range(0.1, 1.0)
            .sliderRange(0.1, 1.0)
            .build()
      );
   private final Setting<Double> labelTextSize = this.visualSettings
      .add(
         new DoubleSetting.Builder()
            .name("label-size")
            .description("Size of region number labels.")
            .defaultValue(0.9)
            .range(0.4, 2.5)
            .sliderRange(0.4, 2.5)
            .build()
      );
   private final Setting<SettingColor> mapBackgroundColor = this.themeSettings
      .add(new ColorSetting.Builder().name("background-color").description("Map background color.").defaultValue(new SettingColor(25, 25, 25, 180)).build());
   private final Setting<SettingColor> playerIndicatorColor = this.themeSettings
      .add(
         new ColorSetting.Builder()
            .name("player-color")
            .description("Player direction indicator color.")
            .defaultValue(new SettingColor(255, 50, 50, 255))
            .build()
      );
   private final Setting<SettingColor> gridLineColor = this.themeSettings
      .add(new ColorSetting.Builder().name("grid-color").description("Grid line color.").defaultValue(new SettingColor(15, 15, 15, 255)).build());
   private final RegionMap.MapDataManager mapData = new RegionMap.MapDataManager();
   private final RegionMap.RegionRenderer regionRenderer = new RegionMap.RegionRenderer();
   private final RegionMap.PlayerTracker playerTracker = new RegionMap.PlayerTracker();

   public RegionMap() {
      super(GlazedAddon.esp, "region-map", "DonutSMP region map and shows you your location");
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (this.isValidRenderState()) {
         try {
            Vec3 playerPos = new Vec3(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
            RegionMap.MapRenderContext ctx = new RegionMap.MapRenderContext(
               event.graphics, this.mapPosX.get(), this.mapPosY.get(), this.cellDimension.get(), this.mapTransparency.get()
            );
            this.regionRenderer.renderMapBackground(ctx);
            boolean legacyMode = !this.advancedMap.get();
            this.regionRenderer.renderRegionCells(ctx, this.mapData, legacyMode);
            if (this.enableMapGrid.get()) {
               this.regionRenderer.renderGridLines(ctx, this.gridLineColor.get());
            }

            this.regionRenderer.renderRegionNumbers(ctx, this.mapData, this.labelTextSize.get());
            if (this.enablePlayerIndicator.get()) {
               this.playerTracker.renderPlayerPosition(ctx, playerPos, this.mc.player.getYRot(), this.playerIndicatorColor.get());
            }

            if (legacyMode) {
               if (this.enableCoordinates.get()) {
                  this.renderPlayerInfoLegacy(ctx, playerPos);
               }

               if (this.enableRegionLabels.get()) {
                  this.renderRegionLegendLegacy(ctx);
               }
            } else {
               int legendBaseY = ctx.mapY + ctx.getMapHeight() + 8;
               if (this.enableCoordinates.get()) {
                  legendBaseY = this.renderPlayerInfoAdvanced(ctx, playerPos, legendBaseY);
               }

               if (this.enableRegionLabels.get()) {
                  this.renderRegionLegendAdvanced(ctx, legendBaseY);
               }
            }
         } catch (Exception var6) {
            LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var6);
         }
      }
   }

   private boolean isValidRenderState() {
      return this.mc != null && this.mc.player != null && this.mc.level != null;
   }

   private void renderPlayerInfoLegacy(RegionMap.MapRenderContext ctx, Vec3 pos) {
      if (pos != null && ctx != null) {
         try {
            int infoY = ctx.mapY + ctx.getMapHeight() + 8;
            TextRenderer textRenderer = TextRenderer.get();
            if (textRenderer == null) {
               return;
            }

            textRenderer.begin(ctx.graphics, 1.0, false, true);
            String coordsText = String.format("Position: X: %d, Z: %d", (int)pos.x, (int)pos.z);
            textRenderer.render(coordsText, (double)ctx.mapX, (double)infoY, Color.WHITE, false);
            int currentRegionId = this.mapData.getRegionAt(pos.x, pos.z);
            if (currentRegionId != -1) {
               String regionInfo = String.format("Current Region: %d (%s)", currentRegionId, this.mapData.getContinentName(pos.x, pos.z));
               textRenderer.render(regionInfo, (double)ctx.mapX, (double)(infoY + 15), Color.WHITE, false);
            }

            textRenderer.end();
         } catch (Exception var8) {
            LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
         }
      }
   }

   private void renderRegionLegendLegacy(RegionMap.MapRenderContext ctx) {
      if (ctx != null) {
         try {
            int legendStartY = ctx.mapY + ctx.getMapHeight() + (this.enableCoordinates.get() ? 45 : 15);
            String[] continentNames = this.mapData.getContinentNames();
            Color[] continentColors = this.mapData.getContinentColors();
            if (continentNames == null || continentColors == null) {
               return;
            }

            Renderer2D.COLOR.begin();

            for (int i = 0; i < continentNames.length && i < continentColors.length; i++) {
               int legendY = legendStartY + i * 16;
               Renderer2D.COLOR.quad((double)ctx.mapX, (double)legendY, 14.0, 14.0, continentColors[i]);
            }

            Renderer2D.COLOR.render();
            TextRenderer textRenderer = TextRenderer.get();
            if (textRenderer == null) {
               return;
            }

            textRenderer.begin(ctx.graphics, 1.0, false, true);

            for (int i = 0; i < continentNames.length; i++) {
               int legendY = legendStartY + i * 16 + 3;
               textRenderer.render(continentNames[i], (double)(ctx.mapX + 18), (double)legendY, Color.WHITE, false);
            }

            textRenderer.end();
         } catch (Exception var8) {
            LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
         }
      }
   }

   private int renderPlayerInfoAdvanced(RegionMap.MapRenderContext ctx, Vec3 pos, int startY) {
      if (pos != null && ctx != null) {
         try {
            TextRenderer textRenderer = TextRenderer.get();
            if (textRenderer == null) {
               return startY;
            } else {
               textRenderer.begin(ctx.graphics, 1.0, false, true);
               String coordsText = String.format("Position: X: %d, Z: %d", (int)pos.x, (int)pos.z);
               textRenderer.render(coordsText, (double)ctx.mapX, (double)startY, Color.WHITE, false);
               int regionId = this.mapData.getRegionAt(pos.x, pos.z);
               if (regionId != -1) {
                  String regionInfo = String.format("Current Region: %d (%s)", regionId, this.mapData.getContinentName(pos.x, pos.z));
                  textRenderer.render(regionInfo, (double)ctx.mapX, (double)(startY + 15), Color.WHITE, false);
               }

               textRenderer.end();
               return startY + (regionId != -1 ? 31 : 16);
            }
         } catch (Exception var8) {
            LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
            return startY;
         }
      } else {
         return startY;
      }
   }

   private int renderRegionLegendAdvanced(RegionMap.MapRenderContext ctx, int startY) {
      if (ctx == null) {
         return startY;
      } else {
         try {
            RegionMap.RegionCategory[] categories = RegionMap.RegionCategory.legendCategories();
            Renderer2D.COLOR.begin();

            for (int i = 0; i < categories.length; i++) {
               int legendY = startY + i * 16;
               Renderer2D.COLOR.quad((double)ctx.mapX, (double)legendY, 14.0, 14.0, categories[i].color);
            }

            Renderer2D.COLOR.render();
            TextRenderer textRenderer = TextRenderer.get();
            if (textRenderer == null) {
               return startY + categories.length * 16;
            } else {
               textRenderer.begin(ctx.graphics, 1.0, false, true);

               for (int i = 0; i < categories.length; i++) {
                  int legendY = startY + i * 16 + 3;
                  textRenderer.render(categories[i].label, (double)(ctx.mapX + 18), (double)legendY, Color.WHITE, false);
               }

               textRenderer.end();
               return startY + categories.length * 16 + 6;
            }
         } catch (Exception var7) {
            LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var7);
            return startY;
         }
      }
   }

   private static class MapDataManager {
      private static final int GRID_ROWS = 9;
      private static final int GRID_COLS = 9;
      private static final double REGION_SIZE = 50000.0;
      private static final double MAP_OFFSET = 225000.0;
      private static final String[] CONTINENT_NAMES = new String[]{"EU Central", "EU West", "NA East", "NA West", "Asia", "Oceania"};
      private static final Color[] CONTINENT_COLORS = new Color[]{
         new Color(159, 206, 99, 255),
         new Color(0, 166, 99, 255),
         new Color(79, 173, 234, 255),
         new Color(47, 110, 186, 255),
         new Color(245, 194, 66, 255),
         new Color(252, 136, 3, 255)
      };
      private final Map<Integer, RegionMap.RegionInfo> regionMap = new HashMap<>();
      private static final Map<Integer, RegionMap.RegionCategory> CATEGORY_OVERRIDES = new HashMap<>();

      public MapDataManager() {
         this.initializeRegionData();
      }

      private void initializeRegionData() {
         int[][] regionLayout = new int[][]{
            {82, 5},
            {100, 3},
            {101, 3},
            {102, 3},
            {103, 2},
            {104, 2},
            {105, 2},
            {106, 2},
            {91, 2},
            {83, 5},
            {44, 3},
            {75, 3},
            {42, 3},
            {41, 2},
            {40, 2},
            {39, 2},
            {38, 2},
            {92, 2},
            {84, 5},
            {45, 3},
            {14, 3},
            {13, 3},
            {12, 2},
            {11, 2},
            {10, 2},
            {37, 2},
            {93, 2},
            {85, 5},
            {46, 5},
            {74, 5},
            {3, 3},
            {2, 2},
            {1, 2},
            {25, 2},
            {36, 2},
            {94, 2},
            {86, 4},
            {47, 4},
            {72, 4},
            {71, 4},
            {5, 2},
            {4, 2},
            {24, 2},
            {35, 2},
            {95, 2},
            {87, 4},
            {51, 1},
            {17, 1},
            {9, 0},
            {8, 0},
            {7, 0},
            {23, 0},
            {34, 0},
            {96, 2},
            {88, 4},
            {54, 1},
            {18, 1},
            {61, 0},
            {62, 0},
            {21, 0},
            {22, 0},
            {33, 0},
            {97, 0},
            {89, 0},
            {26, 1},
            {27, 0},
            {28, 0},
            {29, 0},
            {30, 0},
            {59, 0},
            {32, 0},
            {98, 0},
            {90, 0},
            {107, 1},
            {108, 1},
            {109, 1},
            {110, 1},
            {111, 1},
            {112, 1},
            {113, 1},
            {99, 0}
         };

         for (int i = 0; i < regionLayout.length; i++) {
            int row = i / 9;
            int col = i % 9;
            int regionId = regionLayout[i][0];
            int continentType = Math.min(regionLayout[i][1], CONTINENT_NAMES.length - 1);
            RegionMap.RegionCategory category = CATEGORY_OVERRIDES.getOrDefault(regionId, RegionMap.RegionCategory.NONE);
            this.regionMap.put(i, new RegionMap.RegionInfo(regionId, category, continentType, row, col));
         }
      }

      public RegionMap.RegionInfo getRegionInfo(int gridIndex) {
         return this.regionMap.get(gridIndex);
      }

      public int getRegionAt(double worldX, double worldZ) {
         try {
            int[] gridPos = this.worldToGrid(worldX, worldZ);
            if (this.isValidGridPosition(gridPos[0], gridPos[1])) {
               int index = gridPos[1] * 9 + gridPos[0];
               RegionMap.RegionInfo info = this.regionMap.get(index);
               return info != null ? info.regionId : -1;
            }
         } catch (Exception var8) {
            RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
         }

         return -1;
      }

      public RegionMap.RegionCategory getCategoryAt(double worldX, double worldZ) {
         try {
            int[] gridPos = this.worldToGrid(worldX, worldZ);
            if (this.isValidGridPosition(gridPos[0], gridPos[1])) {
               int index = gridPos[1] * 9 + gridPos[0];
               RegionMap.RegionInfo info = this.regionMap.get(index);
               if (info != null) {
                  return info.category;
               }
            }
         } catch (Exception var8) {
            RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
         }

         return RegionMap.RegionCategory.NONE;
      }

      public String getContinentName(double worldX, double worldZ) {
         try {
            int[] gridPos = this.worldToGrid(worldX, worldZ);
            if (this.isValidGridPosition(gridPos[0], gridPos[1])) {
               int index = gridPos[1] * 9 + gridPos[0];
               RegionMap.RegionInfo info = this.regionMap.get(index);
               if (info != null) {
                  return CONTINENT_NAMES[info.continentType];
               }
            }
         } catch (Exception var8) {
            RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
         }

         return "Unknown";
      }

      public Color getContinentColor(int continentType) {
         return continentType >= 0 && continentType < CONTINENT_COLORS.length ? CONTINENT_COLORS[continentType] : Color.WHITE;
      }

      public String[] getContinentNames() {
         return (String[])CONTINENT_NAMES.clone();
      }

      public Color[] getContinentColors() {
         return (Color[])CONTINENT_COLORS.clone();
      }

      public int[] worldToGrid(double worldX, double worldZ) {
         int gridX = (int)((worldX + 225000.0) / 50000.0);
         int gridZ = (int)((worldZ + 225000.0) / 50000.0);
         return new int[]{gridX, gridZ};
      }

      public double[] worldToCellPosition(double worldX, double worldZ) {
         double cellX = (worldX + 225000.0) % 50000.0 / 50000.0;
         double cellZ = (worldZ + 225000.0) % 50000.0 / 50000.0;
         cellX = Math.max(0.0, Math.min(1.0, cellX));
         cellZ = Math.max(0.0, Math.min(1.0, cellZ));
         return new double[]{cellX, cellZ};
      }

      private boolean isValidGridPosition(int gridX, int gridZ) {
         return gridX >= 0 && gridX < 9 && gridZ >= 0 && gridZ < 9;
      }

      public int getGridCols() {
         return 9;
      }

      public int getGridRows() {
         return 9;
      }

      static {
         CATEGORY_OVERRIDES.put(89, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(90, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(97, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(101, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(103, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(104, RegionMap.RegionCategory.GLITCHED);
         CATEGORY_OVERRIDES.put(4, RegionMap.RegionCategory.MEDIA_BALTOP);
         CATEGORY_OVERRIDES.put(5, RegionMap.RegionCategory.MEDIA_BALTOP);
         CATEGORY_OVERRIDES.put(8, RegionMap.RegionCategory.MEDIA_BALTOP);
         CATEGORY_OVERRIDES.put(30, RegionMap.RegionCategory.MEDIA_BALTOP);
         CATEGORY_OVERRIDES.put(2, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(7, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(28, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(29, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(32, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(34, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(59, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(86, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(88, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(98, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(99, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(109, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(112, RegionMap.RegionCategory.MEDIA_OTHER);
         CATEGORY_OVERRIDES.put(113, RegionMap.RegionCategory.MEDIA_OTHER);
      }
   }

   private class MapRenderContext {
      final GuiGraphicsExtractor graphics;
      final int mapX;
      final int mapY;
      final int cellSize;
      final double transparency;

      MapRenderContext(GuiGraphicsExtractor graphics, int x, int y, int cellSize, double transparency) {
         Objects.requireNonNull(RegionMap.this);
         super();
         this.graphics = graphics;
         this.mapX = x;
         this.mapY = y;
         this.cellSize = Math.max(1, cellSize);
         this.transparency = Math.max(0.1, Math.min(1.0, transparency));
      }

      int getMapWidth() {
         return RegionMap.this.mapData.getGridCols() * this.cellSize;
      }

      int getMapHeight() {
         return RegionMap.this.mapData.getGridRows() * this.cellSize;
      }
   }

   private class PlayerTracker {
      private PlayerTracker() {
         Objects.requireNonNull(RegionMap.this);
         super();
      }

      void renderPlayerPosition(RegionMap.MapRenderContext ctx, Vec3 playerPos, float yaw, SettingColor indicatorColor) {
         if (ctx != null && playerPos != null && indicatorColor != null) {
            try {
               int[] gridPos = RegionMap.this.mapData.worldToGrid(playerPos.x, playerPos.z);
               if (gridPos[0] >= 0 && gridPos[0] < RegionMap.this.mapData.getGridCols() && gridPos[1] >= 0 && gridPos[1] < RegionMap.this.mapData.getGridRows()
                  )
                {
                  double[] cellPos = RegionMap.this.mapData.worldToCellPosition(playerPos.x, playerPos.z);
                  int indicatorX = ctx.mapX + gridPos[0] * ctx.cellSize + (int)(cellPos[0] * (double)ctx.cellSize);
                  int indicatorY = ctx.mapY + gridPos[1] * ctx.cellSize + (int)(cellPos[1] * (double)ctx.cellSize);
                  double rotationAngle = Math.toRadians((double)(-yaw) - 90.0);
                  this.renderDirectionalIndicator(indicatorX, indicatorY, rotationAngle, indicatorColor);
               }
            } catch (Exception var11) {
               RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var11);
            }
         }
      }

      private void renderDirectionalIndicator(int centerX, int centerY, double angle, SettingColor color) {
         try {
            Renderer2D.COLOR.begin();
            Color indicatorCol = new Color(color);
            int arrowSize = 9;
            int tipX = centerX + (int)(Math.cos(angle) * (double)arrowSize);
            int tipY = centerY - (int)(Math.sin(angle) * (double)arrowSize);
            double leftBaseAngle = angle + Math.toRadians(135.0);
            double rightBaseAngle = angle - Math.toRadians(135.0);
            int leftBaseX = centerX + (int)(Math.cos(leftBaseAngle) * (double)arrowSize);
            int leftBaseY = centerY - (int)(Math.sin(leftBaseAngle) * (double)arrowSize);
            int rightBaseX = centerX + (int)(Math.cos(rightBaseAngle) * (double)arrowSize);
            int rightBaseY = centerY - (int)(Math.sin(rightBaseAngle) * (double)arrowSize);
            this.drawTriangleFilled(tipX, tipY, leftBaseX, leftBaseY, rightBaseX, rightBaseY, indicatorCol);
            Renderer2D.COLOR.render();
         } catch (Exception var18) {
            RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var18);
         }
      }

      private void drawTriangleFilled(int x1, int y1, int x2, int y2, int x3, int y3, Color color) {
         if (color != null) {
            int minY = Math.min(y1, Math.min(y2, y3));
            int maxY = Math.max(y1, Math.max(y2, y3));

            for (int scanY = minY; scanY <= maxY; scanY++) {
               int leftX = Integer.MAX_VALUE;
               int rightX = Integer.MIN_VALUE;
               int[] intersections = new int[]{
                  this.getEdgeIntersection(x1, y1, x2, y2, scanY),
                  this.getEdgeIntersection(x2, y2, x3, y3, scanY),
                  this.getEdgeIntersection(x3, y3, x1, y1, scanY)
               };

               for (int intersection : intersections) {
                  if (intersection != Integer.MAX_VALUE) {
                     leftX = Math.min(leftX, intersection);
                     rightX = Math.max(rightX, intersection);
                  }
               }

               if (leftX <= rightX && leftX != Integer.MAX_VALUE) {
                  Renderer2D.COLOR.quad((double)leftX, (double)scanY, (double)(rightX - leftX + 1), 1.0, color);
               }
            }
         }
      }

      private int getEdgeIntersection(int x1, int y1, int x2, int y2, int scanY) {
         if (scanY < Math.min(y1, y2) || scanY > Math.max(y1, y2)) {
            return Integer.MAX_VALUE;
         } else {
            return y1 == y2 ? (x1 + x2) / 2 : x1 + (x2 - x1) * (scanY - y1) / (y2 - y1);
         }
      }
   }

   private static enum RegionCategory {
      NONE("", null),
      GLITCHED("Glitched (no rtp spots)", new Color(190, 60, 220, 255)),
      MEDIA_BALTOP("Good for media / baltop", new Color(70, 130, 220, 255)),
      MEDIA_OTHER("Good for media / other bases", new Color(170, 170, 170, 255));

      final String label;
      final Color color;

      private RegionCategory(String label, Color color) {
         this.label = label;
         this.color = color;
      }

      static RegionMap.RegionCategory[] legendCategories() {
         return new RegionMap.RegionCategory[]{GLITCHED, MEDIA_BALTOP, MEDIA_OTHER};
      }
   }

   private static class RegionInfo {
      final int regionId;
      final RegionMap.RegionCategory category;
      final int continentType;
      final int gridRow;
      final int gridCol;

      RegionInfo(int regionId, RegionMap.RegionCategory category, int continentType, int gridRow, int gridCol) {
         this.regionId = regionId;
         this.category = category;
         this.continentType = continentType;
         this.gridRow = gridRow;
         this.gridCol = gridCol;
      }
   }

   private class RegionRenderer {
      private RegionRenderer() {
         Objects.requireNonNull(RegionMap.this);
         super();
      }

      void renderMapBackground(RegionMap.MapRenderContext ctx) {
         if (ctx != null && RegionMap.this.mapBackgroundColor.get() != null) {
            try {
               Color bgColor = new Color(RegionMap.this.mapBackgroundColor.get());
               bgColor.a = (int)(ctx.transparency * 255.0);
               Renderer2D.COLOR.begin();
               Renderer2D.COLOR.quad((double)ctx.mapX, (double)ctx.mapY, (double)ctx.getMapWidth(), (double)ctx.getMapHeight(), bgColor);
               Renderer2D.COLOR.render();
            } catch (Exception var3) {
               RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var3);
            }
         }
      }

      void renderRegionCells(RegionMap.MapRenderContext ctx, RegionMap.MapDataManager dataManager, boolean legacyMode) {
         if (ctx != null && dataManager != null) {
            try {
               Renderer2D.COLOR.begin();
               int rows = dataManager.getGridRows();
               int cols = dataManager.getGridCols();

               for (int row = 0; row < rows; row++) {
                  for (int col = 0; col < cols; col++) {
                     int index = row * cols + col;
                     RegionMap.RegionInfo regionInfo = dataManager.getRegionInfo(index);
                     if (regionInfo != null) {
                        Color cellColor = null;
                        if (legacyMode) {
                           cellColor = dataManager.getContinentColor(regionInfo.continentType);
                        } else if (regionInfo.category != RegionMap.RegionCategory.NONE) {
                           cellColor = regionInfo.category.color;
                        }

                        if (cellColor != null) {
                           int cellX = ctx.mapX + col * ctx.cellSize;
                           int cellY = ctx.mapY + row * ctx.cellSize;
                           Color fill = new Color(cellColor);
                           fill.a = (int)(ctx.transparency * 255.0);
                           Renderer2D.COLOR.quad((double)(cellX + 1), (double)(cellY + 1), (double)(ctx.cellSize - 2), (double)(ctx.cellSize - 2), fill);
                        }
                     }
                  }
               }

               Renderer2D.COLOR.render();
            } catch (Exception var14) {
               RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var14);
            }
         }
      }

      void renderGridLines(RegionMap.MapRenderContext ctx, SettingColor gridColor) {
         if (ctx != null && gridColor != null) {
            try {
               Renderer2D.COLOR.begin();
               Color lineColor = new Color(gridColor);
               int cols = RegionMap.this.mapData.getGridCols();
               int rows = RegionMap.this.mapData.getGridRows();

               for (int i = 0; i <= cols; i++) {
                  int lineX = ctx.mapX + i * ctx.cellSize;
                  Renderer2D.COLOR.quad((double)lineX, (double)ctx.mapY, 1.0, (double)ctx.getMapHeight(), lineColor);
               }

               for (int i = 0; i <= rows; i++) {
                  int lineY = ctx.mapY + i * ctx.cellSize;
                  Renderer2D.COLOR.quad((double)ctx.mapX, (double)lineY, (double)ctx.getMapWidth(), 1.0, lineColor);
               }

               Renderer2D.COLOR.render();
            } catch (Exception var8) {
               RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var8);
            }
         }
      }

      void renderRegionNumbers(RegionMap.MapRenderContext ctx, RegionMap.MapDataManager dataManager, double textScale) {
         if (ctx != null && dataManager != null) {
            try {
               TextRenderer textRenderer = TextRenderer.get();
               if (textRenderer == null) {
                  return;
               }

               textRenderer.begin(ctx.graphics, textScale, false, true);
               int rows = dataManager.getGridRows();
               int cols = dataManager.getGridCols();

               for (int row = 0; row < rows; row++) {
                  for (int col = 0; col < cols; col++) {
                     int index = row * cols + col;
                     RegionMap.RegionInfo regionInfo = dataManager.getRegionInfo(index);
                     if (regionInfo != null) {
                        int cellX = ctx.mapX + col * ctx.cellSize;
                        int cellY = ctx.mapY + row * ctx.cellSize;
                        String numberText = String.valueOf(regionInfo.regionId);
                        double textWidth = textRenderer.getWidth(numberText) * textScale;
                        double textHeight = textRenderer.getHeight() * textScale;
                        double centeredX = (double)cellX + ((double)ctx.cellSize - textWidth) / 2.0;
                        double centeredY = (double)cellY + ((double)ctx.cellSize - textHeight) / 2.0;
                        textRenderer.render(numberText, centeredX, centeredY, Color.WHITE, false);
                     }
                  }
               }

               textRenderer.end();
            } catch (Exception var23) {
               RegionMap.LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var23);
            }
         }
      }
   }
}
