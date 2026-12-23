package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.BorderKt
import androidx.compose.foundation.CanvasKt
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.TapGestureDetectorKt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxKt
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInstance
import androidx.compose.foundation.layout.ColumnKt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ColumnScopeInstance
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.Horizontal
import androidx.compose.foundation.layout.Arrangement.HorizontalOrVertical
import androidx.compose.foundation.layout.Arrangement.Vertical
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridDslKt
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.GridCells.Fixed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.shape.RoundedCornerShapeKt
import androidx.compose.material.TextKt
import androidx.compose.runtime.Applier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.ComposablesKt
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.CompositionLocalMap
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.RecomposeScopeImplKt
import androidx.compose.runtime.ScopeUpdateScope
import androidx.compose.runtime.SnapshotIntStateKt
import androidx.compose.runtime.Updater
import androidx.compose.runtime.internal.ComposableLambdaKt
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposedModifierKt
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.ClipKt
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Brush.Companion
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputFilterKt
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import dev.octoclient.integration.oneconfig.PolyTheme.Surface
import dev.octoclient.module.settings.ClientSettings
import java.util.ArrayList
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.IntrinsicsKt
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import kotlin.jvm.functions.Function4
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

private final val CARD_BG: Color
private final val CARD_BORDER: Color
private final val ACCENT: Color
private final val TEXT_DIM: Color
private final val SAMPLE_SCENE_TOP: Color
private final val SAMPLE_SCENE_BOTTOM: Color
private const val COLUMNS: Int = 5
private long CARD_BG = ColorKt.Color(4281019706L);
private long CARD_BORDER = ColorKt.Color(536870911);
private long ACCENT = ColorKt.Color(4291077887L);
private long TEXT_DIM = ColorKt.Color(4288323764L);
private long SAMPLE_SCENE_TOP = ColorKt.Color(4287271846L);
private long SAMPLE_SCENE_BOTTOM = ColorKt.Color(4283718764L);

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1749655368, startOffset = 3876, endOffset = 5193)
public fun StylesGallery() {
   `$composer` = `$composer`.startRestartGroup(1749655368);
   ComposerKt.sourceInformation(`$composer`, "C(StylesGallery)102@3914L25,103@3959L33,104@4011L40,107@4131L1060:StylesPage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1749655368, `$changed`, -1, "dev.octoclient.integration.oneconfig.StylesGallery (StylesPage.kt:101)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 2086597153, "CC(remember):StylesPage.kt#9igjgp");
      var `verticalArrangement$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`verticalArrangement$iv` === Composer.Companion.getEmpty()) {
         var var77: Any = styleLooks();
         `$composer`.updateRememberedValue(var77);
         var10000 = var77;
      } else {
         var10000 = `verticalArrangement$iv`;
      }

      var `version$delegate`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2086598601, "CC(remember):StylesPage.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var var81: Any = SnapshotIntStateKt.mutableIntStateOf(0);
         `$composer`.updateRememberedValue(var81);
         var10000 = var81;
      } else {
         var10000 = `it$ivx`;
      }

      var applied: MutableIntState = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var61: Int = StylesGallery$lambda$2(applied);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2086600272, "CC(remember):StylesPage.kt#9igjgp");
      var var74: Boolean = `$composer`.changed(var61);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (!var74 && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxx`;
      } else {
         var var87: Any = appliedStyleName();
         `$composer`.updateRememberedValue(var87);
         var10000 = var87;
      }

      var var64: java.lang.String = var10000 as java.lang.String;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var60: java.lang.String = var64;
      var var80: java.util.Iterator = `version$delegate`.iterator();

      while (true) {
         if (!var80.hasNext()) {
            var10000 = null;
            break;
         }

         `it$ivxx` = var80.next();
         if ((`it$ivxx` as StyleLook).getName() == var60) {
            var10000 = `it$ivxx`;
            break;
         }
      }

      var10000 = var10000 as StyleLook;
      if (var10000 as StyleLook == null) {
         var10000 = CollectionsKt.first(`version$delegate`) as StyleLook;
      }

      var var67: Modifier = PaddingKt.padding-VpY3zN4(
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)14), Dp.constructor-impl((float)10)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var89: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var67);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var89, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$StylesGallery_u24lambda_u246`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 11350494, "C108@4218L158,114@4385L158,119@4552L30,120@4591L57,121@4657L30,127@4958L227,122@4696L489:StylesPage.kt#n5hsct"
      );
      TextKt.Text--4IGK_g(
         "Module Style",
         null,
         Color.Companion.getWhite-0d7_KjU(),
         TextUnitKt.getSp(14),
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
      TextKt.Text--4IGK_g(
         "Click a style to apply it to every module card and HUD panel.",
         null,
         TEXT_DIM,
         TextUnitKt.getSp(10),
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
         3462,
         0,
         131058
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      SamplePanel(
         (StyleLook)var10000,
         SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)72)),
         `$composer`,
         48
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)12)), `$composer`, 6);
      var var92: Fixed = new Fixed(5);
      var var95: Modifier = ColumnScope.weight$default(
         `$this$StylesGallery_u24lambda_u246`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
      );
      var var38: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
      var var96: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
      var10000 = var92 as GridCells;
      var var109: Modifier = var95;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Boolean = false;
      var var10005: Vertical = var96 as Vertical;
      var var10006: Horizontal = var38 as Horizontal;
      var var10007: Any = null;
      var var10008: Boolean = false;
      var var10009: Any = null;
      var var10010: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 138936417, "CC(remember):StylesPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changedInstance(`version$delegate`) or `$composer`.changed(var60);
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      var var10011: Any;
      if (!`invalid$ivx` && `it$ivxxx` != Composer.Companion.getEmpty()) {
         var10011 = `it$ivxxx`;
      } else {
         var var56: Function1 = StylesPageKt::StylesGallery$lambda$6$0$0;
         var109 = var95;
         var10002 = null;
         var10003 = null;
         var10004 = false;
         var10007 = null;
         var10008 = false;
         var10009 = null;
         var10010 = null;
         `$composer`.updateRememberedValue(var56);
         var10011 = var56;
      }

      var var98: Function1 = var10011 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      LazyGridDslKt.LazyVerticalGrid(
         (GridCells)var10000,
         var109,
         (LazyGridState)var10002,
         (PaddingValues)var10003,
         var10004,
         var10005,
         var10006,
         (FlingBehavior)var10007,
         var10008,
         (OverscrollEffect)var10009,
         (LazyLayoutCacheWindow)var10010,
         var98,
         `$composer`,
         1769472,
         0,
         1948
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

   var var107: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var107 != null) {
      var107.updateScope(StylesPageKt::StylesGallery$lambda$7);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1184131007, startOffset = 5297, endOffset = 6616)
private fun SamplePanel(look: StyleLook, modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(1184131007);
   ComposerKt.sourceInformation(`$composer`, "C(SamplePanel)N(look,modifier)141@5356L1258:StylesPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(look)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1184131007, `$dirty`, -1, "dev.octoclient.integration.oneconfig.SamplePanel (StylesPage.kt:140)");
      }

      var `$changed$iv`: Int = 14 and `$dirty` shr 3;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and `$changed$iv` shr 3 or 112 and `$changed$iv` shr 3
      );
      var `$changed$iv$iv`: Int = 112 and `$changed$iv` shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, modifier);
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
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and `$changed$iv` shr 6;
      var `$this$SamplePanel_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1600769349, "C142@5383L958,167@6350L29,168@6388L220:StylesPage.kt#n5hsct");
      var var95: Modifier = ClipKt.clip(
         ColumnScope.weight$default(
            `$this$SamplePanel_u24lambda_u240`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         ),
         RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)12)) as Shape
      );
      var var98: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var98, false);
      var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var95);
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
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$SamplePanel_u24lambda_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2069887644, "C146@5582L272,146@5551L303,153@5867L464:StylesPage.kt#n5hsct");
      var var106: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2144981035, "CC(remember):StylesPage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = (`$dirty` and 14) == 4;
      var `$changed$ivxxx`: Any = `$composer`.rememberedValue();
      var var109: Any;
      if (!`horizontalAlignment$iv` && `$changed$ivxxx` != Composer.Companion.getEmpty()) {
         var109 = `$changed$ivxxx`;
      } else {
         var109 = StylesPageKt::SamplePanel$lambda$0$0$0$0;
         `$composer`.updateRememberedValue(var109);
         var109 = var109;
      }

      var `modifier$iv`: Function1 = var109 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas(var106, `modifier$iv`, `$composer`, 6);
      var var101: androidx.compose.ui.Alignment.Horizontal = Alignment.Companion.getCenterHorizontally();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var105: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivxx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), var101, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$ivxx`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var105);
      var `factory$iv$iv$ivxx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivxx`: Int = 896 and `$changed$iv$ivxx` shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(`factory$iv$iv$ivxx`);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$ivxx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivxx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxxxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 384 shr 6;
      var `$this$SamplePanel_u24lambda_u240_u240_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 886471837, "C154@5944L201,160@6162L155:StylesPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         "OCTOCLIENT",
         null,
         ColorKt.Color(look.getText()),
         TextUnitKt.getSp(12),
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
         199686,
         0,
         131026
      );
      TextKt.Text--4IGK_g(
         "120 FPS   |   8 ms",
         null,
         ColorKt.Color(look.getMuted()),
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
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "Applied: " + look.getName() + "  (" + look.getTreatment() + ")",
         null,
         TEXT_DIM,
         TextUnitKt.getSp(9),
         null,
         null,
         null,
         0L,
         null,
         null,
         0L,
         TextOverflow.Companion.getEllipsis-gIe3tQ8(),
         false,
         1,
         0,
         null,
         null,
         `$composer`,
         3456,
         3120,
         120818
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

   var var108: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var108 != null) {
      var108.updateScope(StylesPageKt::SamplePanel$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 642675115, startOffset = 6638, endOffset = 8062)
private fun StyleCard(look: StyleLook, applied: Boolean, onPick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(642675115);
   ComposerKt.sourceInformation(`$composer`, "C(StyleCard)N(look,applied,onPick)191@7093L34,180@6713L1347:StylesPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(look)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(applied)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onPick)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(642675115, `$dirty`, -1, "dev.octoclient.integration.oneconfig.StyleCard (StylesPage.kt:179)");
      }

      var var107: Modifier = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)104)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)12)) as Shape
            ),
            CARD_BG,
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)1),
         if (applied) Color.copy-wmQWz5c$default(ACCENT, 0.75F, 0.0F, 0.0F, 0.0F, 14, null) else CARD_BORDER,
         RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)12)) as Shape
      );
      var var113: java.lang.String = look.getName();
      ComposerKt.sourceInformationMarkerStart(`$composer`, -864490515, "CC(remember):StylesPage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = (`$dirty` and 896) == 256;
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var116: Any;
      if (!`horizontalAlignment$iv` && `$changed$iv` != Composer.Companion.getEmpty()) {
         var116 = `$changed$iv`;
      } else {
         var var77: PointerInputEventHandler = new PointerInputEventHandler(onPick) {
            {
               this.$onPick = `$onPick`;
            }

            public final Object invoke(PointerInputScope $this$invoke, Continuation<? super Unit> $completion) {
               var var10000: Any = TapGestureDetectorKt.detectTapGestures$default(
                  `$this$invoke`, null, null, null, <unrepresentable>::invoke$lambda$0, `$completion`, 7, null
               );
               return if (var10000 === IntrinsicsKt.getCOROUTINE_SUSPENDED()) var10000 else Unit.INSTANCE;
            }

            private static final Unit invoke$lambda$0(Function0 $onPick, Offset it) {
               `$onPick`.invoke();
               return Unit.INSTANCE;
            }
         };
         `$composer`.updateRememberedValue(var77);
         var116 = var77;
      }

      var var82: PointerInputEventHandler = var116 as PointerInputEventHandler;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var84: Modifier = PaddingKt.padding-3ABfNKs(SuspendingPointerInputFilterKt.pointerInput(var107, var113, var82), Dp.constructor-impl((float)7));
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var93: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var84);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var93, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$StyleCard_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -85037413, "C194@7171L369,203@7549L29,204@7587L225,212@7821L233:StylesPage.kt#n5hsct");
      var var94: Modifier = SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)50));
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      var `$changed$iv$ivx`: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var94);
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
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 6 shr 6;
      var `$this$StyleCard_u24lambda_u241_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 425664198, "C195@7259L271,195@7228L302:StylesPage.kt#n5hsct");
      var107 = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2091942046, "CC(remember):StylesPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = (`$dirty` and 14) == 4;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var113 = (java.lang.String)`it$ivx`;
      } else {
         var var114: Function1 = StylesPageKt::StyleCard$lambda$1$0$0$0;
         `$composer`.updateRememberedValue(var114);
         var113 = var114;
      }

      var var70: Function1 = var113 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas(var107, var70, `$composer`, 6);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)5)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         look.getName(),
         null,
         Color.Companion.getWhite-0d7_KjU(),
         TextUnitKt.getSp(10),
         null,
         FontWeight.Companion.getSemiBold(),
         null,
         0L,
         null,
         null,
         0L,
         TextOverflow.Companion.getEllipsis-gIe3tQ8(),
         false,
         1,
         0,
         null,
         null,
         `$composer`,
         200064,
         3120,
         120786
      );
      TextKt.Text--4IGK_g(
         if (applied) "Applied" else look.getTreatment(),
         null,
         if (applied) ACCENT else TEXT_DIM,
         TextUnitKt.getSp(9),
         null,
         null,
         null,
         0L,
         null,
         null,
         0L,
         TextOverflow.Companion.getEllipsis-gIe3tQ8(),
         false,
         1,
         0,
         null,
         null,
         `$composer`,
         3072,
         3120,
         120818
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

   var var112: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var112 != null) {
      var112.updateScope(StylesPageKt::StyleCard$lambda$2);
   }
}

private fun DrawScope.drawSheet(look: StyleLook, width: Float, height: Float) {
   var background: Long = ColorKt.Color(look.getBackground());
   var border: Long = ColorKt.Color(look.getBorder());
   var left: Float = (java.lang.Float.intBitsToFloat((int)(`$this$drawSheet`.getSize-NH-jbRc() shr 32)) - width) / 2.0F;
   var var27: Float = (java.lang.Float.intBitsToFloat((int)(`$this$drawSheet`.getSize-NH-jbRc() and 4294967295L)) - height) / 2.0F;
   var var28: Long = CornerRadius.constructor-impl(
      (long)java.lang.Float.floatToRawIntBits(height * 0.28F) shl 32 or (long)java.lang.Float.floatToRawIntBits(height * 0.28F) and 4294967295L
   );
   var var30: Float = left + java.lang.Float.intBitsToFloat((int)(var28 shr 32));
   var var10000: Long;
   switch (StylesPageKt.WhenMappings.$EnumSwitchMapping$0[look.getSurface().ordinal()]) {
      case 1:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$drawSheet`,
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.16F, 0.0F, 0.0F, 0.0F, 14, null),
            Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(left) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27) and 4294967295L),
            Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(width) shl 32 or (long)java.lang.Float.floatToRawIntBits(height) and 4294967295L),
            var28,
            null,
            0.0F,
            null,
            0,
            240,
            null
         );
         var10000 = Color.copy-wmQWz5c$default(background, 0.62F, 0.0F, 0.0F, 0.0F, 14, null);
         break;
      case 2:
         var10000 = Color.copy-wmQWz5c$default(background, 0.28F, 0.0F, 0.0F, 0.0F, 14, null);
         break;
      case 3:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$drawSheet`,
            Color.copy-wmQWz5c$default(ColorKt.Color(4278914322L), 0.45F, 0.0F, 0.0F, 0.0F, 14, null),
            Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(left) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27) and 4294967295L),
            Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(width) shl 32 or (long)java.lang.Float.floatToRawIntBits(height) and 4294967295L),
            var28,
            null,
            0.0F,
            null,
            0,
            240,
            null
         );
         var10000 = Color.copy-wmQWz5c$default(background, 0.55F, 0.0F, 0.0F, 0.0F, 14, null);
         break;
      case 4:
         var10000 = background;
         break;
      default:
         throw new NoWhenBranchMatchedException();
   }

   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$drawSheet`,
      var10000,
      Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(left) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27) and 4294967295L),
      Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(width) shl 32 or (long)java.lang.Float.floatToRawIntBits(height) and 4294967295L),
      var28,
      null,
      0.0F,
      null,
      0,
      240,
      null
   );
   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$drawSheet`,
      Color.copy-wmQWz5c$default(border, 0.85F, 0.0F, 0.0F, 0.0F, 14, null),
      Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(left) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27) and 4294967295L),
      Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(width) shl 32 or (long)java.lang.Float.floatToRawIntBits(height) and 4294967295L),
      var28,
      (new Stroke(1.0F, 0.0F, 0, 0, null, 30, null)) as DrawStyle,
      0.0F,
      null,
      0,
      224,
      null
   );
   DrawScope.drawLine-NGM6Ib0$default(
      `$this$drawSheet`,
      Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.2F, 0.0F, 0.0F, 0.0F, 14, null),
      Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(var30) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 + 1.0F) and 4294967295L),
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(left + width - java.lang.Float.intBitsToFloat((int)(var28 shr 32))) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            var27 + 1.0F
         ) and 4294967295L
      ),
      1.0F,
      0,
      null,
      0.0F,
      null,
      0,
      496,
      null
   );
}

private fun appliedStyleName(): String {
   var global: java.lang.String = ClientSettings.appliedModuleStyle();
   var var10000: java.lang.String;
   if (global != null && !(global == "Default")) {
      var10000 = global;
   } else {
      var10000 = ClientSettings.moduleStyle();
   }

   return var10000;
}

private fun styleLooks(): List<StyleLook> {
   var var10000: java.util.List = ClientSettings.CARD_STYLES;
   var `$this$map$iv`: java.lang.Iterable = var10000;
   var `destination$iv$iv`: java.util.Collection = new ArrayList(CollectionsKt.collectionSizeOrDefault(var10000, 10));

   for (Object item$iv$iv : $this$map$iv) {
      var style: java.lang.String = `item$iv$iv` as java.lang.String;
      var palette: IntArray = PolyTheme.colors(`item$iv$iv` as java.lang.String);
      var var13: PolyTheme.Surface;
      if (PolyTheme.isThemeStyle(style)) {
         var13 = PolyTheme.surface(style);
      } else {
         var13 = clientSurface(style);
      }

      var var14: StyleLook;
      if (palette != null && palette.length >= 4) {
         var var10003: Int = palette[0];
         var var10004: Int = palette[1];
         var var10005: Int = palette[2];
         var var10006: Int = palette[3];
         var14 = new StyleLook(style, var10003, var10004, var10005, var10006, var13, treatmentOf(var13));
      } else {
         var14 = fallbackLook(style, var13);
      }

      `destination$iv$iv`.add(var14);
   }

   return `destination$iv$iv` as java.util.List<StyleLook>;
}

private fun clientSurface(style: String): Surface {
   switch (style.hashCode()) {
      case 65193517:
         if (style.equals("Clear")) {
            return PolyTheme.Surface.CLEAR;
         }
         break;
      case 80066187:
         if (style.equals("Solid")) {
            return PolyTheme.Surface.PLATE;
         }
         break;
      case 85305397:
         if (style.equals("Dark Frosted Glass")) {
            return PolyTheme.Surface.FROSTED;
         }
      default:
   }

   return PolyTheme.Surface.SMOKED;
}

private fun treatmentOf(surface: Surface): String {
   var var10000: java.lang.String;
   switch (StylesPageKt.WhenMappings.$EnumSwitchMapping$0[surface.ordinal()]) {
      case 1:
         var10000 = "frosted";
         break;
      case 2:
         var10000 = "clear glass";
         break;
      case 3:
         var10000 = "smoked glass";
         break;
      case 4:
         var10000 = "flat plate";
         break;
      default:
         throw new NoWhenBranchMatchedException();
   }

   return var10000;
}

private fun fallbackLook(style: String, surface: Surface): StyleLook {
   var var10000: Pair;
   label21: {
      switch (style.hashCode()) {
         case 65193517:
            if (style.equals("Clear")) {
               var10000 = TuplesKt.to(337256488, 1509949439);
               break label21;
            }
            break;
         case 80066187:
            if (style.equals("Solid")) {
               var10000 = TuplesKt.to(-300871146, 687865855);
               break label21;
            }
            break;
         case 85305397:
            if (style.equals("Dark Frosted Glass")) {
               var10000 = TuplesKt.to(-300673251, 788529151);
               break label21;
            }
         default:
      }

      var10000 = TuplesKt.to(1495477554, 1086638804);
   }

   return new StyleLook(
      style,
      (var10000.component1() as java.lang.Number).intValue(),
      (var10000.component2() as java.lang.Number).intValue(),
      -1512206,
      -5787970,
      surface,
      treatmentOf(surface)
   );
}

public fun stylesPage(): OneConfigPage {
   return new StylesOneConfigPage();
}

fun `StylesGallery$lambda$2`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `StylesGallery$lambda$3`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `StylesGallery$lambda$6$0$0`(
   `$looks`: java.util.List, `$applied`: java.lang.String, `$version$delegate`: MutableIntState, `$this$LazyVerticalGrid`: LazyGridScope
): Unit {
   var `contentType$iv`: Function1 = StylesPageKt$StylesGallery$lambda$6$0$0$$inlined$items$default$1.INSTANCE;
   `$this$LazyVerticalGrid`.items(
      `$looks`.size(),
      null,
      null,
      new StylesPageKt$StylesGallery$lambda$6$0$0$$inlined$items$default$4(`contentType$iv`, `$looks`),
      ComposableLambdaKt.composableLambdaInstance(
         -1117249557, true, new StylesPageKt$StylesGallery$lambda$6$0$0$$inlined$items$default$5(`$looks`, `$applied`, `$version$delegate`)
      ) as Function4
   );
   return Unit.INSTANCE;
}

fun `StylesGallery$lambda$7`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   StylesGallery(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SamplePanel$lambda$0$0$0$0`(`$look`: StyleLook, `$this$Canvas`: DrawScope): Unit {
   DrawScope.drawRect-AsUm42w$default(
      `$this$Canvas`,
      Companion.verticalGradient-8A-3gB4$default(
         Brush.Companion, CollectionsKt.listOf(new Color[]{Color.box-impl(SAMPLE_SCENE_TOP), Color.box-impl(SAMPLE_SCENE_BOTTOM)}), 0.0F, 0.0F, 0, 14, null
      ),
      0L,
      `$this$Canvas`.getSize-NH-jbRc(),
      0.0F,
      null,
      null,
      0,
      122,
      null
   );
   drawSheet(
      `$this$Canvas`,
      `$look`,
      java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) * 0.86F,
      java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) * 0.62F
   );
   return Unit.INSTANCE;
}

