package dev.octoclient.mixin;

import androidx.compose.foundation.layout.Arrangement;
import androidx.compose.foundation.layout.ColumnKt;
import androidx.compose.foundation.layout.ColumnScope;
import androidx.compose.foundation.layout.ColumnScopeInstance;
import androidx.compose.foundation.layout.RowKt;
import androidx.compose.foundation.layout.RowScope;
import androidx.compose.foundation.layout.RowScopeInstance;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.foundation.layout.SpacerKt;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.Alignment;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.GraphicsLayerModifierKt;
import androidx.compose.ui.graphics.GraphicsLayerScope;
import androidx.compose.ui.layout.MeasurePolicy;
import dev.octoclient.module.settings.ClientSettings;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import kotlin.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "dev.octoclient.menu.OctoMenuKt")
public abstract class OctoMenuLayoutMixin {
   private static final MethodHandle WIDTH = sizeMethod("width-3ABfNKs");
   private static final MethodHandle HEIGHT = sizeMethod("height-3ABfNKs");

   private static MethodHandle sizeMethod(String name) {
      try {
         return MethodHandles.lookup().findStatic(
            SizeKt.class,
            name,
            MethodType.methodType(Modifier.class, Modifier.class, float.class)
         );
      } catch (NoSuchMethodException | IllegalAccessException exception) {
         throw new ExceptionInInitializerError(exception);
      }
   }

   private static boolean horizontalSidebar() {
      String position = ClientSettings.menuSidebarPosition();
      return "Top".equals(position) || "Bottom".equals(position);
   }

   private static Modifier sizeDp(Modifier modifier, float value, boolean height) throws Throwable {
      return (Modifier)(height ? HEIGHT : WIDTH).invokeExact(modifier, value);
   }

   private static Modifier counterTransform(Modifier modifier) {
      boolean flipX = "Right".equals(ClientSettings.menuSidebarPosition());
      boolean flipY = "Bottom".equals(ClientSettings.menuSidebarPosition());
      if (!flipX && !flipY) {
         return modifier;
      }

      return GraphicsLayerModifierKt.graphicsLayer(modifier, scope -> {
         scope.setScaleX(flipX ? -1.0F : 1.0F);
         scope.setScaleY(flipY ? -1.0F : 1.0F);
         return Unit.INSTANCE;
      });
   }

   @Redirect(
      method = {"OctoMenu$lambda$6"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/RowKt;rowMeasurePolicy(Landroidx/compose/foundation/layout/Arrangement$Horizontal;Landroidx/compose/ui/Alignment$Vertical;Landroidx/compose/runtime/Composer;I)Landroidx/compose/ui/layout/MeasurePolicy;"
      ),
      require = 1
   )
   private static MeasurePolicy octoclient$rootLayout(
      Arrangement.Horizontal arrangement,
      Alignment.Vertical alignment,
      Composer composer,
      int changed
   ) {
      if (horizontalSidebar()) {
         return ColumnKt.columnMeasurePolicy(
            Arrangement.INSTANCE.getTop(),
            Alignment.Companion.getCenterHorizontally(),
            composer,
            changed
         );
      }

      return RowKt.rowMeasurePolicy(arrangement, alignment, composer, changed);
   }

   @Redirect(
      method = {"OctoMenu$lambda$6"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/RowScope;weight$default(Landroidx/compose/foundation/layout/RowScope;Landroidx/compose/ui/Modifier;FZILjava/lang/Object;)Landroidx/compose/ui/Modifier;"
      ),
      require = 1
   )
   private static Modifier octoclient$rootWeight(
      RowScope scope,
      Modifier modifier,
      float weight,
      boolean fill,
      int mask,
      Object marker
   ) {
      if (horizontalSidebar()) {
         return ColumnScopeInstance.INSTANCE.weight(modifier, weight, fill);
      }

      return scope.weight(modifier, weight, fill);
   }

   @Redirect(
      method = {"OctoMenu$lambda$6"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SizeKt;fillMaxHeight$default(Landroidx/compose/ui/Modifier;FILjava/lang/Object;)Landroidx/compose/ui/Modifier;"
      ),
      require = 1
   )
   private static Modifier octoclient$panelFill(
      Modifier modifier,
      float fraction,
      int mask,
      Object marker
   ) {
      if (!horizontalSidebar()) {
         return counterTransform(SizeKt.fillMaxHeight(modifier, fraction == 0.0F ? 1.0F : fraction));
      }

      return counterTransform(SizeKt.fillMaxWidth(modifier, fraction == 0.0F ? 1.0F : fraction));
   }

