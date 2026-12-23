package dev.octoclient.module.utility;

import dev.octoclient.mixin.PauseScreenDisconnectAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

public class ConfirmDisconnect extends Module {
   private static final Component ARMED_LABEL = Component.literal("Click again to confirm").withStyle(ChatFormatting.RED);
   private static ConfirmDisconnect instance;
   private final BooleanSetting notification = new BooleanSetting("Message", "Show the hint above the hotbar when the button is armed", true);
   private final NumberSetting timeout = new NumberSetting("Timeout", "Seconds until the prompt disarms; 0 keeps it armed", 5.0, 0.0, 30.0, 1.0);
   private Button armed;
   private long armedAt;

   public ConfirmDisconnect() {
      super("Confirm Disconnect", "Ask once more before you leave the world", 'Q');
      this.addSetting(this.notification);
      this.addSetting(this.timeout);
      instance = this;
   }

   public static boolean blockPress(Button button) {
      ConfirmDisconnect module = instance;
      if (module != null && module.isEnabled() && button != null) {
         Minecraft client = Minecraft.getInstance();
         if (client.gui.screen() instanceof PauseScreen pause) {
            if (((PauseScreenDisconnectAccessor)pause).octoclient$disconnectButton() != button) {
               return false;
            } else {
               long now = System.currentTimeMillis();
               long window = (long)(module.timeout.getFloat() * 1000.0F);
               if (module.armed != button || window > 0L && now - module.armedAt > window) {
                  module.armed = button;
                  module.armedAt = now;
                  button.setMessage(ARMED_LABEL);
                  if (module.notification.isEnabled() && client.player != null) {
                     client.player.sendOverlayMessage(Component.literal("Press again to quit to title"));
                  }

                  return true;
               } else {
                  module.armed = null;
                  return false;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   protected void onDisable() {
      this.armed = null;
   }
}
