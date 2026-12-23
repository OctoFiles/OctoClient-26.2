package dev.octoclient.integration.oneconfig

import androidx.compose.animation.core.AnimateAsStateKt
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationSpecKt
import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.BorderKt
import androidx.compose.foundation.ClickableKt
import androidx.compose.foundation.HoverableKt
import androidx.compose.foundation.Indication
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollKt
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.interaction.HoverInteractionKt
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.InteractionSourceKt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxKt
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInstance
import androidx.compose.foundation.layout.BoxWithConstraintsKt
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.ColumnKt
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ColumnScopeInstance
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowKt
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.RowScopeInstance
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.Horizontal
import androidx.compose.foundation.layout.Arrangement.HorizontalOrVertical
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridDslKt
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridStateKt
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
import androidx.compose.runtime.DisposableEffectResult
import androidx.compose.runtime.DisposableEffectScope
import androidx.compose.runtime.EffectsKt
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.RecomposeScopeImplKt
import androidx.compose.runtime.ScopeUpdateScope
import androidx.compose.runtime.SnapshotIntStateKt
import androidx.compose.runtime.SnapshotStateKt
import androidx.compose.runtime.State
import androidx.compose.runtime.Updater
import androidx.compose.runtime.internal.ComposableLambdaKt
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposedModifierKt
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment.Vertical
import androidx.compose.ui.draw.ClipKt
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LayoutCoordinatesKt
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.OnGloballyPositionedModifierKt
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import dev.octoclient.menu.ModuleSettingsMenuKt
import dev.octoclient.menu.OctoMenuState
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.secret.SecretTabUnlock
import java.util.ArrayList
import java.util.Locale
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.IntrinsicsKt
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import kotlin.jvm.functions.Function2
import kotlin.jvm.functions.Function3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelayKt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import org.polyfrost.oneconfig.api.ui.v1.components.SearchFieldKt
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1252438592, startOffset = 5368, endOffset = 12708)
public fun ModulesGrid(preset: List<Module>?) {
   `$composer` = `$composer`.startRestartGroup(1252438592);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(ModulesGrid)N(preset)138@5431L35,138@5420L46,140@5586L52,140@5563L75,143@5659L54,144@5731L51,146@5886L33,148@5942L29,149@5990L82,154@6286L6420:ModulesPage.kt#n5hsct"
   );
   var `$dirty`: Int = `$changed`;
   if ((var3 and 1) != 0) {
      `$dirty` = `$changed` or 6;
   } else if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(preset) else `$composer`.changedInstance(preset))) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if ((var3 and 1) != 0) {
         preset = null;
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1252438592, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ModulesGrid (ModulesPage.kt:137)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002646083, "CC(remember):ModulesPage.kt#9igjgp");
      var modules: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (modules === Composer.Companion.getEmpty()) {
         var var131: Any = ModulesPageKt::ModulesGrid$lambda$0$0;
         `$composer`.updateRememberedValue(var131);
         var10000 = var131;
      } else {
         var10000 = modules;
      }

      var `category$delegate`: Function0 = var10000 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.SideEffect(`category$delegate`, `$composer`, 6);
      var10000 = Unit.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002651060, "CC(remember):ModulesPage.kt#9igjgp");
      modules = `$composer`.rememberedValue();
      var var10001: Any;
      if (modules === Composer.Companion.getEmpty()) {
         var var107: Function1 = ModulesPageKt::ModulesGrid$lambda$1$0;
         `$composer`.updateRememberedValue(var107);
         var10001 = var107;
      } else {
         var10001 = modules;
      }

      var var109: Function1 = var10001 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.DisposableEffect(var10000, var109, `$composer`, 54);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002653398, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var var141: Any = SnapshotStateKt.mutableStateOf$default(ModulesMenuState.INSTANCE.getCategory(), null, 2, null);
         `$composer`.updateRememberedValue(var141);
         var10000 = var141;
      } else {
         var10000 = `it$ivx`;
      }

      var `query$delegate`: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var110: MutableState = `query$delegate`;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002655699, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxx` === Composer.Companion.getEmpty()) {
         var var149: Any = SnapshotStateKt.mutableStateOf$default(ModulesMenuState.INSTANCE.getQuery(), null, 2, null);
         `$composer`.updateRememberedValue(var149);
         var10000 = var149;
      } else {
         var10000 = `it$ivxx`;
      }

      var var114: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002660641, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxx` === Composer.Companion.getEmpty()) {
         var var154: Any = SnapshotIntStateKt.mutableIntStateOf(0);
         `$composer`.updateRememberedValue(var154);
         var10000 = var154;
      } else {
         var10000 = `it$ivxxx`;
      }

      var var118: MutableIntState = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002662429, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivxxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxxx` === Composer.Companion.getEmpty()) {
         var var156: Any = menuCategories();
         `$composer`.updateRememberedValue(var156);
         var10000 = var156;
      } else {
         var10000 = `it$ivxxxx`;
      }

      modules = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var129: Int = ModulesGrid$lambda$9(var118);
      `it$ivxx` = ModulesGrid$lambda$3(`query$delegate`);
      `it$ivxxx` = ModulesGrid$lambda$6(var114);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1002664018, "CC(remember):ModulesPage.kt#9igjgp");
      var var157: Boolean = `$composer`.changed(var129) or `$composer`.changed((`it$ivxx` as java.lang.Enum).ordinal()) or `$composer`.changed(`it$ivxxx`) or (
         (`$dirty` and 14) == 4 || (`$dirty` and 8) != 0 && `$composer`.changed(preset)
      );
      var `it$ivxxxxx`: Any = `$composer`.rememberedValue();
      if (!var157 && `it$ivxxxxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxxxxx`;
      } else {
         var `$composer$iv$iv`: Any = modulesFor(ModulesGrid$lambda$3(`query$delegate`), ModulesGrid$lambda$6(var114), preset);
         `$composer`.updateRememberedValue(`$composer$iv$iv`);
         var10000 = `$composer$iv$iv`;
      }

      `it$ivxxxx` = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `it$ivx` = OctoMenuState.INSTANCE.getSettingsModule();
      `it$ivxx` = PaddingKt.padding-VpY3zN4(
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)14), Dp.constructor-impl((float)10)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      `it$ivxxxxx` = ColumnKt.columnMeasurePolicy(Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3);
      var `$changed$iv$iv`: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, (Modifier)`it$ivxx`);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `it$ivxxxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$ModulesGrid_u24lambda_u2413`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      `$composer`.startReplaceGroup(-2087594974);
      ComposerKt.sourceInformation(
         `$composer`, "C155@6373L880,177@7262L30,192@7950L86,190@7882L262,199@8153L30,214@8775L30,215@8814L163,221@8986L30:ModulesPage.kt#n5hsct"
      );
      var `modifier$iv`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `propagateMinConstraints$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `propagateMinConstraints$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 390 shl 3;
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
      var `$changedxx`: Int = 6 or 112 and 390 shr 6;
      var `$this$ModulesGrid_u24lambda_u2413_u244`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -362636097, "C160@6578L21,159@6509L518:ModulesPage.kt#n5hsct");
      var `$this$forEach$iv`: Modifier = ScrollKt.horizontalScroll$default(
         RowScope.weight$default(`$this$ModulesGrid_u24lambda_u2413_u244`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
         ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
         false,
         null,
         false,
         14,
         null
      );
      var var243: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)8)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(var243, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var var77: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `$this$forEach$iv`);
      var `value$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivxx`: Int = 896 and var77 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(`value$iv`);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$ivxx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivxx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$ModulesGrid_u24lambda_u2413_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 364398729, "C163@6744L75,163@6701L118:ModulesPage.kt#n5hsct");
      var10000 = "Modules";
      var var294: Boolean = `it$ivx` == null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 427397933, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivxxxxxx`: Any = `$composer`.rememberedValue();
      var var10002: Any;
      if (`it$ivxxxxxx` === Composer.Companion.getEmpty()) {
         var var103: Function0 = ModulesPageKt::ModulesGrid$lambda$13$0$0$0$0;
         var10000 = "Modules";
         `$composer`.updateRememberedValue(var103);
         var10002 = var103;
      } else {
         var10002 = `it$ivxxxxxx`;
      }

      var var104: Function0 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      OctoWidgetsKt.OctoPillTab((java.lang.String)var10000, var294, var104, `$composer`, 390);
      if (`it$ivx` != null) {
         `$composer`.startReplaceGroup(364551527);
         ComposerKt.sourceInformation(`$composer`, "167@6912L83,167@6882L113");
         var10000 = `it$ivx`;
         var var295: Boolean = true;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 427403317, "CC(remember):ModulesPage.kt#9igjgp");
         `it$ivxxxxxx` = `$composer`.rememberedValue();
         if (`it$ivxxxxxx` === Composer.Companion.getEmpty()) {
            var var273: Function0 = ModulesPageKt::ModulesGrid$lambda$13$0$0$1$0;
            var10000 = `it$ivx`;
            var295 = true;
            `$composer`.updateRememberedValue(var273);
            var10002 = var273;
         } else {
            var10002 = `it$ivxxxxxx`;
         }

         var104 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         OctoWidgetsKt.OctoPillTab((java.lang.String)var10000, var295, var104, `$composer`, 432);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(364698560);
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      if (`it$ivx` != null) {
         `$composer`.startReplaceGroup(-362018175);
         ComposerKt.sourceInformation(`$composer`, "174@7190L39,174@7170L59");
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1397150163, "CC(remember):ModulesPage.kt#9igjgp");
         var `it$ivxxxxxxx`: Any = `$composer`.rememberedValue();
         if (`it$ivxxxxxxx` === Composer.Companion.getEmpty()) {
            `measurePolicy$ivx` = ModulesPageKt::ModulesGrid$lambda$13$0$1$0;
            `$composer`.updateRememberedValue(`measurePolicy$ivx`);
            var10000 = `measurePolicy$ivx`;
         } else {
            var10000 = `it$ivxxxxxxx`;
         }

         var var239: Function0 = var10000 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         CloseSettingsButton(var239, `$composer`, 6);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-361930724);
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)12)), `$composer`, 6);
      if (`it$ivx` != null) {
         `$composer`.startReplaceGroup(-2086829740);
         ComposerKt.sourceInformation(`$composer`, "179@7339L498");
         `modifier$iv` = ColumnScope.weight$default(
            `$this$ModulesGrid_u24lambda_u2413`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
         `$changed$iv$ivx` = 112 and 0 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
         `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
         `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
         `$changed$iv$iv$ivx` = 896 and `$changed$iv$ivx` shl 6;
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

         `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         `$changed$ivx` = 14 and `$changed$iv$iv$ivx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         `$changedxx` = 6 or 112 and 0 shr 6;
         var var235: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1029132953, "C:ModulesPage.kt#n5hsct");
         var10000 = OctoMenuState.INSTANCE.getSettingsModuleRef();
         if (var10000 == null) {
            var var249: java.util.Iterator = (`it$ivxxxx` as java.lang.Iterable).iterator();

            while (true) {
               if (!var249.hasNext()) {
                  var10000 = null;
                  break;
               }

               var var251: Any = var249.next();
               if ((var251 as Module).getName() == `it$ivx`) {
                  var10000 = var251;
                  break;
               }
            }

            var10000 = var10000 as Module;
         }

         if (var10000 != null) {
            `$composer`.startReplaceGroup(-1028988804);
            ComposerKt.sourceInformation(`$composer`, "");
            `$composer`.startMovableGroup(1352280798, ((Module)var10000).getName());
            ComposerKt.sourceInformation(`$composer`, "185@7771L32");
            ModuleSettingsMenuKt.MenuModuleSettings-rAjV9yQ((Module)var10000, Dp.constructor-impl((float)0), `$composer`, 48, 0);
            `$composer`.endMovableGroup();
            `$composer`.endReplaceGroup();
         } else {
            `$composer`.startReplaceGroup(-1028899431);
            `$composer`.endReplaceGroup();
         }

         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-2086303112);
         `$composer`.endReplaceGroup();
         var10000 = ModulesGrid$lambda$6(var114);
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1729865536, "CC(remember):ModulesPage.kt#9igjgp");
         var `it$ivxxxxxxx`: Any = `$composer`.rememberedValue();
         if (`it$ivxxxxxxx` === Composer.Companion.getEmpty()) {
            var10001 = ModulesPageKt::ModulesGrid$lambda$13$2$0;
            `$composer`.updateRememberedValue(var10001);
            var10001 = var10001;
         } else {
            var10001 = `it$ivxxxxxxx`;
         }

         var var162: Function1 = var10001 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         SearchFieldKt.SearchField(
            (java.lang.String)var10000,
            var162,
            SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
            "Search modules…",
            null,
            false,
            null,
            false,
            null,
            null,
            null,
            false,
            `$composer`,
            3504,
            0,
            4080
         );
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
         if (preset == null) {
            `$composer`.startReplaceGroup(-2085867004);
            ComposerKt.sourceInformation(`$composer`, "203@8385L21,202@8312L444");
            `modifier$iv` = ScrollKt.horizontalScroll$default(
               SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
               ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
               false,
               null,
               false,
               14,
               null
            );
            var var185: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)8)) as Horizontal;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
            );
            `measurePolicy$ivx` = RowKt.rowMeasurePolicy(var185, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
            `$changed$iv$ivx` = 112 and 48 shl 3;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
            );
            `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
            `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
            `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
            `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
            `$changed$iv$iv$ivx` = 896 and `$changed$iv$ivx` shl 6;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp"
            );
            if (`$composer`.getApplier() !is Applier) {
               ComposablesKt.invalidApplier();
            }

            `$composer`.startReusableNode();
            if (`$composer`.getInserting()) {
               `$composer`.createNode(`factory$iv$iv$ivx`);
            } else {
               `$composer`.useNode();
            }

            `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
            Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
            `$changed$ivx` = 14 and `$changed$iv$iv$ivx` shr 6;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
            `$changedxx` = 6 or 112 and 48 shr 6;
            var `$composerx`: Composer = `$composer`;
            `$this$ModulesGrid_u24lambda_u2413_u244` = RowScopeInstance.INSTANCE as RowScope;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 411763077, "C:ModulesPage.kt#n5hsct");
            `$composer`.startReplaceGroup(-1926379629);
            ComposerKt.sourceInformation(`$composer`, "*207@8602L122,207@8558L166");

            for (Object element$iv : var240) {
               var var253: ModuleCategory = var250 as ModuleCategory;
               var10000 = (var250 as ModuleCategory).title;
               var var298: Boolean = var253 === ModulesGrid$lambda$3(var110);
               ComposerKt.sourceInformationMarkerStart(`$composerx`, 1870399237, "CC(remember):ModulesPage.kt#9igjgp");
               var `invalid$ivx`: Boolean = `$composerx`.changed(var253.ordinal());
               var `it$ivx`: Any = `$composerx`.rememberedValue();
               if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
                  var10002 = `it$ivx`;
               } else {
                  var var266: Function0 = ModulesPageKt::ModulesGrid$lambda$13$3$0$0$0;
                  `$composerx`.updateRememberedValue(var266);
                  var10002 = var266;
               }

               var `$composer$iv$iv$iv`: Function0 = var10002 as Function0;
               ComposerKt.sourceInformationMarkerEnd(`$composerx`);
               OctoWidgetsKt.OctoPillTab((java.lang.String)var10000, var298, `$composer$iv$iv$iv`, `$composerx`, 0);
            }

            `$composerx`.endReplaceGroup();
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endNode();
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endReplaceGroup();
         } else {
            `$composer`.startReplaceGroup(-2085417256);
            `$composer`.endReplaceGroup();
         }

         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)14)), `$composer`, 6);
         TextKt.Text--4IGK_g(
            "Modules",
            null,
            OctoStyle.INSTANCE.getTextPrimary-0d7_KjU(),
            TextUnitKt.getSp(18),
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
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
         if (`it$ivxxxx`.isEmpty()) {
            `$composer`.startReplaceGroup(-2085129080);
            ComposerKt.sourceInformation(`$composer`, "223@9062L248");
            `modifier$iv` = ColumnScope.weight$default(
               `$this$ModulesGrid_u24lambda_u2413`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
            );
            var var188: Alignment = Alignment.Companion.getCenter();
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
            );
            `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var188, false);
            `$changed$iv$ivx` = 112 and 48 shl 3;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
            );
            `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
            `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
            `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
            `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
            `$changed$iv$iv$ivx` = 896 and `$changed$iv$ivx` shl 6;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp"
            );
            if (`$composer`.getApplier() !is Applier) {
               ComposablesKt.invalidApplier();
            }

            `$composer`.startReusableNode();
            if (`$composer`.getInserting()) {
               `$composer`.createNode(`factory$iv$iv$ivx`);
            } else {
               `$composer`.useNode();
            }

            `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
            Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
            `$changed$ivx` = 14 and `$changed$iv$iv$ivx` shr 6;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
            `$changedxx` = 6 or 112 and 48 shr 6;
            var var234: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
            ComposerKt.sourceInformationMarkerStart(`$composer`, -842027520, "C227@9214L82:ModulesPage.kt#n5hsct");
            TextKt.Text--4IGK_g(
               "No modules match",
               null,
               OctoStyle.INSTANCE.getTextSecondary-0d7_KjU(),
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
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endNode();
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endReplaceGroup();
         } else {
            `$composer`.startReplaceGroup(-2084757142);
            ComposerKt.sourceInformation(`$composer`, "230@9395L3295,230@9340L3350");
            BoxWithConstraintsKt.BoxWithConstraints(
               ColumnScope.weight$default(
                  `$this$ModulesGrid_u24lambda_u2413`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
               ),
               null,
               false,
               ComposableLambdaKt.rememberComposableLambda(-719050792, true, ModulesPageKt::ModulesGrid$lambda$13$5, `$composer`, 54) as Function3,
               `$composer`,
               3072,
               6
            );
            `$composer`.endReplaceGroup();
         }

         `$composer`.endReplaceGroup();
      }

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

   var var111: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var111 != null) {
      var111.updateScope(ModulesPageKt::ModulesGrid$lambda$14);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1066341138, startOffset = 13020, endOffset = 16952)
private fun ModuleCard(module: Module, version: Int, expanded: Boolean, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(-1066341138);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(ModuleCard)N(module,version,expanded,onChanged)306@13251L39,307@13322L25,309@13437L140,324@14143L178,330@14588L75,315@13583L3367:ModulesPage.kt#n5hsct"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if ((var6 and 4) != 0) {
      `$dirty` |= 384;
   } else if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(expanded)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 2048 else 1024;
   }

   if (`$composer`.shouldExecute((`$dirty` and 1171) != 1170, `$dirty` and 1)) {
      if ((var6 and 4) != 0) {
         expanded = false;
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1066341138, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ModuleCard (ModulesPage.kt:302)");
      }

      var enabled: Boolean = module.isEnabled();
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1743357557, "CC(remember):ModulesPage.kt#9igjgp");
      var `horizontalAlignment$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`horizontalAlignment$iv` === Composer.Companion.getEmpty()) {
         var var121: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var121);
         var10000 = var121;
      } else {
         var10000 = `horizontalAlignment$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var103: State = HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6);
      var10000 = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU(
            SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)92)),
            ColorKt.lerp-jxsXWHM(
               OctoStyle.INSTANCE.getCard-0d7_KjU(),
               OctoStyle.INSTANCE.getCardHover-0d7_KjU(),
               ModuleCard$lambda$2(
                  AnimateAsStateKt.animateFloatAsState(
                     if (ModuleCard$lambda$1(var103)) 1.0F else 0.0F,
                     AnimationSpecKt.tween$default(120, 0, null, 6, null) as AnimationSpec,
                     0.0F,
                     "cardHover",
                     null,
                     `$composer`,
                     3120,
                     20
                  )
               )
            ),
            OctoStyle.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)1),
         OctoStyle.INSTANCE.getRim-0d7_KjU(),
         OctoStyle.INSTANCE.getCardShape() as Shape
      );
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1743386240, "CC(remember):ModulesPage.kt#9igjgp");
      var var116: Boolean = `$composer`.changedInstance(module);
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var186: Any;
      if (!var116 && `it$ivx` != Composer.Companion.getEmpty()) {
         var186 = `it$ivx`;
      } else {
         var186 = ModulesPageKt::ModuleCard$lambda$3$0;
         `$composer`.updateRememberedValue(var186);
         var186 = var186;
      }

      var var106: Function1 = var186 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = OnGloballyPositionedModifierKt.onGloballyPositioned((Modifier)var10000, var106);
      var186 = `hovered$delegate`;
      var var10002: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1743400377, "CC(remember):ModulesPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changedInstance(module) or (`$dirty` and 7168) == 2048;
      `it$ivx` = `$composer`.rememberedValue();
      var var10006: Any;
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var101: Function0 = ModulesPageKt::ModuleCard$lambda$4$0;
         var186 = `hovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var101);
         var10006 = var101;
      }

      var var107: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var110: Modifier = PaddingKt.padding-VpY3zN4(
         ClickableKt.clickable-O2vRcR0$default(
            (Modifier)var10000, (MutableInteractionSource)var186, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var107, 28, null
         ),
         Dp.constructor-impl((float)14),
         Dp.constructor-impl((float)10)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var128: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var110);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var128, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$ModuleCard_u24lambda_u245`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, -773439123, "C337@14844L76,337@14814L106,340@14929L651,355@15589L29,357@15723L280,366@16012L27,367@16048L896:ModulesPage.kt#n5hsct"
      );
      var10000 = module.getName();
      ComposerKt.sourceInformationMarkerStart(`$composer`, -856234736, "CC(remember):ModulesPage.kt#9igjgp");
      var `invalid$ivxx`: Boolean = `$composer`.changedInstance(module);
      var `$changed$ivx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivxx` && `$changed$ivx` != Composer.Companion.getEmpty()) {
         var186 = `$changed$ivx`;
      } else {
         var186 = ModulesPageKt::ModuleCard$lambda$5$0$0;
         `$composer`.updateRememberedValue(var186);
         var186 = var186;
      }

      var `modifier$iv`: Function1 = var186 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.DisposableEffect(var10000, `modifier$iv`, `$composer`, 0);
      var var140: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var var132: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), var132, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var140);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 390 shr 6;
      var `$this$ModuleCard_u24lambda_u245_u242`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1891835925, "C341@15020L313:ModulesPage.kt#n5hsct");
      var10000 = module.getName();
      TextKt.Text--4IGK_g(
         (java.lang.String)var10000,
         RowScope.weight$default(`$this$ModuleCard_u24lambda_u245_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
         OctoStyle.INSTANCE.getTextPrimary-0d7_KjU(),
         TextUnitKt.getSp(14),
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
         199680,
         3120,
         120784
      );
      if (module.isFavorited()) {
         `$composer`.startReplaceGroup(1892271257);
         ComposerKt.sourceInformation(`$composer`, "352@15491L65");
         TextKt.Text--4IGK_g(
            "★",
            null,
            OctoStyle.INSTANCE.getTextPrimary-0d7_KjU(),
            TextUnitKt.getSp(11),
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
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(1892364474);
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      var10000 = module.getDescription();
      TextKt.Text--4IGK_g(
         (java.lang.String)var10000,
         SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         OctoStyle.INSTANCE.getTextSecondary-0d7_KjU(),
         TextUnitKt.getSp(11),
         null,
         null,
         null,
         0L,
         null,
         null,
         TextUnitKt.getSp(15),
         TextOverflow.Companion.getEllipsis-gIe3tQ8(),
         false,
         2,
         0,
         null,
         null,
         `$composer`,
         3120,
         3126,
         119792
      );
      SpacerKt.Spacer(ColumnScope.weight$default(`$this$ModuleCard_u24lambda_u245`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      var var143: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var var133: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      `measurePolicy$ivx` = RowKt.rowMeasurePolicy(Arrangement.INSTANCE.getStart(), var133, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3);
      `$changed$iv$ivx` = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var143);
      `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivx` = 896 and `$changed$iv$ivx` shl 6;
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

      `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      `$changed$ivxx` = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 390 shr 6;
      `$this$ModuleCard_u24lambda_u245_u242` = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, -949074519, "C368@16139L27,374@16443L19,375@16475L28,380@16692L32,376@16516L418:ModulesPage.kt#n5hsct"
      );
      SpacerKt.Spacer(RowScope.weight$default(`$this$ModuleCard_u24lambda_u245_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      if (enabled) {
         `$composer`.startReplaceGroup(-948948877);
         ComposerKt.sourceInformation(`$composer`, "371@16304L67,372@16388L28");
         TextKt.Text--4IGK_g(
            "On",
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
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composer`, 6);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-948810493);
         `$composer`.endReplaceGroup();
      }

      OctoWidgetsKt.OctoSwitch(enabled, `$composer`, 0);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composer`, 6);
      var10000 = if (expanded) "˅" else "›";
      var186 = ClipKt.clip(Modifier.Companion as Modifier, RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)6)) as Shape);
      var var194: Boolean = false;
      var var196: Any = null;
      var10004 = null;
      var10005 = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1216327615, "CC(remember):ModulesPage.kt#9igjgp");
      var `invalid$ivxxx`: Boolean = `$composer`.changedInstance(module);
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivxxx` && `it$ivxxx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivxxx`;
      } else {
         var var93: Function0 = ModulesPageKt::ModuleCard$lambda$5$2$0$0;
         var194 = false;
         var196 = null;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var93);
         var10006 = var93;
      }

      var var162: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      TextKt.Text--4IGK_g(
         (java.lang.String)var10000,
         PaddingKt.padding-VpY3zN4(
            ClickableKt.clickable-oSLSa3U$default(
               (Modifier)var186, var194, (java.lang.String)var196, (Role)var10004, (MutableInteractionSource)var10005, var162, 15, null
            ),
            Dp.constructor-impl((float)4),
            Dp.constructor-impl((float)2)
         ),
         if (!expanded && !ModuleCard$lambda$1(var103)) OctoStyle.INSTANCE.getTextMuted-0d7_KjU() else OctoStyle.INSTANCE.getTextPrimary-0d7_KjU(),
         TextUnitKt.getSp(11),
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
         3072,
         0,
         131056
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
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var185: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var185 != null) {
      var185.updateScope(ModulesPageKt::ModuleCard$lambda$6);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 434783528, startOffset = 17061, endOffset = 17941)
private fun CloseSettingsButton(onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(434783528);
   ComposerKt.sourceInformation(`$composer`, "C(CloseSettingsButton)N(onClick)392@17130L39,393@17201L25,404@17708L13,394@17231L708:ModulesPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(onClick)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(434783528, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CloseSettingsButton (ModulesPage.kt:391)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1215144943, "CC(remember):ModulesPage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var60: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var60);
         var10000 = var60;
      } else {
         var10000 = `$composer$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = HoverableKt.hoverable$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU(
               ClipKt.clip(
                  SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)26)),
                  RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8)) as Shape
               ),
               if (CloseSettingsButton$lambda$1(HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6)))
                  Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.18F, 0.0F, 0.0F, 0.0F, 14, null)
                  else
                  Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.1F, 0.0F, 0.0F, 0.0F, 14, null),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8)) as Shape
            ),
            Dp.constructor-impl((float)1),
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.14F, 0.0F, 0.0F, 0.0F, 14, null),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8)) as Shape
         ),
         `hovered$delegate`,
         false,
         2,
         null
      );
      var var71: MutableInteractionSource = `hovered$delegate`;
      var var72: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1215163413, "CC(remember):ModulesPage.kt#9igjgp");
      var var55: Boolean = (`$dirty` and 14) == 4;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var55 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var40: Function0 = ModulesPageKt::CloseSettingsButton$lambda$2$0;
         var71 = `hovered$delegate`;
         var72 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var40);
         var10006 = var40;
      }

      var var47: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var48: Modifier = ClickableKt.clickable-O2vRcR0$default(
         (Modifier)var10000, var71, (Indication)var72, var10003, (java.lang.String)var10004, (Role)var10005, var47, 28, null
      );
      var var54: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var var63: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var54, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var48);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var63, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$CloseSettingsButton_u24lambda_u243`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -766681217, "C407@17783L150:ModulesPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         "×",
         null,
         Color.Companion.getWhite-0d7_KjU(),
         TextUnitKt.getSp(16),
         null,
         FontWeight.Companion.getMedium(),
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

   var var69: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var69 != null) {
      var69.updateScope(ModulesPageKt::CloseSettingsButton$lambda$4);
   }
}

private fun toggleModuleSettings(module: Module) {
   if (OctoMenuState.INSTANCE.getSettingsModule() == module.getName()) {
      OctoMenuState.closeModuleSettings();
   } else {
      OctoOneConfigUi.openModuleSettings(module.getName());
   }
}

private fun openModuleSettings(module: Module) {
   OctoOneConfigUi.openModuleSettings(module);
}

private fun menuCategories(): List<ModuleCategory> {
   var `$this$filter$iv`: Array<Any> = ModuleCategory.values();
   var `destination$iv$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : $this$filter$iv) {
      var var10000: Boolean;
      switch (ModulesPageKt.WhenMappings.$EnumSwitchMapping$0[((ModuleCategory)element$iv$iv).ordinal()]) {
         case 1:
         case 2:
         case 3:
         case 4:
            var10000 = true;
            break;
         case 5:
            var10000 = SecretTabUnlock.isUnlocked();
            break;
         default:
            var10000 = false;
      }

      if (var10000) {
         `destination$iv$iv`.add(`element$iv$iv`);
      }
   }

   return `destination$iv$iv` as java.util.List<ModuleCategory>;
}

