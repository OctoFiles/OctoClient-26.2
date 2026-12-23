package dev.octoclient.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimatableKt
import androidx.compose.animation.core.AnimateAsStateKt
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationSpecKt
import androidx.compose.animation.core.EasingKt
import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.BorderKt
import androidx.compose.foundation.CanvasKt
import androidx.compose.foundation.ClickableKt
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
import androidx.compose.foundation.layout.OffsetKt
import androidx.compose.foundation.layout.PaddingKt
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowKt
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.RowScopeInstance
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.HorizontalOrVertical
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridDslKt
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.GridCells.Fixed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment.Horizontal
import androidx.compose.ui.Alignment.Vertical
import androidx.compose.ui.draw.ClipKt
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.GraphicsLayerModifierKt
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Path_nonAndroidKt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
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
import dev.octoclient.OctoClient
import dev.octoclient.integration.oneconfig.ConfigsPageKt
import dev.octoclient.integration.oneconfig.CosmeticsPageKt
import dev.octoclient.integration.oneconfig.MenuOrder
import dev.octoclient.integration.oneconfig.MenuTab
import dev.octoclient.integration.oneconfig.MenuTabsKt
import dev.octoclient.integration.oneconfig.ModuleCardHits
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.integration.JoruAdapter
import dev.octoclient.module.integration.MeteorAdapter
import dev.octoclient.module.secret.SecretTabUnlock
import dev.octoclient.module.settings.ClientSettings
import java.lang.runtime.SwitchBootstraps
import java.util.ArrayList
import java.util.Locale
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.IntrinsicsKt
import kotlin.coroutines.jvm.internal.Boxing
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import kotlin.jvm.functions.Function2
import kotlin.jvm.functions.Function3
import kotlin.jvm.functions.Function4
import kotlinx.coroutines.CoroutineScope
import org.polyfrost.oneconfig.api.ui.v1.components.SearchFieldKt

