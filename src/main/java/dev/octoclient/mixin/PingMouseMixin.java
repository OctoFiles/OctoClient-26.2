package dev.octoclient.mixin;

import dev.octoclient.network.PingFeature;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Middle click places a ping instead of picking the looked-at block. */
@Mixin(MouseHandler.class)
public abstract class PingMouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void octoclient$ping(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (info.button() != InputConstants.MOUSE_BUTTON_MIDDLE || action != InputConstants.PRESS) {
            return;
        }
        if (PingFeature.onMiddleClick()) {
            ci.cancel();
        }
    }
}
