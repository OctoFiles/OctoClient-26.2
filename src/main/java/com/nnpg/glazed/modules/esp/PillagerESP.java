package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PillagerESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final SettingGroup sgESP = this.settings.createGroup("ESP");
   private final SettingGroup sgTracers = this.settings.createGroup("Tracers");
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<Integer> maxDistance = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-distance")
            .description("Maximum distance to render pillagers")
            .defaultValue(Integer.valueOf(128))
            .range(16, 256)
            .sliderRange(16, 256)
            .build()
      );
   private final Setting<Boolean> showCount = this.sgGeneral
      .add(new BoolSetting.Builder().name("show-count").description("Show pillager count in chat").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<PillagerESP.NotificationMode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when pillagers are detected"))
               .defaultValue(PillagerESP.NotificationMode.Both))
            .build()
      );
   private final Setting<Boolean> toggleOnFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("toggle-when-found")
            .description("Automatically toggles the module when pillagers are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> enableDisconnect = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("disconnect")
            .description("Automatically disconnect when pillagers are detected")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> espColor = this.sgESP
      .add(new ColorSetting.Builder().name("esp-color").description("Color of pillager ESP").defaultValue(new SettingColor(255, 0, 0, 100)).build());
   private final Setting<ShapeMode> shapeMode = this.sgESP
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("How the ESP shapes are rendered"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracersEnabled = this.sgTracers
      .add(new BoolSetting.Builder().name("tracers-enabled").description("Enable tracers to pillagers").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracerColor = this.sgTracers
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Color of tracers")
            .defaultValue(new SettingColor(255, 0, 0, 255))
            .visible(this.tracersEnabled::get)
            .build()
      );
   private final Setting<PillagerESP.TracersMode> tracersMode = this.sgTracers
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("tracers-mode"))
                     .description("How tracers are rendered"))
                  .defaultValue(PillagerESP.TracersMode.Line))
               .visible(this.tracersEnabled::get))
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("webhook")
            .description("Send webhook notifications when pillagers are detected")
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
   private final List<Pillager> pillagers = new ArrayList<>();
   private final Set<Integer> detectedPillagers = new HashSet<>();
   private int lastPillagerCount = 0;

   public PillagerESP() {
      super(GlazedAddon.esp, "pillager-esp", "ESP for pillagers with tracers, webhook notifications and info display");
   }

   @Override
   public void onActivate() {
      this.pillagers.clear();
      this.detectedPillagers.clear();
      this.lastPillagerCount = 0;
   }

   @Override
   public void onDeactivate() {
      this.pillagers.clear();
      this.detectedPillagers.clear();
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && event.renderer != null) {
         try {
            this.pillagers.clear();
            Set<Integer> currentPillagers = new HashSet<>();

            for (Entity entity : this.mc.level.entitiesForRendering()) {
               if (entity instanceof Pillager) {
                  Pillager pillager = (Pillager)entity;
                  double distance = (double)this.mc.player.distanceTo(pillager);
                  if (distance <= (double)this.maxDistance.get().intValue()) {
                     this.pillagers.add(pillager);
                     currentPillagers.add(entity.getId());
                  }
               }
            }

            if (this.showCount.get() && this.pillagers.size() != this.lastPillagerCount) {
               if (this.pillagers.size() > 0) {
                  String message = "Found " + this.pillagers.size() + " pillager(s) nearby";
                  switch ((PillagerESP.NotificationMode)this.notificationMode.get()) {
                     case Chat:
                        if (this.notifications.get()) {
                           this.info("§5[§dPillagerESP§5] §c" + message, new Object[0]);
                        }
                        break;
                     case Toast:
                        this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.CROSSBOW).build());
                        break;
                     case Both:
                        if (this.notifications.get()) {
                           this.info("§5[§dPillagerESP§5] §c" + message, new Object[0]);
                        }

                        this.mc.gui.toastManager().addToast(new MeteorToast.Builder(this.title).text(message).icon(Items.CROSSBOW).build());
                  }
               }

               this.lastPillagerCount = this.pillagers.size();
            }

            if (!currentPillagers.isEmpty() && !currentPillagers.equals(this.detectedPillagers)) {
               Set<Integer> newPillagers = new HashSet<>(currentPillagers);
               newPillagers.removeAll(this.detectedPillagers);
               if (!newPillagers.isEmpty()) {
                  this.detectedPillagers.addAll(newPillagers);
                  this.handlePillagerDetection(this.pillagers.size());
               }
            } else if (currentPillagers.isEmpty()) {
               this.detectedPillagers.clear();
            }

            for (Pillager pillager : this.pillagers) {
               if (pillager != null && pillager.isAlive()) {
                  try {
                     this.renderPillager(pillager, event);
                  } catch (Exception var8) {
                  }
               }
            }
         } catch (Exception var9) {
         }
      }
   }

   private void handlePillagerDetection(int pillagerCount) {
      if (this.enableWebhook.get()) {
         this.sendWebhookNotification(pillagerCount);
      }

      if (this.toggleOnFind.get()) {
         this.toggle();
      }

      if (this.enableDisconnect.get()) {
         String message = pillagerCount == 1 ? "Pillager detected!" : String.format("%d pillagers detected!", pillagerCount);
         this.disconnectFromServer(message);
      }
   }

   private void sendWebhookNotification(int pillagerCount) {
      if (this.webhookUrl.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         String pillagerText = pillagerCount == 1 ? "pillager" : "pillagers";
         String coordinates = "Unknown";
         if (this.mc.player != null) {
            coordinates = String.format("X: %.0f, Y: %.0f, Z: %.0f", this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
         }

         String avatar = "https://minecraft.wiki/images/4/4b/Pillager_JE2_BE2.png";
         GlazedWebhook.to(this.webhookUrl.get())
            .username("PillagerESP")
            .avatar(avatar)
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("⚔️ Pillager Alert")
            .description(String.format("%d %s detected!", pillagerCount, pillagerText))
            .color(16711680)
            .thumbnail(avatar)
            .field("Count", String.valueOf(pillagerCount), true)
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

   private void renderPillager(Pillager pillager, Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 pos = pillager.position();
         AABB box = pillager.getBoundingBox();
         this.renderESP(pillager, box, event);
         if (this.tracersEnabled.get()) {
            this.renderTracers(pillager, pos, event);
         }
      }
   }

   private void renderESP(Pillager pillager, AABB box, Render3DEvent event) {
      Color color = new Color(this.espColor.get());
      event.renderer.box(box, color, color, this.shapeMode.get(), 0);
   }

   private void renderTracers(Pillager pillager, Vec3 pos, Render3DEvent event) {
      if (this.mc.player != null) {
         Color color = new Color(this.tracerColor.get());
         Vec3 pillagerCenter = Vec3.atCenterOf(new BlockPos((int)pos.x, (int)(pos.y + (double)(pillager.getBbHeight() / 2.0F)), (int)pos.z));
         switch ((PillagerESP.TracersMode)this.tracersMode.get()) {
            case Line:
               event.renderer
                  .line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, pillagerCenter.x, pillagerCenter.y, pillagerCenter.z, color);
               break;
            case Dot:
               AABB dotBox = new AABB(
                  pillagerCenter.x - 0.1,
                  pillagerCenter.y - 0.1,
                  pillagerCenter.z - 0.1,
                  pillagerCenter.x + 0.1,
                  pillagerCenter.y + 0.1,
                  pillagerCenter.z + 0.1
               );
               event.renderer.box(dotBox, color, color, ShapeMode.Both, 0);
               break;
            case Both:
               event.renderer
                  .line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, pillagerCenter.x, pillagerCenter.y, pillagerCenter.z, color);
               AABB dotBox2 = new AABB(
                  pillagerCenter.x - 0.1,
                  pillagerCenter.y - 0.1,
                  pillagerCenter.z - 0.1,
                  pillagerCenter.x + 0.1,
                  pillagerCenter.y + 0.1,
                  pillagerCenter.z + 0.1
               );
               event.renderer.box(dotBox2, color, color, ShapeMode.Both, 0);
         }
      }
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.pillagers.size());
   }

   public static enum NotificationMode {
      Chat,
      Toast,
      Both;
   }

   public static enum TracersMode {
      Line,
      Dot,
      Both;
   }
}
