package dev.octoclient.mixin;

import androidx.compose.foundation.shape.RoundedCornerShape;
import androidx.compose.foundation.shape.RoundedCornerShapeKt;
import androidx.compose.foundation.lazy.grid.LazyGridState;
import androidx.compose.runtime.Composer;
import dev.octoclient.integration.oneconfig.MenuAccent;
import dev.octoclient.menu.MenuStatePersistence;
import dev.octoclient.menu.OctoMenuKt;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.settings.ClientSettings;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OctoMenuKt.class)
public abstract class OctoMenuSettingsMixin {
   @Shadow
   @Final
   @Mutable
   private static long PanelBg;

   @Shadow
   @Final
   @Mutable
   private static long CardBg;

   @Shadow
   @Final
   @Mutable
   private static long CardHover;

   @Shadow
   @Final
   @Mutable
   private static int OPEN_MS;

   @Shadow
   @Final
   @Mutable
   private static int PAGE_MS;

   @Shadow
   @Final
   @Mutable
   private static RoundedCornerShape PANEL_RADIUS;

   @Shadow
   @Final
   @Mutable
   private static float PANEL_GAP;

   @Shadow
   @Final
   @Mutable
   private static float PANEL_MAX_W;

   @Shadow
   @Final
   @Mutable
   private static float PANEL_MAX_H;

   private static long baseCardBg;
   private static long baseCardHover;
   private static int baseOpenMs;
   private static int basePageMs;
   private static float basePanelMaxW;
   private static float basePanelMaxH;

   @Inject(method = {"<clinit>"}, at = {@At("RETURN")})
   private static void octoclient$captureDefaults(CallbackInfo ci) {
      baseCardBg = CardBg;
      baseCardHover = CardHover;
      baseOpenMs = OPEN_MS;
      basePageMs = PAGE_MS;
      basePanelMaxW = PANEL_MAX_W;
      basePanelMaxH = PANEL_MAX_H;
   }

   @Inject(method = {"OctoMenu(Landroidx/compose/runtime/Composer;I)V"}, at = {@At("HEAD")})
   private static void octoclient$applySettings(Composer composer, int changed, CallbackInfo ci) {
      ClientSettings.observeUiSettings();
      float animationSpeed = Math.max(0.3F, ClientSettings.animationSpeed());
      OPEN_MS = Math.max(1, Math.round(baseOpenMs / animationSpeed));
      PAGE_MS = Math.max(1, Math.round(basePageMs / animationSpeed));
      PANEL_RADIUS = RoundedCornerShapeKt.RoundedCornerShape(ClientSettings.clientRadius());
      PANEL_GAP = ClientSettings.menuSidebarGap();
      float menuScale = ClientSettings.rshiftMenuSize() * ClientSettings.dashboardScale();
      PANEL_MAX_W = basePanelMaxW * menuScale;
      PANEL_MAX_H = basePanelMaxH * menuScale;

      PanelBg = packDashboardBackground();
      if (ClientSettings.liquidGlassEnabled()) {
         CardBg = baseCardBg;
         CardHover = baseCardHover;
      } else {
         CardBg = MenuAccent.pack(0xFF1C1D22);
         CardHover = MenuAccent.pack(0xFF282A31);
      }
   }

   @ModifyArg(
      method = {"SaturnModCard"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/BorderKt;*(Landroidx/compose/ui/Modifier;FJLandroidx/compose/ui/graphics/Shape;)Landroidx/compose/ui/Modifier;"
      ),
      index = 2,
      require = 1
   )
   private static long octoclient$removeModuleBorder(long color) {
      return 0L;
   }

   @ModifyArgs(
      method = {"SaturnModCard"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/layout/SizeKt;fillMaxWidth$default(Landroidx/compose/ui/Modifier;FILjava/lang/Object;)Landroidx/compose/ui/Modifier;"
      ),
      require = 1
   )
   private static void octoclient$cardWidth(Args args) {
      float scale = Math.max(0.6F, Math.min(1.0F, ClientSettings.cardWidthScale()));
      args.set(1, scale);
      args.set(2, 0);
   }

   @ModifyArg(
      method = {"ModsPage"},
      at = @At(
         value = "INVOKE",
         target = "Landroidx/compose/foundation/lazy/grid/LazyGridDslKt;LazyVerticalGrid(Landroidx/compose/foundation/lazy/grid/GridCells;Landroidx/compose/ui/Modifier;Landroidx/compose/foundation/lazy/grid/LazyGridState;Landroidx/compose/foundation/layout/PaddingValues;ZLandroidx/compose/foundation/layout/Arrangement$Vertical;Landroidx/compose/foundation/layout/Arrangement$Horizontal;Landroidx/compose/foundation/gestures/FlingBehavior;ZLandroidx/compose/foundation/OverscrollEffect;Landroidx/compose/foundation/lazy/layout/LazyLayoutCacheWindow;Lkotlin/jvm/functions/Function1;Landroidx/compose/runtime/Composer;III)V"
      ),
      index = 2,
      require = 1
   )
   private static LazyGridState octoclient$rememberGridState(LazyGridState original) {
      return MenuStatePersistence.gridState(original);
   }

   @Redirect(
      method = {"ModsPage"},
      at = @At(
         value = "INVOKE",
         target = "Ldev/octoclient/menu/OctoMenuState;getSettingsModule()Ljava/lang/String;"
      ),
      require = 1
   )
   private static String octoclient$keepGridForAccordion(OctoMenuState state) {
      return ClientSettings.popupSettingsEnabled() ? state.getSettingsModule() : null;
   }

   private static long packDashboardBackground() {
      if (!ClientSettings.dashboardBackgroundEnabled()) {
         return MenuAccent.pack(0);
      }

      int alpha = switch (ClientSettings.dashboardStyle()) {
         case "Clear" -> 0;
         case "Dark Frosted Glass" -> 0xD4;
         case "Solid" -> 0xFF;
         default -> 0x30;
      };
      return MenuAccent.pack(alpha << 24 | ClientSettings.dashboardColorRgb());
   }
}
