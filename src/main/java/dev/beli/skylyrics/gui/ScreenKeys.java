package dev.beli.skylyrics.gui;

import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.jspecify.annotations.Nullable;

final class ScreenKeys {
   static final int LETTER_C = 67;
   static final int LETTER_X = 88;
   static final int LETTER_F = 70;

   private ScreenKeys() {
   }

   static boolean hasCtrlBit(int modifiers) {
      return (modifiers & 2) != 0;
   }

   static boolean realCtrl(KeyEvent event) {
      return event.hasControlDown();
   }

   static boolean typesCharacter(int key) {
      return key >= 32 && key <= 96 || key == 161 || key == 162;
   }

   static boolean libraryKeyCloses(boolean typing, boolean canSearch, int key, boolean ctrl, boolean alt, boolean heldFromOpen) {
      return !typing && !heldFromOpen ? ctrl && !alt || !canSearch || !typesCharacter(key) : false;
   }

   static int tabStep(KeyEvent event) {
      if (!realCtrl(event) && !event.hasControlDownWithQuirk()) {
         return 0;
      } else if (event.isCycleFocus()) {
         return event.hasShiftDown() ? -1 : 1;
      } else if (event.key() == 266) {
         return -1;
      } else {
         return event.key() == 267 ? 1 : 0;
      }
   }

   static int focusDir(boolean cycleFocus, boolean shift, boolean up) {
      return cycleFocus ? (shift ? -1 : 1) : (up ? -1 : 1);
   }

   static boolean shiftIn(int modifiers) {
      return (modifiers & 1) != 0;
   }

   static boolean altIn(int modifiers) {
      return (modifiers & 4) != 0;
   }

   static boolean editShortcutIn(int modifiers, boolean onMac) {
      return (modifiers & (onMac ? 8 : 2)) != 0;
   }

   static String libraryPasted(String query, String clip) {
      return SettingsSearch.pasted(query, clip);
   }

   static int copyOrCut(int letter, boolean ctrl, boolean shift, boolean alt) {
      return ctrl && !shift && !alt ? (letter == LETTER_C ? 0 : (letter == LETTER_X ? 1 : -1)) : -1;
   }

   static int shortcutLetter(KeyEvent event) {
      return event.key();
   }

   @Nullable
   static String copyOrCut(KeyEvent event, String query, Consumer<String> clipboard) {
      int copy = copyOrCut(shortcutLetter(event), event.hasControlDownWithQuirk(), event.hasShiftDown(), event.hasAltDown());
      if (copy < 0) {
         return null;
      } else if (query.isEmpty()) {
         return query;
      } else {
         clipboard.accept(query);
         return copy == 1 ? "" : query;
      }
   }

   static boolean closesOnMouse(@Nullable KeyMapping key, int button) {
      return button != ClickRescue.left() && onMouseButton(key, button);
   }

   static boolean onMouseButton(@Nullable KeyMapping key, int button) {
      return key == null ? false : key.matchesMouse(new MouseButtonEvent(0.0, 0.0, new MouseButtonInfo(button, 0)));
   }

   static boolean isCtrlF(int letter, boolean ctrl, boolean shift, boolean alt) {
      return ctrl && !shift && !alt && letter == LETTER_F;
   }

   static boolean acceptsTypedChar(boolean heldFromOpen) {
      return !heldFromOpen;
   }
}
