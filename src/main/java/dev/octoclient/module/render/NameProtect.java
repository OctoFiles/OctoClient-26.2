package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class NameProtect extends Module {
   private final ModeSetting alias = new ModeSetting("Alias", "Name shown instead of yours", "You", List.of("You", "Player", "Protected"));

   public NameProtect() {
      super("Name Protect", "Hides your name on the HUD", 'N');
      this.addSetting(this.alias);
   }

   public String protect(String name) {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && player.getName().getString().equalsIgnoreCase(name) ? this.alias.getValue() : name;
   }
}
