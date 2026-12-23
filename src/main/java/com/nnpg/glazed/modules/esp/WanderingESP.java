package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.Items;

public class WanderingESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgwebhook = this.settings.createGroup("Webhook");
   private final Setting<Boolean> showTracers = this.sgRender
      .add(new BoolSetting.Builder().name("Show Tracers").description("Draw tracer lines to wandering traders").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("Tracer Color")
            .description("Color of the tracer lines")
            .defaultValue(new SettingColor(0, 255, 0, 127))
            .visible(this.showTracers::get)
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgwebhook
      .add(
         new BoolSetting.Builder()
            .name("Webhook")
            .description("Send webhook notifications when wandering traders are detected")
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
            .description("Automatically disconnect when wandering traders are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<WanderingESP.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when wandering traders are detected"))
               .defaultValue(WanderingESP.Mode.Both))
            .build()
      );
   private final Setting<Boolean> toggleOnFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Toggle when found")
            .description("Automatically toggles the module when a wandering trader is detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Set<Integer> detectedTraders = new HashSet<>();
   private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();

   public WanderingESP() {
      super(GlazedAddon.esp, "wandering-esp", "Detects wandering traders in the world");
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Set<Integer> currentTraders = new HashSet<>();

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof WanderingTrader) {
               WanderingTrader trader = (WanderingTrader)entity;
               currentTraders.add(entity.getId());
               if (this.showTracers.get()) {
                  double x = VersionUtil.getPrevX(entity) + (entity.getX() - VersionUtil.getPrevX(entity)) * (double)event.tickDelta;
                  double y = VersionUtil.getPrevY(entity) + (entity.getY() - VersionUtil.getPrevY(entity)) * (double)event.tickDelta;
                  double z = VersionUtil.getPrevZ(entity) + (entity.getZ() - VersionUtil.getPrevZ(entity)) * (double)event.tickDelta;
                  double height = trader.getBoundingBox().maxY - trader.getBoundingBox().minY;
                  y += height / 2.0;
                  Color color = new Color(this.tracerColor.get());
                  event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, x, y, z, color);
               }
            }
         }

         if (!currentTraders.isEmpty() && !currentTraders.equals(this.detectedTraders)) {
            Set<Integer> newTraders = new HashSet<>(currentTraders);
            newTraders.removeAll(this.detectedTraders);
            if (!newTraders.isEmpty()) {
               this.detectedTraders.addAll(newTraders);
               this.handleTraderDetection(newTraders.size());
            }
         } else if (currentTraders.isEmpty()) {
            this.detectedTraders.clear();
         }
      }
   }

   private void handleTraderDetection(int traderCount) {
      String message = traderCount == 1 ? "Wandering trader detected!" : String.format("%d wandering traders detected!", traderCount);
      switch ((WanderingESP.Mode)this.notificationMode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info("(highlight)%s", new Object[]{message});
            }
            break;
         case Toast:
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.EMERALD).build());
            break;
         case Both:
            if (this.notifications.get()) {
               this.info("(highlight)%s", new Object[]{message});
            }

            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.EMERALD).build());
      }

      if (this.enableWebhook.get()) {
         this.sendWebhookNotification(traderCount);
      }

      if (this.toggleOnFind.get()) {
         this.toggle();
      }

      if (this.enableDisconnect.get()) {
         this.disconnectFromServer(message);
      }
   }

   private void sendWebhookNotification(int traderCount) {
      String url = this.webhookUrl.get().trim();
      if (url.isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         CompletableFuture.runAsync(
            () -> {
               try {
                  String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
                  String messageContent = "";
                  if (this.selfPing.get() && !this.discordId.get().trim().isEmpty()) {
                     messageContent = String.format("<@%s>", this.discordId.get().trim());
                  }

                  String traderText = traderCount == 1 ? "trader" : "traders";
                  String description = String.format("%d wandering %s detected!", traderCount, traderText);
                  String coordinates = "Unknown";
                  if (this.mc.player != null) {
                     coordinates = String.format("X: %.0f, Y: %.0f, Z: %.0f", this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
                  }

                  String jsonPayload = String.format(
                     "{\"content\":\"%s\",\"username\":\"WanderingESP\",\"avatar_url\":\"https://i.imgur.com/OL2y1cr.png\",\"embeds\":[{\"title\":\"\ud83d\uded2 Wandering Trader Alert\",\"description\":\"%s\",\"color\":65280,\"thumbnail\":{\"url\":\"https://i.imgur.com/OL2y1cr.png\"},\"fields\":[{\"name\":\"Count\",\"value\":\"%d\",\"inline\":true},{\"name\":\"Server\",\"value\":\"%s\",\"inline\":true},{\"name\":\"Coordinates\",\"value\":\"%s\",\"inline\":false},{\"name\":\"Time\",\"value\":\"<t:%d:R>\",\"inline\":true}],\"footer\":{\"text\":\"Sent by Glazed\"}}]}",
                     messageContent.replace("\"", "\\\""),
                     description.replace("\"", "\\\""),
                     traderCount,
                     serverInfo.replace("\"", "\\\""),
                     coordinates.replace("\"", "\\\""),
                     System.currentTimeMillis() / 1000L
                  );
                  HttpRequest request = HttpRequest.newBuilder()
                     .uri(URI.create(url))
                     .header("Content-Type", "application/json")
                     .POST(BodyPublishers.ofString(jsonPayload))
                     .timeout(Duration.ofSeconds(30L))
                     .build();
                  HttpResponse<String> response = this.httpClient.send(request, BodyHandlers.ofString());
                  if (response.statusCode() == 204) {
                     if (this.notifications.get()) {
                        this.info("Webhook notification sent successfully", new Object[0]);
                     }
                  } else if (this.notifications.get()) {
                     this.error("Webhook failed with status: " + response.statusCode(), new Object[0]);
                  }
               } catch (InterruptedException | IOException var11) {
                  if (this.notifications.get()) {
                     this.error("Failed to send webhook: " + var11.getMessage(), new Object[0]);
                  }
               }
            }
         );
      }
   }

   private void disconnectFromServer(String reason) {
      if (this.mc.level != null && this.mc.getConnection() != null) {
         this.mc.getConnection().getConnection().disconnect(Component.literal(reason));
         if (this.notifications.get()) {
            this.info("Disconnected from server - " + reason, new Object[0]);
         }
      }
   }

   @Override
   public void onActivate() {
      this.detectedTraders.clear();
   }

   @Override
   public void onDeactivate() {
      this.detectedTraders.clear();
   }

   @Override
   public String getInfoString() {
      return this.detectedTraders.isEmpty() ? null : String.valueOf(this.detectedTraders.size());
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
