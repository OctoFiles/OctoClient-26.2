package dev.beli.skylyrics.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;

public final class ClipBox {
   private ClipBox() {
   }

   public static boolean open(GuiGraphicsExtractor g, int left, int top, int right, int bottom) {
      if (right > left && bottom > top) {
         ScreenRectangle box = new ScreenRectangle(left, top, right - left, bottom - top);
         box = box.transformAxisAligned(g.pose());
         Window window = Minecraft.getInstance().getWindow();
         if (!opens(box.left(), box.top(), box.right(), box.bottom(), g.guiWidth(), g.guiHeight(), window.getWidth(), window.getHeight(), window.getGuiScale())
            )
          {
            return false;
         } else {
            g.enableScissor(left, top, right, bottom);
            return true;
         }
      } else {
         return false;
      }
   }

   static boolean opens(int left, int top, int right, int bottom, int guiWidth, int guiHeight, int windowWidth, int windowHeight, int guiScale) {
      int l = Math.max(left, 0);
      int t = Math.max(top, 0);
      int r = Math.min(right, guiWidth);
      int b = Math.min(bottom, guiHeight);
      return l < r && t < b
         ? (long)l * (long)guiScale < Math.min((long)r * (long)guiScale, (long)windowWidth)
            && (long)t * (long)guiScale < Math.min((long)b * (long)guiScale, (long)windowHeight)
         : false;
   }
}
