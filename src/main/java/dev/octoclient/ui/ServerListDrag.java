package dev.octoclient.ui;

import java.util.List;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

public final class ServerListDrag {
   private static final int CONTROL_BLOCK = 32;
   private static final int STAR_SIZE = 9;
   private static final int STAR_RIGHT_INSET = 13;
   private static final int STAR_TOP_INSET = 14;
   private static int source = -1;
   private static int target = -1;

   private ServerListDrag() {
   }

   public static boolean active() {
      return source >= 0;
   }

   public static int source() {
      return source;
   }

   public static int target() {
      return target;
   }

   public static void begin(int index) {
      source = index;
      target = index;
   }

   public static void cancel() {
      source = -1;
      target = -1;
   }

   public static void hover(double mouseY, int rowTop, int rowHeight, int count) {
      if (active() && count > 0) {
         int height = Math.max(1, rowHeight);
         double offset = mouseY - (double)rowTop - (double)height / 2.0;
         int rows = (int)Math.round(offset / (double)height);
         target = Math.max(0, Math.min(count - 1, source + rows));
      }
   }

   public static int rowAt(AbstractSelectionList<?> list, double x, double y) {
      List<?> rows = list.children();

      for (int i = 0; i < rows.size(); i++) {
         if (rows.get(i) instanceof GuiEventListener row && row.isMouseOver(x, y)) {
            return i;
         }
      }

      return -1;
   }

   public static int indexOf(ServerList servers, ServerData data) {
      for (int i = 0; i < servers.size(); i++) {
         if (servers.get(i) == data) {
            return i;
         }
      }

      return -1;
   }

   public static boolean onControl(OnlineServerEntry row, double x, double y) {
      int left = row.getContentX();
      int top = row.getContentY();
      if (x >= (double)left && x < (double)(left + 32) && y >= (double)top && y < (double)(top + 32)) {
         return true;
      } else {
         int starX = row.getContentRight() - 13;
         int starY = top + 14;
         return x >= (double)starX && x <= (double)(starX + 9 + 2) && y >= (double)(starY - 1) && y <= (double)(starY + 9);
      }
   }

   public static void apply(ServerList servers, ServerSelectionList list) {
      int from = source;
      int to = target;
      cancel();
      if (from >= 0 && from < servers.size()) {
         to = Math.max(0, Math.min(to, servers.size() - 1));
         if (to != from) {
            ServerData moved = servers.get(from);
            if (to > from) {
               for (int i = from; i < to; i++) {
                  servers.replace(i, servers.get(i + 1));
               }
            } else {
               for (int i = from; i > to; i--) {
                  servers.replace(i, servers.get(i - 1));
               }
            }

            servers.replace(to, moved);
            servers.save();
            list.updateOnlineServers(servers);
         }
      }
   }
}
