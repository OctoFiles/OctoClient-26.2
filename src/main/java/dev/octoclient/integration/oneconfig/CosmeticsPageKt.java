package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.BorderKt
import androidx.compose.foundation.CanvasKt
import androidx.compose.foundation.ClickableKt
import androidx.compose.foundation.HoverableKt
import androidx.compose.foundation.ImageKt
import androidx.compose.foundation.Indication
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollKt
import androidx.compose.foundation.gestures.DragGestureDetectorKt
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.TapGestureDetectorKt
import androidx.compose.foundation.interaction.HoverInteractionKt
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.InteractionSourceKt
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxKt
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxScopeInstance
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
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.PrimitiveSnapshotStateKt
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
import androidx.compose.ui.draw.ClipKt
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRectKt
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapKt
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Path_nonAndroidKt
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawContext
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputFilterKt
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnitKt
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.cosmetics.Cape
import dev.octoclient.module.cosmetics.CatalogCosmetic
import dev.octoclient.module.cosmetics.CosmeticCatalog
import dev.octoclient.module.cosmetics.CosmeticKind
import dev.octoclient.module.cosmetics.CosmeticPart
import dev.octoclient.render.CatalogPreviewRenderer
import dev.octoclient.render.PlayerPreviewRenderer
import java.io.Closeable
import java.io.InputStream
import java.lang.runtime.SwitchBootstraps
import java.util.ArrayList
import java.util.Locale
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.IntrinsicsKt
import kotlin.enums.EnumEntries
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import kotlin.jvm.functions.Function4
import kotlin.math.MathKt
import net.minecraft.resources.Identifier
import org.polyfrost.compose.composables.ImageState
import org.polyfrost.compose.composables.RememberImageKt
import org.polyfrost.compose.composables.ImageState.Loaded
import org.polyfrost.compose.render.ImageSource
import org.polyfrost.compose.render.ImageSource.Bytes
import org.polyfrost.oneconfig.api.ui.v1.components.SearchFieldKt
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

private final val CARD: Color
private final val CARD_BG: Color
private final val CARD_BORDER: Color
private final val FOREGROUND: Color
private final val PREVIEW_BG: Color
private final val ACCENT: Color
private final val ACCENT_INK: Color
private final val CHIP_BG: Color
private final val CHIP_HOVER: Color
private final val TEXT_DIM: Color
private final val ICON_COLOR: Color
private const val PREVIEW_PIXELS: Int = 256
private const val COLUMNS: Int = 4
private const val STAGE_WIDTH: Int = 300
private const val TILE_HEIGHT: Int = 168
private final val BODY_HEAD: Color
private final val HEAD_EYE: Color
private final val KIND_FILTER: String?
private long CARD = ColorKt.Color(251658239);
private long CARD_BG = ColorKt.Color(318767103);
private long CARD_BORDER = ColorKt.Color(620756991);
private long FOREGROUND = ColorKt.Color(4076863487L);
private long PREVIEW_BG = ColorKt.Color(251658239);
private long ACCENT = ColorKt.Color(4293324277L);
private long ACCENT_INK = ColorKt.Color(4279309852L);
private long CHIP_BG = ColorKt.Color(285212671);
private long CHIP_HOVER = ColorKt.Color(520093695);
private long TEXT_DIM = ColorKt.Color(2799954675L);
private long ICON_COLOR = ColorKt.Color(4293126899L);
private long BODY_HEAD = ColorKt.Color(4291413436L);
private long HEAD_EYE = ColorKt.Color(4282007372L);

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 984295144, startOffset = 6694, endOffset = 10568)
public fun CosmeticsGallery() {
   `$composer` = `$composer`.startRestartGroup(984295144);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(CosmeticsGallery)156@6739L30,157@6786L48,158@6853L56,159@6928L56,161@7088L33,162@7145L61,163@7222L58,173@7654L2912:CosmeticsPage.kt#n5hsct"
   );
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(984295144, `$changed`, -1, "dev.octoclient.integration.oneconfig.CosmeticsGallery (CosmeticsPage.kt:155)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014829734, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `previewName$delegate`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`previewName$delegate` === Composer.Companion.getEmpty()) {
         var var132: Any = cosmeticsByKind();
         `$composer`.updateRememberedValue(var132);
         var10000 = var132;
      } else {
         var10000 = `previewName$delegate`;
      }

      var kinds: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014831256, "CC(remember):CosmeticsPage.kt#9igjgp");
      var var120: Boolean = `$composer`.changed(kinds);
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (!var120 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivx`;
      } else {
         var `modifier$iv`: Any = cosmeticKinds(kinds);
         `$composer`.updateRememberedValue(`modifier$iv`);
         var10000 = `modifier$iv`;
      }

      var `filter$delegate`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014833408, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxx` === Composer.Companion.getEmpty()) {
         var var146: Any = SnapshotStateKt.mutableStateOf$default(CosmeticGalleryState.INSTANCE.getFilter(), null, 2, null);
         `$composer`.updateRememberedValue(var146);
         var10000 = var146;
      } else {
         var10000 = `it$ivxx`;
      }

      var var118: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var117: MutableState = var118;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014835808, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxx` === Composer.Companion.getEmpty()) {
         var var153: Any = SnapshotStateKt.mutableStateOf$default(CosmeticGalleryState.INSTANCE.getSearch(), null, 2, null);
         `$composer`.updateRememberedValue(var153);
         var10000 = var153;
      } else {
         var10000 = `it$ivxxx`;
      }

      var var121: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var118 = var121;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014840905, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxxx` === Composer.Companion.getEmpty()) {
         var var159: Any = SnapshotIntStateKt.mutableIntStateOf(0);
         `$composer`.updateRememberedValue(var159);
         var10000 = var159;
      } else {
         var10000 = `it$ivxxxx`;
      }

      `previewName$delegate` = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014842757, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxxxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxxxx` === Composer.Companion.getEmpty()) {
         var var166: Any = SnapshotStateKt.mutableStateOf$default(CosmeticGalleryState.INSTANCE.getPreviewName(), null, 2, null);
         `$composer`.updateRememberedValue(var166);
         var10000 = var166;
      } else {
         var10000 = `it$ivxxxxx`;
      }

      `it$ivx` = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `previewName$delegate` = `it$ivx`;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1014845218, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxxxxxx`: Any = `$composer`.rememberedValue();
      if (`it$ivxxxxxx` === Composer.Companion.getEmpty()) {
         var var171: Any = PrimitiveSnapshotStateKt.mutableFloatStateOf(CosmeticGalleryState.INSTANCE.getYaw());
         `$composer`.updateRememberedValue(var171);
         var10000 = var171;
      } else {
         var10000 = `it$ivxxxxxx`;
      }

      `it$ivxx` = var10000 as MutableFloatState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `it$ivxxx` = kinds;
      `it$ivxxxxxx` = new ArrayList();

      for (Object element$iv$iv : it$ivxxx) {
         var `measurePolicy$iv`: Module = `$i$f$Row` as Module;
         if ((CosmeticsGallery$lambda$3(var117) == null || kindOf(`$i$f$Row` as Module) === CosmeticsGallery$lambda$3(var117))
            && matchesSearch(`$i$f$Row` as Module, CosmeticsGallery$lambda$6(var118))) {
            `it$ivxxxxxx`.add(`$i$f$Row`);
         }
      }

      `it$ivxx` = `it$ivxxxxxx` as java.util.List;
      var var169: java.util.Iterator = kinds.iterator();

      while (true) {
         if (!var169.hasNext()) {
            var10000 = null;
            break;
         }

         var var173: Any = var169.next();
         if ((var173 as Module).getName() == CosmeticsGallery$lambda$12((MutableState<java.lang.String>)`previewName$delegate`)) {
            var10000 = var173;
            break;
         }
      }

      var10000 = var10000 as Module;
      if (var10000 as Module == null) {
         var var174: java.util.Iterator = kinds.iterator();

         while (true) {
            if (var174.hasNext()) {
               var var177: Any = var174.next();
               if (!(var177 as Module).isEnabled()) {
                  continue;
               }

               var10000 = var177;
               break;
            }

            var10000 = null;
            break;
         }

         var10000 = var10000 as Module;
         if (var10000 as Module == null) {
            var10000 = CollectionsKt.firstOrNull(kinds) as Module;
         }
      }

      `it$ivxxxx` = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var181: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), Alignment.Companion.getTop(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, (Modifier)`it$ivxxxx`);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var181, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$CosmeticsGallery_u24lambda_u2420`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1633451843, "C178@7787L147,174@7692L312,185@8013L29,186@8051L2509:CosmeticsPage.kt#n5hsct");
      var10000 = var10000;
      var var10001: Int = CosmeticsGallery$lambda$9((MutableIntState)`previewName$delegate`);
      var var10002: Float = CosmeticsGallery$lambda$15((MutableFloatState)`it$ivxx`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1299618303, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `$changed$ivx`: Any = `$composer`.rememberedValue();
      var var10003: Any;
      if (`$changed$ivx` === Composer.Companion.getEmpty()) {
         var var48: Function1 = CosmeticsPageKt::CosmeticsGallery$lambda$20$0$0;
         var10000 = var10000;
         `$composer`.updateRememberedValue(var48);
         var10003 = var48;
      } else {
         var10003 = `$changed$ivx`;
      }

      var `modifier$iv`: Function1 = var10003 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CosmeticStage(
         (Module)var10000,
         var10001,
         var10002,
         `modifier$iv`,
         SizeKt.fillMaxHeight$default(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)300)), 0.0F, 1, null),
         `$composer`,
         27648
      );
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)20)), `$composer`, 6);
      var var191: Modifier = SizeKt.fillMaxSize$default(
         RowScope.weight$default(`$this$CosmeticsGallery_u24lambda_u2420`, Modifier.Companion as Modifier, 1.0F, false, 2, null), 0.0F, 1, null
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var191);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$CosmeticsGallery_u24lambda_u2420_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`,
         -735522902,
         "C187@8127L214,193@8362L29,194@8412L240,201@8665L29,203@8824L92,203@8795L121,207@8929L29,210@9048L104,208@8971L297,217@9281L30:CosmeticsPage.kt#n5hsct"
      );
      TextKt.Text--4IGK_g(
         "Cosmetics",
         null,
         FOREGROUND,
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
         enabledSummary(kinds),
         null,
         TEXT_DIM,
         TextUnitKt.getSp(11),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var10000 = `filter$delegate`;
      var var246: CosmeticKind = CosmeticsGallery$lambda$3(var117);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1824821890, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$ivxxxxxxxx`: Any = `$composer`.rememberedValue();
      var var250: Any;
      if (`it$ivxxxxxxxx` === Composer.Companion.getEmpty()) {
         var var84: Function1 = CosmeticsPageKt::CosmeticsGallery$lambda$20$1$0$0;
         var10000 = `filter$delegate`;
         `$composer`.updateRememberedValue(var84);
         var250 = var84;
      } else {
         var250 = `it$ivxxxxxxxx`;
      }

      var var194: Function1 = var250 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      KindFilterRow((java.util.List<? extends CosmeticKind>)var10000, var246, var194, `$composer`, 384);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      var10000 = CosmeticsGallery$lambda$6(var118);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1824814710, "CC(remember):CosmeticsPage.kt#9igjgp");
      `it$ivxxxxxxxx` = `$composer`.rememberedValue();
      var var248: Any;
      if (`it$ivxxxxxxxx` === Composer.Companion.getEmpty()) {
         var var247: Function1 = CosmeticsPageKt::CosmeticsGallery$lambda$20$1$1$0;
         `$composer`.updateRememberedValue(var247);
         var248 = var247;
      } else {
         var248 = `it$ivxxxxxxxx`;
      }

      var194 = var248 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SearchFieldKt.SearchField(
         (java.lang.String)var10000,
         var194,
         SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         "Search cosmetics",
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
      if (`it$ivxx`.isEmpty()) {
         `$composer`.startReplaceGroup(-734377949);
         ComposerKt.sourceInformation(`$composer`, "219@9363L349");
         var var199: Modifier = ColumnScope.weight$default(
            `$this$CosmeticsGallery_u24lambda_u2420_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         var var204: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         var `measurePolicy$ivxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var204, false);
         var var226: Int = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var199);
         var `factory$iv$iv$ivxx`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$ivxx`: Int = 896 and var226 shl 6;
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
         var `$changed$ivxxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         var `$changedxxx`: Int = 6 or 112 and 48 shr 6;
         var `$this$CosmeticsGallery_u24lambda_u2420_u241_u242`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1227119549, "C223@9531L163:CosmeticsPage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "No cosmetics match",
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
            3462,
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
         `$composer`.startReplaceGroup(-733963634);
         ComposerKt.sourceInformation(`$composer`, "235@10052L484,230@9750L786");
         var var198: Fixed = new Fixed(4);
         var var203: Modifier = ColumnScope.weight$default(
            `$this$CosmeticsGallery_u24lambda_u2420_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         var var210: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var var214: HorizontalOrVertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10));
         var10000 = var198 as GridCells;
         var var249: Modifier = var203;
         var var251: Any = null;
         var10003 = null;
         var var254: Boolean = false;
         var var10005: Vertical = var214 as Vertical;
         var var10006: Horizontal = var210 as Horizontal;
         var var10007: Any = null;
         var var10008: Boolean = false;
         var var10009: Any = null;
         var var10010: Any = null;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1824782202, "CC(remember):CosmeticsPage.kt#9igjgp");
         var `invalid$ivx`: Boolean = `$composer`.changedInstance(`it$ivxx`);
         var `it$ivxxxxxxxxx`: Any = `$composer`.rememberedValue();
         var var10011: Any;
         if (!`invalid$ivx` && `it$ivxxxxxxxxx` != Composer.Companion.getEmpty()) {
            var10011 = `it$ivxxxxxxxxx`;
         } else {
            var var114: Function1 = CosmeticsPageKt::CosmeticsGallery$lambda$20$1$3$0;
            var249 = var203;
            var251 = null;
            var10003 = null;
            var254 = false;
            var10007 = null;
            var10008 = false;
            var10009 = null;
            var10010 = null;
            `$composer`.updateRememberedValue(var114);
            var10011 = var114;
         }

         `it$ivxxxxxxxx` = var10011 as Function1;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         LazyGridDslKt.LazyVerticalGrid(
            (GridCells)var10000,
            var249,
            (LazyGridState)var251,
            (PaddingValues)var10003,
            var254,
            var10005,
            var10006,
            (FlingBehavior)var10007,
            var10008,
            (OverscrollEffect)var10009,
            (LazyLayoutCacheWindow)var10010,
            (Function1)`it$ivxxxxxxxx`,
            `$composer`,
            1769472,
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

   var var245: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var245 != null) {
      var245.updateScope(CosmeticsPageKt::CosmeticsGallery$lambda$21);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 261679538, startOffset = 10677, endOffset = 11238)
