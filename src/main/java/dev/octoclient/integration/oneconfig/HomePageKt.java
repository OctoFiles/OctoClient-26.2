package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.BackgroundKt
import androidx.compose.foundation.BorderKt
import androidx.compose.foundation.CanvasKt
import androidx.compose.foundation.ClickableKt
import androidx.compose.foundation.HoverableKt
import androidx.compose.foundation.ScrollKt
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
import androidx.compose.foundation.layout.RowKt
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.RowScopeInstance
import androidx.compose.foundation.layout.SizeKt
import androidx.compose.foundation.layout.SpacerKt
import androidx.compose.foundation.layout.Arrangement.Horizontal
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Path_nonAndroidKt
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Brush.Companion
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.node.ComposeUiNode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnitKt
import dev.octoclient.OctoClient
import dev.octoclient.menu.MenuPage
import dev.octoclient.menu.OctoMenuState
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.ModuleSection
import dev.octoclient.module.integration.JoruAdapter
import dev.octoclient.module.integration.MeteorAdapter
import dev.octoclient.module.integration.NoRiskModules
import dev.octoclient.module.secret.SecretTabUnlock
import dev.octoclient.util.FpsCounter
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.ArrayList
import java.util.LinkedHashMap
import java.util.Locale
import java.util.Map.Entry
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import kotlin.jvm.functions.Function3
import net.minecraft.client.Minecraft
import org.polyfrost.oneconfig.api.ui.v1.components.SearchFieldKt
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

public const val HOME_PAGE_ID: String = "octoclient:home"
private final val HeroTop: Color
private final val HeroBottom: Color
private final val DonutTrack: Color
private final val DonutActive: Color
private final val AvatarTop: Color
private final val AvatarBottom: Color
private final val GraphLine: Color
private long HeroTop = ColorKt.Color(4280493612L);
private long HeroBottom = ColorKt.Color(4279769631L);
private long DonutTrack = Color.copy-wmQWz5c$default(Saturn.INSTANCE.getAccent-0d7_KjU(), 0.12F, 0.0F, 0.0F, 0.0F, 14, null);
private long DonutActive = Saturn.INSTANCE.getAccent-0d7_KjU();
private long AvatarTop = ColorKt.Color(4281086266L);
private long AvatarBottom = ColorKt.Color(4280164389L);
private long GraphLine = Saturn.INSTANCE.getAccent-0d7_KjU();

private fun durationText(seconds: Long): String {
   if (seconds < 60L) {
      return seconds + "s";
   } else {
      return if (seconds / 60L < 60L) seconds / 60L + "m" else seconds / 60L / 60L + "h " + seconds / 60L % 60L + "m";
   }
}

private fun greeting(): String {
   var hour: Int = LocalTime.now().getHour();
   return if (hour < 12) "Good morning" else (if (hour < 18) "Good afternoon" else "Good evening");
}

private fun playerName(): String {
   var var0: java.lang.String;
   try {
      var0 = Minecraft.getInstance().getUser().getName();
      var0 = var0;
   } catch (java.lang.Throwable var2) {
      var0 = "Player";
   }

   return var0;
}

private fun today(): String {
   var var10000: java.lang.String = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH));
   return var10000;
}

private fun dashboardCategories(): List<ModuleCategory> {
   var `$this$filter$iv`: Array<Any> = ModuleCategory.values();
   var `destination$iv$iv`: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : $this$filter$iv) {
      var var10000: Boolean;
      switch (HomePageKt.WhenMappings.$EnumSwitchMapping$0[((ModuleCategory)element$iv$iv).ordinal()]) {
         case 1:
         case 2:
         case 3:
         case 4:
         case 5:
            var10000 = true;
            break;
         case 6:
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

private fun tabLabel(category: ModuleCategory): String {
   var var10000: java.lang.String;
   switch (HomePageKt.WhenMappings.$EnumSwitchMapping$0[category.ordinal()]) {
      case 2:
         var10000 = "Visuals";
         break;
      case 3:
      default:
         var10000 = category.title;
         break;
      case 4:
         var10000 = "Skin";
   }

   return var10000;
}

private fun glyph(category: ModuleCategory): String {
   var var10000: java.lang.String;
   switch (HomePageKt.WhenMappings.$EnumSwitchMapping$0[category.ordinal()]) {
      case 1:
         var10000 = "▦";
         break;
      case 2:
         var10000 = "◉";
         break;
      case 3:
         var10000 = "⚙";
         break;
      case 4:
         var10000 = "✦";
         break;
      case 5:
         var10000 = "☰";
         break;
      case 6:
         var10000 = "?";
         break;
      default:
         throw new NoWhenBranchMatchedException();
   }

   return var10000;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -660303472, startOffset = 8465, endOffset = 10160)
public fun HomeDashboard() {
   `$composer` = `$composer`.startRestartGroup(-660303472);
   ComposerKt.sourceInformation(`$composer`, "C(HomeDashboard)236@8621L31,237@8672L38,239@8730L112,242@8860L52,244@8918L1240:HomePage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-660303472, `$changed`, -1, "dev.octoclient.integration.oneconfig.HomeDashboard (HomePage.kt:233)");
      }

      var `sample$delegate`: MutableIntState = HomeStats.INSTANCE.getFrame();
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1103528239, "CC(remember):HomePage.kt#9igjgp");
      var `verticalArrangement$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`verticalArrangement$iv` === Composer.Companion.getEmpty()) {
         var var97: Any = SnapshotStateKt.mutableStateOf$default("", null, 2, null);
         `$composer`.updateRememberedValue(var97);
         var10000 = var97;
      } else {
         var10000 = `verticalArrangement$iv`;
      }

      var `version$delegate`: MutableState = var10000 as MutableState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1103529878, "CC(remember):HomePage.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var `$i$f$Column`: Any = SnapshotIntStateKt.mutableIntStateOf(HomeDashboard$lambda$0(`sample$delegate`));
         `$composer`.updateRememberedValue(`$i$f$Column`);
         var10000 = `$i$f$Column`;
      } else {
         var10000 = `it$ivx`;
      }

      var modules: MutableIntState = var10000 as MutableIntState;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var81: Int = HomeDashboard$lambda$5(modules);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1103531808, "CC(remember):HomePage.kt#9igjgp");
      var var95: Boolean = `$composer`.changed(var81);
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      if (!var95 && `it$ivxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxx`;
      } else {
         var10000 = ModuleManager.get().getModules();
         var `modifier$iv$iv`: java.lang.Iterable = var10000 as java.lang.Iterable;
         var `$changed$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : $this$filter$iv) {
            if ((`localMap$iv$iv` as Module).getCategory() != ModuleCategory.COSMETICS && (`localMap$iv$iv` as Module).getCategory() != ModuleCategory.SECRET) {
               `$changed$iv$iv`.add(`localMap$iv$iv`);
            }
         }

         var var107: Any = `$changed$iv$iv` as java.util.List;
         `$composer`.updateRememberedValue(`$changed$iv$iv` as java.util.List);
         var10000 = var107;
      }

      var var84: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var85: Int = HomeDashboard$lambda$5(modules);
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1103535908, "CC(remember):HomePage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changed(var85);
      var `it$ivxxx`: Any = `$composer`.rememberedValue();
      if (!`invalid$ivx` && `it$ivxxx` != Composer.Companion.getEmpty()) {
         var10000 = `it$ivxxx`;
      } else {
         var var111: java.lang.Iterable = var84;
         var var173: Int;
         if (var84 is java.util.Collection && (var84 as java.util.Collection).isEmpty()) {
            var173 = 0;
         } else {
            var var112: Int = 0;

            for (Object element$iv : $this$count$iv) {
               if ((var116 as Module).isEnabled()) {
                  if (++var112 < 0) {
                     CollectionsKt.throwCountOverflow();
                  }
               }
            }

            var173 = var112;
         }

         var var122: Any = var173;
         `$composer`.updateRememberedValue(var122);
         var10000 = var122;
      }

      var var90: Int = (var10000 as java.lang.Number).intValue();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var88: Modifier = PaddingKt.padding-VpY3zN4(
         SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)16), Dp.constructor-impl((float)12)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var109: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 6 shr 3 or 112 and 6 shr 3
      );
      var var113: Int = 112 and 6 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var var117: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var var119: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var var121: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var88);
      var var123: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$iv`: Int = 896 and var113 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(var123);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$iv`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var109, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var119, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var117, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var121, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 6 shr 6;
      var `$this$HomeDashboard_u24lambda_u249`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1033624290, "C245@9023L14,245@9005L32,246@9046L30,247@9085L33,248@9127L30,249@9166L590,266@9765L30,267@9804L348:HomePage.kt#n5hsct"
      );
      var10000 = HomeDashboard$lambda$2(`version$delegate`);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -2044867820, "CC(remember):HomePage.kt#9igjgp");
      var `$changed$ivx`: Any = `$composer`.rememberedValue();
      var var185: Any;
      if (`$changed$ivx` === Composer.Companion.getEmpty()) {
         var185 = HomePageKt::HomeDashboard$lambda$9$0$0;
         `$composer`.updateRememberedValue(var185);
         var185 = var185;
      } else {
         var185 = `$changed$ivx`;
      }

      var `modifier$iv`: Function1 = var185 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      HomeHeader((java.lang.String)var10000, `modifier$iv`, `$composer`, 48);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      ProfileHero(var90, var84.size(), `$composer`, 0);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      var var143: Modifier = ColumnScope.weight$default(
         `$this$HomeDashboard_u24lambda_u249`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
      );
      var var126: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(var126, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var143);
      var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivx`: Int = 896 and `$changed$iv$iv` shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$HomeDashboard_u24lambda_u249_u242`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1355299219, "C259@9548L13,253@9318L243,264@9733L13,260@9574L172:HomePage.kt#n5hsct");
      var10000 = SizeKt.fillMaxHeight$default(
         RowScope.weight$default(`$this$HomeDashboard_u24lambda_u249_u242`, Modifier.Companion as Modifier, 2.05F, false, 2, null), 0.0F, 1, null
      );
      var185 = HomeDashboard$lambda$2(`version$delegate`);
      var var10002: Int = var90;
      var var10003: Int = var84.size();
      var var10004: Int = HomeDashboard$lambda$5(modules);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -320807049, "CC(remember):HomePage.kt#9igjgp");
      var `it$ivxxxxx`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (`it$ivxxxxx` === Composer.Companion.getEmpty()) {
         var var75: Function0 = HomePageKt::HomeDashboard$lambda$9$1$0$0;
         var10002 = var90;
         `$composer`.updateRememberedValue(var75);
         var10005 = var75;
      } else {
         var10005 = `it$ivxxxxx`;
      }

      var var77: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ModulesCard((Modifier)var10000, (java.lang.String)var185, var10002, var10003, var10004, var77, `$composer`, 196608);
      var10000 = SizeKt.fillMaxHeight$default(
         RowScope.weight$default(`$this$HomeDashboard_u24lambda_u249_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null), 0.0F, 1, null
      );
      var185 = var84;
      var10002 = HomeDashboard$lambda$5(modules);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -320801129, "CC(remember):HomePage.kt#9igjgp");
      `it$ivxxxxx` = `$composer`.rememberedValue();
      var var189: Any;
      if (`it$ivxxxxx` === Composer.Companion.getEmpty()) {
         var var166: Function0 = HomePageKt::HomeDashboard$lambda$9$1$1$0;
         var185 = var84;
         `$composer`.updateRememberedValue(var166);
         var189 = var166;
      } else {
         var189 = `it$ivxxxxx`;
      }

      var77 = var189 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ActiveCard((Modifier)var10000, (java.util.List<? extends Module>)var185, var10002, var77, `$composer`, 3072);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      var var146: Modifier = SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)168));
      var126 = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)10)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      `measurePolicy$ivx` = RowKt.rowMeasurePolicy(var126, Alignment.Companion.getTop(), `$composer`, 14 and 54 shr 3 or 112 and 54 shr 3);
      `$changed$iv$iv` = 112 and 54 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, var146);
      `factory$iv$iv$iv` = ComposeUiNode.Companion.getConstructor();
      `$changed$iv$iv$ivx` = 896 and `$changed$iv$iv` shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      `$changed$ivxx` = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 54 shr 6;
      `$this$HomeDashboard_u24lambda_u249_u242` = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 559577100, "C271@9960L60,272@10033L50,273@10096L46:HomePage.kt#n5hsct");
      CatalogsCard(
         SizeKt.fillMaxHeight$default(
            RowScope.weight$default(`$this$HomeDashboard_u24lambda_u249_u242`, Modifier.Companion as Modifier, 1.7F, false, 2, null), 0.0F, 1, null
         ),
         HomeDashboard$lambda$5(modules),
         `$composer`,
         0
      );
      CosmeticsCard(
         SizeKt.fillMaxHeight$default(
            RowScope.weight$default(`$this$HomeDashboard_u24lambda_u249_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null), 0.0F, 1, null
         ),
         `$composer`,
         0
      );
      HudCard(
         SizeKt.fillMaxHeight$default(
            RowScope.weight$default(`$this$HomeDashboard_u24lambda_u249_u242`, Modifier.Companion as Modifier, 0.7F, false, 2, null), 0.0F, 1, null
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

   var var183: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var183 != null) {
      var183.updateScope(HomePageKt::HomeDashboard$lambda$10);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1416282949, startOffset = 10270, endOffset = 11091)
private fun HomeHeader(query: String, onQueryChange: (String) -> Unit) {
   `$composer` = `$composer`.startRestartGroup(1416282949);
   ComposerKt.sourceInformation(`$composer`, "C(HomeHeader)N(query,onQueryChange)281@10339L750:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(query)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onQueryChange)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1416282949, `$dirty`, -1, "dev.octoclient.integration.oneconfig.HomeHeader (HomePage.kt:280)");
      }

      var `modifier$iv`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `verticalAlignment$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 390 shl 3;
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 390 shr 6;
      var `$this$HomeHeader_u24lambda_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1202165073, "C282@10426L401,295@10836L187,301@11032L29,302@11070L13:HomePage.kt#n5hsct");
      var `$this$dp$iv`: Modifier = RowScope.weight$default(`$this$HomeHeader_u24lambda_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$HomeHeader_u24lambda_u240_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 693343355, "C283@10468L196,289@10677L140:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         greeting() + ", " + playerName(),
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(15),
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
      TextKt.Text--4IGK_g(
         "Everything at a glance",
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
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
      SearchFieldKt.SearchField(
         query,
         onQueryChange,
         SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)220)),
         "Search for a module",
         null,
         false,
         null,
         false,
         null,
         null,
         null,
         false,
         `$composer`,
         3456 or 14 and `$dirty` or 112 and `$dirty`,
         0,
         4080
      );
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      ProfileChip(`$composer`, 0);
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

   var var66: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var66 != null) {
      var66.updateScope(HomePageKt::HomeHeader$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 868016944, startOffset = 11176, endOffset = 12198)
private fun ProfileChip() {
   `$composer` = `$composer`.startRestartGroup(868016944);
   ComposerKt.sourceInformation(`$composer`, "C(ProfileChip)309@11200L996:HomePage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(868016944, `$changed`, -1, "dev.octoclient.integration.oneconfig.ProfileChip (HomePage.kt:308)");
      }

      var var66: Modifier = PaddingKt.padding-qDBjuR0$default(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(
                  SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)30)), RoundedCornerShapeKt.getCircleShape() as Shape
               ),
               Saturn.INSTANCE.getCard-0d7_KjU(),
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            RoundedCornerShapeKt.getCircleShape() as Shape
         ),
         Dp.constructor-impl((float)3),
         0.0F,
         Dp.constructor-impl((float)8),
         0.0F,
         10,
         null
      );
      var `verticalAlignment$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var66);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$ProfileChip_u24lambda_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 123038075, "C318@11498L13,319@11520L28,320@11557L225,328@11791L28,329@11828L362:HomePage.kt#n5hsct");
      Avatar-8Feqmps(Dp.constructor-impl((float)24), `$composer`, 6);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         playerName(),
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(9),
         null,
         FontWeight.Companion.getMedium(),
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
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composer`, 6);
      var var77: Modifier = PaddingKt.padding-VpY3zN4$default(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)5)) as Shape
            ),
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.1F, 0.0F, 0.0F, 0.0F, 14, null),
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)5),
         0.0F,
         2,
         null
      );
      var var83: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var83, false);
      var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var77);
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
      var `$this$ProfileChip_u24lambda_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 277329007, "C337@12122L58:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         "EN",
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
         TextUnitKt.getSp(8),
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

   var var93: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var93 != null) {
      var93.updateScope(HomePageKt::ProfileChip$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1863421788, startOffset = 12304, endOffset = 12834)
private fun Avatar(size: Dp) {
   `$composer` = `$composer`.startRestartGroup(-1863421788);
   ComposerKt.sourceInformation(`$composer`, "C(Avatar)N(size:c#ui.unit.Dp)345@12356L476:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(size)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1863421788, `$dirty`, -1, "dev.octoclient.integration.oneconfig.Avatar (HomePage.kt:344)");
      }

      var var35: Modifier = BackgroundKt.background$default(
         ClipKt.clip(
            SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, size),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl(size * 0.32F + 0.0F)) as Shape
         ),
         Companion.verticalGradient-8A-3gB4$default(
            Brush.Companion, CollectionsKt.listOf(new Color[]{Color.box-impl(AvatarTop), Color.box-impl(AvatarBottom)}), 0.0F, 0.0F, 0, 14, null
         ),
         null,
         0.0F,
         6,
         null
      );
      var var36: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var36, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var35);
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
      var `$this$Avatar_8Feqmps_u24lambda_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -601470635, "C352@12618L208:HomePage.kt#n5hsct");
      var var32: java.lang.String = StringsKt.take(playerName(), 1);
      var var38: Locale = Locale.ENGLISH;
      var var39: java.lang.String = var32.toUpperCase(var38);
      TextKt.Text--4IGK_g(
         var39,
         null,
         Color.Companion.getWhite-0d7_KjU(),
         TextUnitKt.getSp(size * 0.42F),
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
         196992,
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

   var var40: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var40 != null) {
      var40.updateScope(HomePageKt::Avatar_8Feqmps$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -2118979022, startOffset = 12935, endOffset = 14420)
private fun ProfileHero(active: Int, total: Int) {
   `$composer` = `$composer`.startRestartGroup(-2118979022);
   ComposerKt.sourceInformation(`$composer`, "C(ProfileHero)N(active,total)364@12982L1436:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(active)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(total)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-2118979022, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ProfileHero (HomePage.kt:363)");
      }

      var var98: Modifier = PaddingKt.padding-VpY3zN4(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background$default(
               ClipKt.clip(
                  SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)88)),
                  Saturn.INSTANCE.getCardShape() as Shape
               ),
               Companion.verticalGradient-8A-3gB4$default(
                  Brush.Companion,
                  CollectionsKt.listOf(
                     new Color[]{
                        Color.box-impl(Color.copy-wmQWz5c$default(HeroTop, 0.55F, 0.0F, 0.0F, 0.0F, 14, null)),
                        Color.box-impl(Color.copy-wmQWz5c$default(HeroBottom, 0.55F, 0.0F, 0.0F, 0.0F, 14, null))
                     }
                  ),
                  0.0F,
                  0.0F,
                  0,
                  14,
                  null
               ),
               null,
               0.0F,
               6,
               null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            Saturn.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)10)
      );
      var `verticalAlignment$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var98);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 390 shr 6;
      var `$this$ProfileHero_u24lambda_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1233047285, "C374@13410L13,375@13432L29,376@13470L885,399@14364L29,400@14402L10:HomePage.kt#n5hsct");
      Avatar-8Feqmps(Dp.constructor-impl((float)58), `$composer`, 6);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)12)), `$composer`, 6);
      var var104: Modifier = RowScope.weight$default(`$this$ProfileHero_u24lambda_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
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
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var104);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 0 shr 6;
      var `$this$ProfileHero_u24lambda_u240_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1802802954, "C377@13512L256,385@13781L29,386@13823L223,393@14059L29,394@14101L244:HomePage.kt#n5hsct"
      );
      TextKt.Text--4IGK_g(
         playerName(),
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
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
         200064,
         3120,
         120786
      );
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "Singleplayer · " + today(),
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)7)), `$composer`, 6);
      var var120: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)6)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var112: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivxx`: MeasurePolicy = RowKt.rowMeasurePolicy(var120, Alignment.Companion.getTop(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      var `$changed$iv$ivxx`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivxx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var112);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$ProfileHero_u24lambda_u240_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1765137421, "C395@14175L73,396@14265L66:HomePage.kt#n5hsct");
      StatChip("◷", "Session " + durationText(HomeStats.sessionSeconds()), `$composer`, 6);
      StatChip("▦", active + " of " + total + " active", `$composer`, 6);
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
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      FpsGraph(`$composer`, 0);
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
      var129.updateScope(HomePageKt::ProfileHero$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1895279647, startOffset = 14499, endOffset = 14982)
