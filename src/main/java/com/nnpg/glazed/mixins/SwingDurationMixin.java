package com.nnpg.glazed.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nnpg.glazed.modules.main.SwingSpeed;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({LivingEntity.class})
public abstract class SwingDurationMixin {
   @ModifyReturnValue(
      method = {"getCurrentSwingDuration"},
      at = {@At("RETURN")}
   )
   private int glazed$modifySwingDuration(int original) {
      if (!(this instanceof LocalPlayer)) {
         return original;
      } else if (SwingSpeed.INSTANCE != null && SwingSpeed.INSTANCE.isActive()) {
         int modified = (int)Math.round((double)original / SwingSpeed.INSTANCE.getMultiplier());
         return Math.max(1, modified);
      } else {
         return original;
      }
   }
}