   @Redirect(
      method = {"OctoMenu$lambda$6"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V"
      ),
      require = 1
   )
   private static void octoclient$sidebarGap(Modifier modifier, Composer composer, int changed) throws Throwable {
      Modifier gap = sizeDp(
         Modifier.Companion,
         ClientSettings.menuSidebarGap(),
         horizontalSidebar()
      );
      SpacerKt.Spacer(gap, composer, changed);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SizeKt;*(Landroidx/compose/ui/Modifier;F)Landroidx/compose/ui/Modifier;",
         ordinal = 0
      ),
      require = 1
   )
   private static Modifier octoclient$railSize(Modifier modifier, float width) throws Throwable {
      return sizeDp(modifier, horizontalSidebar() ? 56.0F : width, horizontalSidebar());
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SizeKt;fillMaxHeight$default(Landroidx/compose/ui/Modifier;FILjava/lang/Object;)Landroidx/compose/ui/Modifier;"
      ),
      require = 1
   )
   private static Modifier octoclient$railFill(
      Modifier modifier,
      float fraction,
      int mask,
      Object marker
   ) {
      if (!horizontalSidebar()) {
         return counterTransform(SizeKt.fillMaxHeight(modifier, fraction == 0.0F ? 1.0F : fraction));
      }

      return counterTransform(SizeKt.fillMaxWidth(modifier, fraction == 0.0F ? 1.0F : fraction));
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/ColumnKt;columnMeasurePolicy(Landroidx/compose/foundation/layout/Arrangement$Vertical;Landroidx/compose/ui/Alignment$Horizontal;Landroidx/compose/runtime/Composer;I)Landroidx/compose/ui/layout/MeasurePolicy;"
      ),
      require = 1
   )
   private static MeasurePolicy octoclient$railLayout(
      Arrangement.Vertical arrangement,
      Alignment.Horizontal alignment,
      Composer composer,
      int changed
   ) {
      if (horizontalSidebar()) {
         return RowKt.rowMeasurePolicy(
            Arrangement.INSTANCE.getStart(),
            Alignment.Companion.getCenterVertically(),
            composer,
            changed
         );
      }

      return ColumnKt.columnMeasurePolicy(arrangement, alignment, composer, changed);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/ColumnScope;weight$default(Landroidx/compose/foundation/layout/ColumnScope;Landroidx/compose/ui/Modifier;FZILjava/lang/Object;)Landroidx/compose/ui/Modifier;"
      ),
      require = 1
   )
   private static Modifier octoclient$railWeight(
      ColumnScope scope,
      Modifier modifier,
      float weight,
      boolean fill,
      int mask,
      Object marker
   ) {
      if (horizontalSidebar()) {
         return RowScopeInstance.INSTANCE.weight(modifier, weight, fill);
      }

      return scope.weight(modifier, weight, fill);
   }

   private static void horizontalSpacer(Modifier original, Composer composer, int changed, float dp) throws Throwable {
      if (horizontalSidebar()) {
         SpacerKt.Spacer(sizeDp(Modifier.Companion, dp, false), composer, changed);
      } else {
         SpacerKt.Spacer(original, composer, changed);
      }
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 0
      ),
      require = 1
   )
   private static void octoclient$railSpacer14(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 14.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 1
      ),
      require = 1
   )
   private static void octoclient$railSpacer8a(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 8.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 2
      ),
      require = 1
   )
   private static void octoclient$railSpacer8b(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 8.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 3
      ),
      require = 1
   )
   private static void octoclient$railSpacer8c(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 8.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 4
      ),
      require = 1
   )
   private static void octoclient$railSpacer8d(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 8.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 5
      ),
      require = 1
   )
   private static void octoclient$railSpacer8e(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 8.0F);
   }

   @Redirect(
      method = {"OctoRail"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SpacerKt;Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V",
         ordinal = 7
      ),
      require = 1
   )
   private static void octoclient$railSpacer12(Modifier modifier, Composer composer, int changed) throws Throwable {
      horizontalSpacer(modifier, composer, changed, 12.0F);
   }

   @Redirect(
      method = {"OctoMenu$lambda$4$0"},
      at = @At(value = "INVOKE", target = "Landroidx/compose/ui/graphics/GraphicsLayerScope;setScaleX(F)V"),
      require = 1
   )
   private static void octoclient$flipRootX(GraphicsLayerScope scope, float scale) {
      scope.setScaleX("Right".equals(ClientSettings.menuSidebarPosition()) ? -scale : scale);
   }

   @Redirect(
      method = {"OctoMenu$lambda$4$0"},
      at = @At(value = "INVOKE", target = "Landroidx/compose/ui/graphics/GraphicsLayerScope;setScaleY(F)V"),
      require = 1
   )
   private static void octoclient$flipRootY(GraphicsLayerScope scope, float scale) {
      scope.setScaleY("Bottom".equals(ClientSettings.menuSidebarPosition()) ? -scale : scale);
   }
}
