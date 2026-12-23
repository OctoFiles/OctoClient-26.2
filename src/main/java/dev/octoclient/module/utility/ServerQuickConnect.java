package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public class ServerQuickConnect extends Module implements Module.Tickable {
   private final TextSetting[] names = new TextSetting[]{
      new TextSetting("Server 1 Name", "Display name for server slot 1", "Server 1", 32),
      new TextSetting("Server 2 Name", "Display name for server slot 2", "Server 2", 32),
      new TextSetting("Server 3 Name", "Display name for server slot 3", "Server 3", 32)
   };
   private final TextSetting[] addresses = new TextSetting[]{
      new TextSetting("Server 1 Address", "Hostname or address for server slot 1", "", 255),
      new TextSetting("Server 2 Address", "Hostname or address for server slot 2", "", 255),
      new TextSetting("Server 3 Address", "Hostname or address for server slot 3", "", 255)
   };
   private final KeybindSetting[] keys = new KeybindSetting[]{
      new KeybindSetting("Server 1 Key", "Connect to server slot 1", 295),
      new KeybindSetting("Server 2 Key", "Connect to server slot 2", 296),
      new KeybindSetting("Server 3 Key", "Connect to server slot 3", 297)
   };
   private final boolean[] wasDown = new boolean[3];

   public ServerQuickConnect() {
      super("Server Quick Connect", "Configure three server slots and connect with hotkeys", 'Q');

      for (int i = 0; i < this.names.length; i++) {
         this.addSetting(this.names[i]);
         this.addSetting(this.addresses[i]);
         this.addSetting(this.keys[i]);
      }
   }

   @Override
   public void onTick(Minecraft client) {
      long window = client.getWindow().handle();

      for (int i = 0; i < this.keys.length; i++) {
         boolean down = this.keys[i].getKeyCode() != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.keys[i].getKeyCode());
         if (down && !this.wasDown[i]) {
            this.connect(client, i);
         }

         this.wasDown[i] = down;
      }
   }

   private void connect(Minecraft client, int index) {
      String address = this.addresses[index].getValue().trim();
      if (address.isEmpty()) {
         System.err.println("[OctoClient] Server slot " + (index + 1) + " has no address configured.");
      } else if (client.level == null && client.gui.screen() != null) {
         String name = this.names[index].getValue().trim();
         if (name.isEmpty()) {
            name = address;
         }

         ServerData server = new ServerData(name, address, Type.OTHER);

         try {
            ConnectScreen.startConnecting(
               client.gui.screen(), client, ServerAddress.parseString(address), server, false, new TransferState(Map.of(), Map.of(), false)
            );
         } catch (IllegalArgumentException var7) {
            System.err.println("[OctoClient] Invalid server address in slot " + (index + 1) + ": " + var7.getMessage());
         }
      } else {
         System.err.println("[OctoClient] Quick Connect is available from menus, not while in a world.");
      }
   }
}
