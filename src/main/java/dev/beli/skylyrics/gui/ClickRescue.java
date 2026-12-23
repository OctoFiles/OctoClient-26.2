package dev.beli.skylyrics.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;

final class ClickRescue {
   private static final int WAIT_FRAMES = 2;
   private boolean started;
   private boolean wasDown;
   private boolean sawPress;
   private boolean sawRelease;
   private boolean replaying;
   private boolean inside;
   private int waited;
   private double lastX;
   private double lastY;

   boolean pressed() {
      if (this.inside) {
         return true;
      } else {
         this.sawPress = true;
         return !this.replaying;
      }
   }

   boolean pressed(int button) {
      if (button == left()) {
         return this.pressed();
      } else {
         if (!this.inside) {
            this.sawPress = true;
         }

         return true;
      }
   }

   boolean released() {
      if (this.inside) {
         return true;
      } else {
         if (!this.replaying) {
            this.sawRelease = true;
         }

         return !this.replaying;
      }
   }

   void poll(double mx, double my, ClickRescue.Target target) {
      this.poll(mx, my, leftDown(), target);
   }

   void poll(double mx, double my, boolean down, ClickRescue.Target target) {
      if (!this.started) {
         this.started = true;
         this.wasDown = down;
         this.sawPress = down;
      } else if (down && !this.sawPress && !this.replaying) {
         if (++this.waited > 2) {
            this.replaying = true;
            this.inside = true;
            target.click(event(mx, my));
            this.inside = false;
         }
      } else if (!down || !this.replaying || mx == this.lastX && my == this.lastY) {
         if (!down && this.wasDown && this.replaying && !this.sawRelease) {
            this.inside = true;
            target.release(event(mx, my));
            this.inside = false;
         }
      } else {
         this.inside = true;
         target.drag(event(mx, my), mx - this.lastX, my - this.lastY);
         this.inside = false;
      }

      if (!down) {
         this.sawPress = false;
         this.sawRelease = false;
         this.replaying = false;
         this.waited = 0;
      }

      this.wasDown = down;
      this.lastX = mx;
      this.lastY = my;
   }

   private static boolean leftDown() {
      return GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().handle(), 0) == 1;
   }

   static int left() {
      return 0;
   }

   static boolean endsDrag(int button, int left) {
      return button == left;
   }

   private static MouseButtonEvent event(double x, double y) {
      return new MouseButtonEvent(x, y, new MouseButtonInfo(left(), 0));
   }

   interface Target {
      boolean click(MouseButtonEvent var1);

      boolean drag(MouseButtonEvent var1, double var2, double var4);

      boolean release(MouseButtonEvent var1);
   }
}
