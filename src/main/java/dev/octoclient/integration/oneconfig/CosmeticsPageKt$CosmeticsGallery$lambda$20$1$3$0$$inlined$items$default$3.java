package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import kotlin.jvm.functions.Function2
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nLazyGridDsl.kt\nKotlin\n*S Kotlin\n*F\n+ 1 LazyGridDsl.kt\nandroidx/compose/foundation/lazy/grid/LazyGridDslKt$items$3\n*L\n1#1,798:1\n*E\n"])
// $VF: Class flags could not be determined
internal class `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$3` : Function2<LazyGridItemSpanScope, Integer, GridItemSpan> {
   fun `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$3`(`$span`: Function2, `$items`: java.util.List) {
      this.$span = `$span`;
      this.$items = `$items`;
   }

   fun LazyGridItemSpanScope.`invoke-_-orMbw`(it: Int): Long {
      return (this.$span.invoke(`$this$items`, this.$items.get(it)) as GridItemSpan).unbox-impl();
   }
}
