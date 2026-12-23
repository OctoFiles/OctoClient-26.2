package dev.octoclient.mixin;

import dev.octoclient.ui.ServerListDrag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({AbstractContainerWidget.class})
public class ServerListDragMixin {
   @Inject(
      method = {"mouseClicked"},
      at = {@At("HEAD")}
   )
   private void octoclient$beginDrag(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      ServerListDrag.cancel();
      if (event.button() == 0 && this instanceof ServerSelectionList list) {
         JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
         if (screen != null) {
            ServerList servers = screen.getServers();
            if (servers.size() >= 2) {
               int row = ServerListDrag.rowAt(list, event.x(), event.y());
               if (row >= 0 && row < list.children().size()) {
                  if (list.children().get(row) instanceof OnlineServerEntry entry) {
                     if (!ServerListDrag.onControl(entry, event.x(), event.y())) {
                        int index = ServerListDrag.indexOf(servers, entry.getServerData());
                        if (index >= 0) {
                           ServerListDrag.begin(index);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Inject(
      method = {"mouseDragged"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$drag(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
      if (ServerListDrag.active()) {
         if (event.button() == 0 && this instanceof ServerSelectionList list) {
            JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
            if (screen == null) {
               ServerListDrag.cancel();
            } else {
               int source = ServerListDrag.source();
               int rowTop = list.getRowTop(source);
               int rowHeight = list.getRowBottom(source) - rowTop;
               ServerListDrag.hover(event.y(), rowTop, rowHeight, screen.getServers().size());
               cir.setReturnValue(true);
            }
         } else {
            ServerListDrag.cancel();
         }
      }
   }

   @Inject(
      method = {"mouseReleased"},
      at = {@At("HEAD")}
   )
   private void octoclient$drop(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
      if (ServerListDrag.active()) {
         if (event.button() == 0 && this instanceof ServerSelectionList list) {
            JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
            if (screen == null) {
               ServerListDrag.cancel();
            } else {
               ServerListDrag.apply(screen.getServers(), list);
            }
         } else {
            ServerListDrag.cancel();
         }
      }
   }

   private static JoinMultiplayerScreen octoclient$multiplayerScreen() {
      Minecraft client = Minecraft.getInstance();
      return client != null && client.gui.screen() instanceof JoinMultiplayerScreen screen ? screen : null;
   }
}
