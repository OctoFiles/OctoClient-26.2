package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemCounterHud extends HudModule {
   private final TextSetting searchItem = new TextSetting("Search Item", "Search by item name or registry ID", "minecraft:ender_pearl", 128);
   private final BooleanSetting includeEquipment = new BooleanSetting("Include Equipment", "Count armor and offhand slots", true);
   private final ModeSetting display = new ModeSetting("Display", "Show an item icon or name", "Icon and Count", List.of("Icon and Count", "Name and Count"));
   private final ColorSetting color = new ColorSetting("Color", "Counter text color", -1);
   private String lastSearch;
   private Item cachedItem;

   public ItemCounterHud() {
      super("Item Counter", "Count a selected item across your inventory", 'I');
      this.addSetting(this.searchItem);
      this.addSetting(this.includeEquipment);
      this.addSetting(this.display);
      this.addSetting(this.color);
      this.x = 10.0F;
      this.y = 320.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      String query = this.searchItem.getValue().trim();
      if (!query.equals(this.lastSearch)) {
         this.cachedItem = findItem(query);
         this.lastSearch = query;
      }

      Item item = this.cachedItem;
      if (item == null) {
         this.chip(ctx, query.isEmpty() ? "Search for an item" : "No matching item", PX_PINK);
      } else {
         ItemStack target = item.getDefaultInstance();
         int count = 0;
         if (ctx.player() != null) {
            for (ItemStack stack : ctx.player().getInventory().getNonEquipmentItems()) {
               if (!stack.isEmpty() && stack.is(item)) {
                  count += stack.getCount();
               }
            }

            if (this.includeEquipment.isEnabled()) {
               for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND)) {
                  ItemStack stackx = ctx.player().getItemBySlot(slot);
                  if (!stackx.isEmpty() && stackx.is(item)) {
                     count += stackx.getCount();
                  }
               }
            }
         }

         boolean showName = this.display.getValue().equals("Name and Count");
         if (showName) {
            String name = target.getHoverName().getString();
            this.pxStat(ctx, "box", name, "Count: " + count, PX_TEXT);
         } else {
            String value = "Count: " + count;
            int panelWidth = 24 + ctx.textWidth(value) + 7;
            this.width = (float)panelWidth;
            this.height = 20.0F;
            this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, 20);
            ctx.drawItem(target, this.x + 5.0F, this.y + 2.0F);
            pxText(ctx, value, this.x + 24.0F, this.y + 5.5F, PX_TEXT);
         }
      }
   }

   private static Item findItem(String query) {
      if (query.isEmpty()) {
         return null;
      } else {
         Identifier identifier = Identifier.tryParse(query);
         if (identifier != null && BuiltInRegistries.ITEM.containsKey(identifier)) {
            return BuiltInRegistries.ITEM.getValue(identifier);
         } else {
            String normalized = query.toLowerCase(Locale.ROOT);

            for (Item candidate : BuiltInRegistries.ITEM) {
               Identifier id = BuiltInRegistries.ITEM.getKey(candidate);
               if (id != null
                  && (
                     id.getPath().equalsIgnoreCase(normalized)
                        || id.toString().equalsIgnoreCase(normalized)
                        || candidate.getDefaultInstance().getHoverName().getString().toLowerCase(Locale.ROOT).contains(normalized)
                  )) {
                  return candidate;
               }
            }

            return null;
         }
      }
   }
}
