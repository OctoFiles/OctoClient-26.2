package dev.beli.skylyrics.mixin;

import dev.beli.skylyrics.dev.TestHookSwitch;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class SkyLyricsMixinPlugin implements IMixinConfigPlugin {
   public static boolean existsOnThisVersion(String mixinSimpleName) {
      return true;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (!existsOnThisVersion(mixinClassName.substring(mixinClassName.lastIndexOf(46) + 1))) {
         return false;
      } else {
         return mixinClassName.endsWith(".MinecraftFrameMixin")
            ? TestHookSwitch.enabled()
            : !mixinClassName.endsWith(".FontPageMixin") || !FabricLoader.getInstance().isModLoaded("immediatelyfast");
      }
   }

   public void onLoad(String mixinPackage) {
   }

   public String getRefMapperConfig() {
      return null;
   }

   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   public List<String> getMixins() {
      return null;
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
