package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import java.util.Objects;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public class TpaMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<String> playerName = this.sgGeneral
      .add(new StringSetting.Builder().name("target-player").description("Name of the player to send TPA to.").defaultValue("Steve").build());
   private final Setting<TpaMacro.TpaType> tpaType = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("tpa-type")).description("Command to use."))
               .defaultValue(TpaMacro.TpaType.TPA))
            .build()
      );
   private final Setting<Integer> delay = this.sgGeneral
      .add(new IntSetting.Builder().name("delay").description("Ticks between command sends.").defaultValue(Integer.valueOf(40)).min(10).sliderMax(200).build());
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private int tickCounter = 0;
   private boolean waitingForConfirm = false;
   private long guiWaitStart = 0L;
   private static final long GUI_TIMEOUT_MS = 5000L;

   public TpaMacro() {
      super(GlazedAddon.CATEGORY, "tpa-macro", "Spams /tpa or /tpahere and clicks the confirmation.");
   }

   @Override
   public void onActivate() {
      this.tickCounter = 0;
      this.waitingForConfirm = false;
      this.guiWaitStart = 0L;
      if (this.notifications.get()) {
         this.info("Starting TPA to " + this.playerName.get(), new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      this.waitingForConfirm = false;
      this.guiWaitStart = 0L;
      if (this.notifications.get()) {
         this.info("TPA Macro deactivated.", new Object[0]);
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
         Player target = this.mc
            .level
            .players()
            .stream()
            .filter(p -> Objects.equals(p.getGameProfile().name(), this.playerName.get()))
            .findFirst()
            .orElse(null);
         if (target != null && this.mc.player.distanceTo(target) < 5.0F) {
            if (this.notifications.get()) {
               this.info(" Player " + this.playerName.get() + " is nearby. Macro complete.", new Object[0]);
            }

            this.toggle();
         } else if (this.waitingForConfirm && this.mc.gui.screen() instanceof AbstractContainerScreen) {
            this.clickConfirmButtonIfPresent();
         } else {
            if (this.waitingForConfirm && this.guiWaitStart > 0L && System.currentTimeMillis() - this.guiWaitStart > 5000L) {
               if (this.notifications.get()) {
                  ChatUtils.warning("GUI timeout. Retrying...");
               }

               this.waitingForConfirm = false;
               this.guiWaitStart = 0L;
            }

            if (!this.waitingForConfirm) {
               this.tickCounter++;
               if (this.tickCounter >= this.delay.get()) {
                  String command = (this.tpaType.get() == TpaMacro.TpaType.TPA ? "/tpa " : "/tpahere ") + this.playerName.get();
                  ChatUtils.sendPlayerMsg(command);
                  if (this.notifications.get()) {
                     ChatUtils.info("\ud83d\udce8 Sent: " + command);
                  }

                  this.waitingForConfirm = true;
                  this.guiWaitStart = System.currentTimeMillis();
                  this.tickCounter = 0;
               }
            }
         }
      }
   }

   private void clickConfirmButtonIfPresent() {
      if (this.mc.gui.screen() instanceof AbstractContainerScreen<?> screen) {
         AbstractContainerMenu var6 = screen.getMenu();

         for (int i = 0; i < var6.slots.size(); i++) {
            ItemStack stack = var6.getSlot(i).getItem();
            String key = stack.getItem().getDescriptionId().toLowerCase();
            if (key.contains("stained_glass_pane") && key.contains("lime")) {
               this.mc.gameMode.handleContainerInput(var6.containerId, i, 0, ContainerInput.PICKUP, this.mc.player);
               if (this.notifications.get()) {
                  ChatUtils.info("\ud83d\udfe2 Confirm button clicked (slot " + i + ").");
               }

               this.mc.player.closeContainer();
               this.waitingForConfirm = false;
               this.guiWaitStart = 0L;
               return;
            }
         }

         if (this.notifications.get()) {
            ChatUtils.warning("No button's found in GUI.");
         }
      }
   }

   public static enum TpaType {
      TPA,
      TPAHERE;
   }
}