private fun KindFilterRow(kinds: List<CosmeticKind>, selected: CosmeticKind?, onSelect: (CosmeticKind?) -> Unit) {
   `$composer` = `$composer`.startRestartGroup(261679538);
   ComposerKt.sourceInformation(`$composer`, "C(KindFilterRow)N(kinds,selected,onSelect)260@10816L55,263@11020L21,262@10970L266:CosmeticsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(kinds) else `$composer`.changedInstance(kinds))) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(if (selected == null) -1 else selected.ordinal())) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onSelect)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(261679538, `$dirty`, -1, "dev.octoclient.integration.oneconfig.KindFilterRow (CosmeticsPage.kt:259)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -1929029943, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `verticalAlignment$iv`: Boolean = (`$dirty` and 14) == 4 || (`$dirty` and 8) != 0 && `$composer`.changed(kinds);
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`verticalAlignment$iv` && `$changed$iv` != Composer.Companion.getEmpty()) {
         var10000 = `$changed$iv`;
      } else {
         var `modifier$iv$iv`: Any = CollectionsKt.plus(CollectionsKt.listOf(null), kinds);
         `$composer`.updateRememberedValue(`modifier$iv$iv`);
         var10000 = `modifier$iv$iv`;
      }

      var `modifier$iv`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var53: Modifier = ScrollKt.horizontalScroll$default(
         Modifier.Companion as Modifier, ScrollKt.rememberScrollState(0, `$composer`, 0, 1), false, null, false, 14, null
      );
      var var54: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)8)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var59: MeasurePolicy = RowKt.rowMeasurePolicy(var54, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var53);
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
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      var `$this$KindFilterRow_u24lambda_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1709928030, "C:CosmeticsPage.kt#n5hsct");
      `$composer`.startReplaceGroup(470801213);
      ComposerKt.sourceInformation(`$composer`, "*267@11202L18,267@11157L63");

      var `$this$forEach$iv`: java.lang.Iterable;
      for (Object element$iv : $this$forEach$iv) {
         var kind: CosmeticKind;
         label108: {
            kind = `element$iv` as CosmeticKind;
            if (`element$iv` as CosmeticKind != null) {
               var10000 = kind.title;
               if (kind.title != null) {
                  break label108;
               }
            }

            var10000 = "All";
         }

         var var10001: Boolean = kind === selected;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 535534986, "CC(remember):CosmeticsPage.kt#9igjgp");
         var `invalid$ivx`: Boolean = (`$dirty` and 896) == 256 or `$composer`.changed(if (kind == null) -1 else kind.ordinal());
         var `it$ivx`: Any = `$composerx`.rememberedValue();
         var var10002: Any;
         if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10002 = `it$ivx`;
         } else {
            var var49: Function0 = CosmeticsPageKt::KindFilterRow$lambda$1$0$0$0;
            `$composerx`.updateRememberedValue(var49);
            var10002 = var49;
         }

         var var51: Function0 = var10002 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         Chip((java.lang.String)var10000, var10001, var51, `$composerx`, 0);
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

   var var61: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var61 != null) {
      var61.updateScope(CosmeticsPageKt::KindFilterRow$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1427004131, startOffset = 11354, endOffset = 12601)
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(1427004131);
   ComposerKt.sourceInformation(`$composer`, "C(Chip)N(label,selected,onClick)275@11442L39,276@11515L25,294@12201L35,277@11545L1054:CosmeticsPage.kt#n5hsct");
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
         ComposerKt.traceEventStart(1427004131, `$dirty`, -1, "dev.octoclient.integration.oneconfig.Chip (CosmeticsPage.kt:274)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1256405322, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var58: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var58);
         var10000 = var58;
      } else {
         var10000 = `$composer$iv`;
      }

      var `isHovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = HoverableKt.hoverable$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(
                  SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)28)),
                  RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14)) as Shape
               ),
               if (selected) ACCENT else CHIP_BG,
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)1),
            if (selected)
               ACCENT
               else
               (
                  if (Chip$lambda$1(HoverInteractionKt.collectIsHoveredAsState(`isHovered$delegate` as InteractionSource, `$composer`, 6)))
                     CHIP_HOVER
                     else
                     CARD_BORDER
               ),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14)) as Shape
         ),
         `isHovered$delegate`,
         false,
         2,
         null
      );
      var var68: java.lang.String = label;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1256429606, "CC(remember):CosmeticsPage.kt#9igjgp");
      var var53: Boolean = (`$dirty` and 896) == 256;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var69: Any;
      if (!var53 && `it$ivx` != Composer.Companion.getEmpty()) {
         var69 = `it$ivx`;
      } else {
         var var38: PointerInputEventHandler = new PointerInputEventHandler(onClick) {
            {
               this.$onClick = `$onClick`;
            }

            public final Object invoke(PointerInputScope $this$invoke, Continuation<? super Unit> $completion) {
               var var10000: Any = TapGestureDetectorKt.detectTapGestures$default(
                  `$this$invoke`, null, null, null, <unrepresentable>::invoke$lambda$0, `$completion`, 7, null
               );
               return if (var10000 === IntrinsicsKt.getCOROUTINE_SUSPENDED()) var10000 else Unit.INSTANCE;
            }

            private static final Unit invoke$lambda$0(Function0 $onClick, Offset it) {
               `$onClick`.invoke();
               return Unit.INSTANCE;
            }
         };
         var68 = label;
         `$composer`.updateRememberedValue(var38);
         var69 = var38;
      }

      var var44: PointerInputEventHandler = var69 as PointerInputEventHandler;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var46: Modifier = PaddingKt.padding-VpY3zN4$default(
         SuspendingPointerInputFilterKt.pointerInput((Modifier)var10000, var68, var44), Dp.constructor-impl((float)14), 0.0F, 2, null
      );
      var var52: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var var61: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var52, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var46);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var61, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$Chip_u24lambda_u243`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -98164984, "C298@12351L242:CosmeticsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         label,
         null,
         if (selected) ACCENT_INK else ColorKt.Color(4293784312L),
         TextUnitKt.getSp(10),
         null,
         if (selected) FontWeight.Companion.getSemiBold() else FontWeight.Companion.getNormal(),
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
         3072 or 14 and `$dirty`,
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
      var67.updateScope(CosmeticsPageKt::Chip$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1182302516, startOffset = 12760, endOffset = 15898)
private fun CosmeticStage(module: Module?, version: Int, yaw: Float, onTurn: (Float) -> Unit, modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(-1182302516);
   ComposerKt.sourceInformation(`$composer`, "C(CosmeticStage)N(module,version,yaw,onTurn,modifier)323@13133L28,326@13280L2616:CosmeticsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(yaw)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onTurn)) 2048 else 1024;
   }

   if ((`$changed` and 24576) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 16384 else 8192;
   }

   if (`$composer`.shouldExecute((`$dirty` and 9363) != 9362, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1182302516, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CosmeticStage (CosmeticsPage.kt:318)");
      }

      var `turn$delegate`: State = SnapshotStateKt.rememberUpdatedState(onTurn, `$composer`, 14 and `$dirty` shr 9);
      var turns: Boolean = previewTurns(module, true);
      var var88: Modifier = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(modifier, RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14)) as Shape), CARD_BG, null, 2, null
         ),
         Dp.constructor-impl((float)1),
         CARD_BORDER,
         RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14)) as Shape
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var88);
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
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$CosmeticStage_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -755000429, "C332@13476L728,353@14400L319,348@14213L762,370@15080L810:CosmeticsPage.kt#n5hsct");
      var var94: Modifier = PaddingKt.padding-qDBjuR0$default(
         SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
         Dp.constructor-impl((float)16),
         Dp.constructor-impl((float)16),
         Dp.constructor-impl((float)16),
         0.0F,
         8,
         null
      );
      var `horizontalAlignment$iv`: androidx.compose.ui.Alignment.Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `horizontalAlignment$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 390 shl 3;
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
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 390 shr 6;
      var `$this$CosmeticStage_u24lambda_u241_u243`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1028608408, "C336@13661L58,337@13732L27:CosmeticsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         "PREVIEW", null, TEXT_DIM, TextUnitKt.getSp(10), null, null, null, 0L, null, null, 0L, 0, false, 0, 0, null, null, `$composer`, 3462, 0, 131058
      );
      SpacerKt.Spacer(RowScope.weight$default(`$this$CosmeticStage_u24lambda_u241_u243`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      if (module == null) {
         `$composer`.startReplaceGroup(-1028492035);
         ComposerKt.sourceInformation(`$composer`, "339@13810L63");
         TextKt.Text--4IGK_g(
            "Click a tile",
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
         `$composer`.endReplaceGroup();
      } else if (!turns) {
         `$composer`.startReplaceGroup(-1028096196);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-1028374886);
         ComposerKt.sourceInformation(`$composer`, "341@13943L14,341@13922L35,342@13974L28,343@14040L13,343@14019L34,344@14070L28,345@14115L65");
         var var177: java.lang.String = "‹";
         ComposerKt.sourceInformationMarkerStart(`$composer`, -587361740, "CC(remember):CosmeticsPage.kt#9igjgp");
         var `$i$f$getDp`: Boolean = `$composer`.changed(`turn$delegate`);
         var var70: Any = `$composer`.rememberedValue();
         var var193: Any;
         if (!`$i$f$getDp` && var70 != Composer.Companion.getEmpty()) {
            var193 = var70;
         } else {
            var193 = CosmeticsPageKt::CosmeticStage$lambda$1$0$0$0;
            var177 = "‹";
            `$composer`.updateRememberedValue(var193);
            var193 = var193;
         }

         var `$this$dp$iv`: Function0 = var193 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         TurnButton(var177, `$this$dp$iv`, `$composer`, 6);
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
         var177 = "›";
         ComposerKt.sourceInformationMarkerStart(`$composer`, -587358637, "CC(remember):CosmeticsPage.kt#9igjgp");
         `$i$f$getDp` = `$composer`.changed(`turn$delegate`);
         var70 = `$composer`.rememberedValue();
         if (!`$i$f$getDp` && var70 != Composer.Companion.getEmpty()) {
            var193 = var70;
         } else {
            var193 = CosmeticsPageKt::CosmeticStage$lambda$1$0$1$0;
            var177 = "›";
            `$composer`.updateRememberedValue(var193);
            var193 = var193;
         }

         `$this$dp$iv` = var193 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         TurnButton(var177, `$this$dp$iv`, `$composer`, 6);
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
         TextKt.Text--4IGK_g(
            "Drag to rotate",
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
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var182: Modifier = PaddingKt.padding-VpY3zN4$default(
         ColumnScope.weight$default(
            `$this$CosmeticStage_u24lambda_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         ),
         Dp.constructor-impl((float)12),
         0.0F,
         2,
         null
      );
      var var196: Module = module;
      var var197: java.lang.Boolean = turns;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 668409281, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(turns) or `$composer`.changed(`turn$delegate`);
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10003: Any;
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var10003 = `it$ivx`;
      } else {
         var var79: PointerInputEventHandler = new PointerInputEventHandler(turns, `turn$delegate`) {
            {
               this.$turns = `$turns`;
               this.$turn$delegate = `$turn$delegate`;
            }

            public final Object invoke(PointerInputScope $this$invoke, Continuation<? super Unit> $completion) {
               if (!this.$turns) {
                  return Unit.INSTANCE;
               } else {
                  var var10000: Any = DragGestureDetectorKt.detectDragGestures$default(
                     `$this$invoke`, null, null, null, <unrepresentable>::invoke$lambda$0, `$completion`, 7, null
                  );
                  return if (var10000 === IntrinsicsKt.getCOROUTINE_SUSPENDED()) var10000 else Unit.INSTANCE;
               }
            }

            private static final Unit invoke$lambda$0(State $turn$delegate, PointerInputChange change, Offset drag) {
               change.consume();
               CosmeticsPageKt.access$CosmeticStage$lambda$0(`$turn$delegate`).invoke(java.lang.Float.intBitsToFloat((int)(drag.unbox-impl() shr 32)) * 1.2F);
               return Unit.INSTANCE;
            }
         };
         var196 = module;
         `$composer`.updateRememberedValue(var79);
         var10003 = var79;
      }

      var var96: PointerInputEventHandler = var10003 as PointerInputEventHandler;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var94 = SuspendingPointerInputFilterKt.pointerInput(var182, var196, var197, var96);
      var var105: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var105, false);
      `$changed$iv$ivx` = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var94);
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
      `$changedxx` = 6 or 112 and 48 shr 6;
      var var147: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -282196017, "C:CosmeticsPage.kt#n5hsct");
      if (module == null) {
         `$composer`.startReplaceGroup(-282180115);
         ComposerKt.sourceInformation(`$composer`, "364@14831L13");
         Placeholder(`$composer`, 0);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-282127787);
         ComposerKt.sourceInformation(`$composer`, "366@14882L69");
         CosmeticArtwork(
            module,
            yaw,
            true,
            SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
            `$composer`,
            3456 or 14 and `$dirty` or 112 and `$dirty` shr 3
         );
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var94 = PaddingKt.padding-VpY3zN4$default(
         SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)70)),
         Dp.constructor-impl((float)16),
         0.0F,
         2,
         null
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      `measurePolicy$ivx` = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      `$changed$iv$ivx` = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var94);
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

      label119: {
         `$this$Layout_u24lambda_u240$iv$ivx` = Updater.constructor-impl(`$composer`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         `$changed$ivx` = 14 and `$changed$iv$iv$ivx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
         `$changedxx` = 6 or 112 and 6 shr 6;
         var var148: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 246136515, "C371@15168L65,372@15246L29,373@15288L288,381@15589L29,382@15631L249:CosmeticsPage.kt#n5hsct"
         );
         BoxKt.Box(
            BackgroundKt.background-bw27NRU$default(
               SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)1)),
               CARD_BORDER,
               null,
               2,
               null
            ),
            `$composer`,
            6
         );
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)9)), `$composer`, 6);
         if (module != null) {
            var187 = cosmeticName(module);
            if (var187 != null) {
               break label119;
            }
         }

         var187 = "Preview";
      }

      label114: {
         TextKt.Text--4IGK_g(
            var187,
            null,
            FOREGROUND,
            TextUnitKt.getSp(13),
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
         SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
         if (module != null) {
            var189 = kindNoun(module) + " · " + wearState(module);
            if (var189 != null) {
               break label114;
            }
         }

         var189 = "";
      }

      TextKt.Text--4IGK_g(
         var189,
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

   var var190: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var190 != null) {
      var190.updateScope(CosmeticsPageKt::CosmeticStage$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -155747036, startOffset = 16011, endOffset = 16695)
private fun TurnButton(label: String, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(-155747036);
   ComposerKt.sourceInformation(`$composer`, "C(TurnButton)N(label,onClick)396@16086L39,397@16157L25,405@16556L13,398@16187L506:CosmeticsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(label)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onClick)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-155747036, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TurnButton (CosmeticsPage.kt:395)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 650956203, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var59: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var59);
         var10000 = var59;
      } else {
         var10000 = `$composer$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var43: State = HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6);
      var10000 = HoverableKt.hoverable$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(
                  SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)22)),
                  RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)6)) as Shape
               ),
               if (TurnButton$lambda$1(var43)) CHIP_HOVER else CHIP_BG,
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)1),
            if (TurnButton$lambda$1(var43)) CHIP_HOVER else CARD_BORDER,
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)6)) as Shape
         ),
         `hovered$delegate`,
         false,
         2,
         null
      );
      var var68: MutableInteractionSource = `hovered$delegate`;
      var var69: Any = null;
      var var10003: Boolean = false;
      var var10004: Any = null;
      var var10005: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 650971217, "CC(remember):CosmeticsPage.kt#9igjgp");
      var var54: Boolean = (`$dirty` and 112) == 32;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (!var54 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10006 = `it$ivx`;
      } else {
         var var41: Function0 = CosmeticsPageKt::TurnButton$lambda$2$0;
         var68 = `hovered$delegate`;
         var69 = null;
         var10003 = false;
         var10004 = null;
         var10005 = null;
         `$composer`.updateRememberedValue(var41);
         var10006 = var41;
      }

      var var47: Function0 = var10006 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var48: Modifier = ClickableKt.clickable-O2vRcR0$default(
         (Modifier)var10000, var68, (Indication)var69, var10003, (java.lang.String)var10004, (Role)var10005, var47, 28, null
      );
      var var53: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var var62: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var53, false);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var62, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$this$TurnButton_u24lambda_u243`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1076671839, "C408@16631L56:CosmeticsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         label,
         null,
         FOREGROUND,
         TextUnitKt.getSp(14),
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
         3456 or 14 and `$dirty`,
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

   var var67: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var67 != null) {
      var67.updateScope(CosmeticsPageKt::TurnButton$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 98646880, startOffset = 16908, endOffset = 19336)
private fun CosmeticTile(module: Module, version: Int, onPick: () -> Unit, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(98646880);
   ComposerKt.sourceInformation(
      `$composer`, "C(CosmeticTile)N(module,version,onPick,onChanged)426@17134L39,427@17207L25,444@17757L100,428@17237L2097:CosmeticsPage.kt#n5hsct"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onPick)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 2048 else 1024;
   }

   if (`$composer`.shouldExecute((`$dirty` and 1171) != 1170, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(98646880, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CosmeticTile (CosmeticsPage.kt:422)");
      }

      var enabled: Boolean = module.isEnabled();
      ComposerKt.sourceInformationMarkerStart(`$composer`, 310378439, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var126: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var126);
         var10000 = var126;
      } else {
         var10000 = `$composer$iv`;
      }

      var `isHovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = HoverableKt.hoverable$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(
                  SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)168)),
                  RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)10)) as Shape
               ),
               CARD,
               null,
               2,
               null
            ),
            if (enabled) Dp.constructor-impl((float)2) else Dp.constructor-impl((float)1),
            if (enabled)
               ACCENT
               else
               (
                  if (CosmeticTile$lambda$1(HoverInteractionKt.collectIsHoveredAsState(`isHovered$delegate` as InteractionSource, `$composer`, 6)))
                     CHIP_HOVER
                     else
                     CARD_BORDER
               ),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)10)) as Shape
         ),
         `isHovered$delegate`,
         false,
         2,
         null
      );
      var var180: Boolean = false;
      var var182: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 310398436, "CC(remember):CosmeticsPage.kt#9igjgp");
      var var121: Boolean = (`$dirty` and 896) == 256 or `$composer`.changedInstance(module) or (`$dirty` and 7168) == 2048;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (!var121 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10005 = `it$ivx`;
      } else {
         var var104: Function0 = CosmeticsPageKt::CosmeticTile$lambda$2$0;
         var180 = false;
         var182 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var104);
         var10005 = var104;
      }

      var var111: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var113: Modifier = PaddingKt.padding-3ABfNKs(
         ClickableKt.clickable-oSLSa3U$default(
            (Modifier)var10000, var180, (java.lang.String)var182, (Role)var10003, (MutableInteractionSource)var10004, var111, 15, null
         ),
         Dp.constructor-impl((float)8)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var129: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var113);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var129, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$CosmeticTile_u24lambda_u243`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1361022586, "C451@17901L965,478@18875L453:CosmeticsPage.kt#n5hsct");
      var var131: Modifier = BackgroundKt.background-bw27NRU$default(
         ClipKt.clip(
            SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)124)),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8)) as Shape
         ),
         PREVIEW_BG,
         null,
         2,
         null
      );
      var var135: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var135, false);
      var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var131);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$CosmeticTile_u24lambda_u243_u241`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1870324946, "C459@18163L69:CosmeticsPage.kt#n5hsct");
      CosmeticArtwork(module, 0.0F, false, SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), `$composer`, 3504 or 14 and `$dirty`);
      if (enabled) {
         `$composer`.startReplaceGroup(1870416240);
         ComposerKt.sourceInformation(`$composer`, "461@18276L566");
         var var160: Modifier = PaddingKt.padding-VpY3zN4(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(
                  PaddingKt.padding-3ABfNKs(
                     `$this$CosmeticTile_u24lambda_u243_u241`.align(Modifier.Companion as Modifier, Alignment.Companion.getTopEnd()),
                     Dp.constructor-impl((float)6)
                  ),
                  RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)6)) as Shape
               ),
               ACCENT,
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)7),
            Dp.constructor-impl((float)3)
         );
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(Alignment.Companion.getTopStart(), false);
         var `$changed$iv$ivxx`: Int = 112 and 0 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var160);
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
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivxx`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         var `$changedxxx`: Int = 6 or 112 and 0 shr 6;
         var `$this$CosmeticTile_u24lambda_u243_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 365147224, "C469@18618L206:CosmeticsPage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "On",
            null,
            ACCENT_INK,
            TextUnitKt.getSp(9),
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
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(1870990918);
         `$composer`.endReplaceGroup();
      }

      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var131 = SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)36));
      var135 = Alignment.Companion.getCenterStart();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var135, false);
      `$changed$iv$ivx` = 112 and 54 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var131);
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
      `$changedxx` = 6 or 112 and 54 shr 6;
      `$this$CosmeticTile_u24lambda_u243_u241` = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 840039109, "C482@19019L299:CosmeticsPage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         cosmeticName(module),
         null,
         if (enabled) FOREGROUND else ColorKt.Color(4293784312L),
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
         199680,
         3120,
         120786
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

   var var179: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var179 != null) {
      var179.updateScope(CosmeticsPageKt::CosmeticTile$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -104125674, startOffset = 19513, endOffset = 21428)
private fun CosmeticArtwork(module: Module, yaw: Float, onPlayer: Boolean, modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(-104125674);
   ComposerKt.sourceInformation(`$composer`, "C(CosmeticArtwork)N(module,yaw,onPlayer,modifier)500@19619L38:CosmeticsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changedInstance(module)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(yaw)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(onPlayer)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 2048 else 1024;
   }

   if (`$composer`.shouldExecute((`$dirty` and 1171) != 1170, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-104125674, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CosmeticArtwork (CosmeticsPage.kt:499)");
      }

      var bitmap: ImageBitmap = rememberPreview(module, yaw, onPlayer, `$composer`, 14 and `$dirty` or 112 and `$dirty` or 896 and `$dirty`);
      var kind: CosmeticKind = kindOf(module);
      if (bitmap == null) {
         `$composer`.startReplaceGroup(-1041367648);
         ComposerKt.sourceInformation(`$composer`, "503@19722L13");
         Placeholder(`$composer`, 0);
         `$composer`.endReplaceGroup();
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }

         var var36: ScopeUpdateScope = `$composer`.endRestartGroup();
         if (var36 != null) {
            var36.updateScope(CosmeticsPageKt::CosmeticArtwork$lambda$0);
         }

         return;
      }

      `$composer`.startReplaceGroup(-1041325364);
      `$composer`.endReplaceGroup();
      switch (kind == null ? -1 : CosmeticsPageKt.WhenMappings.$EnumSwitchMapping$0[kind.ordinal()]) {
         case 1:
            `$composer`.startReplaceGroup(-1280512347);
            ComposerKt.sourceInformation(`$composer`, "508@19900L175");
            ImageKt.Image-5h-nEew(
               bitmap,
               null,
               PaddingKt.padding-3ABfNKs(modifier, Dp.constructor-impl((float)6)),
               null,
               ContentScale.Companion.getFit(),
               0.0F,
               null,
               0,
               `$composer`,
               24624,
               232
            );
            `$composer`.endReplaceGroup();
            break;
         case 2:
            `$composer`.startReplaceGroup(-1280500333);
            ComposerKt.sourceInformation(`$composer`, "");
            if (isModelWing(module)) {
               `$composer`.startReplaceGroup(-1040782895);
               ComposerKt.sourceInformation(`$composer`, "517@20310L195");
               ImageKt.Image-5h-nEew(
                  bitmap,
                  null,
                  PaddingKt.padding-3ABfNKs(modifier, Dp.constructor-impl((float)4)),
                  null,
                  ContentScale.Companion.getFit(),
                  0.0F,
                  null,
                  0,
                  `$composer`,
                  24624,
                  232
               );
               `$composer`.endReplaceGroup();
            } else {
               `$composer`.startReplaceGroup(-1040564407);
               ComposerKt.sourceInformation(`$composer`, "524@20535L43");
               WingArtwork(bitmap, PaddingKt.padding-3ABfNKs(modifier, Dp.constructor-impl((float)4)), `$composer`, 0);
               `$composer`.endReplaceGroup();
            }

            `$composer`.endReplaceGroup();
            break;
         case 3:
            `$composer`.startReplaceGroup(-1280482944);
            ComposerKt.sourceInformation(`$composer`, "");
            if (isModelBandana(module)) {
               `$composer`.startReplaceGroup(-1040241263);
               ComposerKt.sourceInformation(`$composer`, "529@20856L195");
               ImageKt.Image-5h-nEew(
                  bitmap,
                  null,
                  PaddingKt.padding-3ABfNKs(modifier, Dp.constructor-impl((float)6)),
                  null,
                  ContentScale.Companion.getFit(),
                  0.0F,
                  null,
                  0,
                  `$composer`,
                  24624,
                  232
               );
               `$composer`.endReplaceGroup();
            } else {
               `$composer`.startReplaceGroup(-1040022465);
               ComposerKt.sourceInformation(`$composer`, "536@21098L36,536@21081L53");
               var var35: Modifier = modifier;
               ComposerKt.sourceInformationMarkerStart(`$composer`, -1280474150, "CC(remember):CosmeticsPage.kt#9igjgp");
               var var29: Boolean = `$composer`.changedInstance(bitmap);
               var var31: Any = `$composer`.rememberedValue();
               var var40: Any;
               if (!var29 && var31 != Composer.Companion.getEmpty()) {
                  var40 = var31;
               } else {
                  var40 = CosmeticsPageKt::CosmeticArtwork$lambda$1$0;
                  var35 = modifier;
                  `$composer`.updateRememberedValue(var40);
                  var40 = var40;
               }

               var var21: Function1 = var40 as Function1;
               ComposerKt.sourceInformationMarkerEnd(`$composer`);
               CanvasKt.Canvas(var35, var21, `$composer`, 14 and `$dirty` shr 9);
               `$composer`.endReplaceGroup();
            }

            `$composer`.endReplaceGroup();
            break;
         case 4:
            `$composer`.startReplaceGroup(-1280471732);
            ComposerKt.sourceInformation(`$composer`, "538@21190L37,538@21173L54");
            var var10000: Modifier = modifier;
            ComposerKt.sourceInformationMarkerStart(`$composer`, -1280471205, "CC(remember):CosmeticsPage.kt#9igjgp");
            var `invalid$iv`: Boolean = `$composer`.changedInstance(bitmap);
            var `it$iv`: Any = `$composer`.rememberedValue();
            var var38: Any;
            if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
               var38 = `it$iv`;
            } else {
               var38 = CosmeticsPageKt::CosmeticArtwork$lambda$2$0;
               var10000 = modifier;
               `$composer`.updateRememberedValue(var38);
               var38 = var38;
            }

            var var19: Function1 = var38 as Function1;
            ComposerKt.sourceInformationMarkerEnd(`$composer`);
            CanvasKt.Canvas(var10000, var19, `$composer`, 14 and `$dirty` shr 9);
            `$composer`.endReplaceGroup();
            break;
         default:
            `$composer`.startReplaceGroup(-1280469338);
            ComposerKt.sourceInformation(`$composer`, "539@21244L176");
            ImageKt.Image-5h-nEew(
               bitmap,
               null,
               PaddingKt.padding-3ABfNKs(modifier, Dp.constructor-impl((float)12)),
               null,
               ContentScale.Companion.getFit(),
               0.0F,
               null,
               0,
               `$composer`,
               24624,
               232
            );
            `$composer`.endReplaceGroup();
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var37: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var37 != null) {
      var37.updateScope(CosmeticsPageKt::CosmeticArtwork$lambda$3);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 308158786, startOffset = 21839, endOffset = 23859)
private fun WingArtwork(bitmap: ImageBitmap, modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(308158786);
   ComposerKt.sourceInformation(`$composer`, "C(WingArtwork)N(bitmap,modifier)556@21913L41,557@21976L1881,557@21959L1898:CosmeticsPage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if ((if ((`$changed` and 8) == 0) `$composer`.changed(bitmap) else `$composer`.changedInstance(bitmap))) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(308158786, `$dirty`, -1, "dev.octoclient.integration.oneconfig.WingArtwork (CosmeticsPage.kt:555)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -212147669, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `invalid$iv`: Boolean = (`$dirty` and 14) == 4 || (`$dirty` and 8) != 0 && `$composer`.changed(bitmap);
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
         var10000 = `it$iv`;
      } else {
         var `value$iv`: Any = opaqueBounds(bitmap);
         `$composer`.updateRememberedValue(`value$iv`);
         var10000 = `value$iv`;
      }

      var var6: Rect = var10000 as Rect;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = modifier;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -212143813, "CC(remember):CosmeticsPage.kt#9igjgp");
      `invalid$iv` = `$composer`.changed(var6) or ((`$dirty` and 14) == 4 || (`$dirty` and 8) != 0 && `$composer`.changedInstance(bitmap));
      `it$iv` = `$composer`.rememberedValue();
      var var25: Any;
      if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
         var25 = `it$iv`;
      } else {
         var25 = CosmeticsPageKt::WingArtwork$lambda$1$0;
         var10000 = modifier;
         `$composer`.updateRememberedValue(var25);
         var25 = var25;
      }

      var var16: Function1 = var25 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas((Modifier)var10000, var16, `$composer`, 14 and `$dirty` shr 3);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var24: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var24 != null) {
      var24.updateScope(CosmeticsPageKt::WingArtwork$lambda$2);
   }
}

private fun opaqueBounds(bitmap: ImageBitmap): Rect {
   var pixels: PixelMap = ImageBitmapKt.toPixelMap$default(bitmap, 0, 0, 0, 0, null, 0, 0, 127, null);
   var step: Int = if (bitmap.getWidth() <= 256 && bitmap.getHeight() <= 256) 1 else 2;
   var minX: Int = bitmap.getWidth();
   var minY: Int = bitmap.getHeight();
   var maxX: Int = -1;
   var maxY: Int = -1;

   for (int y = 0; y < bitmap.getHeight(); y += step) {
      for (int x = 0; x < bitmap.getWidth(); x += step) {
         if (Color.getAlpha-impl(pixels.get-WaAFU9c(x, y)) > 0.5F) {
            if (x < minX) {
               minX = x;
            }

            if (x > maxX) {
               maxX = x;
            }

            if (y < minY) {
               minY = y;
            }

            if (y > maxY) {
               maxY = y;
            }
         }
      }
   }

   return if (maxX < 0)
      new Rect(0.0F, 0.0F, (float)bitmap.getWidth(), (float)bitmap.getHeight())
      else
      new Rect((float)minX, (float)minY, (float)(maxX + 1), (float)(maxY + 1));
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -380623777, startOffset = 24768, endOffset = 25400)
private fun Placeholder() {
   `$composer` = `$composer`.startRestartGroup(-380623777);
   ComposerKt.sourceInformation(`$composer`, "C(Placeholder)638@24792L606:CosmeticsPage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-380623777, `$changed`, -1, "dev.octoclient.integration.oneconfig.Placeholder (CosmeticsPage.kt:637)");
      }

      var `horizontalAlignment$iv`: androidx.compose.ui.Alignment.Horizontal = Alignment.Companion.getCenterHorizontally();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `modifier$iv`: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), `horizontalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$iv`);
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
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$Placeholder_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 432431431, "C639@24890L394,639@24861L423,652@25293L29,653@25331L61:CosmeticsPage.kt#n5hsct");
      var var43: Modifier = SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)26));
      ComposerKt.sourceInformationMarkerStart(`$composer`, -955881133, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var46: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var46 = CosmeticsPageKt::Placeholder$lambda$0$0$0;
         `$composer`.updateRememberedValue(var46);
         var46 = var46;
      } else {
         var46 = `it$iv`;
      }

      var var39: Function1 = var46 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas(var43, var39, `$composer`, 54);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "No Image", null, ICON_COLOR, TextUnitKt.getSp(10), null, null, null, 0L, null, null, 0L, 0, false, 0, 0, null, null, `$composer`, 3462, 0, 131058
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

   var var45: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var45 != null) {
      var45.updateScope(CosmeticsPageKt::Placeholder$lambda$1);
   }
}

private fun DrawScope.drawHead(bitmap: ImageBitmap, bandana: Boolean) {
   var side: Float = Math.min(
         java.lang.Float.intBitsToFloat((int)(`$this$drawHead`.getSize-NH-jbRc() shr 32)),
         java.lang.Float.intBitsToFloat((int)(`$this$drawHead`.getSize-NH-jbRc() and 4294967295L))
      )
      * 0.66F;
   var var21: Float = (java.lang.Float.intBitsToFloat((int)(`$this$drawHead`.getSize-NH-jbRc() shr 32)) - side) / 2.0F;
   var var24: Float = (java.lang.Float.intBitsToFloat((int)(`$this$drawHead`.getSize-NH-jbRc() and 4294967295L)) - side) / 2.0F;
   var var26: Rect = new Rect(var21, var24, var21 + side, var24 + side);
   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$drawHead`,
      BODY_HEAD,
      var26.getTopLeft-F1C5BW0(),
      var26.getSize-NH-jbRc(),
      CornerRadius.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(side * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(side * 0.1F) and 4294967295L
      ),
      null,
      0.0F,
      null,
      0,
      240,
      null
   );
   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$drawHead`,
      HEAD_EYE,
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(var26.getLeft() + side * 0.26F) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            var26.getTop() + side * 0.44F
         ) and 4294967295L
      ),
      Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(side * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(side * 0.1F) and 4294967295L),
      CornerRadius.constructor-impl((long)java.lang.Float.floatToRawIntBits(2.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(2.0F) and 4294967295L),
      null,
      0.0F,
      null,
      0,
      240,
      null
   );
   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$drawHead`,
      HEAD_EYE,
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(var26.getLeft() + side * 0.64F) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            var26.getTop() + side * 0.44F
         ) and 4294967295L
      ),
      Size.constructor-impl((long)java.lang.Float.floatToRawIntBits(side * 0.1F) shl 32 or (long)java.lang.Float.floatToRawIntBits(side * 0.1F) and 4294967295L),
      CornerRadius.constructor-impl((long)java.lang.Float.floatToRawIntBits(2.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(2.0F) and 4294967295L),
      null,
      0.0F,
      null,
      0,
      240,
      null
   );
   var var35: Face = headSource(bitmap);
   if (bandana) {
      drawArtwork(
         `$this$drawHead`,
         bitmap,
         roundedPath(
            new Rect(var26.getLeft() - side * 0.02F, var26.getTop() + side * 0.1F, var26.getRight() + side * 0.02F, var26.getTop() + side * 0.32F),
            side * 0.06F
         ),
         var35
      );
      var var40: Float = var26.getRight() - side * 0.03F;
      var var48: Float = var26.getTop() + side * 0.14F;
      var var51: Float = side * 0.12F;
      drawArtwork(`$this$drawHead`, bitmap, roundedPath(new Rect(var40, var48, var40 + side * 0.12F, var48 + side * 0.12F), side * 0.05F), var35);
      var var55: Path = Path_nonAndroidKt.Path();
      var55.moveTo(var40 + var51 * 0.4F, var48 + var51 * 0.7F);
      var55.lineTo(var40 + var51 * 1.9F, var48 + var51 * 2.4F);
      var55.lineTo(var40 + var51 * 0.7F, var48 + var51 * 2.2F);
      var55.close();
      drawArtwork(`$this$drawHead`, bitmap, var55, var35);
   } else {
      drawArtwork(
         `$this$drawHead`,
         bitmap,
         roundedPath(
            new Rect(var26.getLeft() + side * 0.1F, var26.getTop() - side * 0.42F, var26.getRight() - side * 0.1F, var26.getTop() + side * 0.2F), side * 0.09F
         ),
         var35
      );
      drawArtwork(
         `$this$drawHead`,
         bitmap,
         roundedPath(
            new Rect(var26.getLeft() - side * 0.18F, var26.getTop() + side * 0.14F, var26.getRight() + side * 0.18F, var26.getTop() + side * 0.34F),
            side * 0.09F
         ),
         var35
      );
   }
}

