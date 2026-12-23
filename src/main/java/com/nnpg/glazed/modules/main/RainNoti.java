package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.orbit.EventHandler;

public class RainNoti extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<Boolean> sendNotifications = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("notifications")
            .description("Send in-game notifications when it starts raining.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<RainNoti.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                     .description("The mode to use for notifications."))
                  .defaultValue(RainNoti.Mode.Both))
               .visible(this.sendNotifications::get))
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("webhook")
            .description("Send webhook notifications when it starts raining")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(new StringSetting.Builder().name("webhook-url").description("Discord webhook URL").defaultValue("").visible(this.enableWebhook::get).build());
   private final Setting<Boolean> selfPing = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("self-ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.enableWebhook::get)
            .build()
      );
   private final Setting<String> discordId = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.enableWebhook.get() && this.selfPing.get())
            .build()
      );
   private boolean wasRaining = false;

   public RainNoti() {
      super(GlazedAddon.CATEGORY, "rain-noti", "Notifies when it starts raining in-game.");
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.level != null) {
         boolean raining = this.mc.level.isRaining();
         if (raining && !this.wasRaining) {
            this.notifyRainStart();
         }

         this.wasRaining = raining;
      }
   }

   private void notifyRainStart() {
      if (this.sendNotifications.get()) {
         switch ((RainNoti.Mode)this.notificationMode.get()) {
            case Chat:
               this.info("It has started raining!", new Object[0]);
               break;
            case Toast:
               this.mc.gui.toastManager().addToast(new MeteorToast.Builder("Weather Alert").text("It has started raining!").build());
               break;
            case Both:
               this.info("It has started raining!", new Object[0]);
               this.mc.gui.toastManager().addToast(new MeteorToast.Builder("Weather Alert").text("It has started raining!").build());
         }
      }

      if (this.enableWebhook.get()) {
         this.sendWebhookNotification();
      }
   }

   private void sendWebhookNotification() {
      if (this.webhookUrl.get().trim().isEmpty()) {
         this.warning("Webhook URL not configured!", new Object[0]);
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Singleplayer";
         GlazedWebhook.to(this.webhookUrl.get())
            .username("RainNoti")
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83c\udf27 Rain Started!")
            .description("It has started raining in-game.")
            .color(3447003)
            .field("Server", serverInfo, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .footer("RainNoti")
            .onError(message -> this.error("Failed to send webhook: " + message, new Object[0]))
            .send();
      }
   }

   @Override
   public WWidget getWidget(GuiTheme theme) {
      WVerticalList list = theme.verticalList();
      WButton reset = list.add(theme.button("Reset Raining State")).widget();
      reset.action = () -> {
         this.wasRaining = false;
         this.info("Rain state reset.", new Object[0]);
      };
      return list;
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
