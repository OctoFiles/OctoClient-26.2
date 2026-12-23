package dev.octoclient.mixin;

import dev.octoclient.integration.oneconfig.MenuAccent;
import dev.octoclient.menu.OctoMenuKt;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes the RightShift menu accent colors writable and fills them from the settings. */
@Mixin({OctoMenuKt.class})
public abstract class OctoMenuAccentMixin {
   @Shadow
   @Final
   @Mutable
   private static long Accent;

   @Shadow
   @Final
   @Mutable
   private static long AccentInk;

   @Inject(method = {"<clinit>"}, at = {@At("RETURN")})
   private static void octoclient$afterInit(CallbackInfo ci) {
      octoclient$recolor();
   }

   private static void octoclient$recolor() {
      Accent = MenuAccent.pack(MenuAccent.accentArgb());
      AccentInk = MenuAccent.pack(MenuAccent.inkArgb());
   }
}
