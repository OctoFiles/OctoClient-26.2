package dev.octoclient.module.secret;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.octoclient.mixin.KeyMappingAccessor;
import dev.octoclient.module.Module;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class AutoWalk extends Module implements Module.Tickable {
   public AutoWalk() {
      super("Auto Walk", "Automatically hold the forward movement key", 'W');
   }

   @Override
   public void onTick(Minecraft client) {
      KeyMapping forward = client.options.keyUp;
      if (client.getWindow() == null) {
         forward.setDown(false);
      } else if (client.player != null && client.level != null && client.gui.screen() == null) {
         forward.setDown(true);
      } else {
         forward.setDown(isPhysicalKeyDown(client, forward));
      }
   }

   @Override
   protected void onDisable() {
      Minecraft client = Minecraft.getInstance();
      if (client.options != null && client.getWindow() != null) {
         client.options.keyUp.setDown(isPhysicalKeyDown(client, client.options.keyUp));
      }
   }

   private static boolean isPhysicalKeyDown(Minecraft client, KeyMapping mapping) {
      Key key = ((KeyMappingAccessor)mapping).octoclient$getKey();
      return key.getType() == Type.KEYSYM && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
   }
}
