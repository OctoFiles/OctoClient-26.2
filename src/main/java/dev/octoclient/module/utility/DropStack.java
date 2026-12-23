package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public class DropStack extends Module implements Module.Tickable {
   private final KeybindSetting dropKey = new KeybindSetting("Drop Key", "Key that drops the selected stack", 72);
   private final BooleanSetting dropInInventory = new BooleanSetting("Drop in Inventory", "Allow the drop key while the player inventory is open", false);
   private boolean wasDown;

   public DropStack() {
      super("Drop Stack", "Drop the entire selected item stack with one key", 'D');
      this.addSetting(this.dropKey);
      this.addSetting(this.dropInInventory);
   }

   @Override
   public void onTick(Minecraft client) {
      boolean inventoryOpen = client.gui.screen() instanceof InventoryScreen;
      if (client.player != null && this.dropKey.getKeyCode() != 0 && (client.gui.screen() == null || this.dropInInventory.isEnabled() && inventoryOpen)) {
         long window = client.getWindow().handle();
         boolean isDown = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.dropKey.getKeyCode());
         if (isDown && !this.wasDown && !client.player.getMainHandItem().isEmpty()) {
            client.player.drop(client.player.getMainHandItem(), true);
         }

         this.wasDown = isDown;
      } else {
         this.wasDown = false;
      }
   }
}