private final val ANIM_SCALE: Float
private final val ANIM_DEBUG: Boolean
private final val OPEN_MS: Int
private final val PAGE_MS: Int
private final val NO_MENU_BLUR: Boolean
private final val PanelBg: Color
private final val CardBg: Color
private final val CardHover: Color
private final val Rim: Color
private final val TextPrimary: Color
private final val TextPrimaryFg: Color
private final val TextSecondary: Color
private final val TextMuted: Color
private final val Accent: Color
private final val AccentInk: Color
private final val PANEL_MAX_W: Dp
private final val PANEL_MAX_H: Dp
private final val SCREEN_MARGIN: Dp
private final val RAIL_W: Dp
private final val PANEL_GAP: Dp
internal final val PANEL_PAD: Dp
private final val CARD_H: Dp
private final val PANEL_RADIUS: RoundedCornerShape
private final val WIDGET_RADIUS: RoundedCornerShape
private final val MODULE_SOURCES: List<String>
private final val ICON_RULES: List<Pair<NavIcon, List<String>>>
private long PanelBg;
private long CardBg;
private long CardHover;
private long Rim;
private long TextPrimary;
private long TextPrimaryFg;
private long TextSecondary;
private long TextMuted;
private long Accent;
private long AccentInk;
private float PANEL_MAX_W;
private float PANEL_MAX_H;
private float SCREEN_MARGIN;
private float RAIL_W;
private float PANEL_GAP;
private float PANEL_PAD;
private float CARD_H;

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 136651772, startOffset = 15082, endOffset = 19216)
public fun OctoMenu() {
   `$composer` = `$composer`.startRestartGroup(136651772);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(OctoMenu)426@15510L47,427@15583L258,427@15562L279,435@15859L53,436@15938L424,436@15917L445,466@17077L2044,466@17034L2087,509@19149L65,509@19126L88:OctoMenu.kt#jdtf6i"
   );
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(136651772, `$changed`, -1, "dev.octoclient.menu.OctoMenu (OctoMenu.kt:420)");
      }

      var storedPage: MenuPage = OctoMenuState.INSTANCE.getPage();
      var page: MenuPage = if (storedPage is MenuPage.Secret && !SecretTabUnlock.isUnlocked()) MenuPage.Mods.INSTANCE else storedPage;
      var widthFraction: Float = RangesKt.coerceIn(ClientSettings.menuWidthFraction(), 0.4F, 1.0F);
      var heightFraction: Float = RangesKt.coerceIn(ClientSettings.menuHeightFraction(), 0.4F, 1.0F);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1821619541, "CC(remember):OctoMenu.kt#9igjgp");
      var openLayer: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (openLayer === Composer.Companion.getEmpty()) {
         var var43: Any = AnimatableKt.Animatable$default(OctoMenuState.INSTANCE.getOpenFade(), 0.0F, 2, null);
         `$composer`.updateRememberedValue(var43);
         var10000 = var43;
      } else {
         var10000 = openLayer;
      }

      var pageIn: Animatable = var10000 as Animatable;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = Unit.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1821616994, "CC(remember):OctoMenu.kt#9igjgp");
      var var28: Boolean = `$composer`.changedInstance(pageIn);
      openLayer = `$composer`.rememberedValue();
      var var78: Any;
      if (!var28 && openLayer != Composer.Companion.getEmpty()) {
         var78 = openLayer;
      } else {
         var78 = (
            new Function2<CoroutineScope, Continuation<? super Unit>, Object>(pageIn, null) {
               int label;

               {
                  super(2, `$completion`);
                  this.$open = `$open`;
               }

               public final Object invokeSuspend(Object $result) {
                  var var2: Any = IntrinsicsKt.getCOROUTINE_SUSPENDED();
                  switch (this.label) {
                     case 0:
                        ResultKt.throwOnFailure(`$result`);
                        if (!((this.$open.getValue() as java.lang.Number).floatValue() < 1.0F)) {
                           return Unit.INSTANCE;
                        }

                        var var10000: Animatable = this.$open;
                        var var10001: java.lang.Float = Boxing.boxFloat(1.0F);
                        var var10002: AnimationSpec = AnimationSpecKt.tween$default(
                           OctoMenuKt.access$getOPEN_MS$p(), 0, EasingKt.getFastOutSlowInEasing(), 2, null
                        ) as AnimationSpec;
                        var var10004: Function1 = <unrepresentable>::invokeSuspend$lambda$0;
                        var var10005: Continuation = this as Continuation;
                        this.label = 1;
                        if (Animatable.animateTo$default(var10000, var10001, var10002, null, var10004, var10005, 4, null) === var2) {
                           return var2;
                        }
                        break;
                     case 1:
                        ResultKt.throwOnFailure(`$result`);
                        break;
                     default:
                        throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                  }

                  OctoMenuState.INSTANCE.setOpenFade((this.$open.getValue() as java.lang.Number).floatValue());
                  return Unit.INSTANCE;
               }

               public final Continuation<Unit> create(Object value, Continuation<?> $completion) {
                  return (new <anonymous constructor>(this.$open, `$completion`)) as Continuation<Unit>;
               }

               public final Object invoke(CoroutineScope p1, Continuation<? super Unit> p2) {
                  return (this.create(p1, p2) as <unrepresentable>).invokeSuspend(Unit.INSTANCE);
               }

               private static final Unit invokeSuspend$lambda$0(Animatable $this$animateTo) {
                  OctoMenuState.INSTANCE.setOpenFade((`$this$animateTo`.getValue() as java.lang.Number).floatValue());
                  return Unit.INSTANCE;
               }
            }
         ) as Function2;
         `$composer`.updateRememberedValue(var78);
         var78 = var78;
      }

      var var24: Function2 = var78 as Function2;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.LaunchedEffect(var10000, var24, `$composer`, 6);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1821608367, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var `invalid$iv`: Any = AnimatableKt.Animatable$default(OctoMenuState.pageFade(page), 0.0F, 2, null);
         `$composer`.updateRememberedValue(`invalid$iv`);
         var10000 = `invalid$iv`;
      } else {
         var10000 = `it$ivx`;
      }

      var openValue: Animatable = var10000 as Animatable;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = page;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1821605468, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changedInstance(page) or `$composer`.changedInstance(openValue);
      `it$ivx` = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var78 = `it$ivx`;
      } else {
         var78 = (
            new Function2<CoroutineScope, Continuation<? super Unit>, Object>(page, openValue, null) {
               int label;

               {
                  super(2, `$completion`);
                  this.$page = `$page`;
                  this.$pageIn = `$pageIn`;
               }

               public final Object invokeSuspend(Object $result) {
                  label42: {
                     var var2: Any;
                     label36: {
                        var2 = IntrinsicsKt.getCOROUTINE_SUSPENDED();
                        switch (this.label) {
                           case 0:
                              ResultKt.throwOnFailure(`$result`);
                              if (OctoMenuState.pageFade(this.$page) != 0.0F) {
                                 break label36;
                              }

                              var var10000: Animatable = this.$pageIn;
                              var var10001: java.lang.Float = Boxing.boxFloat(0.0F);
                              var var10002: Continuation = this as Continuation;
                              this.label = 1;
                              if (var10000.snapTo(var10001, var10002) === var2) {
                                 return var2;
                              }
                              break;
                           case 1:
                              ResultKt.throwOnFailure(`$result`);
                              break;
                           case 2:
                              ResultKt.throwOnFailure(`$result`);
                              break label42;
                           default:
                              throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                        }

                        OctoMenuState.storePageFade(this.$page, 0.0F);
                     }

                     if (!((this.$pageIn.getValue() as java.lang.Number).floatValue() < 1.0F)) {
                        return Unit.INSTANCE;
                     }

                     var var3: Animatable = this.$pageIn;
                     var var4: java.lang.Float = Boxing.boxFloat(1.0F);
                     var var5: AnimationSpec = AnimationSpecKt.tween$default(OctoMenuKt.access$getPAGE_MS$p(), 0, EasingKt.getFastOutSlowInEasing(), 2, null) as AnimationSpec;
                     var var10004: Function1 = <unrepresentable>::invokeSuspend$lambda$0;
                     var var10005: Continuation = this as Continuation;
                     this.label = 2;
                     if (Animatable.animateTo$default(var3, var4, var5, null, var10004, var10005, 4, null) === var2) {
                        return var2;
                     }
                  }

                  OctoMenuState.storePageFade(this.$page, (this.$pageIn.getValue() as java.lang.Number).floatValue());
                  return Unit.INSTANCE;
               }

               public final Continuation<Unit> create(Object value, Continuation<?> $completion) {
                  return (new <anonymous constructor>(this.$page, this.$pageIn, `$completion`)) as Continuation<Unit>;
               }

               public final Object invoke(CoroutineScope p1, Continuation<? super Unit> p2) {
                  return (this.create(p1, p2) as <unrepresentable>).invokeSuspend(Unit.INSTANCE);
               }

               private static final Unit invokeSuspend$lambda$0(MenuPage $page, Animatable $this$animateTo) {
                  OctoMenuState.storePageFade(`$page`, (`$this$animateTo`.getValue() as java.lang.Number).floatValue());
                  return Unit.INSTANCE;
               }
            }
         ) as Function2;
         var10000 = page;
         `$composer`.updateRememberedValue(var78);
         var78 = var78;
      }

      var var26: Function2 = var78 as Function2;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.LaunchedEffect(var10000, var26, `$composer`, 0);
      var var27: Float = (pageIn.getValue() as java.lang.Number).floatValue();
      var var29: Float = 0.97F + 0.03F * var27;
      var var33: Float = (openValue.getValue() as java.lang.Number).floatValue();
      if (!(var27 < 1.0F)) {
         `$composer`.startReplaceGroup(-1821582204);
         `$composer`.endReplaceGroup();
         var10000 = Modifier.Companion as Modifier;
      } else {
         `$composer`.startReplaceGroup(-1821587054);
         ComposerKt.sourceInformation(`$composer`, "451@16536L136");
         var10000 = Modifier.Companion as Modifier;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1821586620, "CC(remember):OctoMenu.kt#9igjgp");
         var `invalid$ivxx`: Boolean = `$composer`.changed(var27) or `$composer`.changed(var29);
         var `it$ivxx`: Any = `$composer`.rememberedValue();
         if (!`invalid$ivxx` && `it$ivxx` != Composer.Companion.getEmpty()) {
            var78 = `it$ivxx`;
         } else {
            var78 = OctoMenuKt::OctoMenu$lambda$4$0;
            `$composer`.updateRememberedValue(var78);
            var78 = var78;
         }

         var var47: Function1 = var78 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `it$ivx` = GraphicsLayerModifierKt.graphicsLayer((Modifier)var10000, var47);
         `$composer`.endReplaceGroup();
         var10000 = `it$ivx`;
      }

      if (!(var33 < 1.0F)) {
         `$composer`.startReplaceGroup(-1821571260);
         `$composer`.endReplaceGroup();
         var10000 = Modifier.Companion as Modifier;
      } else {
         `$composer`.startReplaceGroup(-1821580078);
         ComposerKt.sourceInformation(`$composer`, "457@16750L264");
         var10000 = Modifier.Companion as Modifier;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1821579644, "CC(remember):OctoMenu.kt#9igjgp");
         var `invalid$ivxx`: Boolean = `$composer`.changed(var33);
         var `it$ivxx`: Any = `$composer`.rememberedValue();
         if (!`invalid$ivxx` && `it$ivxx` != Composer.Companion.getEmpty()) {
            var78 = `it$ivxx`;
         } else {
            var78 = OctoMenuKt::OctoMenu$lambda$5$0;
            `$composer`.updateRememberedValue(var78);
            var78 = var78;
         }

         var var52: Function1 = var78 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         var var48: Modifier = GraphicsLayerModifierKt.graphicsLayer((Modifier)var10000, var52);
         `$composer`.endReplaceGroup();
         var10000 = var48;
      }

      BoxWithConstraintsKt.BoxWithConstraints(
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         null,
         false,
         ComposableLambdaKt.rememberComposableLambda(716557778, true, OctoMenuKt::OctoMenu$lambda$6, `$composer`, 54) as Function3,
         `$composer`,
         3078,
         6
      );
      var10000 = Unit.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1821503075, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxx` === Composer.Companion.getEmpty()) {
         var78 = OctoMenuKt::OctoMenu$lambda$7$0;
         `$composer`.updateRememberedValue(var78);
         var78 = var78;
      } else {
         var78 = `it$ivxx`;
      }

      var var49: Function1 = var78 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.DisposableEffect(var10000, var49, `$composer`, 54);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var77: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var77 != null) {
      var77.updateScope(OctoMenuKt::OctoMenu$lambda$8);
   }
}

private fun smallerOf(a: Dp, b: Dp): Dp {
   return if (Dp.compareTo-0680j_4(a, b) < 0) a else b;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 734448791, startOffset = 19387, endOffset = 21039)
private fun OctoRail(page: MenuPage) {
   `$composer` = `$composer`.startRestartGroup(734448791);
   ComposerKt.sourceInformation(`$composer`, "C(OctoRail)N(page)519@19422L1615:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(page) else `$composer`.changedInstance(page))) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(734448791, `$dirty`, -1, "dev.octoclient.menu.OctoRail (OctoMenu.kt:518)");
      }

      var var44: Modifier = PaddingKt.padding-qDBjuR0$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(SizeKt.fillMaxHeight$default(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, RAIL_W), 0.0F, 1, null), PANEL_RADIUS as Shape),
               PanelBg,
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)1),
            Rim,
            PANEL_RADIUS as Shape
         ),
         0.0F,
         Dp.constructor-impl((float)12),
         0.0F,
         0.0F,
         13,
         null
      );
      var `horizontalAlignment$iv`: Horizontal = Alignment.Companion.getCenterHorizontally();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), `horizontalAlignment$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var44);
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
      var `$changedx`: Int = 6 or 112 and 390 shr 6;
      var `$this$OctoRail_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`,
         -1129657819,
         "C529@19734L10,530@19753L30,531@19865L48,531@19792L121,534@19922L29,535@20017L52,535@19960L109,538@20078L29,539@20171L51,539@20116L106,542@20231L29,543@20323L53,543@20269L107,553@20692L29,554@20761L107,554@20730L138,558@20877L27,559@20946L46,559@20913L79,562@21001L30:OctoMenu.kt#jdtf6i"
      );
      LogoMark(`$composer`, 0);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)14)), `$composer`, 6);
      var var116: NavIcon = NavIcon.GRID;
      var var10001: Boolean = page === MenuPage.Mods.INSTANCE || page is MenuPage.Tab;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933393693, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10002: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var41: Function0 = OctoMenuKt::OctoRail$lambda$0$0$0;
         `$composer`.updateRememberedValue(var41);
         var10002 = var41;
      } else {
         var10002 = `it$iv`;
      }

      var var47: Function0 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 390);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var116 = NavIcon.SETTINGS;
      var10001 = page === MenuPage.Settings.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933398561, "CC(remember):OctoMenu.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var108: Function0 = OctoMenuKt::OctoRail$lambda$0$1$0;
         `$composer`.updateRememberedValue(var108);
         var10002 = var108;
      } else {
         var10002 = `it$iv`;
      }

      var47 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 390);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var116 = NavIcon.CONFIGS;
      var10001 = page === MenuPage.Configs.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933403488, "CC(remember):OctoMenu.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var109: Function0 = OctoMenuKt::OctoRail$lambda$0$2$0;
         `$composer`.updateRememberedValue(var109);
         var10002 = var109;
      } else {
         var10002 = `it$iv`;
      }

      var47 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 390);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var116 = NavIcon.SKIN;
      var10001 = page === MenuPage.Cosmetics.INSTANCE;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933408354, "CC(remember):OctoMenu.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var110: Function0 = OctoMenuKt::OctoRail$lambda$0$3$0;
         `$composer`.updateRememberedValue(var110);
         var10002 = var110;
      } else {
         var10002 = `it$iv`;
      }

      var47 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 390);
      if (SecretTabUnlock.isUnlocked()) {
         `$composer`.startReplaceGroup(-1128926716);
         ComposerKt.sourceInformation(`$composer`, "548@20520L29,549@20615L58,549@20562L111");
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
         var116 = NavIcon.SECRET;
         var10001 = page === MenuPage.Secret.INSTANCE;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 933417703, "CC(remember):OctoMenu.kt#9igjgp");
         `it$iv` = `$composer`.rememberedValue();
         if (`it$iv` === Composer.Companion.getEmpty()) {
            var var111: Function0 = OctoMenuKt::OctoRail$lambda$0$4$0;
            `$composer`.updateRememberedValue(var111);
            var10002 = var111;
         } else {
            var10002 = `it$iv`;
         }

         var47 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         RailButton(var116, var10001, var47, `$composer`, 390);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-1128756619);
         `$composer`.endReplaceGroup();
      }

      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var116 = NavIcon.HUD;
      var10001 = false;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933422424, "CC(remember):OctoMenu.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var112: Function0 = OctoMenuKt::OctoRail$lambda$0$5$0;
         var10001 = false;
         `$composer`.updateRememberedValue(var112);
         var10002 = var112;
      } else {
         var10002 = `it$iv`;
      }

      var47 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 438);
      SpacerKt.Spacer(ColumnScope.weight$default(`$this$OctoRail_u24lambda_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      var116 = NavIcon.CLOSE;
      var10001 = false;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 933428283, "CC(remember):OctoMenu.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var113: Function0 = OctoMenuKt::OctoRail$lambda$0$6$0;
         var10001 = false;
         `$composer`.updateRememberedValue(var113);
         var10002 = var113;
      } else {
         var10002 = `it$iv`;
      }

      var47 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      RailButton(var116, var10001, var47, `$composer`, 438);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)12)), `$composer`, 6);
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

   var var129: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var129 != null) {
      var129.updateScope(OctoMenuKt::OctoRail$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 96279742, startOffset = 21277, endOffset = 22168)
private fun RailButton(icon: NavIcon, selected: Boolean, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(96279742);
   ComposerKt.sourceInformation(`$composer`, "C(RailButton)N(icon,selected,onClick)573@21371L39,574@21442L25,586@21864L13,575@21472L694:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(icon.ordinal())) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(selected)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onClick)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(96279742, `$dirty`, -1, "dev.octoclient.menu.RailButton (OctoMenu.kt:572)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -1964445403, "CC(remember):OctoMenu.kt#9igjgp");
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
      var var46: State = HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6);
      var10000 = BackgroundKt.background-bw27NRU(
         SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)44)),
         if (selected)
            Accent
            else
            (
               if (RailButton$lambda$1(var46))
                  Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.08F, 0.0F, 0.0F, 0.0F, 14, null)
                  else
                  Color.Companion.getTransparent-0d7_KjU()
            ),
         WIDGET_RADIUS as Shape
      );
      var var10001: MutableInteractionSource = `hovered$delegate`;
      var var10002: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1964429653, "CC(remember):OctoMenu.kt#9igjgp");
      var var51: Boolean = (`$dirty` and 896) == 256;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var51 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var44: Function0 = OctoMenuKt::RailButton$lambda$2$0;
         var10001 = `hovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var44);
         var10006 = var44;
      }

      var var47: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var48: Modifier = ClickableKt.clickable-O2vRcR0$default(
         (Modifier)var10000, var10001, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var47, 28, null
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var59, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$RailButton_u24lambda_u243`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1533902578, "C589@21939L221:OctoMenu.kt#jdtf6i");
      NavGlyph-aM-cp0Q(
         icon,
         if (selected)
            AccentInk
            else
            (if (RailButton$lambda$1(var46)) TextPrimary else Color.copy-wmQWz5c$default(TextPrimary, 0.8F, 0.0F, 0.0F, 0.0F, 14, null)),
         Dp.constructor-impl((float)22),
         `$composer`,
         384 or 14 and `$dirty`,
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

   var var62: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var62 != null) {
      var62.updateScope(OctoMenuKt::RailButton$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1895002894, startOffset = 22237, endOffset = 22563)
private fun LogoMark() {
   `$composer` = `$composer`.startRestartGroup(-1895002894);
   ComposerKt.sourceInformation(`$composer`, "C(LogoMark)604@22258L303:OctoMenu.kt#jdtf6i");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1895002894, `$changed`, -1, "dev.octoclient.menu.LogoMark (OctoMenu.kt:603)");
      }

      var var32: Modifier = BackgroundKt.background-bw27NRU$default(
         ClipKt.clip(
            SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)32)),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8)) as Shape
         ),
         Accent,
         null,
         2,
         null
      );
      var var34: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var34, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var32);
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
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$LogoMark_u24lambda_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1461996638, "C608@22414L141:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         "O",
         null,
         AccentInk,
         TextUnitKt.getSp(17),
         null,
         FontWeight.Companion.getBold(),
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

   var var36: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var36 != null) {
      var36.updateScope(OctoMenuKt::LogoMark$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 859452760, startOffset = 22684, endOffset = 26946)
private fun ModsPage(page: MenuPage) {
   `$composer` = `$composer`.startRestartGroup(859452760);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(ModsPage)N(page)629@23051L48,630@23120L124,635@23264L33,639@23590L35,640@23644L65,641@23726L44,642@23789L62,644@23857L3087:OctoMenu.kt#jdtf6i"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(page) else `$composer`.changedInstance(page))) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(859452760, `$dirty`, -1, "dev.octoclient.menu.ModsPage (OctoMenu.kt:619)");
      }

      var openModule: java.lang.String = OctoMenuState.INSTANCE.getSettingsModule();
      if (openModule != null) {
         `$composer`.startReplaceGroup(1657237274);
         ComposerKt.sourceInformation(`$composer`, "");
         var var127: Module = OctoMenuState.INSTANCE.getSettingsModuleRef();
         var var349: Module = var127;
         if (var127 == null) {
            var var130: java.util.List = ModuleManager.get().getModules();
            var var138: java.util.Iterator = var130.iterator();

            while (true) {
               if (!var138.hasNext()) {
                  var349 = null;
                  break;
               }

               var var144: Any = var138.next();
               if ((var144 as Module).getName() == openModule) {
                  var349 = (Module)var144;
                  break;
               }
            }

            var349 = var349;
         }

         if (var349 != null) {
            `$composer`.startReplaceGroup(1657399032);
            ComposerKt.sourceInformation(`$composer`, "625@22976L26");
            ModuleSettingsView(var349, `$composer`, 0);
            `$composer`.endReplaceGroup();
         } else {
            `$composer`.startReplaceGroup(1657447082);
            `$composer`.endReplaceGroup();
         }

         `$composer`.endReplaceGroup();
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }

         var var128: ScopeUpdateScope = `$composer`.endRestartGroup();
         if (var128 != null) {
            var128.updateScope(OctoMenuKt::ModsPage$lambda$1);
         }

         return;
      }

      `$composer`.startReplaceGroup(1657467914);
      `$composer`.endReplaceGroup();
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300393320, "CC(remember):OctoMenu.kt#9igjgp");
      var total: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (total === Composer.Companion.getEmpty()) {
         var var151: Any = SnapshotStateKt.mutableStateOf$default(ModsMenuState.INSTANCE.getQuery(), null, 2, null);
         `$composer`.updateRememberedValue(var151);
         var10000 = (MenuPage.Tab)var151;
      } else {
         var10000 = (MenuPage.Tab)total;
      }

      var `category$delegate`: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300395604, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         label257: {
            var10000 = page as? MenuPage.Tab;
            if ((page as? MenuPage.Tab) != null) {
               var var327: MenuTab = var10000.getTab();
               if (var327 != null) {
                  var10000 = var327.getTitle();
                  if (var10000 != null) {
                     break label257;
                  }
               }
            }

            var10000 = ModsMenuState.INSTANCE.getCategory();
         }

         var `horizontalAlignment$iv`: Any = SnapshotStateKt.mutableStateOf$default(var10000, null, 2, null);
         `$composer`.updateRememberedValue(`horizontalAlignment$iv`);
         var10000 = `horizontalAlignment$iv`;
      } else {
         var10000 = `it$ivx`;
      }

      var `version$delegate`: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `category$delegate` = `version$delegate`;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300400121, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxx` === Composer.Companion.getEmpty()) {
         var var166: Any = SnapshotIntStateKt.mutableIntStateOf(0);
         `$composer`.updateRememberedValue(var166);
         var10000 = (MenuPage.Tab)var166;
      } else {
         var10000 = (MenuPage.Tab)`it$ivxx`;
      }

      var var132: MutableIntState = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var136: Int = ModsPage$lambda$9(var132);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300410555, "CC(remember):OctoMenu.kt#9igjgp");
      var var154: Boolean = `$composer`.changed(var136);
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (!var154 && `it$ivxxx` != Composer.Companion.getEmpty()) {
         var10000 = (MenuPage.Tab)`it$ivxxx`;
      } else {
         var var173: Any = moduleChips();
         `$composer`.updateRememberedValue(var173);
         var10000 = (MenuPage.Tab)var173;
      }

      total = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var142: Int = ModsPage$lambda$9(var132);
      `it$ivx` = ModsPage$lambda$6(`version$delegate`);
      `it$ivxx` = ModsPage$lambda$3(`category$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300412313, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(var142) or `$composer`.changed(`it$ivx`) or `$composer`.changed(`it$ivxx`);
      var `it$ivxxxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivxxxx` != Composer.Companion.getEmpty()) {
         var10000 = (MenuPage.Tab)`it$ivxxxx`;
      } else {
         var `measurePolicy$iv$iv`: Any = modulesIn(ModsPage$lambda$6(`version$delegate`), ModsPage$lambda$3(`category$delegate`));
         `$composer`.updateRememberedValue(`measurePolicy$iv$iv`);
         var10000 = (MenuPage.Tab)`measurePolicy$iv$iv`;
      }

      var var162: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var148: Int = ModsPage$lambda$9(var132);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300414916, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$ivxx`: Boolean = `$composer`.changed(var148);
      var `it$ivxxxxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivxx` && `it$ivxxxxx` != Composer.Companion.getEmpty()) {
         var10000 = (MenuPage.Tab)`it$ivxxxxx`;
      } else {
         var var182: Any = modulePool("All").size();
         `$composer`.updateRememberedValue(var182);
         var10000 = (MenuPage.Tab)var182;
      }

      var var156: Int = (var10000 as java.lang.Number).intValue();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var157: Int = ModsPage$lambda$9(var132);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1300416950, "CC(remember):OctoMenu.kt#9igjgp");
      `invalid$ivx` = `$composer`.changed(var157);
      `it$ivxxxx` = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivxxxx` != Composer.Companion.getEmpty()) {
         var10000 = (MenuPage.Tab)`it$ivxxxx`;
      } else {
         var var187: java.lang.Iterable = modulePool("All");
         var var333: Int;
         if (var187 is java.util.Collection && (var187 as java.util.Collection).isEmpty()) {
            var333 = 0;
         } else {
            var `$changed$iv$iv`: Int = 0;

            for (Object element$iv : $this$count$iv) {
               if ((`compositeKeyHash$iv$iv` as Module).isEnabled()) {
                  if (++`$changed$iv$iv` < 0) {
                     CollectionsKt.throwCountOverflow();
                  }
               }
            }

            var333 = `$changed$iv$iv`;
         }

         var var186: Any = var333;
         `$composer`.updateRememberedValue(var186);
         var10000 = (MenuPage.Tab)var186;
      }

      var var163: Int = (var10000 as java.lang.Number).intValue();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `it$ivxx` = PaddingKt.padding-3ABfNKs(SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), PANEL_PAD);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var184: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      var var188: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var var190: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var var191: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var var192: Modifier = ComposedModifierKt.materializeModifier(`$composer`, (Modifier)`it$ivxx`);
      var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$iv`: Int = 896 and var188 shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var184, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var191, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var190, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var192, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$ModsPage_u24lambda_u2415`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, -873009528, "C645@23917L1776,691@25702L30,693@25810L21,692@25741L384,703@26134L30:OctoMenu.kt#jdtf6i"
      );
      var `modifier$iv`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `propagateMinConstraints$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `propagateMinConstraints$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var var50: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
      var `factory$iv$iv$ivx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivx`: Int = 896 and var50 shl 6;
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
      var `$this$ModsPage_u24lambda_u2415_u242`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -26874074, "C646@24008L469,660@24490L387,671@24890L28,679@25310L31,673@25021L662:OctoMenu.kt#jdtf6i");
      var `$this$forEach$iv`: Modifier = RowScope.weight$default(`$this$ModsPage_u24lambda_u2415_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$ivxx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var var78: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `$this$forEach$iv`);
      var `value$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivxx`: Int = 896 and var78 shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$ModsPage_u24lambda_u2415_u240_u243`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -678579934, "C647@24054L190,653@24261L29,654@24307L156:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         "Mods",
         null,
         TextPrimary,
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
         200070,
         0,
         131026
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         var163 + " of " + var156 + " enabled",
         null,
         TextMuted,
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
         3456,
         0,
         131058
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$this$forEach$iv` = SizeKt.height-3ABfNKs(
         SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)240)), Dp.constructor-impl((float)36)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivxx` = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      var78 = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivxx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `$this$forEach$iv`);
      `value$iv` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivxx` = 896 and var78 shl 6;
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

      `$this$Layout_u24lambda_u240$iv$ivxx` = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      `$changed$ivxx` = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      `$changedxxx` = 6 or 112 and 6 shr 6;
      var var320: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1622777842, "C663@24634L107,661@24550L313:OctoMenu.kt#jdtf6i");
      var var338: java.lang.String = ModsPage$lambda$3(`category$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 883634147, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivxxxxxx`: Any = `$composer`.rememberedValue();
      var var351: Any;
      if (`it$ivxxxxxx` === Composer.Companion.getEmpty()) {
         var351 = OctoMenuKt::ModsPage$lambda$15$0$1$0$0;
         `$composer`.updateRememberedValue(var351);
         var351 = var351;
      } else {
         var351 = `it$ivxxxxxx`;
      }

      var var104: Function1 = var351 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SearchFieldKt.SearchField(
         var338,
         var104,
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         "Search mods",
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
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var var343: Modifier = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)36)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)9)) as Shape
            ),
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.06F, 0.0F, 0.0F, 0.0F, 14, null),
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)1),
         Rim,
         RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)9)) as Shape
      );
      var var353: Boolean = false;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1386300207, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivxxxxxxx`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (`it$ivxxxxxxx` === Composer.Companion.getEmpty()) {
         var var110: Function0 = OctoMenuKt::ModsPage$lambda$15$0$2$0;
         var353 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var110);
         var10005 = var110;
      } else {
         var10005 = `it$ivxxxxxxx`;
      }

      var var259: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$this$forEach$iv` = PaddingKt.padding-VpY3zN4$default(
         ClickableKt.clickable-oSLSa3U$default(var343, var353, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var259, 15, null),
         Dp.constructor-impl((float)12),
         0.0F,
         2,
         null
      );
      var var281: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivxx` = BoxKt.maybeCachedBoxMeasurePolicy(var281, false);
      var78 = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivxx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `$this$forEach$iv`);
      `value$iv` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivxx` = 896 and var78 shl 6;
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

      `$this$Layout_u24lambda_u240$iv$ivxx` = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      `$changed$ivxx` = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      `$changedxxx` = 6 or 112 and 48 shr 6;
      var var321: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -595055277, "C683@25476L193:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         "Configs",
         null,
         TextSecondary,
         TextUnitKt.getSp(10),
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
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)), `$composer`, 6);
      `modifier$iv` = ScrollKt.horizontalScroll$default(
         SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
         false,
         null,
         false,
         14,
         null
      );
      var var213: androidx.compose.foundation.layout.Arrangement.Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)8)) as androidx.compose.foundation.layout.Arrangement.Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      `measurePolicy$ivx` = RowKt.rowMeasurePolicy(var213, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var50 = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
      `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivx` = 896 and var50 shl 6;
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      `$this$ModsPage_u24lambda_u2415_u242` = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -682408200, "C:OctoMenu.kt#jdtf6i");
      `$composer`.startReplaceGroup(-1268938971);
      ComposerKt.sourceInformation(`$composer`, "*697@25996L105,697@25961L140");

      for (Object element$ivx : var262) {
         var var282: java.lang.String = `element$ivx` as java.lang.String;
         var var346: java.lang.String = `element$ivx` as java.lang.String;
         var var354: Boolean = `element$ivx` as java.lang.String == ModsPage$lambda$6(`category$delegate`);
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -229151678, "CC(remember):OctoMenu.kt#9igjgp");
         var `invalid$ivx`: Boolean = `$composerx`.changed(var282);
         var `it$ivx`: Any = `$composerx`.rememberedValue();
         if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10002 = `it$ivx`;
         } else {
            var var303: Function0 = OctoMenuKt::ModsPage$lambda$15$1$0$0$0;
            var346 = var282;
            `$composerx`.updateRememberedValue(var303);
            var10002 = var303;
         }

         var `$composer$iv$iv$iv`: Function0 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         SaturnChip(var346, var354, `$composer$iv$iv$iv`, `$composerx`, 0);
      }

      `$composerx`.endReplaceGroup();
      ComposerKt.sourceInformationMarkerEnd(`$composerx`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)14)), `$composer`, 6);
      if (var162.isEmpty()) {
         `$composer`.startReplaceGroup(-870833267);
         ComposerKt.sourceInformation(`$composer`, "705@26210L271");
         `modifier$iv` = ColumnScope.weight$default(
            `$this$ModsPage_u24lambda_u2415`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         var var216: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var216, false);
         var50 = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
         `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
         `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
         `$changed$iv$iv$ivx` = 896 and var50 shl 6;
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
         `$changedxx` = 6 or 112 and 48 shr 6;
         var var248: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -251269358, "C706@26305L162:OctoMenu.kt#jdtf6i");
         TextKt.Text--4IGK_g(
            "No mods match “" + ModsPage$lambda$3(`category$delegate`) + "”",
            null,
            TextMuted,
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
            3456,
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
         `$composer`.startReplaceGroup(-870517005);
         ComposerKt.sourceInformation(`$composer`, "718@26775L153,713@26511L417");
         var var196: Fixed = new Fixed(3);
         var var215: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
         var var200: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var var202: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var var348: GridCells = var196 as GridCells;
         var351 = var215;
         var10002 = null;
         var10003 = null;
         var var359: Boolean = false;
         var10005 = var202 as androidx.compose.foundation.layout.Arrangement.Vertical;
         var var10006: androidx.compose.foundation.layout.Arrangement.Horizontal = var200 as androidx.compose.foundation.layout.Arrangement.Horizontal;
         var var10007: Any = null;
         var var10008: Boolean = false;
         var var10009: Any = null;
         var var10010: Any = null;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 803210983, "CC(remember):OctoMenu.kt#9igjgp");
         var `invalid$ivxxx`: Boolean = `$composer`.changedInstance(var162);
         var `it$ivx`: Any = `$composer`.rememberedValue();
         var var10011: Any;
         if (!`invalid$ivxxx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10011 = `it$ivx`;
         } else {
            var var122: Function1 = OctoMenuKt::ModsPage$lambda$15$3$0;
            var351 = var215;
            var10002 = null;
            var10003 = null;
            var359 = false;
            var10007 = null;
            var10008 = false;
            var10009 = null;
            var10010 = null;
            `$composer`.updateRememberedValue(var122);
            var10011 = var122;
         }

         var var206: Function1 = var10011 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         LazyGridDslKt.LazyVerticalGrid(
            var348,
            (Modifier)var351,
            (LazyGridState)var10002,
            (PaddingValues)var10003,
            var359,
            (androidx.compose.foundation.layout.Arrangement.Vertical)var10005,
            var10006,
            (FlingBehavior)var10007,
            var10008,
            (OverscrollEffect)var10009,
            (LazyLayoutCacheWindow)var10010,
            var206,
            `$composer`,
            1769520,
            0,
            1948
         );
         `$composer`.endReplaceGroup();
      }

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

   var var124: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var124 != null) {
      var124.updateScope(OctoMenuKt::ModsPage$lambda$16);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1990290662, startOffset = 27060, endOffset = 30759)
private fun SaturnModCard(module: Module, version: Int, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(-1990290662);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(SaturnModCard)N(module,version,onChanged)733@27249L39,734@27320L25,735@27363L172,740@27554L174,745@27755L39,746@27834L25,755@28309L178,759@28563L75,747@27864L2893:OctoMenu.kt#jdtf6i"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1990290662, `$dirty`, -1, "dev.octoclient.menu.SaturnModCard (OctoMenu.kt:729)");
      }

      var enabled: Boolean = module.isEnabled();
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1408873375, "CC(remember):OctoMenu.kt#9igjgp");
      var `gearHovered$delegate`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`gearHovered$delegate` === Composer.Companion.getEmpty()) {
         var var103: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var103);
         var10000 = var103;
      } else {
         var10000 = `gearHovered$delegate`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var94: State = HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6);
      var `hover$delegate`: State = AnimateAsStateKt.animateFloatAsState(
         if (SaturnModCard$lambda$1(var94)) 1.0F else 0.0F,
         AnimationSpecKt.tween$default(90, 0, EasingKt.getFastOutSlowInEasing(), 2, null) as AnimationSpec,
         0.0F,
         "modCardHover",
         null,
         `$composer`,
         3072,
         20
      );
      var var95: State = AnimateAsStateKt.animateFloatAsState(
         if (enabled) 1.0F else 0.0F,
         AnimationSpecKt.tween$default(220, 0, EasingKt.getFastOutSlowInEasing(), 2, null) as AnimationSpec,
         0.0F,
         "modCardActive",
         null,
         `$composer`,
         3072,
         20
      );
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1408857183, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var var115: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var115);
         var10000 = var115;
      } else {
         var10000 = `it$ivx`;
      }

      `gearHovered$delegate` = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `gearHovered$delegate` = HoverInteractionKt.collectIsHoveredAsState(`gearHovered$delegate` as InteractionSource, `$composer`, 6);
      var10000 = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU(
            SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), CARD_H),
            if (SaturnModCard$lambda$1(var94)) CardHover else CardBg,
            WIDGET_RADIUS as Shape
         ),
         Dp.constructor-impl((float)1),
         if (SaturnModCard$lambda$1(var94)) Rim else Color.copy-wmQWz5c$default(Rim, 0.1F, 0.0F, 0.0F, 0.0F, 14, null),
         WIDGET_RADIUS as Shape
      );
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1408839316, "CC(remember):OctoMenu.kt#9igjgp");
      var var107: Boolean = `$composer`.changedInstance(module);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      var var217: Any;
      if (!var107 && `it$ivxx` != Composer.Companion.getEmpty()) {
         var217 = `it$ivxx`;
      } else {
         var217 = OctoMenuKt::SaturnModCard$lambda$6$0;
         `$composer`.updateRememberedValue(var217);
         var217 = var217;
      }

      var var100: Function1 = var217 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = OnGloballyPositionedModifierKt.onGloballyPositioned((Modifier)var10000, var100);
      var217 = `hovered$delegate`;
      var var10002: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1408831291, "CC(remember):OctoMenu.kt#9igjgp");
      var107 = `$composer`.changedInstance(module) or (`$dirty` and 896) == 256;
      `it$ivxx` = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var107 && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivxx`;
      } else {
         var var92: Function0 = OctoMenuKt::SaturnModCard$lambda$7$0;
         var217 = `hovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var92);
         var10006 = var92;
      }

      var var101: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var102: Modifier = PaddingKt.padding-VpY3zN4$default(
         ClickableKt.clickable-O2vRcR0$default(
            (Modifier)var10000, (MutableInteractionSource)var217, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var101, 28, null
         ),
         PANEL_PAD,
         0.0F,
         2,
         null
      );
      var var109: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var120: MeasurePolicy = RowKt.rowMeasurePolicy(Arrangement.INSTANCE.getStart(), var109, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3);
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var102);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var120, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$SaturnModCard_u24lambda_u248`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`,
         -1022736286,
         "C766@28786L76,766@28756L106,773@29055L117,770@28958L512,785@29479L29,786@29517L572,812@30447L80,805@30124L560,819@30693L28,820@30730L21:OctoMenu.kt#jdtf6i"
      );
      var10000 = module.getName();
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1972655102, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changedInstance(module);
      var `$changed$ivx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `$changed$ivx` != Composer.Companion.getEmpty()) {
         var217 = `$changed$ivx`;
      } else {
         var217 = OctoMenuKt::SaturnModCard$lambda$8$0$0;
         `$composer`.updateRememberedValue(var217);
         var217 = var217;
      }

      var `$this$dp$iv`: Function1 = var217 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      EffectsKt.DisposableEffect(var10000, `$this$dp$iv`, `$composer`, 0);
      var10000 = SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)44));
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1972646453, "CC(remember):OctoMenu.kt#9igjgp");
      `invalid$ivx` = `$composer`.changed(var95);
      `$changed$ivx` = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `$changed$ivx` != Composer.Companion.getEmpty()) {
         var217 = `$changed$ivx`;
      } else {
         var217 = OctoMenuKt::SaturnModCard$lambda$8$1$0;
         `$composer`.updateRememberedValue(var217);
         var217 = var217;
      }

      `$this$dp$iv` = var217 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var154: Modifier = BackgroundKt.background-bw27NRU(
         GraphicsLayerModifierKt.graphicsLayer((Modifier)var10000, `$this$dp$iv`),
         Color.copy-wmQWz5c$default(Accent, 0.06F + 0.16F * SaturnModCard$lambda$3(var95), 0.0F, 0.0F, 0.0F, 14, null),
         WIDGET_RADIUS as Shape
      );
      var var121: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var121, false);
      var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var154);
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
      var `$this$SaturnModCard_u24lambda_u248_u245`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 522517135, "C783@29392L68:OctoMenu.kt#jdtf6i");
      NavGlyph-aM-cp0Q(
         moduleIcon(module), ColorKt.lerp-jxsXWHM(TextMuted, Accent, SaturnModCard$lambda$3(var95)), Dp.constructor-impl((float)22), `$composer`, 384, 0
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)12)), `$composer`, 6);
      var var156: Modifier = RowScope.weight$default(`$this$SaturnModCard_u24lambda_u248`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      `measurePolicy$ivx` = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      `$changed$iv$ivx` = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var156);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 0 shr 6;
      var var187: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1755796923, "C787@29559L255,795@29827L29,796@29869L210:OctoMenu.kt#jdtf6i");
      var10000 = module.getName();
      TextKt.Text--4IGK_g(
         (java.lang.String)var10000,
         null,
         TextPrimary,
         TextUnitKt.getSp(12),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)5)), `$composer`, 6);
      var10000 = module.getDescription();
      TextKt.Text--4IGK_g(
         (java.lang.String)var10000,
         null,
         TextMuted,
         TextUnitKt.getSp(10),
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
      var10000 = BackgroundKt.background-bw27NRU(
         SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)32)),
         if (SaturnModCard$lambda$5((State<java.lang.Boolean>)`gearHovered$delegate`))
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.08F, 0.0F, 0.0F, 0.0F, 14, null)
            else
            Color.Companion.getTransparent-0d7_KjU(),
         WIDGET_RADIUS as Shape
      );
      var217 = `gearHovered$delegate`;
      var10002 = null;
      var10003 = false;
      var10004 = null;
      var10005 = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1972601946, "CC(remember):OctoMenu.kt#9igjgp");
      `invalid$ivx` = `$composer`.changedInstance(module);
      `$changed$ivx` = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `$changed$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `$changed$ivx`;
      } else {
         var var85: Function0 = OctoMenuKt::SaturnModCard$lambda$8$4$0;
         var217 = `gearHovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var85);
         var10006 = var85;
      }

      var var158: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var159: Modifier = ClickableKt.clickable-O2vRcR0$default(
         (Modifier)var10000, (MutableInteractionSource)var217, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var158, 28, null
      );
      var121 = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var121, false);
      `$changed$iv$ivx` = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var159);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 48 shr 6;
      `$this$SaturnModCard_u24lambda_u248_u245` = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1328960543, "C817@30601L73:OctoMenu.kt#jdtf6i");
      NavGlyph-aM-cp0Q(
         NavIcon.SETTINGS,
         if (SaturnModCard$lambda$5((State<java.lang.Boolean>)`gearHovered$delegate`)) Accent else TextMuted,
         Dp.constructor-impl((float)17),
         `$composer`,
         390,
         0
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      SaturnSwitch(enabled, `$composer`, 0);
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

   var var216: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var216 != null) {
      var216.updateScope(OctoMenuKt::SaturnModCard$lambda$9);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1851884834, startOffset = 30862, endOffset = 30935)
