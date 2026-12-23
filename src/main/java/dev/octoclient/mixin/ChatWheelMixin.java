package dev.octoclient.mixin;

import dev.octoclient.module.utility.WheelModule;
import dev.octoclient.ui.PlayerWheelScreen;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector.ClickableStyleFinder;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.HoverEvent.ShowEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ChatScreen.class})
public abstract class ChatWheelMixin {
   private static final Pattern MESSAGE_TARGET = Pattern.compile("^/(?:msg|tell|w)\\s+([A-Za-z0-9_]{1,16})\\b");
   @Shadow
   private DisplayMode displayMode;

   @Inject(
      method = {"mouseClicked"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$openPlayerWheel(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      if (event.button() == 1 && WheelModule.active()) {
         Minecraft client = Minecraft.getInstance();
         ClickableStyleFinder finder = new ClickableStyleFinder(client.font, (int)event.x(), (int)event.y()).includeInsertions(true);
         client.gui.hud.getChat().captureClickableText(finder, client.getWindow().getGuiScaledHeight(), client.gui.hud.getGuiTicks(), this.displayMode);
         String playerName = this.playerName(finder.result());
         if (playerName != null) {
            client.setScreenAndShow(new PlayerWheelScreen(playerName, (Screen)this));
            cir.setReturnValue(true);
         }
      }
   }

   private String playerName(Style style) {
      if (style == null) {
         return null;
      } else {
         String insertion = style.getInsertion();
         if (this.validPlayerName(insertion)) {
            return insertion;
         } else {
            if (style.getHoverEvent() instanceof ShowEntity entity && entity.entity().name.isPresent()) {
               String name = entity.entity().name.get().getString();
               if (this.validPlayerName(name)) {
                  return name;
               }
            }

            if (style.getClickEvent() instanceof SuggestCommand suggest) {
               Matcher matcher = MESSAGE_TARGET.matcher(suggest.command());
               if (matcher.find()) {
                  return matcher.group(1);
               }
            }

            return null;
         }
      }
   }

   private boolean validPlayerName(String name) {
      return name != null && name.matches("[A-Za-z0-9_]{1,16}");
   }
}
