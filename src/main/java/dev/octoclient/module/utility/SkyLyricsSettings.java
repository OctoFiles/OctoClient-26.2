package dev.octoclient.module.utility;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SkyLyricsSettings {
   private static final Map<String, String> LABELS = new LinkedHashMap<>();
   private static final Map<String, double[]> RANGES = new LinkedHashMap<>();

   private SkyLyricsSettings() {
   }

   public static List<Setting<?>> create() {
      SkyLyricsConfig config = SkyLyricsConfig.get();
      List<Setting<?>> settings = new ArrayList<>();

      for (Field field : SkyLyricsConfig.class.getFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers())) {
            String name = field.getName();
            if (!name.equals("enabled")
               && !name.equals("introSeen")
               && !name.equals("keysMigrated")
               && !name.equals("updates")
               && !name.equals("songOffsets")
               && !name.equals("recentSearches")) {
               Class<?> type = field.getType();
               String label = label(name);
               if (type == boolean.class) {
                  settings.add(new SkyLyricsSettings.Bool(config, field, label));
               } else if (type == int.class) {
                  if (name.toLowerCase(Locale.ROOT).endsWith("color")) {
                     settings.add(new SkyLyricsSettings.Color(config, field, label));
                  } else {
                     settings.add(new SkyLyricsSettings.Num(config, field, label, true));
                  }
               } else if (type == float.class || type == double.class) {
                  settings.add(new SkyLyricsSettings.Num(config, field, label, false));
               } else if (type.isEnum()) {
                  settings.add(new SkyLyricsSettings.Mode(config, field, label));
               } else if (type == String.class) {
                  settings.add(new SkyLyricsSettings.Text(config, field, label));
               }
            }
         }
      }

      return settings;
   }

   private static String label(String field) {
      String known = LABELS.get(field);
      if (known != null) {
         return known;
      } else {
         StringBuilder out = new StringBuilder();

         for (int i = 0; i < field.length(); i++) {
            char c = field.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && !Character.isUpperCase(field.charAt(i - 1))) {
               out.append(' ');
            }

            out.append(i == 0 ? Character.toUpperCase(c) : c);
         }

         return out.toString();
      }
   }

   private static double[] range(String field) {
      double[] range = RANGES.get(field);
      return range != null ? range : new double[]{0.0, 1.0, 0.05};
   }

   private static double number(Object config, Field field) {
      try {
         return ((Number)field.get(config)).doubleValue();
      } catch (IllegalAccessException var3) {
         return 0.0;
      }
   }

   private static void save() {
      try {
         SkyLyricsConfig.get().save();
      } catch (Throwable var1) {
      }
   }

   private static String enumName(Enum<?> value) {
      String name = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
      return Character.toUpperCase(name.charAt(0)) + name.substring(1);
   }

   static {
      LABELS.put("placement", "Placement");
      LABELS.put("direction", "Direction");
      LABELS.put("lazyFollow", "Lazy Follow");
      LABELS.put("viewLock", "View Lock");
      LABELS.put("layout", "Layout");
      LABELS.put("worldWords", "Words At Once");
      LABELS.put("worldFade", "Linger");
      LABELS.put("worldDistance", "World Distance");
      LABELS.put("worldTilt", "Tilt");
      LABELS.put("worldRise", "Float Up");
      LABELS.put("worldFlow", "Flowing Line");
      LABELS.put("worldCurve", "Line Curve");
      LABELS.put("worldHold", "Keep Whole Line");
      LABELS.put("worldNudge", "Slide Apart");
      LABELS.put("worldArrival", "Word Arrival");
      LABELS.put("worldLeave", "Word Leave");
      LABELS.put("worldSoft", "Soft Edges");
      LABELS.put("worldBig", "One Big Word");
      LABELS.put("worldClearMiddle", "Keep Middle Clear");
      LABELS.put("worldAvoidPlayers", "Keep Off Players");
      LABELS.put("worldKnock", "Hit To Knock");
      LABELS.put("worldTint", "Sky Tint");
      LABELS.put("worldGlide", "Elytra Mode");
      LABELS.put("worldDeath", "Death Animation");
      LABELS.put("worldTitle", "Song Title");
      LABELS.put("showPrevious", "Previous Line");
      LABELS.put("showNext", "Next Line");
      LABELS.put("karaoke", "Karaoke Fill");
      LABELS.put("growWord", "Bigger Current Word");
      LABELS.put("uppercase", "Capitals");
      LABELS.put("syncOffsetMs", "Timing (ms)");
      LABELS.put("showPlainLyrics", "Untimed Lyrics");
      LABELS.put("showRomaji", "Romaji");
      LABELS.put("colorMode", "Color Mode");
      LABELS.put("smoothFont", "Smooth Font");
      LABELS.put("scriptFont", "Script Font");
      LABELS.put("boldFont", "Bold Font");
      LABELS.put("roundFont", "Round Font");
      LABELS.put("glowPick", "Glow Color Pick");
      LABELS.put("glowColor", "Glow Color");
      LABELS.put("twoTone", "Two Tone");
      LABELS.put("toneColor", "Second Color");
      LABELS.put("sky", "Sky Effect");
      LABELS.put("skyStrength", "Sky Strength");
      LABELS.put("skyColors", "Sky Colors");
      LABELS.put("skySpeed", "Sky Speed");
      LABELS.put("shootingStars", "Shooting Stars");
      LABELS.put("twinkle", "Twinkling Stars");
      LABELS.put("skyPulse", "Sky Pulse");
      LABELS.put("hatPulse", "Hat Pulse");
      LABELS.put("crosshairPulse", "Crosshair Pulse");
      LABELS.put("size", "Size");
      LABELS.put("seeThroughBlocks", "See Through Blocks");
      LABELS.put("hideInMenus", "Hide In Menus");
      LABELS.put("titleScreenLyrics", "Title Screen Lyrics");
      LABELS.put("hideWhenPaused", "Hide When Paused");
      LABELS.put("hideWithF1", "Hide With F1");
      LABELS.put("hideInNether", "Hide In Nether");
      LABELS.put("hideInEnd", "Hide In End");
      LABELS.put("hideUnderwater", "Hide Underwater");
      LABELS.put("hideInCaves", "Hide In Caves");
      LABELS.put("showUnderground", "Show Underground");
      LABELS.put("hideInMultiplayer", "Hide In Multiplayer");
      LABELS.put("nowPlayingHud", "Top Bar");
      LABELS.put("hudOnlyOnChange", "Song Name Only On Change");
      LABELS.put("barLyrics", "Lyrics In Bar");
      LABELS.put("barClock", "Clock");
      LABELS.put("barStats", "FPS");
      LABELS.put("barPing", "Ping");
      LABELS.put("barShow", "Bar Show");
      LABELS.put("barPosition", "Bar Position");
      LABELS.put("barSize", "Bar Size");
      LABELS.put("barBackground", "Bar Background");
      LABELS.put("barAccent", "Bar Accent");
      LABELS.put("barAccentColor", "Bar Accent Color");
      LABELS.put("barArt", "Album Cover");
      LABELS.put("barSpin", "Spin Like A Record");
      LABELS.put("barEqualiser", "Equaliser");
      LABELS.put("barProgress", "Song Progress");
      LABELS.put("recordCard", "Record Card");
      LABELS.put("cardCorner", "Card Corner");
      LABELS.put("cardLyrics", "Lyric Line");
      LABELS.put("cardLines", "Card Lines");
      LABELS.put("preferredPlayer", "Preferred Player");
      LABELS.put("spotifyClientId", "Spotify Client ID");
      LABELS.put("demoMode", "Demo Song");
      LABELS.put("libraryView", "Library View");
      LABELS.put("recentSongs", "Recently Heard");
      RANGES.put("worldFade", new double[]{0.8, 6.0, 0.1});
      RANGES.put("worldDistance", new double[]{0.5, 2.0, 0.05});
      RANGES.put("worldTilt", new double[]{0.0, 2.0, 0.05});
      RANGES.put("worldRise", new double[]{0.0, 2.0, 0.05});
      RANGES.put("worldCurve", new double[]{0.0, 2.0, 0.05});
      RANGES.put("size", new double[]{0.3, 3.0, 0.05});
      RANGES.put("height", new double[]{-10.0, 80.0, 1.0});
      RANGES.put("distance", new double[]{8.0, 160.0, 1.0});
      RANGES.put("glow", new double[]{0.0, 1.0, 0.05});
      RANGES.put("opacity", new double[]{0.2, 1.0, 0.05});
      RANGES.put("skyStrength", new double[]{0.1, 1.0, 0.05});
      RANGES.put("barSize", new double[]{0.75, 1.5, 0.05});
      RANGES.put("barBackground", new double[]{0.0, 1.0, 0.05});
      RANGES.put("syncOffsetMs", new double[]{-5000.0, 5000.0, 50.0});
      RANGES.put("worldWords", new double[]{1.0, 10.0, 1.0});
      RANGES.put("cardLines", new double[]{1.0, 3.0, 1.0});
   }

   private static final class Bool extends BooleanSetting {
      private final SkyLyricsConfig config;
      private final Field field;

      private Bool(SkyLyricsConfig config, Field field, String label) {
         super(label, "", read(config, field));
         this.config = config;
         this.field = field;
      }

      private static boolean read(SkyLyricsConfig config, Field field) {
         try {
            return field.getBoolean(config);
         } catch (IllegalAccessException var3) {
            return false;
         }
      }

      public Boolean getValue() {
         return read(this.config, this.field);
      }

      public void setValue(Boolean value) {
         try {
            this.field.setBoolean(this.config, Boolean.TRUE.equals(value));
            SkyLyricsSettings.save();
         } catch (IllegalAccessException var3) {
         }
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }

   private abstract static class Bound<T> extends Setting<T> {
      protected final transient SkyLyricsConfig config;
      protected final transient Field field;

      private Bound(SkyLyricsConfig config, Field field, String label, T defaultValue) {
         super(label, "", defaultValue);
         this.config = config;
         this.field = field;
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class Color extends ColorSetting {
      private final SkyLyricsConfig config;
      private final Field field;

      private Color(SkyLyricsConfig config, Field field, String label) {
         super(label, "", read(config, field));
         this.config = config;
         this.field = field;
      }

      private static int read(SkyLyricsConfig config, Field field) {
         try {
            return 0xFF000000 | field.getInt(config) & 16777215;
         } catch (IllegalAccessException var3) {
            return -1;
         }
      }

      public Integer getValue() {
         return read(this.config, this.field);
      }

      public void setValue(Integer value) {
         if (value != null) {
            try {
               this.field.setInt(this.config, value & 16777215);
               SkyLyricsSettings.save();
            } catch (IllegalAccessException var3) {
            }
         }
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class Mode extends ModeSetting {
      private final SkyLyricsConfig config;
      private final Field field;

      private Mode(SkyLyricsConfig config, Field field, String label) {
         super(label, "", SkyLyricsSettings.enumName((Enum<?>)read(config, field)), options(field));
         this.config = config;
         this.field = field;
      }

      private static Object read(SkyLyricsConfig config, Field field) {
         try {
            return field.get(config);
         } catch (IllegalAccessException var3) {
            return null;
         }
      }

      private static List<String> options(Field field) {
         // $VF: Couldn't be decompiled
         // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
         // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
         //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
         //
         // Bytecode:
         // 00: new java/util/ArrayList
         // 03: dup
         // 04: invokespecial java/util/ArrayList.<init> ()V
         // 07: astore 1
         // 08: aload 0
         // 09: invokevirtual java/lang/reflect/Field.getType ()Ljava/lang/Class;
         // 0c: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
         // 0f: astore 2
         // 10: aload 2
         // 11: arraylength
         // 12: istore 3
         // 13: bipush 0
         // 14: istore 4
         // 16: iload 4
         // 18: iload 3
         // 19: if_icmpge 37
         // 1c: aload 2
         // 1d: iload 4
         // 1f: aaload
         // 20: astore 5
         // 22: aload 1
         // 23: aload 5
         // 25: checkcast java/lang/Enum
         // 28: invokestatic dev/octoclient/module/utility/SkyLyricsSettings.enumName (Ljava/lang/Enum;)Ljava/lang/String;
         // 2b: invokeinterface java/util/List.add (Ljava/lang/Object;)Z 2
         // 30: pop
         // 31: iinc 4 1
         // 34: goto 16
         // 37: aload 1
         // 38: invokestatic java/util/List.copyOf (Ljava/util/Collection;)Ljava/util/List;
         // 3b: areturn
      }

      public String getValue() {
         return read(this.config, this.field) instanceof Enum<?> enumeration ? SkyLyricsSettings.enumName(enumeration) : this.getDefaultValue();
      }

      public void setValue(String value) {
         // $VF: Couldn't be decompiled
         // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
         // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
         //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
         //
         // Bytecode:
         // 00: aload 0
         // 01: getfield dev/octoclient/module/utility/SkyLyricsSettings$Mode.field Ljava/lang/reflect/Field;
         // 04: invokevirtual java/lang/reflect/Field.getType ()Ljava/lang/Class;
         // 07: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
         // 0a: astore 2
         // 0b: aload 2
         // 0c: arraylength
         // 0d: istore 3
         // 0e: bipush 0
         // 0f: istore 4
         // 11: iload 4
         // 13: iload 3
         // 14: if_icmpge 48
         // 17: aload 2
         // 18: iload 4
         // 1a: aaload
         // 1b: astore 5
         // 1d: aload 5
         // 1f: checkcast java/lang/Enum
         // 22: invokestatic dev/octoclient/module/utility/SkyLyricsSettings.enumName (Ljava/lang/Enum;)Ljava/lang/String;
         // 25: aload 1
         // 26: invokevirtual java/lang/String.equals (Ljava/lang/Object;)Z
         // 29: ifeq 42
         // 2c: aload 0
         // 2d: getfield dev/octoclient/module/utility/SkyLyricsSettings$Mode.field Ljava/lang/reflect/Field;
         // 30: aload 0
         // 31: getfield dev/octoclient/module/utility/SkyLyricsSettings$Mode.config Ldev/beli/skylyrics/config/SkyLyricsConfig;
         // 34: aload 5
         // 36: invokevirtual java/lang/reflect/Field.set (Ljava/lang/Object;Ljava/lang/Object;)V
         // 39: invokestatic dev/octoclient/module/utility/SkyLyricsSettings.save ()V
         // 3c: goto 41
         // 3f: astore 6
         // 41: return
         // 42: iinc 4 1
         // 45: goto 11
         // 48: return
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class Num extends NumberSetting {
      private final SkyLyricsConfig config;
      private final Field field;
      private final boolean integer;

      private Num(SkyLyricsConfig config, Field field, String label, boolean integer) {
         this(config, field, label, integer, SkyLyricsSettings.number(config, field));
      }

      private Num(SkyLyricsConfig config, Field field, String label, boolean integer, double value) {
         super(
            label,
            "",
            value,
            SkyLyricsSettings.range(field.getName())[0],
            SkyLyricsSettings.range(field.getName())[1],
            SkyLyricsSettings.range(field.getName())[2]
         );
         this.config = config;
         this.field = field;
         this.integer = integer;
      }

      public Double getValue() {
         return SkyLyricsSettings.number(this.config, this.field);
      }

      public void setValue(Double value) {
         if (value != null) {
            try {
               if (this.integer) {
                  this.field.setInt(this.config, (int)Math.round(value));
               } else if (this.field.getType() == float.class) {
                  this.field.setFloat(this.config, value.floatValue());
               } else {
                  this.field.setDouble(this.config, value);
               }

               SkyLyricsSettings.save();
            } catch (IllegalAccessException var3) {
            }
         }
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class Text extends TextSetting {
      private final SkyLyricsConfig config;
      private final Field field;

      private Text(SkyLyricsConfig config, Field field, String label) {
         super(label, "", read(config, field), 256);
         this.config = config;
         this.field = field;
      }

      private static String read(SkyLyricsConfig config, Field field) {
         try {
            String value = (String)field.get(config);
            return value == null ? "" : value;
         } catch (IllegalAccessException var3) {
            return "";
         }
      }

      public String getValue() {
         return read(this.config, this.field);
      }

      @Override
      public void setValue(String value) {
         try {
            this.field.set(this.config, value == null ? "" : value);
            SkyLyricsSettings.save();
         } catch (IllegalAccessException var3) {
         }
      }

      @Override
      public void reset() {
         this.setValue(this.getDefaultValue());
      }
   }
}
