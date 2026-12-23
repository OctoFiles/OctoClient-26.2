package dev.octoclient.module.visuals;

import dev.octoclient.module.Module;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class VisualsModules {
   private VisualsModules() {
   }

   public static List<VisualsModules.Entry> create() {
      List<VisualsModules.Entry> entries = new ArrayList<>();
      entries.add(new VisualsModules.Entry(new VisualColorModule(), Items.AMETHYST_SHARD));
      entries.addAll(AstolfoModules.create());
      return entries;
   }

   public static record Entry(Module module, Item icon) {
   }
}
