package dev.octoclient.module.hud;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

public class PotionHud extends HudModule {
   private final ModeSetting sort = new ModeSetting("Sort By", "Effect ordering", "Default", List.of("Default", "Name", "Duration"));
   private final ModeSetting view = new ModeSetting("View", "HUD layout", "Cards", List.of("Cards", "Compact"));
   private final BooleanSetting showIcon = new BooleanSetting("Icons", "Show potion icons", true);
   private final NumberSetting maxEffects = new NumberSetting("Max Effects", "Maximum visible effects", 5.0, 1.0, 20.0, 1.0);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Use compact spacing around the effect list", true);
   private final NumberSetting fixedWidth = new NumberSetting("Width", "Minimum panel width", 0.0, 0.0, 500.0, 1.0);
   private final NumberSetting fixedHeight = new NumberSetting("Height", "Minimum panel height", 0.0, 0.0, 500.0, 1.0);
   private final BooleanSetting showTime = new BooleanSetting("Show Time", "Show remaining effect durations", true);
   private final BooleanSetting hideVanillaPotionStatus = new BooleanSetting("Hide Vanilla Potion Status", "Hide Minecraft's duplicate effect list", false);
   private final BooleanSetting showBackground = new BooleanSetting("Show Background", "Show the effect panel and row backgrounds", true);
   private final BooleanSetting dontShiftInventory = new BooleanSetting("Don't Shift Inventory", "Hide vanilla effect icons while the inventory is open", false);
   private final BooleanSetting dontShowInInventory = new BooleanSetting("Don't Show in Inventory", "Hide this widget while the inventory is open", false);
   private float appearAnim;

