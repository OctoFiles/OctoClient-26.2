package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.HashSet;
import java.util.Set;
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
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.item.Items;

public class LamaESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgwebhook = this.settings.createGroup("Webhook");
   private final Setting<Boolean> showTracers = this.sgRender
      .add(new BoolSetting.Builder().name("Show Tracers").description("Draw tracer lines to llamas").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("Tracer Color")
            .description("Color of the tracer lines")
            .defaultValue(new SettingColor(255, 165, 0, 127))
            .visible(this.showTracers::get)
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgwebhook
      .add(
         new BoolSetting.Builder()
            .name("Webhook")
            .description("Send webhook notifications when llamas are detected")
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
            .description("Automatically disconnect when llamas are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<LamaESP.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when llamas are detected"))
               .defaultValue(LamaESP.Mode.Both))
            .build()
      );
   private final Setting<Boolean> toggleOnFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Toggle when found")
            .description("Automatically toggles the module when a llama is detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Set<Integer> detectedLlamas = new HashSet<>();

   public LamaESP() {
      super(GlazedAddon.esp, "lama-esp", "Detects llamas in the world");
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Set<Integer> currentLlamas = new HashSet<>();

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity instanceof Llama) {
               Llama llama = (Llama)entity;
               currentLlamas.add(entity.getId());
               if (this.showTracers.get()) {
                  double x = VersionUtil.getPrevX(entity) + (entity.getX() - VersionUtil.getPrevX(entity)) * (double)event.tickDelta;
                  double y = VersionUtil.getPrevY(entity) + (entity.getY() - VersionUtil.getPrevY(entity)) * (double)event.tickDelta;
                  double z = VersionUtil.getPrevZ(entity) + (entity.getZ() - VersionUtil.getPrevZ(entity)) * (double)event.tickDelta;
                  double height = llama.getBoundingBox().maxY - llama.getBoundingBox().minY;
                  y += height / 2.0;
                  Color color = new Color(this.tracerColor.get());
                  event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, x, y, z, color);
               }
            }
         }

         if (!currentLlamas.isEmpty() && !currentLlamas.equals(this.detectedLlamas)) {
            Set<Integer> newLlamas = new HashSet<>(currentLlamas);
            newLlamas.removeAll(this.detectedLlamas);
            if (!newLlamas.isEmpty()) {
               this.detectedLlamas.addAll(newLlamas);
               this.handleLlamaDetection(newLlamas.size());
            }
         } else if (currentLlamas.isEmpty()) {
            this.detectedLlamas.clear();
         }
      }
   }

   private void handleLlamaDetection(int llamaCount) {
      String message = llamaCount == 1 ? "Llama detected!" : String.format("%d llamas detected!", llamaCount);
      switch ((LamaESP.Mode)this.notificationMode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info("(highlight)%s", new Object[]{message});
            }
            break;
         case Toast:
            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.LEAD).build());
            break;
         case Both:
            if (this.notifications.get()) {
               this.info("(highlight)%s", new Object[]{message});
            }

            this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.LEAD).build());
      }

      if (this.enableWebhook.get()) {
         this.sendWebhookNotification(llamaCount);
      }

      if (this.toggleOnFind.get()) {
         this.toggle();
      }

      if (this.enableDisconnect.get()) {
         this.disconnectFromServer(message);
      }
   }

   private void sendWebhookNotification(int llamaCount) {
      if (this.webhookUrl.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         String llamaText = llamaCount == 1 ? "llama" : "llamas";
         String coordinates = "Unknown";
         if (this.mc.player != null) {
            coordinates = String.format("X: %.0f, Y: %.0f, Z: %.0f", this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
         }

         String avatar = "https://minecraft.wiki/images/f/f4/Llama_BE2.png";
         GlazedWebhook.to(this.webhookUrl.get())
            .username("LamaESP")
            .avatar(avatar)
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83e\udd99 Llama Alert")
            .description(String.format("%d %s detected!", llamaCount, llamaText))
            .color(16753920)
            .thumbnail(avatar)
            .field("Count", String.valueOf(llamaCount), true)
            .field("Server", serverInfo, true)
            .field("Coordinates", coordinates, false)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .onError(message -> {
               if (this.notifications.get()) {
                  this.error("Failed to send webhook: " + message, new Object[0]);
               }
            })
            .send();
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
      this.detectedLlamas.clear();
   }

   @Override
   public void onDeactivate() {
      this.detectedLlamas.clear();
   }

   @Override
   public String getInfoString() {
      return this.detectedLlamas.isEmpty() ? null : String.valueOf(this.detectedLlamas.size());
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
