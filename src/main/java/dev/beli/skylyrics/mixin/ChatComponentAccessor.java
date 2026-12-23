package dev.beli.skylyrics.mixin;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ChatComponent.class})
public interface ChatComponentAccessor {
   @Accessor("trimmedMessages")
   List<?> skylyrics$getTrimmedMessages();

   @Accessor("chatScrollbarPos")
   int skylyrics$getChatScrollbarPos();
}