private fun StatChip(symbol: String, text: String) {
   `$composer` = `$composer`.startRestartGroup(1895279647);
   ComposerKt.sourceInformation(`$composer`, "C(StatChip)N(symbol,text)407@14548L432:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(symbol)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(text)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1895279647, `$dirty`, -1, "dev.octoclient.integration.oneconfig.StatChip (HomePage.kt:406)");
      }

      var var37: Modifier = PaddingKt.padding-VpY3zN4$default(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)18)), RoundedCornerShapeKt.getCircleShape() as Shape),
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.09F, 0.0F, 0.0F, 0.0F, 14, null),
            null,
            2,
            null
         ),
         Dp.constructor-impl((float)7),
         0.0F,
         2,
         null
      );
      var `verticalAlignment$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$StatChip_u24lambda_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 874353530, "C415@14808L62,416@14879L28,417@14916L58:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         symbol,
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         text,
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
         TextUnitKt.getSp(8),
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
         3456 or 14 and `$dirty` shr 3,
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
      var42.updateScope(HomePageKt::StatChip$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1782903708, startOffset = 15071, endOffset = 16447)
private fun FpsGraph() {
   `$composer` = `$composer`.startRestartGroup(1782903708);
   ComposerKt.sourceInformation(`$composer`, "C(FpsGraph)424@15106L61,425@15172L1273:HomePage.kt#n5hsct");
   if (`$composer`.shouldExecute(`$changed` != 0, `$changed` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1782903708, `$changed`, -1, "dev.octoclient.integration.oneconfig.FpsGraph (HomePage.kt:423)");
      }

      var `modifier$iv`: Int = HomeStats.INSTANCE.getFrame().getIntValue();
      ComposerKt.sourceInformationMarkerStart(`$composer`, -321486535, "CC(remember):HomePage.kt#9igjgp");
      var `$composer$iv`: Boolean = `$composer`.changed(`modifier$iv`);
      var `$i$f$Column`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`$composer$iv` && `$i$f$Column` != Composer.Companion.getEmpty()) {
         var10000 = `$i$f$Column`;
      } else {
         var var46: Any = HomeStats.fpsSamples();
         `$composer`.updateRememberedValue(var46);
         var10000 = var46;
      }

      var `verticalArrangement$iv`: IntArray = var10000 as int[];
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var `horizontalAlignment$iv`: androidx.compose.ui.Alignment.Horizontal = Alignment.Companion.getEnd();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var41: Modifier = Modifier.Companion as Modifier;
      var var45: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), `horizontalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var41);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var45, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$FpsGraph_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1312254592, "C426@15226L176,432@15411L29,433@15494L945,433@15449L990:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         currentFps() + " FPS",
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(13),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      var10000 = SizeKt.height-3ABfNKs(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)108)), Dp.constructor-impl((float)30));
      ComposerKt.sourceInformationMarkerStart(`$composer`, 373319511, "CC(remember):HomePage.kt#9igjgp");
      var `invalid$ivx`: Boolean = `$composer`.changedInstance(`verticalArrangement$iv`);
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var57: Any;
      if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
         var57 = `it$ivx`;
      } else {
         var57 = HomePageKt::FpsGraph$lambda$1$0$0;
         `$composer`.updateRememberedValue(var57);
         var57 = var57;
      }

      var var49: Function1 = var57 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas((Modifier)var10000, var49, `$composer`, 6);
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

   var var56: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var56 != null) {
      var56.updateScope(HomePageKt::FpsGraph$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 670104469, startOffset = 16561, endOffset = 17827)
private fun ModulesCard(modifier: Modifier, query: String, active: Int, total: Int, version: Int, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(670104469);
   ComposerKt.sourceInformation(`$composer`, "C(ModulesCard)N(modifier,query,active,total,version,onChanged)470@16706L1119:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(query)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(active)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changed(total)) 2048 else 1024;
   }

   if ((`$changed` and 24576) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 16384 else 8192;
   }

   if ((`$changed` and 196608) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 131072 else 65536;
   }

   if (`$composer`.shouldExecute((`$dirty` and 74899) != 74898, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(670104469, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ModulesCard (HomePage.kt:469)");
      }

      var var83: Modifier = PaddingKt.padding-3ABfNKs(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            Saturn.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)12)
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
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var83);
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
      var `$this$ModulesCard_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1695648977, "C477@16904L457,488@17370L30,489@17409L410:HomePage.kt#n5hsct");
      var `modifier$iv`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `verticalAlignment$iv`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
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
      var `$this$ModulesCard_u24lambda_u240_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -48599036, "C478@16995L22,479@17030L27,480@17070L281:HomePage.kt#n5hsct");
      SaturnLabel("Modules", `$composer`, 6);
      SpacerKt.Spacer(RowScope.weight$default(`$this$ModulesCard_u24lambda_u240_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      TextKt.Text--4IGK_g(
         if (StringsKt.isBlank(query)) "tap a tile to open its modules" else "results for \"" + query + "\"",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)10)), `$composer`, 6);
      `modifier$iv` = ColumnScope.weight$default(
         `$this$ModulesCard_u24lambda_u240`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
      );
      `verticalAlignment$iv` = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      `measurePolicy$ivx` = RowKt.rowMeasurePolicy(Arrangement.INSTANCE.getStart(), `verticalAlignment$iv`, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3);
      `$changed$iv$ivx` = 112 and 384 shl 3;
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      `$changedxx` = 6 or 112 and 384 shr 6;
      `$this$ModulesCard_u24lambda_u240_u241` = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1808049931, "C490@17511L49,491@17573L29:HomePage.kt#n5hsct");
      ActiveDonut(
         active,
         total,
         SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)104)),
         `$composer`,
         384 or 14 and `$dirty` shr 6 or 112 and `$dirty` shr 6
      );
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)), `$composer`, 6);
      if (StringsKt.isBlank(query)) {
         `$composer`.startReplaceGroup(-1807933031);
         ComposerKt.sourceInformation(`$composer`, "493@17654L37");
         TabList(
            RowScope.weight$default(`$this$ModulesCard_u24lambda_u240_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
            version,
            `$composer`,
            112 and `$dirty` shr 9
         );
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(-1807857732);
         ComposerKt.sourceInformation(`$composer`, "495@17780L15,495@17729L66");
         var var117: java.lang.String = query;
         var var10001: Modifier = RowScope.weight$default(`$this$ModulesCard_u24lambda_u240_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null);
         var var119: Int = version;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1465704787, "CC(remember):HomePage.kt#9igjgp");
         var `invalid$iv`: Boolean = (`$dirty` and 458752) == 131072;
         var `it$iv`: Any = `$composer`.rememberedValue();
         var var10003: Any;
         if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
            var10003 = `it$iv`;
         } else {
            var var79: Function0 = HomePageKt::ModulesCard$lambda$0$1$0$0;
            var117 = query;
            var119 = version;
            `$composer`.updateRememberedValue(var79);
            var10003 = var79;
         }

         var var111: Function0 = var10003 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         SearchResults(var117, var10001, var119, var111, `$composer`, 14 and `$dirty` shr 3 or 896 and `$dirty` shr 6);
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

   var var118: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var118 != null) {
      var118.updateScope(HomePageKt::ModulesCard$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 797714502, startOffset = 17915, endOffset = 19392)
private fun ActiveDonut(active: Int, total: Int, modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(797714502);
   ComposerKt.sourceInformation(`$composer`, "C(ActiveDonut)N(active,total,modifier)505@18069L1321:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(active)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(total)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 256 else 128;
   }

   if (`$composer`.shouldExecute((`$dirty` and 147) != 146, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(797714502, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ActiveDonut (HomePage.kt:503)");
      }

      var fraction: Float = if (total == 0) 0.0F else RangesKt.coerceIn((float)active / (float)total, 0.0F, 1.0F);
      var `contentAlignment$iv`: Alignment = Alignment.Companion.getCenter();
      var `$changed$iv`: Int = 48 or 14 and `$dirty` shr 6;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(`contentAlignment$iv`, false);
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
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and `$changed$iv` shr 6;
      var `$this$ActiveDonut_u24lambda_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1264962991, "C506@18161L794,506@18130L825,528@18964L420:HomePage.kt#n5hsct");
      var var10000: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      ComposerKt.sourceInformationMarkerStart(`$composer`, -179352058, "CC(remember):HomePage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = `$composer`.changed(fraction);
      var `$changed$ivxx`: Any = `$composer`.rememberedValue();
      var var71: Any;
      if (!`horizontalAlignment$iv` && `$changed$ivxx` != Composer.Companion.getEmpty()) {
         var71 = `$changed$ivxx`;
      } else {
         var71 = HomePageKt::ActiveDonut$lambda$0$0$0;
         `$composer`.updateRememberedValue(var71);
         var71 = var71;
      }

      var `modifier$iv`: Function1 = var71 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      CanvasKt.Canvas(var10000, `modifier$iv`, `$composer`, 6);
      var var65: androidx.compose.ui.Alignment.Horizontal = Alignment.Companion.getCenterHorizontally();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var69: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), var65, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var69);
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
      var `$changed$ivxxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 384 shr 6;
      var `$this$ActiveDonut_u24lambda_u240_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 141581456, "C529@19037L181,535@19231L143:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         java.lang.String.valueOf(active),
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(21),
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
      TextKt.Text--4IGK_g(
         "of " + total + " active",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var70: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var70 != null) {
      var70.updateScope(HomePageKt::ActiveDonut$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1798952468, startOffset = 19650, endOffset = 20371)
private fun TabList(modifier: Modifier, version: Int) {
   `$composer` = `$composer`.startRestartGroup(1798952468);
   ComposerKt.sourceInformation(`$composer`, "C(TabList)N(modifier,version)551@19731L638,551@19702L667:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1798952468, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TabList (HomePage.kt:550)");
      }

      BoxWithConstraintsKt.BoxWithConstraints(
         modifier,
         null,
         false,
         ComposableLambdaKt.rememberComposableLambda(1550582506, true, HomePageKt::TabList$lambda$0, `$composer`, 54) as Function3,
         `$composer`,
         3072 or 14 and `$dirty`,
         6
      );
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var10000 != null) {
      var10000.updateScope(HomePageKt::TabList$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1809116896, startOffset = 20471, endOffset = 20966)
private fun TabRows(version: Int, rowHeight: Dp) {
   `$composer` = `$composer`.startRestartGroup(1809116896);
   ComposerKt.sourceInformation(`$composer`, "C(TabRows)N(version,rowHeight:c#ui.unit.Dp)572@20531L90,579@20912L52,579@20834L130:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(version)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(rowHeight)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1809116896, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TabRows (HomePage.kt:571)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -900415814, "CC(remember):HomePage.kt#9igjgp");
      var `invalid$iv`: Boolean = (`$dirty` and 14) == 4;
      var `it$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`invalid$iv` && `it$iv` != Composer.Companion.getEmpty()) {
         var10000 = `it$iv`;
      } else {
         var var50: Any = ModuleManager.get().getByCategory(ModuleCategory.SECRET);
         `$composer`.updateRememberedValue(var50);
         var10000 = var50;
      }

      var `$this$count$iv`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.startReplaceGroup(-900412165);
      ComposerKt.sourceInformation(`$composer`, "*576@20680L41,577@20807L16,577@20730L93");

      for (Object element$iv : var34) {
         `it$iv` = var41 as MenuTab;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 131161256, "CC(remember):HomePage.kt#9igjgp");
         var `invalid$ivx`: Boolean = (`$dirty` and 14) == 4 or `$composer`.changed((`it$iv` as java.lang.Enum).ordinal());
         var `it$ivx`: Any = `$composer`.rememberedValue();
         if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10000 = `it$ivx`;
         } else {
            var `value$iv`: Any = tabCounts((MenuTab)`it$iv`);
            `$composer`.updateRememberedValue(`value$iv`);
            var10000 = `value$iv`;
         }

         var var19: Pair = var10000 as Pair;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         var10000 = ((MenuTab)`it$iv`).getTitle();
         var var10001: java.lang.String = tabGlyph((MenuTab)`it$iv`);
         var var10002: Int = (var19.getFirst() as java.lang.Number).intValue();
         var var10003: Int = (var19.getSecond() as java.lang.Number).intValue();
         var var10004: Float = rowHeight;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 131165295, "CC(remember):HomePage.kt#9igjgp");
         `invalid$ivx` = `$composer`.changed((`it$iv` as java.lang.Enum).ordinal());
         `it$ivx` = `$composer`.rememberedValue();
         var var10005: Any;
         if (!`invalid$ivx` && `it$ivx` != Composer.Companion.getEmpty()) {
            var10005 = `it$ivx`;
         } else {
            var var26: Function0 = HomePageKt::TabRows_ziNgDLE$lambda$1$1$0;
            var10004 = rowHeight;
            `$composer`.updateRememberedValue(var26);
            var10005 = var26;
         }

         var var58: Function0 = var10005 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         TabListRow-FJfuzF0((java.lang.String)var10000, var10001, var10002, var10003, var10004, var58, `$composer`, '\ue000' and `$dirty` shl 9);
      }

      `$composer`.endReplaceGroup();
      var var35: java.lang.Iterable = `$this$count$iv`;
      var var61: Int;
      if (`$this$count$iv` is java.util.Collection && (`$this$count$iv` as java.util.Collection).isEmpty()) {
         var61 = 0;
      } else {
         `invalid$iv` = (boolean)0;

         for (Object element$iv : var35) {
            if ((var45 as Module).isEnabled()) {
               if (++`invalid$iv` < 0) {
                  CollectionsKt.throwCountOverflow();
               }
            }
         }

         var61 = `invalid$iv`;
      }

      var10000 = "???";
      var var64: java.lang.String = "?";
      var var65: Int = var61;
      var var66: Int = `$this$count$iv`.size();
      var var67: Float = rowHeight;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -900403660, "CC(remember):HomePage.kt#9igjgp");
      `it$iv` = `$composer`.rememberedValue();
      var var68: Any;
      if (`it$iv` === Composer.Companion.getEmpty()) {
         var var32: Function0 = HomePageKt::TabRows_ziNgDLE$lambda$3$0;
         var10000 = "???";
         var64 = "?";
         var65 = var61;
         var67 = rowHeight;
         `$composer`.updateRememberedValue(var32);
         var68 = var32;
      } else {
         var68 = `it$iv`;
      }

      var var36: Function0 = var68 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      TabListRow-FJfuzF0((java.lang.String)var10000, var64, var65, var66, var67, var36, `$composer`, 196662 or '\ue000' and `$dirty` shl 9);
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var63: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var63 != null) {
      var63.updateScope(HomePageKt::TabRows_ziNgDLE$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1140087532, startOffset = 21061, endOffset = 22647)
private fun TabListRow(title: String, glyph: String, running: Int, total: Int, height: Dp, onClick: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(1140087532);
   ComposerKt.sourceInformation(
      `$composer`,
      "C(TabListRow)N(title,glyph,running,total,height:c#ui.unit.Dp,onClick)594@21215L39,595@21286L25,604@21581L13,597@21317L1328:HomePage.kt#n5hsct"
   );
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(title)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(glyph)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(running)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changed(total)) 2048 else 1024;
   }

   if ((`$changed` and 24576) == 0) {
      `$dirty` |= if (`$composer`.changed(height)) 16384 else 8192;
   }

   if ((`$changed` and 196608) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onClick)) 131072 else 65536;
   }

   if (`$composer`.shouldExecute((`$dirty` and 74899) != 74898, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1140087532, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TabListRow (HomePage.kt:593)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 407462739, "CC(remember):HomePage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$composer$iv` === Composer.Companion.getEmpty()) {
         var var90: Any = InteractionSourceKt.MutableInteractionSource();
         `$composer`.updateRememberedValue(var90);
         var10000 = var90;
      } else {
         var10000 = `$composer$iv`;
      }

      var `hovered$delegate`: MutableInteractionSource = var10000 as MutableInteractionSource;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = HoverableKt.hoverable$default(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), height),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)9)) as Shape
            ),
            if (TabListRow_FJfuzF0$lambda$1(HoverInteractionKt.collectIsHoveredAsState(`hovered$delegate` as InteractionSource, `$composer`, 6)))
               Saturn.INSTANCE.getCardHover-0d7_KjU()
               else
               Saturn.INSTANCE.getCard-0d7_KjU(),
            null,
            2,
            null
         ),
         `hovered$delegate`,
         false,
         2,
         null
      );
      var var10001: Boolean = false;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 407474425, "CC(remember):HomePage.kt#9igjgp");
      var var85: Boolean = (`$dirty` and 458752) == 131072;
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (!var85 && `it$ivx` != Composer.Companion.getEmpty()) {
         var10005 = `it$ivx`;
      } else {
         var var76: Function0 = HomePageKt::TabListRow_FJfuzF0$lambda$2$0;
         var10001 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var76);
         var10005 = var76;
      }

      var var79: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var81: Modifier = PaddingKt.padding-VpY3zN4$default(
         ClickableKt.clickable-oSLSa3U$default(
            (Modifier)var10000, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var79, 15, null
         ),
         Dp.constructor-impl((float)9),
         0.0F,
         2,
         null
      );
      var var86: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var93: MeasurePolicy = RowKt.rowMeasurePolicy(Arrangement.INSTANCE.getStart(), var86, `$composer`, 14 and 384 shr 3 or 112 and 384 shr 3);
      var `$changed$iv$iv`: Int = 112 and 384 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var81);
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
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 384 shr 6;
      var `$this$TabListRow_FJfuzF0_u24lambda_u243`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 2146162839, "C608@21707L318,617@22034L28,618@22071L263,627@22343L185,633@22537L28,634@22574L65:HomePage.kt#n5hsct"
      );
      var var95: Modifier = BackgroundKt.background-bw27NRU$default(
         ClipKt.clip(
            SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)22)),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)7)) as Shape
         ),
         Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.08F, 0.0F, 0.0F, 0.0F, 14, null),
         null,
         2,
         null
      );
      var var99: Alignment = Alignment.Companion.getCenter();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var99, false);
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
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 48 shr 6;
      var `$this$TabListRow_FJfuzF0_u24lambda_u243_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1638111867, "C615@21955L60:HomePage.kt#n5hsct");
      TextKt.Text--4IGK_g(
         glyph,
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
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
         3456 or 14 and `$dirty` shr 3,
         0,
         131058
      );
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      `$composer`.endNode();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)9)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         title,
         RowScope.weight$default(`$this$TabListRow_FJfuzF0_u24lambda_u243`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(11),
         null,
         FontWeight.Companion.getMedium(),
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
         200064 or 14 and `$dirty`,
         3120,
         120784
      );
      TextKt.Text--4IGK_g(
         if (total == 0) "0" else running + "/" + total,
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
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
         1,
         0,
         null,
         null,
         `$composer`,
         3456,
         3072,
         122866
      );
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)7)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "›",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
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
      var112.updateScope(HomePageKt::TabListRow_FJfuzF0$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1733893496, startOffset = 22815, endOffset = 25270)
private fun SearchResults(query: String, modifier: Modifier, version: Int, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(1733893496);
   ComposerKt.sourceInformation(`$composer`, "C(SearchResults)N(query,modifier,version,onChanged)645@22978L390,661@23611L21,661@23580L1688:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(query)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(modifier)) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 2048 else 1024;
   }

   if (`$composer`.shouldExecute((`$dirty` and 1171) != 1170, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1733893496, `$dirty`, -1, "dev.octoclient.integration.oneconfig.SearchResults (HomePage.kt:643)");
      }

      var matches: java.lang.String = StringsKt.trim(query).toString();
      var var10000: Locale = Locale.ROOT;
      var var189: java.lang.String = matches.toLowerCase(var10000);
      var needle: java.lang.String = var189;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -175655586, "CC(remember):HomePage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = `$composer`.changed(var189) or (`$dirty` and 896) == 256;
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      if (!`horizontalAlignment$iv` && `$changed$iv` != Composer.Companion.getEmpty()) {
         var10000 = (Locale)`$changed$iv`;
      } else {
         var var190: java.util.List = ModuleManager.get().getModules();
         var `modifier$iv$iv`: java.lang.Iterable = var190;
         var `$changed$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : modifier$iv$iv) {
            if ((`localMap$iv$iv` as Module).getCategory() != ModuleCategory.COSMETICS && (`localMap$iv$iv` as Module).getCategory() != ModuleCategory.SECRET) {
               `$changed$iv$iv`.add(`localMap$iv$iv`);
            }
         }

         `modifier$iv$iv` = `$changed$iv$iv` as java.util.List;
         `$changed$iv$iv` = new ArrayList();

         for (Object element$iv$ivx : modifier$iv$iv) {
            label164: {
               var var145: Module = `element$iv$ivx` as Module;
               var var191: java.lang.String = (`element$iv$ivx` as Module).getName();
               var10000 = Locale.ROOT;
               var var193: java.lang.String = var191.toLowerCase(var10000);
               if (!StringsKt.contains$default(var193, needle, false, 2, null)) {
                  var var194: java.lang.String = var145.getDescription();
                  var10000 = Locale.ROOT;
                  var var196: java.lang.String = var194.toLowerCase(var10000);
                  if (!StringsKt.contains$default(var196, needle, false, 2, null)) {
                     var197 = false;
                     break label164;
                  }
               }

               var197 = true;
            }

            if (var197) {
               `$changed$iv$iv`.add(`element$iv$ivx`);
            }
         }

         var `$changed$iv$iv$iv`: Any = CollectionsKt.take(
            CollectionsKt.sortedWith(`$changed$iv$iv` as java.util.List, new HomePageKt$SearchResults$lambda$0$$inlined$sortedBy$1()), 24
         );
         `$composer`.updateRememberedValue(`$changed$iv$iv$iv`);
         var10000 = (Locale)`$changed$iv$iv$iv`;
      }

      var `modifier$iv`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      if (`modifier$iv`.isEmpty()) {
         `$composer`.startReplaceGroup(-1149947753);
         ComposerKt.sourceInformation(`$composer`, "656@23406L148");
         var var119: Alignment = Alignment.Companion.getCenter();
         var var124: Int = 48 or 14 and `$dirty` shr 3;
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         var var128: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var119, false);
         var var135: Int = 112 and var124 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var var141: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var var144: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var var147: Modifier = ComposedModifierKt.materializeModifier(`$composer`, modifier);
         var var150: Function0 = ComposeUiNode.Companion.getConstructor();
         var var153: Int = 896 and var135 shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composer`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composer`.startReusableNode();
         if (`$composer`.getInserting()) {
            `$composer`.createNode(var150);
         } else {
            `$composer`.useNode();
         }

         var var155: Composer = Updater.constructor-impl(`$composer`);
         Updater.set-impl(var155, var128, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(var155, var144, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(var155, var141, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(var155, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(var155, var147, ComposeUiNode.Companion.getSetModifier());
         var var157: Int = 14 and var153 shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         var var159: Int = 6 or 112 and var124 shr 6;
         var var160: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 569987075, "C657@23471L73:HomePage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "No modules match",
            null,
            Saturn.INSTANCE.getTextDim-0d7_KjU(),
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
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }

         var var209: ScopeUpdateScope = `$composer`.endRestartGroup();
         if (var209 != null) {
            var209.updateScope(HomePageKt::SearchResults$lambda$2);
         }

         return;
      }

      `$composer`.startReplaceGroup(-1149775734);
      `$composer`.endReplaceGroup();
      var var117: Modifier = ScrollKt.verticalScroll$default(modifier, ScrollKt.rememberScrollState(0, `$composer`, 0, 1), false, null, false, 14, null);
      var var118: androidx.compose.foundation.layout.Arrangement.Vertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)2)) as androidx.compose.foundation.layout.Arrangement.Vertical;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         var118, Alignment.Companion.getStart(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3
      );
      var var134: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var117);
      var var149: Function0 = ComposeUiNode.Companion.getConstructor();
      var var152: Int = 896 and var134 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(var149);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$ivx`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and var152 shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      var `$this$SearchResults_u24lambda_u243`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 315833218, "C:HomePage.kt#n5hsct");
      `$composer`.startReplaceGroup(841472409);
      ComposerKt.sourceInformation(`$composer`, "*667@23895L99,663@23735L1517");

      var `$this$forEach$iv`: java.lang.Iterable;
      for (Object element$iv : $this$forEach$iv) {
         var module: Module = `element$iv` as Module;
         var var200: Modifier = ClipKt.clip(
            SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null),
            RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)7)) as Shape
         );
         var var10001: Boolean = false;
         var var10002: Any = null;
         var var10003: Any = null;
         var var10004: Any = null;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 1874521562, "CC(remember):HomePage.kt#9igjgp");
         var `invalid$ivx`: Boolean = `$composer`.changedInstance(module) or (`$dirty` and 7168) == 2048;
         var `$changed$ivxx`: Any = `$composerx`.rememberedValue();
         var var10005: Any;
         if (!`invalid$ivx` && `$changed$ivxx` != Composer.Companion.getEmpty()) {
            var10005 = `$changed$ivxx`;
         } else {
            var var55: Function0 = HomePageKt::SearchResults$lambda$3$0$0$0;
            var10001 = false;
            var10002 = null;
            var10003 = null;
            var10004 = null;
            `$composerx`.updateRememberedValue(var55);
            var10005 = var55;
         }

         var var162: Function0 = var10005 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         var var165: Modifier = PaddingKt.padding-VpY3zN4(
            ClickableKt.clickable-oSLSa3U$default(
               var200, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var162, 15, null
            ),
            Dp.constructor-impl((float)6),
            Dp.constructor-impl((float)4)
         );
         var var169: Vertical = Alignment.Companion.getCenterVertically();
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
         );
         var `measurePolicy$ivxx`: MeasurePolicy = RowKt.rowMeasurePolicy(
            Arrangement.INSTANCE.getStart(), var169, `$composerx`, 14 and 384 shr 3 or 112 and 384 shr 3
         );
         var `$changed$iv$iv`: Int = 112 and 384 shl 3;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
         );
         var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composerx`, 0));
         var `localMap$iv$ivxx`: CompositionLocalMap = `$composerx`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composerx`, var165);
         var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$iv`: Int = 896 and `$changed$iv$iv` shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composerx`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composerx`.startReusableNode();
         if (`$composerx`.getInserting()) {
            `$composerx`.createNode(`factory$iv$iv$iv`);
         } else {
            `$composerx`.useNode();
         }

         var `$this$Layout_u24lambda_u240$iv$ivx`: Composer = Updater.constructor-impl(`$composerx`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivxx`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$ivxxx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
         var `$changedxx`: Int = 6 or 112 and 384 shr 6;
         var `$this$SearchResults_u24lambda_u243_u240_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -922334642, "C674@24156L280,682@24453L159,687@24629L28,688@24674L30,689@24721L28,695@25008L51,690@24766L472:HomePage.kt#n5hsct"
         );
         var var202: java.lang.String = module.getName();
         TextKt.Text--4IGK_g(
            var202,
            RowScope.weight$default(`$this$SearchResults_u24lambda_u243_u240_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
            Saturn.INSTANCE.getText-0d7_KjU(),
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
            `$composerx`,
            3456,
            3120,
            120816
         );
         var var203: ModuleCategory = module.getCategory();
         TextKt.Text--4IGK_g(
            tabLabel(var203),
            null,
            Saturn.INSTANCE.getTextMuted-0d7_KjU(),
            TextUnitKt.getSp(8),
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
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composerx`, 6);
         SaturnSwitch(module.isEnabled(), `$composerx`, 0);
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composerx`, 6);
         var var208: Modifier = BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)15)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)4)) as Shape
            ),
            Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.06F, 0.0F, 0.0F, 0.0F, 14, null),
            null,
            2,
            null
         );
         var10001 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -583915826, "CC(remember):HomePage.kt#9igjgp");
         var `invalid$ivxx`: Boolean = `$composerx`.changedInstance(module);
         var `$changed$ivxxxx`: Any = `$composerx`.rememberedValue();
         if (!`invalid$ivxx` && `$changed$ivxxxx` != Composer.Companion.getEmpty()) {
            var10005 = `$changed$ivxxxx`;
         } else {
            var var93: Function0 = HomePageKt::SearchResults$lambda$3$0$1$0$0;
            var10001 = false;
            var10002 = null;
            var10003 = null;
            var10004 = null;
            `$composerx`.updateRememberedValue(var93);
            var10005 = var93;
         }

         var var177: Function0 = var10005 as Function0;
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         var var178: Modifier = ClickableKt.clickable-oSLSa3U$default(
            var208, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var177, 15, null
         );
         var var186: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         var `measurePolicy$ivxxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var186, false);
         var `$changed$iv$ivx`: Int = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
         );
         var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composerx`, 0));
         var `localMap$iv$ivx`: CompositionLocalMap = `$composerx`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composerx`, var178);
         var `factory$iv$iv$ivx`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$ivx`: Int = 896 and `$changed$iv$ivx` shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composerx`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composerx`.startReusableNode();
         if (`$composerx`.getInserting()) {
            `$composerx`.createNode(`factory$iv$iv$ivx`);
         } else {
            `$composerx`.useNode();
         }

         var `$this$Layout_u24lambda_u240$iv$ivxx`: Composer = Updater.constructor-impl(`$composerx`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$ivxxxxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         var `$changedxxx`: Int = 6 or 112 and 48 shr 6;
         var `$this$SearchResults_u24lambda_u243_u240_u241_u241`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 291610659, "C698@25157L63:HomePage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "›",
            null,
            Saturn.INSTANCE.getTextDim-0d7_KjU(),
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
            `$composerx`,
            3462,
            0,
            131058
         );
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         `$composerx`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         `$composerx`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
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

   var var210: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var210 != null) {
      var210.updateScope(HomePageKt::SearchResults$lambda$4);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1968157901, startOffset = 25369, endOffset = 27593)
private fun ActiveCard(modifier: Modifier, modules: List<Module>, version: Int, onChanged: () -> Unit) {
   `$composer` = `$composer`.startRestartGroup(-1968157901);
   ComposerKt.sourceInformation(`$composer`, "C(ActiveCard)N(modifier,modules,version,onChanged)708@25483L117,711@25605L1986:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if ((if ((`$changed` and 64) == 0) `$composer`.changed(modules) else `$composer`.changedInstance(modules))) 32 else 16;
   }

   if ((`$changed` and 384) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 256 else 128;
   }

   if ((`$changed` and 3072) == 0) {
      `$dirty` |= if (`$composer`.changedInstance(onChanged)) 2048 else 1024;
   }

   if (`$composer`.shouldExecute((`$dirty` and 1171) != 1170, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1968157901, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ActiveCard (HomePage.kt:707)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, -1614128856, "CC(remember):HomePage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = (`$dirty` and 896) == 256 or ((`$dirty` and 112) == 32 || (`$dirty` and 64) != 0 && `$composer`.changed(modules));
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`horizontalAlignment$iv` && `$changed$iv` != Composer.Companion.getEmpty()) {
         var10000 = `$changed$iv`;
      } else {
         var `modifier$iv$iv`: java.lang.Iterable = modules;
         var `$changed$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : $this$filter$iv) {
            if ((`localMap$iv$iv` as Module).isEnabled() && (`localMap$iv$iv` as Module).getCategory() != ModuleCategory.COSMETICS) {
               `$changed$iv$iv`.add(`localMap$iv$iv`);
            }
         }

         var `$composer$iv$iv$iv`: Any = `$changed$iv$iv` as java.util.List;
         `$composer`.updateRememberedValue(`$changed$iv$iv` as java.util.List);
         var10000 = `$composer$iv$iv$iv`;
      }

      var `modifier$iv`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var114: Modifier = PaddingKt.padding-3ABfNKs(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            Saturn.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)12)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var120: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var var121: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var var123: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var var124: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var var125: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var114);
      var var126: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$iv`: Int = 896 and var121 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(var126);
      } else {
         `$composer`.useNode();
      }

      var `$this$Layout_u24lambda_u240$iv$iv`: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var120, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var124, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var123, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var125, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$ActiveCard_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      `$composer`.startReplaceGroup(700754244);
      ComposerKt.sourceInformation(`$composer`, "C718@25803L315,727@26127L29,739@26616L21,739@26559L1026:HomePage.kt#n5hsct");
      var `modifier$ivx`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `horizontalAlignment$ivx`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `horizontalAlignment$ivx`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
      var `factory$iv$iv$iv`: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$ivx`: Int = 896 and `$changed$iv$iv` shl 6;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivxx`: Int = 14 and `$changed$iv$iv$ivx` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
      var `$changedxx`: Int = 6 or 112 and 390 shr 6;
      var `$this$ActiveCard_u24lambda_u241_u242`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1677747712, "C719@25894L21,720@25928L27,721@25968L140:HomePage.kt#n5hsct");
      SaturnLabel("Active", `$composer`, 6);
      SpacerKt.Spacer(RowScope.weight$default(`$this$ActiveCard_u24lambda_u241_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      TextKt.Text--4IGK_g(
         java.lang.String.valueOf(`modifier$iv`.size()),
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      if (`modifier$iv`.isEmpty()) {
         `$composer`.startReplaceGroup(701091182);
         ComposerKt.sourceInformation(`$composer`, "729@26201L313");
         `modifier$ivx` = ColumnScope.weight$default(
            `$this$ActiveCard_u24lambda_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
         );
         var var138: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         `measurePolicy$ivx` = BoxKt.maybeCachedBoxMeasurePolicy(var138, false);
         `$changed$iv$iv` = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
         `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
         `factory$iv$iv$iv` = ComposeUiNode.Companion.getConstructor();
         `$changed$iv$iv$ivx` = 896 and `$changed$iv$iv` shl 6;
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
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         `$changed$ivxx` = 14 and `$changed$iv$iv$ivx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         `$changedxx` = 6 or 112 and 48 shr 6;
         var var168: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 864583085, "C730@26296L204:HomePage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            "No module is running",
            null,
            Saturn.INSTANCE.getTextDim-0d7_KjU(),
            TextUnitKt.getSp(9),
            null,
            null,
            null,
            0L,
            null,
            TextAlign.box-impl(TextAlign.Companion.getCenter-e0LSkKk()),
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
            130546
         );
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(701440025);
         `$composer`.endReplaceGroup();
         `modifier$ivx` = ScrollKt.verticalScroll$default(
            ColumnScope.weight$default(
               `$this$ActiveCard_u24lambda_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
            ),
            ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
            false,
            null,
            false,
            14,
            null
         );
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
         );
         `measurePolicy$ivx` = ColumnKt.columnMeasurePolicy(
            Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
         );
         `$changed$iv$iv` = 112 and 0 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
         `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
         `factory$iv$iv$iv` = ComposeUiNode.Companion.getConstructor();
         `$changed$iv$iv$ivx` = 896 and `$changed$iv$iv` shl 6;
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
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         `$changed$ivxx` = 14 and `$changed$iv$iv$ivx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
         `$changedxx` = 6 or 112 and 0 shr 6;
         var `$composerx`: Composer = `$composer`;
         var var167: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1619917237, "C:HomePage.kt#n5hsct");
         `$composer`.startReplaceGroup(-1299181167);
         ComposerKt.sourceInformation(`$composer`, "*746@26912L111,741@26697L864");

         var `$this$forEach$iv`: java.lang.Iterable;
         for (Object element$iv : $this$forEach$iv) {
            var module: Module = `element$iv` as Module;
            var10000 = ClipKt.clip(
               SizeKt.height-3ABfNKs(SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), Dp.constructor-impl((float)26)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)7)) as Shape
            );
            var var10001: Boolean = false;
            var var10002: Any = null;
            var var10003: Any = null;
            var var10004: Any = null;
            ComposerKt.sourceInformationMarkerStart(`$composerx`, -1262876583, "CC(remember):HomePage.kt#9igjgp");
            var `invalid$ivx`: Boolean = `$composer`.changedInstance(module) or (`$dirty` and 7168) == 2048;
            var `$changed$ivxxx`: Any = `$composerx`.rememberedValue();
            var var10005: Any;
            if (!`invalid$ivx` && `$changed$ivxxx` != Composer.Companion.getEmpty()) {
               var10005 = `$changed$ivxxx`;
            } else {
               var var82: Function0 = HomePageKt::ActiveCard$lambda$1$2$0$0$0;
               var10001 = false;
               var10002 = null;
               var10003 = null;
               var10004 = null;
               `$composerx`.updateRememberedValue(var82);
               var10005 = var82;
            }

            var var172: Function0 = var10005 as Function0;
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            var var174: Modifier = PaddingKt.padding-VpY3zN4$default(
               ClickableKt.clickable-oSLSa3U$default(
                  (Modifier)var10000, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var172, 15, null
               ),
               Dp.constructor-impl((float)6),
               0.0F,
               2,
               null
            );
            var var178: Vertical = Alignment.Companion.getCenterVertically();
            ComposerKt.sourceInformationMarkerStart(
               `$composerx`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
            );
            var `measurePolicy$ivxx`: MeasurePolicy = RowKt.rowMeasurePolicy(
               Arrangement.INSTANCE.getStart(), var178, `$composerx`, 14 and 384 shr 3 or 112 and 384 shr 3
            );
            var `$changed$iv$ivx`: Int = 112 and 384 shl 3;
            ComposerKt.sourceInformationMarkerStart(
               `$composerx`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
            );
            var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composerx`, 0));
            var `localMap$iv$ivx`: CompositionLocalMap = `$composerx`.getCurrentCompositionLocalMap();
            var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composerx`, var174);
            var `factory$iv$iv$ivx`: Function0 = ComposeUiNode.Companion.getConstructor();
            var `$changed$iv$iv$ivxx`: Int = 896 and `$changed$iv$ivx` shl 6;
            ComposerKt.sourceInformationMarkerStart(
               `$composerx`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp"
            );
            if (`$composerx`.getApplier() !is Applier) {
               ComposablesKt.invalidApplier();
            }

            `$composerx`.startReusableNode();
            if (`$composerx`.getInserting()) {
               `$composerx`.createNode(`factory$iv$iv$ivx`);
            } else {
               `$composerx`.useNode();
            }

            var `$this$Layout_u24lambda_u240$iv$ivxx`: Composer = Updater.constructor-impl(`$composerx`);
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
            Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
            Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
            var `$changed$ivxxxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
            ComposerKt.sourceInformationMarkerStart(`$composerx`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
            var `$changedxxx`: Int = 6 or 112 and 384 shr 6;
            var `$this$ActiveCard_u24lambda_u241_u242_u240_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
            ComposerKt.sourceInformationMarkerStart(`$composerx`, 558420950, "C753@27184L308,761@27513L30:HomePage.kt#n5hsct");
            var10000 = module.getName();
            TextKt.Text--4IGK_g(
               (java.lang.String)var10000,
               RowScope.weight$default(`$this$ActiveCard_u24lambda_u241_u242_u240_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
               Saturn.INSTANCE.getText-0d7_KjU(),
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
               `$composerx`,
               3456,
               3120,
               120816
            );
            SaturnSwitch(module.isEnabled(), `$composerx`, 0);
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            `$composerx`.endNode();
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
            ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         }

         `$composerx`.endReplaceGroup();
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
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

   var var190: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var190 != null) {
      var190.updateScope(HomePageKt::ActiveCard$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 979357947, startOffset = 27662, endOffset = 28449)
private fun ConfigProfileCard(modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(979357947);
   ComposerKt.sourceInformation(`$composer`, "C(ConfigProfileCard)N(modifier)776@27887L35,771@27710L737:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(979357947, `$dirty`, -1, "dev.octoclient.integration.oneconfig.ConfigProfileCard (HomePage.kt:770)");
      }

      var var55: Modifier = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
         ),
         Dp.constructor-impl((float)1),
         Saturn.INSTANCE.getRim-0d7_KjU(),
         Saturn.INSTANCE.getCardShape() as Shape
      );
      var var10001: Boolean = false;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 565156478, "CC(remember):HomePage.kt#9igjgp");
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (`$changed$iv` === Composer.Companion.getEmpty()) {
         var var42: Function0 = HomePageKt::ConfigProfileCard$lambda$0$0;
         var10001 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var42);
         var10005 = var42;
      } else {
         var10005 = `$changed$iv`;
      }

      var var44: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var47: Modifier = PaddingKt.padding-VpY3zN4(
         ClickableKt.clickable-oSLSa3U$default(var55, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var44, 15, null),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)9)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var54: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var54, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$ConfigProfileCard_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -75388042, "C779@27997L29,780@28035L27,781@28071L154,787@28234L207:HomePage.kt#n5hsct");
      SaturnLabel("Config profile", `$composer`, 6);
      SpacerKt.Spacer(
         ColumnScope.weight$default(`$this$ConfigProfileCard_u24lambda_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0
      );
      TextKt.Text--4IGK_g(
         "Standard",
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(10),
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
         "1 profile · saved automatically",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
         3462,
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

   var var57: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var57 != null) {
      var57.updateScope(HomePageKt::ConfigProfileCard$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 549235465, startOffset = 28556, endOffset = 29388)
private fun FriendsCard(modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(549235465);
   ComposerKt.sourceInformation(`$composer`, "C(FriendsCard)N(modifier)800@28598L788:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(549235465, `$dirty`, -1, "dev.octoclient.integration.oneconfig.FriendsCard (HomePage.kt:799)");
      }

      var var71: Modifier = PaddingKt.padding-VpY3zN4(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            Saturn.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)9)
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
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var71);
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
      var `$this$FriendsCard_u24lambda_u240`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 977771386, "C807@28826L22,808@28857L27,809@28893L487:HomePage.kt#n5hsct");
      SaturnLabel("Friends", `$composer`, 6);
      SpacerKt.Spacer(ColumnScope.weight$default(`$this$FriendsCard_u24lambda_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      var var32: Vertical = Alignment.Companion.getCenterVertically();
      var var76: Horizontal = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)3)) as Horizontal;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var var75: Modifier = Modifier.Companion as Modifier;
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(var76, var32, `$composer`, 14 and 432 shr 3 or 112 and 432 shr 3);
      var `$changed$iv$ivx`: Int = 112 and 432 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var75);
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
      var `$changedxx`: Int = 6 or 112 and 432 shr 6;
      var `$this$FriendsCard_u24lambda_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1377828487, "C810@29011L21,811@29045L21,812@29079L21,813@29113L28,814@29154L216:HomePage.kt#n5hsct");
      FriendDot(4286344447L, `$composer`, 6);
      FriendDot(4282362272L, `$composer`, 6);
      FriendDot(4291062666L, `$composer`, 6);
      SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)8)), `$composer`, 6);
      TextKt.Text--4IGK_g(
         "No friends added",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
         3462,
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

   var var79: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var79 != null) {
      var79.updateScope(HomePageKt::FriendsCard$lambda$1);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1236086602, startOffset = 29410, endOffset = 29635)
