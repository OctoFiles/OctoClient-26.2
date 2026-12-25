package dev.octoclient.module.setting;

import com.mojang.blaze3d.platform.InputConstants.Type;

public class KeybindSetting extends Setting<Integer> {
   public KeybindSetting(String name, String description, int defaultKey) {
      super(name, description, defaultKey);
   }

   public int getKeyCode() {
      return this.getValue();
   }

   public String getDisplayName() {
      int code = this.getKeyCode();
      if (code == 0) {
         return "Unbound";
      }
      if (dev.octoclient.util.KeyState.isMouseKey(code)) {
         return dev.octoclient.util.KeyState.mouseName(code);
      }
      return Type.KEYSYM.getOrCreate(code).getDisplayName().getString();
   }
}