private fun roundedPath(r: Rect, radius: Float): Path {
   var var2: Path = Path_nonAndroidKt.Path();
   Path.addRoundRect$default(
      var2,
      RoundRectKt.RoundRect-sniSvfs(
         r,
         CornerRadius.constructor-impl(
            (long)java.lang.Float.floatToRawIntBits(radius) shl 32 or (long)java.lang.Float.floatToRawIntBits(radius) and 4294967295L
         )
      ),
      null,
      2,
      null
   );
   return var2;
}

private fun DrawScope.drawArtwork(bitmap: ImageBitmap, shape: Path, source: Face?) {
   label19: {
      var bounds: Rect = shape.getBounds();
      var var10000: Face = source;
      if (source == null) {
         var10000 = new Face(0, 0, bitmap.getWidth(), bitmap.getHeight());
      }

      var src: Face = var10000;
      var `path$iv`: Path = shape;
      var `clipOp$iv`: Int = ClipOp.Companion.getIntersect-rtfAjoo();
      var `$this$withTransform$iv$iv`: DrawScope = `$this$drawArtwork`;
      var `$this$withTransform_u24lambda_u240$iv$iv`: DrawContext = `$this$drawArtwork`.getDrawContext();
      var `previousSize$iv$iv`: Long = `$this$withTransform_u24lambda_u240$iv$iv`.getSize-NH-jbRc();
      `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().save();

      try {
         `$this$withTransform_u24lambda_u240$iv$iv`.getTransform().clipPath-mtrdD-E(`path$iv`, `clipOp$iv`);
         DrawScope.drawImage-AZ2fEMs$default(
            `$this$withTransform$iv$iv`,
            bitmap,
            IntOffset.constructor-impl((long)src.getLeft() shl 32 or (long)src.getTop() and 4294967295L),
            IntSize.constructor-impl((long)src.getWidth() shl 32 or (long)src.getHeight() and 4294967295L),
            IntOffset.constructor-impl((long)((int)bounds.getLeft()) shl 32 or (long)((int)bounds.getTop()) and 4294967295L),
            IntSize.constructor-impl(
               (long)RangesKt.coerceAtLeast((int)(bounds.getRight() - bounds.getLeft()), 1) shl 32 or (long)RangesKt.coerceAtLeast(
                  (int)(bounds.getBottom() - bounds.getTop()), 1
               ) and 4294967295L
            ),
            0.0F,
            null,
            null,
            0,
            FilterQuality.Companion.getMedium-f-v9h1I(),
            480,
            null
         );
      } catch (java.lang.Throwable var26) {
         `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().restore();
         `$this$withTransform_u24lambda_u240$iv$iv`.setSize-uvyYCjk(`previousSize$iv$iv`);
      }

      `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().restore();
      `$this$withTransform_u24lambda_u240$iv$iv`.setSize-uvyYCjk(`previousSize$iv$iv`);
   }
}

@JvmSynthetic
fun `drawArtwork$default`(var0: DrawScope, var1: ImageBitmap, var2: Path, var3: Face, var4: Int, var5: Any) {
   if ((var4 and 4) != 0) {
      var3 = null;
   }

   drawArtwork(var0, var1, var2, var3);
}

private fun headSource(bitmap: ImageBitmap): Face {
   return if (bitmap.getWidth() % 64 == 0 && bitmap.getHeight() % 64 == 0)
      new Face(40, 8, 8, 8)
      else
      (if (bitmap.getWidth() % 32 == 0 && bitmap.getHeight() % 32 == 0) new Face(8, 8, 8, 8) else new Face(0, 0, bitmap.getWidth(), bitmap.getHeight()));
}

private fun previewKey(module: Module): String {
   var entry: CosmeticCatalog.Entry = if ((module as? CatalogCosmetic) != null) (module as? CatalogCosmetic).entry() else null;
   var var10000: java.lang.String;
   if (entry != null) {
      var10000 = entry.type() + ":" + entry.id();
   } else {
      var10000 = module.getName();
   }

   return var10000;
}

private fun previewTurns(module: Module?, onPlayer: Boolean): Boolean {
   if (module != null && onPlayer) {
      var var10000: CatalogCosmetic = module as? CatalogCosmetic;
      if ((module as? CatalogCosmetic) != null) {
         var var4: CosmeticCatalog.Entry = var10000.entry();
         if (var4 != null) {
            if (!PlayerPreviewRenderer.supports(var4.type())) {
               return false;
            }

            if (kindOf(module) === CosmeticKind.WINGS) {
               var var5: java.util.List = var4.modelPaths();
               if (var5.isEmpty()) {
                  return false;
               }
            }

            return true;
         }
      }

      return false;
   } else {
      return false;
   }
}

@Composable
@FunctionKeyMeta(key = -2144971275, startOffset = 30347, endOffset = 31486)
private fun rememberPreview(module: Module, yaw: Float, onPlayer: Boolean): ImageBitmap? {
   `$composer`.startReplaceGroup(-2144971275);
   ComposerKt.sourceInformation(
      `$composer`, "C(rememberPreview)N(module,yaw,onPlayer)801@30722L95,807@31119L54,808@31190L21,811@31365L49:CosmeticsPage.kt#n5hsct"
   );
   if (ComposerKt.isTraceInProgress()) {
      ComposerKt.traceEventStart(-2144971275, `$changed`, -1, "dev.octoclient.integration.oneconfig.rememberPreview (CosmeticsPage.kt:796)");
   }

   var bucket: Int = if (previewTurns(module, onPlayer)) Math.round(yaw / 15.0F) else 0;
   ComposerKt.sourceInformationMarkerStart(`$composer`, 266918900, "CC(remember):CosmeticsPage.kt#9igjgp");
   var loaded: Boolean = `$composer`.changed(module) or `$composer`.changed(bucket) or (
      (`$changed` and 896 xor 384) > 256 && `$composer`.changed(onPlayer) || (`$changed` and 384) == 256
   );
   var `$i$f$cache`: Any = `$composer`.rememberedValue();
   var var10000: Any;
   if (!loaded && `$i$f$cache` != Composer.Companion.getEmpty()) {
      var10000 = (ImageBitmap)`$i$f$cache`;
   } else {
      var `$i$f$cachex`: Any = previewBytes(module, (float)bucket * 15.0F, onPlayer);
      `$composer`.updateRememberedValue(`$i$f$cachex`);
      var10000 = (ImageBitmap)`$i$f$cachex`;
   }

   var source: ByteArray = var10000 as byte[];
   ComposerKt.sourceInformationMarkerEnd(`$composer`);
   if (source == null) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }

      `$composer`.endReplaceGroup();
      return null;
   } else {
      var key: java.lang.String = "octoclient-cosmetic-" + previewKey(module) + "-" + bucket + "-" + onPlayer;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 266931563, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(source) or `$composer`.changed(key);
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivx`;
      } else {
         var `it$iv`: Any = new Bytes(source, key);
         `$composer`.updateRememberedValue(`it$iv`);
         var10000 = `it$iv`;
      }

      var state: Bytes = var10000 as Bytes;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var20: ImageState = RememberImageKt.rememberImage(state as ImageSource, `$composer`, 0);
      var var21: ImageBitmap = if ((var20 as? Loaded) != null) (var20 as? Loaded).getImage() else null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 266939430, "CC(remember):CosmeticsPage.kt#9igjgp");
      var `invalid$ivxx`: Boolean = `$composer`.changed(module);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivxx` && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxx`;
      } else {
         var var32: Any = new ImageBitmap[1];
         `$composer`.updateRememberedValue(var32);
         var10000 = var32;
      }

      `$i$f$cache` = var10000 as ImageBitmap[];
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      if (var21 != null) {
         ((Object[])`$i$f$cache`)[0] = var21;
      }

      var10000 = var21;
      if (var21 == null) {
         var10000 = (ImageBitmap)((Object[])`$i$f$cache`)[0];
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }

      `$composer`.endReplaceGroup();
      return var10000;
   }
}

