package dev.octoclient.mixin;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.WindowEventHandler;
import dev.octoclient.module.render.BorderlessFullscreen;
import dev.octoclient.util.BorderlessWindow;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Window.class})
public abstract class WindowBorderlessMixin implements BorderlessWindow {
   @Shadow
   @Final
   private WindowEventHandler eventHandler;
   @Shadow
   private boolean fullscreen;
   @Shadow
   @Final
   private long handle;
   @Shadow
   private int windowedX;
   @Shadow
   private int windowedY;
   @Shadow
   private int windowedWidth;
   @Shadow
   private int windowedHeight;
   @Shadow
   private int x;
   @Shadow
   private int y;
   @Shadow
   private int width;
   @Shadow
   private int height;
   @Unique
   private boolean octoclient$wasFullscreen;
   @Unique
   private boolean octoclient$wasMaximized;
   @Unique
   private boolean octoclient$ownBorderless;

   @Shadow
   private boolean isSoftScreen() {
      throw new AssertionError();
   }

   @Shadow
   private void setMode() {
      throw new AssertionError();
   }

   @Unique
   private int octoclient$softScreenExtraRows() {
      return this.isSoftScreen() ? 1 : 0;
   }

   @Override
   public void octoclient$reapplyFullscreenMode() {
      if (this.fullscreen) {
         this.setMode();
         this.eventHandler.framebufferSizeChanged();
      }
   }

   @Inject(
      method = {"onMove"},
      at = {@At("TAIL")}
   )
   private void octoclient$onMoveTail(long unusedHandle, int unusedX, int unusedY, CallbackInfo ci) {
      if (!BorderlessFullscreen.isCompetingModLoaded() && !this.fullscreen && GLFW.glfwGetWindowAttrib(this.handle, 131080) != 1) {
         this.windowedX = this.x;
         this.windowedY = this.y;
      }
   }

   @Inject(
      method = {"onResize"},
      at = {@At("TAIL")}
   )
   private void octoclient$onResizeTail(long unusedHandle, int unusedWidth, int unusedHeight, CallbackInfo ci) {
      if (!BorderlessFullscreen.isCompetingModLoaded() && !this.fullscreen && GLFW.glfwGetWindowAttrib(this.handle, 131080) != 1) {
         this.windowedWidth = this.width;
         this.windowedHeight = this.height;
      }
   }

   @Inject(
      method = {"setMode"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$onSetMode(CallbackInfo ci) {
      if (!BorderlessFullscreen.isCompetingModLoaded()) {
         long windowHandle = this.handle;
         if (this.fullscreen && !this.octoclient$wasFullscreen) {
            this.octoclient$wasMaximized = GLFW.glfwGetWindowAttrib(windowHandle, 131080) == 1;
            if (this.octoclient$wasMaximized) {
               this.x = this.windowedX;
               this.y = this.windowedY;
               this.width = this.windowedWidth;
               this.height = this.windowedHeight;
            }
         }

         if (BorderlessFullscreen.isActive()) {
            ci.cancel();
            this.octoclient$updateWindowState();
            if (!this.fullscreen && this.octoclient$wasMaximized) {
               GLFW.glfwMaximizeWindow(windowHandle);
               this.octoclient$wasMaximized = false;
            }
         } else if (this.octoclient$ownBorderless) {
            this.octoclient$leaveOwnBorderless();
         }

         this.octoclient$wasFullscreen = this.fullscreen;
      }
   }

   @Inject(
      method = {"setMode"},
      at = {@At("TAIL")}
   )
   private void octoclient$onSetModeTail(CallbackInfo ci) {
      if (!BorderlessFullscreen.isCompetingModLoaded() && !this.fullscreen && this.octoclient$wasMaximized) {
         GLFW.glfwMaximizeWindow(this.handle);
         this.octoclient$wasMaximized = false;
      }
   }

   @Unique
   private void octoclient$updateWindowState() {
      Window window = (Window)this;
      long windowHandle = this.handle;
      boolean wasExclusive = GLFW.glfwGetWindowMonitor(windowHandle) != 0L;
      if (this.fullscreen) {
         if (wasExclusive) {
            GLFW.glfwSetWindowMonitor(windowHandle, 0L, this.windowedX, this.windowedY, this.windowedWidth, this.windowedHeight, -1);
         } else if (!this.octoclient$wasFullscreen) {
            this.windowedX = this.x;
            this.windowedY = this.y;
            this.windowedWidth = this.width;
            this.windowedHeight = this.height;
         }

         Monitor monitor = window.findBestMonitor();
         if (monitor != null) {
            VideoMode videoMode = monitor.currentMode();
            GLFW.glfwSetWindowAttrib(windowHandle, 131077, 0);
            GLFW.glfwSetWindowAttrib(windowHandle, 131078, 0);
            this.x = monitor.x();
            this.y = monitor.y();
            this.width = videoMode.getWidth();
            this.height = videoMode.getHeight();
            GLFW.glfwSetWindowPos(windowHandle, this.x, this.y);
            GLFW.glfwSetWindowSize(windowHandle, this.width, this.height + this.octoclient$softScreenExtraRows());
            this.octoclient$ownBorderless = true;
         }
      } else {
         if (wasExclusive) {
            GLFW.glfwSetWindowMonitor(windowHandle, 0L, this.windowedX, this.windowedY, this.windowedWidth, this.windowedHeight, -1);
         }

         this.octoclient$leaveOwnBorderless();
         GLFW.glfwSetWindowPos(windowHandle, this.x, this.y);
         GLFW.glfwSetWindowSize(windowHandle, this.width, this.height);
      }

      GLFW.glfwFocusWindow(windowHandle);
   }

   @Unique
   private void octoclient$leaveOwnBorderless() {
      long windowHandle = this.handle;
      GLFW.glfwSetWindowAttrib(windowHandle, 131077, 1);
      GLFW.glfwSetWindowAttrib(windowHandle, 131078, 1);
      GLFW.glfwRestoreWindow(windowHandle);
      this.x = this.windowedX;
      this.y = this.windowedY;
      this.width = this.windowedWidth;
      this.height = this.windowedHeight;
      this.octoclient$ownBorderless = false;
   }
}
