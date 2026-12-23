package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class FakeBanScreen extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<FakeBanScreen.Mode> mode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("screen")).description("Which fake screen to show."))
               .defaultValue(FakeBanScreen.Mode.TEMP_BAN_ESP))
            .build()
      );
   private final FakeBanScreen.TimeSettings esp = new FakeBanScreen.TimeSettings(this.sgGeneral, this.mode, FakeBanScreen.Mode.TEMP_BAN_ESP, "", 60);
   private final FakeBanScreen.TimeSettings cheating = new FakeBanScreen.TimeSettings(this.sgGeneral, this.mode, FakeBanScreen.Mode.TEMP_BAN_CHEATING, "-", 14);
   private final Setting<String> holdDate = this.sgGeneral
      .add(
         new StringSetting.Builder()
            .name("date")
            .description("Optional. Leave empty for today's date.")
            .defaultValue("")
            .visible(() -> this.mode.get() == FakeBanScreen.Mode.ACCOUNT_ON_HOLD)
            .build()
      );
   private final Setting<String> holdBanId = this.sgGeneral
      .add(
         new StringSetting.Builder()
            .name("ban-id-(optional)--")
            .description("Optional. Leave empty for a random ban ID.")
            .defaultValue("")
            .visible(() -> this.mode.get() == FakeBanScreen.Mode.ACCOUNT_ON_HOLD)
            .build()
      );

   public FakeBanScreen() {
      super(GlazedAddon.CATEGORY, "fake-ban-screen", "Kicks you from the server with a fake ban screen.");
   }

   @Override
   public void onActivate() {
      this.toggle();
      if (this.mc.getConnection() == null) {
         this.error("You need to be connected to a server.", new Object[0]);
      } else {
         this.mc.getConnection().getConnection().disconnect(this.buildReason());
      }
   }

   private Component buildReason() {
      MutableComponent c = Component.empty();
      switch ((FakeBanScreen.Mode)this.mode.get()) {
         case TEMP_BAN_ESP:
            this.add(c, "You are temporarily banned for the use of ESP.", ChatFormatting.RED);
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Time Left: ", this.esp.text());
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Ban ID: ", this.normalizeId(this.esp.banId.get()));
            this.add(c, "You may be able to appeal this ban on", ChatFormatting.GRAY);
            this.add(c, "support.donutsmp.net", ChatFormatting.WHITE);
            break;
         case TEMP_BAN_CHEATING:
            this.add(c, "You are temporarily banned for cheating.", ChatFormatting.RED);
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Time Left: ", this.cheating.text());
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Ban ID: ", this.normalizeId(this.cheating.banId.get()));
            this.add(c, "You may be able to appeal this ban on", ChatFormatting.GRAY);
            this.add(c, "support.donutsmp.net", ChatFormatting.WHITE);
            break;
         case ACCOUNT_ON_HOLD:
            String shownDate = this.holdDate.get().trim();
            if (shownDate.isEmpty()) {
               shownDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            }

            this.add(c, "Your account has been placed on hold.", ChatFormatting.WHITE, ChatFormatting.BOLD);
            this.add(c, "We need to chat with you about something.", ChatFormatting.GRAY);
            this.add(c, "", ChatFormatting.WHITE);
            this.add(c, "Please open a ticket in the Donut SMP Discord", ChatFormatting.GRAY);
            this.add(c, "and we'll get you back as soon as possible!", ChatFormatting.GRAY);
            this.add(c, "", ChatFormatting.WHITE);
            this.add(c, "discord.gg/donutsmp", ChatFormatting.YELLOW);
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Date: ", shownDate);
            this.add(c, "", ChatFormatting.WHITE);
            this.addLabeled(c, "Ban ID: ", this.normalizeId(this.holdBanId.get()));
            this.add(c, "You may be able to appeal this ban on", ChatFormatting.GRAY);
            this.add(c, "discord.gg/donutsmp", ChatFormatting.WHITE);
      }

      for (int i = 0; i < 3; i++) {
         this.add(c, " ", ChatFormatting.WHITE);
      }

      return c;
   }

   private String normalizeId(String raw) {
      String id = raw.trim();
      if (id.isEmpty()) {
         id = this.randomId();
      }

      if (!id.startsWith("#")) {
         id = "#" + id;
      }

      return id;
   }

   private void add(MutableComponent root, String text, ChatFormatting... styles) {
      if (!root.getSiblings().isEmpty()) {
         root.append(Component.literal("\n"));
      }

      root.append(Component.literal(text).withStyle(styles));
   }

   private void addLabeled(MutableComponent root, String label, String value) {
      if (!root.getSiblings().isEmpty()) {
         root.append(Component.literal("\n"));
      }

      root.append(Component.literal(label).withStyle(ChatFormatting.GRAY));
      root.append(Component.literal(value).withStyle(ChatFormatting.WHITE));
   }

   private String randomId() {
      String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < 8; i++) {
         sb.append(chars.charAt(ThreadLocalRandom.current().nextInt(chars.length())));
      }

      return sb.toString();
   }

   public static enum Mode {
      TEMP_BAN_ESP("Temp Ban (ESP)"),
      TEMP_BAN_CHEATING("Temp Ban (Cheating)"),
      ACCOUNT_ON_HOLD("Account On Hold");

      private final String label;

      private Mode(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }

   private static class TimeSettings {
      final Setting<FakeBanScreen.TimeUnit> unit;
      final Setting<Integer> days;
      final Setting<Integer> hours;
      final Setting<Integer> minutes;
      final Setting<Integer> seconds;
      final Setting<String> banId;

      TimeSettings(SettingGroup group, Setting<FakeBanScreen.Mode> mode, FakeBanScreen.Mode own, String suffix, int defaultDays) {
         this.unit = group.add(
            ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("time-unit" + suffix))
                        .description("Show the time as days, hours and minutes, or as seconds only."))
                     .defaultValue(FakeBanScreen.TimeUnit.DAY_HOURS_MINUTES))
                  .visible(() -> mode.get() == own))
               .build()
         );
         this.days = group.add(
            new IntSetting.Builder()
               .name("days" + suffix)
               .description("Days left on the fake ban.")
               .defaultValue(Integer.valueOf(defaultDays))
               .min(0)
               .sliderMax(100)
               .visible(() -> mode.get() == own && this.unit.get() == FakeBanScreen.TimeUnit.DAY_HOURS_MINUTES)
               .build()
         );
         this.hours = group.add(
            new IntSetting.Builder()
               .name("hours" + suffix)
               .description("Hours left on the fake ban.")
               .defaultValue(Integer.valueOf(0))
               .range(0, 23)
               .sliderRange(0, 23)
               .visible(() -> mode.get() == own && this.unit.get() == FakeBanScreen.TimeUnit.DAY_HOURS_MINUTES)
               .build()
         );
         this.minutes = group.add(
            new IntSetting.Builder()
               .name("minutes" + suffix)
               .description("Minutes left on the fake ban.")
               .defaultValue(Integer.valueOf(0))
               .range(0, 59)
               .sliderRange(0, 59)
               .visible(() -> mode.get() == own && this.unit.get() == FakeBanScreen.TimeUnit.DAY_HOURS_MINUTES)
               .build()
         );
         this.seconds = group.add(
            new IntSetting.Builder()
               .name("seconds" + suffix)
               .description("Seconds left on the fake ban.")
               .defaultValue(Integer.valueOf(30))
               .range(0, 59)
               .sliderRange(0, 59)
               .visible(() -> mode.get() == own && this.unit.get() == FakeBanScreen.TimeUnit.SECONDS)
               .build()
         );
         this.banId = group.add(
            new StringSetting.Builder()
               .name("ban-id-(optional)" + suffix)
               .description("Optional. Leave empty for a random ban ID.")
               .defaultValue("")
               .visible(() -> mode.get() == own)
               .build()
         );
      }

      String text() {
         if (this.unit.get() == FakeBanScreen.TimeUnit.SECONDS) {
            return this.seconds.get() + " seconds";
         } else {
            List<String> parts = new ArrayList<>();
            if (this.days.get() > 0) {
               parts.add(this.days.get() + " day");
            }

            if (this.hours.get() > 0) {
               parts.add(this.hours.get() + " hours");
            }

            if (this.minutes.get() > 0) {
               parts.add(this.minutes.get() + " minutes");
            }

            return parts.isEmpty() ? "0 minutes" : String.join(" ", parts);
         }
      }
   }

   public static enum TimeUnit {
      DAY_HOURS_MINUTES("Day / Hours / Minutes"),
      SECONDS("Seconds");

      private final String label;

      private TimeUnit(String label) {
         this.label = label;
      }

      @Override
      public String toString() {
         return this.label;
      }
   }
}