private fun modulesFor(category: ModuleCategory, query: String, preset: List<Module>?): List<Module> {
   var var10000: java.lang.String = StringsKt.trim(query).toString().toLowerCase(Locale.ROOT);
   var needle: java.lang.String = var10000;
   var var23: java.util.List = preset;
   if (preset == null) {
      if (var10000.length() == 0) {
         var23 = ModuleManager.get().getByCategory(category);
      } else {
         var var24: java.util.List = ModuleManager.get().getModules();
         var `$this$filter$iv`: java.lang.Iterable = var24;
         var `destination$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : $this$filter$iv) {
            if ((`element$iv$iv` as Module).getCategory() != ModuleCategory.COSMETICS && (`element$iv$iv` as Module).getCategory() != ModuleCategory.SECRET) {
               `destination$iv$iv`.add(`element$iv$iv`);
            }
         }

         var23 = `destination$iv$iv` as java.util.List;
      }
   }

   var var14: java.lang.Iterable = var23;
   var var17: java.util.Collection = new ArrayList();

   for (Object element$iv$ivx : var14) {
      if (matchesSearch(`element$iv$ivx` as Module, needle)) {
         var17.add(`element$iv$ivx`);
      }
   }

   return CollectionsKt.sortedWith(
      var17 as java.util.List, ComparisonsKt.compareBy(new Function1[]{ModulesPageKt::modulesFor$lambda$2, ModulesPageKt::modulesFor$lambda$3})
   );
}

private fun matchesSearch(module: Module, needle: String): Boolean {
   if (needle.length() == 0) {
      return true;
   } else {
      var var10000: java.lang.String = module.getName();
      var10000 = var10000.toLowerCase(Locale.ROOT);
      if (!StringsKt.contains$default(var10000, needle, false, 2, null)) {
         var10000 = module.getDescription();
         var10000 = var10000.toLowerCase(Locale.ROOT);
         if (!StringsKt.contains$default(var10000, needle, false, 2, null)) {
            return false;
         }
      }

      return true;
   }
}

public fun modulesPageAt(pageId: String): OneConfigPage {
   return new ModulesOneConfigPage(pageId);
}

fun `ModulesGrid$lambda$3`(`$category$delegate`: MutableState<ModuleCategory>): ModuleCategory {
   return (`$category$delegate` as State).getValue() as ModuleCategory;
}

fun `ModulesGrid$lambda$4`(`$category$delegate`: MutableState<ModuleCategory>, var1: ModuleCategory) {
   `$category$delegate`.setValue(var1);
}

fun `ModulesGrid$lambda$6`(`$query$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$query$delegate` as State).getValue() as java.lang.String;
}

fun `ModulesGrid$lambda$7`(`$query$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$query$delegate`.setValue(var1);
}

fun `ModulesGrid$lambda$9`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `ModulesGrid$lambda$10`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `ModuleCard$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `ModuleCard$lambda$2`(`$hover$delegate`: State<java.lang.Float>): Float {
   return (`$hover$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `CloseSettingsButton$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `ModulesGrid$lambda$0$0`(): Unit {
   ModulesMenuState.INSTANCE.setVisible(true);
   return Unit.INSTANCE;
}

fun DisposableEffectScope.`ModulesGrid$lambda$1$0`(): DisposableEffectResult {
   return new ModulesPageKt$ModulesGrid$lambda$1$0$$inlined$onDispose$1();
}

fun `ModulesGrid$lambda$13$0$0$0$0`(): Unit {
   OctoMenuState.closeModuleSettings();
   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$0$0$1$0`(): Unit {
   OctoMenuState.closeModuleSettings();
   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$0$1$0`(): Unit {
   OctoMenuState.closeModuleSettings();
   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$2$0`(`$query$delegate`: MutableState, it: java.lang.String): Unit {
   ModulesGrid$lambda$7(`$query$delegate`, it);
   ModulesMenuState.INSTANCE.setQuery(it);
   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$3$0$0$0`(`$entry`: ModuleCategory, `$category$delegate`: MutableState): Unit {
   ModulesGrid$lambda$4(`$category$delegate`, `$entry`);
   ModulesMenuState.INSTANCE.setCategory(`$entry`);
   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$5$0$0`(it: Module): java.lang.CharSequence {
   var var10000: java.lang.String = it.getName();
   return var10000;
}

fun `ModulesGrid$lambda$13$5$5$0$0$0$0$0`(`$version$delegate`: MutableIntState): Unit {
   ModulesGrid$lambda$10(`$version$delegate`, ModulesGrid$lambda$9(`$version$delegate`) + 1);
   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1382176982, startOffset = 12512, endOffset = 12636)
fun `ModulesGrid$lambda$13$5$5$0$0$0`(
   `$module`: Module,
   `$openModule`: java.lang.String,
   `$version$delegate`: MutableIntState,
   `$this$item`: LazyGridItemScope,
   `$composer`: Composer,
   `$changed`: Int
): Unit {
   ComposerKt.sourceInformation(`$composer`, "C281@12597L13,281@12542L68:ModulesPage.kt#n5hsct");
   if (`$composer`.shouldExecute((`$changed` and 17) != 16, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(
            1382176982,
            `$changed`,
            -1,
            "dev.octoclient.integration.oneconfig.ModulesGrid.<anonymous>.<anonymous>.<anonymous>.<anonymous>.<anonymous>.<anonymous> (ModulesPage.kt:281)"
         );
      }

      var var10000: Module = `$module`;
      var var10001: Int = ModulesGrid$lambda$9(`$version$delegate`);
      var var10002: Boolean = `$module`.getName() == `$openModule`;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1127187971, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10003: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var17: Function0 = ModulesPageKt::ModulesGrid$lambda$13$5$5$0$0$0$0$0;
         var10000 = `$module`;
         `$composer`.updateRememberedValue(var17);
         var10003 = var17;
      } else {
         var10003 = `it$iv`;
      }

      var var6: Function0 = var10003 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ModuleCard(var10000, var10001, var10002, var6, `$composer`, 3072, 0);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$13$5$5$0`(
   `$modules`: java.util.List, `$openModule`: java.lang.String, `$version$delegate`: MutableIntState, `$this$LazyVerticalGrid`: LazyGridScope
): Unit {
   var `$this$forEachIndexed$iv`: java.lang.Iterable = `$modules`;
   var `index$iv`: Int = 0;

   for (Object item$iv : $this$forEachIndexed$iv) {
      var var9: Int = `index$iv`++;
      if (var9 < 0) {
         CollectionsKt.throwIndexOverflow();
      }

      LazyGridScope.item$default(
         `$this$LazyVerticalGrid`,
         var9 + "#" + (`item$iv` as Module).getClass().getName() + "#" + (`item$iv` as Module).getName(),
         null,
         null,
         ComposableLambdaKt.composableLambdaInstance(1382176982, true, ModulesPageKt::ModulesGrid$lambda$13$5$5$0$0$0) as Function3,
         6,
         null
      );
   }

   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -719050792, startOffset = 9395, endOffset = 12690)
fun `ModulesGrid$lambda$13$5`(
   `$preset`: java.util.List,
   `$modules`: java.util.List,
   `$openModule`: java.lang.String,
   `$category$delegate`: MutableState,
   `$query$delegate`: MutableState,
   `$version$delegate`: MutableIntState,
   `$this$BoxWithConstraints`: BoxWithConstraintsScope,
   `$composer`: Composer,
   `$changed`: Int
): Unit {
   ComposerKt.sourceInformation(
      `$composer`,
      "C234@9691L155,238@9965L46,241@10193L38,242@10299L197,242@10273L223,258@11144L479,258@11107L516,274@11969L707,268@11640L1036:ModulesPage.kt#n5hsct"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(`$this$BoxWithConstraints`)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-719050792, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ModulesGrid.<anonymous>.<anonymous> (ModulesPage.kt:233)");
      }

      var columns: Int = RangesKt.coerceIn((int)(`$this$BoxWithConstraints`.getMaxWidth-D9Ej5fM() / Dp.constructor-impl((float)260)), 1, 3);
      var var43: ModuleCategory = ModulesGrid$lambda$3(`$category$delegate`);
      var var46: java.lang.String = ModulesGrid$lambda$6(`$query$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 481933171, "CC(remember):ModulesPage.kt#9igjgp");
      var shownKey: Boolean = `$composer`.changed(`$preset`) or `$composer`.changed(var43.ordinal()) or `$composer`.changed(var46);
      var `$this$cache$iv`: Any = `$composer`.rememberedValue();
      var var85: Any;
      if (!shownKey && `$this$cache$iv` != Composer.Companion.getEmpty()) {
         var85 = `$this$cache$iv`;
      } else {
         label85: {
            if (`$preset` != null) {
               var85 = CollectionsKt.joinToString$default(`$preset`, ",", null, null, 0, null, ModulesPageKt::ModulesGrid$lambda$13$5$0$0, 30, null);
               if (var85 != null) {
                  break label85;
               }
            }

            var85 = "";
         }

         var `$this$dp$iv`: Any = var85 + "#" + ModulesGrid$lambda$3(`$category$delegate`).name() + "#" + ModulesGrid$lambda$6(`$query$delegate`);
         `$composer`.updateRememberedValue(`$this$dp$iv`);
         var85 = `$this$dp$iv`;
      }

      var startOffset: java.lang.String = var85 as java.lang.String;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var44: Pair = ModulesMenuState.scrollFor(startOffset);
      var gridState: LazyGridState = LazyGridStateKt.rememberLazyGridState(
         (var44.component1() as java.lang.Number).intValue(), (var44.component2() as java.lang.Number).intValue(), `$composer`, 0, 0
      );
      ComposerKt.sourceInformationMarkerStart(`$composer`, 481949118, "CC(remember):ModulesPage.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var `$i$f$cache`: Any = SnapshotStateKt.mutableStateOf$default(startOffset, null, 2, null);
         `$composer`.updateRememberedValue(`$i$f$cache`);
         var85 = `$i$f$cache`;
      } else {
         var85 = `it$ivx`;
      }

      var var49: MutableState = var85 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var85 = startOffset;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 481952669, "CC(remember):ModulesPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(startOffset) or `$composer`.changed(gridState);
      `it$ivx` = `$composer`.rememberedValue();
      var var91: Any;
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var91 = `it$ivx`;
      } else {
         var91 = (new Function2<CoroutineScope, Continuation<? super Unit>, Object>(var49, startOffset, gridState, null) {
            int label;

            {
               super(2, `$completion`);
               this.$shownKey = `$shownKey`;
               this.$scrollKey = `$scrollKey`;
               this.$gridState = `$gridState`;
            }

            public final Object invokeSuspend(Object $result) {
               var var2: Any = IntrinsicsKt.getCOROUTINE_SUSPENDED();
               switch (this.label) {
                  case 0:
                     ResultKt.throwOnFailure(`$result`);
                     if (!(this.$shownKey.getValue() == this.$scrollKey)) {
                        this.$shownKey.setValue(this.$scrollKey);
                        var var10000: LazyGridState = this.$gridState;
                        var var10003: Continuation = this as Continuation;
                        this.label = 1;
                        if (LazyGridState.scrollToItem$default(var10000, 0, 0, var10003, 2, null) === var2) {
                           return var2;
                        }
                     }
                     break;
                  case 1:
                     ResultKt.throwOnFailure(`$result`);
                     break;
                  default:
                     throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
               }

               return Unit.INSTANCE;
            }

            public final Continuation<Unit> create(Object value, Continuation<?> $completion) {
               return (new <anonymous constructor>(this.$shownKey, this.$scrollKey, this.$gridState, `$completion`)) as Continuation<Unit>;
            }

            public final Object invoke(CoroutineScope p1, Continuation<? super Unit> p2) {
               return (this.create(p1, p2) as <unrepresentable>).invokeSuspend(Unit.INSTANCE);
            }
         }) as Function2;
         var85 = startOffset;
         `$composer`.updateRememberedValue(var91);
         var91 = var91;
      }

      var var50: Function2 = var91 as Function2;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.LaunchedEffect(var85, var50, `$composer`, 0);
      if (!(System.getProperty("octoclient.autoScroll") == "true")) {
         `$composer`.startReplaceGroup(2056384618);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(2056070371);
         ComposerKt.sourceInformation(`$composer`, "251@10806L241,251@10785L262");
         var85 = Unit.INSTANCE;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 481968937, "CC(remember):ModulesPage.kt#9igjgp");
         `invalid$ivx` = `$composer`.changed(gridState) or `$composer`.changedInstance(`$modules`);
         `it$ivx` = `$composer`.rememberedValue();
         if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var91 = `it$ivx`;
         } else {
            var91 = (new Function2<CoroutineScope, Continuation<? super Unit>, Object>(gridState, `$modules`, null) {
               int label;

               {
                  super(2, `$completion`);
                  this.$gridState = `$gridState`;
                  this.$modules = `$modules`;
               }

               // $VF: Irreducible bytecode was duplicated to produce valid code
               public final Object invokeSuspend(Object $result) {
                  var var2: Any = IntrinsicsKt.getCOROUTINE_SUSPENDED();
                  switch (this.label) {
                     case 0:
                        ResultKt.throwOnFailure(`$result`);
                        break;
                     case 1:
                        ResultKt.throwOnFailure(`$result`);
                        var var10000: LazyGridState = this.$gridState;
                        var var10001: Int = RangesKt.coerceAtLeast(this.$modules.size() - 1, 0);
                        var var10003: Continuation = this as Continuation;
                        this.label = 2;
                        if (LazyGridState.animateScrollToItem$default(var10000, var10001, 0, var10003, 2, null) === var2) {
                           return var2;
                        }
                        break;
                     case 2:
                        ResultKt.throwOnFailure(`$result`);
                        break;
                     default:
                        throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                  }

                  var var3: LazyGridState;
                  var var5: Int;
                  var var6: Continuation;
                  do {
                     var var4: Continuation = this as Continuation;
                     this.label = 1;
                     if (DelayKt.delay(900L, var4) === var2) {
                        return var2;
                     }

                     var3 = this.$gridState;
                     var5 = RangesKt.coerceAtLeast(this.$modules.size() - 1, 0);
                     var6 = this as Continuation;
                     this.label = 2;
                  } while (LazyGridState.animateScrollToItem$default(var3, var5, 0, var6, 2, null) != var2);

                  return var2;
               }

               public final Continuation<Unit> create(Object value, Continuation<?> $completion) {
                  return (new <anonymous constructor>(this.$gridState, this.$modules, `$completion`)) as Continuation<Unit>;
               }

               public final Object invoke(CoroutineScope p1, Continuation<? super Unit> p2) {
                  return (this.create(p1, p2) as <unrepresentable>).invokeSuspend(Unit.INSTANCE);
               }
            }) as Function2;
            `$composer`.updateRememberedValue(var91);
            var91 = var91;
         }

         var var51: Function2 = var91 as Function2;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         EffectsKt.LaunchedEffect(var85, var51, `$composer`, 6);
         `$composer`.endReplaceGroup();
      }

      var85 = gridState;
      var91 = startOffset;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 481979991, "CC(remember):ModulesPage.kt#9igjgp");
      `invalid$ivx` = `$composer`.changed(gridState) or `$composer`.changed(startOffset);
      `it$ivx` = `$composer`.rememberedValue();
      var var10002: Any;
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var10002 = `it$ivx`;
      } else {
         var var31: Function2 = (new Function2<CoroutineScope, Continuation<? super Unit>, Object>(gridState, startOffset, null) {
            int label;

            {
               super(2, `$completion`);
               this.$gridState = `$gridState`;
               this.$scrollKey = `$scrollKey`;
            }

            public final Object invokeSuspend(Object $result) {
               var var2: Any = IntrinsicsKt.getCOROUTINE_SUSPENDED();
               switch (this.label) {
                  case 0:
                     ResultKt.throwOnFailure(`$result`);
                     var var10000: Flow = SnapshotStateKt.snapshotFlow(<unrepresentable>::invokeSuspend$lambda$0);
                     var var10001: FlowCollector = new FlowCollector(this.$scrollKey) {
                        {
                           this.$scrollKey = `$scrollKey`;
                        }

                        public final Object emit(Pair<Integer, Integer> var1, Continuation<? super Unit> $completion) {
                           var index: Int = (var1.component1() as java.lang.Number).intValue();
                           var offset: Int = (var1.component2() as java.lang.Number).intValue();
                           if (ModulesMenuState.INSTANCE.getScrollKey() == this.$scrollKey) {
                              ModulesMenuState.INSTANCE.setScrollIndex(index);
                              ModulesMenuState.INSTANCE.setScrollOffset(offset);
                           }

                           return Unit.INSTANCE;
                        }
                     };
                     var var10002: Continuation = this as Continuation;
                     this.label = 1;
                     if (var10000.collect(var10001, var10002) === var2) {
                        return var2;
                     }
                     break;
                  case 1:
                     ResultKt.throwOnFailure(`$result`);
                     break;
                  default:
                     throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
               }

               return Unit.INSTANCE;
            }

            public final Continuation<Unit> create(Object value, Continuation<?> $completion) {
               return (new <anonymous constructor>(this.$gridState, this.$scrollKey, `$completion`)) as Continuation<Unit>;
            }

            public final Object invoke(CoroutineScope p1, Continuation<? super Unit> p2) {
               return (this.create(p1, p2) as <unrepresentable>).invokeSuspend(Unit.INSTANCE);
            }

            private static final Pair invokeSuspend$lambda$0(LazyGridState $gridState) {
               return TuplesKt.to(`$gridState`.getFirstVisibleItemIndex(), `$gridState`.getFirstVisibleItemScrollOffset());
            }
         }) as Function2;
         var85 = gridState;
         var91 = startOffset;
         `$composer`.updateRememberedValue(var31);
         var10002 = var31;
      }

      var var52: Function2 = var10002 as Function2;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.LaunchedEffect(var85, var91, var52, `$composer`, 0);
      var var53: Fixed = new Fixed(columns);
      `$this$cache$iv` = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var var59: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)12));
      var var65: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
      var85 = var53 as GridCells;
      var91 = `$this$cache$iv`;
      var10002 = gridState;
      var var10003: Any = null;
      var var10004: Boolean = false;
      var var10005: androidx.compose.foundation.layout.Arrangement.Vertical = var65 as androidx.compose.foundation.layout.Arrangement.Vertical;
      var var10006: Horizontal = var59 as Horizontal;
      var var10007: Any = null;
      var var10008: Boolean = false;
      var var10009: Any = null;
      var var10010: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 482006619, "CC(remember):ModulesPage.kt#9igjgp");
      var `invalid$ivxx`: Boolean = `$composer`.changedInstance(`$modules`) or `$composer`.changed(`$openModule`);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      var var10011: Any;
      if (!`invalid$ivxx` && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10011 = `it$ivxx`;
      } else {
         var var40: Function1 = ModulesPageKt::ModulesGrid$lambda$13$5$5$0;
         var91 = `$this$cache$iv`;
         var10002 = gridState;
         var10003 = null;
         var10004 = false;
         var10007 = null;
         var10008 = false;
         var10009 = null;
         var10010 = null;
         `$composer`.updateRememberedValue(var40);
         var10011 = var40;
      }

      `it$ivx` = var10011 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      LazyGridDslKt.LazyVerticalGrid(
         (GridCells)var85,
         (Modifier)var91,
         (LazyGridState)var10002,
         (PaddingValues)var10003,
         var10004,
         var10005,
         var10006,
         (FlingBehavior)var10007,
         var10008,
         (OverscrollEffect)var10009,
         (LazyLayoutCacheWindow)var10010,
         (Function1)`it$ivx`,
         `$composer`,
         1769520,
         0,
         1944
      );
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   return Unit.INSTANCE;
}

fun `ModulesGrid$lambda$14`(`$preset`: java.util.List, `$$changed`: Int, `$$default`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ModulesGrid(`$preset`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1), `$$default`);
   return Unit.INSTANCE;
}

fun `ModuleCard$lambda$3$0`(`$module`: Module, coordinates: LayoutCoordinates): Unit {
   var rect: Rect = LayoutCoordinatesKt.boundsInRoot(coordinates);
   ModuleCardHits.INSTANCE.register(`$module`, rect.getLeft(), rect.getTop(), rect.getRight(), rect.getBottom());
   return Unit.INSTANCE;
}

fun `ModuleCard$lambda$4$0`(`$module`: Module, `$onChanged`: Function0): Unit {
   `$module`.toggle();
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `ModuleCard$lambda$5$0$0`(`$module`: Module, `$this$DisposableEffect`: DisposableEffectScope): DisposableEffectResult {
   return new ModulesPageKt$ModuleCard$lambda$5$0$0$$inlined$onDispose$1(`$module`);
}

fun `ModuleCard$lambda$5$2$0$0`(`$module`: Module): Unit {
   toggleModuleSettings(`$module`);
   return Unit.INSTANCE;
}

fun `ModuleCard$lambda$6`(
   `$module`: Module, `$version`: Int, `$expanded`: Boolean, `$onChanged`: Function0, `$$changed`: Int, `$$default`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   ModuleCard(`$module`, `$version`, `$expanded`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1), `$$default`);
   return Unit.INSTANCE;
}

fun `CloseSettingsButton$lambda$2$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `CloseSettingsButton$lambda$4`(`$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   CloseSettingsButton(`$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `modulesFor$lambda$2`(it: Module): java.lang.Comparable {
   return MenuOrder.rank(it.getName());
}

fun `modulesFor$lambda$3`(it: Module): java.lang.Comparable {
   var var10000: java.lang.String = it.getName();
   var10000 = var10000.toLowerCase(Locale.ROOT);
   return var10000;
}

@JvmSynthetic
fun `access$openModuleSettings`(module: Module) {
   openModuleSettings(module);
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[ModuleCategory.values().length];

      try {
         var0[ModuleCategory.HUD.ordinal()] = 1;
      } catch (NoSuchFieldError var6) {
      }

      try {
         var0[ModuleCategory.RENDER.ordinal()] = 2;
      } catch (NoSuchFieldError var5) {
      }

      try {
         var0[ModuleCategory.UTILITY.ordinal()] = 3;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[ModuleCategory.SETTINGS.ordinal()] = 4;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[ModuleCategory.SECRET.ordinal()] = 5;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$0 = var0;
   }
}
