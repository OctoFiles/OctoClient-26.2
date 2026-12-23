package com.nnpg.glazed.modules.main;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.meteor.MouseScrollEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.ChunkOcclusionEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

public class GlazedFreecam extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> speed = this.sgGeneral
      .add(new DoubleSetting.Builder().name("speed").description("Move freely.").defaultValue(0.8).min(0.05).max(20.0).sliderRange(0.05, 20.0).build());
   private final Setting<Boolean> staySneaking = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("stay-sneaking")
            .description("If you were already sneaking when you enabled freecam, keeps you sneaking so you stay on the ground and mine underwater faster.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   public final Vector3d currentPosition = new Vector3d();
   public final Vector3d previousPosition = new Vector3d();
   public float yaw;
   public float pitch;
   public float previousYaw;
   public float previousPitch;
   private CameraType currentPerspective;
   private double savedFovEffect;
   private boolean savedBobView;
   private boolean isMovingForward;
   private boolean isMovingBackward;
   private boolean isMovingRight;
   private boolean isMovingLeft;
   private boolean isMovingUp;
   private boolean isMovingDown;
   private boolean sneakOnEnable;
   private long lastFrameTime;

   public GlazedFreecam() {
      super(GlazedAddon.CATEGORY, "glazed-freecam", "Move freely.");
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.level != null && this.mc.options != null) {
         this.savedFovEffect = this.mc.options.fovEffectScale().get();
         this.savedBobView = this.mc.options.bobView().get();
         this.mc.options.fovEffectScale().set(0.0);
         this.mc.options.bobView().set(false);
         this.yaw = this.mc.player.getYRot();
         this.pitch = this.mc.player.getXRot();
         this.currentPerspective = this.mc.options.getCameraType();
         Vec3 eyePos = this.mc.player.getEyePosition();
         this.currentPosition.set(eyePos.x, eyePos.y, eyePos.z);
         this.previousPosition.set(eyePos.x, eyePos.y, eyePos.z);
         this.mc.player.setDeltaMovement(0.0, 0.0, 0.0);
         if (this.currentPerspective == CameraType.THIRD_PERSON_FRONT) {
            this.yaw += 180.0F;
            this.pitch *= -1.0F;
         }

         this.mc.options.setCameraType(CameraType.FIRST_PERSON);
         this.previousYaw = this.yaw;
         this.previousPitch = this.pitch;
         this.isMovingForward = this.mc.options.keyUp.isDown();
         this.isMovingBackward = this.mc.options.keyDown.isDown();
         this.isMovingRight = this.mc.options.keyRight.isDown();
         this.isMovingLeft = this.mc.options.keyLeft.isDown();
         this.isMovingUp = this.mc.options.keyJump.isDown();
         this.isMovingDown = this.mc.options.keyShift.isDown();
         this.sneakOnEnable = this.mc.player.isShiftKeyDown();
         this.lastFrameTime = System.currentTimeMillis();
         this.resetMovementKeys();
         this.reloadChunks();
      } else {
         this.toggle();
      }
   }

   @Override
   public void onDeactivate() {
      this.restoreView();
   }

   @EventHandler
   private void onGameLeft(GameLeftEvent event) {
      this.restoreView();
      this.toggle();
   }

   @EventHandler
   private void onRespawn(PacketEvent.Receive event) {
      if (event.packet instanceof ClientboundRespawnPacket) {
         this.restoreView();
         this.toggle();
      }
   }

   private void restoreView() {
      this.resetMovementKeys();
      this.sneakOnEnable = false;
      this.previousPosition.set(this.currentPosition);
      this.previousYaw = this.yaw;
      this.previousPitch = this.pitch;
      this.mc.execute(this::reloadChunks);
      if (this.mc.options != null) {
         this.mc.options.fovEffectScale().set(this.savedFovEffect);
         this.mc.options.bobView().set(this.savedBobView);
         this.mc.options.setCameraType(this.currentPerspective != null ? this.currentPerspective : CameraType.FIRST_PERSON);
      }
   }

   @EventHandler
   private void onChunkOcclusion(ChunkOcclusionEvent event) {
      event.cancel();
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.options != null) {
         this.resetMovementKeys();
         if (this.staySneaking.get() && this.sneakOnEnable) {
            this.mc.options.keyShift.setDown(true);
         }

         if (this.mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            this.mc.options.setCameraType(CameraType.FIRST_PERSON);
         }
      }
   }

   public void onGameRender() {
      if (this.mc.options != null) {
         this.pollMovementKeys();
         this.previousPosition.set(this.currentPosition);
         this.previousYaw = this.yaw;
         this.previousPitch = this.pitch;
         long currentTime = System.currentTimeMillis();
         float deltaTime = (float)(currentTime - this.lastFrameTime) / 1000.0F;
         this.lastFrameTime = currentTime;
         if (deltaTime > 0.1F) {
            deltaTime = 0.1F;
         }

         if (deltaTime < 0.001F) {
            deltaTime = 0.016F;
         }

         Vec3 forward = Vec3.directionFromRotation(0.0F, this.yaw);
         Vec3 right = Vec3.directionFromRotation(0.0F, this.yaw + 90.0F);
         double moveX = 0.0;
         double moveY = 0.0;
         double moveZ = 0.0;
         double moveSpeed = this.speed.get() * 2.0 * (this.isBoundDown(this.mc.options.keySprint) ? 2.0 : 1.0);
         if (this.isMovingForward) {
            moveX += forward.x * moveSpeed;
            moveZ += forward.z * moveSpeed;
         }

         if (this.isMovingBackward) {
            moveX -= forward.x * moveSpeed;
            moveZ -= forward.z * moveSpeed;
         }

         if (this.isMovingRight) {
            moveX += right.x * moveSpeed;
            moveZ += right.z * moveSpeed;
         }

         if (this.isMovingLeft) {
            moveX -= right.x * moveSpeed;
            moveZ -= right.z * moveSpeed;
         }

         if (this.isMovingUp) {
            moveY += moveSpeed;
         }

         if (this.isMovingDown) {
            moveY -= moveSpeed;
         }

         this.currentPosition.x += moveX * (double)deltaTime * 5.0;
         this.currentPosition.y += moveY * (double)deltaTime * 5.0;
         this.currentPosition.z += moveZ * (double)deltaTime * 5.0;
      }
   }

   @EventHandler(
      priority = 100
   )
   private void onMouseScroll(MouseScrollEvent event) {
      if (event.value != 0.0 && this.mc.gui.screen() == null) {
         this.adjustSpeed(event.value > 0.0 ? 1 : -1);
         event.cancel();
      }
   }

   public void adjustSpeed(int dir) {
      double step = Math.max(0.25, this.speed.get() * 0.15);
      this.speed.set(Math.max(0.05, Math.min(20.0, this.speed.get() + (double)dir * step)));
   }

   public void updateRotation(double deltaYaw, double deltaPitch) {
      this.yaw += (float)deltaYaw;
      this.pitch += (float)deltaPitch;
      this.yaw = Mth.wrapDegrees(this.yaw);
      this.pitch = Mth.clamp(this.pitch, -90.0F, 90.0F);
   }

   public double getInterpolatedX(float partialTicks) {
      return this.currentPosition.x;
   }

   public double getInterpolatedY(float partialTicks) {
      return this.currentPosition.y;
   }

   public double getInterpolatedZ(float partialTicks) {
      return this.currentPosition.z;
   }

   public double getInterpolatedYaw(float partialTicks) {
      return (double)this.yaw;
   }

   public double getInterpolatedPitch(float partialTicks) {
      return (double)this.pitch;
   }

   private void resetMovementKeys() {
      if (this.mc.options != null) {
         this.mc.options.keyUp.setDown(false);
         this.mc.options.keyDown.setDown(false);
         this.mc.options.keyRight.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyJump.setDown(false);
         this.mc.options.keyShift.setDown(false);
      }
   }

   private void pollMovementKeys() {
      boolean active = this.mc.gui.screen() == null && !this.isKeyPressed(292);
      this.isMovingForward = active && this.isBoundDown(this.mc.options.keyUp);
      this.isMovingBackward = active && this.isBoundDown(this.mc.options.keyDown);
      this.isMovingRight = active && this.isBoundDown(this.mc.options.keyRight);
      this.isMovingLeft = active && this.isBoundDown(this.mc.options.keyLeft);
      this.isMovingUp = active && this.isBoundDown(this.mc.options.keyJump);
      this.isMovingDown = active && this.isBoundDown(this.mc.options.keyShift);
   }

   private boolean isBoundDown(KeyMapping bind) {
      if (bind != null && this.mc.getWindow() != null) {
         try {
            Key key = InputConstants.getKey(bind.saveString());
            if (key != null && !key.equals(InputConstants.UNKNOWN)) {
               long window = this.mc.getWindow().handle();
               return key.getType() == Type.MOUSE ? GLFW.glfwGetMouseButton(window, key.getValue()) == 1 : GLFW.glfwGetKey(window, key.getValue()) == 1;
            } else {
               return false;
            }
         } catch (Throwable var5) {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isKeyPressed(int key) {
      return this.mc.getWindow() != null && GLFW.glfwGetKey(this.mc.getWindow().handle(), key) == 1;
   }

   private void reloadChunks() {
      if (this.mc.levelRenderer != null && this.mc.level != null) {
         this.mc.levelRenderer.invalidateCompiledGeometry(this.mc.level, this.mc.options, this.mc.gameRenderer.mainCamera(), this.mc.getBlockColors());
      }
   }
}