private fun ModuleSettingsView(module: Module) {
   `$composer` = `$composer`.startRestartGroup(1851884834);
   ComposerKt.sourceInformation(`$composer`, "C(ModuleSettingsView)N(module)827@30907L26:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1851884834, `$dirty`, -1, "dev.octoclient.menu.ModuleSettingsView (OctoMenu.kt:826)");
      }

      ModuleSettingsMenuKt.MenuModuleSettings-rAjV9yQ(module, 0.0F, `$composer`, 14 and `$dirty`, 2);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var10000 != null) {
      var10000.updateScope(OctoMenuKt::ModuleSettingsView$lambda$0);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1946159736, startOffset = 31031, endOffset = 33479)
private fun SettingsPage() {
   `$composer` = `$composer`.startRestartGroup(1946159736);
   ComposerKt.sourceInformation(`$composer`, "C(SettingsPage)833@31074L64,835@31228L2249:OctoMenu.kt#jdtf6i");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1946159736, `$changed`, -1, "dev.octoclient.menu.SettingsPage (OctoMenu.kt:832)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1948733976, "CC(remember):OctoMenu.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var96: Any = SnapshotStateKt.mutableStateOf$default(ClientSettings.hudBackgroundStyle(), null, 2, null);
         `$composer`.updateRememberedValue(var96);
         var10000 = var96;
      } else {
         var10000 = `$composer$iv`;
      }

      var options: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var `background$delegate`: MutableState = options;
      var var91: java.util.List = CollectionsKt.listOf(new java.lang.String[]{"Clear", "Frosted Glass", "No Risk"});
      var var92: Modifier = PaddingKt.padding-3ABfNKs(SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), PANEL_PAD);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var92);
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
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$SettingsPage_u24lambda_u243`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`,
         -171322130,
         "C836@31288L158,842@31455L29,843@31493L142,848@31644L30,849@31683L188,856@31880L29,857@31918L167,863@32094L30,864@32133L303,872@32445L30,873@32484L987:OctoMenu.kt#jdtf6i"
      );
      TextKt.Text--4IGK_g(
         "HUD Settings",
         null,
         TextPrimary,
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
         200070,
         0,
         131026
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "Only the options that change the in-game HUD",
         null,
         TextMuted,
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
         3462,
         0,
         131058
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)18)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "BACKGROUND",
         null,
         TextMuted,
         TextUnitKt.getSp(10),
         null,
         FontWeight.Companion.getSemiBold(),
         null,
         TextUnitKt.getSp(1),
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
         12782982,
         0,
         130898
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "Behind every HUD module",
         null,
         TextPrimary,
         TextUnitKt.getSp(12),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      var var110: androidx.compose.foundation.layout.Arrangement.Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)8)) as androidx.compose.foundation.layout.Arrangement.Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var101: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(var110, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var101);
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
      var `$changedxx`: Int = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      var `$this$SettingsPage_u24lambda_u243_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -713098958, "C:OctoMenu.kt#jdtf6i");
      `$composer`.startReplaceGroup(1362470377);
      ComposerKt.sourceInformation(`$composer`, "*866@32288L124,866@32247L165");

      var `$composer$ivx`: java.lang.Iterable;
      for (Object element$iv : $composer$ivx) {
         var `verticalArrangement$iv`: java.lang.String = `modifier$iv` as java.lang.String;
         var10000 = `modifier$iv` as java.lang.String;
         var var10001: Boolean = SettingsPage$lambda$1(`background$delegate`) == `modifier$iv` as java.lang.String;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -2030958658, "CC(remember):OctoMenu.kt#9igjgp");
         var `modifier$iv$iv`: Boolean = `$composerx`.changed(`verticalArrangement$iv`);
         var `it$ivx`: Any = `$composerx`.rememberedValue();
         var var10002: Any;
         if (!`modifier$iv$iv` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10002 = `it$ivx`;
         } else {
            var `materialized$iv$ivxx`: Function0 = OctoMenuKt::SettingsPage$lambda$3$0$0$0$0;
            var10000 = `verticalArrangement$iv`;
            `$composerx`.updateRememberedValue(`materialized$iv$ivxx`);
            var10002 = `materialized$iv$ivxx`;
         }

         var `$composer$iv$iv$iv`: Function0 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         SaturnChip((java.lang.String)var10000, var10001, `$composer$iv$iv$iv`, `$composerx`, 0);
      }

      `$composerx`.endReplaceGroup();
      ComposerKt.sourceInformationMarkerEnd(`$composerx`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)18)), `$composer`, 6);
      var101 = PaddingKt.padding-3ABfNKs(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU(
               SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
               Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.04F, 0.0F, 0.0F, 0.0F, 14, null),
               WIDGET_RADIUS as Shape
            ),
            Dp.constructor-impl((float)1),
            Color.copy-wmQWz5c$default(Rim, 0.5F, 0.0F, 0.0F, 0.0F, 14, null),
            WIDGET_RADIUS as Shape
         ),
         Dp.constructor-impl((float)14)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      `$changed$iv$ivx` = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var101);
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
      `$changedxx` = 6 or 112 and 6 shr 6;
      var var133: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1140597823, "C880@32743L718:OctoMenu.kt#jdtf6i");
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `modifier$ivx`: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivxx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var var140: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
      var `factory$iv$iv$ivxx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivxx`: Int = 896 and var140 shl 6;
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
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$SettingsPage_u24lambda_u243_u241_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1796364462, "C881@32768L261,887@33046L29,888@33092L355:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         if (SettingsPage$lambda$1(`background$delegate`) == "Frosted Glass") "Frosted Glass" else "Clear",
         null,
         TextPrimary,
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
         200064,
         0,
         131026
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)3)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         if (SettingsPage$lambda$1(`background$delegate`) == "Frosted Glass")
            "HUD panels blur the world behind them."
            else
            "HUD panels stay fully transparent.",
         null,
         TextMuted,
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
         3456,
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

   var var153: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var153 != null) {
      var153.updateScope(OctoMenuKt::SettingsPage$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -982421492, startOffset = 33583, endOffset = 34804)
private fun SaturnChip(label: String, selected: Boolean, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(-982421492);
   ComposerKt.sourceInformation(
      `$composer`, "C(SaturnChip)N(label,selected,onClick)905@33677L39,906@33748L25,907@33792L178,928@34508L13,912@33975L827:OctoMenu.kt#jdtf6i"
   );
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
         ComposerKt.traceEventStart(-982421492, `$dirty`, -1, "dev.octoclient.menu.SaturnChip (OctoMenu.kt:904)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 785754355, "CC(remember):OctoMenu.kt#9igjgp");
      var `propagateMinConstraints$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`propagateMinConstraints$iv` === Composer.Companion.getEmpty()) {
         var var58: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var58);
         var10000 = var58;
      } else {
         var10000 = `propagateMinConstraints$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var45: State = HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6);
      var `active$delegate`: State = AnimateAsStateKt.animateFloatAsState(
         if (selected) 1.0F else 0.0F,
         AnimationSpecKt.tween$default(160, 0, EasingKt.getFastOutSlowInEasing(), 2, null) as AnimationSpec,
         0.0F,
         "saturnChipActive",
         null,
         `$composer`,
         3072,
         20
      );
      var10000 = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU(
            SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)28)),
            ColorKt.lerp-jxsXWHM(
               if (SaturnChip$lambda$1(var45))
                  Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.1F, 0.0F, 0.0F, 0.0F, 14, null)
                  else
                  Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.05F, 0.0F, 0.0F, 0.0F, 14, null),
               Accent,
               SaturnChip$lambda$2(`active$delegate`)
            ),
            RoundedCornerShapeKt.getCircleShape() as Shape
         ),
         Dp.constructor-impl((float)1),
         if (selected) Accent else Rim,
         RoundedCornerShapeKt.getCircleShape() as Shape
      );
      var var10001: MutableInteractionSource = `hovered$delegate`;
      var var10002: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 785780921, "CC(remember):OctoMenu.kt#9igjgp");
      var var55: Boolean = (`$dirty` and 896) == 256;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var55 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var43: Function0 = OctoMenuKt::SaturnChip$lambda$3$0;
         var10001 = `hovered$delegate`;
         var10002 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var43);
         var10006 = var43;
      }

      var var48: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var50: Modifier = PaddingKt.padding-VpY3zN4$default(
         ClickableKt.clickable-O2vRcR0$default(
            (Modifier)var10000, var10001, (Indication)var10002, var10003, (java.lang.String)var10004, (Role)var10005, var48, 28, null
         ),
         Dp.constructor-impl((float)14),
         0.0F,
         2,
         null
      );
      var var54: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var var62: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var54, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var50);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var62, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$SaturnChip_u24lambda_u244`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2027489861, "C932@34624L172:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         label,
         null,
         ColorKt.lerp-jxsXWHM(TextPrimary, AccentInk, SaturnChip$lambda$2(`active$delegate`)),
         TextUnitKt.getSp(10),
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

   var var67: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var67 != null) {
      var67.updateScope(OctoMenuKt::SaturnChip$lambda$5);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1470535939, startOffset = 34893, endOffset = 35633)
