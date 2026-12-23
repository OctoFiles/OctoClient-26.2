package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.core.BlockPos;

public class CoordSnapper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> chatfeedback = this.sgGeneral
      .add(new BoolSetting.Builder().name("Chat Feedback").description("Show notification in chat").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> webhook = this.sgGeneral
      .add(new BoolSetting.Builder().name("webhook").description("Enable webhook notifications").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<String> webhookUrl = this.sgGeneral
      .add(
         new StringSetting.Builder()
            .name("webhook-url")
            .description("Discord webhook URL for notifications")
            .defaultValue("")
            .visible(this.webhook::get)
            .build()
      );
   private final Setting<Boolean> selfPing = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Self Ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.webhook::get)
            .build()
      );
   private final Setting<String> discordId = this.sgGeneral
      .add(
         new StringSetting.Builder()
            .name("Discord ID")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.webhook.get() && this.selfPing.get())
            .build()
      );

   public CoordSnapper() {
      super(GlazedAddon.CATEGORY, "coord-snapper", "Copies your coordinates to clipboard and optionally sends them via webhook.");
   }

   @Override
   public void onActivate() {
      try {
         if (this.mc.player != null) {
            BlockPos pos = this.mc.player.blockPosition();
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            String coords = String.format("%d %d %d", x, y, z);
            this.mc.keyboardHandler.setClipboard(coords);
            if (this.chatfeedback.get()) {
               this.info("Copied coordinates: " + coords, new Object[0]);
            }

            if (this.webhook.get() && !this.webhookUrl.get().isEmpty()) {
               this.sendWebhook(x, y, z);
            }

            return;
         }

         this.error("Player is null!", new Object[0]);
      } catch (Exception var9) {
         this.error("Failed to copy/send coordinates: " + var9.getMessage(), new Object[0]);
         return;
      } finally {
         this.toggle();
      }
   }

   private void sendWebhook(int x, int y, int z) {
      GlazedWebhook.to(this.webhookUrl.get())
         .username("Glazed Webhook")
         .ping(this.selfPing.get() ? this.discordId.get() : null)
         .title("Coordsnapper Coords")
         .description(String.format("Coords: X: %d, Y: %d, Z: %d", x, y, z))
         .color(7733503)
         .onError(message -> this.error("Webhook failed: " + message, new Object[0]))
         .send();
   }
}
