package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Fast break simulation: repeats the destroy tick as fast as the server allows.
 * The "Instant" mode also sends the final destroy packet directly, which a
 * survival server may reject; it is meant for controlled test worlds.
 */
public class FastBreak extends Module implements Module.Tickable {
    private final ModeSetting mode = new ModeSetting("mode",
            "How the break progress is driven.", "Fast", List.of("Fast", "Instant"));
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between destroy packets.", 0, 0, 10, 1);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Keeps the crosshair on the block.", false);

    private int timer;

    public FastBreak() {
        super("FastBreak", "Speeds up the client-side block breaking.", 'F');
        addSetting(mode);
        addSetting(delay);
        addSetting(rotate);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.gui.screen() != null) {
            return;
        }
        if (!client.options.keyAttack.isDown()) {
            timer = 0;
            return;
        }
        if (!(client.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        if (timer > 0) {
            timer--;
            return;
        }
        timer = delay.getInt();
        BlockPos pos = hit.getBlockPos();
        if (client.level.getBlockState(pos).isAir()) {
            return;
        }
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, pos);
        }
        client.gameMode.startDestroyBlock(pos, hit.getDirection());
        client.gameMode.continueDestroyBlock(pos, hit.getDirection());
        if (mode.getValue().equals("Instant")) {
            client.gameMode.destroyBlock(pos);
        } else {
            client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
        }
    }
}
