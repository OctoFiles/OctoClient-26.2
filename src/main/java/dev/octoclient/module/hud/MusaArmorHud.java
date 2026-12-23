package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class MusaArmorHud extends HudModule {
   private final BooleanSetting showWidget = new BooleanSetting("Show Widget", "Render the armor HUD", true);
   private final BooleanSetting durability = new BooleanSetting("Durability", "Show item durability", true);
   private final BooleanSetting showIcons = new BooleanSetting("Show Icons", "Show equipment item icons", true);
   private final BooleanSetting stickyHud = new BooleanSetting("Sticky HUD", "Keep all equipment slots visible when empty", false);
   private final ModeSetting style = new ModeSetting("Style", "Show durability as text or a bar", "Percent", List.of("Percent", "Bar", "Icon"));
   private final ModeSetting orientation = new ModeSetting("Orientation", "Arrange item cards", "Horizontal", List.of("Horizontal", "Vertical"));
   private final ColorSetting barColor = new ColorSetting("Bar Color", "Durability bar color", -12397678);

   public MusaArmorHud() {
      super("Musa's Armor HUD", "Alternative armor and held-item status display", 'M');
      this.addSetting(this.showWidget);
      this.addSetting(this.durability);
      this.addSetting(this.showIcons);
      this.addSetting(this.stickyHud);
      this.addSetting(this.style);
      this.addSetting(this.orientation);
      this.addSetting(this.barColor);
      this.x = 70.0F;
      this.y = 175.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (this.showWidget.isEnabled()) {
         if (ctx.player() != null) {
            ItemStack[] slots = new ItemStack[]{
               ctx.getArmor(EquipmentSlot.HEAD),
               ctx.getArmor(EquipmentSlot.CHEST),
               ctx.getArmor(EquipmentSlot.LEGS),
               ctx.getArmor(EquipmentSlot.FEET),
               ctx.getMainHand()
            };
            List<ItemStack> shown = new ArrayList<>();
            if (this.stickyHud.isEnabled()) {
               shown.addAll(List.of(slots));
            } else {
               for (ItemStack stack : slots) {
                  if (!stack.isEmpty()) {
                     shown.add(stack);
                  }
               }
            }

            if (shown.isEmpty()) {
               this.width = 64.0F;
               this.height = 28.0F;
            } else {
               int icon = 16;
               int cardWidth = 28;
               int cardHeight = 34;
               int gap = 3;
               boolean horizontal = this.orientation.getValue().equals("Horizontal");
               this.width = horizontal ? (float)(shown.size() * (cardWidth + gap) - gap) : (float)cardWidth;
               this.height = horizontal ? (float)cardHeight : (float)(shown.size() * (cardHeight + gap) - gap);
               this.drawPanel(ctx, (int)this.x, (int)this.y, (int)this.width, (int)this.height, 7, 9344964, 0.94F, 0.0F, 70);

               for (int i = 0; i < shown.size(); i++) {
                  ItemStack stackx = shown.get(i);
                  int cardX = (int)this.x + (horizontal ? i * (cardWidth + gap) : 0);
                  int cardY = (int)this.y + (horizontal ? 0 : i * (cardHeight + gap));
                  int itemX = cardX + (cardWidth - icon) / 2;
                  if (this.showIcons.isEnabled()) {
                     ctx.drawItem(stackx, (float)itemX, (float)(cardY + 1));
                  }

                  if (this.durability.isEnabled() && this.style.getValue().equals("Percent") && stackx.getMaxDamage() > 0) {
                     int remaining = Math.max(0, stackx.getMaxDamage() - stackx.getDamageValue());
                     int percent = Math.round((float)remaining * 100.0F / (float)stackx.getMaxDamage());
                     String label = percent + "%";
                     pxText(
                        ctx, label, (float)cardX + (float)(cardWidth - ctx.textWidth(label)) / 2.0F, (float)(cardY + icon + 2), this.barColor.getValue()
                     );
                  } else if (this.durability.isEnabled() && this.style.getValue().equals("Bar") && stackx.getMaxDamage() > 0) {
                     int barX = cardX + 4;
                     int barY = cardY + cardHeight - 6;
                     int barWidth = cardWidth - 8;
                     float fraction = (float)Math.max(0, stackx.getMaxDamage() - stackx.getDamageValue()) / (float)stackx.getMaxDamage();
                     ctx.fill((float)barX, (float)barY, (float)(barX + barWidth), (float)(barY + 3), -1440471503);
                     ctx.fill((float)barX, (float)barY, (float)(barX + Math.round((float)barWidth * fraction)), (float)(barY + 3), this.barColor.getValue());
                  }
               }
            }
         }
      }
   }
}
