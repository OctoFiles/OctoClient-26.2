package dev.octoclient.mixin;

import dev.octoclient.ui.ServerListDrag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractSelectionList.class})
public class ServerListDragOverlayMixin {
   private static final int VEIL = 1430950143;
   private static final int EDGE = -8403713;
   private static final int DROP_LINE = -14249;

   @Inject(
      method = {"extractWidgetRenderState"},
      at = {@At("TAIL")}
   )
   private void octoclient$drawDragHint(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      if (ServerListDrag.active() && this instanceof ServerSelectionList list) {
         Minecraft client = Minecraft.getInstance();
         if (client != null && client.gui.screen() instanceof JoinMultiplayerScreen screen) {
            ServerList var22 = screen.getServers();
            int source = ServerListDrag.source();
            int target = ServerListDrag.target();

            for (Entry row : list.children()) {
               if (row instanceof OnlineServerEntry) {
                  OnlineServerEntry entry = (OnlineServerEntry)row;
                  int index = ServerListDrag.indexOf(var22, entry.getServerData());
                  if (index >= 0) {
                     int left = entry.getX() + 1;
                     int right = entry.getX() + entry.getWidth() - 1;
                     int top = entry.getY() + 1;
                     int bottom = entry.getY() + entry.getHeight() - 1;
                     if (index == source) {
                        graphics.fill(left, top, right, bottom, 1430950143);
                        graphics.fill(left, top, left + 2, bottom, -8403713);
                     }

                     if (index == target && target != source) {
                        int y = target > source ? bottom - 1 : top;
                        graphics.fill(left, y, right, y + 2, -14249);
                     }
                  }
               }
            }
         }
      }
   }
}
