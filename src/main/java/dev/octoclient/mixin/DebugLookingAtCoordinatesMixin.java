package dev.octoclient.mixin;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.utility.StreamerMode;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.client.gui.components.debug.DebugEntryLookingAt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({DebugEntryLookingAt.class})
public abstract class DebugLookingAtCoordinatesMixin {
   @ModifyArg(
      method = {"display"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;addToGroup(Lnet/minecraft/resources/Identifier;Ljava/util/Collection;)V"
      )},
      index = 1
   )
   private Collection<String> octo$maskTargetedBlockPosition(Collection<String> lines) {
      StreamerMode streamerMode = ModuleManager.get().byName("Streamer Mode", StreamerMode.class).orElse(null);
      if (streamerMode != null && streamerMode.masksF3Coordinates()) {
         Collection<String> masked = new ArrayList<>(lines.size());

         for (String line : lines) {
            masked.add(streamerMode.maskF3CoordinateLine(line));
         }

         return masked;
      } else {
         return lines;
      }
   }
}