internal fun SaturnSwitch(enabled: Boolean) {
   `$composer` = `$composer`.startRestartGroup(-1470535939);
   ComposerKt.sourceInformation(`$composer`, "C(SaturnSwitch)N(enabled)944@34947L177,949@35129L502:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(enabled)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1470535939, `$dirty`, -1, "dev.octoclient.menu.SaturnSwitch (OctoMenu.kt:943)");
      }

      var `slide$delegate`: State = AnimateAsStateKt.animateFloatAsState(
         if (enabled) 1.0F else 0.0F,
         AnimationSpecKt.tween$default(180, 0, EasingKt.getFastOutSlowInEasing(), 2, null) as AnimationSpec,
         0.0F,
         "saturnSwitchKnob",
         null,
         `$composer`,
         3072,
         20
      );
      var var37: Modifier = BackgroundKt.background-bw27NRU(
         SizeKt.height-3ABfNKs(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)42)), Dp.constructor-impl((float)24)),
         if (enabled) Accent else Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.16F, 0.0F, 0.0F, 0.0F, 14, null),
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
      var `$this$SaturnSwitch_u24lambda_u241`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1139632719, "C958@35372L253:OctoMenu.kt#jdtf6i");
      BoxKt.Box(
         BackgroundKt.background-bw27NRU(
            SizeKt.size-3ABfNKs(
               OffsetKt.offset-VpY3zN4$default(
                  PaddingKt.padding-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)3)),
                  Dp.constructor-impl(18.0F * SaturnSwitch$lambda$0(`slide$delegate`) + 0.0F),
                  0.0F,
                  2,
                  null
               ),
               Dp.constructor-impl((float)18)
            ),
            if (enabled) AccentInk else Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.8F, 0.0F, 0.0F, 0.0F, 14, null),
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
      var48.updateScope(OctoMenuKt::SaturnSwitch$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 244267851, startOffset = 35748, endOffset = 38339)
