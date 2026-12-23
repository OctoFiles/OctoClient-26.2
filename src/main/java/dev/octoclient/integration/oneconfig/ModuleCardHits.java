package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.module.Module
import java.util.LinkedHashMap
import java.util.Map.Entry
import kotlin.jvm.internal.SourceDebugExtension

@StabilityInferred(parameters = 1)
@SourceDebugExtension(["SMAP\nModulesPage.kt\nKotlin\n*S Kotlin\n*F\n+ 1 ModulesPage.kt\ndev/octoclient/integration/oneconfig/ModuleCardHits\n+ 2 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n+ 3 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,515:1\n296#2,2:516\n1#3:518\n*S KotlinDebug\n*F\n+ 1 ModulesPage.kt\ndev/octoclient/integration/oneconfig/ModuleCardHits\n*L\n469#1:516,2\n*E\n"])
object ModuleCardHits private constructor() {
   @JvmStatic
   public ModuleCardHits INSTANCE = new ModuleCardHits();
   @JvmField
   @JvmStatic
   public int $stable;

   private final val bounds: LinkedHashMap<String, FloatArray> = new LinkedHashMap()
   private final val cards: LinkedHashMap<String, Module> = new LinkedHashMap()


   public fun register(module: Module, left: Float, top: Float, right: Float, bottom: Float) {
      synchronized (this) {
         bounds.put(module.getName(), new float[]{left, top, right, bottom});
         cards.put(module.getName(), module);
      }
   }

   public fun clear() {
      synchronized (this) {
         bounds.clear();
         cards.clear();
      }
   }

   public fun unregister(name: String) {
      synchronized (this) {
         bounds.remove(name);
         var var6: Module = cards.remove(name);
      }
   }

   @JvmStatic
   public fun rightClick(x: Float, y: Float): Boolean {
      var var22: Module;
      synchronized (INSTANCE) {
         var var10000: java.util.Set = bounds.entrySet();
         var var7: java.util.Iterator = var10000.iterator();

         while (true) {
            if (var7.hasNext()) {
               var `element$iv`: Any = var7.next();
               var var9: Entry = `element$iv` as Entry;
               var22 = (Module)var9.getValue();
               if (!(x <= (var22 as float[])[2]) || !((var22 as float[])[0] <= x) || !(y <= (var22 as float[])[3]) || !((var22 as float[])[1] <= y)) {
                  continue;
               }

               var22 = (Module)`element$iv`;
               break;
            }

            var22 = null;
            break;
         }

         var22 = if (var22 as Entry != null) cards.get((var22 as Entry).getKey()) else null;
      }

      if (var22 == null) {
         return false;
      } else {
         System.out.println("[OctoClient] right click opened settings of " + var22.getName());
         ModulesPageKt.access$openModuleSettings(var22);
         return true;
      }
   }
}
