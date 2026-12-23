package dev.octoclient.mixin;

import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Options.class})
public interface OptionsAccessor {
   @Accessor("preferredGraphicsBackendFromStartup")
   PreferredGraphicsApi octoclient$startupGraphicsApi();
}
