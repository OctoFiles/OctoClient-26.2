package dev.beli.skylyrics.dev;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

final class DevKeys {
   static final int SHIFT = 1;
   static final int CTRL = 2;
   static final int ALT = 4;
   static final int MAX_HOLD_MS = 120000;

   private DevKeys() {
   }

   static DevKeys.Key parse(String arg) {
      String[] words = arg.strip().split("\\s+");
      if (words[0].isEmpty()) {
         throw new IllegalArgumentException("no key name");
      } else {
         int modifiers = 0;

         for (int i = 1; i < words.length; i++) {
            String var4 = words[i].toLowerCase(Locale.ROOT);

            modifiers |= switch (var4) {
               case "shift" -> 1;
               case "ctrl", "control" -> 2;
               case "alt" -> 4;
               default -> throw new IllegalArgumentException("unknown modifier " + words[i]);
            };
         }

         return new DevKeys.Key(name(words[0].toLowerCase(Locale.ROOT)), modifiers);
      }
   }

   private static String name(String name) {
      if (name.length() == 1) {
         char c = name.charAt(0);
         if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
            return name;
         }
      }

      if (name.matches("f([1-9]|1[0-9]|2[0-4])")) {
         return name;
      } else {
         return switch (name) {
            case "space", "tab", "backspace", "insert", "delete", "right", "left", "down", "up", "home", "end" -> name;
            case "escape", "esc" -> "escape";
            case "enter", "return" -> "enter";
            case "page_up" -> "page_up";
            case "page_down" -> "page_down";
            default -> throw new IllegalArgumentException("unknown key " + name);
         };
      }
   }

   static int charFor(DevKeys.Key key) {
      if (!key.ctrl() && !key.alt()) {
         String name = key.name();
         char c = name.charAt(0);
         if (name.length() == 1 && c >= 'a' && c <= 'z') {
            return key.shift() ? Character.toUpperCase(c) : c;
         } else if (name.length() == 1 && c >= '0' && c <= '9') {
            return c;
         } else {
            return name.equals("space") ? 32 : 0;
         }
      } else {
         return 0;
      }
   }

   static int sdlModifiers(DevKeys.Key key) {
      return (key.shift() ? 1 : 0) | (key.ctrl() ? 64 : 0) | (key.alt() ? 256 : 0);
   }

   static int glfwModifiers(DevKeys.Key key) {
      return key.modifiers();
   }

   static int sdlKeycode(DevKeys.Key key, int scancode) {
      String name = key.name();
      if (name.length() == 1) {
         return name.charAt(0);
      } else {
         return switch (name) {
            case "space" -> 32;
            case "escape" -> 27;
            case "enter" -> 13;
            case "tab" -> 9;
            case "backspace" -> 8;
            case "delete" -> 127;
            default -> scancode | 1073741824;
         };
      }
   }

   static DevKeys.Hold parseHold(String arg) {
      String[] words = arg.strip().split("\\s+");
      if (words.length == 2 && !words[0].isEmpty()) {
         int ms;
         try {
            ms = Integer.parseInt(words[1]);
         } catch (NumberFormatException var4) {
            throw new IllegalArgumentException("bad duration " + words[1]);
         }

         if (ms >= 1 && ms <= 120000) {
            return new DevKeys.Hold(mappingName(words[0]), ms);
         } else {
            throw new IllegalArgumentException("duration must be 1 to 120000 ms");
         }
      } else {
         throw new IllegalArgumentException("expected: hold <mapping> <ms>");
      }
   }

   static DevKeys.Bind parseBind(String arg) {
      String[] words = arg.strip().split("\\s+");
      if (words.length == 2 && !words[0].isEmpty()) {
         String key = words[1].toLowerCase(Locale.ROOT);
         return new DevKeys.Bind(mappingName(words[0]), key.startsWith("key.") ? key : "key.keyboard." + key);
      } else {
         throw new IllegalArgumentException("expected: bind <mapping> <key>");
      }
   }

   static String mappingName(String raw) {
      String name = raw.strip().toLowerCase(Locale.ROOT);
      if (name.startsWith("key_")) {
         name = name.substring(4);
      }

      return name.startsWith("key.") ? name : "key." + name;
   }

   static Boolean legacyUse(String arg) {
      String var1 = arg.strip();

      return switch (var1) {
         case "use on" -> Boolean.TRUE;
         case "use off" -> Boolean.FALSE;
         default -> null;
      };
   }

   static record Bind(String mapping, String key) {
   }

   static record Hold(String mapping, int ms) {
   }

   static final class HoldSchedule<T> {
      private final Map<T, Long> deadlines = new LinkedHashMap<>();

      void hold(T key, long nowMs, long ms) {
         this.deadlines.put(key, nowMs + ms);
      }

      List<T> expire(long nowMs) {
         List<T> done = new ArrayList<>();
         Iterator<Entry<T, Long>> it = this.deadlines.entrySet().iterator();

         while (it.hasNext()) {
            Entry<T, Long> entry = it.next();
            if (nowMs >= entry.getValue()) {
               done.add(entry.getKey());
               it.remove();
            }
         }

         return done;
      }

      List<T> held() {
         return new ArrayList<>(this.deadlines.keySet());
      }

      List<T> releaseAll() {
         List<T> all = this.held();
         this.deadlines.clear();
         return all;
      }
   }

   static record Key(String name, int modifiers) {
      boolean shift() {
         return (this.modifiers & 1) != 0;
      }

      boolean ctrl() {
         return (this.modifiers & 2) != 0;
      }

      boolean alt() {
         return (this.modifiers & 4) != 0;
      }
   }
}
