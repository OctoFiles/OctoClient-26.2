package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Client watchdog: watches the player data and the entity count for values
 * that usually precede a crash and reports them before the frame breaks.
 */
public class AntiCrash extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting maxEntities = new NumberSetting("max-entities",
            "Entity count considered dangerous.", 1200, 200, 5000, 50);
    private final BooleanSetting checkPosition = new BooleanSetting("check-position",
            "Checks the player position for NaN or absurd values.", true);
    private final BooleanSetting warn = new BooleanSetting("warn",
            "Prints a warning into the action bar.", true);

    private String lastIssue = "";
    private int entities;
    private boolean warned;

    public AntiCrash() {
        super("AntiCrash", "Detects unusual data that could crash the client.", 'C');
        addSetting(maxEntities);
        addSetting(checkPosition);
        addSetting(warn);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null) {
            lastIssue = "";
            return;
        }
        entities = 0;
        for (Entity ignored : client.level.entitiesForRendering()) {
            entities++;
        }
        String issue = "";
        if (checkPosition.isEnabled()) {
            double x = client.player.getX();
            double y = client.player.getY();
            double z = client.player.getZ();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || Math.abs(x) > 3.0e7 || Math.abs(z) > 3.0e7) {
                issue = "invalid position";
            }
        }
        if (issue.isEmpty() && entities > maxEntities.getInt()) {
            issue = "entity overload";
        }
        if (!issue.isEmpty() && !issue.equals(lastIssue) && warn.isEnabled()) {
            client.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                    "AntiCrash: " + issue));
            warned = true;
        }
        if (issue.isEmpty()) {
            warned = false;
        }
        lastIssue = issue;
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        String text = "entities " + entities + (lastIssue.isEmpty() ? " · ok" : " · " + lastIssue);
        Viz.label(client.player.position().add(0, 2.2, 0), text,
                lastIssue.isEmpty() ? 0xFF55FF55 : 0xFFFF4444);
    }
}
