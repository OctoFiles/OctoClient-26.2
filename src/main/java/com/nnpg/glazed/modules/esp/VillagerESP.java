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
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;

public class VillagerESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgwebhook = this.settings.createGroup("Webhook");
   private final Setting<VillagerESP.DetectionMode> detectionMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("Detection Mode"))
                  .description("What type of villagers to detect"))
               .defaultValue(VillagerESP.DetectionMode.Both))
            .build()
      );
   private final Setting<Boolean> showTracers = this.sgRender
      .add(new BoolSetting.Builder().name("Show Tracers").description("Draw tracer lines to villagers").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> villagerTracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("Villager Tracer Color")
            .description("Color of the tracer lines for regular villagers")
            .defaultValue(new SettingColor(0, 255, 0, 127))
            .visible(
               () -> this.showTracers.get()
                     && (this.detectionMode.get() == VillagerESP.DetectionMode.Villagers || this.detectionMode.get() == VillagerESP.DetectionMode.Both)
            )
            .build()
      );
   private final Setting<SettingColor> zombieVillagerTracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("Zombie Villager Tracer Color")
            .description("Color of the tracer lines for zombie villagers")
            .defaultValue(new SettingColor(255, 0, 0, 127))
            .visible(
               () -> this.showTracers.get()
                     && (this.detectionMode.get() == VillagerESP.DetectionMode.ZombieVillagers || this.detectionMode.get() == VillagerESP.DetectionMode.Both)
            )
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgwebhook
      .add(
         new BoolSetting.Builder()
            .name("Webhook")
            .description("Send webhook notifications when villagers are detected")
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
            .description("Automatically disconnect when villagers are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<VillagerESP.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when villagers are detected"))
               .defaultValue(VillagerESP.Mode.Both))
            .build()
      );
   private final Setting<Boolean> toggleOnFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Toggle when found")
            .description("Automatically toggles the module when villagers are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Set<Integer> detectedVillagers = new HashSet<>();

   public VillagerESP() {
      super(GlazedAddon.esp, "villager-esp", "Detects villagers and zombie villagers in the world");
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Set<Integer> currentVillagers = new HashSet<>();
         int villagerCount = 0;
         int zombieVillagerCount = 0;

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            boolean shouldDetect = false;
            Color tracerColor = null;
            if (!(entity instanceof Villager)
               || this.detectionMode.get() != VillagerESP.DetectionMode.Villagers && this.detectionMode.get() != VillagerESP.DetectionMode.Both) {
               if (entity instanceof ZombieVillager
                  && (this.detectionMode.get() == VillagerESP.DetectionMode.ZombieVillagers || this.detectionMode.get() == VillagerESP.DetectionMode.Both)) {
                  shouldDetect = true;
                  tracerColor = new Color(this.zombieVillagerTracerColor.get());
                  zombieVillagerCount++;
               }
            } else {
               shouldDetect = true;
               tracerColor = new Color(this.villagerTracerColor.get());
               villagerCount++;
            }

            if (shouldDetect) {
               currentVillagers.add(entity.getId());
               if (this.showTracers.get()) {
                  double x = VersionUtil.getPrevX(entity) + (entity.getX() - VersionUtil.getPrevX(entity)) * (double)event.tickDelta;
                  double y = VersionUtil.getPrevY(entity) + (entity.getY() - VersionUtil.getPrevY(entity)) * (double)event.tickDelta;
                  double z = VersionUtil.getPrevZ(entity) + (entity.getZ() - VersionUtil.getPrevZ(entity)) * (double)event.tickDelta;
                  double height = entity.getBoundingBox().maxY - entity.getBoundingBox().minY;
                  y += height / 2.0;
                  event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, x, y, z, tracerColor);
               }
            }
         }

         if (!currentVillagers.isEmpty() && !currentVillagers.equals(this.detectedVillagers)) {
            Set<Integer> newVillagers = new HashSet<>(currentVillagers);
            newVillagers.removeAll(this.detectedVillagers);
            if (!newVillagers.isEmpty()) {
               this.detectedVillagers.addAll(newVillagers);
               this.handleVillagerDetection(villagerCount, zombieVillagerCount);
            }
         } else if (currentVillagers.isEmpty()) {
            this.detectedVillagers.clear();
         }
      }
   }

   private void handleVillagerDetection(int villagerCount, int zombieVillagerCount) {
      String message = this.buildDetectionMessage(villagerCount, zombieVillagerCount);
      switch ((VillagerESP.Mode)this.notificationMode.get()) {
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
         this.sendWebhookNotification(villagerCount, zombieVillagerCount);
      }

      if (this.toggleOnFind.get()) {
         this.toggle();
      }

      if (this.enableDisconnect.get()) {
         this.disconnectFromServer(message);
      }
   }

   private String buildDetectionMessage(int villagerCount, int zombieVillagerCount) {
      int totalCount = villagerCount + zombieVillagerCount;
      if (this.detectionMode.get() == VillagerESP.DetectionMode.Villagers) {
         return villagerCount == 1 ? "Villager detected!" : String.format("%d villagers detected!", villagerCount);
      } else if (this.detectionMode.get() == VillagerESP.DetectionMode.ZombieVillagers) {
         return zombieVillagerCount == 1 ? "Zombie villager detected!" : String.format("%d zombie villagers detected!", zombieVillagerCount);
      } else if (villagerCount > 0 && zombieVillagerCount > 0) {
         return String.format("%d villagers and %d zombie villagers detected!", villagerCount, zombieVillagerCount);
      } else if (villagerCount > 0) {
         return villagerCount == 1 ? "Villager detected!" : String.format("%d villagers detected!", villagerCount);
      } else {
         return zombieVillagerCount == 1 ? "Zombie villager detected!" : String.format("%d zombie villagers detected!", zombieVillagerCount);
      }
   }

   private void sendWebhookNotification(int villagerCount, int zombieVillagerCount) {
      if (this.webhookUrl.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         String coordinates = "Unknown";
         if (this.mc.player != null) {
            coordinates = String.format("X: %.0f, Y: %.0f, Z: %.0f", this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
         }

         String avatar = "https://i.imgur.com/OL2y1cr.png";
         GlazedWebhook.Builder webhook = GlazedWebhook.to(this.webhookUrl.get())
            .username("VillagerESP")
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83c\udfd8️ Villager Alert")
            .description(this.buildDetectionMessage(villagerCount, zombieVillagerCount))
            .color(65280)
            .thumbnail(avatar)
            .field("Server", serverInfo, true);
         if (villagerCount > 0) {
            webhook.field("Villagers", String.valueOf(villagerCount), true);
         }

         if (zombieVillagerCount > 0) {
            webhook.field("Zombie Villagers", String.valueOf(zombieVillagerCount), true);
         }

         webhook.field("Coordinates", coordinates, false).field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true).onError(message -> {
            if (this.notifications.get()) {
               this.error("Failed to send webhook: " + message, new Object[0]);
            }
         }).send();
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
      this.detectedVillagers.clear();
   }

   @Override
   public void onDeactivate() {
      this.detectedVillagers.clear();
   }

   @Override
   public String getInfoString() {
      return this.detectedVillagers.isEmpty() ? null : String.valueOf(this.detectedVillagers.size());
   }

   public static enum DetectionMode {
      Villagers("Villagers"),
      ZombieVillagers("Zombie Villagers"),
      Both("Both");

      private final String name;

      private DetectionMode(String name) {
         this.name = name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
