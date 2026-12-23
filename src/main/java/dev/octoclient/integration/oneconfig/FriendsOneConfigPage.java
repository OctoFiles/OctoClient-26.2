package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnKt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ColumnScopeInstance
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.Vertical
import androidx.compose.material.TextKt
import androidx.compose.runtime.Applier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.ComposablesKt
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.CompositionLocalMap
import androidx.compose.runtime.RecomposeScopeImplKt
import androidx.compose.runtime.ScopeUpdateScope
import androidx.compose.runtime.Updater
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.runtime.internal.StabilityInferred
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposedModifierKt
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment.Horizontal
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import kotlin.jvm.functions.Function0
import kotlin.jvm.internal.SourceDebugExtension
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

@StabilityInferred(parameters = 0)
@SourceDebugExtension(["SMAP\nMenuTabs.kt\nKotlin\n*S Kotlin\n*F\n+ 1 MenuTabs.kt\ndev/octoclient/integration/oneconfig/FriendsOneConfigPage\n+ 2 Dp.kt\nandroidx/compose/ui/unit/DpKt\n+ 3 Column.kt\nandroidx/compose/foundation/layout/ColumnKt\n+ 4 Layout.kt\nandroidx/compose/ui/layout/LayoutKt\n+ 5 Composables.kt\nandroidx/compose/runtime/ComposablesKt\n*L\n1#1,259:1\n142#2:260\n142#2:289\n87#3,6:261\n94#3:293\n81#4,6:267\n88#4,6:282\n96#4:292\n402#5,9:273\n411#5:288\n412#5,2:290\n*S KotlinDebug\n*F\n+ 1 MenuTabs.kt\ndev/octoclient/integration/oneconfig/FriendsOneConfigPage\n*L\n234#1:260\n243#1:289\n233#1:261,6\n233#1:293\n233#1:267,6\n233#1:282,6\n233#1:292\n233#1:273,9\n233#1:288\n233#1:290,2\n*E\n"])
class FriendsOneConfigPage : OneConfigPage(
      "octoclient:friends", PageText.Companion.translatable("octoclient.page.friends", "Friends"), "group", MenuGroups.client
   ) {
   @JvmField
   @JvmStatic
   public int $stable = OneConfigPage.$stable;

   public open val order: Int


   @Composable
   @ComposableTarget(applier = "androidx.compose.ui.UiComposable")
   @FunctionKeyMeta(key = -1059763445, startOffset = 9432, endOffset = 10072)
   public open fun Content() {
      `$composer` = `$composer`.startRestartGroup(-1059763445);
      ComposerKt.sourceInformation(`$composer`, "C(Content)232@9456L610:MenuTabs.kt#n5hsct");
      if (`$composer`.shouldExecute((`$changed` and 1) != 0, `$changed` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(-1059763445, `$changed`, -1, "dev.octoclient.integration.oneconfig.FriendsOneConfigPage.Content (MenuTabs.kt:231)");
         }

         var var3: Modifier = PaddingKt.padding-VpY3zN4(
            SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)16), Dp.constructor-impl((float)14)
         );
         var var38: Horizontal = Alignment.Companion.getCenterHorizontally();
         var `verticalArrangement$iv`: Vertical = Arrangement.INSTANCE.getCenter() as Vertical;
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
         );
         var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
            `verticalArrangement$iv`, var38, `$composer`, 14 and 438 shr 3 or 112 and 438 shr 3
         );
         var `$changed$iv$iv`: Int = 112 and 438 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var3);
         var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$iv`: Int = 896 and `$changed$iv$iv` shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composer`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composer`.startReusableNode();
         if (`$composer`.getInserting()) {
            `$composer`.createNode(`factory$iv$iv$iv`);
         } else {
            `$composer`.useNode();
         }

         var `$this$Layout_u24lambda_u240$iv$iv`: Composer = Updater.constructor-impl(`$composer`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `measurePolicy$iv`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
         var `$changedx`: Int = 6 or 112 and 438 shr 6;
         var `$this$Content_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 405804413, "C237@9687L146,242@9846L29,243@9888L168:MenuTabs.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "No friends added yet",
            null,
            OctoStyle.INSTANCE.getTextPrimary-0d7_KjU(),
            TextUnitKt.getSp(12),
            null,
            null,
            null,
            0L,
            null,
            null,
            0L,
            0,
            false,
            0,
            0,
            null,
            null,
            `$composer`,
            3078,
            0,
            131058
         );
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
         TextKt.Text--4IGK_g(
            "OctoClient has no friend list of its own.",
            null,
            OctoStyle.INSTANCE.getTextSecondary-0d7_KjU(),
            TextUnitKt.getSp(9),
            null,
            null,
            null,
            0L,
            null,
            null,
            0L,
            0,
            false,
            0,
            0,
            null,
            null,
            `$composer`,
            3078,
            0,
            131058
         );
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }

      var var42: ScopeUpdateScope = `$composer`.endRestartGroup();
      if (var42 != null) {
         var42.updateScope(FriendsOneConfigPage::Content$lambda$1);
      }
   }

   @JvmStatic
   fun `Content$lambda$1`(`$tmp0_rcvr`: FriendsOneConfigPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
      `$tmp0_rcvr`.Content(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
      return Unit.INSTANCE;
   }
}
