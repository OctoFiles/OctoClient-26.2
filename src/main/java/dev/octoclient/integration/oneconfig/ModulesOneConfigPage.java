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
class ModulesOneConfigPage(pageId: String) : OneConfigPage(
      pageId,
      PageText.Companion.translatable("octoclient.page.modules", if (pageId == "oneconfig:octoclient_menu") "OctoClient" else "Modules"),
      "layers",
      PageGroup.MODS_AND_OPTIONS
   ) {
   @JvmField
   @JvmStatic
   public int $stable = OneConfigPage.$stable;

   public open val order: Int


   @Composable
   @ComposableTarget(applier = "androidx.compose.ui.UiComposable")
   @FunctionKeyMeta(key = -1463381534, startOffset = 3859, endOffset = 3902)
   public open fun Content() {
      `$composer` = `$composer`.startRestartGroup(-1463381534);
      ComposerKt.sourceInformation(`$composer`, "C(Content)86@3883L13:ModulesPage.kt#n5hsct");
      if (`$composer`.shouldExecute((`$changed` and 1) != 0, `$changed` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(-1463381534, `$changed`, -1, "dev.octoclient.integration.oneconfig.ModulesOneConfigPage.Content (ModulesPage.kt:85)");
         }

         ModulesPageKt.ModulesGrid(null, `$composer`, 0, 1);
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }

      var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
      if (var10000 != null) {
         var10000.updateScope(ModulesOneConfigPage::Content$lambda$0);
      }
   }

   @JvmStatic
   fun `Content$lambda$0`(`$tmp0_rcvr`: ModulesOneConfigPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
      `$tmp0_rcvr`.Content(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
      return Unit.INSTANCE;
   }
}
