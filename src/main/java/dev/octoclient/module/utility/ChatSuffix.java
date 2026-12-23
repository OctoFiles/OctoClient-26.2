package dev.octoclient.module.utility;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ModifyChat;

public class ChatSuffix extends Module {
   private final ModeSetting suffix = new ModeSetting("Suffix", "Text appended to chat messages", ".octo", List.of(".octo", "[OCTO]", "~octo"));

   public ChatSuffix() {
      super("Chat Suffix", "Adds a tag to your chat messages", 'C');
      this.addSetting(this.suffix);
   }

   public void init() {
      ClientSendMessageEvents.MODIFY_CHAT.register((ModifyChat)message -> {
         Module module = ModuleManager.get().byName("Chat Suffix").orElse(null);
         if (module == null || !module.isEnabled()) {
            return message;
         } else {
            return message.startsWith("/") ? message : message + " " + this.suffix.getValue();
         }
      });
   }
}
