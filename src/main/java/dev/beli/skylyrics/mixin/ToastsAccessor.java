package dev.beli.skylyrics.mixin;

import java.util.BitSet;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ToastManager.class})
public interface ToastsAccessor {
   @Accessor("occupiedSlots")
   BitSet skylyrics$getOccupiedSlots();
}
