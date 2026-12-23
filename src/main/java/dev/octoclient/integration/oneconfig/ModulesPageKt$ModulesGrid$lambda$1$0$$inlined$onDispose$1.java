package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.DisposableEffectResult
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nEffects.kt\nKotlin\n*S Kotlin\n*F\n+ 1 Effects.kt\nandroidx/compose/runtime/DisposableEffectScope$onDispose$1\n+ 2 ModulesPage.kt\ndev/octoclient/integration/oneconfig/ModulesPageKt\n*L\n1#1,883:1\n142#2:884\n*E\n"])
public class `ModulesPageKt$ModulesGrid$lambda$1$0$$inlined$onDispose$1` : DisposableEffectResult {
   public open fun dispose() {
      ModuleCardHits.INSTANCE.clear();
   }
}
