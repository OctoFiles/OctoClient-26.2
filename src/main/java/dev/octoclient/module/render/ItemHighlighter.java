package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public class ItemHighlighter extends Module {
   private static ItemHighlighter instance;
   private final TextSetting query = new TextSetting("Search", "Highlight items matching this text", "", 64);
   private final ModeSetting searchIn = new ModeSetting("Search In", "Match item name, identifier, or both", "Both", List.of("Name", "ID", "Both"));
   private final ColorSetting color = new ColorSetting("Highlight Color", "Inventory slot outline color", -14249);

   public ItemHighlighter() {
      super("Item Highlighter", "Highlight matching items in inventory screens", 'H');
      this.addSetting(this.query);
      this.addSetting(this.searchIn);
      this.addSetting(this.color);
      instance = this;
   }

   public static boolean shouldHighlight(ItemStack stack) {
      if (instance != null && instance.isEnabled() && !stack.isEmpty()) {
         String text = instance.query.getValue().trim().toLowerCase(Locale.ROOT);
         if (text.isEmpty()) {
            return false;
         } else {
            boolean nameMatch = stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text);
            boolean idMatch = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT).contains(text);
            String var4 = instance.searchIn.getValue();

            return switch (var4) {
               case "Name" -> nameMatch;
               case "ID" -> idMatch;
               default -> nameMatch || idMatch;
            };
         }
      } else {
         return false;
      }
   }

   public static int highlightColor() {
      return instance == null ? -14249 : instance.color.getValue();
   }
}