private fun isModelWing(module: Module): Boolean {
   var var10000: CatalogCosmetic = module as? CatalogCosmetic;
   if ((module as? CatalogCosmetic) != null) {
      var var1: CosmeticCatalog.Entry = var10000.entry();
      if (var1 != null) {
         var var2: java.util.List = var1.modelPaths();
         if (var2 != null) {
            return !var2.isEmpty();
         }
      }
   }

   return false;
}

private fun isModelBandana(module: Module): Boolean {
   var var10000: CatalogCosmetic = module as? CatalogCosmetic;
   if ((module as? CatalogCosmetic) != null) {
      var var1: CosmeticCatalog.Entry = var10000.entry();
      if (var1 != null) {
         var var2: java.util.List = var1.modelPaths();
         if (var2 != null) {
            return !var2.isEmpty();
         }
      }
   }

   return false;
}

private fun previewBytes(module: Module, yaw: Float, onPlayer: Boolean): ByteArray? {
   if (module is CatalogCosmetic) {
      var texture: CosmeticCatalog.Entry = (module as CatalogCosmetic).entry();
      if (previewTurns(module, onPlayer)) {
         var path: ByteArray = PlayerPreviewRenderer.render(texture, texture.type(), yaw + kindYaw(kindOf(module)), 256);
         if (path != null) {
            return path;
         }
      }

      var var10000: CosmeticKind = kindOf(module);
      switch (var10000 == null ? -1 : CosmeticsPageKt.WhenMappings.$EnumSwitchMapping$0[var10000.ordinal()]) {
         case 1:
            var var21: ByteArray = CatalogPreviewRenderer.capes(texture, 256);
            if (var21 != null) {
               return var21;
            }
            break;
         case 2:
            var var20: ByteArray = CatalogPreviewRenderer.wings(texture, 256);
            if (var20 != null) {
               return var20;
            }
            break;
         case 3:
            var var28: java.util.List = texture.modelPaths();
            if (!var28.isEmpty()) {
               var ignored: ByteArray = CatalogPreviewRenderer.bandanas(texture, 256);
               if (ignored != null) {
                  return ignored;
               }
            }
         default:
      }
   }

   var var29: Identifier = textureOf(module);
   if (var29 == null) {
      return null;
   } else {
      label110: {
         var var18: java.lang.String = "assets/" + var29.getNamespace() + "/" + var29.getPath();

         var var5: Closeable;
         try {
            label64: {
               var var19: ClassLoader = CosmeticsOneConfigPage.class.getClassLoader();
               if (var19 != null) {
                  var var22: InputStream = var19.getResourceAsStream(var18);
                  if (var22 != null) {
                     var var7: Closeable = var22;
                     var it: java.lang.Throwable = null;

                     try {
                        try {
                           var var26: ByteArray = ByteStreamsKt.readBytes(var7 as InputStream);
                        } catch (java.lang.Throwable var11) {
                           it = var11;
                           throw var11;
                        }
                     } catch (java.lang.Throwable var12) {
                        CloseableKt.closeFinally(var7, it);
                     }

                     var30 = var7;
                     CloseableKt.closeFinally(var7, null);
                     break label64;
                  }
               }

               var30 = null;
            }

            var5 = var30;
         } catch (java.lang.Throwable var13) {
            var5 = null;
         }

         return (byte[])var5;
      }
   }
}

