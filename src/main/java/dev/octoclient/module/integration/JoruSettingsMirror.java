package dev.octoclient.module.integration;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class JoruSettingsMirror {
   private static final Map<String, Consumer<JoruAdapter>> BUILDERS = new LinkedHashMap<>();
   private static boolean installed;

   private JoruSettingsMirror() {
   }

   static synchronized void install() {
      if (!installed) {
         installed = true;
         JoruMirrorCombat.install();
         JoruMirrorStreamer.install();
         JoruMirrorUtility.install();
      }
   }

   static void register(String joruId, Consumer<JoruAdapter> rows) {
      if (joruId != null && rows != null) {
         BUILDERS.put(joruId, rows);
      }
   }

   static void addTo(JoruAdapter target, String joruId) {
      install();
      Consumer<JoruAdapter> builder = BUILDERS.get(joruId);
      if (builder != null) {
         try {
            builder.accept(target);
         } catch (Throwable var4) {
            System.out.println("[OctoClient] could not mirror Joru settings for " + joruId + ": " + var4);
         }
      }
   }

   static BooleanSetting bool(String name, String description, BooleanSupplier get, Consumer<Boolean> set, Runnable save) {
      return new JoruSettingsMirror.Bool(name, description, get, set, save);
   }

   static NumberSetting num(String name, String description, DoubleSupplier get, Consumer<Double> set, double min, double max, double step, Runnable save) {
      return new JoruSettingsMirror.Num(name, description, get, set, min, max, step, save);
   }

   static NumberSetting numInt(String name, String description, IntSupplier get, Consumer<Integer> set, int min, int max, int step, Runnable save) {
      return new JoruSettingsMirror.Num(
         name, description, () -> (double)get.getAsInt(), value -> set.accept((int)Math.round(value)), (double)min, (double)max, (double)step, save
      );
   }

   static ColorSetting color(String name, String description, IntSupplier get, Consumer<Integer> set, Runnable save) {
      return new JoruSettingsMirror.Color(name, description, get, set, save);
   }

   static TextSetting text(String name, String description, Supplier<String> get, Consumer<String> set, int maxLength, Runnable save) {
      return new JoruSettingsMirror.Text(name, description, get, set, maxLength, save);
   }

   static ModeSetting mode(String name, String description, Supplier<String> get, Consumer<String> set, List<String> options, Runnable save) {
      return new JoruSettingsMirror.Mode(name, description, get, set, options, save);
   }

   private static final class Bool extends BooleanSetting {
      private final BooleanSupplier get;
      private final Consumer<Boolean> set;
      private final Runnable save;

      private Bool(String name, String description, BooleanSupplier get, Consumer<Boolean> set, Runnable save) {
         super(name, description, get.getAsBoolean());
         this.get = get;
         this.set = set;
         this.save = save;
      }

      public Boolean getValue() {
         return this.get.getAsBoolean();
      }

      public void setValue(Boolean value) {
         this.set.accept(Boolean.TRUE.equals(value));
         this.save.run();
      }
   }

   private static final class Color extends ColorSetting {
      private final IntSupplier get;
      private final Consumer<Integer> set;
      private final Runnable save;

      private Color(String name, String description, IntSupplier get, Consumer<Integer> set, Runnable save) {
         super(name, description, get.getAsInt());
         this.get = get;
         this.set = set;
         this.save = save;
      }

      public Integer getValue() {
         return this.get.getAsInt();
      }

      public void setValue(Integer value) {
         if (value != null) {
            this.set.accept(value);
            this.save.run();
         }
      }
   }

   private static final class Mode extends ModeSetting {
      private final Supplier<String> get;
      private final Consumer<String> set;
      private final Runnable save;

      private Mode(String name, String description, Supplier<String> get, Consumer<String> set, List<String> options, Runnable save) {
         super(name, description, get.get() == null ? options.getFirst() : get.get(), options);
         this.get = get;
         this.set = set;
         this.save = save;
      }

      public String getValue() {
         String value = this.get.get();
         return value == null ? this.getDefaultValue() : value;
      }

      public void setValue(String value) {
         if (value != null) {
            this.set.accept(value);
            this.save.run();
         }
      }
   }

   private static final class Num extends NumberSetting {
      private final DoubleSupplier get;
      private final Consumer<Double> set;
      private final Runnable save;

      private Num(String name, String description, DoubleSupplier get, Consumer<Double> set, double min, double max, double step, Runnable save) {
         super(name, description, get.getAsDouble(), min, max, step);
         this.get = get;
         this.set = set;
         this.save = save;
      }

      public Double getValue() {
         return this.get.getAsDouble();
      }

      public void setValue(Double value) {
         if (value != null) {
            this.set.accept(value);
            this.save.run();
         }
      }
   }

   private static final class Text extends TextSetting {
      private final Supplier<String> get;
      private final Consumer<String> set;
      private final Runnable save;

      private Text(String name, String description, Supplier<String> get, Consumer<String> set, int maxLength, Runnable save) {
         super(name, description, get.get() == null ? "" : get.get(), maxLength);
         this.get = get;
         this.set = set;
         this.save = save;
      }

      public String getValue() {
         String value = this.get.get();
         return value == null ? "" : value;
      }

      @Override
      public void setValue(String value) {
         super.setValue(value);
         this.set.accept(this.getValue());
         this.save.run();
      }
   }
}