private fun SecretPage() {
   `$composer` = `$composer`.startRestartGroup(244267851);
   ComposerKt.sourceInformation(`$composer`, "C(SecretPage)971@35786L33,972@35837L31,973@35883L78,974@35980L345,985@36330L2007:OctoMenu.kt#jdtf6i");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(244267851, `$changed`, -1, "dev.octoclient.menu.SecretPage (OctoMenu.kt:970)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -1481795220, "CC(remember):OctoMenu.kt#9igjgp");
      var `verticalArrangement$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`verticalArrangement$iv` === Composer.Companion.getEmpty()) {
         var var127: Any = SnapshotIntStateKt.mutableIntStateOf(0);
         `$composer`.updateRememberedValue(var127);
         var10000 = (java.lang.String)var127;
      } else {
         var10000 = (java.lang.String)`verticalArrangement$iv`;
      }

      var `query$delegate`: MutableIntState = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1481793590, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var var130: Any = SnapshotStateKt.mutableStateOf$default("", null, 2, null);
         `$composer`.updateRememberedValue(var130);
         var10000 = var130;
      } else {
         var10000 = `it$ivx`;
      }

      var all: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var114: Int = SecretPage$lambda$1(`query$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1481792071, "CC(remember):OctoMenu.kt#9igjgp");
      var var124: Boolean = `$composer`.changed(var114);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (!var124 && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxx`;
      } else {
         var var136: Any = ModuleManager.get().getByCategory(ModuleCategory.SECRET);
         `$composer`.updateRememberedValue(var136);
         var10000 = var136;
      }

      var var117: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var118: Int = SecretPage$lambda$1(`query$delegate`);
      `verticalArrangement$iv` = SecretPage$lambda$4(all);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1481788700, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(var118) or `$composer`.changed(`verticalArrangement$iv`);
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivxxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxxx`;
      } else {
         var `$composer$iv$iv`: java.lang.String = StringsKt.trim(SecretPage$lambda$4(all)).toString();
         var10000 = Locale.ROOT;
         var10000 = `$composer$iv$iv`.toLowerCase((Locale)var10000);
         var `$changed$iv$iv`: java.lang.String = (java.lang.String)var10000;
         if ((var10000 as java.lang.CharSequence).length() == 0) {
            var10000 = var117;
         } else {
            var var139: java.lang.Iterable = var117;
            var `localMap$iv$iv`: java.util.Collection = new ArrayList();

            for (Object element$iv$iv : $this$filter$iv) {
               label134: {
                  var `$changed$iv$iv$iv`: Module = `$composer$iv$iv$iv` as Module;
                  var10000 = (`$composer$iv$iv$iv` as Module).getName();
                  var var215: Locale = Locale.ROOT;
                  var10000 = var10000.toLowerCase(var215);
                  if (!StringsKt.contains$default(var10000, `$changed$iv$iv`, false, 2, null)) {
                     var10000 = `$changed$iv$iv$iv`.getDescription();
                     var var218: Locale = Locale.ROOT;
                     var10000 = var10000.toLowerCase(var218);
                     if (!StringsKt.contains$default(var10000, `$changed$iv$iv`, false, 2, null)) {
                        var220 = false;
                        break label134;
                     }
                  }

                  var220 = true;
               }

               if (var220) {
                  `localMap$iv$iv`.add(`$composer$iv$iv$iv`);
               }
            }

            var10000 = `localMap$iv$iv` as java.util.List;
         }

         `$composer`.updateRememberedValue(var10000);
         var10000 = var10000;
      }

      `it$ivx` = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var119: Modifier = PaddingKt.padding-3ABfNKs(SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), PANEL_PAD);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      `it$ivxxx` = ColumnKt.columnMeasurePolicy(Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3);
      var var140: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var var142: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var var143: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var119);
      var var144: Function0 = ComposeUiNode.Companion.getConstructor();
      var var145: Int = 896 and var140 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(var144);
      } else {
         `$composer`.useNode();
      }

      var var148: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(var148, `it$ivxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(var148, var142, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(var148, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(var148, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(var148, var143, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and var145 shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$SecretPage_u24lambda_u248`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -2029994899, "C986@36390L1072,1014@37471L30:OctoMenu.kt#jdtf6i");
      var `modifier$iv`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `propagateMinConstraints$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `invalid$iv`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `propagateMinConstraints$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var var44: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
      var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$iv`: Int = 896 and var44 shl 6;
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

      var `$this$Layout_u24lambda_u240$iv$ivx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `invalid$iv`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 390 shr 6;
      var `$this$SecretPage_u24lambda_u248_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -649580653, "C987@36481L665,1005@37159L293:OctoMenu.kt#jdtf6i");
      var `modifier$ivx`: Modifier = RowScope.weight$default(`$this$SecretPage_u24lambda_u248_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
      var `factory$iv$iv$ivx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivx`: Int = 896 and `$changed$iv$iv` shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$SecretPage_u24lambda_u248_u240_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1705017845, "C988@36527L189,994@36733L29,995@36779L353:OctoMenu.kt#jdtf6i");
      TextKt.Text--4IGK_g(
         "???",
         null,
         TextPrimary,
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
         200070,
         0,
         131026
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         if (StringsKt.isBlank(SecretPage$lambda$4(all))) var117.size() + " hidden modules" else `it$ivx`.size() + " of " + var117.size() + " hidden modules",
         null,
         TextMuted,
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
         3456,
         0,
         131058
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `modifier$ivx` = SizeKt.height-3ABfNKs(
         SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)240)), Dp.constructor-impl((float)36)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      `$changed$iv$iv` = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivxx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
      `factory$iv$iv$ivx` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivx` = 896 and `$changed$iv$iv` shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      `$changed$ivxx` = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      `$changedxxx` = 6 or 112 and 6 shr 6;
      var var206: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1997283907, "C1008@37303L14,1006@37219L219:OctoMenu.kt#jdtf6i");
      var10000 = SecretPage$lambda$4(all);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -895710023, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$ivxxxx`: Any = `$composer`.rememberedValue();
      var var229: Any;
      if (`it$ivxxxx` === Composer.Companion.getEmpty()) {
         var229 = OctoMenuKt::SecretPage$lambda$8$0$1$0$0;
         `$composer`.updateRememberedValue(var229);
         var229 = var229;
      } else {
         var229 = `it$ivxxxx`;
      }

      var var98: Function1 = var229 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SearchFieldKt.SearchField(
         var10000,
         var98,
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         "Search ???",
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)), `$composer`, 6);
      if (`it$ivx`.isEmpty()) {
         `$composer`.startReplaceGroup(-2028910334);
         ComposerKt.sourceInformation(`$composer`, "1016@37547L327");
         `modifier$iv` = ColumnScope.weight$default(
            `$this$SecretPage_u24lambda_u248`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         var var164: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         `invalid$iv` = BoxKt.maybeCachedBoxMeasurePolicy(var164, false);
         var44 = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
         `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
         `factory$iv$iv$iv` = ComposeUiNode.Companion.getConstructor();
         `$changed$iv$iv$iv` = 896 and var44 shl 6;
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

         `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `invalid$iv`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         `$changed$ivx` = 14 and `$changed$iv$iv$iv` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         `$changedxx` = 6 or 112 and 48 shr 6;
         var var181: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1557905863, "C1017@37642L218:OctoMenu.kt#jdtf6i");
         TextKt.Text--4IGK_g(
            if (StringsKt.isBlank(SecretPage$lambda$4(all))) "No hidden modules" else "No hidden modules match “" + SecretPage$lambda$4(all) + "”",
            null,
            TextMuted,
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
            3456,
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
         `$composer`.startReplaceGroup(-2028540256);
         ComposerKt.sourceInformation(`$composer`, "1029@38168L153,1024@37904L417");
         var var151: Fixed = new Fixed(3);
         var var163: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
         var var153: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var var155: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var var227: GridCells = var151 as GridCells;
         var229 = var163;
         var var10002: Any = null;
         var var10003: Any = null;
         var var10004: Boolean = false;
         var var10005: androidx.compose.foundation.layout.Arrangement.Vertical = var155 as androidx.compose.foundation.layout.Arrangement.Vertical;
         var var10006: androidx.compose.foundation.layout.Arrangement.Horizontal = var153 as androidx.compose.foundation.layout.Arrangement.Horizontal;
         var var10007: Any = null;
         var var10008: Boolean = false;
         var var10009: Any = null;
         var var10010: Any = null;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 488760730, "CC(remember):OctoMenu.kt#9igjgp");
         var `invalid$ivxx`: Boolean = `$composer`.changedInstance(`it$ivx`);
         var `it$ivx`: Any = `$composer`.rememberedValue();
         var var10011: Any;
         if (!`invalid$ivxx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10011 = `it$ivx`;
         } else {
            var var110: Function1 = OctoMenuKt::SecretPage$lambda$8$2$0;
            var229 = var163;
            var10002 = null;
            var10003 = null;
            var10004 = false;
            var10007 = null;
            var10008 = false;
            var10009 = null;
            var10010 = null;
            `$composer`.updateRememberedValue(var110);
            var10011 = var110;
         }

         var var158: Function1 = var10011 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         LazyGridDslKt.LazyVerticalGrid(
            var227,
            (Modifier)var229,
            (LazyGridState)var10002,
            (PaddingValues)var10003,
            var10004,
            var10005,
            var10006,
            (FlingBehavior)var10007,
            var10008,
            (OverscrollEffect)var10009,
            (LazyLayoutCacheWindow)var10010,
            var158,
            `$composer`,
            1769520,
            0,
            1948
         );
         `$composer`.endReplaceGroup();
      }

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

   var var228: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var228 != null) {
      var228.updateScope(OctoMenuKt::SecretPage$lambda$9);
   }
}

private fun moduleChips(): List<String> {
   var var10000: java.util.List = ModuleManager.get().getModules();
   var chips: java.lang.Iterable = var10000;
   var `$this$any$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : chips) {
      if ((`element$iv` as Module).getCategory() != ModuleCategory.SECRET && (`element$iv` as Module).getCategory() != ModuleCategory.SETTINGS) {
         `$this$any$iv`.add(`element$iv`);
      }
   }

   var modules: java.util.List = `$this$any$iv` as java.util.List;
   var var10: java.util.List = CollectionsKt.mutableListOf(new java.lang.String[]{"All"});

   for (MenuTab tab : MenuTab.getEntries()) {
      var var15: java.lang.Iterable = modules;
      var var27: Boolean;
      if (modules is java.util.Collection && (modules as java.util.Collection).isEmpty()) {
         var27 = false;
      } else {
         label92: {
            for (Object element$iv : $this$any$iv) {
               var var23: Module = var21 as Module;
               if (MenuTabsKt.tabOf(var23) === source) {
                  var27 = true;
                  break label92;
               }
            }

            var27 = false;
         }
      }

      if (var27) {
         var10.add(source.getTitle());
      }
   }

   for (java.lang.String source : MODULE_SOURCES) {
      var `$this$any$ivx`: java.lang.Iterable = modules;
      var var28: Boolean;
      if (modules is java.util.Collection && (modules as java.util.Collection).isEmpty()) {
         var28 = false;
      } else {
         var var20: java.util.Iterator = `$this$any$ivx`.iterator();

         while (true) {
            if (!var20.hasNext()) {
               var28 = false;
               break;
            }

            var var24: Module = var20.next() as Module;
            if (moduleSource(var24) == var14) {
               var28 = true;
               break;
            }
         }
      }

      if (var28) {
         var10.add(var14);
      }
   }

   return var10;
}

private fun moduleSource(module: Module): String? {
   if (module is JoruAdapter) {
      return "Joru";
   } else if (module is MeteorAdapter) {
      var delegate: java.lang.String = (module as MeteorAdapter).delegate().getClass().getName();
      return if (StringsKt.startsWith$default(delegate, "com.nnpg.glazed.", false, 2, null))
         "Glazed"
         else
         (if (StringsKt.startsWith$default(delegate, "anticope.rejects.", false, 2, null)) "Rejects" else "Meteor");
   } else {
      return null;
   }
}

private fun modulePool(category: String): List<Module> {
   var modules: java.util.List = ModuleManager.get().getModules();
   if (!(category == "All")) {
      var var20: java.util.Iterator = (MenuTab.getEntries() as java.lang.Iterable).iterator();

      var var10000: Any;
      while (true) {
         if (var20.hasNext()) {
            var var21: Any = var20.next();
            if (!((var21 as MenuTab).getTitle() == category)) {
               continue;
            }

            var10000 = (java.util.List)var21;
            break;
         }

         var10000 = null;
         break;
      }

      var var12: MenuTab = var10000 as MenuTab;
      if (var10000 as MenuTab != null) {
         if (var12 === MenuTab.SKIN) {
            var var15: java.lang.Iterable = modules;
            var var23: java.util.Collection = new ArrayList();

            for (Object element$iv$iv : $this$filter$iv) {
               if ((var34 as Module).getCategory() === ModuleCategory.COSMETICS) {
                  var23.add(var34);
               }
            }

            var10000 = var23 as java.util.List;
         } else {
            var var16: java.lang.Iterable = modules;
            var var24: java.util.Collection = new ArrayList();

            for (Object element$iv$ivx : $this$filter$iv) {
               label66: {
                  var var38: Module = `element$iv$ivx` as Module;
                  if ((`element$iv$ivx` as Module).getCategory() != ModuleCategory.COSMETICS
                     && (`element$iv$ivx` as Module).getCategory() != ModuleCategory.SECRET
                     && (`element$iv$ivx` as Module).getCategory() != ModuleCategory.SETTINGS) {
                     if (MenuTabsKt.tabOf(var38) === var12) {
                        var43 = true;
                        break label66;
                     }
                  }

                  var43 = false;
               }

               if (var43) {
                  var24.add(`element$iv$ivx`);
               }
            }

            var10000 = var24 as java.util.List;
         }

         return var10000;
      } else {
         var var14: java.lang.Iterable = modules;
         var var22: java.util.Collection = new ArrayList();

         for (Object element$iv$ivx : $this$filter$iv) {
            label89: {
               var var36: Module = `element$iv$ivx` as Module;
               if ((`element$iv$ivx` as Module).getCategory() != ModuleCategory.SECRET && (`element$iv$ivx` as Module).getCategory() != ModuleCategory.SETTINGS
                  )
                {
                  if (moduleSource(var36) == category) {
                     var41 = true;
                     break label89;
                  }
               }

               var41 = false;
            }

            if (var41) {
               var22.add(`element$iv$ivx`);
            }
         }

         return var22 as java.util.List<Module>;
      }
   } else {
      var `$this$filter$iv`: java.lang.Iterable = modules;
      var `destination$iv$iv`: java.util.Collection = new ArrayList();

      for (Object element$iv$ivx : $this$filter$iv) {
         if ((`element$iv$ivx` as Module).getCategory() != ModuleCategory.COSMETICS
            && (`element$iv$ivx` as Module).getCategory() != ModuleCategory.SECRET
            && (`element$iv$ivx` as Module).getCategory() != ModuleCategory.SETTINGS) {
            `destination$iv$iv`.add(`element$iv$ivx`);
         }
      }

      return `destination$iv$iv` as java.util.List<Module>;
   }
}

