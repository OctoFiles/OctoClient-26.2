package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.entity.player.Player;

public class AntiHunger extends Module implements Module.Tickable {
   private static AntiHunger instance;
   private final BooleanSetting sprint = new BooleanSetting("sprint", "Spoofs sprinting packets.", true);
   private final BooleanSetting onGround = new BooleanSetting("on-ground", "Spoofs the onGround flag.", true);
   private boolean lastOnGround;
   private boolean ignorePacket;

   public AntiHunger() {
      super("AntiHunger", "Reduces hunger consumption.", 'H');
      this.addSetting(this.sprint);
      this.addSetting(this.onGround);
      instance = this;
   }

   @Override
   protected void onEnable() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         this.lastOnGround = client.player.onGround();
      }
   }

   @Override
   public void onTick(Minecraft client) {
      Player player = client.player;
      if (player != null) {
         if (player.onGround() && !this.lastOnGround && this.onGround.isEnabled()) {
            this.ignorePacket = true;
         }

         this.lastOnGround = player.onGround();
      }
   }

   public static Packet<?> transform(Packet<?> packet, Minecraft client) {
      AntiHunger module = instance;
      if (module != null && module.isEnabled() && client.player != null) {
         Player player = client.player;
         if (!player.isPassenger() && !player.isInWater() && !player.isUnderWater()) {
            if (packet instanceof ServerboundPlayerCommandPacket command && module.sprint.isEnabled() && command.getAction() == Action.START_SPRINTING) {
               return null;
            }

            if (packet instanceof ServerboundMovePlayerPacket move
               && module.onGround.isEnabled()
               && player.onGround()
               && player.fallDistance <= 0.0
               && client.gameMode != null
               && !client.gameMode.isDestroying()) {
               if (module.ignorePacket) {
                  module.ignorePacket = false;
                  return packet;
               }

               if (move.isOnGround()) {
                  return spoof(move);
               }
            }

            return packet;
         } else {
            return packet;
         }
      } else {
         return packet;
      }
   }

   private static Packet<?> spoof(ServerboundMovePlayerPacket move) {
      boolean collision = move.horizontalCollision();
      if (move instanceof Pos pos) {
         return new Pos(pos.getX(0.0), pos.getY(0.0), pos.getZ(0.0), false, collision);
      } else if (move instanceof PosRot posRot) {
         return new PosRot(posRot.getX(0.0), posRot.getY(0.0), posRot.getZ(0.0), posRot.getYRot(0.0F), posRot.getXRot(0.0F), false, collision);
      } else {
         return (Packet<?>)(move instanceof Rot rot ? new Rot(rot.getYRot(0.0F), rot.getXRot(0.0F), false, collision) : move);
      }
   }
}
