package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(
   targets = {"net.minecraft.client.gui.components.AbstractSelectionList$Entry"}
)
public interface EntryBoundsMixin {
   @Invoker("getContentRight")
   int octoclient$contentRight();

   @Invoker("getContentY")
   int octoclient$contentTop();
}
