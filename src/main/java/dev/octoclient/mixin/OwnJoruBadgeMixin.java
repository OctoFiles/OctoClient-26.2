package dev.octoclient.mixin;

import dev.octoclient.util.NameBadges;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Joru adds its own "JORU" badge to the local player's nametag after OctoClient's
 * badge pass. Strip that badge for the local player and put the OctoClient
 * octopus badge back in front of the name.
 */
@Mixin(targets = "de.xjoru.jorumod.presence.JoruBadge")
public abstract class OwnJoruBadgeMixin {
   private static final Identifier JORU_FONT = Identifier.fromNamespaceAndPath("jorumod", "presence_badge");

   @Inject(
      method = "worldName(Lnet/minecraft/network/chat/Component;Ljava/util/UUID;Ljava/util/UUID;)Lnet/minecraft/network/chat/Component;",
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void octoclient$ownNameBadge(Component name, UUID playerId, UUID localId, CallbackInfoReturnable<Component> cir) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null || playerId == null || !playerId.equals(minecraft.player.getUUID())) {
         return;
      }

      Component result = cir.getReturnValue();
      Component clean = stripJoru(result != null ? result : name);
      if (clean == null) {
         return;
      }

      if (!hasOcto(clean)) {
         clean = NameBadges.prefix(playerId, minecraft.player.getName().getString(), clean);
      }

      cir.setReturnValue(clean);
   }

   private static Component stripJoru(Component input) {
      if (input == null) {
         return null;
      }

      MutableComponent out = Component.empty();
      input.visit((style, text) -> {
         if (!text.isEmpty() && !isFont(style, JORU_FONT)) {
            out.append(Component.literal(text).withStyle(style));
         }

         return Optional.empty();
      }, Style.EMPTY);
      return out;
   }

   private static boolean hasOcto(Component input) {
      boolean[] found = new boolean[]{false};
      input.visit((style, text) -> {
         if (!text.isEmpty() && isFont(style, NameBadges.FONT)) {
            found[0] = true;
         }

         return Optional.empty();
      }, Style.EMPTY);
      return found[0];
   }

   private static boolean isFont(Style style, Identifier id) {
      FontDescription font = style.getFont();
      return font instanceof FontDescription.Resource resource && resource.id().equals(id);
   }
}
