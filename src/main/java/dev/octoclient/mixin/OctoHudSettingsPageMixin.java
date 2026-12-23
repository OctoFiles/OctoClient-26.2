package dev.octoclient.mixin;

import dev.octoclient.menu.ModuleSettingsMenuKt;
import dev.octoclient.menu.OctoMenuKt;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OctoMenuKt.class)
public abstract class OctoHudSettingsPageMixin {
   private static final Method SETTINGS_RENDERER = findSettingsRenderer();

   private static Method findSettingsRenderer() {
      for (Method method : ModuleSettingsMenuKt.class.getDeclaredMethods()) {
         Class<?>[] parameters = method.getParameterTypes();
         if (method.getName().equals("MenuModuleSettings-rAjV9yQ")
            && parameters.length == 5
            && parameters[0] == Module.class
            && parameters[1] == float.class
            && parameters[2].getName().equals("androidx.compose.runtime.Composer")
            && parameters[3] == int.class
            && parameters[4] == int.class
            && Modifier.isStatic(method.getModifiers())) {
            return method;
         }
      }

      throw new ExceptionInInitializerError("The HUD settings renderer was not found");
   }

   @Inject(
      method = {"SettingsPage(Landroidx/compose/runtime/Composer;I)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void octoclient$showClientSettings(@Coerce Object composer, int changed, CallbackInfo callback) {
      Module settings = ModuleManager.get()
         .byName("Client Settings")
         .orElseThrow(() -> new IllegalStateException("Client Settings module is not registered"));

      try {
         SETTINGS_RENDERER.invoke(null, settings, 0.0F, composer, 14, 2);
      } catch (java.lang.reflect.InvocationTargetException exception) {
         Throwable cause = exception.getCause();
         if (cause instanceof RuntimeException runtimeException) {
            throw runtimeException;
         }
         if (cause instanceof Error error) {
            throw error;
         }
         throw new IllegalStateException("Could not render settings on the HUD settings page", cause);
      } catch (IllegalAccessException exception) {
         throw new IllegalStateException("Could not render settings on the HUD settings page", exception);
      }

      callback.cancel();
   }
}
