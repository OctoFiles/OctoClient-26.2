package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Snaps the crosshair to the centre of the targeted block face so placed
 * blocks line up exactly, and can mark the grid position being aimed at.
 */
public class BuildAssist extends Module implements Module.WorldRenderable, Module.Tickable {
    private final ModeSetting snap = new ModeSetting("snap",
            "Which rotation to snap.", "Both", List.of("Both", "Yaw", "Pitch", "None"));
    private final NumberSetting strength = new NumberSetting("strength",
            "Snap strength per tick.", 0.6, 0.1, 1.0, 0.05);
    private final BooleanSetting highlight = new BooleanSetting("highlight",
            "Marks the block position you are building on.", true);
    private final BooleanSetting onlyWithBlock = new BooleanSetting("only-with-block",
            "Only snaps while holding a block.", true);

    public BuildAssist() {
        super("BuildAssist", "Snaps block placement to the aimed grid position.", 'B');
        addSetting(snap);
        addSetting(strength);
        addSetting(highlight);
        addSetting(onlyWithBlock);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.gameMode == null || client.level == null
                || client.gui.screen() != null) {
            return;
        }
        if (onlyWithBlock.isEnabled()
                && !(client.player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem)) {
            return;
        }
        if (!(client.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        if (snap.getValue().equals("None")) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        var direction = hit.getDirection();
        double dx = pos.getX() + 0.5 + direction.getStepX() * 0.5 - client.player.getX();
        double dy = pos.getY() + 0.5 + direction.getStepY() * 0.5 - client.player.getEyePosition().y;
        double dz = pos.getZ() + 0.5 + direction.getStepZ() * 0.5 - client.player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
        float s = strength.getFloat();
        if (!snap.getValue().equals("Pitch")) {
            client.player.setYRot(client.player.getYRot()
                    + wrap(targetYaw - client.player.getYRot()) * s);
            client.player.setYHeadRot(client.player.getYRot());
        }
        if (!snap.getValue().equals("Yaw")) {
            client.player.setXRot(client.player.getXRot()
                    + (targetPitch - client.player.getXRot()) * s);
        }
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (!highlight.isEnabled() || client.player == null || client.level == null
                || !(client.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockPos place = hit.getBlockPos().relative(hit.getDirection());
        Viz.block(place, 0xFF7FE8FF, 1.2f, 30);
        Viz.label(net.minecraft.world.phys.Vec3.atCenterOf(place).add(0, 0.7, 0),
                "place " + place.getX() + " " + place.getY() + " " + place.getZ(), 0xFF7FE8FF);
    }

    private static float wrap(float degrees) {
        float d = degrees % 360f;
        if (d >= 180f) {
            d -= 360f;
        }
        if (d < -180f) {
            d += 360f;
        }
        return d;
    }
}
