package com.nnpg.glazed.utils.glazed;

import java.util.Map;
import meteordevelopment.meteorclient.MeteorClient;
import org.lwjgl.glfw.GLFW;

public final class KeyUtils {
   private static final int MAX_MOUSE_BUTTON = 7;
   private static final Map<Integer, String> KEY_NAMES = Map.ofEntries(
      Map.entry(0, "LMB"),
      Map.entry(1, "RMB"),
      Map.entry(2, "MMB"),
      Map.entry(-1, "Unknown"),
      Map.entry(256, "Esc"),
      Map.entry(96, "Grave Accent"),
      Map.entry(161, "World 1"),
      Map.entry(162, "World 2"),
      Map.entry(283, "Print Screen"),
      Map.entry(284, "Pause"),
      Map.entry(260, "Insert"),
      Map.entry(261, "Delete"),
      Map.entry(268, "Home"),
      Map.entry(266, "Page Up"),
      Map.entry(267, "Page Down"),
      Map.entry(269, "End"),
      Map.entry(258, "Tab"),
      Map.entry(341, "Left Control"),
      Map.entry(345, "Right Control"),
      Map.entry(342, "Left Alt"),
      Map.entry(346, "Right Alt"),
      Map.entry(340, "Left Shift"),
      Map.entry(344, "Right Shift"),
      Map.entry(265, "Arrow Up"),
      Map.entry(264, "Arrow Down"),
      Map.entry(263, "Arrow Left"),
      Map.entry(262, "Arrow Right"),
      Map.entry(39, "Apostrophe"),
      Map.entry(259, "Backspace"),
      Map.entry(280, "Caps Lock"),
      Map.entry(348, "Menu"),
      Map.entry(343, "Left Super"),
      Map.entry(347, "Right Super"),
      Map.entry(257, "Enter"),
      Map.entry(335, "Numpad Enter"),
      Map.entry(282, "Num Lock"),
      Map.entry(32, "Space"),
      Map.entry(281, "Scroll Lock"),
      Map.entry(91, "Left Bracket"),
      Map.entry(93, "Right Bracket"),
      Map.entry(59, "Semicolon"),
      Map.entry(61, "Equals"),
      Map.entry(92, "Backslash"),
      Map.entry(44, "Comma")
   );

   private KeyUtils() {
   }

   public static CharSequence getKey(int key) {
      String name = KEY_NAMES.get(key);
      if (name != null) {
         return name;
      } else if (key >= 290 && key <= 314) {
         return "F" + (key - 290 + 1);
      } else {
         String keyName = GLFW.glfwGetKeyName(key, 0);
         return keyName == null ? "None" : org.apache.commons.lang3.StringUtils.capitalize(keyName);
      }
   }

   public static boolean isKeyPressed(int key) {
      if (MeteorClient.mc.getWindow() == null) {
         return false;
      } else if (key < 0) {
         return false;
      } else {
         return key <= 7
            ? GLFW.glfwGetMouseButton(MeteorClient.mc.getWindow().handle(), key) == 1
            : GLFW.glfwGetKey(MeteorClient.mc.getWindow().handle(), key) == 1;
      }
   }
}
