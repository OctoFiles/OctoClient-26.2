package dev.octoclient.module.hud;

import dev.octoclient.mixin.FoodDataAccessor;
import dev.octoclient.module.setting.BooleanSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;

public class SaturationHud extends HudModule {
   private final BooleanSetting label = new BooleanSetting("Label", "Show the SAT prefix", true);
   private final BooleanSetting tooltipInfo = new BooleanSetting("Show Tooltip Info", "Show food-item nutrition details in this HUD", false);
   private final BooleanSetting showSaturation = new BooleanSetting("Show Saturation", "Show the current saturation value", true);
   private final BooleanSetting showExhaustion = new BooleanSetting("Show Exhaustion", "Show current exhaustion", false);
   private final BooleanSetting showRestoredHealth = new BooleanSetting(
      "Show Restored Health", "Show estimated health regeneration potential from held food", false
   );
   private final BooleanSetting showRestoredHunger = new BooleanSetting("Show Restored Hunger", "Show hunger restored by held food", false);
   private final BooleanSetting foodBarOverlay = new BooleanSetting(
      "Food Bar Overlay", "AppleSkin-style preview of the hunger and saturation a held food restores", true
   );

   public SaturationHud() {
      super("Saturation", "Hunger and saturation", 'H');
      this.x = 4.0F;
      this.y = 4.0F;
      this.addSetting(this.label);
      this.addSetting(this.tooltipInfo);
      this.addSetting(this.showSaturation);
      this.addSetting(this.showExhaustion);
      this.addSetting(this.showRestoredHealth);
      this.addSetting(this.showRestoredHunger);
      this.addSetting(this.foodBarOverlay);
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      LocalPlayer player = ctx.player();
      if (player != null) {
         FoodData food = player.getFoodData();
         List<String> parts = new ArrayList<>();
         if (this.showSaturation.isEnabled()) {
            parts.add(String.format(Locale.ROOT, "SAT %.1f", food.getSaturationLevel()));
         }

         if (this.showExhaustion.isEnabled() && food instanceof FoodDataAccessor accessor) {
            parts.add(String.format(Locale.ROOT, "EXH %.1f", accessor.octoclient$getExhaustionLevel()));
         }

         FoodProperties heldFood = player.getMainHandItem().get(DataComponents.FOOD);
         if (this.tooltipInfo.isEnabled() && heldFood != null) {
            parts.add(String.format(Locale.ROOT, "Food +%d, sat %.1f", heldFood.nutrition(), heldFood.saturation() * (float)heldFood.nutrition() * 2.0F));
         }

         if (this.showRestoredHunger.isEnabled() && heldFood != null) {
            parts.add("+" + heldFood.nutrition() + " hunger");
         }

         if (this.showRestoredHealth.isEnabled()) {
            float potential = heldFood == null ? 0.0F : Math.min(Math.max(0.0F, 20.0F - player.getHealth()), (float)heldFood.nutrition() / 6.0F);
            parts.add(String.format(Locale.ROOT, "Heal ~%.1f", potential));
         }

         String extra = parts.isEmpty() ? null : String.join(" · ", parts);
         String fullLabel;
         if (this.label.isEnabled()) {
            fullLabel = extra == null ? "HUN" : "HUN · " + extra;
         } else {
            fullLabel = extra;
         }

         this.pxStat(ctx, "drop", Integer.toString(food.getFoodLevel()), fullLabel, PX_TEXT);
         this.drawFoodBarOverlay(ctx);
      }
   }

   private void drawFoodBarOverlay(HudDrawContext ctx) {
      LocalPlayer player = ctx.player();
      if (player != null && !player.isCreative() && !player.isSpectator()) {
         FoodData food = player.getFoodData();
         int hunger = food.getFoodLevel();
         float saturation = food.getSaturationLevel();
         int right = ctx.screenWidth / 2 + 91;
         int y = ctx.screenHeight - 39;
         if (this.showSaturation.isEnabled() && saturation > 0.01F) {
            int points = (int)Math.ceil((double)Math.min(20.0F, saturation));

            for (int k = 0; k < points; k++) {
               int icon = k / 2;
               int x = right - icon * 8 - 9;
               boolean rightHalf = k % 2 == 0;
               int px = rightHalf ? x + 4 : x + 1;
               this.screenFill(ctx, (float)px, (float)(y + 5), (float)(px + 3), (float)(y + 8), -856243131);
            }
         }

         if (this.foodBarOverlay.isEnabled()) {
            FoodProperties held = player.getMainHandItem().get(DataComponents.FOOD);
            if (held == null) {
               held = player.getOffhandItem().get(DataComponents.FOOD);
            }

            if (held != null) {
               float flash = 0.62F + 0.28F * (float)Math.sin((double)System.currentTimeMillis() / 190.0);
               int alpha = Math.round(flash * 255.0F);
               int restoreHunger = Math.max(0, Math.min(held.nutrition(), 20 - hunger));
               float restoreSaturation = held.saturation() * (float)held.nutrition() * 2.0F;

               for (int k = 0; k < restoreHunger; k++) {
                  int point = hunger + k;
                  if (point >= 20) {
                     break;
                  }

                  int icon = point / 2;
                  int x = right - icon * 8 - 9;
                  boolean rightHalf = point % 2 == 0;
                  int px = rightHalf ? x + 4 : x + 1;
                  this.screenFill(ctx, (float)px, (float)(y + 1), (float)(px + 3), (float)(y + 8), alpha << 24 | 16777215);
               }

               int satPoints = Math.max(0, Math.round(restoreSaturation));

               for (int k = 0; k < satPoints; k++) {
                  int point = (int)Math.floor((double)saturation) + k;
                  if (point < 0 || point >= 20) {
                     break;
                  }

                  int icon = point / 2;
                  int x = right - icon * 8 - 9;
                  this.screenFill(ctx, (float)(x + 1), (float)(y + 6), (float)(x + 8), (float)(y + 8), alpha << 24 | 16172101);
               }
            }
         }
      }
   }

   private void screenFill(HudDrawContext ctx, float x1, float y1, float x2, float y2, int argb) {
      float s = this.sizeSetting().getFloat();
      if (!(s <= 0.01F)) {
         float ax = this.x;
         float ay = this.y;
         ctx.fill(ax + (x1 - ax) / s, ay + (y1 - ay) / s, ax + (x2 - ax) / s, ay + (y2 - ay) / s, argb);
      }
   }
}
