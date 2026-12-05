package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Reports cobweb slowdown and marks nearby webs. */
public class AntiWeb extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Radius to mark cobwebs.", 3.0, 1, 8, 0.5);
    private final NumberSetting slowdown = new NumberSetting("slowdown",
            "Slowdown factor used in the status.", 0.25, 0.05, 1.0, 0.05);
    private final BooleanSetting markWebs = new BooleanSetting("mark-webs",
            "Outlines nearby cobwebs.", true);

    public AntiWeb() {
        super("AntiWeb", "Analyses cobweb movement slowdown.", 'W');
        addSetting(range);
        addSetting(slowdown);
        addSetting(markWebs);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        BlockPos feet = client.player.blockPosition();
        boolean inside = client.level.getBlockState(feet).getBlock() == Blocks.COBWEB
                || client.level.getBlockState(feet.above()).getBlock() == Blocks.COBWEB;
        if (markWebs.isEnabled()) {
            int r = (int) Math.ceil(range.getValue());
            for (BlockPos pos : BlockPos.betweenClosed(feet.getX() - r, feet.getY() - 1, feet.getZ() - r,
                    feet.getX() + r, feet.getY() + 1, feet.getZ() + r)) {
                if (client.level.getBlockState(pos).getBlock() == Blocks.COBWEB) {
                    Viz.block(pos, 0xFFB0B0B0, 1.0f, 30);
                }
            }
        }
        Vec3 velocity = client.player.getDeltaMovement();
        double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
        String text = inside
                ? "in web · x" + Viz.fmt(slowdown.getValue()) + " · " + Viz.fmt(speed) + " b/s"
                : "web clear · " + Viz.fmt(speed) + " b/s";
        Viz.label(client.player.position().add(0, 2.2, 0), text, inside ? 0xFFFFAA33 : 0xFF55FF55);
    }
}
