package dev.octoclient.mixin;

import dev.octoclient.integration.oneconfig.OctoHudEditor;
import dev.octoclient.integration.oneconfig.OctoOneConfigUi;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds raw mouse presses and movement into the OneConfig module list, so row
 * clicks and row dragging work without a Compose overlay swallowing the input.
 */
@Mixin(MouseHandler.class)
public abstract class MouseRowInputMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void octoclient$onButton(long window, MouseButtonInfo info, int action,
                                     CallbackInfo ci) {
        // A card click is ours alone: left toggles the module, right opens its
        // settings. Canceling keeps OneConfig from also acting on the same click.
        if (OctoOneConfigUi.onMouseButton(info.button(), action)) {
            ci.cancel();
        }
    }

    @Inject(method = "onMove", at = @At("HEAD"))
    private void octoclient$onMove(long window, double x, double y, CallbackInfo ci) {
        OctoOneConfigUi.onMouseMove(x, y);
    }

    /** Wheel over a HUD element in OneConfig's editor resizes it. */
    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void octoclient$onScroll(long window, double horizontal, double vertical,
                                     CallbackInfo ci) {
        if (OctoHudEditor.onScroll(vertical)) {
            ci.cancel();
        }
    }
}
