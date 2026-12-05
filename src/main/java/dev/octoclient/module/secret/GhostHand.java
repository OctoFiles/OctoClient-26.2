package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Ghost hand: allows interacting with a block or entity that is aimed at but
 * outside the vanilla interaction distance, using a longer client ray.
 */
public class GhostHand extends Module implements Module.Tickable {
    private final ModeSetting mode = new ModeSetting("mode",
            "What to interact with.", "Both", List.of("Both", "Blocks", "Entities"));
    private final NumberSetting reach = new NumberSetting("reach",
            "Interaction distance.", 5.5, 3.0, 8.0, 0.1);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between interactions.", 4, 0, 20, 1);
    private final BooleanSetting blocksOnly = new BooleanSetting("containers-only",
            "Only opens containers and interacts with blocks, no attacks.", false);

    private int timer;

    public GhostHand() {
        super("GhostHand", "Interacts with blocks and containers from further away.", 'G');
        addSetting(mode);
        addSetting(reach);
        addSetting(delay);
        addSetting(blocksOnly);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.gui.screen() != null) {
            return;
        }
        if (timer > 0) {
            timer--;
            return;
        }
        if (!client.options.keyUse.isDown()) {
            return;
        }
        if (client.hitResult != null && client.hitResult.getType() != HitResult.Type.MISS
                && client.player.distanceToSqr(client.hitResult.getLocation()) <= 3.0 * 3.0) {
            // Inside vanilla reach: let the vanilla interaction do its job.
            return;
        }
        Vec3 eye = client.player.getEyePosition();
        Vec3 end = eye.add(client.player.getLookAngle().scale(reach.getValue()));
        BlockHitResult hit = client.level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
        if (hit.getType() == HitResult.Type.BLOCK && !mode.getValue().equals("Entities")) {
            AuraUtil.useOn(client, hit.getBlockPos());
            client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
            timer = Math.max(0, delay.getInt());
            return;
        }
        if (!mode.getValue().equals("Blocks") && !blocksOnly.isEnabled()) {
            if (client.hitResult instanceof EntityHitResult entityHit) {
                client.gameMode.interact(client.player, entityHit.getEntity(), entityHit,
                        net.minecraft.world.InteractionHand.MAIN_HAND);
                timer = Math.max(0, delay.getInt());
            }
        }
    }
}
