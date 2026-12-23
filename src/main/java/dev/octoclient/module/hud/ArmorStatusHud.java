package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorStatusHud extends HudModule {
   private final NumberSetting scale = new NumberSetting("Scale", "Icon size", 1.0, 0.7, 2.0, 0.1);
   private final ModeSetting orientation = new ModeSetting("Orientation", "Chip layout", "Horizontal", List.of("Horizontal", "Vertical"));
   private final BooleanSetting showPercent = new BooleanSetting("Percent", "Show durability percentage", true);
   private final BooleanSetting showOffhand = new BooleanSetting("Offhand", "Include the offhand slot", true);
   private final ItemStack[] items = new ItemStack[5];
   private final int[] chipWs = new int[5];
   private final String[] percents = new String[5];
   private final int[] cachedDamage = new int[5];
   private final int[] cachedMax = new int[5];
   private final boolean[] percentValid = new boolean[5];
   private float appearAnim;

   public ArmorStatusHud() {
      super("Armor Status", "Armor durability at a glance", 'A');
      this.addSetting(this.scale);
      this.addSetting(this.orientation);
      this.addSetting(this.showPercent);
      this.addSetting(this.showOffhand);
      this.x = 70.0F;
      this.y = 130.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.player() != null) {
         this.appearAnim = Anim.approach(this.appearAnim, 1.0F, 0.4F, tickDelta);
         int alpha = (int)(Anim.clamp01(this.appearAnim) * 255.0F);
         float s = this.scale.getFloat();
         int iconSize = (int)(16.0F * s);
         int chipH = iconSize + 8;
         int chipPad = 6;
         int gap = 3;
         int pad = 4;
         this.items[0] = ctx.getArmor(EquipmentSlot.HEAD);
         this.items[1] = ctx.getArmor(EquipmentSlot.CHEST);
         this.items[2] = ctx.getArmor(EquipmentSlot.LEGS);
         this.items[3] = ctx.getArmor(EquipmentSlot.FEET);
         this.items[4] = this.showOffhand.isEnabled() ? ctx.getOffhand() : ItemStack.EMPTY;
         int shown = 0;

         for (int i = 0; i < this.items.length; i++) {
            if (!this.items[i].isEmpty()) {
               this.items[shown++] = this.items[i];
            }
         }

         if (shown == 0) {
            this.appearAnim = Anim.approach(this.appearAnim, 0.0F, 0.4F, tickDelta);
         } else {
            int totalMain = 0;

            for (int ix = 0; ix < shown; ix++) {
               String pct = this.percentText(this.items[ix], ix);
               int w = pad * 2 + iconSize + (pct.isEmpty() ? 0 : chipPad + ctx.textWidth(pct));
               this.chipWs[ix] = w;
               totalMain += w + gap;
            }

            totalMain -= gap;
            boolean horizontal = !"Vertical".equals(this.orientation.getValue());
            int width;
            int height;
            if (horizontal) {
               width = totalMain + pad * 2;
               height = chipH + pad * 2;
            } else {
               width = this.chipWs[0] + pad * 2;
               height = shown * (chipH + gap) - gap + pad * 2;
            }

            this.width = (float)width;
            this.height = (float)height;
            this.drawPanel(ctx, (int)this.x, (int)this.y, width, height, 7, 9344964, 0.94F, 0.0F, 70);
            float cx = this.x + (float)pad;
            float cy = this.y + (float)pad;

            for (int ix = 0; ix < shown; ix++) {
               ItemStack stack = this.items[ix];
               Draw.shapeF(ctx.gfx, (float)cx, (float)cy, (float)this.chipWs[ix], (float)chipH, 3.5F, Theme.withAlpha(PX_PANEL_TINT, (int)(0.8F * (float)alpha)));
               ctx.outline(cx, cy, cx + (float)this.chipWs[ix], cy + (float)chipH, Theme.withAlpha(PX_VIOLET, (int)(0.35F * (float)alpha)));
               ctx.drawItem(stack, cx + (float)pad, cy + 4.0F);
               String pct = this.percents[ix];
               if (!pct.isEmpty()) {
                  int pctX = (int)(cx + (float)pad + (float)iconSize + (float)chipPad);
                  pxText(ctx, pct, (float)pctX, cy + (float)(chipH - ctx.textHeight()) / 2.0F + 1.0F, Theme.withAlpha(durabilityColor(stack), alpha));
               }

               if (horizontal) {
                  cx += (float)(this.chipWs[ix] + gap);
               } else {
                  cy += (float)(chipH + gap);
               }
            }
         }
      }
   }

   private String percentText(ItemStack stack, int slot) {
      int max = stack.getMaxDamage();
      if (this.showPercent.isEnabled() && max > 0) {
         int damage = stack.getDamageValue();
         if (this.percentValid[slot] && damage == this.cachedDamage[slot] && max == this.cachedMax[slot]) {
            return this.percents[slot];
         } else {
            this.cachedDamage[slot] = damage;
            this.cachedMax[slot] = max;
            this.percentValid[slot] = true;
            int pct = Math.round(100.0F * (float)(max - damage) / (float)max);
            this.percents[slot] = pct + "%";
            return this.percents[slot];
         }
      } else {
         return "";
      }
   }

   private static int durabilityColor(ItemStack stack) {
      int max = stack.getMaxDamage();
      if (max <= 0) {
         return PX_TEXT;
      } else {
         int pct = Math.round(100.0F * (float)(max - stack.getDamageValue()) / (float)max);
         if (pct > 60) {
            return PX_TEXT;
         } else {
            return pct > 25 ? PX_VIOLET : PX_PINK;
         }
      }
   }
}