private fun modulesIn(category: String, query: String): List<Module> {
   var `$this$filter$iv`: java.lang.String = StringsKt.trim(query).toString();
   var var10000: Locale = Locale.ROOT;
   var var16: java.lang.String = `$this$filter$iv`.toLowerCase(var10000);
   var needle: java.lang.String = var16;
   var var13: java.lang.Iterable = modulePool(category);
   var `destination$iv$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : var13) {
      label26: {
         var it: Module = `element$iv$iv` as Module;
         if (needle.length() != 0) {
            var var17: java.lang.String = it.getName();
            var10000 = Locale.ROOT;
            var var19: java.lang.String = var17.toLowerCase(var10000);
            if (!StringsKt.contains$default(var19, needle, false, 2, null)) {
               var var20: java.lang.String = it.getDescription();
               var10000 = Locale.ROOT;
               var var22: java.lang.String = var20.toLowerCase(var10000);
               if (!StringsKt.contains$default(var22, needle, false, 2, null)) {
                  var23 = false;
                  break label26;
               }
            }
         }

         var23 = true;
      }

      if (var23) {
         `destination$iv$iv`.add(`element$iv$iv`);
      }
   }

   return CollectionsKt.sortedWith(
      `destination$iv$iv` as java.util.List, ComparisonsKt.compareBy(new Function1[]{OctoMenuKt::modulesIn$lambda$1, OctoMenuKt::modulesIn$lambda$2})
   );
}

private fun moduleIcon(module: Module): NavIcon {
   var var2: java.lang.String = module.getName() + " " + module.getDescription();
   var var10000: Locale = Locale.ROOT;
   var var16: java.lang.String = var2.toLowerCase(var10000);
   var haystack: java.lang.String = var16;
   var var5: java.util.Iterator = ICON_RULES.iterator();

   while (true) {
      if (!var5.hasNext()) {
         var10000 = null;
         break;
      }

      var `element$iv`: Any = var5.next();
      var `$this$any$iv`: java.lang.Iterable = (`element$iv` as Pair).component2() as java.util.List;
      var var17: Boolean;
      if (`$this$any$iv` is java.util.Collection && (`$this$any$iv` as java.util.Collection).isEmpty()) {
         var17 = false;
      } else {
         var var12: java.util.Iterator = `$this$any$iv`.iterator();

         while (true) {
            if (!var12.hasNext()) {
               var17 = false;
               break;
            }

            if (StringsKt.contains$default(haystack, var12.next() as java.lang.String, false, 2, null)) {
               var17 = true;
               break;
            }
         }
      }

      if (var17) {
         var10000 = (Locale)`element$iv`;
         break;
      }
   }

   var var19: Pair = var10000 as Pair;
   if (var10000 as Pair != null) {
      var var20: NavIcon = var19.getFirst() as NavIcon;
      if (var20 != null) {
         return var20;
      }
   }

   return iconOf(MenuTabsKt.tabOf(module));
}

private fun iconOf(tab: MenuTab): NavIcon {
   var var10000: NavIcon;
   switch (OctoMenuKt.WhenMappings.$EnumSwitchMapping$0[tab.ordinal()]) {
      case 1:
         var10000 = NavIcon.COMBAT;
         break;
      case 2:
         var10000 = NavIcon.MOVEMENT;
         break;
      case 3:
         var10000 = NavIcon.VISUALS;
         break;
      case 4:
         var10000 = NavIcon.PLAYER;
         break;
      case 5:
         var10000 = NavIcon.WORLD;
         break;
      case 6:
         var10000 = NavIcon.HUD;
         break;
      case 7:
         var10000 = NavIcon.SKIN;
         break;
      default:
         throw new NoWhenBranchMatchedException();
   }

   return var10000;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 898056870, startOffset = 44409, endOffset = 58783)
private fun NavGlyph(icon: NavIcon, tint: Color, size: Dp) {
   `$composer` = `$composer`.startRestartGroup(898056870);
   ComposerKt.sourceInformation(
      `$composer`, "C(NavGlyph)N(icon,tint:c#ui.graphics.Color,size:c#ui.unit.Dp)1174@44502L14279,1174@44474L14307:OctoMenu.kt#jdtf6i"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(icon.ordinal())) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(tint)) 32 else 16;
   }

   if ((var6 and 4) != 0) {
      `$dirty` |= 384;
   } else if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(size)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if ((var6 and 4) != 0) {
         size = Dp.constructor-impl((float)14);
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(898056870, `$dirty`, -1, "dev.octoclient.menu.NavGlyph (OctoMenu.kt:1173)");
      }

      var var10000: Modifier = SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, size);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -255757171, "CC(remember):OctoMenu.kt#9igjgp");
      var `invalid$iv`: Boolean = (`$dirty` and 14) == 4 or (`$dirty` and 112) == 32;
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var20: Any;
      if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
         var20 = `it$iv`;
      } else {
         var20 = OctoMenuKt::NavGlyph_aM_cp0Q$lambda$0$0;
         `$composer`.updateRememberedValue(var20);
         var20 = var20;
      }

      var var18: Function1 = var20 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas(var10000, var18, `$composer`, 0);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var19: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var19 != null) {
      var19.updateScope(OctoMenuKt::NavGlyph_aM_cp0Q$lambda$1);
   }
}

fun `RailButton$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `ModsPage$lambda$3`(`$query$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$query$delegate` as State).getValue() as java.lang.String;
}

fun `ModsPage$lambda$4`(`$query$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$query$delegate`.setValue(var1);
}

fun `ModsPage$lambda$6`(`$category$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$category$delegate` as State).getValue() as java.lang.String;
}

fun `ModsPage$lambda$7`(`$category$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$category$delegate`.setValue(var1);
}

