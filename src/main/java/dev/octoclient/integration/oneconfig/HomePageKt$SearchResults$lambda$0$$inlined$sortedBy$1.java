package dev.octoclient.integration.oneconfig

import dev.octoclient.module.Module
import java.util.Comparator
import java.util.Locale
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nComparisons.kt\nKotlin\n*S Kotlin\n*F\n+ 1 Comparisons.kt\nkotlin/comparisons/ComparisonsKt__ComparisonsKt$compareBy$2\n+ 2 HomePage.kt\ndev/octoclient/integration/oneconfig/HomePageKt\n*L\n1#1,325:1\n653#2:326\n*E\n"])
// $VF: Class flags could not be determined
internal class `HomePageKt$SearchResults$lambda$0$$inlined$sortedBy$1`<T> : Comparator {
   override final fun compare(a: T, b: T): Int {
      var var10000: java.lang.String = (a as Module).getName();
      var var10: Locale = Locale.ROOT;
      var10000 = var10000.toLowerCase(var10);
      var var12: java.lang.Comparable = var10000;
      var10000 = (b as Module).getName();
      var var14: Locale = Locale.ROOT;
      var10000 = var10000.toLowerCase(var14);
      return ComparisonsKt.compareValues(var12, var10000);
   }
}
