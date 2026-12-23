@file:SourceDebugExtension(["SMAP\nCreditsPage.kt\nKotlin\n*S Kotlin\n*F\n+ 1 CreditsPage.kt\ndev/octoclient/integration/oneconfig/CreditsPageKt\n+ 2 Dp.kt\nandroidx/compose/ui/unit/DpKt\n+ 3 Column.kt\nandroidx/compose/foundation/layout/ColumnKt\n+ 4 Layout.kt\nandroidx/compose/ui/layout/LayoutKt\n+ 5 Composables.kt\nandroidx/compose/runtime/ComposablesKt\n+ 6 Row.kt\nandroidx/compose/foundation/layout/RowKt\n+ 7 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,149:1\n142#2:150\n142#2:151\n142#2:216\n142#2:225\n142#2:226\n142#2:227\n87#3:152\n85#3,8:153\n94#3:224\n87#3:228\n85#3,8:229\n94#3:264\n81#4,6:161\n88#4,6:176\n81#4,6:194\n88#4,6:209\n96#4:219\n96#4:223\n81#4,6:237\n88#4,6:252\n96#4:263\n402#5,9:167\n411#5:182\n402#5,9:200\n411#5:215\n412#5,2:217\n412#5,2:221\n402#5,9:243\n411#5:258\n412#5,2:261\n99#6:183\n95#6,10:184\n106#6:220\n2199#7,2:259\n*S KotlinDebug\n*F\n+ 1 CreditsPage.kt\ndev/octoclient/integration/oneconfig/CreditsPageKt\n*L\n63#1:150\n64#1:151\n73#1:216\n125#1:225\n127#1:226\n128#1:227\n59#1:152\n59#1:153,8\n59#1:224\n122#1:228\n122#1:229,8\n122#1:264\n59#1:161,6\n59#1:176,6\n66#1:194,6\n66#1:209,6\n66#1:219\n59#1:223\n122#1:237,6\n122#1:252,6\n122#1:263\n59#1:167,9\n59#1:182\n66#1:200,9\n66#1:215\n66#1:217,2\n59#1:221,2\n122#1:243,9\n122#1:258\n122#1:261,2\n66#1:183\n66#1:184,10\n66#1:220\n136#1:259,2\n*E\n"])

package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.ScrollKt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnKt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ColumnScopeInstance
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.RowKt
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.RowScopeInstance
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.Vertical
import androidx.compose.foundation.shape.RoundedCornerShapeKt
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposedModifierKt
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.ClipKt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import kotlin.jvm.functions.Function0
import kotlin.jvm.internal.SourceDebugExtension
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