fun `ModsPage$lambda$9`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `ModsPage$lambda$10`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `SaturnModCard$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `SaturnModCard$lambda$2`(`$hover$delegate`: State<java.lang.Float>): Float {
   return (`$hover$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `SaturnModCard$lambda$3`(`$active$delegate`: State<java.lang.Float>): Float {
   return (`$active$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `SaturnModCard$lambda$5`(`$gearHovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$gearHovered$delegate`.getValue() as java.lang.Boolean;
}

fun `SettingsPage$lambda$1`(`$background$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$background$delegate` as State).getValue() as java.lang.String;
}

fun `SettingsPage$lambda$2`(`$background$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$background$delegate`.setValue(var1);
}

fun `SaturnChip$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `SaturnChip$lambda$2`(`$active$delegate`: State<java.lang.Float>): Float {
   return (`$active$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `SaturnSwitch$lambda$0`(`$slide$delegate`: State<java.lang.Float>): Float {
   return (`$slide$delegate`.getValue() as java.lang.Number).floatValue();
}

fun `SecretPage$lambda$1`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `SecretPage$lambda$2`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `SecretPage$lambda$4`(`$query$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$query$delegate` as State).getValue() as java.lang.String;
}

fun `SecretPage$lambda$5`(`$query$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$query$delegate`.setValue(var1);
}

fun `OctoMenu$lambda$4$0`(`$openValue`: Float, `$openScale`: Float, `$this$graphicsLayer`: GraphicsLayerScope): Unit {
   `$this$graphicsLayer`.setAlpha(`$openValue`);
   `$this$graphicsLayer`.setScaleX(`$openScale`);
   `$this$graphicsLayer`.setScaleY(`$openScale`);
   `$this$graphicsLayer`.setTransformOrigin-__ExYCQ(TransformOrigin.Companion.getCenter-SzJe1aQ());
   return Unit.INSTANCE;
}

fun `OctoMenu$lambda$5$0`(`$pageValue`: Float, `$this$graphicsLayer`: GraphicsLayerScope): Unit {
   `$this$graphicsLayer`.setAlpha(`$pageValue`);
   `$this$graphicsLayer`.setTranslationY((1.0F - `$pageValue`) * 14.0F);
   `$this$graphicsLayer`.setTranslationX((1.0F - `$pageValue`) * 18.0F);
   `$this$graphicsLayer`.setScaleX(0.985F + 0.015F * `$pageValue`);
   `$this$graphicsLayer`.setScaleY(0.985F + 0.015F * `$pageValue`);
   `$this$graphicsLayer`.setTransformOrigin-__ExYCQ(TransformOrigin.Companion.getCenter-SzJe1aQ());
   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 716557778, startOffset = 17077, endOffset = 19121)
fun `OctoMenu$lambda$6`(
   `$widthFraction`: Float,
   `$heightFraction`: Float,
   `$openLayer`: Modifier,
   `$page`: MenuPage,
   `$pageLayer`: Modifier,
   `$this$BoxWithConstraints`: BoxWithConstraintsScope,
   `$composer`: Composer,
   `$changed`: Int
): Unit {
   ComposerKt.sourceInformation(`$composer`, "C471@17454L1661:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(`$this$BoxWithConstraints`)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(716557778, `$dirty`, -1, "dev.octoclient.menu.OctoMenu.<anonymous> (OctoMenu.kt:469)");
      }

      var panelWidth: Float = smallerOf-YgX7TsA(
         PANEL_MAX_W,
         Dp.constructor-impl(
            Dp.constructor-impl(`$this$BoxWithConstraints`.getMaxWidth-D9Ej5fM() - Dp.constructor-impl(SCREEN_MARGIN * (float)2 + 0.0F) + 0.0F)
                  * `$widthFraction`
               + 0.0F
         )
      );
      var var152: Float = smallerOf-YgX7TsA(
         PANEL_MAX_H,
         Dp.constructor-impl(
            Dp.constructor-impl(`$this$BoxWithConstraints`.getMaxHeight-D9Ej5fM() - Dp.constructor-impl(SCREEN_MARGIN * (float)2 + 0.0F) + 0.0F)
                  * `$heightFraction`
               + 0.0F
         )
      );
      var var156: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var var161: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var161, false);
      var `$changed$iv$iv`: Int = 112 and 54 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var156);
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
      var `$changedx`: Int = 6 or 112 and 54 shr 6;
      var `$this$OctoMenu_u24lambda_u246_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 674530631, "C472@17533L1169,499@18792L313:OctoMenu.kt#jdtf6i");
      var `$this$dp$iv`: Modifier = SizeKt.height-3ABfNKs(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, panelWidth), var152).then(`$openLayer`);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), Alignment.Companion.getTop(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `$this$dp$iv`);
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
      var `$changedxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$OctoMenu_u24lambda_u246_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -829725958, "C473@17619L14,474@17650L33,475@17700L988:OctoMenu.kt#jdtf6i");
      OctoRail(`$page`, `$composer`, 0);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, PANEL_GAP), `$composer`, 6);
      var var168: Modifier = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.fillMaxHeight$default(
                  RowScope.weight$default(`$this$OctoMenu_u24lambda_u246_u240_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null), 0.0F, 1, null
               ),
               PANEL_RADIUS as Shape
            ),
            PanelBg,
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)1),
         Rim,
         PANEL_RADIUS as Shape
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      var `$changed$iv$ivxx`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var168);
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
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$OctoMenu_u24lambda_u246_u240_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -2104688832, "C483@17997L673:OctoMenu.kt#jdtf6i");
      var `modifier$iv`: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null).then(`$pageLayer`);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivxxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
      var `$changed$iv$ivxxx`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
      var `factory$iv$iv$ivxxx`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivxxx`: Int = 896 and `$changed$iv$ivxxx` shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(`factory$iv$iv$ivxxx`);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$ivxxx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `measurePolicy$ivxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `localMap$iv$ivxxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `compositeKeyHash$iv$ivxxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `materialized$iv$ivxxx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxxx`: Int = 14 and `$changed$iv$iv$ivxxx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxxxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$OctoMenu_u24lambda_u246_u240_u240_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1806011094, "C:OctoMenu.kt#jdtf6i");
      switch (SwitchBootstraps.typeSwitch<"typeSwitch",MenuPage.Cosmetics,MenuPage.Settings,MenuPage.Configs,MenuPage.Secret>($page, 0)) {
         case 0:
            `$composer`.startReplaceGroup(-1327213207);
            ComposerKt.sourceInformation(`$composer`, "485@18134L129");
            var var170: Modifier = PaddingKt.padding-3ABfNKs(SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), PANEL_PAD);
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
            );
            var `measurePolicy$ivxxxxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
            var var176: Int = 112 and 6 shl 3;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
            );
            var `compositeKeyHash$iv$ivxxxxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
            var `localMap$iv$ivxxxxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
            var `materialized$iv$ivxxxxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var170);
            var var181: Function0 = ComposeUiNode.Companion.getConstructor();
            var var182: Int = 896 and var176 shl 6;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp"
            );
            if (`$composer`.getApplier() !is Applier) {
               ComposablesKt.invalidApplier();
            }

            `$composer`.startReusableNode();
            if (`$composer`.getInserting()) {
               `$composer`.createNode(var181);
            } else {
               `$composer`.useNode();
            }

            var `$this$Layout_u24lambda_u240$iv$ivxxxx`: Composer = Updater.constructor-impl(`$composer`);
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `measurePolicy$ivxxxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `localMap$iv$ivxxxxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `compositeKeyHash$iv$ivxxxxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
            Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `materialized$iv$ivxxxxx`, ComposeUiNode.Companion.getSetModifier());
            var var186: Int = 14 and var182 shr 6;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
            var var188: Int = 6 or 112 and 6 shr 6;
            var var189: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
            ComposerKt.sourceInformationMarkerStart(`$composer`, -114986005, "C486@18215L18:OctoMenu.kt#jdtf6i");
            CosmeticsPageKt.CosmeticsGallery(`$composer`, 0);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endNode();
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endReplaceGroup();
            break;
         case 1:
            `$composer`.startReplaceGroup(-1327207498);
            ComposerKt.sourceInformation(`$composer`, "488@18316L14");
            SettingsPage(`$composer`, 0);
            `$composer`.endReplaceGroup();
            break;
         case 2:
            `$composer`.startReplaceGroup(-1327205274);
            ComposerKt.sourceInformation(`$composer`, "489@18382L126");
            var `modifier$ivx`: Modifier = PaddingKt.padding-3ABfNKs(SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), PANEL_PAD);
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
            );
            var `measurePolicy$ivxxxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
            var `$changed$iv$ivxxxx`: Int = 112 and 6 shl 3;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
            );
            var `compositeKeyHash$iv$ivxxxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
            var `localMap$iv$ivxxxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
            var `materialized$iv$ivxxxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
            var `factory$iv$iv$ivxxxx`: Function0 = ComposeUiNode.Companion.getConstructor();
            var `$changed$iv$iv$ivxxxx`: Int = 896 and `$changed$iv$ivxxxx` shl 6;
            ComposerKt.sourceInformationMarkerStart(
               `$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp"
            );
            if (`$composer`.getApplier() !is Applier) {
               ComposablesKt.invalidApplier();
            }

            `$composer`.startReusableNode();
            if (`$composer`.getInserting()) {
               `$composer`.createNode(`factory$iv$iv$ivxxxx`);
            } else {
               `$composer`.useNode();
            }

            var `$this$Layout_u24lambda_u240$iv$ivxxxx`: Composer = Updater.constructor-impl(`$composer`);
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `measurePolicy$ivxxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `localMap$iv$ivxxxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `compositeKeyHash$iv$ivxxxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
            Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxxx`, `materialized$iv$ivxxxx`, ComposeUiNode.Companion.getSetModifier());
            var `$changed$ivxxxx`: Int = 14 and `$changed$iv$iv$ivxxxx` shr 6;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
            var `$changedxxxxx`: Int = 6 or 112 and 6 shr 6;
            var `$this$OctoMenu_u24lambda_u246_u240_u240_u240_u240_u241`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
            ComposerKt.sourceInformationMarkerStart(`$composer`, 1789123526, "C490@18463L15:OctoMenu.kt#jdtf6i");
            ConfigsPageKt.ConfigsScreen(`$composer`, 0);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endNode();
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            `$composer`.endReplaceGroup();
            break;
         case 3:
            `$composer`.startReplaceGroup(-1327199724);
            ComposerKt.sourceInformation(`$composer`, "492@18559L12");
            SecretPage(`$composer`, 0);
            `$composer`.endReplaceGroup();
            break;
         default:
            `$composer`.startReplaceGroup(-1327198154);
            ComposerKt.sourceInformation(`$composer`, "493@18608L14");
            ModsPage(`$page`, `$composer`, 0);
            `$composer`.endReplaceGroup();
      }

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
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      TextKt.Text--4IGK_g(
         "OCTOCLIENT",
         PaddingKt.padding-3ABfNKs(
            `$this$OctoMenu_u24lambda_u246_u240`.align(Modifier.Companion as Modifier, Alignment.Companion.getBottomEnd()), Dp.constructor-impl((float)20)
         ),
         Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.55F, 0.0F, 0.0F, 0.0F, 14, null),
         TextUnitKt.getSp(15),
         null,
         FontWeight.Companion.getSemiBold(),
         null,
         TextUnitKt.getSp(2),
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
         12782982,
         0,
         130896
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

   return Unit.INSTANCE;
}

fun DisposableEffectScope.`OctoMenu$lambda$7$0`(): DisposableEffectResult {
   return new OctoMenuKt$OctoMenu$lambda$7$0$$inlined$onDispose$1();
}

fun `OctoMenu$lambda$8`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoMenu(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$0$0`(): Unit {
   OctoMenuState.openMods();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$1$0`(): Unit {
   OctoMenuState.openSettings();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$2$0`(): Unit {
   OctoMenuState.openConfigs();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$3$0`(): Unit {
   OctoMenuState.openCosmetics();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$4$0`(): Unit {
   OctoMenuState.openSecret();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$5$0`(): Unit {
   OctoMenuState.closeModuleSettings();
   OctoClient.openOneConfigHudEditor();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$0$6$0`(): Unit {
   OctoClient.closeMenu();
   return Unit.INSTANCE;
}

fun `OctoRail$lambda$1`(`$page`: MenuPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   OctoRail(`$page`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `RailButton$lambda$2$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `RailButton$lambda$4`(`$icon`: NavIcon, `$selected`: Boolean, `$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   RailButton(`$icon`, `$selected`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `LogoMark$lambda$1`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   LogoMark(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$1`(`$page`: MenuPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ModsPage(`$page`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$15$0$1$0$0`(`$query$delegate`: MutableState, it: java.lang.String): Unit {
   ModsPage$lambda$4(`$query$delegate`, it);
   ModsMenuState.INSTANCE.setQuery(it);
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$15$0$2$0`(): Unit {
   OctoMenuState.openConfigs();
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$15$1$0$0$0`(`$chip`: java.lang.String, `$category$delegate`: MutableState): Unit {
   ModsPage$lambda$7(`$category$delegate`, `$chip`);
   ModsMenuState.INSTANCE.setCategory(`$chip`);
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$15$3$0$0$0$0`(`$version$delegate`: MutableIntState): Unit {
   ModsPage$lambda$10(`$version$delegate`, ModsPage$lambda$9(`$version$delegate`) + 1);
   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1784382472, startOffset = 26813, endOffset = 26914)
fun `ModsPage$lambda$15$3$0$0`(
   `$modules`: java.util.List, `$version$delegate`: MutableIntState, `$this$items`: LazyGridItemScope, index: Int, `$composer`: Composer, `$changed`: Int
): Unit {
   ComposerKt.sourceInformation(`$composer`, "CN(index)720@26883L13,720@26844L52:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 48) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(index)) 32 else 16);
   }

   if (`$composer`.shouldExecute((`$dirty` and 145) != 144, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1784382472, `$dirty`, -1, "dev.octoclient.menu.ModsPage.<anonymous>.<anonymous>.<anonymous>.<anonymous> (OctoMenu.kt:720)");
      }

      var var10000: Module = `$modules`.get(index) as Module;
      var var10001: Int = ModsPage$lambda$9(`$version$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1099602235, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10002: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var17: Function0 = OctoMenuKt::ModsPage$lambda$15$3$0$0$0$0;
         `$composer`.updateRememberedValue(var17);
         var10002 = var17;
      } else {
         var10002 = `it$iv`;
      }

      var var7: Function0 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SaturnModCard(var10000, var10001, var7, `$composer`, 384);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   return Unit.INSTANCE;
}

fun `ModsPage$lambda$15$3$0`(`$modules`: java.util.List, `$version$delegate`: MutableIntState, `$this$LazyVerticalGrid`: LazyGridScope): Unit {
   LazyGridScope.items$default(
      `$this$LazyVerticalGrid`,
      `$modules`.size(),
      null,
      null,
      null,
      ComposableLambdaKt.composableLambdaInstance(-1784382472, true, OctoMenuKt::ModsPage$lambda$15$3$0$0) as Function4,
      14,
      null
   );
   return Unit.INSTANCE;
}

fun `ModsPage$lambda$16`(`$page`: MenuPage, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ModsPage(`$page`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SaturnModCard$lambda$6$0`(`$module`: Module, coordinates: LayoutCoordinates): Unit {
   var rect: Rect = LayoutCoordinatesKt.boundsInRoot(coordinates);
   ModuleCardHits.INSTANCE.register(`$module`, rect.getLeft(), rect.getTop(), rect.getRight(), rect.getBottom());
   return Unit.INSTANCE;
}

fun `SaturnModCard$lambda$7$0`(`$module`: Module, `$onChanged`: Function0): Unit {
   `$module`.toggle();
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `SaturnModCard$lambda$8$0$0`(`$module`: Module, `$this$DisposableEffect`: DisposableEffectScope): DisposableEffectResult {
   return new OctoMenuKt$SaturnModCard$lambda$8$0$0$$inlined$onDispose$1(`$module`);
}

fun `SaturnModCard$lambda$8$1$0`(`$active$delegate`: State, `$this$graphicsLayer`: GraphicsLayerScope): Unit {
   `$this$graphicsLayer`.setScaleX(1.0F + 0.06F * SaturnModCard$lambda$3(`$active$delegate`));
   `$this$graphicsLayer`.setScaleY(1.0F + 0.06F * SaturnModCard$lambda$3(`$active$delegate`));
   return Unit.INSTANCE;
}

fun `SaturnModCard$lambda$8$4$0`(`$module`: Module): Unit {
   OctoMenuState.openModuleSettings(`$module`);
   return Unit.INSTANCE;
}

fun `SaturnModCard$lambda$9`(`$module`: Module, `$version`: Int, `$onChanged`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SaturnModCard(`$module`, `$version`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ModuleSettingsView$lambda$0`(`$module`: Module, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ModuleSettingsView(`$module`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SettingsPage$lambda$3$0$0$0$0`(`$option`: java.lang.String, `$background$delegate`: MutableState): Unit {
   SettingsPage$lambda$2(`$background$delegate`, `$option`);
   ClientSettings.setHudBackgroundStyle(`$option`);
   return Unit.INSTANCE;
}

fun `SettingsPage$lambda$4`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SettingsPage(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SaturnChip$lambda$3$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `SaturnChip$lambda$5`(`$label`: java.lang.String, `$selected`: Boolean, `$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SaturnChip(`$label`, `$selected`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SaturnSwitch$lambda$2`(`$enabled`: Boolean, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SaturnSwitch(`$enabled`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SecretPage$lambda$8$0$1$0$0`(`$query$delegate`: MutableState, it: java.lang.String): Unit {
   SecretPage$lambda$5(`$query$delegate`, it);
   return Unit.INSTANCE;
}

fun `SecretPage$lambda$8$2$0$0$0$0`(`$version$delegate`: MutableIntState): Unit {
   SecretPage$lambda$2(`$version$delegate`, SecretPage$lambda$1(`$version$delegate`) + 1);
   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 89848299, startOffset = 38206, endOffset = 38307)
fun `SecretPage$lambda$8$2$0$0`(
   `$modules`: java.util.List, `$version$delegate`: MutableIntState, `$this$items`: LazyGridItemScope, index: Int, `$composer`: Composer, `$changed`: Int
): Unit {
   ComposerKt.sourceInformation(`$composer`, "CN(index)1031@38276L13,1031@38237L52:OctoMenu.kt#jdtf6i");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 48) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(index)) 32 else 16);
   }

   if (`$composer`.shouldExecute((`$dirty` and 145) != 144, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(89848299, `$dirty`, -1, "dev.octoclient.menu.SecretPage.<anonymous>.<anonymous>.<anonymous>.<anonymous> (OctoMenu.kt:1031)");
      }

      var var10000: Any = `$modules`.get(index);
      var10000 = var10000 as Module;
      var var10001: Int = SecretPage$lambda$1(`$version$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 444871672, "CC(remember):OctoMenu.kt#9igjgp");
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10002: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var17: Function0 = OctoMenuKt::SecretPage$lambda$8$2$0$0$0$0;
         `$composer`.updateRememberedValue(var17);
         var10002 = var17;
      } else {
         var10002 = `it$iv`;
      }

      var var7: Function0 = var10002 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SaturnModCard((Module)var10000, var10001, var7, `$composer`, 384);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   return Unit.INSTANCE;
}

fun `SecretPage$lambda$8$2$0`(`$modules`: java.util.List, `$version$delegate`: MutableIntState, `$this$LazyVerticalGrid`: LazyGridScope): Unit {
   LazyGridScope.items$default(
      `$this$LazyVerticalGrid`,
      `$modules`.size(),
      null,
      null,
      null,
      ComposableLambdaKt.composableLambdaInstance(89848299, true, OctoMenuKt::SecretPage$lambda$8$2$0$0) as Function4,
      14,
      null
   );
   return Unit.INSTANCE;
}

fun `SecretPage$lambda$9`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SecretPage(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `modulesIn$lambda$1`(it: Module): java.lang.Comparable {
   return MenuOrder.rank(it.getName());
}

fun `modulesIn$lambda$2`(it: Module): java.lang.Comparable {
   var var10000: java.lang.String = it.getName();
   var var2: Locale = Locale.ROOT;
   var10000 = var10000.toLowerCase(var2);
   return var10000;
}

fun `NavGlyph_aM_cp0Q$lambda$0$0`(`$icon`: NavIcon, `$tint`: Long, `$this$Canvas`: DrawScope): Unit {
   var stroke: Stroke = new Stroke(
      Size.getMinDimension-impl(`$this$Canvas`.getSize-NH-jbRc()) * 0.09F, 0.0F, StrokeCap.Companion.getRound-KaPHkGw(), 0, null, 26, null
   );
   var w: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32));
   var var27: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L));
   switch (OctoMenuKt.WhenMappings.$EnumSwitchMapping$1[$icon.ordinal()]) {
      case 1:
         var var109: Float = w * 0.1F;
         var var210: Float = (w - w * 0.1F * 3.0F) / 2.0F;

         for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
               DrawScope.drawRoundRect-u-Aw5IA$default(
                  `$this$Canvas`,
                  `$tint`,
                  Offset.constructor-impl(
                     (long)java.lang.Float.floatToRawIntBits(var109 + (float)var326 * (var210 + var109)) shl 32 or (long)java.lang.Float.floatToRawIntBits(
                        var109 + (float)var299 * (var210 + var109)
                     ) and 4294967295L
                  ),
                  Size.constructor-impl(
                     (long)java.lang.Float.floatToRawIntBits(var210) shl 32 or (long)java.lang.Float.floatToRawIntBits(var210) and 4294967295L
                  ),
                  CornerRadius.constructor-impl(
                     (long)java.lang.Float.floatToRawIntBits(var210 * 0.2F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var210 * 0.2F) and 4294967295L
                  ),
                  stroke as DrawStyle,
                  0.0F,
                  null,
                  0,
                  224,
                  null
               );
            }
         }
         break;
      case 2:
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.22F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.22F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.78F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.78F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.78F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.22F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.22F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.78F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 3:
         DrawScope.drawArc-yD3GUKo$default(
            `$this$Canvas`,
            `$tint`,
            160.0F,
            220.0F,
            false,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.08F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.18F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.84F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.84F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            832,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.62F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.72F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.4F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 4:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.36F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.66F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.56F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 5:
         var var196: Path = Path_nonAndroidKt.Path();
         var196.moveTo(w * 0.26F, var27 * 0.24F);
         var196.lineTo(w * 0.5F, var27 * 0.16F);
         var196.lineTo(w * 0.74F, var27 * 0.24F);
         var196.lineTo(w * 0.7F, var27 * 0.68F);
         var196.lineTo(w * 0.5F, var27 * 0.82F);
         var196.lineTo(w * 0.3F, var27 * 0.68F);
         var196.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var196, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 6:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.12F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.2F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.76F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            CornerRadius.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.12F) shl 32 or (long)java.lang.Float.floatToRawIntBits(w * 0.12F) and 4294967295L
            ),
            stroke as DrawStyle,
            0.0F,
            null,
            0,
            224,
            null
         );
         var var195: Path = Path_nonAndroidKt.Path();
         var195.moveTo(w * 0.34F, var27 * 0.7F);
         var195.lineTo(w * 0.3F, var27 * 0.84F);
         var195.lineTo(w * 0.48F, var27 * 0.7F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var195, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 7:
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.28F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.72F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.76F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.24F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.22F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.56F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.44F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.78F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.2F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.8F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.34F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.66F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 8:
         var var185: Path = Path_nonAndroidKt.Path();
         var185.moveTo(w * 0.5F, var27 * 0.16F);
         var185.lineTo(w * 0.8F, var27 * 0.28F);
         var185.lineTo(w * 0.74F, var27 * 0.64F);
         var185.quadraticTo(w * 0.5F, var27 * 0.9F, w * 0.26F, var27 * 0.64F);
         var185.lineTo(w * 0.2F, var27 * 0.28F);
         var185.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var185, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 9:
         var var184: Path = Path_nonAndroidKt.Path();
         var184.moveTo(w * 0.38F, var27 * 0.18F);
         var184.lineTo(w * 0.62F, var27 * 0.18F);
         var184.lineTo(w * 0.62F, var27 * 0.42F);
         var184.quadraticTo(w * 0.86F, var27 * 0.78F, w * 0.5F, var27 * 0.86F);
         var184.quadraticTo(w * 0.14F, var27 * 0.78F, w * 0.38F, var27 * 0.42F);
         var184.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var184, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 10:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.08F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.32F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.06F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.66F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.44F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.1F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.42F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.7F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.05F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.72F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.8F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         break;
      case 11:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.28F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.44F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.42F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.64F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.64F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.84F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.84F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 12:
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.62F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.2F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.62F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.66F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.62F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.2F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.8F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.28F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.12F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.7F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         break;
      case 13:
         var var167: Path = Path_nonAndroidKt.Path();
         var167.moveTo(w * 0.14F, var27 * 0.26F);
         var167.lineTo(w * 0.38F, var27 * 0.16F);
         var167.lineTo(w * 0.62F, var27 * 0.26F);
         var167.lineTo(w * 0.86F, var27 * 0.16F);
         var167.lineTo(w * 0.86F, var27 * 0.74F);
         var167.lineTo(w * 0.62F, var27 * 0.84F);
         var167.lineTo(w * 0.38F, var27 * 0.74F);
         var167.lineTo(w * 0.14F, var27 * 0.84F);
         var167.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var167, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.38F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.16F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.38F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.74F) and 4294967295L
            ),
            stroke.getWidth() * 0.7F,
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.62F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.26F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.62F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.84F) and 4294967295L
            ),
            stroke.getWidth() * 0.7F,
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 14:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.14F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.72F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            CornerRadius.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.08F) shl 32 or (long)java.lang.Float.floatToRawIntBits(w * 0.08F) and 4294967295L
            ),
            stroke as DrawStyle,
            0.0F,
            null,
            0,
            224,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.14F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.86F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.45F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.56F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 15:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.14F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.34F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.38F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.44F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.48F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.78F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.82F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.66F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.7F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.74F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.62F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 16:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.12F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.76F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.46F) and 4294967295L
            ),
            CornerRadius.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(w * 0.1F) and 4294967295L
            ),
            stroke as DrawStyle,
            0.0F,
            null,
            0,
            224,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.14F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.53F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.34F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.42F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.18F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.42F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.18F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.58F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.18F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 17:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.34F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.16F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.03F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         break;
      case 18:
         var var140: Path = Path_nonAndroidKt.Path();
         var140.moveTo(w * 0.15F, var27 * 0.5F);
         var140.lineTo(w * 0.5F, var27 * 0.18F);
         var140.lineTo(w * 0.85F, var27 * 0.5F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var140, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.25F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.48F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.34F) and 4294967295L
            ),
            CornerRadius.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.06F) shl 32 or (long)java.lang.Float.floatToRawIntBits(w * 0.06F) and 4294967295L
            ),
            stroke as DrawStyle,
            0.0F,
            null,
            0,
            224,
            null
         );
         break;
      case 19:
         DrawScope.drawCircle-VaOC9Bg$default(`$this$Canvas`, `$tint`, w * 0.22F, 0L, 0.0F, stroke as DrawStyle, null, 0, 108, null);
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(0.0F) and 4294967295L),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.22F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.78F) and 4294967295L
            ),
            Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27) and 4294967295L),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(0.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.22F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.78F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(w) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 20:
         for (int indexx = 0; indexx < 2; indexx++) {
            var var132: Float = w * (0.32F + (float)indexx * 0.3F);
            var var312: Path = Path_nonAndroidKt.Path();
            var312.moveTo(var132 - w * 0.14F, var27 * 0.28F);
            var312.lineTo(var132 + w * 0.06F, var27 * 0.5F);
            var312.lineTo(var132 - w * 0.14F, var27 * 0.72F);
            DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var312, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         }
         break;
      case 21:
         var var130: Path = Path_nonAndroidKt.Path();
         var130.moveTo(0.0F, var27 * 0.5F);
         var130.quadraticTo(w * 0.5F, var27 * 0.06F, w, var27 * 0.5F);
         var130.quadraticTo(w * 0.5F, var27 * 0.94F, 0.0F, var27 * 0.5F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var130, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.15F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         break;
      case 22:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.18F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.3F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         var var129: Path = Path_nonAndroidKt.Path();
         var129.moveTo(w * 0.16F, var27 * 0.92F);
         var129.quadraticTo(w * 0.5F, var27 * 0.52F, w * 0.84F, var27 * 0.92F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var129, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 23:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.36F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.14F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.86F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         DrawScope.drawOval-n-J9OG0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.28F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F - var27 * 0.6F / 2.0F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.44F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.6F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         break;
      case 24:
         DrawScope.drawRoundRect-u-Aw5IA$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.18F) and 4294967295L
            ),
            Size.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.8F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.64F) and 4294967295L
            ),
            CornerRadius.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(w * 0.1F) and 4294967295L
            ),
            stroke as DrawStyle,
            0.0F,
            null,
            0,
            224,
            null
         );
         DrawScope.drawLine-NGM6Ib0$default(
            `$this$Canvas`,
            `$tint`,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.4F) and 4294967295L
            ),
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.9F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.4F) and 4294967295L
            ),
            stroke.getWidth(),
            0,
            null,
            0.0F,
            null,
            0,
            496,
            null
         );
         break;
      case 25:
         var var116: Path = Path_nonAndroidKt.Path();
         var116.moveTo(w * 0.28F, var27 * 0.32F);
         var116.quadraticTo(w * 0.5F, var27 * 0.12F, w * 0.7F, var27 * 0.3F);
         var116.quadraticTo(w * 0.84F, var27 * 0.46F, w * 0.5F, var27 * 0.62F);
         var116.lineTo(w * 0.5F, var27 * 0.68F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var116, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            stroke.getWidth() * 0.9F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.85F) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            120,
            null
         );
         break;
      case 26:
         var var33: Path = Path_nonAndroidKt.Path();
         var var115: Float = w * 0.5F;
         var var214: Float = var27 * 0.5F;
         var var304: Float = w * 0.38F;
         var var329: Float = w * 0.38F * 0.45F;

         for (int index = 0; index < 10; index++) {
            var var416: Double = Math.toRadians((double)(-90 + var335 * 36));
            var var596: Float = var115 + (float)(Math.cos(var416) * (double)(if (var335 % 2 == 0) var304 else var329));
            var var612: Float = var214 + (float)(Math.sin(var416) * (double)(if (var335 % 2 == 0) var304 else var329));
            if (var335 == 0) {
               var33.moveTo(var596, var612);
            } else {
               var33.lineTo(var596, var612);
            }
         }

         var33.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var33, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 27:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.15F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.36F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.34F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.13F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.68F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.42F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         var var114: Path = Path_nonAndroidKt.Path();
         var114.moveTo(w * 0.12F, var27 * 0.88F);
         var114.quadraticTo(w * 0.36F, var27 * 0.56F, w * 0.6F, var27 * 0.88F);
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var114, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 28:
         var var111: Path = Path_nonAndroidKt.Path();
         var111.moveTo(w * 0.12F, var27 * 0.3F);
         var111.lineTo(w * 0.4F, var27 * 0.3F);
         var111.lineTo(w * 0.5F, var27 * 0.4F);
         var111.lineTo(w * 0.88F, var27 * 0.4F);
         var111.lineTo(w * 0.88F, var27 * 0.8F);
         var111.lineTo(w * 0.12F, var27 * 0.8F);
         var111.close();
         DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var111, `$tint`, 0.0F, stroke as DrawStyle, null, 0, 52, null);
         break;
      case 29:
         DrawScope.drawCircle-VaOC9Bg$default(
            `$this$Canvas`,
            `$tint`,
            w * 0.18F,
            Offset.constructor-impl(
               (long)java.lang.Float.floatToRawIntBits(w * 0.5F) shl 32 or (long)java.lang.Float.floatToRawIntBits(var27 * 0.5F) and 4294967295L
            ),
            0.0F,
            stroke as DrawStyle,
            null,
            0,
            104,
            null
         );
         var var30: Byte = 6;

         for (int var110 = 0; var110 < var30; var110++) {
            var var328: Double = Math.toRadians((double)(var110 * 60));
            DrawScope.drawLine-NGM6Ib0$default(
               `$this$Canvas`,
               `$tint`,
               Offset.constructor-impl(
                  (long)java.lang.Float.floatToRawIntBits(w * 0.5F + (float)(Math.cos(var328) * (double)(w * 0.28F))) shl 32 or (long)java.lang.Float.floatToRawIntBits(
                     var27 * 0.5F + (float)(Math.sin(var328) * (double)(w * 0.28F))
                  ) and 4294967295L
               ),
               Offset.constructor-impl(
                  (long)java.lang.Float.floatToRawIntBits(w * 0.5F + (float)(Math.cos(var328) * (double)(w * 0.42F))) shl 32 or (long)java.lang.Float.floatToRawIntBits(
                     var27 * 0.5F + (float)(Math.sin(var328) * (double)(w * 0.42F))
                  ) and 4294967295L
               ),
               stroke.getWidth(),
               0,
               null,
               0.0F,
               null,
               0,
               496,
               null
            );
         }
         break;
      default:
         throw new NoWhenBranchMatchedException();
   }

   return Unit.INSTANCE;
}

fun `NavGlyph_aM_cp0Q$lambda$1`(`$icon`: NavIcon, `$tint`: Long, `$size`: Float, `$$changed`: Int, `$$default`: Int, `$composer`: Composer, `$force`: Int): Unit {
   NavGlyph-aM-cp0Q(`$icon`, `$tint`, `$size`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1), `$$default`);
   return Unit.INSTANCE;
}

@JvmSynthetic
fun `access$getANIM_DEBUG$p`(): Boolean {
   return ANIM_DEBUG;
}

@JvmSynthetic
fun `access$getNO_MENU_BLUR$p`(): Boolean {
   return NO_MENU_BLUR;
}

@JvmSynthetic
fun `access$getOPEN_MS$p`(): Int {
   return OPEN_MS;
}

@JvmSynthetic
fun `access$getPAGE_MS$p`(): Int {
   return PAGE_MS;
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[MenuTab.values().length];

      try {
         var0[MenuTab.COMBAT.ordinal()] = 1;
      } catch (NoSuchFieldError var37) {
      }

      try {
         var0[MenuTab.MOVEMENT.ordinal()] = 2;
      } catch (NoSuchFieldError var36) {
      }

      try {
         var0[MenuTab.VISUALS.ordinal()] = 3;
      } catch (NoSuchFieldError var35) {
      }

      try {
         var0[MenuTab.PLAYER.ordinal()] = 4;
      } catch (NoSuchFieldError var34) {
      }

      try {
         var0[MenuTab.WORLD.ordinal()] = 5;
      } catch (NoSuchFieldError var33) {
      }

      try {
         var0[MenuTab.HUD.ordinal()] = 6;
      } catch (NoSuchFieldError var32) {
      }

      try {
         var0[MenuTab.SKIN.ordinal()] = 7;
      } catch (NoSuchFieldError var31) {
      }

      $EnumSwitchMapping$0 = var0;
      var0 = new int[NavIcon.values().length];

      try {
         var0[NavIcon.GRID.ordinal()] = 1;
      } catch (NoSuchFieldError var30) {
      }

      try {
         var0[NavIcon.CLOSE.ordinal()] = 2;
      } catch (NoSuchFieldError var29) {
      }

      try {
         var0[NavIcon.FPS.ordinal()] = 3;
      } catch (NoSuchFieldError var28) {
      }

      try {
         var0[NavIcon.CLOCK.ordinal()] = 4;
      } catch (NoSuchFieldError var27) {
      }

      try {
         var0[NavIcon.ARMOR.ordinal()] = 5;
      } catch (NoSuchFieldError var26) {
      }

      try {
         var0[NavIcon.CHAT.ordinal()] = 6;
      } catch (NoSuchFieldError var25) {
      }

      try {
         var0[NavIcon.SWORD.ordinal()] = 7;
      } catch (NoSuchFieldError var24) {
      }

      try {
         var0[NavIcon.SHIELD.ordinal()] = 8;
      } catch (NoSuchFieldError var23) {
      }

      try {
         var0[NavIcon.POTION.ordinal()] = 9;
      } catch (NoSuchFieldError var22) {
      }

      try {
         var0[NavIcon.PARTICLE.ordinal()] = 10;
      } catch (NoSuchFieldError var21) {
      }

      try {
         var0[NavIcon.ZOOM.ordinal()] = 11;
      } catch (NoSuchFieldError var20) {
      }

      try {
         var0[NavIcon.MUSIC.ordinal()] = 12;
      } catch (NoSuchFieldError var19) {
      }

      try {
         var0[NavIcon.MAP.ordinal()] = 13;
      } catch (NoSuchFieldError var18) {
      }

      try {
         var0[NavIcon.CHEST.ordinal()] = 14;
      } catch (NoSuchFieldError var17) {
      }

      try {
         var0[NavIcon.KEY.ordinal()] = 15;
      } catch (NoSuchFieldError var16) {
      }

      try {
         var0[NavIcon.CAMERA.ordinal()] = 16;
      } catch (NoSuchFieldError var15) {
      }

      try {
         var0[NavIcon.TARGET.ordinal()] = 17;
      } catch (NoSuchFieldError var14) {
      }

      try {
         var0[NavIcon.HOME.ordinal()] = 18;
      } catch (NoSuchFieldError var13) {
      }

      try {
         var0[NavIcon.COMBAT.ordinal()] = 19;
      } catch (NoSuchFieldError var12) {
      }

      try {
         var0[NavIcon.MOVEMENT.ordinal()] = 20;
      } catch (NoSuchFieldError var11) {
      }

      try {
         var0[NavIcon.VISUALS.ordinal()] = 21;
      } catch (NoSuchFieldError var10) {
      }

      try {
         var0[NavIcon.PLAYER.ordinal()] = 22;
      } catch (NoSuchFieldError var9) {
      }

      try {
         var0[NavIcon.WORLD.ordinal()] = 23;
      } catch (NoSuchFieldError var8) {
      }

      try {
         var0[NavIcon.HUD.ordinal()] = 24;
      } catch (NoSuchFieldError var7) {
      }

      try {
         var0[NavIcon.SECRET.ordinal()] = 25;
      } catch (NoSuchFieldError var6) {
      }

      try {
         var0[NavIcon.SKIN.ordinal()] = 26;
      } catch (NoSuchFieldError var5) {
      }

      try {
         var0[NavIcon.FRIENDS.ordinal()] = 27;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[NavIcon.CONFIGS.ordinal()] = 28;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[NavIcon.SETTINGS.ordinal()] = 29;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$1 = var0;
   }
}
