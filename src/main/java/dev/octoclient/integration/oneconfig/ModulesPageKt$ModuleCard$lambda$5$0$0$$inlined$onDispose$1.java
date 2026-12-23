package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.DisposableEffectResult
import dev.octoclient.module.Module
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nEffects.kt\nKotlin\n*S Kotlin\n*F\n+ 1 Effects.kt\nandroidx/compose/runtime/DisposableEffectScope$onDispose$1\n+ 2 ModulesPage.kt\ndev/octoclient/integration/oneconfig/ModulesPageKt\n*L\n1#1,883:1\n339#2:884\n*E\n"])
public class `ModulesPageKt$ModuleCard$lambda$5$0$0$$inlined$onDispose$1` : DisposableEffectResult {
   fun `ModulesPageKt$ModuleCard$lambda$5$0$0$$inlined$onDispose$1`(var1: Module) {
      this.$module$inlined = var1;
   }

   public open fun dispose() {
      var var10000: ModuleCardHits = ModuleCardHits.INSTANCE;
      var var10001: java.lang.String = this.$module$inlined.getName();
      var10000.unregister(var10001);
   }
}