   public PotionHud() {
      super("Potion Status", "Active effects with timers", 'P');
      this.addSetting(this.sort);
      this.addSetting(this.view);
      this.addSetting(this.showIcon);
      this.addSetting(this.maxEffects);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.fixedWidth);
      this.addSetting(this.fixedHeight);
      this.addSetting(this.showTime);
      this.addSetting(this.hideVanillaPotionStatus);
      this.addSetting(this.showBackground);
      this.addSetting(this.dontShiftInventory);
      this.addSetting(this.dontShowInInventory);
      this.x = 180.0F;
      this.y = 30.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      if (mc.player != null) {
         if (this.dontShowInInventory.isEnabled() && mc.gui.screen() instanceof InventoryScreen) {
            this.width = 0.0F;
            this.height = 0.0F;
         } else {
            List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
            if (effects.isEmpty()) {
               this.appearAnim = Anim.approach(this.appearAnim, 0.0F, 0.4F, tickDelta);
            } else {
               if (this.sort.getValue().equals("Name")) {
                  effects.sort(Comparator.comparing(e -> e.getEffect().value().getDisplayName().getString()));
               } else if (this.sort.getValue().equals("Duration")) {
                  effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));
               }

               if (effects.size() > this.maxEffects.getInt()) {
                  effects = effects.subList(0, this.maxEffects.getInt());
               }

               this.appearAnim = Anim.approach(this.appearAnim, 1.0F, 0.4F, tickDelta);
               if (this.view.getValue().equals("Compact")) {
                  this.renderCompact(ctx, effects);
               } else {
                  int iconSize = 16;
                  int chipH = this.showTime.isEnabled() ? 22 : 14;
                  int chipPad = 6;
                  int gap = 3;
                  int pad = this.dynamicPadding.isEnabled() ? 4 : 0;
                  int maxTextW = 0;

                  for (MobEffectInstance effect : effects) {
                     String label = name(effect);
                     if (this.showTime.isEnabled()) {
                        label = label + " " + duration(effect);
                     }

                     maxTextW = Math.max(maxTextW, ctx.textWidth(label));
                  }

                  int panelW = pad * 2 + (this.showIcon.isEnabled() ? iconSize + chipPad : 0) + maxTextW + chipPad * 2;
                  int panelH = pad * 2 + effects.size() * (chipH + gap) - gap;
                  panelW = Math.max(panelW, this.fixedWidth.getInt());
                  panelH = Math.max(panelH, this.fixedHeight.getInt());
                  this.width = (float)panelW;
                  this.height = (float)panelH;
                  int alpha = (int)(Anim.clamp01(this.appearAnim) * 255.0F);
                  if (this.showBackground.isEnabled()) {
                     this.drawPanel(ctx, (int)this.x, (int)this.y, panelW, panelH, 7, 9344964, 0.94F, 0.0F, 70);
                  }

                  float cy = this.y + (float)pad;

                  for (MobEffectInstance effect : effects) {
                     int chipX = (int)this.x + pad;
                     if (this.showBackground.isEnabled()) {
                        Draw.roundedRect(ctx.gfx, chipX, (int)cy, panelW - pad * 2, chipH, 8, Theme.withAlpha(PX_PANEL_TINT, (int)(0.8F * (float)alpha)));
                        ctx.outline((float)chipX, cy, (float)(chipX + panelW - pad * 2), cy + (float)chipH, Theme.withAlpha(PX_VIOLET, (int)(0.35F * (float)alpha)));
                     }

                     float tx = (float)(chipX + chipPad);
                     if (this.showIcon.isEnabled()) {
                        int glow = switch (effect.getEffect().value().getCategory()) {
                           case BENEFICIAL -> 1429963510;
                           case HARMFUL -> 1441743940;
                           default -> 1436787619;
                        };
                        int iconX = chipX + 3;
                        int iconY = (int)cy + 3;
                        Draw.roundedRect(ctx.gfx, iconX, iconY, iconSize, iconSize, 4, Theme.withAlpha(glow, alpha));
                        ctx.drawEffectIcon(effect.getEffect(), (float)iconX, (float)iconY, (float)iconSize);
                        tx = (float)(iconX + iconSize + chipPad);
                     }
                     int nameColor = switch (effect.getEffect().value().getCategory()) {
                        case BENEFICIAL -> PX_TEXT;
                        case HARMFUL -> PX_PINK;
                        default -> PX_LABEL;
                     };
                     pxText(ctx, name(effect), tx, cy + 3.0F, Theme.withAlpha(nameColor, alpha));
                     if (this.showTime.isEnabled()) {
                        pxText(ctx, duration(effect), tx, cy + 12.0F, Theme.withAlpha(PX_LABEL, alpha));
                     }

                     cy += (float)(chipH + gap);
                  }
               }
            }
         }
      }
   }

   private void renderCompact(HudDrawContext ctx, List<MobEffectInstance> effects) {
      int iconSize = this.showIcon.isEnabled() ? 12 : 0;
      int rowHeight = 14;
      int pad = this.dynamicPadding.isEnabled() ? 5 : 0;
      int maxTextW = effects.stream()
         .mapToInt(effectx -> ctx.textWidth(this.showTime.isEnabled() ? name(effectx) + " " + duration(effectx) : name(effectx)))
         .max()
         .orElse(0);
      int panelW = pad * 2 + iconSize + (iconSize > 0 ? 4 : 0) + maxTextW;
      int panelH = pad * 2 + effects.size() * rowHeight;
      panelW = Math.max(panelW, this.fixedWidth.getInt());
      panelH = Math.max(panelH, this.fixedHeight.getInt());
      this.width = (float)panelW;
      this.height = (float)panelH;
      if (this.showBackground.isEnabled()) {
         this.drawPanel(ctx, (int)this.x, (int)this.y, panelW, panelH, 7, 9344964, 0.94F, 0.0F, 70);
      }

      for (int i = 0; i < effects.size(); i++) {
         MobEffectInstance effect = effects.get(i);
         int rowY = (int)this.y + pad + i * rowHeight;
         int textX = (int)this.x + pad;
         if (this.showIcon.isEnabled()) {
            ctx.drawEffectIcon(effect.getEffect(), (float)textX, (float)rowY, (float)iconSize);
            textX += iconSize + 4;
         }
         int color = switch (effect.getEffect().value().getCategory()) {
            case BENEFICIAL -> PX_TEXT;
            case HARMFUL -> PX_PINK;
            default -> PX_LABEL;
         };
         String text = this.showTime.isEnabled() ? name(effect) + " " + duration(effect) : name(effect);
         pxText(ctx, text, (float)textX, (float)rowY, color);
      }
   }

   public static boolean shouldHideVanillaStatus() {
      PotionHud module = PotionHud.ModuleManagerLookup.get();
      return module != null
         && module.isEnabled()
         && (
            module.hideVanillaPotionStatus.isEnabled()
               || module.dontShiftInventory.isEnabled() && Minecraft.getInstance().gui.screen() instanceof InventoryScreen
         );
   }

   private static String name(MobEffectInstance effect) {
      Component base = effect.getEffect().value().getDisplayName();
      int amp = effect.getAmplifier();
      return amp >= 1 && amp <= 9 ? base.getString() + " " + Component.translatable("enchantment.level." + (amp + 1)).getString() : base.getString();
   }

   private static String duration(MobEffectInstance effect) {
      Minecraft mc = Minecraft.getInstance();
      float tickrate = mc.level != null ? mc.level.tickRateManager().tickrate() : 20.0F;
      return MobEffectUtil.formatDuration(effect, 1.0F, tickrate).getString();
   }

   private static final class ModuleManagerLookup {
      private static PotionHud get() {
         return ModuleManager.get().byName("Potion Status", PotionHud.class).orElse(null);
      }
   }
}
