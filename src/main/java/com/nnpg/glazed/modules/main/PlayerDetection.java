package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedScheduler;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.ModuleListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public class PlayerDetection extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgwhitelist = this.settings.createGroup("Whitelist");
   private final SettingGroup sgwebhook = this.settings.createGroup("Webhook");
   private final SettingGroup sgPanicPay = this.settings.createGroup("Panic Pay");
   private static final Set<String> PERMANENT_WHITELIST = new HashSet<>(Arrays.asList("FreeCamera"));
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<List<String>> userWhitelist = this.sgwhitelist
      .add(new StringListSetting.Builder().name("User Whitelist").description("List of player names to ignore").defaultValue(new ArrayList<>()).build());
   private final Setting<List<Module>> modulesToToggle = this.sgGeneral
      .add(
         new ModuleListSetting.Builder()
            .name("Modules To Toggle")
            .description("Select modules to toggle when a non-whitelisted player is detected")
            .defaultValue(new ArrayList<>())
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgwebhook
      .add(
         new BoolSetting.Builder()
            .name("Webhook")
            .description("Send webhook notifications when players are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<String> webhookUrl = this.sgwebhook
      .add(new StringSetting.Builder().name("Webhook URL").description("Discord webhook URL").defaultValue("").visible(this.enableWebhook::get).build());
   private final Setting<Boolean> selfPing = this.sgwebhook
      .add(
         new BoolSetting.Builder()
            .name("Self Ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.enableWebhook::get)
            .build()
      );
   private final Setting<String> discordId = this.sgwebhook
      .add(
         new StringSetting.Builder()
            .name("Discord ID")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.enableWebhook.get() && this.selfPing.get())
            .build()
      );
   private final Setting<Boolean> enableDisconnect = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Disconnect")
            .description("Automatically disconnect when players are detected")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<PlayerDetection.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when players are detected"))
               .defaultValue(PlayerDetection.Mode.Both))
            .build()
      );
   private final Setting<Boolean> toggleonplayer = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Toggle when a player is detected")
            .description("Automatically toggles THIS module when a player is detected")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> enablePanicPay = this.sgPanicPay
      .add(
         new BoolSetting.Builder()
            .name("Enable Panic Pay")
            .description("Automatically send specified amount of money to target player when non-whitelisted player detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<String> panicPayTarget = this.sgPanicPay
      .add(
         new StringSetting.Builder()
            .name("Target Player")
            .description("Player to send money to when panic pay is triggered")
            .defaultValue("")
            .visible(this.enablePanicPay::get)
            .build()
      );
   private final Setting<String> panicPayAmount = this.sgPanicPay
      .add(
         new StringSetting.Builder()
            .name("Amount")
            .description("Amount of money to send (e.g., 1000, 500.50)")
            .defaultValue("")
            .visible(this.enablePanicPay::get)
            .build()
      );
   private final Set<String> detectedPlayers = new HashSet<>();

   public PlayerDetection() {
      super(GlazedAddon.CATEGORY, "player-detection", "Detects when players are in the world");
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Set<String> currentPlayers = new HashSet<>();
         String currentPlayerName = this.mc.player.getGameProfile().name();
         Set<String> fullWhitelist = new HashSet<>(PERMANENT_WHITELIST);
         fullWhitelist.addAll(this.userWhitelist.get());
         AdminList adminList = Modules.get().get(AdminList.class);

         for (Player player : this.mc.level.players()) {
            if (player != this.mc.player) {
               String playerName = player.getGameProfile().name();
               if (!playerName.equals(currentPlayerName) && !fullWhitelist.contains(playerName) && (adminList == null || !adminList.isAdmin(playerName))) {
                  currentPlayers.add(playerName);
               }
            }
         }

         if (!currentPlayers.isEmpty() && !currentPlayers.equals(this.detectedPlayers)) {
            this.detectedPlayers.clear();
            this.detectedPlayers.addAll(currentPlayers);
            this.handlePlayerDetection(currentPlayers);
         } else if (currentPlayers.isEmpty()) {
            this.detectedPlayers.clear();
         }
      }
   }

   private void handlePlayerDetection(Set<String> players) {
      String playerList = String.join(", ", players);
      switch ((PlayerDetection.Mode)this.notificationMode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info("Player(s) detected: (highlight)%s", new Object[]{playerList});
            }
            break;
         case Toast:
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text("Player Detected!").icon(Items.PLAYER_HEAD).build());
            break;
         case Both:
            if (this.notifications.get()) {
               this.info("Player(s) detected: (highlight)%s", new Object[]{playerList});
            }

            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text("Player Detected!").icon(Items.PLAYER_HEAD).build());
      }

      ChatUtils.sendPlayerMsg("#stop");

      for (Module m : this.modulesToToggle.get()) {
         m.toggle();
         if (this.notifications.get()) {
            this.info("Toggled module: (highlight)%s", new Object[]{m.title});
         }
      }

      if (this.enablePanicPay.get()) {
         String target = this.panicPayTarget.get().trim();
         String amount = this.panicPayAmount.get().trim();
         if (!target.isEmpty() && !amount.isEmpty()) {
            String payCommand = String.format("/pay %s %s", target, amount);
            ChatUtils.sendPlayerMsg(payCommand);
            if (this.notifications.get()) {
               this.info("Panic pay executed: sent %s to %s", new Object[]{amount, target});
            }
         } else if (target.isEmpty()) {
            if (this.notifications.get()) {
               this.warning("Panic pay target not set!", new Object[0]);
            }
         } else if (amount.isEmpty() && this.notifications.get()) {
            this.warning("Panic pay amount not set!", new Object[0]);
         }
      }

      if (this.enableWebhook.get()) {
         this.sendWebhookNotification(players);
      }

      if (this.toggleonplayer.get()) {
         this.toggle();
      }

      if (this.enableDisconnect.get()) {
         GlazedScheduler.schedule(() -> this.disconnectFromServer(playerList), 500L, TimeUnit.MILLISECONDS);
      }
   }

   private void sendWebhookNotification(Set<String> players) {
      if (this.webhookUrl.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         GlazedWebhook.Builder webhook = GlazedWebhook.to(this.webhookUrl.get())
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83d\udea8 Player Detection Alert")
            .description("Player(s) detected on server!")
            .color(15158332)
            .field("Players", String.join(", ", players), false)
            .field("Server", serverInfo, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true);
         if (this.enablePanicPay.get() && !this.panicPayTarget.get().trim().isEmpty() && !this.panicPayAmount.get().trim().isEmpty()) {
            webhook.field(
               "Panic Pay", String.format("Activated - Target: %s, Amount: %s", this.panicPayTarget.get().trim(), this.panicPayAmount.get().trim()), true
            );
         }

         webhook.onError(message -> {
            if (this.notifications.get()) {
               this.error("Failed to send webhook: " + message, new Object[0]);
            }
         }).send();
      }
   }

   private void disconnectFromServer(String playerList) {
      if (this.mc.level != null && this.mc.getConnection() != null) {
         String reason = "Player(s) detected: " + playerList;
         this.mc.getConnection().getConnection().disconnect(Component.literal(reason));
         if (this.notifications.get()) {
            this.info("Disconnected from server - " + reason, new Object[0]);
         }
      }
   }

   @Override
   public void onActivate() {
      this.detectedPlayers.clear();
   }

   @Override
   public void onDeactivate() {
      this.detectedPlayers.clear();
   }

   @Override
   public String getInfoString() {
      return this.detectedPlayers.isEmpty() ? null : String.valueOf(this.detectedPlayers.size());
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
