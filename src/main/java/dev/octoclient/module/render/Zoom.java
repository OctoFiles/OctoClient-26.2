package dev.octoclient.module.render;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;

public class Zoom extends Module implements Module.Tickable {
   private final KeybindSetting zoomKey = new KeybindSetting("Zoom Key", "Hold this key to zoom in", 67);
   private final BooleanSetting enableScrolling = new BooleanSetting("Enable Scrolling", "Adjust zoom strength with the mouse wheel", true);
   private final BooleanSetting smoothCamera = new BooleanSetting("Smooth Camera", "Enable Minecraft's smooth-camera mode while zooming", false);
   private final BooleanSetting smoothZoom = new BooleanSetting("Smooth Zoom", "Animate zoom transitions", true);
   private final BooleanSetting adjustMouseSensitivity = new BooleanSetting("Adjust Mouse Sensitivity", "Reduce mouse sensitivity as the view zooms in", true);
   private final NumberSetting zoomInDuration = new NumberSetting("Zoom In Duration", "Zoom-in transition time in milliseconds", 180.0, 0.0, 1500.0, 10.0);
   private final NumberSetting zoomOutDuration = new NumberSetting("Zoom Out Duration", "Zoom-out transition time in milliseconds", 220.0, 0.0, 1500.0, 10.0);
   private final NumberSetting scrollStrength = new NumberSetting("Scroll Strength", "FOV change per mouse-wheel notch", 3.0, 1.0, 15.0, 1.0);
   private final ModeSetting easing = new ModeSetting("Easing", "Transition curve", "Ease Out", List.of("Linear", "Ease In", "Ease Out", "Ease In Out"));
   private final NumberSetting amount = new NumberSetting("Zoom Amount", "How many FOV degrees to reduce", 14.0, 2.0, 100.0, 1.0);
   private boolean zoomed;
   private boolean originalSmoothCamera;
   private double originalSensitivity;
   private int baseline;
   private float current;
   private float transitionStart;
   private float transitionTarget;
   private long transitionStartNanos;

   public Zoom() {
      super("Zoom", "Hold a key to zoom in", ModuleCategory.SECRET, 'Z');
      this.addSetting(this.zoomKey);
      this.addSetting(this.enableScrolling);
      this.addSetting(this.smoothCamera);
      this.addSetting(this.smoothZoom);
      this.addSetting(this.adjustMouseSensitivity);
      this.addSetting(this.zoomInDuration);
      this.addSetting(this.zoomOutDuration);
      this.addSetting(this.scrollStrength);
      this.addSetting(this.easing);
      this.addSetting(this.amount);
   }

   @Override
   protected void onDisable() {
      this.restore();
   }

   @Override
   public void onTick(Minecraft client) {
      boolean held = this.zoomKey.getKeyCode() != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.zoomKey.getKeyCode());
      boolean requested = held && client.gui.screen() == null && client.level != null;
      if (requested && !this.zoomed) {
         this.beginZoom(client);
      }

      if (this.zoomed) {
         float target = requested ? Math.max(1.0F, (float)this.baseline - this.amount.getFloat()) : (float)this.baseline;
         if (requested != this.transitionTarget < (float)this.baseline) {
            this.startTransition(target);
         } else if (Math.abs(target - this.transitionTarget) > 0.01F) {
            this.startTransition(target);
         }

         if (!this.smoothZoom.isEnabled()) {
            this.current = target;
            client.options.fov().set(Math.round(this.current));
            if (!requested) {
               this.restore();
            }
         } else {
            long duration = Math.round((requested ? this.zoomInDuration : this.zoomOutDuration).getSnapped() * 1000000.0);
            float progress = duration == 0L ? 1.0F : Math.min(1.0F, (float)(System.nanoTime() - this.transitionStartNanos) / (float)duration);
            float eased = ease(progress, this.easing.getValue());
            this.current = this.transitionStart + (this.transitionTarget - this.transitionStart) * eased;
            client.options.fov().set(Math.round(this.current));
            if (this.adjustMouseSensitivity.isEnabled()) {
               double ratio = Math.max(0.1, Math.min(1.0, (double)(this.current / (float)Math.max(1, this.baseline))));
               client.options.sensitivity().set(this.originalSensitivity * ratio);
            }

            if (!requested && progress >= 1.0F) {
               this.restore();
            }
         }
      }
   }

   private void beginZoom(Minecraft client) {
      this.zoomed = true;
      this.baseline = client.options.fov().get();
      this.current = (float)this.baseline;
      this.originalSensitivity = client.options.sensitivity().get();
      this.originalSmoothCamera = client.options.smoothCamera;
      if (this.smoothCamera.isEnabled()) {
         client.options.smoothCamera = true;
      }

      this.startTransition(Math.max(1.0F, (float)this.baseline - this.amount.getFloat()));
   }

   private void startTransition(float target) {
      this.transitionStart = this.current;
      this.transitionTarget = target;
      this.transitionStartNanos = System.nanoTime();
   }

   private static float ease(float value, String mode) {
      float t = Math.max(0.0F, Math.min(1.0F, value));

      return switch (mode) {
         case "Ease In" -> t * t;
         case "Ease Out" -> 1.0F - (1.0F - t) * (1.0F - t);
         case "Ease In Out" -> t < 0.5F ? 2.0F * t * t : 1.0F - (float)Math.pow((double)(-2.0F * t + 2.0F), 2.0) / 2.0F;
         default -> t;
      };
   }

   public static boolean adjustFromScroll(double vertical) {
      Zoom module = Zoom.ModuleManagerHolder.zoom();
      Minecraft client = Minecraft.getInstance();
      if (module != null && module.isEnabled() && module.enableScrolling.isEnabled() && module.zoomed && vertical != 0.0 && client.gui.screen() == null) {
         module.amount.setRaw(module.amount.getValue() + Math.signum(vertical) * module.scrollStrength.getSnapped());
         return true;
      } else {
         return false;
      }
   }

   private void restore() {
      if (this.zoomed) {
         Minecraft client = Minecraft.getInstance();
         client.options.fov().set(this.baseline);
         client.options.sensitivity().set(this.originalSensitivity);
         client.options.smoothCamera = this.originalSmoothCamera;
         this.zoomed = false;
         this.current = (float)this.baseline;
      }
   }

   private static final class ModuleManagerHolder {
      private static Zoom zoom() {
         return ModuleManager.get().byName("Zoom", Zoom.class).orElse(null);
      }
   }
}
