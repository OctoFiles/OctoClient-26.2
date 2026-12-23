package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class MaceMacro extends Module implements Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance while replaying.", 4.5, 0.0, 8.0, 0.1);
   private final NumberSetting maxFrames = new NumberSetting("max-frames", "Upper bound for a recording.", 200.0, 20.0, 1000.0, 20.0);
   private final BooleanSetting attackDuringPlayback = new BooleanSetting("attack", "Attacks the nearest target while replaying.", true);
   private final ActionSetting recordAction = new ActionSetting("Record", "Start or stop recording the current aim path", "Record", this::toggleRecording);
   private final ActionSetting playAction = new ActionSetting("Play", "Replay the recorded aim path", "Play", this::startPlayback);
   private final ActionSetting clearAction = new ActionSetting("Clear", "Delete the recording", "Clear", this::clear);
   private final List<MaceMacro.Frame> frames = new ArrayList<>();
   private boolean recording;
   private int recordTick;
   private int playIndex;

   public MaceMacro() {
      super("MaceMacro", "Records and replays mace fight sequences.", 'M');
      this.addSetting(this.range);
      this.addSetting(this.maxFrames);
      this.addSetting(this.attackDuringPlayback);
      this.addSetting(this.recordAction);
      this.addSetting(this.playAction);
      this.addSetting(this.clearAction);
      this.requiresItem("mace");
   }

   private void toggleRecording() {
      this.recording = !this.recording;
      this.recordTick = 0;
      if (this.recording) {
         this.frames.clear();
         this.playIndex = 0;
      }
   }

   private void startPlayback() {
      this.recording = false;
      this.playIndex = 0;
   }

   private void clear() {
      this.frames.clear();
      this.playIndex = 0;
      this.recording = false;
   }

   @Override
   protected void onDisable() {
      this.recording = false;
      this.playIndex = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null) {
         if (this.recording) {
            if (this.frames.size() < this.maxFrames.getInt()) {
               this.frames.add(new MaceMacro.Frame(this.recordTick++, client.player.getYRot(), client.player.getXRot()));
            }
         } else if (this.playIndex < this.frames.size()) {
            MaceMacro.Frame frame = this.frames.get(this.playIndex++);
            client.player.setYRot(frame.yaw());
            client.player.setXRot(frame.pitch());
            client.player.setYHeadRot(frame.yaw());
            if (this.attackDuringPlayback.isEnabled()) {
               LivingEntity target = AuraUtil.target(client, this.range.getValue(), "Players", true, true);
               if (target != null && client.player.getAttackStrengthScale(0.5F) >= 1.0F) {
                  client.gameMode.attack(client.player, target);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
               }
            }
         }
      }
   }

   private static record Frame(int tick, float yaw, float pitch) {
   }
}
