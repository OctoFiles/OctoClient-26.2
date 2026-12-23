package dev.beli.skylyrics.render;

import java.util.function.Function;

final class SmallCache<K, V> {
   private final Object[] keys;
   private final Object[] values;
   private int next;

   SmallCache(int slots) {
      this.keys = new Object[slots];
      this.values = new Object[slots];
   }

   V find(Object probe) {
      for (int i = 0; i < this.keys.length; i++) {
         if (probe.equals(this.keys[i])) {
            return (V)this.values[i];
         }
      }

      return null;
   }

   void put(K key, V value) {
      this.keys[this.next] = key;
      this.values[this.next] = value;
      this.next = (this.next + 1) % this.keys.length;
   }

   V get(K key, Function<K, V> make) {
      for (int i = 0; i < this.keys.length; i++) {
         if (key.equals(this.keys[i])) {
            return (V)this.values[i];
         }
      }

      V made = make.apply(key);
      this.keys[this.next] = key;
      this.values[this.next] = made;
      this.next = (this.next + 1) % this.keys.length;
      return made;
   }
}