private fun textureOf(module: Module): Identifier? {
   var var10000: Identifier;
   switch (SwitchBootstraps.typeSwitch<"typeSwitch",CatalogCosmetic,Cape>(module, 0)) {
      case 0:
         var10000 = (module as CatalogCosmetic).entry().texture();
         break;
      case 1:
         var10000 = (module as Cape).texture();
         break;
      default:
         var10000 = null;
   }

   return var10000;
}

private fun kindOf(module: Module): CosmeticKind? {
   return if ((module as? CosmeticPart) != null) (module as? CosmeticPart).kind() else null;
}

private fun cosmeticName(module: Module): String {
   var var10000: CatalogCosmetic = module as? CatalogCosmetic;
   if ((module as? CatalogCosmetic) != null) {
      var var1: CosmeticCatalog.Entry = var10000.entry();
      if (var1 != null) {
         var var2: java.lang.String = var1.name();
         if (var2 != null) {
            return var2;
         }
      }
   }

   var var3: java.lang.String = module.getName();
   return var3;
}

private fun kindYaw(kind: CosmeticKind?): Float {
   var var10000: Float;
   switch (kind == null ? -1 : CosmeticsPageKt.WhenMappings.$EnumSwitchMapping$0[kind.ordinal()]) {
      case 1:
         var10000 = 150.0F;
         break;
      case 2:
         var10000 = 150.0F;
         break;
      case 3:
         var10000 = -25.0F;
         break;
      case 4:
         var10000 = -25.0F;
         break;
      default:
         var10000 = 0.0F;
   }

   return var10000;
}

