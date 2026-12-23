package dev.octoclient.integration.oneconfig;

import com.mojang.blaze3d.platform.InputConstants;
import de.xjoru.jorumod.JoruModClient;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BeforeInit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

/**
 * Keeps Minecraft's own Controls -> Key Binds screen empty.
 * All module and client keybind settings stay in the RightShift menu.
 * The real key mappings are only swapped out while the Controls screen builds
 * its rows, so saving and the RShift menu keep every binding.
 */
public final class OctoKeybindFilter {
   private static Field mappingsField;
   private static KeyMapping[] hiddenMappings;
   private static boolean reported;
   private static boolean joruMenuReported;
   private static boolean meteorMenuReported;
   private static int ticks;

   private OctoKeybindFilter() {
   }

   public static void install() {
      ScreenEvents.BEFORE_INIT.register((BeforeInit)(client, screen, width, height) -> {
         if (screen instanceof KeyBindsScreen) {
            hideMappings(client);
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         if (screen instanceof KeyBindsScreen) {
            restoreMappings(client);
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         if (++ticks % 20 == 0) {
            try {
               disableJoruMenu();
               disableMeteorMenu(client);
            } catch (Throwable ignored) {
            }
         }
      });
   }

   private static void hideMappings(Minecraft minecraft) {
      try {
         if (hiddenMappings == null && minecraft != null && minecraft.options != null) {
            KeyMapping[] all = mappings(minecraft.options);
            hiddenMappings = all;
            List<KeyMapping> keep = new ArrayList<>(all == null ? 0 : all.length);
            if (all != null) {
               for (KeyMapping mapping : all) {
                  if (mapping != null && isMinecraftOrOcto(mapping)) {
                     keep.add(mapping);
                  }
               }
            }
            mappingsField.set(minecraft.options, keep.toArray(new KeyMapping[0]));
            if (!reported) {
               reported = true;
               System.out.println("[OctoClient] hid other mod keybinds from the Minecraft controls screen; Minecraft and OctoClient keys stay");
            }
         }
      } catch (Throwable failure) {
         if (!reported) {
            reported = true;
            System.err.println("[OctoClient] could not hide other mod keybinds from the controls screen: " + failure);
         }
      }
   }

   private static boolean isMinecraftOrOcto(KeyMapping mapping) {
      String name = mapping.getName() == null ? "" : mapping.getName().toLowerCase(Locale.ROOT);
      if (name.contains("octoclient")) {
         return true;
      }
      KeyMapping.Category category = mapping.getCategory();
      if (category == null || category.id() == null) {
         return true;
      }
      String namespace = category.id().getNamespace();
      return "minecraft".equals(namespace) || "octoclient".equals(namespace);
   }

   private static void restoreMappings(Minecraft minecraft) {
      try {
         if (hiddenMappings != null && minecraft != null && minecraft.options != null) {
            mappingsField.set(minecraft.options, hiddenMappings);
            hiddenMappings = null;
         }
      } catch (Throwable failure) {
         System.err.println("[OctoClient] could not restore key mappings: " + failure);
      }
   }

   private static void disableJoruMenu() {
      KeyMapping menu = joruMenuKey();
      if (menu != null && !menu.isUnbound()) {
         menu.setKey(InputConstants.UNKNOWN);
         KeyMapping.resetMapping();
         if (!joruMenuReported) {
            joruMenuReported = true;
            System.out.println("[OctoClient] Joru's own menu key is off; its modules open in the OctoClient menu");
         }
      }
   }

   private static void disableMeteorMenu(Minecraft minecraft) {
      KeyMapping[] all = minecraft.options.keyMappings;
      if (all != null) {
         boolean changed = false;

         for (KeyMapping mapping : all) {
            if (mapping != null && !mapping.isUnbound() && "key.meteor-client.open-gui".equals(mapping.getName())) {
               mapping.setKey(InputConstants.UNKNOWN);
               changed = true;
            }
         }

         if (changed) {
            KeyMapping.resetMapping();
            if (!meteorMenuReported) {
               meteorMenuReported = true;
               System.out.println("[OctoClient] Meteor's own GUI key is off; RSHIFT opens the OctoClient menu");
            }
         }
      }
   }

   private static KeyMapping joruMenuKey() {
      try {
         return JoruModClient.openMenuKey();
      } catch (Throwable var1) {
         return null;
      }
   }

   private static KeyMapping[] mappings(Options options) throws Exception {
      if (mappingsField == null) {
         Field field = Options.class.getDeclaredField("keyMappings");
         field.setAccessible(true);
         mappingsField = field;
      }

      return (KeyMapping[])mappingsField.get(options);
   }
}
