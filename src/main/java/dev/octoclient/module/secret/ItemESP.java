package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;

/** Highlights dropped items and optionally labels them. */
public class ItemESP extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance.", 48.0, 1, 128, 1);
    private final NumberSetting fill = new NumberSetting("fill",
            "Fill opacity.", 25, 0, 100, 1);
    private final BooleanSetting showNames = new BooleanSetting("show-names",
            "Labels the item and its stack size.", true);
    private final BooleanSetting tracers = new BooleanSetting("tracers",
            "Draws a line to each item.", false);
    private final ColorSetting color = new ColorSetting("color", "Item color.", 0xFF55FF55);

    public ItemESP() {
        super("ItemESP", "Highlights dropped items on the ground.", 'I');
        addSetting(range);
        addSetting(fill);
        addSetting(showNames);
        addSetting(tracers);
        addSetting(color);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        double max = range.getValue();
        for (ItemEntity item : client.level.getEntitiesOfClass(ItemEntity.class,
                client.player.getBoundingBox().inflate(max))) {
            if (!item.isAlive() || client.player.distanceToSqr(item) > max * max) {
                continue;
            }
            int colorValue = color.getValue();
            Viz.box(item.getBoundingBox().inflate(0.05), colorValue, 1.0f,
                    (int) Math.round(fill.getValue() / 100.0 * 255));
            if (showNames.isEnabled()) {
                Viz.label(item.getBoundingBox().getCenter().add(0, 0.4, 0),
                        item.getItem().getHoverName().getString()
                                + (item.getItem().getCount() > 1 ? " x" + item.getItem().getCount() : ""),
                        colorValue);
            }
            if (tracers.isEnabled()) {
                GizmoLine.draw(client.player.getEyePosition(), item.position(), colorValue);
            }
        }
    }
}
