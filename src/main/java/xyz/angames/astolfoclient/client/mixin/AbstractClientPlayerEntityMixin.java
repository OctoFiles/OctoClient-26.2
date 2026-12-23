package xyz.angames.astolfoclient.client.mixin;

import dev.octoclient.render.CosmeticLayers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin({AbstractClientPlayer.class})
public class AbstractClientPlayerEntityMixin {
   private static PlayerSkin lastOriginal;
   private static PlayerSkin lastWithoutCape;

   @Inject(
      method = {"getSkin"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void onGetSkinTextures(CallbackInfoReturnable<PlayerSkin> cir) {
      AbstractClientPlayer player = (AbstractClientPlayer)this;
      if (CosmeticLayers.hasCustomCape(player)) {
         PlayerSkin original = (PlayerSkin)cir.getReturnValue();
         if (original != null) {
            if (original == lastOriginal) {
               cir.setReturnValue(lastWithoutCape);
            } else {
               PlayerSkin hidden = new PlayerSkin(original.body(), null, original.elytra(), original.model(), original.secure());
               lastOriginal = original;
               lastWithoutCape = hidden;
               cir.setReturnValue(hidden);
            }
         }
      }
   }
}
