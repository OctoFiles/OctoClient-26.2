package dev.octoclient.module.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.ui.ShulkerPreviewScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public class ShulkerPreview extends Module implements Module.Tickable {
   private static ShulkerPreview instance;
   private final BooleanSetting showCounts = new BooleanSetting("Show Item Counts", "Draw stack counts in the preview", true);
   private final BooleanSetting alwaysPreview = new BooleanSetting("Always Preview", "Show shulker contents while hovering without a key", true);
   private final KeybindSetting previewKey = new KeybindSetting("Preview Key", "Open the shulker preview", 86);
   private boolean keyWasDown;

   public ShulkerPreview() {
      super("Shulker Preview", "Preview shulker contents while hovering in an inventory", 'S');
      this.addSetting(this.showCounts);
      this.addSetting(this.alwaysPreview);
      this.addSetting(this.previewKey);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean showCounts() {
      return instance == null || instance.showCounts.isEnabled();
   }

   public static boolean shouldPreview() {
      if (instance == null || !instance.isEnabled()) {
         return false;
      } else if (instance.alwaysPreview.isEnabled()) {
         return true;
      } else {
         int key = instance.previewKey.getKeyCode();
         return key != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
      }
   }

   public static int openKeyCode() {
      return instance != null && instance.isEnabled() ? instance.previewKey.getKeyCode() : 0;
   }

   @Override
   public void onTick(Minecraft client) {
      int code = openKeyCode();
      boolean down = code != 0 && client.getWindow() != null && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
      if (down && !this.keyWasDown && client.gui.screen() == null && client.player != null) {
         ItemStack main = client.player.getMainHandItem();
         ItemStack off = client.player.getOffhandItem();
         ItemStack stack = ShulkerPreviewScreen.isShulker(main) ? main : (ShulkerPreviewScreen.isShulker(off) ? off : ItemStack.EMPTY);
         if (!stack.isEmpty()) {
            client.setScreenAndShow(new ShulkerPreviewScreen(stack, null));
         }
      }

      this.keyWasDown = down;
   }
}
