package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.List;

public final class FreeLook extends Module implements Module.Tickable {
    /** Where the camera looks the moment Free Look starts. */
    private final ModeSetting startView = new ModeSetting("Start View",
            "Camera angle when Free Look starts: behind the player, in front of them, or the last one",
            "Behind", List.of("Behind", "In Front", "Keep Direction"));
    private final NumberSetting cameraDistance = new NumberSetting(
            "Camera Distance", "Distance of the third-person camera", 4, 0, 64, 0.5);
    private final BooleanSetting returnToFirstPerson = new BooleanSetting(
            "Return to First Person", "Return to first person when Free Look ends", false);
    private final BooleanSetting scrollDistance = new BooleanSetting(
            "Scroll Camera Distance", "Use the mouse wheel to change camera distance", true);
    private final BooleanSetting blockInventoryScrolling = new BooleanSetting(
            "Block Inventory Scrolling", "Prevent inventory scrolling from changing camera distance", true);
    private final BooleanSetting applyDistanceInThirdPerson = new BooleanSetting(
            "Third-Person Camera Distance", "Use the configured distance in normal third person", false);
    private final BooleanSetting throughWallsFreeLook = new BooleanSetting(
            "Free Look Through Walls",
            "Let the free look camera pass through blocks so you can see through walls", false);
    private final BooleanSetting throughWallsThirdPerson = new BooleanSetting(
            "F5 Through Walls",
            "Let the normal third-person camera pass through blocks so you can see through walls", false);

    private KeyMapping holdKey;
    private KeyMapping toggleKey;
    private boolean active;
    private boolean toggled;
    /** Set by Freecam: the camera stays active without the Free Look keys. */
    private boolean forced;
    private float cameraYaw;
    private float cameraPitch;
    /** True once the camera has an angle of its own (Keep Direction reuses it). */
    private boolean hasCameraAngle;
    private CameraType previousCameraType;

    public FreeLook() {
        super("Free Look", "Look around without changing your character's direction", ModuleCategory.UTILITY, 'F');
        addSetting(startView);
        addSetting(cameraDistance);
        addSetting(returnToFirstPerson);
        addSetting(scrollDistance);
        addSetting(blockInventoryScrolling);
        addSetting(applyDistanceInThirdPerson);
        addSetting(throughWallsFreeLook);
        addSetting(throughWallsThirdPerson);
    }

    public void registerKeyMappings() {
        KeyMapping.Category category = dev.octoclient.OctoClient.KEYS;
        holdKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.free_look_hold", InputConstants.Type.KEYSYM, InputConstants.KEY_Y,
                category));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.free_look_toggle", InputConstants.Type.KEYSYM, InputConstants.KEY_M,
                category));
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null) {
            stop(client);
            return;
        }
        if (client.gui.screen() != null) {
            if (!forced && active && !toggled) stop(client);
            return;
        }
        if (forced) {
            if (!active) start(client);
            return;
        }

        while (toggleKey.consumeClick()) {
            if (active && toggled) {
                toggled = false;
                stop(client);
            } else if (!active) {
                start(client);
                toggled = true;
            }
        }

        if (holdKey.isDown() && !toggled) {
            if (!active) start(client);
        } else if (active && !toggled) {
            stop(client);
        }
    }

    private void start(Minecraft client) {
        if (active || client.player == null) return;
        previousCameraType = client.options.getCameraType();
        resetAngles(client.player);
        active = true;
        client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    private void stop(Minecraft client) {
        if (!active) {
            toggled = false;
            return;
        }
        active = false;
        toggled = false;
        if (previousCameraType != null) {
            client.options.setCameraType(returnToFirstPerson.isEnabled()
                    ? CameraType.FIRST_PERSON : previousCameraType);
            previousCameraType = null;
        }
    }

    @Override
    protected void onDisable() {
        stop(Minecraft.getInstance());
    }

    public boolean isFreeLooking() {
        return active;
    }

    /** Freecam support: keeps the camera active regardless of the look keys. */
    public void setForced(boolean forced) {
        this.forced = forced;
        Minecraft client = Minecraft.getInstance();
        if (forced) {
            if (!active) start(client);
        } else if (active && !toggled) {
            stop(client);
        }
    }

    /** Sets the camera distance without changing the saved slider value. */
    public void setDistance(double distance) {
        cameraDistance.setRaw(distance);
    }

    public boolean capturesTurn(Entity entity) {
        return active && entity == Minecraft.getInstance().player;
    }

    public void addLookDelta(double yawDelta, double pitchDelta) {
        cameraYaw += (float) yawDelta * 0.15F;
        cameraPitch = Mth.clamp(cameraPitch - (float) pitchDelta * 0.15F, -90.0F, 90.0F);
    }

    public float cameraYaw() {
        return cameraYaw;
    }

    public float cameraPitch() {
        return cameraPitch;
    }

    public float cameraDistance() {
        return cameraDistance.getFloat();
    }

    public boolean shouldApplyDistance() {
        return active || applyDistanceInThirdPerson.isEnabled();
    }

    /**
     * True when the camera may ignore block collision this frame: either the
     * "Free Look Through Walls" setting while free looking, or the "F5 Through
     * Walls" setting in normal third person. Inside a block the faces are culled,
     * so the player sees straight through the wall.
     */
    public boolean ignoresWalls() {
        if (active) {
            return throughWallsFreeLook.isEnabled();
        }
        Minecraft client = Minecraft.getInstance();
        return throughWallsThirdPerson.isEnabled() && client.options != null
                && !client.options.getCameraType().isFirstPerson();
    }

    public boolean scrollDistanceEnabled() {
        return scrollDistance.isEnabled();
    }

    public boolean blockInventoryScrolling() {
        return blockInventoryScrolling.isEnabled();
    }

    public void changeDistance(double scroll) {
        cameraDistance.setRaw(cameraDistance.getSnapped() - Math.signum(scroll) * 0.5);
    }

    /** Places the camera at the configured start view relative to the player. */
    private void resetAngles(net.minecraft.world.entity.player.Player player) {
        cameraPitch = -player.getXRot();
        switch (startView.getValue()) {
            case "In Front" -> cameraYaw = player.getYRot() + 180.0F;
            case "Keep Direction" -> {
                if (!hasCameraAngle) {
                    cameraYaw = player.getYRot();
                }
            }
            // Behind: the third-person camera sits behind the player and looks
            // the same way they do, which is what "behind" means here.
            default -> cameraYaw = player.getYRot();
        }
        hasCameraAngle = true;
    }

    public void resetView() {
        Minecraft client = Minecraft.getInstance();
        if (active && client.player != null) {
            resetAngles(client.player);
        }
    }
}
