package dev.octoclient.mixin;

import androidx.compose.material.TextKt;
import androidx.compose.ui.text.font.FontFamily;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.util.ComposeUiFonts;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextKt.class)
public abstract class ComposeFontSettingsMixin {
   @ModifyVariable(
      method = {
         "*(Ljava/lang/String;Landroidx/compose/ui/Modifier;JJLandroidx/compose/ui/text/font/FontStyle;Landroidx/compose/ui/text/font/FontWeight;Landroidx/compose/ui/text/font/FontFamily;JLandroidx/compose/ui/text/style/TextDecoration;Landroidx/compose/ui/text/style/TextAlign;JIZIILkotlin/jvm/functions/Function1;Landroidx/compose/ui/text/TextStyle;Landroidx/compose/runtime/Composer;III)V"
      },
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private static FontFamily octoclient$applyClientFont(FontFamily original) {
      if (!(Minecraft.getInstance().gui.screen() instanceof OctoMenuScreen)) {
         return original;
      }

      return ComposeUiFonts.family(ClientSettings.uiFontName());
   }
}
