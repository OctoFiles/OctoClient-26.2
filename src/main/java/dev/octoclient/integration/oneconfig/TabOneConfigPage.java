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
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

@StabilityInferred(parameters = 0)
class TabOneConfigPage(tab: MenuTab) : OneConfigPage(tab.pageId(), PageText.Companion.literal(tab.getTitle()), tab.getIcon(), MenuGroups.modules) {
   @JvmField
   @JvmStatic
   public int $stable = OneConfigPage.$stable;

   private final val tab: MenuTab
   public open val order: Int

   init {
      this.tab = tab;
      this.order = this.tab.getOrder();
   }

   @Composable
   @ComposableTarget(applier = "androidx.compose.ui.UiComposable")
   @FunctionKeyMeta(key = -92659957, startOffset = 8949, endOffset = 9112)
   public open fun Content() {
      `$composer` = `$composer`.startRestartGroup(-92659957);
      ComposerKt.sourceInformation(`$composer`, "C(Content):MenuTabs.kt#n5hsct");
      var `$dirty`: Int = `$changed`;
      if ((`$changed` and 6) == 0) {
         `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(this) else `$composer`.changedInstance(this))) 4 else 2);
      }

      if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(-92659957, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TabOneConfigPage.Content (MenuTabs.kt:212)");
         }

         if (this.tab === MenuTab.SKIN) {
            `$composer`.startReplaceGroup(1231242253);
            ComposerKt.sourceInformation(`$composer`, "214@9012L18");
            CosmeticsPageKt.CosmeticsGallery(`$composer`, 0);
            `$composer`.endReplaceGroup();
         } else {
            `$composer`.startReplaceGroup(1231290427);
            ComposerKt.sourceInformation(`$composer`, "216@9060L36");
            ModulesPageKt.ModulesGrid(MenuTabsKt.modulesOf(this.tab), `$composer`, 0, 0);
            `$composer`.endReplaceGroup();
         }

         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }

      var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
      if (var10000 != null) {
         var10000.updateScope(TabOneConfigPage::Content$lambda$0);
      }
   }

   @JvmStatic
   fun `Content$lambda$0`(`$tmp0_rcvr`: TabOneConfigPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
      `$tmp0_rcvr`.Content(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
      return Unit.INSTANCE;
   }
}
