package dev.octoclient.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ComposableTarget
import androidx.compose.runtime.Composer
import androidx.compose.runtime.ComposerKt
import androidx.compose.runtime.RecomposeScopeImplKt
import androidx.compose.runtime.ScopeUpdateScope
import androidx.compose.runtime.internal.FunctionKeyMeta
import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.config.ConfigManager
import dev.octoclient.integration.oneconfig.ModuleCardHits
import dev.octoclient.module.setting.KeybindSetting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeScreen

@StabilityInferred(parameters = 0)
class OctoMenuScreen @JvmOverloads  public constructor(previous: Screen?) : OneConfigComposeScreen {
   @JvmField
   @JvmStatic
   public int $stable = OneConfigComposeScreen.$stable;

   public open val blurBackground: Boolean
      public open get() {
         return !OctoMenuKt.access$getNO_MENU_BLUR$p();
      }

   public open val panoramaBackground: Boolean
      public open get() {
         return false;
      }

   public open val dimBackground: Boolean
      public open get() {
         return true;
      }

   public open val pausesGame: Boolean
      public open get() {
         return false;
      }

   public open val closeOnEscape: Boolean
      public open get() {
         return true;
      }


   init {
      var var10001: MutableComponent = Component.literal("OctoClient");
      super(var10001, previous, OneConfigComposeScreen.RenderMode.OnDemand);
   }

   protected override fun onSceneRebuilding() {
      if (OctoMenuKt.access$getANIM_DEBUG$p()) {
         System.out.println("[OctoClient] scene rebuilding @" + System.nanoTime() / (long)1000000);
      }

      super.onSceneRebuilding();
   }

   public override fun onClosed() {
      OctoMenuState.resetFades();
      super.onClosed();
   }

   public override fun keyPressed(event: KeyEvent): Boolean {
      var capture: KeybindSetting = OctoMenuState.INSTANCE.getCapturingKey();
      if (capture != null) {
         if (event.key() == 256) {
            OctoMenuState.cancelKeyCapture();
         } else {
            capture.setValue(Integer.valueOf(event.key()));
            OctoMenuState.cancelKeyCapture();
            ConfigManager.save();
         }

         return true;
      } else if (event.key() == 256 && OctoMenuState.INSTANCE.getSettingsModule() != null) {
         OctoMenuState.closeModuleSettings();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   @Composable
   @ComposableTarget(applier = "androidx.compose.ui.UiComposable")
   @FunctionKeyMeta(key = -1825678193, startOffset = 14398, endOffset = 14438)
   public override fun Content() {
      `$composer` = `$composer`.startRestartGroup(-1825678193);
      ComposerKt.sourceInformation(`$composer`, "C(Content)401@14422L10:OctoMenu.kt#jdtf6i");
      if (`$composer`.shouldExecute((`$changed` and 1) != 0, `$changed` and 1)) {
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventStart(-1825678193, `$changed`, -1, "dev.octoclient.menu.OctoMenuScreen.Content (OctoMenu.kt:400)");
         }

         OctoMenuKt.OctoMenu(`$composer`, 0);
         if (ComposerKt.isTraceInProgress()) {
            ComposerKt.traceEventEnd();
         }
      } else {
         `$composer`.skipToGroupEnd();
      }

      var var10000: ScopeUpdateScope = `$composer`.endRestartGroup();
      if (var10000 != null) {
         var10000.updateScope(OctoMenuScreen::Content$lambda$0);
      }
   }

   public override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
      var scale: Float = (float)Minecraft.getInstance().getWindow().getGuiScale();
      return event.button() == 1 && ModuleCardHits.rightClick((float)event.x() * scale, (float)event.y() * scale) || super.mouseClicked(event, doubleClick);
   }

   @JvmOverloads
   fun OctoMenuScreen() {
      this(null, 1, null);
   }

   @JvmStatic
   fun `Content$lambda$0`(`$tmp0_rcvr`: OctoMenuScreen, `$$changed`: Int, `$composer`: Composer, `$force`: Int): Unit {
      `$tmp0_rcvr`.Content(`$composer`, RecomposeScopeImplKt.updateChangedFlags(`$$changed` or 1));
      return Unit.INSTANCE;
   }
}
