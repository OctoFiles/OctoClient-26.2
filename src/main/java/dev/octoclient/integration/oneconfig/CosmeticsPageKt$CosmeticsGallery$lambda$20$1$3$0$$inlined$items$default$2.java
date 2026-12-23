package dev.octoclient.integration.oneconfig

import kotlin.jvm.functions.Function1
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nLazyGridDsl.kt\nKotlin\n*S Kotlin\n*F\n+ 1 LazyGridDsl.kt\nandroidx/compose/foundation/lazy/grid/LazyGridDslKt$items$2\n*L\n1#1,798:1\n*E\n"])
// $VF: Class flags could not be determined
internal class `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$2` : Function1<Integer, Object> {
   fun `CosmeticsPageKt$CosmeticsGallery$lambda$20$1$3$0$$inlined$items$default$2`(`$key`: Function1, `$items`: java.util.List) {
      this.$key = `$key`;
      this.$items = `$items`;
   }

   fun invoke(index: Int): Any {
      return this.$key.invoke(this.$items.get(index));
   }
}
