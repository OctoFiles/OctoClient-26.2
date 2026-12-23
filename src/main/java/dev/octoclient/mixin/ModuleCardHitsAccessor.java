package dev.octoclient.mixin;

import dev.octoclient.integration.oneconfig.ModuleCardHits;
import dev.octoclient.module.Module;
import java.util.LinkedHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModuleCardHits.class)
public interface ModuleCardHitsAccessor {
   @Accessor("bounds")
   LinkedHashMap<String, float[]> octoclient$getBounds();

   @Accessor("cards")
   LinkedHashMap<String, Module> octoclient$getCards();
}
