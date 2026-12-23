@file:SourceDebugExtension(["SMAP\nOctoWidgets.kt\nKotlin\n*S Kotlin\n*F\n+ 1 OctoWidgets.kt\ndev/octoclient/integration/oneconfig/OctoWidgetsKt\n+ 2 Composer.kt\nandroidx/compose/runtime/ComposerKt\n+ 3 Dp.kt\nandroidx/compose/ui/unit/DpKt\n+ 4 Box.kt\nandroidx/compose/foundation/layout/BoxKt\n+ 5 Layout.kt\nandroidx/compose/ui/layout/LayoutKt\n+ 6 Composables.kt\nandroidx/compose/runtime/ComposablesKt\n+ 7 SnapshotState.kt\nandroidx/compose/runtime/SnapshotStateKt__SnapshotStateKt\n*L\n1#1,160:1\n1047#2,6:161\n1047#2,6:168\n142#3:167\n142#3:174\n142#3:210\n142#3:211\n142#3:244\n154#3:245\n142#3:246\n70#4:175\n68#4,8:176\n77#4:209\n70#4:212\n67#4,9:213\n77#4:250\n81#5,6:184\n88#5,6:199\n96#5:208\n81#5,6:222\n88#5,6:237\n96#5:249\n402#6,9:190\n411#6,3:205\n402#6,9:228\n411#6:243\n412#6,2:247\n85#7:251\n85#7:252\n*S KotlinDebug\n*F\n+ 1 OctoWidgets.kt\ndev/octoclient/integration/oneconfig/OctoWidgetsKt\n*L\n103#1:161,6\n118#1:168,6\n107#1:167\n119#1:174\n147#1:210\n148#1:211\n153#1:244\n154#1:245\n155#1:246\n105#1:175\n105#1:176,8\n105#1:209\n145#1:212\n145#1:213,9\n145#1:250\n105#1:184,6\n105#1:199,6\n105#1:208\n145#1:222,6\n145#1:237,6\n145#1:249\n105#1:190,9\n105#1:205,3\n145#1:228,9\n145#1:243\n145#1:247,2\n104#1:251\n140#1:252\n*E\n"])

package dev.octoclient.integration.oneconfig

import androidx.compose.animation.core.AnimateAsStateKt
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationSpecKt
import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.ClickableKt
import androidx.compose.foundation.Indication
import androidx.compose.foundation.interaction.HoverInteractionKt
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.InteractionSourceKt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxKt
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInstance
import androidx.compose.foundation.layout.OffsetKt
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.SizeKt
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
import androidx.compose.runtime.State
import androidx.compose.runtime.Updater
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.ui.Alignment
import androidx.compose.ui.ComposedModifierKt
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import java.util.Locale
import kotlin.jvm.functions.Function0
import kotlin.jvm.internal.SourceDebugExtension

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1602600124, startOffset = 3646, endOffset = 3862)
internal fun OctoSectionLabel(text: String) {
   `$composer` = `$composer`.startRestartGroup(1602600124);
   ComposerKt.sourceInformation(`$composer`, "C(OctoSectionLabel)N(text)90@3687L173:OctoWidgets.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(text)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1602600124, `$dirty`, -1, "dev.octoclient.integration.oneconfig.OctoSectionLabel (OctoWidgets.kt:89)");
      }

      var var10000: java.lang.String = text.toUpperCase(Locale.ROOT);
      TextKt.Text--4IGK_g(
         var10000,
         null,
         OctoStyle.INSTANCE.getLabel-0d7_KjU(),
         TextUnitKt.getSp(9),
         null,
         FontWeight.Companion.getMedium(),
         null,
         TextUnitKt.getSp(0.7),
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
         12782976,
         0,
         130898
      );
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var5: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var5 != null) {
      var5.updateScope(OctoWidgetsKt::OctoSectionLabel$lambda$0);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1396909649, startOffset = 3976, endOffset = 5068)
