package dev.beli.skylyrics.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Hud.class})
public interface GuiOverlayAccessor {
   @Accessor("overlayMessageTime")
   int skylyrics$getOverlayMessageTime();

   @Accessor("overlayMessageString")
   Component skylyrics$getOverlayMessageString();

   @Accessor("subtitleOverlay")
   SubtitleOverlay skylyrics$getSubtitleOverlay();
}