private final val CARD_BG: Color
private final val ACCENT: Color
private final val TEXT_DIM: Color
private long CARD_BG = ColorKt.Color(4281019706L);
private long ACCENT = ColorKt.Color(4291077887L);
private long TEXT_DIM = ColorKt.Color(4288323764L);

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 2110341489, startOffset = 2281, endOffset = 4172)
public fun OctoCredits() {
   `$composer` = `$composer`.startRestartGroup(2110341489);
   ComposerKt.sourceInformation(`$composer`, "C(OctoCredits)61@2396L21,58@2305L1865:CreditsPage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(2110341489, `$changed`, -1, "dev.octoclient.integration.oneconfig.OctoCredits (CreditsPage.kt:57)");
      }

      var var62: Modifier = PaddingKt.padding-VpY3zN4(
         ScrollKt.verticalScroll$default(
            SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
            ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
            false,
            null,
            false,
            14,
            null
         ),
         Dp.constructor-impl((float)14),
         Dp.constructor-impl((float)12)
      );
      var var65: Vertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10)) as Vertical;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         var65, Alignment.Companion.getStart(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var62);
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
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$OctoCredits_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1799363389, "C65@2553L441,79@3003L224,85@3236L212,93@3457L207,100@3673L276,109@3958L206:CreditsPage.kt#n5hsct"
      );
      var `verticalAlignment$iv`: androidx.compose.ui.Alignment.Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `modifier$iv`: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
      var `factory$iv$iv$ivx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivx`: Int = 896 and `$changed$iv$ivx` shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(`factory$iv$iv$ivx`);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$ivx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 384 shr 6;
      var `$this$OctoCredits_u24lambda_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 757711935, "C66@2619L176,72@2808L28,73@2849L135:CreditsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         "OctoClient",
         null,
         Color.Companion.getWhite-0d7_KjU(),
         TextUnitKt.getSp(20),
         null,
         FontWeight.Companion.getSemiBold(),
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
         200070,
         0,
         131026
      );
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "v1.0.0", null, TEXT_DIM, TextUnitKt.getSp(12), null, null, null, 0L, null, null, 0L, 0, false, 0, 0, null, null, `$composer`, 3462, 0, 131058
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      TextKt.Text--4IGK_g(
         "Dark utility client for Minecraft 26.2 (Fabric) with its own module catalog, HUD editor and cosmetics.",
         null,
         TEXT_DIM,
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
         3456,
         0,
         131058
      );
      CreditsCard(
         "Project",
         CollectionsKt.listOf(new java.lang.String[]{"OctoClient", "Minecraft 26.2 · Fabric · Java 25", "github.com/OctoFiles/octoclient"}),
         `$composer`,
         54
      );
      CreditsCard(
         "Development",
         CollectionsKt.listOf(new java.lang.String[]{"Built by the OctoClient team.", "Bugs and ideas: GitHub Issues in the project repository."}),
         `$composer`,
         54
      );
      CreditsCard(
         "Built with",
         CollectionsKt.listOf(
            new java.lang.String[]{
               "OneConfig — settings, keybinds and HUD editor", "PolyCompose — Compose UI in the menu", "Fabric Loader and Fabric API", "Kotlin"
            }
         ),
         `$composer`,
         54
      );
      CreditsCard("Thanks", CollectionsKt.listOf("Thanks to everyone who tests OctoClient, reports bugs and suggests improvements."), `$composer`, 6);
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

   var var71: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var71 != null) {
      var71.updateScope(CreditsPageKt::OctoCredits$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -496414317, startOffset = 4194, endOffset = 4868)
private fun CreditsCard(title: String, rows: List<String>) {
   `$composer` = `$composer`.startRestartGroup(-496414317);
   ComposerKt.sourceInformation(`$composer`, "C(CreditsCard)N(title,rows)121@4251L615:CreditsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(title)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if ((if ((`$changed` and 64) == 0) `$composer`.changed(rows) else `$composer`.changedInstance(rows))) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-496414317, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CreditsCard (CreditsPage.kt:120)");
      }

      var var42: Modifier = PaddingKt.padding-VpY3zN4(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14)) as Shape
            ),
            CARD_BG,
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)10)
      );
      var var46: Vertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)4)) as Vertical;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         var46, Alignment.Companion.getStart(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var42);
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
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      var `$this$CreditsCard_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1521666420, "C129@4526L144:CreditsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         title,
         null,
         ACCENT,
         TextUnitKt.getSp(11),
         null,
         FontWeight.Companion.getSemiBold(),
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
         200064 or 14 and `$dirty`,
         0,
         131026
      );
      `$composer`.startReplaceGroup(643655545);
      ComposerKt.sourceInformation(`$composer`, "*136@4713L137");

      var `$this$forEach$iv`: java.lang.Iterable;
      for (Object element$iv : $this$forEach$iv) {
         TextKt.Text--4IGK_g(
            `element$iv` as java.lang.String,
            null,
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.86F, 0.0F, 0.0F, 0.0F, 14, null),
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
            `$composerx`,
            3456,
            0,
            131058
         );
      }

      `$composerx`.endReplaceGroup();
      ComposerKt.sourceInformationMarkerEnd(`$composerx`);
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

   var var49: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var49 != null) {
      var49.updateScope(CreditsPageKt::CreditsCard$lambda$1);
   }
}

public fun octoCreditsPage(): OneConfigPage {
   return new OctoCreditsOneConfigPage();
}

fun `OctoCredits$lambda$1`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoCredits(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CreditsCard$lambda$1`(`$title`: java.lang.String, `$rows`: java.util.List, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   CreditsCard(`$title`, `$rows`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