private fun kindNoun(module: Module): String {
   var var9: java.lang.String;
   label42: {
      var var10000: CatalogCosmetic = module as? CatalogCosmetic;
      if ((module as? CatalogCosmetic) != null) {
         var var7: CosmeticCatalog.Entry = var10000.entry();
         if (var7 != null) {
            var9 = var7.type();
            if (var9 != null) {
               var9 = var9.toLowerCase(Locale.ROOT);
               if (var9 != null) {
                  break label42;
               }
            }
         }
      }

      var var10: CosmeticKind = kindOf(module);
      if (var10 != null && var10.title != null) {
         var9 = var10.title.toLowerCase(Locale.ROOT);
         if (var9 != null) {
            var9 = StringsKt.removeSuffix(var9, "s");
            break label42;
         }
      }

      var9 = "cosmetic";
   }

   if (var9.length() > 0) {
      var var13: StringBuilder = new StringBuilder();
      var var14: java.lang.String = java.lang.String.valueOf(var9.charAt(0));
      var var15: java.lang.String = var14.toUpperCase(Locale.ROOT);
      var var16: StringBuilder = var13.append(var15);
      var var10001: java.lang.String = var9.substring(1);
      var9 = var16.append(var10001).toString();
   } else {
      var9 = var9;
   }

   return var9;
}

