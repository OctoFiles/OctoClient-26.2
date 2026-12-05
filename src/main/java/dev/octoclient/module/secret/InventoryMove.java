package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

/** Keeps the player moving while a container screen is open. */
public class InventoryMove extends Module implements Module.Tickable {
    private final NumberSetting speed = new NumberSetting("speed",
            "Movement speed applied while the inventory is open.", 0.22, 0.05, 0.6, 0.01);
    private final BooleanSetting sprint = new BooleanSetting("sprint",
            "Applies sprint speed while moving.", true);
    private final BooleanSetting jump = new BooleanSetting("jump",
            "Allows jumping from the inventory with the jump key.", true);
    private final BooleanSetting onlyContainers = new BooleanSetting("only-containers",
            "Only works for container screens, not every menu.", true);

    public InventoryMove() {
        super("InventoryMove", "Lets you walk while the inventory is open.", 'I');
        addSetting(speed);
        addSetting(sprint);
        addSetting(jump);
        addSetting(onlyContainers);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.getWindow() == null) {
            return;
        }
        boolean container = client.gui.screen() instanceof AbstractContainerScreen<?>;
        boolean applies = onlyContainers.isEnabled() ? container : client.gui.screen() != null;
        if (!applies) {
            return;
        }
        long window = client.getWindow().handle();
        boolean forward = key(window, InputConstants.KEY_W);
        boolean back = key(window, InputConstants.KEY_S);
        boolean left = key(window, InputConstants.KEY_A);
        boolean right = key(window, InputConstants.KEY_D);
        double f = (forward ? 1 : 0) - (back ? 1 : 0);
        double s = (left ? 1 : 0) - (right ? 1 : 0);
        if (f == 0 && s == 0) {
            return;
        }
        double yaw = Math.toRadians(client.player.getYRot());
        double dx = -Math.sin(yaw) * f + Math.cos(yaw) * s;
        double dz = Math.cos(yaw) * f + Math.sin(yaw) * s;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length == 0) {
            return;
        }
        double value = speed.getValue() * (sprint.isEnabled() ? 1.3 : 1.0);
        Vec3 current = client.player.getDeltaMovement();
        client.player.setDeltaMovement(dx / length * value, current.y, dz / length * value);
        if (jump.isEnabled() && key(window, InputConstants.KEY_SPACE) && client.player.onGround()) {
            client.player.setDeltaMovement(client.player.getDeltaMovement().x, 0.42,
                    client.player.getDeltaMovement().z);
        }
    }

    private static boolean key(long window, int key) {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
    }
}
