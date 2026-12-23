package dev.octoclient.util;

import dev.octoclient.integration.oneconfig.OctoHudEditor;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.module.settings.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * UI sounds scoped to the RightShift menu. The setting "Client Sounds" picks
 * between no sound, the 67Client clicks or the vanilla Minecraft click.
 */
public final class ClientSounds {
   public static final String NONE = "None";
   public static final String SIX_SEVEN = "67Client";
   public static final String MINECRAFT = "Minecraft";
   private static SoundEvent select;
   private static SoundEvent open;
   private static SoundEvent close;

   private ClientSounds() {
   }

   private static SoundEvent custom(String path) {
      return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("octoclient", path));
   }

   private static boolean customMode() {
      return SIX_SEVEN.equals(ClientSettings.soundMode());
   }

   private static boolean rightShiftMenuOpen() {
      Minecraft minecraft = Minecraft.getInstance();
      return minecraft != null && minecraft.gui != null && minecraft.gui.screen() instanceof OctoMenuScreen;
   }

   private static void play(SoundEvent event, float pitch, float volume) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.getSoundManager() != null) {
         minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
      }
   }

   public static void click() {
      if (!rightShiftMenuOpen() || OctoHudEditor.isEditing()) {
         return;
      }

      String mode = ClientSettings.soundMode();
      if (NONE.equals(mode)) {
         return;
      }

      if (customMode()) {
         if (select == null) {
            select = custom("ui.select");
         }

         play(select, 1.0F, 0.6F);
      } else {
         play(SoundEvents.UI_BUTTON_CLICK.value(), 1.35F, 0.5F);
      }
   }

   public static void open() {
      if (!rightShiftMenuOpen() || OctoHudEditor.isEditing()) {
         return;
      }

      String mode = ClientSettings.soundMode();
      if (NONE.equals(mode)) {
         return;
      }

      if (customMode()) {
         if (open == null) {
            open = custom("ui.open");
         }

         play(open, 1.0F, 0.65F);
      } else {
         play(SoundEvents.UI_TOAST_IN, 1.1F, 0.45F);
      }
   }

   public static void close() {
      if (!rightShiftMenuOpen() || OctoHudEditor.isEditing()) {
         return;
      }

      String mode = ClientSettings.soundMode();
      if (NONE.equals(mode)) {
         return;
      }

      if (customMode()) {
         if (close == null) {
            close = custom("ui.close");
         }

         play(close, 1.0F, 0.6F);
      } else {
         play(SoundEvents.UI_TOAST_OUT, 1.1F, 0.45F);
      }
   }
}
