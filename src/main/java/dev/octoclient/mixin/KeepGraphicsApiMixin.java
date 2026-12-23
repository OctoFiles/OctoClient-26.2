package dev.octoclient.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the user's chosen graphics API (Vulkan/OpenGL) even when the last startup did not finish cleanly. */
@Mixin({Minecraft.class})
public abstract class KeepGraphicsApiMixin {
   @Shadow
   private Options options;

   private static boolean octoclient$restoring;

   @Inject(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Options;save()V",
         shift = Shift.AFTER
      )}
   )
   private void octoclient$keepGraphicsApi(CallbackInfo ci) {
      if (octoclient$restoring || this.options == null) {
         return;
      }

      try {
         PreferredGraphicsApi wanted = ((OptionsAccessor)this.options).octoclient$startupGraphicsApi();
         if (wanted == null || wanted == PreferredGraphicsApi.DEFAULT) {
            return;
         }

         OptionInstance<?> current = this.options.preferredGraphicsBackend();
         if (current.get() == wanted) {
            return;
         }

         octoclient$restoring = true;
         try {
            ((OptionInstance) current).set(wanted);
            this.options.save();
         } finally {
            octoclient$restoring = false;
         }
      } catch (Throwable ignored) {
      }
   }
}
