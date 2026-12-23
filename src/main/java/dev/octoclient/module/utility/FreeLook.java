package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.octoclient.OctoClient;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class FreeLook extends Module implements Module.Tickable {
   private final ModeSetting startView = new ModeSetting(
      "Start View",
      "Camera angle when Free Look starts: behind the player, in front of them, or the last one",
      "Behind",
      List.of("Behind", "In Front", "Keep Direction")
   );
   private final NumberSetting cameraDistance = new NumberSetting("Camera Distance", "Distance of the third-person camera", 4.0, 0.0, 64.0, 0.5);
   private final BooleanSetting returnToFirstPerson = new BooleanSetting("Return to First Person", "Return to first person when Free Look ends", false);
   private final BooleanSetting scrollDistance = new BooleanSetting("Scroll Camera Distance", "Use the mouse wheel to change camera distance", true);
   private final BooleanSetting blockInventoryScrolling = new BooleanSetting(
      "Block Inventory Scrolling", "Prevent inventory scrolling from changing camera distance", true
   );
   private final BooleanSetting applyDistanceInThirdPerson = new BooleanSetting(
      "Third-Person Camera Distance", "Use the configured distance in normal third person", false
   );
   private final BooleanSetting throughWallsFreeLook = new BooleanSetting(
      "Free Look Through Walls", "Let the free look camera pass through blocks so you can see through walls", false
   );
   private final BooleanSetting throughWallsThirdPerson = new BooleanSetting(
      "F5 Through Walls", "Let the normal third-person camera pass through blocks so you can see through walls", false
   );
   private KeyMapping holdKey;
   private KeyMapping toggleKey;
   private boolean active;
   private boolean toggled;
   private boolean forced;
   private float cameraYaw;
   private float cameraPitch;
   private boolean hasCameraAngle;
   private CameraType previousCameraType;

   public FreeLook() {
      super("Free Look", "Look around without changing your character's direction", ModuleCategory.UTILITY, 'F');
      this.addSetting(this.startView);
      this.addSetting(this.cameraDistance);
      this.addSetting(this.returnToFirstPerson);
      this.addSetting(this.scrollDistance);
      this.addSetting(this.blockInventoryScrolling);
      this.addSetting(this.applyDistanceInThirdPerson);
      this.addSetting(this.throughWallsFreeLook);
      this.addSetting(this.throughWallsThirdPerson);
   }

   public void registerKeyMappings() {
      Category category = OctoClient.KEYS;
      this.holdKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.free_look_hold", Type.KEYSYM, 89, category));
      this.toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.free_look_toggle", Type.KEYSYM, 77, category));
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         if (client.gui.screen() != null) {
            if (!this.forced && this.active && !this.toggled) {
               this.stop(client);
            }
         } else if (this.forced) {
            if (!this.active) {
               this.start(client);
            }
         } else {
            while (this.toggleKey.consumeClick()) {
               if (this.active && this.toggled) {
                  this.toggled = false;
                  this.stop(client);
               } else if (!this.active) {
                  this.start(client);
                  this.toggled = true;
               }
            }

            if (this.holdKey.isDown() && !this.toggled) {
               if (!this.active) {
                  this.start(client);
               }
            } else if (this.active && !this.toggled) {
               this.stop(client);
            }
         }
      } else {
         this.stop(client);
      }
   }

   private void start(Minecraft client) {
      if (!this.active && client.player != null) {
         this.previousCameraType = client.options.getCameraType();
         this.resetAngles(client.player);
         this.active = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }
   }

   private void stop(Minecraft client) {
      if (!this.active) {
         this.toggled = false;
      } else {
         this.active = false;
         this.toggled = false;
         if (this.previousCameraType != null) {
            client.options.setCameraType(this.returnToFirstPerson.isEnabled() ? CameraType.FIRST_PERSON : this.previousCameraType);
            this.previousCameraType = null;
         }
      }
   }

   @Override
   protected void onDisable() {
      this.stop(Minecraft.getInstance());
   }

   public boolean isFreeLooking() {
      return this.active;
   }

   public void setForced(boolean forced) {
      this.forced = forced;
      Minecraft client = Minecraft.getInstance();
      if (forced) {
         if (!this.active) {
            this.start(client);
         }
      } else if (this.active && !this.toggled) {
         this.stop(client);
      }
   }

   public void setDistance(double distance) {
      this.cameraDistance.setRaw(distance);
   }

   public boolean capturesTurn(Entity entity) {
      return this.active && entity == Minecraft.getInstance().player;
   }

   public void addLookDelta(double yawDelta, double pitchDelta) {
      this.cameraYaw += (float)yawDelta * 0.15F;
      this.cameraPitch = Mth.clamp(this.cameraPitch - (float)pitchDelta * 0.15F, -90.0F, 90.0F);
   }

   public float cameraYaw() {
      return this.cameraYaw;
   }

   public float cameraPitch() {
      return this.cameraPitch;
   }

   public float cameraDistance() {
      return this.cameraDistance.getFloat();
   }

   public boolean shouldApplyDistance() {
      return this.active || this.applyDistanceInThirdPerson.isEnabled();
   }

   public boolean ignoresWalls() {
      if (this.active) {
         return this.throughWallsFreeLook.isEnabled();
      } else {
         Minecraft client = Minecraft.getInstance();
         return this.throughWallsThirdPerson.isEnabled() && client.options != null && !client.options.getCameraType().isFirstPerson();
      }
   }

   public boolean scrollDistanceEnabled() {
      return this.scrollDistance.isEnabled();
   }

   public boolean blockInventoryScrolling() {
      return this.blockInventoryScrolling.isEnabled();
   }

   public void changeDistance(double scroll) {
      this.cameraDistance.setRaw(this.cameraDistance.getSnapped() - Math.signum(scroll) * 0.5);
   }

   private void resetAngles(Player player) {
      this.cameraPitch = -player.getXRot();
      String var2 = this.startView.getValue();
      switch (var2) {
         case "In Front":
            this.cameraYaw = player.getYRot() + 180.0F;
            break;
         case "Keep Direction":
            if (!this.hasCameraAngle) {
               this.cameraYaw = player.getYRot();
            }
            break;
         default:
            this.cameraYaw = player.getYRot();
      }

      this.hasCameraAngle = true;
   }

   public void resetView() {
      Minecraft client = Minecraft.getInstance();
      if (this.active && client.player != null) {
         this.resetAngles(client.player);
      }
   }
}
