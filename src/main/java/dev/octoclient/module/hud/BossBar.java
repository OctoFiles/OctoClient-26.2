package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Draw;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;

public class BossBar extends HudModule {
   private static final int BAR_WIDTH = 182;
   private static final int BAR_HEIGHT = 5;
   private static final int TEXT_HEIGHT = 9;
   private static final int ENTRY_HEIGHT = 19;
   private static final int PAD = 4;
   private static final float PREVIEW_PROGRESS = 0.7F;
   private static BossBar instance;
   private static List<BossEvent> snapshot = List.of();
   private static BossEvent previewEntry;
   private final BooleanSetting hideBossBar = new BooleanSetting("Hide Boss Bar", "Hide both the vanilla bar and this widget", false);
   private final BooleanSetting showText = new BooleanSetting("Text", "Show the boss name", true);
   private final BooleanSetting healthBar = new BooleanSetting("Health Bar", "Show the health bar", true);
   private final ModeSetting textAlignment = new ModeSetting(
      "Text Alignment", "Where the name sits inside the bar width", "Center", List.of("Auto", "Left", "Center", "Right")
   );
   private final BooleanSetting vanillaBarLimit = new BooleanSetting("Vanilla Bar Limit", "Show only as many bars as vanilla would fit", true);
   private final NumberSetting maxBossBars = new NumberSetting("Max Boss Bars", "Bars shown when the vanilla limit is off", 3.0, 1.0, 20.0, 1.0);

   public BossBar() {
      super("Boss Bar", "Draws boss bars as a HUD widget", 'B');
      this.addSetting(this.hideBossBar);
      this.addSetting(this.showText);
      this.addSetting(this.healthBar);
      this.addSetting(this.textAlignment);
      this.addSetting(this.vanillaBarLimit);
      this.addSetting(this.maxBossBars);
      this.x = 4.0F;
      this.y = 6.0F;
      this.width = 182.0F;
      this.height = 19.0F;
      instance = this;
   }

   public static boolean hideVanilla() {
      return instance != null && instance.isEnabled();
   }

   public static void updateSnapshot(Collection<? extends BossEvent> events) {
      if (events.isEmpty()) {
         if (!snapshot.isEmpty()) {
            snapshot = List.of();
         }
      } else {
         snapshot = new ArrayList<>(events);
      }
   }

   private List<BossEvent> displayed() {
      if (snapshot.isEmpty() && HudModule.isEditorPreview()) {
         if (previewEntry == null) {
            previewEntry = new BossBar.PreviewBar("Ender Dragon", 0.7F);
         }

         return List.of(previewEntry);
      } else {
         int limit = this.barLimit();
         return snapshot.size() <= limit ? snapshot : snapshot.subList(0, limit);
      }
   }

   private int barLimit() {
      return !this.vanillaBarLimit.isEnabled() ? this.maxBossBars.getInt() : Math.max(1, (Math.max(1, screenHeightOf() / 3) - 12 + 19 - 1) / 19);
   }

   private static int screenHeightOf() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getWindow() == null ? 240 : mc.getWindow().getGuiScaledHeight();
   }

   private int resolvedAlignment() {
      String mode = this.textAlignment.getValue();
      if (!"Auto".equals(mode)) {
         return "Left".equals(mode) ? 0 : ("Right".equals(mode) ? 2 : 1);
      } else {
         float center = this.x + 91.0F;
         float screenCenter = (float)screenWidth() / 2.0F;
         if (center < screenCenter - 1.0F) {
            return 0;
         } else {
            return center > screenCenter + 1.0F ? 2 : 1;
         }
      }
   }

   private static int screenWidth() {
      Minecraft mc = Minecraft.getInstance();
      return mc.getWindow() == null ? 320 : mc.getWindow().getGuiScaledWidth();
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      List<BossEvent> entries = this.displayed();
      if (!entries.isEmpty() && (!this.hideBossBar.isEnabled() || HudModule.isEditorPreview())) {
         int contentHeight = Math.max(entries.size(), 1) * 19;
         this.width = 190.0F;
         this.height = (float)(contentHeight + 8);
         this.pxPanel(ctx, (int)this.x - 4, (int)this.y - 4, 190, contentHeight + 8);
         int alignment = this.resolvedAlignment();
         boolean text = this.showText.isEnabled();
         boolean bar = this.healthBar.isEnabled();

         for (int i = 0; i < entries.size(); i++) {
            BossEvent entry = entries.get(i);
            int top = (int)this.y + i * 19;
            if (text) {
               String name = entry.getName().getString();
               int textWidth = ctx.textWidth(name);

               int tx = switch (alignment) {
                  case 0 -> (int)this.x;
                  case 2 -> (int)this.x + 182 - textWidth;
                  default -> (int)this.x + (182 - textWidth) / 2;
               };
               pxText(ctx, name, (float)tx, (float)top, PX_TEXT);
            }

            if (bar) {
               this.drawBar(ctx, (int)this.x, top + 9, entry);
            }
         }
      }
   }

   private void drawBar(HudDrawContext ctx, int barX, int barY, BossEvent entry) {
      Draw.roundedRect(ctx.gfx, barX, barY, 182, 5, 2, PX_DIVIDER);
      int filled = Math.round(Math.max(0.0F, Math.min(1.0F, entry.getProgress())) * 182.0F);
      if (filled > 0) {
         Draw.roundedRect(ctx.gfx, barX, barY, filled, 5, 2, barColor(entry));
      }

      ctx.outline((float)barX, (float)barY, (float)(barX + 182), (float)(barY + 5), PX_DIVIDER);
   }

   private static int barColor(BossEvent entry) {
      if (entry.getColor() == null) {
         return -251658241;
      } else {
         return switch (entry.getColor()) {
            case PINK -> -251701761;
            case BLUE -> -262842881;
            case RED -> -251701931;
            case GREEN -> -262799531;
            case YELLOW -> -251658411;
            case PURPLE -> -257294166;
            case WHITE -> -251658241;
         };
      }
   }

   private static final class PreviewBar extends BossEvent {
      private PreviewBar(String name, float progress) {
         super(new UUID(0L, 0L), Component.literal(name), BossBarColor.RED, BossBarOverlay.PROGRESS);
         this.setProgress(progress);
      }
   }
}
