package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.internal.FunctionKeyMeta
import dev.octoclient.module.Module
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function4
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nLazyGridDsl.kt\nKotlin\n*S Kotlin\n*F\n+ 1 LazyGridDsl.kt\nandroidx/compose/foundation/lazy/grid/LazyGridDslKt$items$5\n+ 2 CosmeticsPage.kt\ndev/octoclient/integration/oneconfig/CosmeticsPageKt\n+ 3 Composer.kt\nandroidx/compose/runtime/ComposerKt\n*L\n1#1,798:1\n238#2,4:799\n245#2:809\n246#2,2:816\n1047#3,6:803\n1047#3,6:810\n*S KotlinDebug\n*F\n+ 1 CosmeticsPage.kt\ndev/octoclient/integration/oneconfig/CosmeticsPageKt\n*L\n241#1:803,6\n245#1:810,6\n*E\n"])
// $VF: Class flags could not be determined
internal class `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$5` : Function4<LazyGridItemScope, Integer, Composer, Integer, Unit> {
   fun `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$5`(`$items`: java.util.List, var2: MutableIntState, var3: MutableState) {
      this.$items = `$items`;
      this.$version$delegate$inlined = var2;
      this.$previewName$delegate$inlined = var3;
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
         var module: Module = var10001 as Module;
         `$composer`.startReplaceGroup(675300611);
         ComposerKt.sourceInformation(`$composer`, "CN(module)*240@10247L168,244@10457L13,237@10123L373:CosmeticsPage.kt#n5hsct");
         var var10000: Module = module;
         var var30: Int = CosmeticsPageKt.access$CosmeticsGallery$lambda$9(this.$version$delegate$inlined);
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1545808307, "CC(remember):CosmeticsPage.kt#9igjgp");
         var `invalid$iv`: Boolean = `$composer`.changedInstance(module);
         var `it$iv`: Any = `$composer`.rememberedValue();
         var var10002: Any;
         if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
            var10002 = `it$iv`;
         } else {
            var var19: Function0 = new Function0<Unit>(module, this.$previewName$delegate$inlined) {
               {
                  this.$module = `$module`;
                  this.$previewName$delegate = `$previewName$delegate`;
               }

               public final void invoke() {
                  CosmeticsPageKt.access$CosmeticsGallery$lambda$13(this.$previewName$delegate, this.$module.getName());
                  CosmeticGalleryState.INSTANCE.setPreviewName(this.$module.getName());
               }
            };
            var10000 = module;
            `$composer`.updateRememberedValue(var19);
            var10002 = var19;
         }

         var var21: Function0 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         var10002 = var21;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1545814872, "CC(remember):CosmeticsPage.kt#9igjgp");
         `it$iv` = `$composer`.rememberedValue();
         var var10003: Any;
         if (`it$iv` === Composer.Companion.getEmpty()) {
            var var22: Function0 = new Function0<Unit>(this.$version$delegate$inlined) {
               {
                  this.$version$delegate = `$version$delegate`;
               }

               public final void invoke() {
                  CosmeticsPageKt.access$CosmeticsGallery$lambda$10(
                     this.$version$delegate, CosmeticsPageKt.access$CosmeticsGallery$lambda$9(this.$version$delegate) + 1
                  );
               }
            };
            var10002 = var21;
            `$composer`.updateRememberedValue(var22);
            var10003 = var22;
         } else {
            var10003 = `it$iv`;
         }

         var21 = var10003 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         CosmeticsPageKt.access$CosmeticTile(var10000, var30, (Function0)var10002, var21, `$composer`, 3072 or 14 and `$changedx` shr 3);
         `$composer`.endReplaceGroup();
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }
   }
}
