package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.internal.FunctionKeyMeta
import dev.octoclient.module.settings.ClientSettings
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function4
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nLazyGridDsl.kt\nKotlin\n*S Kotlin\n*F\n+ 1 LazyGridDsl.kt\nandroidx/compose/foundation/lazy/grid/LazyGridDslKt$items$5\n+ 2 StylesPage.kt\ndev/octoclient/integration/oneconfig/StylesPageKt\n+ 3 Composer.kt\nandroidx/compose/runtime/ComposerKt\n*L\n1#1,798:1\n130#2:799\n133#2,2:806\n1047#3,6:800\n*S KotlinDebug\n*F\n+ 1 StylesPage.kt\ndev/octoclient/integration/oneconfig/StylesPageKt\n*L\n130#1:800,6\n*E\n"])
// $VF: Class flags could not be determined
internal class `StylesPageKt$StylesGallery$lambda$6$0$0$$inlined$items$default$5` : Function4<LazyGridItemScope, Integer, Composer, Integer, Unit> {
   fun `StylesPageKt$StylesGallery$lambda$6$0$0$$inlined$items$default$5`(`$items`: java.util.List, var2: java.lang.String, var3: MutableIntState) {
      this.$items = `$items`;
      this.$applied$inlined = var2;
      this.$version$delegate$inlined = var3;
   }

   @Composable
   @FunctionKeyMeta(key = -1117249557, startOffset = 31394, endOffset = 31432)
   fun LazyGridItemScope.invoke(it: Int, `$composer`: Composer, `$changed`: Int) {
      ComposerKt.sourceInformation(`$composer`, "CN(it)684@31404L22:LazyGridDsl.kt#7791vq");
      var `$dirty`: Int = `$changed`;
      if ((`$changed` and 6) == 0) {
         `$dirty` = `$changed` or (if (`$composer`.changed(`$this$items`)) 4 else 2);
      }

      if ((`$changed` and 48) == 0) {
         `$dirty` |= if (`$composer`.changed(it)) 32 else 16;
      }

      if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(-1117249557, `$dirty`, -1, "androidx.compose.foundation.lazy.grid.items.<anonymous> (LazyGridDsl.kt:684)");
         }

         var var10001: Any = this.$items.get(it);
         var `$changedx`: Int = 14 and `$dirty`;
         var look: StyleLook = var10001 as StyleLook;
         `$composer`.startReplaceGroup(-1913773718);
         ComposerKt.sourceInformation(`$composer`, "CN(look)*129@5049L112,129@5011L150:StylesPage.kt#n5hsct");
         var var10000: StyleLook = look;
         var var22: Boolean = look.getName() == this.$applied$inlined;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1185192531, "CC(remember):StylesPage.kt#9igjgp");
         var `invalid$iv`: Boolean = (`$changedx` and 112 xor 48) > 32 && `$composer`.changed(look) || (`$changedx` and 48) == 32;
         var `it$iv`: Any = `$composer`.rememberedValue();
         var var10002: Any;
         if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
            var10002 = `it$iv`;
         } else {
            var var19: Function0 = new Function0<Unit>(look, this.$version$delegate$inlined) {
               {
                  this.$look = `$look`;
                  this.$version$delegate = `$version$delegate`;
               }

               public final void invoke() {
                  ClientSettings.applyModuleStyle(this.$look.getName());
                  StylesPageKt.access$StylesGallery$lambda$3(this.$version$delegate, StylesPageKt.access$StylesGallery$lambda$2(this.$version$delegate) + 1);
               }
            };
            var10000 = look;
            `$composer`.updateRememberedValue(var19);
            var10002 = var19;
         }

         var var21: Function0 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         StylesPageKt.access$StyleCard(var10000, var22, var21, `$composer`, 14 and `$changedx` shr 3);
         `$composer`.endReplaceGroup();
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }
   }
}