private fun FriendDot(color: Long) {
   `$composer` = `$composer`.startRestartGroup(1236086602);
   ComposerKt.sourceInformation(`$composer`, "C(FriendDot)N(color)827@29443L190:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(color)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1236086602, `$dirty`, -1, "dev.octoclient.integration.oneconfig.FriendDot (HomePage.kt:826)");
      }

      BoxKt.Box(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)), RoundedCornerShapeKt.getCircleShape() as Shape),
               ColorKt.Color(color),
               null,
               2,
               null
            ),
            Dp.constructor-impl((float)1),
            ColorKt.Color(4280493356L),
            RoundedCornerShapeKt.getCircleShape() as Shape
         ),
         `$composer`,
         0
      );
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var11: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var11 != null) {
      var11.updateScope(HomePageKt::FriendDot$lambda$0);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1918434411, startOffset = 29746, endOffset = 30528)
private fun HudCard(modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(1918434411);
   ComposerKt.sourceInformation(`$composer`, "C(HudCard)N(modifier)839@29799L48,845@30029L54,840@29852L674:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1918434411, `$dirty`, -1, "dev.octoclient.integration.oneconfig.HudCard (HomePage.kt:838)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 1074500731, "CC(remember):HomePage.kt#9igjgp");
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (`$changed$iv` === Composer.Companion.getEmpty()) {
         var var55: Any = ModuleManager.get().getHudModules().size();
         `$composer`.updateRememberedValue(var55);
         var10000 = var55;
      } else {
         var10000 = `$changed$iv`;
      }

      var `modifier$iv`: Int = (var10000 as java.lang.Number).intValue();
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var10000 = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
         ),
         Dp.constructor-impl((float)1),
         Saturn.INSTANCE.getRim-0d7_KjU(),
         Saturn.INSTANCE.getCardShape() as Shape
      );
      var var10001: Boolean = false;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1074508097, "CC(remember):HomePage.kt#9igjgp");
      `$changed$iv` = `$composer`.rememberedValue();
      var var10005: Any;
      if (`$changed$iv` === Composer.Companion.getEmpty()) {
         var var38: Function0 = HomePageKt::HudCard$lambda$1$0;
         var10001 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var38);
         var10005 = var38;
      } else {
         var10005 = `$changed$iv`;
      }

      var var41: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var44: Modifier = PaddingKt.padding-VpY3zN4(
         ClickableKt.clickable-oSLSa3U$default(
            (Modifier)var10000, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var41, 15, null
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)9)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var57: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var57, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$HudCard_u24lambda_u242`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1298901864, "C848@30158L18,849@30185L27,850@30221L177,856@30407L113:HomePage.kt#n5hsct");
      SaturnLabel("HUD", `$composer`, 6);
      SpacerKt.Spacer(ColumnScope.weight$default(`$this$HudCard_u24lambda_u242`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      TextKt.Text--4IGK_g(
         `modifier$iv` + " elements",
         null,
         Saturn.INSTANCE.getText-0d7_KjU(),
         TextUnitKt.getSp(10),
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
      TextKt.Text--4IGK_g(
         "Customize",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   var var61: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var61 != null) {
      var61.updateScope(HomePageKt::HudCard$lambda$3);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 218305267, startOffset = 30630, endOffset = 30859)
private fun SaturnLabel(text: String) {
   `$composer` = `$composer`.startRestartGroup(218305267);
   ComposerKt.sourceInformation(`$composer`, "C(SaturnLabel)N(text)867@30666L191:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(text)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(218305267, `$dirty`, -1, "dev.octoclient.integration.oneconfig.SaturnLabel (HomePage.kt:866)");
      }

      var var10000: java.lang.String = text.toUpperCase(Locale.ROOT);
      TextKt.Text--4IGK_g(
         var10000,
         null,
         Color.copy-wmQWz5c$default(Saturn.INSTANCE.getAccent-0d7_KjU(), 0.85F, 0.0F, 0.0F, 0.0F, 14, null),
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
      var5.updateScope(HomePageKt::SaturnLabel$lambda$0);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -1781367260, startOffset = 30967, endOffset = 31513)
private fun SaturnSwitch(enabled: Boolean) {
   `$composer` = `$composer`.startRestartGroup(-1781367260);
   ComposerKt.sourceInformation(`$composer`, "C(SaturnSwitch)N(enabled)879@31008L503:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(enabled)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-1781367260, `$dirty`, -1, "dev.octoclient.integration.oneconfig.SaturnSwitch (HomePage.kt:878)");
      }

      var var36: Modifier = BackgroundKt.background-bw27NRU(
         SizeKt.height-3ABfNKs(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)26)), Dp.constructor-impl((float)13)),
         if (enabled) Saturn.INSTANCE.getAccent-0d7_KjU() else ColorKt.Color(4282004266L),
         RoundedCornerShapeKt.getCircleShape() as Shape
      );
      var var38: Alignment = Alignment.Companion.getCenterStart();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
      );
      var `measurePolicy$iv`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var38, false);
      var `$changed$iv$iv`: Int = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var36);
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
      var `$this$SaturnSwitch_u24lambda_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 1941342456, "C886@31248L257:HomePage.kt#n5hsct");
      BoxKt.Box(
         BackgroundKt.background-bw27NRU(
            SizeKt.size-3ABfNKs(
               OffsetKt.offset-VpY3zN4$default(
                  PaddingKt.padding-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)2)),
                  if (enabled) Dp.constructor-impl((float)13) else Dp.constructor-impl((float)0),
                  0.0F,
                  2,
                  null
               ),
               Dp.constructor-impl((float)9)
            ),
            if (enabled) Saturn.INSTANCE.getAccentInk-0d7_KjU() else Saturn.INSTANCE.getTextMuted-0d7_KjU(),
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

   var var49: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var49 != null) {
      var49.updateScope(HomePageKt::SaturnSwitch$lambda$1);
   }
}

