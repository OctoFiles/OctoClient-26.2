package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;

public class AutoRelog extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> height = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("height")
            .description("Reconnect when your Y coordinate is at or below this height.")
            .defaultValue(Integer.valueOf(-2))
            .sliderRange(-64, 320)
            .build()
      );
   private ServerData pendingServer;

   public AutoRelog() {
      super(GlazedAddon.CATEGORY, "auto-relog", "Disconnects at the selected height and immediately reconnects.");
      this.runInMainMenu = true;
   }

   @Override
   public void onActivate() {
      this.pendingServer = null;
   }

   @Override
   public void onDeactivate() {
      this.pendingServer = null;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.isActive()) {
         if (this.pendingServer != null) {
            this.reconnectIfReady();
         } else if (this.mc.player != null && this.mc.level != null && this.mc.player.connection != null) {
            if (!(this.mc.player.getY() > (double)this.height.get().intValue())) {
               ServerData server = this.mc.getCurrentServer();
               if (server != null && server.ip != null && !server.ip.isBlank()) {
                  this.pendingServer = server;
                  this.mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal("AutoRelog: reached Y " + this.height.get())));
                  this.reconnectIfReady();
               } else {
                  this.error("Cannot reconnect: no multiplayer server address is available.", new Object[0]);
                  this.toggle();
               }
            }
         }
      }
   }

   private void reconnectIfReady() {
      if (this.pendingServer != null && this.mc.player == null && this.mc.level == null) {
         ServerData server = this.pendingServer;
         this.toggle();
         ConnectScreen.startConnecting(new TitleScreen(), this.mc, ServerAddress.parseString(server.ip), server, false, null);
      }
   }
}
