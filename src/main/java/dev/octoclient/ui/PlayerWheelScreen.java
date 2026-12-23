package dev.octoclient.ui;

import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.utility.Emotes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

public class PlayerWheelScreen extends Screen {
   private final String playerName;
   private final Screen parent;

   public PlayerWheelScreen(String playerName, Screen parent) {
      super(Component.literal("Player Actions"));
      this.playerName = playerName;
      this.parent = parent;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.fill(0, 0, this.width, this.height, -1728053248);
      int cx = this.width / 2;
      int cy = this.height / 2;
      graphics.centeredText(this.font, Component.literal("Player: " + this.playerName), cx, cy - 100, -1);
      this.drawChoice(graphics, cx, cy - 55, Friends.isFriend(this.playerName) ? "Remove Friend" : "Add Friend", -13349829);
      this.drawChoice(graphics, cx + 82, cy, "Invite (copy)", -13352869);
      this.drawChoice(graphics, cx, cy + 55, "Emote", -10862746);
      this.drawChoice(graphics, cx - 82, cy, "Copy Name", -10728654);
      graphics.centeredText(this.font, Component.literal("Right-click a player name to open this menu"), cx, cy + 94, -4670520);
   }

   private void drawChoice(GuiGraphicsExtractor graphics, int cx, int cy, String label, int color) {
      graphics.fill(cx - 52, cy - 12, cx + 52, cy + 12, color);
      graphics.centeredText(this.font, label, cx, cy - 4, -1);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 1) {
         this.onClose();
         return true;
      } else if (event.button() != 0) {
         return super.mouseClicked(event, doubleClick);
      } else {
         int x = (int)event.x();
         int y = (int)event.y();
         int cx = this.width / 2;
         int cy = this.height / 2;
         if (this.inside(x, y, cx, cy - 55)) {
            boolean wasFriend = Friends.isFriend(this.playerName);
            boolean changed = Friends.toggleFriend(this.playerName);
            this.showMessage(
               changed
                  ? (wasFriend ? "Removed " : "Added ") + this.playerName + (wasFriend ? " from" : " to") + " friends."
                  : "Friend list is full or the name is invalid."
            );
         } else if (this.inside(x, y, cx + 82, cy)) {
            ServerData server = Minecraft.getInstance().getCurrentServer();
            String address = server == null ? null : server.ip;
            Minecraft.getInstance().keyboardHandler.setClipboard(Friends.invitationText(this.playerName, address));
            this.showMessage("Invitation text copied to clipboard.");
         } else if (this.inside(x, y, cx, cy + 55)) {
            this.showMessage(Emotes.playSelected() ? "Emote started." : "Enable Emotes to play a pose.");
         } else if (this.inside(x, y, cx - 82, cy)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.playerName);
            this.showMessage("Player name copied.");
         } else {
            this.onClose();
         }

         return true;
      }
   }

   private boolean inside(int x, int y, int cx, int cy) {
      return x >= cx - 52 && x <= cx + 52 && y >= cy - 12 && y <= cy + 12;
   }

   private void showMessage(String message) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         client.player.sendSystemMessage(Component.literal(message));
      }

      this.onClose();
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreenAndShow(this.parent);
   }
}
