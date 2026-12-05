package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Row geometry for {@code AbstractSelectionList.Entry}.
 *
 * <p>The entry type itself is protected, so a mixin in another package cannot
 * even name it. These invokers expose the two numbers the favourite star needs
 * without touching that visibility.</p>
 */
@Mixin(targets = "net.minecraft.client.gui.components.AbstractSelectionList$Entry")
public interface EntryBoundsMixin {
    @Invoker("getContentRight")
    int octoclient$contentRight();

    @Invoker("getContentY")
    int octoclient$contentTop();
}
