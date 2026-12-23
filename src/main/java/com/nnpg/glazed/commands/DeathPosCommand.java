package com.nnpg.glazed.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Optional;
import meteordevelopment.meteorclient.commands.Command;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;

public class DeathPosCommand extends Command {
   public DeathPosCommand() {
      super("deathpos", "Prints the last death location the server sent you, and copies it.");
   }

   @Override
   public void build(LiteralArgumentBuilder<ClientSuggestionProvider> builder) {
      builder.executes(context -> {
         if (mc.player == null) {
            this.error("Join a server first.", new Object[0]);
            return 1;
         } else {
            Optional<GlobalPos> death = mc.player.getLastDeathLocation();
            if (death.isEmpty()) {
               this.error("The server never sent a last death location. Nothing to show.", new Object[0]);
               return 1;
            } else {
               BlockPos pos = death.get().pos();
               String coords = pos.getX() + " " + pos.getY() + " " + pos.getZ();
               this.info("Last death: (highlight)%s(default) in %s", new Object[]{coords, death.get().dimension().identifier()});
               mc.keyboardHandler.setClipboard(coords);
               this.info("Copied to your clipboard.", new Object[0]);
               return 1;
            }
         }
      });
   }
}
