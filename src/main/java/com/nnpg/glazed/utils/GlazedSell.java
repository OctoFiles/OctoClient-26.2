package com.nnpg.glazed.utils;

import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GlazedSell {
   private GlazedSell() {
   }

   public static void openSell() {
      ChatUtils.sendPlayerMsg("/sell");
   }

   public static ChestMenu container() {
      if (MeteorClient.mc.player == null) {
         return null;
      } else {
         return MeteorClient.mc.player.containerMenu instanceof ChestMenu handler ? handler : null;
      }
   }

   public static int containerSlots(ChestMenu handler) {
      return handler.getRowCount() * 9;
   }

   public static int usableSlots(ChestMenu handler) {
      return Math.max(0, containerSlots(handler) - 9);
   }

   public static int firstEmptyUsableSlot(ChestMenu handler) {
      int limit = Math.min(usableSlots(handler), handler.slots.size());

      for (int slot = 0; slot < limit; slot++) {
         if (handler.getSlot(slot).getItem().isEmpty()) {
            return slot;
         }
      }

      return -1;
   }

   public static boolean isConfirmScreen(ChestMenu handler) {
      return findConfirmSlot(handler) >= 0;
   }

   public static int findConfirmSlot(ChestMenu handler) {
      int limit = Math.min(containerSlots(handler), handler.slots.size());

      for (int slot = 0; slot < limit; slot++) {
         if (isConfirmButton(handler.getSlot(slot).getItem())) {
            return slot;
         }
      }

      return -1;
   }

   public static boolean isConfirmButton(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (!stack.is(Items.STAINED_GLASS_PANE.lime())
         && !stack.is(Items.STAINED_GLASS_PANE.green())
         && !stack.is(Items.DYE.lime())
         && !stack.is(Items.DYE.green())) {
         String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
         return !name.equals("no") && !name.contains("cancel") && !name.contains("decline")
            ? name.contains("yes") || name.contains("confirm") || name.contains("accept") || name.contains("sell")
            : false;
      } else {
         return true;
      }
   }

   public static boolean isDeclineButton(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (!stack.is(Items.STAINED_GLASS_PANE.red()) && !stack.is(Items.BARRIER)) {
         String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
         return name.equals("no") || name.contains("cancel") || name.contains("decline");
      } else {
         return true;
      }
   }

   public static boolean clickConfirm(ChestMenu handler) {
      if (MeteorClient.mc.gameMode != null && MeteorClient.mc.player != null) {
         int slot = findConfirmSlot(handler);
         if (slot < 0) {
            return false;
         } else {
            MeteorClient.mc.gameMode.handleContainerInput(handler.containerId, slot, 0, ContainerInput.PICKUP, MeteorClient.mc.player);
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean depositNext(ChestMenu handler) {
      if (MeteorClient.mc.gameMode != null && MeteorClient.mc.player != null) {
         if (firstEmptyUsableSlot(handler) < 0) {
            return false;
         } else {
            int containerSlots = containerSlots(handler);

            for (int slot = containerSlots; slot < handler.slots.size(); slot++) {
               if (!handler.getSlot(slot).getItem().isEmpty()) {
                  MeteorClient.mc.gameMode.handleContainerInput(handler.containerId, slot, 0, ContainerInput.QUICK_MOVE, MeteorClient.mc.player);
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean clickDialogYes() {
      return !(MeteorClient.mc.gui.screen() instanceof DialogScreen) ? false : pressMatching(MeteorClient.mc.gui.screen().children());
   }

   public static boolean isDialogOpen() {
      return MeteorClient.mc.gui.screen() instanceof DialogScreen;
   }

   private static boolean pressMatching(List<? extends GuiEventListener> elements) {
      for (GuiEventListener element : elements) {
         if (element instanceof AbstractButton button) {
            String label = button.getMessage().getString().toLowerCase(Locale.ROOT);
            if (label.equals("no") || label.contains("cancel") || label.contains("decline")) {
               continue;
            }

            if (label.contains("yes") || label.contains("confirm") || label.contains("accept") || label.contains("sell") || label.contains("ok")) {
               try {
                  button.onPress(null);
                  return true;
               } catch (Throwable var6) {
                  return false;
               }
            }
         }

         if (element instanceof ContainerEventHandler parent && pressMatching(parent.children())) {
            return true;
         }
      }

      return false;
   }

   public static void close() {
      if (MeteorClient.mc.player != null) {
         MeteorClient.mc.player.closeContainer();
      }
   }

   public static boolean isOurScreen(AbstractContainerMenu handler) {
      return handler instanceof ChestMenu;
   }
}
