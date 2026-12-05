package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.network.PartyRoster;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;

/**
 * Highlights teammates through walls.
 *
 * <p>Team membership comes from the scoreboard: two players belong together when
 * they are in the same {@link PlayerTeam}. On servers without teams the module
 * simply draws nothing, so it is safe to leave enabled.</p>
 */
public class TeamHighlight extends Module implements Module.WorldRenderable {
    private final BooleanSetting boxes =
            new BooleanSetting("Boxes", "Draw a box around each teammate", true);
    private final BooleanSetting fill =
            new BooleanSetting("Fill", "Fill the boxes instead of only outlining them", false);
    private final BooleanSetting tracers =
            new BooleanSetting("Tracers", "Draw a line from your eyes to each teammate", false);
    private final BooleanSetting names =
            new BooleanSetting("Names", "Show the teammate's name above the box", true);
    private final BooleanSetting ignoreInvisible =
            new BooleanSetting("Ignore Invisible", "Skip invisible teammates", false);
    /** Launcher party and the local friend list count as teammates as well. */
    private final BooleanSetting party =
            new BooleanSetting("Party & Friends", "Treat launcher party members and friends as teammates", true);
    private final NumberSetting distance =
            new NumberSetting("Max Distance", "Maximum distance to highlight", 128, 8, 512, 8);
    private final NumberSetting lineWidth =
            new NumberSetting("Line Width", "Thickness of the box outlines", 1.5, 1, 5, 0.5);
    private final ColorSetting color =
            new ColorSetting("Color", "Colour of the teammate markers", 0xFF55FF55);

    public TeamHighlight() {
        super("Team", "Highlights your teammates through walls", 'T');
        addSetting(boxes);
        addSetting(fill);
        addSetting(tracers);
        addSetting(names);
        addSetting(ignoreInvisible);
        addSetting(party);
        addSetting(distance);
        addSetting(lineWidth);
        addSetting(color);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.level == null || client.player == null) {
            return;
        }
        PlayerTeam ownTeam = client.player.getTeam();
        double max = distance.getValue();
        int markerColor = color.getValue();
        for (AbstractClientPlayer player : client.level.players()) {
            if (player == client.player || !player.isAlive() || player.isRemoved()) {
                continue;
            }
            String name = player.getName().getString();
            boolean sameTeam = ownTeam != null && player.getTeam() != null
                    && (player.getTeam() == ownTeam
                    || player.getTeam().getName().equalsIgnoreCase(ownTeam.getName()));
            if (!sameTeam && party.isEnabled()) {
                sameTeam = Friends.isFriend(name)
                        || PartyRoster.contains(name, player.getUUID());
            }
            if (!sameTeam) {
                continue;
            }
            if (ignoreInvisible.isEnabled() && player.isInvisible()) {
                continue;
            }
            double distanceSq = client.player.distanceToSqr(player);
            if (distanceSq > max * max) {
                continue;
            }
            AABB box = player.getBoundingBox().inflate(0.05);
            int alpha = (int) Math.round(fillOpacity() * 255);
            int fillColor = (markerColor & 0x00FFFFFF) | (alpha << 24);
            if (boxes.isEnabled()) {
                Gizmos.cuboid(box, fill.isEnabled()
                        ? GizmoStyle.fill(fillColor)
                        : GizmoStyle.strokeAndFill(markerColor, lineWidth.getFloat(), fillColor));
            }
            if (tracers.isEnabled()) {
                Gizmos.line(client.player.getEyePosition(), box.getCenter(), markerColor,
                        lineWidth.getFloat());
            }
            if (names.isEnabled()) {
                Gizmos.billboardTextOverMob(player, 0, name, markerColor, 0.9f);
            }
        }
    }

    /** Fill strength: just enough to read as a soft tint behind the outline. */
    private float fillOpacity() {
        return fill.isEnabled() ? 0.14f : 0f;
    }
}
