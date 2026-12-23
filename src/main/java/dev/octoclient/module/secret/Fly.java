package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.phys.Vec3;

public class Fly extends Module implements Module.Tickable {
   private static Fly instance;
   private final ModeSetting mode = new ModeSetting("mode", "The mode for Flight.", "Abilities", List.of("Abilities", "Velocity"));
   private final NumberSetting speed = new NumberSetting("speed", "Your speed when flying.", 0.1, 0.0, 2.0, 0.01);
   private final BooleanSetting verticalSpeedMatch = new BooleanSetting(
      "vertical-speed-match", "Matches your vertical speed to your horizontal speed, otherwise uses vanilla ratio.", false
   );
   private final BooleanSetting noSneak = new BooleanSetting("no-sneak", "Prevents you from sneaking while flying.", false);
   private final ModeSetting antiKickMode = new ModeSetting("mode (anti kick)", "The mode for anti kick.", "Packet", List.of("Normal", "Packet", "None"));
   private final NumberSetting antiKickDelay = new NumberSetting(
      "delay (anti kick)", "The amount of delay, in ticks, between flying down a bit and returning to the original position.", 20.0, 1.0, 200.0, 1.0
   );
   private final NumberSetting offTime = new NumberSetting(
      "off-time (anti kick)", "The amount of delay, in ticks, to fly down a bit to reset floating ticks.", 1.0, 1.0, 20.0, 1.0
   );
   private int delayLeft;
   private int offLeft;
   private float lastYaw;

   public Fly() {
      super("Flight", "FLYYYY! No Fall is recommended with this module.", 'F');
      this.addSetting(this.mode);
      this.addSetting(this.speed);
      this.addSetting(this.verticalSpeedMatch);
      this.addSetting(this.noSneak);
      this.addSetting(this.antiKickMode);
      this.addSetting(this.antiKickDelay);
      this.addSetting(this.offTime);
      instance = this;
   }

   public static Fly get() {
      return instance;
   }

   @Override
   protected void onEnable() {
      Minecraft client = Minecraft.getInstance();
      this.delayLeft = this.antiKickDelay.getInt();
      this.offLeft = this.offTime.getInt();
      if (client.player != null) {
         if (this.mode.getValue().equals("Abilities") && !client.player.isSpectator()) {
            client.player.getAbilities().flying = true;
            if (client.player.getAbilities().instabuild) {
               return;
            }

            client.player.getAbilities().mayfly = true;
         }
      }
   }

   @Override
   protected void onDisable() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         if (this.mode.getValue().equals("Abilities") && !client.player.isSpectator()) {
            abilitiesOff(client);
         }
      }
   }

   private static void abilitiesOff(Minecraft client) {
      client.player.getAbilities().flying = false;
      client.player.getAbilities().setFlyingSpeed(0.05F);
      if (!client.player.getAbilities().instabuild) {
         client.player.getAbilities().mayfly = false;
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         float currentYaw = client.player.getYRot();
         this.lastYaw = currentYaw;
         if (this.delayLeft > 0) {
            this.delayLeft--;
         }

         boolean antiKick = !this.antiKickMode.getValue().equals("None");
         if (antiKick && this.offLeft <= 0 && this.delayLeft <= 0) {
            this.delayLeft = this.antiKickDelay.getInt();
            this.offLeft = this.offTime.getInt();
            if (this.antiKickMode.getValue().equals("Packet")) {
               Vec3 pos = client.player.position();
               if (client.getConnection() != null) {
                  client.getConnection().send(new Pos(pos.x, pos.y - 0.0313, pos.z, client.player.onGround(), client.player.horizontalCollision));
               }
            }
         } else if (antiKick && this.delayLeft <= 0) {
            if (this.antiKickMode.getValue().equals("Normal") && this.mode.getValue().equals("Abilities")) {
               client.player.getAbilities().flying = false;
            }

            if (this.antiKickMode.getValue().equals("Packet") && this.offLeft == this.offTime.getInt()) {
               Vec3 pos = client.player.position();
               if (client.getConnection() != null) {
                  client.getConnection().send(new Pos(pos.x, pos.y - 0.0313, pos.z, client.player.onGround(), client.player.horizontalCollision));
               }
            }

            this.offLeft--;
         }

         if (this.mode.getValue().equals("Velocity")) {
            client.player.getAbilities().flying = false;
            Vec3 velocity = new Vec3(0.0, 0.0, 0.0);
            float vertical = this.speed.getFloat() * (this.verticalSpeedMatch.isEnabled() ? 10.0F : 5.0F);
            if (client.options.keyJump.isDown()) {
               velocity = velocity.add(0.0, (double)vertical, 0.0);
            }

            if (client.options.keyShift.isDown()) {
               velocity = velocity.subtract(0.0, (double)vertical, 0.0);
            }

            client.player.setDeltaMovement(velocity);
            if (this.noSneak.isEnabled()) {
               client.player.setOnGround(false);
            }
         } else if (!client.player.isSpectator()) {
            client.player.getAbilities().setFlyingSpeed(this.speed.getFloat());
            client.player.getAbilities().flying = true;
            if (client.player.getAbilities().instabuild) {
               return;
            }

            client.player.getAbilities().mayfly = true;
         }
      }
   }

   public static boolean shouldCancelAbilities() {
      Fly module = instance;
      return module != null && module.isEnabled() && module.mode.getValue().equals("Abilities");
   }
}
