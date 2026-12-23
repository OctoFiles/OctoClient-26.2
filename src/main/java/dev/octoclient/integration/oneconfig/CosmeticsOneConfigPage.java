package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.RecomposeScopeImplKt
import androidx.compose.runtime.ScopeUpdateScope
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.runtime.internal.StabilityInferred
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

@StabilityInferred(parameters = 0)
class CosmeticsOneConfigPage : OneConfigPage(
      "octoclient:cosmetics", PageText.Companion.translatable("octoclient.page.cosmetics", "Cosmetics"), "star", PageGroup.MODS_AND_OPTIONS
   ) {
   @JvmField
   @JvmStatic
   public int $stable = OneConfigPage.$stable;

   public open val order: Int = 1


   @Composable
   @ComposableTarget(applier = "androidx.compose.ui.UiComposable")
   @FunctionKeyMeta(key = 2093779074, startOffset = 5974, endOffset = 6022)
   public open fun Content() {
      `$composer` = `$composer`.startRestartGroup(2093779074);
      ComposerKt.sourceInformation(`$composer`, "C(Content)135@5998L18:CosmeticsPage.kt#n5hsct");
      if (`$composer`.shouldExecute((`$changed` and 1) != 0, `$changed` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(2093779074, `$changed`, -1, "dev.octoclient.integration.oneconfig.CosmeticsOneConfigPage.Content (CosmeticsPage.kt:134)");
         }

         CosmeticsPageKt.CosmeticsGallery(`$composer`, 0);
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }

      var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
      if (var10000 != null) {
         var10000.updateScope(CosmeticsOneConfigPage::Content$lambda$0);
      }
   }

   @JvmStatic
   fun `Content$lambda$0`(`$tmp0_rcvr`: CosmeticsOneConfigPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
      `$tmp0_rcvr`.Content(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
      return Unit.INSTANCE;
   }
}