private fun catalogRows(version: Int): List<CatalogRowInfo> {
   var var10000: java.util.List = ModuleManager.get().getModules();
   var glazed: java.lang.Iterable = var10000;
   var joru: java.util.Collection = new ArrayList();

   for (Object element$iv$iv : $this$filter$iv) {
      if ((`$this$filter$iv` as Module).getCategory() != ModuleCategory.COSMETICS) {
         joru.add(`$this$filter$iv`);
      }
   }

   var modules: java.util.List = joru as java.util.List;
   var `$this$filter$ivx`: java.lang.Iterable = joru as java.util.List;
   var `destination$iv$ivx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivx : $this$filter$ivx) {
      if (`element$iv$ivx` as Module is MeteorAdapter && ((`element$iv$ivx` as Module) as MeteorAdapter).getSection() === ModuleSection.GLAZED) {
         `destination$iv$ivx`.add(`element$iv$ivx`);
      }
   }

   var var17: java.util.List = `destination$iv$ivx` as java.util.List;
   var `$this$filter$ivxx`: java.lang.Iterable = modules;
   var `destination$iv$ivxx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivxx : $this$filter$ivxx) {
      if (`element$iv$ivxx` as Module is MeteorAdapter && ((`element$iv$ivxx` as Module) as MeteorAdapter).getSection() === ModuleSection.REJECTS) {
         `destination$iv$ivxx`.add(`element$iv$ivxx`);
      }
   }

   var var19: java.util.List = `destination$iv$ivxx` as java.util.List;
   var `$this$filter$ivxxx`: java.lang.Iterable = modules;
   var `destination$iv$ivxxx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivxxx : $this$filter$ivxxx) {
      if (`element$iv$ivxxx` as Module is MeteorAdapter
         && ((`element$iv$ivxxx` as Module) as MeteorAdapter).getSection() != ModuleSection.GLAZED
         && ((`element$iv$ivxxx` as Module) as MeteorAdapter).getSection() != ModuleSection.REJECTS) {
         `destination$iv$ivxxx`.add(`element$iv$ivxxx`);
      }
   }

   var var21: java.util.List = `destination$iv$ivxxx` as java.util.List;
   var `$this$filter$ivxxxx`: java.lang.Iterable = modules;
   var `destination$iv$ivxxxx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivxxxx : $this$filter$ivxxxx) {
      if (`element$iv$ivxxxx` as Module is JoruAdapter) {
         `destination$iv$ivxxxx`.add(`element$iv$ivxxxx`);
      }
   }

   var var24: java.util.List = `destination$iv$ivxxxx` as java.util.List;
   var `$this$filter$ivxxxxx`: java.lang.Iterable = modules;
   var `destination$iv$ivxxxxx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivxxxxx : $this$filter$ivxxxxx) {
      if (`element$iv$ivxxxxx` as Module is NoRiskModules.NoRiskAdapter) {
         `destination$iv$ivxxxxx`.add(`element$iv$ivxxxxx`);
      }
   }

   var var28: java.util.List = `destination$iv$ivxxxxx` as java.util.List;
   var `$this$filter$ivxxxxxx`: java.lang.Iterable = modules;
   var `destination$iv$ivxxxxxx`: java.util.Collection = new ArrayList();

   for (Object element$iv$ivxxxxxx : $this$filter$ivxxxxxx) {
      if ((`element$iv$ivxxxxxx` as Module) !is MeteorAdapter
         && (`element$iv$ivxxxxxx` as Module) !is JoruAdapter
         && (`element$iv$ivxxxxxx` as Module) !is NoRiskModules.NoRiskAdapter) {
         `destination$iv$ivxxxxxx`.add(`element$iv$ivxxxxxx`);
      }
   }

   return CollectionsKt.listOf(
      new CatalogRowInfo[]{
         catalogRows$row("OctoClient", `destination$iv$ivxxxxxx` as java.util.List<? extends Module>),
         catalogRows$row("Glazed", var17),
         catalogRows$row("Rejects", var19),
         catalogRows$row("Meteor", var21),
         catalogRows$row("Joru", var24),
         catalogRows$row("NoRisk", var28)
      }
   );
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = -741042809, startOffset = 33148, endOffset = 35819)
private fun CatalogsCard(modifier: Modifier, version: Int) {
   `$composer` = `$composer`.startRestartGroup(-741042809);
   ComposerKt.sourceInformation(`$composer`, "C(CatalogsCard)N(modifier,version)939@33216L42,940@33263L2554:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if ((`$changed` and 48) == 0) {
      `$dirty` |= if (`$composer`.changed(version)) 32 else 16;
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(-741042809, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CatalogsCard (HomePage.kt:938)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 822433905, "CC(remember):HomePage.kt#9igjgp");
      var `horizontalAlignment$iv`: Boolean = (`$dirty` and 112) == 32;
      var `$changed$iv`: Any = `$composer`.rememberedValue();
      var var10000: Any;
      if (!`horizontalAlignment$iv` && `$changed$iv` != Composer.Companion.getEmpty()) {
         var10000 = `$changed$iv`;
      } else {
         var `modifier$iv$iv`: Any = catalogRows(version);
         `$composer`.updateRememberedValue(`modifier$iv$iv`);
         var10000 = `modifier$iv$iv`;
      }

      var `modifier$iv`: java.util.List = var10000 as java.util.List;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var132: Modifier = PaddingKt.padding-VpY3zN4(
         BorderKt.border-xT4_qwU(
            BackgroundKt.background-bw27NRU$default(
               ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
            ),
            Dp.constructor-impl((float)1),
            Saturn.INSTANCE.getRim-0d7_KjU(),
            Saturn.INSTANCE.getCardShape() as Shape
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)9)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var139: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var `$changed$iv$iv`: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var132);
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
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, var139, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `localMap$iv$iv`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `compositeKeyHash$iv$iv`, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$iv`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(`$this$Layout_u24lambda_u240$iv$iv`, `materialized$iv$iv`, ComposeUiNode.Companion.getSetModifier());
      var `$changed$ivx`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$CatalogsCard_u24lambda_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 682099138, "C947@33491L352,956@33852L29,957@33890L1921:HomePage.kt#n5hsct");
      var `modifier$ivx`: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
      var `horizontalAlignment$ivx`: Vertical = Alignment.Companion.getCenterVertically();
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
      );
      var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
         Arrangement.INSTANCE.getStart(), `horizontalAlignment$ivx`, `$composer`, 14 and 390 shr 3 or 112 and 390 shr 3
      );
      var `$changed$iv$ivx`: Int = 112 and 390 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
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
      var `$this$CatalogsCard_u24lambda_u241_u241`: RowScope = RowScopeInstance.INSTANCE as RowScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 418060827, "C948@33582L33,949@33628L27,950@33668L165:HomePage.kt#n5hsct");
      SaturnLabel("Integrated clients", `$composer`, 6);
      SpacerKt.Spacer(RowScope.weight$default(`$this$CatalogsCard_u24lambda_u241_u241`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      var `$this$forEach$iv`: java.lang.Iterable = `modifier$iv`;
      var `$i$f$forEach`: Int = 0;

      for (Object element$iv : $this$forEach$iv) {
         `$i$f$forEach` += (`element$iv` as CatalogRowInfo).getTotal();
      }

      TextKt.Text--4IGK_g(
         `$i$f$forEach` + " modules",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      `modifier$ivx` = ColumnScope.weight$default(
         `$this$CatalogsCard_u24lambda_u241`, SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null), 1.0F, false, 2, null
      );
      var var146: androidx.compose.foundation.layout.Arrangement.Vertical = Arrangement.INSTANCE.getSpaceEvenly() as androidx.compose.foundation.layout.Arrangement.Vertical;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      `measurePolicy$ivx` = ColumnKt.columnMeasurePolicy(var146, Alignment.Companion.getStart(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3);
      `$changed$iv$ivx` = 112 and 48 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      `compositeKeyHash$iv$ivx` = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      `localMap$iv$ivx` = `$composer`.getCurrentCompositionLocalMap();
      `materialized$iv$ivx` = ComposedModifierKt.materializeModifier(`$composer`, `modifier$ivx`);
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
      `$changedxx` = 6 or 112 and 48 shr 6;
      var `$composerx`: Composer = `$composer`;
      var var161: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2075426073, "C:HomePage.kt#n5hsct");
      `$composer`.startReplaceGroup(2145159365);
      ComposerKt.sourceInformation(`$composer`, "*959@34032L1755");

      for (Object element$iv : $this$forEach$iv) {
         var var167: CatalogRowInfo = var166 as CatalogRowInfo;
         var var168: Modifier = SizeKt.fillMaxWidth$default(Modifier.Companion as Modifier, 0.0F, 1, null);
         var var169: Vertical = Alignment.Companion.getCenterVertically();
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, 844473419, "CC(Row)N(modifier,horizontalArrangement,verticalAlignment,content)99@5132L58,100@5195L131:Row.kt#2w3rfo"
         );
         var `measurePolicy$ivx`: MeasurePolicy = RowKt.rowMeasurePolicy(
            Arrangement.INSTANCE.getStart(), var169, `$composerx`, 14 and 390 shr 3 or 112 and 390 shr 3
         );
         var `$changed$iv$ivxx`: Int = 112 and 390 shl 3;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
         );
         var `compositeKeyHash$iv$ivxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composerx`, 0));
         var `localMap$iv$ivxx`: CompositionLocalMap = `$composerx`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivxx`: Modifier = ComposedModifierKt.materializeModifier(`$composerx`, var168);
         var `factory$iv$iv$ivxx`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$ivxx`: Int = 896 and `$changed$iv$ivxx` shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composerx`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composerx`.startReusableNode();
         if (`$composerx`.getInserting()) {
            `$composerx`.createNode(`factory$iv$iv$ivxx`);
         } else {
            `$composerx`.useNode();
         }

         var `$this$Layout_u24lambda_u240$iv$ivxx`: Composer = Updater.constructor-impl(`$composerx`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `localMap$iv$ivxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `compositeKeyHash$iv$ivxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxx`, `materialized$iv$ivxx`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$ivxxx`: Int = 14 and `$changed$iv$iv$ivxx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 1456264949, "C101@5240L9:Row.kt#2w3rfo");
         var `$changedxxx`: Int = 6 or 112 and 390 shr 6;
         var `$this$CatalogsCard_u24lambda_u241_u241_u240_u240`: RowScope = RowScopeInstance.INSTANCE as RowScope;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -54608308, "C960@34131L632,974@34784L28,975@34833L210,981@35064L28,982@35113L312,990@35446L28,991@35495L274:HomePage.kt#n5hsct"
         );
         var var171: Modifier = BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(
               SizeKt.size-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)16)),
               RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)5)) as Shape
            ),
            Color.copy-wmQWz5c$default(Saturn.INSTANCE.getAccent-0d7_KjU(), if (var167.getActive() > 0) 0.95F else 0.22F, 0.0F, 0.0F, 0.0F, 14, null),
            null,
            2,
            null
         );
         var var177: Alignment = Alignment.Companion.getCenter();
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, 1042775818, "CC(Box)N(modifier,contentAlignment,propagateMinConstraints,content)71@3431L131:Box.kt#2w3rfo"
         );
         var `measurePolicy$ivxx`: MeasurePolicy = BoxKt.maybeCachedBoxMeasurePolicy(var177, false);
         var `$changed$iv$ivxxx`: Int = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(
            `$composerx`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh"
         );
         var `compositeKeyHash$iv$ivxxx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composerx`, 0));
         var `localMap$iv$ivxxx`: CompositionLocalMap = `$composerx`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivxxx`: Modifier = ComposedModifierKt.materializeModifier(`$composerx`, var171);
         var `factory$iv$iv$ivxxx`: Function0 = ComposeUiNode.Companion.getConstructor();
         var `$changed$iv$iv$ivxxx`: Int = 896 and `$changed$iv$ivxxx` shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composerx`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composerx`.startReusableNode();
         if (`$composerx`.getInserting()) {
            `$composerx`.createNode(`factory$iv$iv$ivxxx`);
         } else {
            `$composerx`.useNode();
         }

         var `$this$Layout_u24lambda_u240$iv$ivxxx`: Composer = Updater.constructor-impl(`$composerx`);
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `measurePolicy$ivxx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `localMap$iv$ivxxx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `compositeKeyHash$iv$ivxxx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(`$this$Layout_u24lambda_u240$iv$ivxxx`, `materialized$iv$ivxxx`, ComposeUiNode.Companion.getSetModifier());
         var `$changed$ivxxxx`: Int = 14 and `$changed$iv$iv$ivxxx` shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, 1833054614, "C72@3476L9:Box.kt#2w3rfo");
         var `$changedxxxx`: Int = 6 or 112 and 48 shr 6;
         var `$this$CatalogsCard_u24lambda_u241_u241_u240_u240_u240`: BoxScope = BoxScopeInstance.INSTANCE as BoxScope;
         ComposerKt.sourceInformationMarkerStart(`$composerx`, -1989992873, "C967@34496L245:HomePage.kt#n5hsct");
         TextKt.Text--4IGK_g(
            StringsKt.take(var167.getTitle(), 1),
            null,
            Saturn.INSTANCE.getAccentInk-0d7_KjU(),
            TextUnitKt.getSp(8),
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
            `$composerx`,
            200064,
            0,
            131026
         );
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         `$composerx`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)7)), `$composerx`, 6);
         TextKt.Text--4IGK_g(
            var167.getTitle(),
            null,
            Saturn.INSTANCE.getText-0d7_KjU(),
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
            `$composerx`,
            200064,
            0,
            131026
         );
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)7)), `$composerx`, 6);
         TextKt.Text--4IGK_g(
            var167.getSample(),
            RowScope.weight$default(`$this$CatalogsCard_u24lambda_u241_u241_u240_u240`, Modifier.Companion as Modifier, 1.0F, false, 2, null),
            Saturn.INSTANCE.getTextMuted-0d7_KjU(),
            TextUnitKt.getSp(8),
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
            `$composerx`,
            3456,
            3120,
            120816
         );
         SpacerKt.Spacer(SizeKt.width-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)6)), `$composerx`, 6);
         TextKt.Text--4IGK_g(
            if (var167.getActive() > 0) var167.getActive() + "/" + var167.getTotal() else java.lang.String.valueOf(var167.getTotal()),
            null,
            if (var167.getActive() > 0) Saturn.INSTANCE.getAccent-0d7_KjU() else Saturn.INSTANCE.getTextMuted-0d7_KjU(),
            TextUnitKt.getSp(8),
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
            3072,
            0,
            131058
         );
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         `$composerx`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
         ComposerKt.sourceInformationMarkerEnd(`$composerx`);
      }

      `$composerx`.endReplaceGroup();
      ComposerKt.sourceInformationMarkerEnd(`$composerx`);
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

   var var191: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var191 != null) {
      var191.updateScope(HomePageKt::CatalogsCard$lambda$2);
   }
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1095922168, startOffset = 35924, endOffset = 37236)
private fun CosmeticsCard(modifier: Modifier) {
   `$composer` = `$composer`.startRestartGroup(1095922168);
   ComposerKt.sourceInformation(`$composer`, "C(CosmeticsCard)N(modifier)1005@35980L170,1016@36383L25,1011@36206L1028:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(modifier)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 3) != 2, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1095922168, `$dirty`, -1, "dev.octoclient.integration.oneconfig.CosmeticsCard (HomePage.kt:1004)");
      }

      ComposerKt.sourceInformationMarkerStart(`$composer`, 914217890, "CC(remember):HomePage.kt#9igjgp");
      var `$composer$iv`: Any = `$composer`.rememberedValue();
      var var109: Any;
      if (`$composer$iv` != Composer.Companion.getEmpty()) {
         var109 = `$composer$iv`;
      } else {
         var109 = ModuleManager.get().getModules();
         var `measurePolicy$iv`: java.lang.Iterable = var109 as java.lang.Iterable;
         var `$composer$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : measurePolicy$iv) {
            if ((`compositeKeyHash$iv$iv` as Module).getCategory() === ModuleCategory.COSMETICS) {
               `$composer$iv$iv`.add(`compositeKeyHash$iv$iv`);
            }
         }

         `measurePolicy$iv` = `$composer$iv$iv` as java.util.List;
         var `destination$iv$ivx`: java.util.Map = new LinkedHashMap();

         for (Object element$iv$ivx : measurePolicy$iv) {
            var109 = (`element$iv$ivx` as Module).getName();
            var `factory$iv$iv$iv`: Any = StringsKt.substringBefore$default((java.lang.String)var109, ':', null, 2, null);
            var `$this$Layout_u24lambda_u240$iv$iv`: Any = `destination$iv$ivx`.get(`factory$iv$iv$iv`);
            if (`$this$Layout_u24lambda_u240$iv$iv` == null) {
               var var101: Any = new ArrayList();
               `destination$iv$ivx`.put(`factory$iv$iv$iv`, var101);
               var109 = var101;
            } else {
               var109 = `$this$Layout_u24lambda_u240$iv$iv`;
            }

            (var109 as java.util.List).add(`element$iv$ivx`);
         }

         `$composer`.updateRememberedValue(`destination$iv$ivx`);
         var109 = `destination$iv$ivx`;
      }

      var itemCount: java.util.Map = var109 as java.util.Map;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var `modifier$iv`: java.lang.Iterable = itemCount.values();
      var var66: Int = 0;

      for (Object var74 : modifier$iv) {
         var66 += (var74 as java.util.List).size();
      }

      var109 = BorderKt.border-xT4_qwU(
         BackgroundKt.background-bw27NRU$default(
            ClipKt.clip(modifier, Saturn.INSTANCE.getCardShape() as Shape), Saturn.INSTANCE.getCard-0d7_KjU(), null, 2, null
         ),
         Dp.constructor-impl((float)1),
         Saturn.INSTANCE.getRim-0d7_KjU(),
         Saturn.INSTANCE.getCardShape() as Shape
      );
      var var10001: Boolean = false;
      var var10002: Any = null;
      var var10003: Any = null;
      var var10004: Any = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 914230641, "CC(remember):HomePage.kt#9igjgp");
      var `it$ivx`: Any = `$composer`.rememberedValue();
      var var10005: Any;
      if (`it$ivx` === Composer.Companion.getEmpty()) {
         var var58: Function0 = HomePageKt::CosmeticsCard$lambda$2$0;
         var10001 = false;
         var10002 = null;
         var10003 = null;
         var10004 = null;
         `$composer`.updateRememberedValue(var58);
         var10005 = var58;
      } else {
         var10005 = `it$ivx`;
      }

      var var62: Function0 = var10005 as Function0;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      var var65: Modifier = PaddingKt.padding-VpY3zN4(
         ClickableKt.clickable-oSLSa3U$default(
            (Modifier)var109, var10001, (java.lang.String)var10002, (Role)var10003, (MutableInteractionSource)var10004, var62, 15, null
         ),
         Dp.constructor-impl((float)12),
         Dp.constructor-impl((float)9)
      );
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
      );
      var var84: MeasurePolicy = ColumnKt.columnMeasurePolicy(
         Arrangement.INSTANCE.getTop(), Alignment.Companion.getStart(), `$composer`, 14 and 0 shr 3 or 112 and 0 shr 3
      );
      var var88: Int = 112 and 0 shl 3;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
      var var92: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
      var var95: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
      var var97: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var65);
      var var98: Function0 = ComposeUiNode.Companion.getConstructor();
      var `$changed$iv$iv$iv`: Int = 896 and var88 shl 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
      if (`$composer`.getApplier() !is Applier) {
         ComposablesKt.invalidApplier();
      }

      `$composer`.startReusableNode();
      if (`$composer`.getInserting()) {
         `$composer`.createNode(var98);
      } else {
         `$composer`.useNode();
      }

      var var100: Composer = Updater.constructor-impl(`$composer`);
      Updater.set-impl(var100, var84, ComposeUiNode.Companion.getSetMeasurePolicy());
      Updater.set-impl(var100, var95, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
      Updater.set-impl(var100, var92, ComposeUiNode.Companion.getSetCompositeKeyHash());
      Updater.reconcile-impl(var100, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
      Updater.set-impl(var100, var97, ComposeUiNode.Companion.getSetModifier());
      var `$changed$iv`: Int = 14 and `$changed$iv$iv$iv` shr 6;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
      var `$changedx`: Int = 6 or 112 and 0 shr 6;
      var `$this$CosmeticsCard_u24lambda_u243`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
      ComposerKt.sourceInformationMarkerStart(
         `$composer`, -1918064948, "C1019@36483L24,1020@36516L27,1021@36552L167,1027@36728L152,1032@36889L29,1034@36996L85,1033@36927L301:HomePage.kt#n5hsct"
      );
      SaturnLabel("Cosmetics", `$composer`, 6);
      SpacerKt.Spacer(ColumnScope.weight$default(`$this$CosmeticsCard_u24lambda_u243`, Modifier.Companion as Modifier, 1.0F, false, 2, null), `$composer`, 0);
      TextKt.Text--4IGK_g(
         java.lang.String.valueOf(itemCount.size()),
         null,
         Saturn.INSTANCE.getAccent-0d7_KjU(),
         TextUnitKt.getSp(22),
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
      TextKt.Text--4IGK_g(
         var66 + " cosmetics in the catalog",
         null,
         Saturn.INSTANCE.getTextMuted-0d7_KjU(),
         TextUnitKt.getSp(8),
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
      SpacerKt.Spacer(SizeKt.height-3ABfNKs(Modifier.Companion as Modifier, Dp.constructor-impl((float)4)), `$composer`, 6);
      var109 = CollectionsKt.take(itemCount.keySet(), 3);
      var var117: java.lang.CharSequence = " · ";
      var10002 = null;
      var10003 = null;
      var var120: Byte = 0;
      var10005 = null;
      ComposerKt.sourceInformationMarkerStart(`$composer`, 2016352675, "CC(remember):HomePage.kt#9igjgp");
      var `it$ivxx`: Any = `$composer`.rememberedValue();
      var var10006: Any;
      if (`it$ivxx` === Composer.Companion.getEmpty()) {
         var var48: Function1 = HomePageKt::CosmeticsCard$lambda$3$0$0;
         var10002 = null;
         var10003 = null;
         var120 = 0;
         var10005 = null;
         `$composer`.updateRememberedValue(var48);
         var10006 = var48;
      } else {
         var10006 = `it$ivxx`;
      }

      var var104: Function1 = var10006 as Function1;
      ComposerKt.sourceInformationMarkerEnd(`$composer`);
      TextKt.Text--4IGK_g(
         CollectionsKt.joinToString$default(
            (java.lang.Iterable)var109,
            var117,
            (java.lang.CharSequence)var10002,
            (java.lang.CharSequence)var10003,
            var120,
            (java.lang.CharSequence)var10005,
            var104,
            30,
            null
         ),
         null,
         Saturn.INSTANCE.getTextDim-0d7_KjU(),
         TextUnitKt.getSp(8),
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

   var var115: ScopeUpdateScope = `$composer`.endRestartGroup();
   if (var115 != null) {
      var115.updateScope(HomePageKt::CosmeticsCard$lambda$4);
   }
}

private fun currentFps(): Int {
   var counted: Int = FpsCounter.get().getFps();
   if (counted > 0) {
      return counted;
   } else {
      var var1: Int;
      try {
         var1 = Minecraft.getInstance().getFps();
      } catch (java.lang.Throwable var3) {
         var1 = 0;
      }

      return var1;
   }
}

private fun categoryCounts(category: ModuleCategory): Pair<Int, Int> {
   var modules: java.util.List = ModuleManager.get().getByCategory(category);
   if (category != ModuleCategory.COSMETICS) {
      var var12: java.lang.Iterable = modules;
      var var27: Int;
      if (modules is java.util.Collection && (modules as java.util.Collection).isEmpty()) {
         var27 = 0;
      } else {
         var var16: Int = 0;

         for (Object element$iv : $this$count$iv) {
            if ((var20 as Module).isEnabled()) {
               if (++var16 < 0) {
                  CollectionsKt.throwCountOverflow();
               }
            }
         }

         var27 = var16;
      }

      return TuplesKt.to(var27, modules.size());
   } else {
      var kinds: LinkedHashMap = new LinkedHashMap();

      var `$this$count$iv`: java.lang.Iterable;
      for (Object element$ivx : $this$count$iv) {
         var `element$ivxx`: Module = `element$ivx` as Module;
         var var10000: java.lang.String = (`element$ivx` as Module).getName();
         var var9: java.lang.String = StringsKt.substringBefore$default(var10000, ':', null, 2, null);
         var var10: java.util.Map = kinds;
         var var25: java.lang.Boolean = kinds.get(var9) as java.lang.Boolean;
         var10.put(var9, var25 != null && var25 || `element$ivxx`.isEnabled());
      }

      var var13: java.util.Map = kinds;
      var var26: Int;
      if (kinds.isEmpty()) {
         var26 = 0;
      } else {
         var var17: Int = 0;

         for (Entry element$ivx : $this$count$iv.entrySet()) {
            if (`element$ivx`.getValue() as java.lang.Boolean) {
               var17++;
            }
         }

         var26 = var17;
      }

      return TuplesKt.to(var26, kinds.size());
   }
}

private fun tabCounts(tab: MenuTab): Pair<Int, Int> {
   if (tab === MenuTab.SKIN) {
      return categoryCounts(ModuleCategory.COSMETICS);
   } else {
      var modules: java.util.List = MenuTabsKt.modulesOf(tab);
      var `$this$count$iv`: java.lang.Iterable = modules;
      var var10000: Int;
      if (modules is java.util.Collection && (modules as java.util.Collection).isEmpty()) {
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

      return TuplesKt.to(var10000, modules.size());
   }
}

private fun tabGlyph(tab: MenuTab): String {
   return StringsKt.take(tab.getTitle(), 1);
}

private fun openTab(tab: MenuTab) {
   OctoMenuState.openTab(tab);
}

public fun homePage(): OneConfigPage {
   return new HomeOneConfigPage();
}

fun `HomeDashboard$lambda$0`(`$sample$delegate`: MutableIntState): Int {
   return (`$sample$delegate` as IntState).getIntValue();
}

fun `HomeDashboard$lambda$2`(`$query$delegate`: MutableState<java.lang.String>): java.lang.String {
   return (`$query$delegate` as State).getValue() as java.lang.String;
}

fun `HomeDashboard$lambda$3`(`$query$delegate`: MutableState<java.lang.String>, var1: java.lang.String) {
   `$query$delegate`.setValue(var1);
}

fun `HomeDashboard$lambda$5`(`$version$delegate`: MutableIntState): Int {
   return (`$version$delegate` as IntState).getIntValue();
}

fun `HomeDashboard$lambda$6`(`$version$delegate`: MutableIntState, var1: Int) {
   `$version$delegate`.setIntValue(var1);
}

fun `TabListRow_FJfuzF0$lambda$1`(`$hovered$delegate`: State<java.lang.Boolean>): Boolean {
   return `$hovered$delegate`.getValue() as java.lang.Boolean;
}

fun `catalogRows$row`(title: java.lang.String, rows: MutableList<Module>): CatalogRowInfo {
   var var10001: Int = rows.size();
   var `$this$count$iv`: java.lang.Iterable = rows;
   var var10000: Int;
   if (rows is java.util.Collection && (rows as java.util.Collection).isEmpty()) {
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

   return new CatalogRowInfo(
      title,
      var10001,
      var10000,
      CollectionsKt.joinToString$default(CollectionsKt.take(rows, 3), ", ", null, null, 0, null, HomePageKt::catalogRows$row$lambda$2, 30, null)
   );
}

fun `HomeDashboard$lambda$9$0$0`(`$query$delegate`: MutableState, it: java.lang.String): Unit {
   HomeDashboard$lambda$3(`$query$delegate`, it);
   return Unit.INSTANCE;
}

fun `HomeDashboard$lambda$9$1$0$0`(`$version$delegate`: MutableIntState): Unit {
   HomeDashboard$lambda$6(`$version$delegate`, HomeDashboard$lambda$5(`$version$delegate`) + 1);
   return Unit.INSTANCE;
}

fun `HomeDashboard$lambda$9$1$1$0`(`$version$delegate`: MutableIntState): Unit {
   HomeDashboard$lambda$6(`$version$delegate`, HomeDashboard$lambda$5(`$version$delegate`) + 1);
   return Unit.INSTANCE;
}

fun `HomeDashboard$lambda$10`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   HomeDashboard(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `HomeHeader$lambda$1`(`$query`: java.lang.String, `$onQueryChange`: Function1, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   HomeHeader(`$query`, `$onQueryChange`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ProfileChip$lambda$1`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ProfileChip(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `Avatar_8Feqmps$lambda$1`(`$size`: Float, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   Avatar-8Feqmps(`$size`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ProfileHero$lambda$1`(`$active`: Int, `$total`: Int, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ProfileHero(`$active`, `$total`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `StatChip$lambda$1`(`$symbol`: java.lang.String, `$text`: java.lang.String, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   StatChip(`$symbol`, `$text`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `FpsGraph$lambda$1$0$0`(`$samples`: IntArray, `$this$Canvas`: DrawScope): Unit {
   if (`$samples`.length == 0) {
      return Unit.INSTANCE;
   } else {
      var var10000: Int = ArraysKt.maxOrNull(`$samples`);
      var max: Float = (float)RangesKt.coerceAtLeast((int)(var10000 ?: 1), 30);
      var stepX: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32))
         / (float)RangesKt.coerceAtLeast(`$samples`.length - 1, 1);
      var var24: Path = Path_nonAndroidKt.Path();
      var `$this$FpsGraph_u24lambda_u241_u240_u240_u241`: Int = 0;

      for (int item$iv : $samples) {
         var `value$iv$iv`: Int = `$this$FpsGraph_u24lambda_u241_u240_u240_u241`++;
         var `$i$f$unpackFloat2`: Float = stepX * (float)`value$iv$iv`;
         var y: Float = java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L))
            - (float)var33 / max * (java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) - 4.0F)
            - 2.0F;
         if (`value$iv$iv` == 0) {
            var24.moveTo(`$i$f$unpackFloat2`, y);
         } else {
            var24.lineTo(`$i$f$unpackFloat2`, y);
         }
      }

      DrawScope.drawPath-LG529CI$default(`$this$Canvas`, var24, GraphLine, 0.0F, (new Stroke(1.6F, 0.0F, 0, 0, null, 30, null)) as DrawStyle, null, 0, 52, null);
      var var26: Path = Path_nonAndroidKt.Path();
      Path.addPath-Uv8p0NA$default(var26, var24, 0L, 2, null);
      var26.lineTo(
         java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)),
         java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L))
      );
      var26.lineTo(0.0F, java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)));
      var26.close();
      DrawScope.drawPath-GBMwjPU$default(
         `$this$Canvas`,
         var26,
         Companion.verticalGradient-8A-3gB4$default(
            Brush.Companion,
            CollectionsKt.listOf(
               new Color[]{
                  Color.box-impl(Color.copy-wmQWz5c$default(GraphLine, 0.35F, 0.0F, 0.0F, 0.0F, 14, null)),
                  Color.box-impl(Color.Companion.getTransparent-0d7_KjU())
               }
            ),
            0.0F,
            0.0F,
            0,
            14,
            null
         ),
         0.0F,
         null,
         null,
         0,
         60,
         null
      );
      return Unit.INSTANCE;
   }
}

fun `FpsGraph$lambda$2`(`$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   FpsGraph(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ModulesCard$lambda$0$1$0$0`(`$onChanged`: Function0): Unit {
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `ModulesCard$lambda$1`(
   `$modifier`: Modifier,
   `$query`: java.lang.String,
   `$active`: Int,
   `$total`: Int,
   `$version`: Int,
   `$onChanged`: Function0,
   `$$changed`: Int,
   `$composer`: Composer,
   `$force`: Int
): Unit {
   ModulesCard(`$modifier`, `$query`, `$active`, `$total`, `$version`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ActiveDonut$lambda$0$0$0`(`$fraction`: Float, `$this$Canvas`: DrawScope): Unit {
   var stroke: Float = Size.getMinDimension-impl(`$this$Canvas`.getSize-NH-jbRc()) * 0.1F;
   var inset: Float = stroke / 2.0F;
   DrawScope.drawArc-yD3GUKo$default(
      `$this$Canvas`,
      DonutTrack,
      0.0F,
      360.0F,
      false,
      Offset.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(stroke / 2.0F) shl 32 or (long)java.lang.Float.floatToRawIntBits(stroke / 2.0F) and 4294967295L
      ),
      Size.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) - stroke) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) - stroke
         ) and 4294967295L
      ),
      0.0F,
      (new Stroke(stroke, 0.0F, 0, 0, null, 30, null)) as DrawStyle,
      null,
      0,
      832,
      null
   );
   DrawScope.drawArc-yD3GUKo$default(
      `$this$Canvas`,
      DonutActive,
      -90.0F,
      360.0F * `$fraction`,
      false,
      Offset.constructor-impl((long)java.lang.Float.floatToRawIntBits(inset) shl 32 or (long)java.lang.Float.floatToRawIntBits(inset) and 4294967295L),
      Size.constructor-impl(
         (long)java.lang.Float.floatToRawIntBits(java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() shr 32)) - stroke) shl 32 or (long)java.lang.Float.floatToRawIntBits(
            java.lang.Float.intBitsToFloat((int)(`$this$Canvas`.getSize-NH-jbRc() and 4294967295L)) - stroke
         ) and 4294967295L
      ),
      0.0F,
      (new Stroke(stroke, 0.0F, 0, 0, null, 30, null)) as DrawStyle,
      null,
      0,
      832,
      null
   );
   return Unit.INSTANCE;
}

fun `ActiveDonut$lambda$1`(`$active`: Int, `$total`: Int, `$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ActiveDonut(`$active`, `$total`, `$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

@Composable
@ComposableTarget(applier = "androidx.compose.ui.UiComposable")
@FunctionKeyMeta(key = 1550582506, startOffset = 19731, endOffset = 20369)
fun `TabList$lambda$0`(`$version`: Int, `$this$BoxWithConstraints`: BoxWithConstraintsScope, `$composer`: Composer, `$changed`: Int): Unit {
   ComposerKt.sourceInformation(`$composer`, "C:HomePage.kt#n5hsct");
   var `$dirty`: Int = `$changed`;
   if ((`$changed` and 6) == 0) {
      `$dirty` = `$changed` or (if (`$composer`.changed(`$this$BoxWithConstraints`)) 4 else 2);
   }

   if (`$composer`.shouldExecute((`$dirty` and 19) != 18, `$dirty` and 1)) {
      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventStart(1550582506, `$dirty`, -1, "dev.octoclient.integration.oneconfig.TabList.<anonymous> (HomePage.kt:552)");
      }

      if (Dp.compareTo-0680j_4(`$this$BoxWithConstraints`.getMaxHeight-D9Ej5fM(), Dp.constructor-impl((float)340)) < 0) {
         `$composer`.startReplaceGroup(1030211788);
         ComposerKt.sourceInformation(`$composer`, "555@19929L21,554@19867L220");
         var var35: Modifier = ScrollKt.verticalScroll$default(
            SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null),
            ScrollKt.rememberScrollState(0, `$composer`, 0, 1),
            false,
            null,
            false,
            14,
            null
         );
         var var38: androidx.compose.foundation.layout.Arrangement.Vertical = Arrangement.INSTANCE.spacedBy-0680j_4(Dp.constructor-impl((float)4)) as androidx.compose.foundation.layout.Arrangement.Vertical;
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
         );
         var `measurePolicy$iv`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
            var38, Alignment.Companion.getStart(), `$composer`, 14 and 48 shr 3 or 112 and 48 shr 3
         );
         var `$changed$iv$iv`: Int = 112 and 48 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var `compositeKeyHash$iv$iv`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var `localMap$iv$iv`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var `materialized$iv$iv`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var35);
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
         var `$this$TabList_u24lambda_u240_u241`: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1799769039, "C558@20050L23:HomePage.kt#n5hsct");
         TabRows-ziNgDLE(`$version`, Dp.constructor-impl((float)38), `$composer`, 48);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
      } else {
         `$composer`.startReplaceGroup(1030544852);
         ComposerKt.sourceInformation(`$composer`, "562@20220L133");
         var var36: Modifier = SizeKt.fillMaxSize$default(Modifier.Companion as Modifier, 0.0F, 1, null);
         var var39: androidx.compose.foundation.layout.Arrangement.Vertical = Arrangement.INSTANCE.getSpaceEvenly() as androidx.compose.foundation.layout.Arrangement.Vertical;
         ComposerKt.sourceInformationMarkerStart(
            `$composer`, 1341605231, "CC(Column)N(modifier,verticalArrangement,horizontalAlignment,content)87@4450L61,88@4516L134:Column.kt#2w3rfo"
         );
         var `measurePolicy$ivx`: MeasurePolicy = ColumnKt.columnMeasurePolicy(
            var39, Alignment.Companion.getStart(), `$composer`, 14 and 54 shr 3 or 112 and 54 shr 3
         );
         var var45: Int = 112 and 54 shl 3;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -1159599143, "CC(Layout)N(content,modifier,measurePolicy)81@3362L27,84@3528L415:Layout.kt#80mrfh");
         var `compositeKeyHash$iv$ivx`: Int = java.lang.Long.hashCode(ComposablesKt.getCurrentCompositeKeyHashCode(`$composer`, 0));
         var `localMap$iv$ivx`: CompositionLocalMap = `$composer`.getCurrentCompositionLocalMap();
         var `materialized$iv$ivx`: Modifier = ComposedModifierKt.materializeModifier(`$composer`, var36);
         var var50: Function0 = ComposeUiNode.Companion.getConstructor();
         var var51: Int = 896 and var45 shl 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -553112988, "CC(ReusableComposeNode)N(factory,update,content)410@16216L9:Composables.kt#9igjgp");
         if (`$composer`.getApplier() !is Applier) {
            ComposablesKt.invalidApplier();
         }

         `$composer`.startReusableNode();
         if (`$composer`.getInserting()) {
            `$composer`.createNode(var50);
         } else {
            `$composer`.useNode();
         }

         var var53: Composer = Updater.constructor-impl(`$composer`);
         Updater.set-impl(var53, `measurePolicy$ivx`, ComposeUiNode.Companion.getSetMeasurePolicy());
         Updater.set-impl(var53, `localMap$iv$ivx`, ComposeUiNode.Companion.getSetResolvedCompositionLocals());
         Updater.set-impl(var53, `compositeKeyHash$iv$ivx`, ComposeUiNode.Companion.getSetCompositeKeyHash());
         Updater.reconcile-impl(var53, ComposeUiNode.Companion.getApplyOnDeactivatedNodeAssertion());
         Updater.set-impl(var53, `materialized$iv$ivx`, ComposeUiNode.Companion.getSetModifier());
         var var55: Int = 14 and var51 shr 6;
         ComposerKt.sourceInformationMarkerStart(`$composer`, 2093002350, "C89@4564L9:Column.kt#2w3rfo");
         var var57: Int = 6 or 112 and 54 shr 6;
         var var58: ColumnScope = ColumnScopeInstance.INSTANCE as ColumnScope;
         ComposerKt.sourceInformationMarkerStart(`$composer`, -258004600, "C563@20316L23:HomePage.kt#n5hsct");
         TabRows-ziNgDLE(`$version`, Dp.constructor-impl((float)38), `$composer`, 48);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endNode();
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         ComposerKt.sourceInformationMarkerEnd(`$composer`);
         `$composer`.endReplaceGroup();
      }

      if (ComposerKt.isTraceInProgress()) {
         ComposerKt.traceEventEnd();
      }
   } else {
      `$composer`.skipToGroupEnd();
   }

   return Unit.INSTANCE;
}

fun `TabList$lambda$1`(`$modifier`: Modifier, `$version`: Int, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   TabList(`$modifier`, `$version`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `TabRows_ziNgDLE$lambda$1$1$0`(`$tab`: MenuTab): Unit {
   openTab(`$tab`);
   return Unit.INSTANCE;
}

fun `TabRows_ziNgDLE$lambda$3$0`(): Unit {
   OctoMenuState.INSTANCE.setPage(MenuPage.Secret.INSTANCE);
   return Unit.INSTANCE;
}

fun `TabRows_ziNgDLE$lambda$4`(`$version`: Int, `$rowHeight`: Float, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   TabRows-ziNgDLE(`$version`, `$rowHeight`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `TabListRow_FJfuzF0$lambda$2$0`(`$onClick`: Function0): Unit {
   `$onClick`.invoke();
   return Unit.INSTANCE;
}

fun `TabListRow_FJfuzF0$lambda$4`(
   `$title`: java.lang.String,
   `$glyph`: java.lang.String,
   `$running`: Int,
   `$total`: Int,
   `$height`: Float,
   `$onClick`: Function0,
   `$$changed`: Int,
   `$composer`: Composer,
   `$force`: Int
): Unit {
   TabListRow-FJfuzF0(`$title`, `$glyph`, `$running`, `$total`, `$height`, `$onClick`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SearchResults$lambda$2`(
   `$query`: java.lang.String, `$modifier`: Modifier, `$version`: Int, `$onChanged`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   SearchResults(`$query`, `$modifier`, `$version`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SearchResults$lambda$3$0$0$0`(`$module`: Module, `$onChanged`: Function0): Unit {
   `$module`.toggle();
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `SearchResults$lambda$3$0$1$0$0`(`$module`: Module): Unit {
   OctoOneConfigUi.openModuleSettings(`$module`.getName());
   return Unit.INSTANCE;
}

fun `SearchResults$lambda$4`(
   `$query`: java.lang.String, `$modifier`: Modifier, `$version`: Int, `$onChanged`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   SearchResults(`$query`, `$modifier`, `$version`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ActiveCard$lambda$1$2$0$0$0`(`$module`: Module, `$onChanged`: Function0): Unit {
   `$module`.toggle();
   `$onChanged`.invoke();
   return Unit.INSTANCE;
}

fun `ActiveCard$lambda$2`(
   `$modifier`: Modifier, `$modules`: java.util.List, `$version`: Int, `$onChanged`: Function0, `$$changed`: Int, `$composer`: Composer, `$force`: Int
): Unit {
   ActiveCard(`$modifier`, `$modules`, `$version`, `$onChanged`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `ConfigProfileCard$lambda$0$0`(): Unit {
   OctoOneConfigUi.openModConfig();
   return Unit.INSTANCE;
}

fun `ConfigProfileCard$lambda$2`(`$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   ConfigProfileCard(`$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `FriendsCard$lambda$1`(`$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   FriendsCard(`$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `FriendDot$lambda$0`(`$color`: Long, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   FriendDot(`$color`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `HudCard$lambda$1$0`(): Unit {
   OctoClient.openOneConfigHudEditor();
   return Unit.INSTANCE;
}

fun `HudCard$lambda$3`(`$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   HudCard(`$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SaturnLabel$lambda$0`(`$text`: java.lang.String, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SaturnLabel(`$text`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `SaturnSwitch$lambda$1`(`$enabled`: Boolean, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   SaturnSwitch(`$enabled`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CatalogsCard$lambda$2`(`$modifier`: Modifier, `$version`: Int, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   CatalogsCard(`$modifier`, `$version`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `CosmeticsCard$lambda$2$0`(): Unit {
   openTab(MenuTab.SKIN);
   return Unit.INSTANCE;
}

fun `CosmeticsCard$lambda$3$0$0`(name: java.lang.String): java.lang.CharSequence {
   var var10000: Locale = Locale.ROOT;
   var var2: java.lang.String = name.toLowerCase(var10000);
   return StringsKt.replace$default(var2, '_', ' ', false, 4, null);
}

fun `CosmeticsCard$lambda$4`(`$modifier`: Modifier, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
   CosmeticsCard(`$modifier`, `$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
   return Unit.INSTANCE;
}

fun `catalogRows$row$lambda$2`(it: Module): java.lang.CharSequence {
   var var10000: java.lang.String = it.getName();
   return var10000;
}

@JvmSynthetic
fun `access$currentFps`(): Int {
   return currentFps();
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[ModuleCategory.values().length];

      try {
         var0[ModuleCategory.HUD.ordinal()] = 1;
      } catch (NoSuchFieldError var7) {
      }

      try {
         var0[ModuleCategory.RENDER.ordinal()] = 2;
      } catch (NoSuchFieldError var6) {
      }

      try {
         var0[ModuleCategory.UTILITY.ordinal()] = 3;
      } catch (NoSuchFieldError var5) {
      }

      try {
         var0[ModuleCategory.COSMETICS.ordinal()] = 4;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[ModuleCategory.SETTINGS.ordinal()] = 5;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[ModuleCategory.SECRET.ordinal()] = 6;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$0 = var0;
   }
}
