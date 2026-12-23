package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.MoneyFmt;
import java.util.Locale;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

public class FakePay extends Module {
   private static final int WHITE = 16777215;
   private static final int GREEN = 64512;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> sound = this.sgGeneral
      .add(new BoolSetting.Builder().name("sound").description("Play the hit marker ding.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> actionBar = this.sgGeneral
      .add(new BoolSetting.Builder().name("action-bar").description("Also show it above the hotbar.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> removeFromScoreboard = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("remove-from-scoreboard")
            .description("Take the amount off the money line on the sidebar.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private volatile double spent;

   public FakePay() {
      super(GlazedAddon.CATEGORY, "fake-pay", "Fakes /pay instead of sending it.");
   }

   @Override
   public void onDeactivate() {
      this.spent = 0.0;
   }

   @EventHandler
   private void onGameJoined(GameJoinedEvent event) {
      this.spent = 0.0;
      FakeScoreboard board = Modules.get().get(FakeScoreboard.class);
      if (board != null) {
         board.refresh();
      }
   }

   public boolean removesFromScoreboard() {
      return this.removeFromScoreboard.get();
   }

   public double spentOffset() {
      return this.spent;
   }

   public boolean handlePay(String command) {
      if (command != null && this.mc.player != null) {
         String[] parts = command.trim().split("\\s+");
         if (parts.length >= 3 && "pay".equals(parts[0].toLowerCase(Locale.ROOT))) {
            String user = parts[1];
            Double amount = MoneyFmt.parse(parts[2]);
            if (amount != null && !(amount <= 0.0)) {
               MutableComponent message = Component.literal("You paid " + user + " ")
                  .withStyle(s -> s.withColor(16777215))
                  .append(Component.literal("$").withStyle(s -> s.withColor(64512)))
                  .append(Component.literal(" " + MoneyFmt.format(amount)).withStyle(s -> s.withColor(16777215)));
               this.mc.player.sendSystemMessage(message);
               if (this.actionBar.get()) {
                  this.mc.player.sendOverlayMessage(message);
               }

               if (this.sound.get()) {
                  this.mc.player.playSound(SoundEvents.ARROW_HIT_PLAYER, 1.0F, 1.0F);
               }

               if (this.removeFromScoreboard.get()) {
                  this.spent = this.spent + amount;
                  FakeScoreboard board = Modules.get().get(FakeScoreboard.class);
                  if (board != null) {
                     board.refresh();
                  }
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
