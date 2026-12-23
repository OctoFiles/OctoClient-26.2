package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.world.item.Items;

public class NoFall extends Module {
   private static NoFall instance;
   private final ModeSetting mode = new ModeSetting("mode", "The mode of NoFall.", "Packet", List.of("Packet", "NoGround", "AirPlace", "Place"));
   private final BooleanSetting resetOnDisable = new BooleanSetting("reset-on-disable", "Resets the fall distance when the module is disabled.", true);
   private final BooleanSetting pauseOnMace = new BooleanSetting("pause-on-mace", "Pauses while you are holding a mace.", true);

   public NoFall() {
      super("NoFall", "Prevents you from taking fall damage.", 'N');
      this.addSetting(this.mode);
      this.addSetting(this.resetOnDisable);
      this.addSetting(this.pauseOnMace);
      instance = this;
   }

   public static Packet<?> rewrite(Packet<?> packet, LocalPlayer player) {
      NoFall module = instance;
      if (module != null && module.isEnabled() && player != null) {
         if (!(packet instanceof ServerboundMovePlayerPacket move) || player.onGround()) {
            return packet;
         }

         if (module.pauseOnMace.isEnabled() && player.getMainHandItem().getItem() == Items.MACE) {
            return packet;
         } else {
            boolean ground = !module.mode.getValue().equals("NoGround");
            if (move.isOnGround() == ground) {
               return packet;
            } else {
               if (move instanceof Pos pos) {
                  return new Pos(pos.getX(0.0), pos.getY(0.0), pos.getZ(0.0), ground, pos.horizontalCollision());
               }

               if (move instanceof PosRot posRot) {
                  return new PosRot(
                     posRot.getX(0.0), posRot.getY(0.0), posRot.getZ(0.0), posRot.getYRot(0.0F), posRot.getXRot(0.0F), ground, posRot.horizontalCollision()
                  );
               }

               return packet;
            }
         }
      } else {
         return packet;
      }
   }
}
