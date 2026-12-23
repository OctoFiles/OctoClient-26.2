package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.item.Items;

public class TabDetector extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<List<String>> targetPlayers = this.sgGeneral
      .add(
         new StringListSetting.Builder()
            .name("target-players")
            .description("List of player names to detect when they join")
            .defaultValue(new ArrayList<>())
            .build()
      );
   private final Setting<TabDetector.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when target players are detected"))
               .defaultValue(TabDetector.Mode.Both))
            .build()
      );
   private final Setting<Boolean> logOffline = this.sgGeneral
      .add(new BoolSetting.Builder().name("log-offline").description("Also log when target players go offline").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Set<String> currentTargetPlayers = new HashSet<>();
   private final Set<String> previousTargetPlayers = new HashSet<>();

   public TabDetector() {
      super(GlazedAddon.CATEGORY, "tab-detector", "Detects when specific players join or leave the server");
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.getConnection() != null) {
         this.currentTargetPlayers.clear();

         for (PlayerInfo entry : this.mc.getConnection().getOnlinePlayers()) {
            String playerName = entry.getProfile().name();

            for (String targetName : this.targetPlayers.get()) {
               if (targetName.equalsIgnoreCase(playerName)) {
                  this.currentTargetPlayers.add(playerName);
                  break;
               }
            }
         }

         Set<String> newPlayers = new HashSet<>(this.currentTargetPlayers);
         newPlayers.removeAll(this.previousTargetPlayers);
         if (!newPlayers.isEmpty()) {
            this.handlePlayerJoin(newPlayers);
         }

         if (this.logOffline.get()) {
            Set<String> leftPlayers = new HashSet<>(this.previousTargetPlayers);
            leftPlayers.removeAll(this.currentTargetPlayers);
            if (!leftPlayers.isEmpty()) {
               this.handlePlayerLeave(leftPlayers);
            }
         }

         this.previousTargetPlayers.clear();
         this.previousTargetPlayers.addAll(this.currentTargetPlayers);
      }
   }

   private void handlePlayerJoin(Set<String> players) {
      String playerList = String.join(", ", players);
      String message = players.size() == 1
         ? String.format("Target player joined: (highlight)%s", playerList)
         : String.format("Target players joined: (highlight)%s", playerList);
      switch ((TabDetector.Mode)this.notificationMode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }
            break;
         case Toast:
            String toastMessage = players.size() == 1 ? "Target Player Joined!" : "Target Players Joined!";
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(toastMessage).icon(Items.PLAYER_HEAD).build());
            break;
         case Both:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }

            String toastMessage = players.size() == 1 ? "Target Player Joined!" : "Target Players Joined!";
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(toastMessage).icon(Items.PLAYER_HEAD).build());
      }
   }

   private void handlePlayerLeave(Set<String> players) {
      String playerList = String.join(", ", players);
      String message = players.size() == 1
         ? String.format("Target player left: (highlight)%s", playerList)
         : String.format("Target players left: (highlight)%s", playerList);
      switch ((TabDetector.Mode)this.notificationMode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }
            break;
         case Toast:
            String toastMessage = players.size() == 1 ? "Target Player Left!" : "Target Players Left!";
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(toastMessage).icon(Items.BARRIER).build());
            break;
         case Both:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }

            String toastMessage = players.size() == 1 ? "Target Player Left!" : "Target Players Left!";
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(toastMessage).icon(Items.BARRIER).build());
      }
   }

   @Override
   public void onActivate() {
      this.currentTargetPlayers.clear();
      this.previousTargetPlayers.clear();
      if (this.mc.getConnection() != null) {
         for (PlayerInfo entry : this.mc.getConnection().getOnlinePlayers()) {
            String playerName = entry.getProfile().name();

            for (String targetName : this.targetPlayers.get()) {
               if (targetName.equalsIgnoreCase(playerName)) {
                  this.previousTargetPlayers.add(playerName);
                  break;
               }
            }
         }
      }
   }

   @Override
   public void onDeactivate() {
      this.currentTargetPlayers.clear();
      this.previousTargetPlayers.clear();
   }

   @Override
   public String getInfoString() {
      if (this.currentTargetPlayers.isEmpty()) {
         return this.targetPlayers.get().isEmpty() ? "No targets" : null;
      } else {
         return String.valueOf(this.currentTargetPlayers.size());
      }
   }

   public static enum Mode {
      Chat("Chat"),
      Toast("Toast"),
      Both("Both");

      private final String name;

      private Mode(String name) {
         this.name = name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }
}
