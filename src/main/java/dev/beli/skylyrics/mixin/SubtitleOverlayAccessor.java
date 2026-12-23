package dev.beli.skylyrics.mixin;

import java.util.List;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({SubtitleOverlay.class})
public interface SubtitleOverlayAccessor {
   @Accessor("audibleSubtitles")
   List<?> skylyrics$getAudibleSubtitles();
}
