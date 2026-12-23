package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.entity.player.Player;

public class Friends extends HudModule {
   private static Friends instance;
   private final TextSetting[] names = new TextSetting[10];
   private final BooleanSetting hideOffline = new BooleanSetting("Hide Offline", "Show only friends present in the current world", false);

   public Friends() {
      super("Friends", "Manage a local friend list and show online status", 'F');
      this.addSetting(this.hideOffline);

      for (int i = 0; i < this.names.length; i++) {
         this.names[i] = new TextSetting("Friend " + (i + 1), "Player name for friend entry " + (i + 1), "", 16);
         this.addSetting(this.names[i]);
      }

      instance = this;
      this.x = 10.0F;
      this.y = 285.0F;
   }

   public static boolean addFriend(String playerName) {
      if (instance != null && playerName != null && playerName.matches("[A-Za-z0-9_]{1,16}")) {
         for (TextSetting name : instance.names) {
            if (name.getValue().equalsIgnoreCase(playerName)) {
               return true;
            }
         }

         for (TextSetting namex : instance.names) {
            if (namex.getValue().isBlank()) {
               namex.setValue(playerName);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isFriend(String playerName) {
      return instance != null && playerName != null && Arrays.stream(instance.names).anyMatch(name -> name.getValue().equalsIgnoreCase(playerName));
   }

   public static boolean removeFriend(String playerName) {
      if (instance != null && playerName != null) {
         for (TextSetting name : instance.names) {
            if (name.getValue().equalsIgnoreCase(playerName)) {
               name.setValue("");
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean toggleFriend(String playerName) {
      return isFriend(playerName) ? removeFriend(playerName) : addFriend(playerName);
   }

   public static String invitationText(String playerName, String serverAddress) {
      return serverAddress != null && !serverAddress.isBlank()
         ? "Hey " + playerName + ", join me on " + serverAddress + "!"
         : "Hey " + playerName + ", want to play Minecraft together?";
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      List<String> online = ctx.mc.level == null ? List.of() : ctx.mc.level.players().stream().map(Player::getScoreboardName).toList();
      List<String> rows = new ArrayList<>();
      rows.add("Friends");

      for (TextSetting setting : this.names) {
         String name = setting.getValue().trim();
         if (!name.isEmpty()) {
            boolean present = online.stream().anyMatch(value -> value.equalsIgnoreCase(name));
            if (present || !this.hideOffline.isEnabled()) {
               rows.add((present ? "[online] " : "[offline] ") + name);
            }
         }
      }

      if (rows.size() == 1) {
         rows.add("Add names in module settings");
      }

      int pad = 7;
      int rowHeight = 13;
      int textWidth = rows.stream().mapToInt(ctx::textWidth).max().orElse(60);
      int panelWidth = textWidth + pad * 2;
      int panelHeight = pad * 2 + rows.size() * rowHeight + 2;
      this.width = (float)panelWidth;
      this.height = (float)panelHeight;
      this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
      pxIcon(ctx, "user", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
      pxText(ctx, rows.get(0), this.x + (float)pad + 12.0F, this.y + (float)pad, this.color());
      ctx.fill(this.x + (float)pad, this.y + (float)pad + 11.0F, this.x + (float)panelWidth - (float)pad, this.y + (float)pad + 12.0F, PX_DIVIDER);
      float textY = this.y + (float)pad + 12.0F + 2.0F;

      for (int i = 1; i < rows.size(); i++) {
         String row = rows.get(i);
         int color = row.startsWith("[online]") ? PX_TEXT : (row.startsWith("[offline]") ? PX_LABEL : PX_LABEL);
         if (row.startsWith("[online]")) {
            ctx.fill(this.x + (float)pad, textY + 3.0F, this.x + (float)pad + 3.0F, textY + 6.0F, this.color());
            pxText(ctx, row.substring(9), this.x + (float)pad + 7.0F, textY + 1.0F, PX_TEXT);
         } else if (row.startsWith("[offline]")) {
            pxText(ctx, row.substring(10), this.x + (float)pad + 7.0F, textY + 1.0F, PX_LABEL);
         } else {
            pxText(ctx, row, this.x + (float)pad, textY + 1.0F, color);
         }

         textY += (float)rowHeight;
      }
   }
}