internal fun OctoPillTab(label: String, selected: Boolean, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(1396909649);
   ComposerKt.sourceInformation(`$composer`, "C(OctoPillTab)N(label,selected,onClick)102@4071L39,103@4142L25,117@4743L13,104@4172L894:OctoWidgets.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(label)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(selected)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onClick)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1396909649, `$dirty`, -1, "dev.octoclient.integration.oneconfig.OctoPillTab (OctoWidgets.kt:101)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -1894587880, "CC(remember):OctoWidgets.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var56: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var56);
         var10000 = var56;
      } else {
         var10000 = `$composer$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = BackgroundKt.background-bw27NRU(
         SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)26)),
         if (selected)
            OctoStyle.INSTANCE.getTabActiveBg-0d7_KjU()
            else
            (
               if (OctoPillTab$lambda$1(HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6)))
                  OctoStyle.INSTANCE.getTabHoverBg-0d7_KjU()
                  else
                  Color.Companion.getTransparent-0d7_KjU()
            ),
         OctoStyle.INSTANCE.getTabShape() as Shape
      );
      var var10001: MutableInteractionSource = `hovered$delegate`;
      var var10002: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1894566402, "CC(remember):OctoWidgets.kt#9igjgp");
      var var51: Boolean = (`$dirty` and 896) == 256;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var51 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var42: Function0 = OctoWidgetsKt::OctoPillTab$lambda$2$0;
         var10001 = `hovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var42);
         var10006 = var42;
      }

      var var45: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var47: Modifier = PaddingKt.padding-VpY3zN4$default(
         ClickableKt.clickable-O2vRcR0$default(
            (Modifier)var10000, var10001, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var45, 28, null
         ),
         Dp.constructor-impl((float)14),
         0.0F,
         2,
         null
      );
      var var50: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var var59: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var50, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var47);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var59, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$OctoPillTab_u24lambda_u243`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1176234287, "C121@4859L201:OctoWidgets.kt#n5hsct");
      TextKt.Text--4IGK_g(
         label,
         null,
         if (selected) OctoStyle.INSTANCE.getTabActiveText-0d7_KjU() else OctoStyle.INSTANCE.getTextSecondary-0d7_KjU(),
         TextUnitKt.getSp(9),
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
         199680 or 14 and `$dirty`,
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

   var var63: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var63 != null) {
      var63.updateScope(OctoWidgetsKt::OctoPillTab$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 612221952, startOffset = 5351, endOffset = 6025)
internal fun OctoSwitch(enabled: Boolean) {
   `$composer` = `$composer`.startRestartGroup(612221952);
   ComposerKt.sourceInformation(`$composer`, "C(OctoSwitch)N(enabled)139@5467L141,144@5613L410:OctoWidgets.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(enabled)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(612221952, `$dirty`, -1, "dev.octoclient.integration.oneconfig.OctoSwitch (OctoWidgets.kt:137)");
      }

      var `slide$delegate`: State = AnimateAsStateKt.animateFloatAsState(
         if (enabled) 1.0F else 0.0F, AnimationSpecKt.tween$default(140, 0, null, 6, null) as AnimationSpec, 0.0F, "switchKnob", null, `$composer`, 3120, 20
      );
      var var37: Modifier = BackgroundKt.background-bw27NRU(
         SizeKt.height-3ABfNKs(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)32)), Dp.constructor-impl((float)16)),
         if (enabled) OctoStyle.INSTANCE.getTrackOn-0d7_KjU() else OctoStyle.INSTANCE.getTrackOff-0d7_KjU(),
         RoundedCornerShapeKt.getCircleShape() as Shape
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var37);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$OctoSwitch_u24lambda_u241`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1009733528, "C150@5808L209:OctoWidgets.kt#n5hsct");
      BoxKt.Box(
         BackgroundKt.background-bw27NRU(
            SizeKt.size-3ABfNKs(
               OffsetKt.offset-VpY3zN4$default(
                  PaddingKt.padding-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)),
                  Dp.constructor-impl(12.0F * OctoSwitch$lambda$0(`slide$delegate`) + 0.0F),
                  0.0F,
                  2,
                  null
               ),
               Dp.constructor-impl((float)12)
            ),
            OctoStyle.INSTANCE.getKnob-0d7_KjU(),
            RoundedCornerShapeKt.getCircleShape() as Shape
         ),
         `$composer`,
         0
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

   var var48: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var48 != null) {
      var48.updateScope(OctoWidgetsKt::OctoSwitch$lambda$2);
   }
}

fun `OctoPillTab$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `OctoSwitch$lambda$0`(`$slide$delegate`: State<java.lang.Float>): Float {
   return (`$slide$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `OctoSectionLabel$lambda$0`(`$text`: java.lang.String, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoSectionLabel(`$text`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `OctoPillTab$lambda$2$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `OctoPillTab$lambda$4`(`$label`: java.lang.String, `$selected`: Boolean, `$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoPillTab(`$label`, `$selected`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `OctoSwitch$lambda$2`(`$enabled`: Boolean, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoSwitch(`$enabled`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

