package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

public class Emotes extends Module implements Module.Tickable {
   private static Emotes instance;
   private final ModeSetting emote = new ModeSetting("Emote", "Choose the local player animation", "Dance", List.of("Dance", "Wave", "Cheer"));
   private final NumberSetting duration = new NumberSetting("Duration", "Emote length in seconds", 5.0, 1.0, 30.0, 1.0);
   private final KeybindSetting playKey = new KeybindSetting("Play Emote Key", "Start the selected emote", 72);
   private boolean wasDown;
   private long startedAt;

   public Emotes() {
      super("Emotes", "Play an animated local player pose", 'E');
      this.addSetting(this.emote);
      this.addSetting(this.duration);
      this.addSetting(this.playKey);
      instance = this;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.gui.screen() == null && client.player != null && this.playKey.getKeyCode() != 0) {
         boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.playKey.getKeyCode());
         if (down && !this.wasDown) {
            this.startedAt = System.currentTimeMillis();
         }

         this.wasDown = down;
      } else {
         this.wasDown = false;
      }
   }

   public static boolean playSelected() {
      if (instance != null && instance.isEnabled()) {
         instance.startedAt = System.currentTimeMillis();
         return true;
      } else {
         return false;
      }
   }

   public static boolean applyPose(PlayerModel model, AvatarRenderState state, int localPlayerId) {
      if (instance != null
         && instance.isEnabled()
         && instance.startedAt != 0L
         && state.id == localPlayerId
         && System.currentTimeMillis() - instance.startedAt <= (long)instance.duration.getInt() * 1000L) {
         float time = (float)(System.currentTimeMillis() - instance.startedAt) / 1000.0F;
         float wave = (float)Math.sin((double)(time * 7.5F));
         String var5 = instance.emote.getValue();
         switch (var5) {
            case "Wave":
               model.rightArm.xRot = -2.35F + wave * 0.12F;
               model.rightArm.zRot = -0.3F;
               model.leftArm.xRot = -0.15F;
               model.rightLeg.xRot = 0.08F;
               model.leftLeg.xRot = -0.08F;
               break;
            case "Cheer":
               model.rightArm.xRot = -3.0F + wave * 0.12F;
               model.leftArm.xRot = -3.0F - wave * 0.12F;
               model.rightArm.zRot = -0.2F;
               model.leftArm.zRot = 0.2F;
               model.rightLeg.xRot = wave * 0.12F;
               model.leftLeg.xRot = -wave * 0.12F;
               break;
            default:
               model.rightArm.xRot = -0.75F + wave * 0.65F;
               model.leftArm.xRot = -0.75F - wave * 0.65F;
               model.rightArm.zRot = -0.25F;
               model.leftArm.zRot = 0.25F;
               model.rightLeg.xRot = wave * 0.35F;
               model.leftLeg.xRot = -wave * 0.35F;
               model.body.yRot = wave * 0.12F;
         }

         return true;
      } else {
         return false;
      }
   }
}