private fun wearState(module: Module): String {
   return if (module.isEnabled()) "Equipped" else "Not equipped";
}

private fun enabledSummary(cosmetics: List<Module>): String {
   var `$this$count$iv`: java.lang.Iterable = cosmetics;
   var var10000: Int;
   if (cosmetics is java.util.Collection && (cosmetics as java.util.Collection).isEmpty()) {
      var10000 = 0;
   } else {
      var `count$iv`: Int = 0;

      for (Object element$iv : $this$count$iv) {
         if ((`element$iv` as Module).isEnabled()) {
            if (++`count$iv` < 0) {
               CollectionsKt.throwCountOverflow();
            }
         }
      }

      var10000 = `count$iv`;
   }

   return var10000 + " of " + cosmetics.size() + " enabled · click a tile to put it on or take it off";
}

private fun matchesSearch(module: Module, query: String): Boolean {
   var var10000: java.lang.String = StringsKt.trim(query).toString().toLowerCase(Locale.ROOT);
   if (var10000.length() == 0) {
      return true;
   } else {
      var entry: CosmeticCatalog.Entry;
      var var5: StringBuilder;
      var var12: java.lang.String;
      label35: {
         entry = if ((module as? CatalogCosmetic) != null) (module as? CatalogCosmetic).entry() else null;
         var5 = new StringBuilder();
         var5.append(cosmeticName(module)).append(' ');
         var var10001: CosmeticKind = kindOf(module);
         if (var10001 != null) {
            var12 = var10001.title;
            if (var10001.title != null) {
               break label35;
            }
         }

         var12 = "";
      }

      var5.append(var12);
      if (entry != null) {
         var10000 = entry.type();
         if (var10000 != null) {
            var5.append(' ').append(var10000);
         }
      }

      var var11: java.lang.String = var5.toString().toLowerCase(Locale.ROOT);
      return StringsKt.contains$default(var11, var10000, false, 2, null);
   }
}

private fun cosmeticKinds(cosmetics: List<Module>): List<CosmeticKind> {
   var `$this$filter$iv`: java.lang.Iterable = cosmetics;
   var `destination$iv$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv$iv : $this$mapNotNull$iv) {
      var var10000: CosmeticKind = kindOf(var10 as Module);
      if (var10000 != null) {
         `destination$iv$iv`.add(var10000);
      }
   }

   var present: java.util.Set = CollectionsKt.toSet(`destination$iv$iv` as java.util.List);
   `$this$filter$iv` = CosmeticsPageKt.EntriesMappings.entries$0 as java.lang.Iterable;
   `destination$iv$iv` = new ArrayList();

   for (Object element$iv$iv : $this$mapNotNull$iv) {
      if (present.contains(var21 as CosmeticKind)) {
         `destination$iv$iv`.add(var21);
      }
   }

   return `destination$iv$iv` as java.util.List<CosmeticKind>;
}

private fun cosmeticsByKind(): List<Module> {
   var order: EnumEntries = CosmeticsPageKt.EntriesMappings.entries$0;
   var var10000: java.util.List = ModuleManager.get().getByCategory(ModuleCategory.COSMETICS);
   var `$this$filter$iv`: java.lang.Iterable = var10000;
   var `destination$iv$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : $this$filter$iv) {
      label24: {
         var module: Module = `element$iv$iv` as Module;
         if (KIND_FILTER != null) {
            var var11: CosmeticKind = kindOf(module);
            if (!((if (var11 != null) var11.name() else null) == KIND_FILTER)) {
               var12 = false;
               break label24;
            }
         }

         var12 = true;
      }

      if (var12) {
         `destination$iv$iv`.add(`element$iv$iv`);
      }
   }

   return CollectionsKt.sortedWith(
      `destination$iv$iv` as java.util.List,
      ComparisonsKt.compareBy(new Function1[]{CosmeticsPageKt::cosmeticsByKind$lambda$1, CosmeticsPageKt::cosmeticsByKind$lambda$2})
   );
}

public fun cosmeticsPage(): OneConfigPage {
   return new CosmeticsOneConfigPage();
}

fun `CosmeticsGallery$lambda$3`(`$filter$delegate`: MutableState<CosmeticKind>): CosmeticKind {
   return (`$filter$delegate` as State).getValue() as CosmeticKind;
}

fun `CosmeticsGallery$lambda$4`(`$filter$delegate`: MutableState<CosmeticKind>, var1: CosmeticKind) {
   `$filter$delegate`.setValue(var1);
}

fun `CosmeticsGallery$lambda$6`(`$search$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$search$delegate` as State).getValue() as java.lang.String;
}

fun `CosmeticsGallery$lambda$7`(`$search$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$search$delegate`.setValue(var1);
}

fun `CosmeticsGallery$lambda$9`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `CosmeticsGallery$lambda$10`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `CosmeticsGallery$lambda$12`(`$previewName$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$previewName$delegate` as State).getValue() as java.lang.String;
}

fun `CosmeticsGallery$lambda$13`(`$previewName$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$previewName$delegate`.setValue(var1);
}

fun `CosmeticsGallery$lambda$15`(`$yaw$delegate`: MutableFloatState): Float {
   return (`$yaw$delegate` as FloatState).getFloatValue();
}

fun `CosmeticsGallery$lambda$16`(`$yaw$delegate`: MutableFloatState, var1: Float) {
   `$yaw$delegate`.setFloatValue(var1);
}

fun `Chip$lambda$1`(`$isHovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$isHovered$delegate`.getValue() as java.lang.Boolean;
}

fun `CosmeticStage$lambda$0`(`$turn$delegate`: State<? extends Function1<? super java.lang.Float, Unit>>): (java.lang.Float?) -> Unit {
   return `$turn$delegate`.getValue() as Function1<java.lang.Float, Unit>;
}

