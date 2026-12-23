package com.nnpg.glazed.mixins;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {Modules.class},
   remap = false
)
public class MeteorModulesHiddenMixin {
   private static boolean glazed$isGlazed(Category category) {
      return category != null && category.name.startsWith("Glazed");
   }

   @Inject(
      method = {"loopCategories"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void glazed$hideMeteorCategories(CallbackInfoReturnable<Iterable<Category>> cir) {
      List<Category> visible = new ArrayList<>();

      for (Category category : (Iterable)cir.getReturnValue()) {
         if (glazed$isGlazed(category)) {
            visible.add(category);
         }
      }

      cir.setReturnValue(visible);
   }

   @Inject(
      method = {"searchTitles"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void glazed$hideMeteorSearchResults(String text, CallbackInfoReturnable<List<Pair<Module, String>>> cir) {
      List<Pair<Module, String>> visible = new ArrayList<>();

      for (Pair<Module, String> entry : (List)cir.getReturnValue()) {
         if (glazed$isGlazed(((Module)entry.getFirst()).category)) {
            visible.add(entry);
         }
      }

      cir.setReturnValue(visible);
   }

   @Inject(
      method = {"searchSettingTitles"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void glazed$hideMeteorSettingSearchResults(String text, CallbackInfoReturnable<Set<Module>> cir) {
      Set<Module> visible = new LinkedHashSet<>();

      for (Module module : (Set)cir.getReturnValue()) {
         if (glazed$isGlazed(module.category)) {
            visible.add(module);
         }
      }

      cir.setReturnValue(visible);
   }
}
