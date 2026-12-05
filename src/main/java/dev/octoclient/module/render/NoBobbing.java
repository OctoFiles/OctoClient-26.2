package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import net.minecraft.client.Minecraft;

/**
 * Turns off the walking camera bob without destroying the player's own
 * setting: the previous value is captured on enable and put back on disable.
 */
public class NoBobbing extends Module {
    private Boolean original;

    public NoBobbing() {
        super("No Bobbing", "Stops the camera bob while walking", 'B');
    }

    @Override
    protected void onEnable() {
        var options = Minecraft.getInstance().options;
        if (options == null) {
            // Restoring the saved config happens before the client builds its
            // options; touching them there used to throw and abort the whole load.
            return;
        }
        original = options.bobView().get();
        options.bobView().set(false);
    }

    @Override
    protected void onDisable() {
        var options = Minecraft.getInstance().options;
        if (original != null && options != null) {
            options.bobView().set(original);
            original = null;
        }
    }
}