fun `SamplePanel$lambda$1`(`$look`: StyleLook, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SamplePanel(`$look`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `StyleCard$lambda$1$0$0$0`(`$look`: StyleLook, `$this$Canvas`: DrawScope): Unit {
   DrawScope.drawRect-AsUm42w$default(
      `$this$Canvas`,
      Companion.verticalGradient-8A-3gB4$default(
         Brush.Companion, CollectionsKt.listOf(new Color[]{Color.box-impl(SAMPLE_SCENE_TOP), Color.box-impl(SAMPLE_SCENE_BOTTOM)}), 0.0F, 0.0F, 0, 14, null
      ),
      0L,
      `$this$Canvas`.getSize-NH-jbRc(),
      0.0F,
      null,
      null,
      0,
      122,
      null
   );
   drawSheet(
      `$this$Canvas`,
      `$look`,
      java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) * 0.9F,
      java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) * 0.56F
   );
   return Unit.INSTANCE;
}

fun `StyleCard$lambda$2`(`$look`: StyleLook, `$applied`: Boolean, `$onPick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   StyleCard(`$look`, `$applied`, `$onPick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

@JvmSynthetic
fun `access$StyleCard`(look: StyleLook, applied: Boolean, onPick: Function0, `$composer`: Composer, `$changed`: Int) {
   StyleCard(look, applied, onPick, `$composer`, `$changed`);
}

@JvmSynthetic
fun `access$StylesGallery$lambda$2`(`$version$delegate`: MutableIntState): Int {
   return StylesGallery$lambda$2(`$version$delegate`);
}

@JvmSynthetic
fun `access$StylesGallery$lambda$3`(`$version$delegate`: MutableIntState, var1: Int) {
   StylesGallery$lambda$3(`$version$delegate`, var1);
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[PolyTheme.Surface.values().length];

      try {
         var0[PolyTheme.Surface.FROSTED.ordinal()] = 1;
      } catch (NoSuchFieldError var5) {
      }

      try {
         var0[PolyTheme.Surface.CLEAR.ordinal()] = 2;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[PolyTheme.Surface.SMOKED.ordinal()] = 3;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[PolyTheme.Surface.PLATE.ordinal()] = 4;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$0 = var0;
   }
}