fun `TurnButton$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `CosmeticTile$lambda$1`(`$isHovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$isHovered$delegate`.getValue() as java.lang.Boolean;
}

fun `CosmeticsGallery$lambda$20$0$0`(`$yaw$delegate`: MutableFloatState, delta: Float): Unit {
   var next: Float = (CosmeticsGallery$lambda$15(`$yaw$delegate`) - delta) % 360.0F;
   CosmeticsGallery$lambda$16(`$yaw$delegate`, next);
   CosmeticGalleryState.INSTANCE.setYaw(next);
   return Unit.INSTANCE;
}

fun `CosmeticsGallery$lambda$20$1$0$0`(`$filter$delegate`: MutableState, it: CosmeticKind): Unit {
   CosmeticsGallery$lambda$4(`$filter$delegate`, it);
   CosmeticGalleryState.INSTANCE.setFilter(it);
   return Unit.INSTANCE;
}

fun `CosmeticsGallery$lambda$20$1$1$0`(`$search$delegate`: MutableState, it: java.lang.String): Unit {
   CosmeticsGallery$lambda$7(`$search$delegate`, it);
   CosmeticGalleryState.INSTANCE.setSearch(it);
   return Unit.INSTANCE;
}

fun `CosmeticsGallery$lambda$20$1$3$0`(
   `$shown`: java.util.List, `$version$delegate`: MutableIntState, `$previewName$delegate`: MutableState, `$this$LazyVerticalGrid`: LazyGridScope
): Unit {
   var `contentType$iv`: Function1 = CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$1.INSTANCE;
   `$this$LazyVerticalGrid`.items(
      `$shown`.size(),
      null,
      null,
      new CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$4(`contentType$iv`, `$shown`),
      ComposableLambdaKt.composableLambdaInstance(
         -1117249557,
         true,
         new CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$5(`$shown`, `$version$delegate`, `$previewName$delegate`)
      ) as Function4
   );
   return Unit.INSTANCE;
}

fun `CosmeticsGallery$lambda$21`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   CosmeticsGallery(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `KindFilterRow$lambda$1$0$0$0`(`$onSelect`: Function1, `$kind`: CosmeticKind): Unit {
   `$onSelect`.invoke(`$kind`);
   return Unit.INSTANCE;
}

fun `KindFilterRow$lambda$2`(
   `$kinds`: java.util.List, `$selected`: CosmeticKind, `$onSelect`: Function1, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   KindFilterRow(`$kinds`, `$selected`, `$onSelect`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `Chip$lambda$4`(`$label`: java.lang.String, `$selected`: Boolean, `$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   Chip(`$label`, `$selected`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CosmeticStage$lambda$1$0$0$0`(`$turn$delegate`: State): Unit {
   CosmeticStage$lambda$0(`$turn$delegate`).invoke(-30.0F);
   return Unit.INSTANCE;
}

fun `CosmeticStage$lambda$1$0$1$0`(`$turn$delegate`: State): Unit {
   CosmeticStage$lambda$0(`$turn$delegate`).invoke(30.0F);
   return Unit.INSTANCE;
}

fun `CosmeticStage$lambda$2`(
   `$module`: Module, `$version`: Int, `$yaw`: Float, `$onTurn`: Function1, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   CosmeticStage(`$module`, `$version`, `$yaw`, `$onTurn`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `TurnButton$lambda$2$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `TurnButton$lambda$4`(`$label`: java.lang.String, `$onClick`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   TurnButton(`$label`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CosmeticTile$lambda$2$0`(`$onPick`: Function0, `$module`: Module, `$onChanged`: Function0): Unit {
   `$onPick`.invoke();
   `$module`.toggle();
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `CosmeticTile$lambda$4`(
   `$module`: Module, `$version`: Int, `$onPick`: Function0, `$onChanged`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   CosmeticTile(`$module`, `$version`, `$onPick`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CosmeticArtwork$lambda$0`(
   `$module`: Module, `$yaw`: Float, `$onPlayer`: Boolean, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   CosmeticArtwork(`$module`, `$yaw`, `$onPlayer`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CosmeticArtwork$lambda$1$0`(`$bitmap`: ImageBitmap, `$this$Canvas`: DrawScope): Unit {
   drawHead(`$this$Canvas`, `$bitmap`, true);
   return Unit.INSTANCE;
}

fun `CosmeticArtwork$lambda$2$0`(`$bitmap`: ImageBitmap, `$this$Canvas`: DrawScope): Unit {
   drawHead(`$this$Canvas`, `$bitmap`, false);
   return Unit.INSTANCE;
}

fun `CosmeticArtwork$lambda$3`(
   `$module`: Module, `$yaw`: Float, `$onPlayer`: Boolean, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   CosmeticArtwork(`$module`, `$yaw`, `$onPlayer`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `WingArtwork$lambda$1$0`(`$crop`: Rect, `$bitmap`: ImageBitmap, `$this$Canvas`: DrawScope): Unit {
   label19: {
      var pad: Float = Math.min(
            java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)),
            java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L))
         )
         * 0.05F;
      var var42: Float = RangesKt.coerceAtLeast(java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) - pad * 2.0F, 1.0F);
      var var45: Float = RangesKt.coerceAtLeast(java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) - pad * 2.0F, 1.0F);
      var var47: Float = RangesKt.coerceAtLeast((`$crop`.getRight() - `$crop`.getLeft()) / (`$crop`.getBottom() - `$crop`.getTop()), 0.01F);
      var var49: Float = var45;
      var var52: Float = var45 * var47;
      var var53: Float = var45 * 0.04F;
      var var56: Float = var52 * 2.0F + var45 * 0.04F;
      if (var52 * 2.0F + var45 * 0.04F > var42) {
         var var60: Float = var42 / var56;
         var52 *= var42 / var56;
         var49 = var45 * (var42 / var56);
         var53 *= var60;
      }

      var var61: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) / 2.0F;
      var var65: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) / 2.0F + var53 / 2.0F;
      var var67: Float = var61 - var49 / 2.0F;
      var var68: Long = IntOffset.constructor-impl(
         (long)MathKt.roundToInt(`$crop`.getLeft()) shl 32 or (long)MathKt.roundToInt(`$crop`.getTop()) and 4294967295L
      );
      var var69: Long = IntSize.constructor-impl(
         (long)RangesKt.coerceAtLeast(MathKt.roundToInt(`$crop`.getRight() - `$crop`.getLeft()), 1) shl 32 or (long)RangesKt.coerceAtLeast(
            MathKt.roundToInt(`$crop`.getBottom() - `$crop`.getTop()), 1
         ) and 4294967295L
      );
      var var74: Long = IntOffset.constructor-impl((long)MathKt.roundToInt(var65) shl 32 or (long)MathKt.roundToInt(var67) and 4294967295L);
      var var81: Long = IntSize.constructor-impl(
         (long)RangesKt.coerceAtLeast(MathKt.roundToInt(var52), 1) shl 32 or (long)RangesKt.coerceAtLeast(MathKt.roundToInt(var49), 1) and 4294967295L
      );
      DrawScope.drawImage-AZ2fEMs$default(
         `$this$Canvas`, `$bitmap`, var68, var69, var74, var81, 0.0F, null, null, 0, FilterQuality.Companion.getMedium-f-v9h1I(), 480, null
      );
      var var85: Float = -1.0F;
      var var86: Float = 1.0F;
      var var87: Long = `$this$Canvas`.getCenter-F1C5BW0();
      var `$this$withTransform$iv$iv`: DrawScope = `$this$Canvas`;
      var `$this$withTransform_u24lambda_u240$iv$iv`: DrawContext = `$this$Canvas`.getDrawContext();
      var `previousSize$iv$iv`: Long = `$this$withTransform_u24lambda_u240$iv$iv`.getSize-NH-jbRc();
      `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().save();

      try {
         `$this$withTransform_u24lambda_u240$iv$iv`.getTransform().scale-0AR0LA0(var85, var86, var87);
         DrawScope.drawImage-AZ2fEMs$default(
            `$this$withTransform$iv$iv`, `$bitmap`, var68, var69, var74, var81, 0.0F, null, null, 0, FilterQuality.Companion.getMedium-f-v9h1I(), 480, null
         );
      } catch (java.lang.Throwable var39) {
         `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().restore();
         `$this$withTransform_u24lambda_u240$iv$iv`.setSize-uvyYCjk(`previousSize$iv$iv`);
      }

      `$this$withTransform_u24lambda_u240$iv$iv`.getCanvas().restore();
      `$this$withTransform_u24lambda_u240$iv$iv`.setSize-uvyYCjk(`previousSize$iv$iv`);
   }
}

fun `WingArtwork$lambda$2`(`$bitmap`: ImageBitmap, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   WingArtwork(`$bitmap`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun DrawScope.`Placeholder$lambda$0$0$0`(): Unit {
   DrawScope.drawRoundRect-u-Aw5IA$default(
      `$this$Canvas`,
      ICON_COLOR,
      0L,
      0L,
      CornerRadius.constructor-impl((long)java.lang.Float.floatToRawIntBits(5.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(5.0F) and 4294967295L),
      (new Stroke(2.0F, 0.0F, 0, 0, null, 30, null)) as DrawStyle,
      0.0F,
      null,
      0,
      230,
      null
   );
   DrawScope.drawLine-NGM6Ib0$default(
      `$this$Canvas`,
      ICON_COLOR,
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(3.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) - 3.0F
         ) and 4294967295L
      ),
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) - 3.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            3.0F
         ) and 4294967295L
      ),
      2.0F,
      0,
      null,
      0.0F,
      null,
      0,
      496,
      null
   );
   return Unit.INSTANCE;
}

fun `Placeholder$lambda$1`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   Placeholder(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `cosmeticsByKind$lambda$1`(`$order`: EnumEntries, it: Module): java.lang.Comparable {
   return CollectionsKt.indexOf(`$order` as java.util.List, kindOf(it));
}

fun `cosmeticsByKind$lambda$2`(it: Module): java.lang.Comparable {
   var var10000: java.lang.String = cosmeticName(it).toLowerCase(Locale.ROOT);
   return var10000;
}

@JvmSynthetic
fun `access$CosmeticStage$lambda$0`(`$turn$delegate`: State): Function1 {
   return CosmeticStage$lambda$0(`$turn$delegate`);
}

@JvmSynthetic
fun `access$CosmeticTile`(module: Module, version: Int, onPick: Function0, onChanged: Function0, `$composer`: Composer, `$changed`: Int) {
   CosmeticTile(module, version, onPick, onChanged, `$composer`, `$changed`);
}

@JvmSynthetic
fun `access$CosmeticsGallery$lambda$9`(`$version$delegate`: MutableIntState): Int {
   return CosmeticsGallery$lambda$9(`$version$delegate`);
}

@JvmSynthetic
fun `access$CosmeticsGallery$lambda$13`(`$previewName$delegate`: MutableState, var1: java.lang.String) {
   CosmeticsGallery$lambda$13(`$previewName$delegate`, var1);
}

@JvmSynthetic
fun `access$CosmeticsGallery$lambda$10`(`$version$delegate`: MutableIntState, var1: Int) {
   CosmeticsGallery$lambda$10(`$version$delegate`, var1);
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class EntriesMappings {
}
@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[CosmeticKind.values().length];

      try {
         var0[CosmeticKind.CAPE.ordinal()] = 1;
      } catch (NoSuchFieldError var5) {
      }

      try {
         var0[CosmeticKind.WINGS.ordinal()] = 2;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[CosmeticKind.BANDANA.ordinal()] = 3;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[CosmeticKind.HAT.ordinal()] = 4;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$0 = var0;
   }
}
