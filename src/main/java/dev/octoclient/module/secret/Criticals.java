package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;

public class Criticals extends Module {
   private static Criticals instance;
   private final ModeSetting mode = new ModeSetting(
      "mode", "The mode on how Criticals will function.", "Packet", List.of("None", "Packet", "UpdatedNCP", "OldNCP", "Jump", "MiniJump")
   );
   private final BooleanSetting onlyKillaura = new BooleanSetting("only-killaura", "Only performs crits when using killaura.", false);
   private final BooleanSetting smashAttack = new BooleanSetting("smash-attack", "Will always perform smash attacks when using a mace.", true);
   private final NumberSetting additionalHeight = new NumberSetting(
      "additional-height", "The amount of additional height to spoof. More height means more damage.", 0.0, 0.0, 100.0, 0.1
   );

   public Criticals() {
      super("Criticals", "Performs critical attacks when you hit your target.", 'C');
      this.addSetting(this.mode);
      this.addSetting(this.onlyKillaura);
      this.addSetting(this.smashAttack);
      this.addSetting(this.additionalHeight);
      instance = this;
   }

   public static void beforeAttack(Minecraft client, Player attacker) {
      Criticals module = instance;
      if (module != null && module.isEnabled() && client.player != null && client.level != null) {
         if (client.player == attacker && !module.mode.getValue().equals("None")) {
            if (!module.onlyKillaura.isEnabled() || ModuleManager.get().byName("KillAura").map(Module::isEnabled).orElse(false)) {
               if (module.smashAttack.isEnabled() && client.player.getMainHandItem().getItem() instanceof MaceItem) {
                  if (!MaceAura.simulationActive()) {
                     if (!client.player.isFallFlying()) {
                        module.sendHeight(client, 0.0);
                        module.sendHeight(client, 1.501 + module.additionalHeight.getValue());
                        module.sendHeight(client, 0.0);
                     }
                  }
               } else if (client.player.onGround() && !client.player.isInWater() && !client.player.isInLava() && !client.player.onClimbable()) {
                  String var3 = module.mode.getValue();
                  switch (var3) {
                     case "Packet":
                     case "Jump":
                     case "MiniJump":
                        module.sendHeight(client, 0.0625);
                        module.sendHeight(client, 0.0);
                        break;
                     case "UpdatedNCP":
                        module.sendHeight(client, 8.0E-7);
                        module.sendHeight(client, 0.0);
                        break;
                     case "OldNCP":
                        module.sendHeight(client, 0.11);
                        module.sendHeight(client, 0.1100013579);
                        module.sendHeight(client, 1.3579E-6);
                  }
               }
            }
         }
      }
   }

   private void sendHeight(Minecraft client, double height) {
      if (client.player != null && client.getConnection() != null) {
         client.getConnection().send(new Pos(client.player.getX(), client.player.getY() + height, client.player.getZ(), false, false));
      }
   }
}
