package dev.octoclient.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Reads keyboard keys and mouse buttons for keybind settings. Mouse codes are -(button + 100): M1 = -100 .. M8 = -107. */
public final class KeyState {
   public static final int MOUSE_MIN = -107;
   public static final int MOUSE_MAX = -100;

   private KeyState() {
   }

   public static boolean isMouseKey(int code) {
      return code >= MOUSE_MIN && code <= MOUSE_MAX;
   }

   public static int mouseCode(int button) {
      return button >= 0 && button <= 7 ? -(button + 100) : 0;
   }

   public static int mouseButton(int code) {
      return isMouseKey(code) ? -code - 100 : -1;
   }

   public static String mouseName(int code) {
      int button = mouseButton(code);
      return button < 0 ? "None" : "M" + (button + 1);
   }

   public static boolean isDown(int code) {
      if (code == 0) {
         return false;
      }
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null || minecraft.getWindow() == null) {
         return false;
      }
      if (isMouseKey(code)) {
         return GLFW.glfwGetMouseButton(minecraft.getWindow().handle(), mouseButton(code)) == GLFW.GLFW_PRESS;
      }
      return InputConstants.isKeyDown(minecraft.getWindow(), code);
   }
}
