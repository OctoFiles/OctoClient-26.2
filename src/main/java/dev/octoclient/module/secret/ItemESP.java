package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;

public class ItemESP extends Module implements Module.WorldRenderable {
   private final NumberSetting range = new NumberSetting("range", "Maximum distance.", 48.0, 1.0, 128.0, 1.0);
   private final NumberSetting fill = new NumberSetting("fill", "Fill opacity.", 25.0, 0.0, 100.0, 1.0);
   private final BooleanSetting showNames = new BooleanSetting("show-names", "Labels the item and its stack size.", true);
   private final BooleanSetting tracers = new BooleanSetting("tracers", "Draws a line to each item.", false);
   private final ColorSetting color = new ColorSetting("color", "Item color.", -11141291);

   public ItemESP() {
      super("ItemESP", "Highlights dropped items on the ground.", 'I');
      this.addSetting(this.range);
      this.addSetting(this.fill);
      this.addSetting(this.showNames);
      this.addSetting(this.tracers);
      this.addSetting(this.color);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         double max = this.range.getValue();

         for (ItemEntity item : client.level.getEntitiesOfClass(ItemEntity.class, client.player.getBoundingBox().inflate(max))) {
            if (item.isAlive() && !(client.player.distanceToSqr(item) > max * max)) {
               int colorValue = this.color.getValue();
               Viz.box(item.getBoundingBox().inflate(0.05), colorValue, 1.0F, (int)Math.round(this.fill.getValue() / 100.0 * 255.0));
               if (this.showNames.isEnabled()) {
                  Viz.label(
                     item.getBoundingBox().getCenter().add(0.0, 0.4, 0.0),
                     item.getItem().getHoverName().getString() + (item.getItem().getCount() > 1 ? " x" + item.getItem().getCount() : ""),
                     colorValue
                  );
               }

               if (this.tracers.isEnabled()) {
                  GizmoLine.draw(client.player.getEyePosition(), item.position(), colorValue);
               }
            }
         }
      }
   }
}
