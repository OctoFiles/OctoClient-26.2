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
      return this.getKeyCode() == 0 ? "Unbound" : Type.KEYSYM.getOrCreate(this.getKeyCode()).getDisplayName().getString();
   }
}
