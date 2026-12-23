package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;

public class ChatAnimations extends Module {
   private static ChatAnimations instance;
   private final NumberSetting duration = new NumberSetting("Duration", "Chat line entrance time in ticks", 6.0, 1.0, 20.0, 1.0);

   public ChatAnimations() {
      super("Chat Animations", "Smoothly fade newly received chat lines into view", 'C');
      this.addSetting(this.duration);
      instance = this;
   }

   public static float entranceAlpha(int addedAt, int currentTick, float originalAlpha) {
      if (instance != null && instance.isEnabled()) {
         float elapsed = (float)Math.max(0, currentTick - addedAt);
         float t = Math.min(1.0F, elapsed / (float)instance.duration.getInt());
         float eased = t * t * (3.0F - 2.0F * t);
         return originalAlpha * eased;
      } else {
         return originalAlpha;
      }
   }
}
