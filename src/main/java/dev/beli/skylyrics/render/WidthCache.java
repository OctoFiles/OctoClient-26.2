package dev.beli.skylyrics.render;

import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Map.Entry;

final class WidthCache {
   private final WidthCache.Key probe = new WidthCache.Key(null, null, "", null, 0L);
   private final int limit;
   private final LinkedHashMap<WidthCache.Key, Float> map;
   private long epoch;
   private float seen = Float.NaN;
   private int mode = -1;
   private Object language;

   WidthCache(int limit) {
      this.limit = limit;
      this.map = new LinkedHashMap<WidthCache.Key, Float>(16, 0.75F, true) {
         {
            Objects.requireNonNull(WidthCache.this);
         }

         @Override
         protected boolean removeEldestEntry(Entry<WidthCache.Key, Float> eldest) {
            return this.size() > WidthCache.this.limit;
         }
      };
   }

   void invalidate() {
      this.epoch++;
      this.map.clear();
   }

   void mode(int glyphMode) {
      if (this.mode != -1 && glyphMode != this.mode) {
         this.invalidate();
      }

      this.mode = glyphMode;
   }

   void language(Object language) {
      if (this.language != null && language != this.language) {
         this.invalidate();
      }

      this.language = language;
   }

   long epoch() {
      return this.epoch;
   }

   void probe(float canary) {
      if (!Float.isNaN(this.seen) && canary != this.seen) {
         this.invalidate();
      }

      this.seen = canary;
   }

   int size() {
      return this.map.size();
   }

   float get(Object font, Object style, String text, Object language, WidthCache.Measure measure) {
      this.probe.set(font, style, text, language, this.epoch);
      Float known = this.map.get(this.probe);
      if (known != null) {
         return known;
      } else {
         float w = measure.of(font, style, text);
         this.map.put(new WidthCache.Key(font, style, text, language, this.epoch), Float.valueOf(w));
         return w;
      }
   }

   private static final class Key {
      Object font;
      Object style;
      String text;
      Object language;
      long epoch;

      Key(Object font, Object style, String text, Object language, long epoch) {
         this.set(font, style, text, language, epoch);
      }

      void set(Object font, Object style, String text, Object language, long epoch) {
         this.font = font;
         this.style = style;
         this.text = text;
         this.language = language;
         this.epoch = epoch;
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof WidthCache.Key k
            && Objects.equals(this.font, k.font)
            && this.style.equals(k.style)
            && this.text.equals(k.text)
            && Objects.equals(this.language, k.language)
            && this.epoch == k.epoch) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return 31 * this.text.hashCode() + Long.hashCode(this.epoch);
      }
   }

   interface Measure {
      float of(Object var1, Object var2, String var3);
   }
}
