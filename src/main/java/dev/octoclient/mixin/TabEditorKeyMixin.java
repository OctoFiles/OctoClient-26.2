package dev.octoclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.octoclient.module.render.TabEditor;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({KeyMapping.class})
public abstract class TabEditorKeyMixin {
   @ModifyReturnValue(
      method = {"isDown"},
      at = {@At("RETURN")}
   )
   private boolean octoclient$toggleTab(boolean held) {
      return TabEditor.isPlayerListKeyDown((KeyMapping)this, held);
   }
}
