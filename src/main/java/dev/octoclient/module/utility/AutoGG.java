package dev.octoclient.module.utility;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import java.util.Locale;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Chat;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class AutoGG extends Module {
   private final BooleanSetting autoSend = new BooleanSetting("Auto Send", "Send gg without asking", true);
   private final String[] triggers = new String[]{
      "victory", "defeat", "game over", "won the game", "you won", "you lost", "placement", "1st place", "2nd place", "3rd place"
   };

   public AutoGG() {
      super("Auto GG", "Says gg when a game ends", 'E');
      this.addSetting(this.autoSend);
   }

   public void init() {
      ClientReceiveMessageEvents.GAME.register((Game)(message, overlay) -> this.check(message));
      ClientReceiveMessageEvents.CHAT.register((Chat)(message, playerChatMessage, profile, bound, instant) -> this.check(message));
   }

   private void check(Component message) {
      Module module = ModuleManager.get().byName("Auto GG").orElse(null);
      if (module != null && module.isEnabled() && this.autoSend.isEnabled()) {
         String text = message.getString().toLowerCase(Locale.ROOT);

         for (String trigger : this.triggers) {
            if (text.contains(trigger)) {
               Minecraft mc = Minecraft.getInstance();
               if (mc.getConnection() != null) {
                  mc.getConnection().sendChat("gg");
               }

               return;
            }
         }
      }
   }
}
