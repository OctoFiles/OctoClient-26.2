package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedScheduler;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class HomeReset extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> chatFeedback = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Show chat messages when running commands").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> homeSlot = this.sgGeneral
      .add(new IntSetting.Builder().name("home-slot").description("Which home slot to reset (1–5).").defaultValue(Integer.valueOf(1)).min(1).max(5).build());

   public HomeReset() {
      super(GlazedAddon.CATEGORY, "home-reset", "Automatically runs /delhome and /sethome for a selected slot.");
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.level != null) {
         int slot = this.homeSlot.get();
         this.sendServerCommand("/delhome " + slot);
         GlazedScheduler.scheduleSeconds(() -> {
            if (this.mc.player != null && this.mc.level != null) {
               this.sendServerCommand("/sethome " + slot);
               if (this.chatFeedback.get()) {
                  ChatUtils.info("§aHome " + slot + " deleted and set successfully!");
               }

               this.toggle();
            } else {
               this.toggle();
            }
         }, 1L);
      } else {
         if (this.chatFeedback.get()) {
            ChatUtils.warning("Not in a world.");
         }

         this.toggle();
      }
   }

   private void sendServerCommand(String command) {
      ChatUtils.sendPlayerMsg(command);
   }
}
