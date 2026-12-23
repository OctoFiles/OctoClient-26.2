package dev.beli.skylyrics.config;

import dev.beli.skylyrics.Tr;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

public final class Themes {
   public static final List<String> LOOK = List.of(
      "layout",
      "colorMode",
      "color",
      "smoothFont",
      "scriptFont",
      "boldFont",
      "roundFont",
      "twoTone",
      "toneColor",
      "depth",
      "glow",
      "glowPick",
      "glowColor",
      "pulse",
      "shadow",
      "opacity",
      "sky",
      "skyStrength",
      "size",
      "animation",
      "karaoke",
      "uppercase",
      "worldFlow"
   );
   public static final List<Themes.Theme> ALL = List.of(new Themes.Theme("neon", () -> Tr.t("Neon"), c -> {
   }), new Themes.Theme("minimal", () -> Tr.t("Minimal"), c -> {
      c.layout = SkyLyricsConfig.Layout.LINES;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 16777215;
      c.smoothFont = false;
      c.scriptFont = false;
      c.boldFont = false;
      c.roundFont = false;
      c.depth = false;
      c.glow = 0.0F;
      c.pulse = false;
      c.size = 0.75F;
      c.animation = SkyLyricsConfig.Animation.FADE;
      c.sky = SkyLyricsConfig.SkyEffect.OFF;
      c.skyStrength = 0.7F;
      c.opacity = 0.85F;
   }), new Themes.Theme("karaoke", () -> Tr.t("Karaoke"), c -> {
      c.layout = SkyLyricsConfig.Layout.LINES;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 16769126;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = true;
      c.roundFont = false;
      c.depth = true;
      c.size = 1.5F;
      c.glow = 0.9F;
      c.animation = SkyLyricsConfig.Animation.RISE;
      c.sky = SkyLyricsConfig.SkyEffect.SYNTHWAVE;
      c.skyStrength = 0.65F;
      c.uppercase = true;
   }), new Themes.Theme("retro", () -> Tr.t("Retro"), c -> {
      c.layout = SkyLyricsConfig.Layout.ARC;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 7077774;
      c.smoothFont = false;
      c.scriptFont = false;
      c.boldFont = false;
      c.roundFont = false;
      c.depth = false;
      c.glow = 0.0F;
      c.pulse = false;
      c.animation = SkyLyricsConfig.Animation.TYPEWRITER;
      c.sky = SkyLyricsConfig.SkyEffect.OFF;
      c.skyStrength = 0.7F;
   }), new Themes.Theme("dreamy", () -> Tr.t("Dreamy"), c -> {
      c.layout = SkyLyricsConfig.Layout.ARC;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 16033535;
      c.smoothFont = true;
      c.boldFont = false;
      c.roundFont = false;
      c.depth = true;
      c.scriptFont = true;
      c.glow = 0.4F;
      c.opacity = 0.9F;
      c.size = 1.15F;
      c.animation = SkyLyricsConfig.Animation.FADE;
      c.sky = SkyLyricsConfig.SkyEffect.NEBULA;
      c.skyStrength = 0.85F;
   }), new Themes.Theme("rainbow", () -> Tr.t("Rainbow"), c -> {
      c.layout = SkyLyricsConfig.Layout.WORLD;
      c.colorMode = SkyLyricsConfig.ColorMode.RAINBOW;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = true;
      c.roundFont = false;
      c.depth = true;
      c.glow = 0.85F;
      c.animation = SkyLyricsConfig.Animation.POP;
      c.sky = SkyLyricsConfig.SkyEffect.SYNTHWAVE;
      c.skyStrength = 0.9F;
   }), new Themes.Theme("moonlit", () -> Tr.t("Moonlit"), c -> {
      c.layout = SkyLyricsConfig.Layout.WORLD;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 14477055;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = true;
      c.roundFont = false;
      c.depth = true;
      c.glow = 0.45F;
      c.animation = SkyLyricsConfig.Animation.POP;
      c.sky = SkyLyricsConfig.SkyEffect.MOONLIGHT;
      c.skyStrength = 0.9F;
      c.uppercase = true;
   }), new Themes.Theme("drift", () -> Tr.t("Drift"), c -> {
      c.layout = SkyLyricsConfig.Layout.WORLD;
      c.worldFlow = true;
      c.colorMode = SkyLyricsConfig.ColorMode.ALBUM;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = false;
      c.roundFont = false;
      c.depth = false;
      c.glow = 0.3F;
      c.pulse = false;
      c.size = 1.1F;
      c.animation = SkyLyricsConfig.Animation.FADE;
      c.sky = SkyLyricsConfig.SkyEffect.AURORA;
      c.skyStrength = 0.8F;
   }), new Themes.Theme("lilac", () -> Tr.t("Lilac"), c -> {
      c.layout = SkyLyricsConfig.Layout.WORLD;
      c.worldFlow = true;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 14268146;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = false;
      c.roundFont = false;
      c.depth = false;
      c.glow = 0.7F;
      c.glowPick = true;
      c.glowColor = 16748504;
      c.pulse = false;
      c.size = 1.1F;
      c.animation = SkyLyricsConfig.Animation.FADE;
      c.sky = SkyLyricsConfig.SkyEffect.OFF;
      c.skyStrength = 0.7F;
      c.uppercase = false;
   }), new Themes.Theme("corona", () -> Tr.t("Corona"), c -> {
      c.layout = SkyLyricsConfig.Layout.ARC;
      c.colorMode = SkyLyricsConfig.ColorMode.FIXED;
      c.color = 16765562;
      c.smoothFont = true;
      c.scriptFont = false;
      c.boldFont = true;
      c.roundFont = false;
      c.depth = true;
      c.glow = 0.6F;
      c.size = 1.25F;
      c.animation = SkyLyricsConfig.Animation.FADE;
      c.sky = SkyLyricsConfig.SkyEffect.ECLIPSE;
      c.skyStrength = 1.0F;
   }));
   private static final List<Field> FIELDS = new ArrayList<>();
   private static final List<Field> THEMED = new ArrayList<>();

   private static Object other(Class<?> type, Object now, int round) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.getCastedExprent(ExprProcessor.java:966)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.AssignmentExprent.toJava(AssignmentExprent.java:154)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.listToJava(ExprProcessor.java:895)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.BasicBlockStatement.toJava(BasicBlockStatement.java:90)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
      //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
      //
      // Bytecode:
      // 00: aload 0
      // 01: getstatic java/lang/Boolean.TYPE Ljava/lang/Class;
      // 04: if_acmpne 22
      // 07: iload 2
      // 08: ifne 20
      // 0b: aload 1
      // 0c: checkcast java/lang/Boolean
      // 0f: invokevirtual java/lang/Boolean.booleanValue ()Z
      // 12: ifne 19
      // 15: bipush 1
      // 16: goto 1a
      // 19: bipush 0
      // 1a: invokestatic java/lang/Boolean.valueOf (Z)Ljava/lang/Boolean;
      // 1d: goto 21
      // 20: aload 1
      // 21: areturn
      // 22: aload 0
      // 23: getstatic java/lang/Float.TYPE Ljava/lang/Class;
      // 26: if_acmpne 40
      // 29: aload 1
      // 2a: checkcast java/lang/Float
      // 2d: invokevirtual java/lang/Float.floatValue ()F
      // 30: iload 2
      // 31: ifne 39
      // 34: ldc 0.123
      // 36: goto 3b
      // 39: ldc -0.211
      // 3b: fadd
      // 3c: invokestatic java/lang/Float.valueOf (F)Ljava/lang/Float;
      // 3f: areturn
      // 40: aload 0
      // 41: getstatic java/lang/Integer.TYPE Ljava/lang/Class;
      // 44: if_acmpne 5e
      // 47: aload 1
      // 48: checkcast java/lang/Integer
      // 4b: invokevirtual java/lang/Integer.intValue ()I
      // 4e: iload 2
      // 4f: ifne 57
      // 52: ldc 1193046
      // 54: goto 59
      // 57: ldc 6636321
      // 59: ixor
      // 5a: invokestatic java/lang/Integer.valueOf (I)Ljava/lang/Integer;
      // 5d: areturn
      // 5e: aload 0
      // 5f: invokevirtual java/lang/Class.isEnum ()Z
      // 62: ifeq 7b
      // 65: aload 0
      // 66: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
      // 69: astore 3
      // 6a: aload 3
      // 6b: aload 1
      // 6c: checkcast java/lang/Enum
      // 6f: invokevirtual java/lang/Enum.ordinal ()I
      // 72: bipush 1
      // 73: iadd
      // 74: iload 2
      // 75: iadd
      // 76: aload 3
      // 77: arraylength
      // 78: irem
      // 79: aaload
      // 7a: areturn
      // 7b: new java/lang/IllegalStateException
      // 7e: dup
      // 7f: aload 0
      // 80: invokestatic java/lang/String.valueOf (Ljava/lang/Object;)Ljava/lang/String;
      // 83: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "A look setting of type \u0001 needs a way to differ" ]
      // 88: invokespecial java/lang/IllegalStateException.<init> (Ljava/lang/String;)V
      // 8b: athrow
   }

   public static List<String> themed() {
      return THEMED.stream().map(Field::getName).toList();
   }

   private Themes() {
   }

   public static void apply(Themes.Theme theme, SkyLyricsConfig cfg) {
      SkyLyricsConfig look = theme.preview();

      try {
         for (Field f : THEMED) {
            f.set(cfg, f.get(look));
         }
      } catch (IllegalAccessException var5) {
         throw new IllegalStateException(var5);
      }
   }

   @Nullable
   public static Themes.Theme active(SkyLyricsConfig cfg) {
      for (Themes.Theme theme : ALL) {
         if (sameLook(theme.preview(), cfg)) {
            return theme;
         }
      }

      return null;
   }

   static boolean sameLook(SkyLyricsConfig a, SkyLyricsConfig b) {
      if (font(a) != font(b)) {
         return false;
      } else {
         try {
            for (Field f : THEMED) {
               if (counts(f.getName(), a)) {
                  boolean var10000;
                  label33: {
                     Object x = f.get(a);
                     Object y = f.get(b);
                     if (x instanceof Float fx && y instanceof Float fy) {
                        var10000 = Math.abs(fx - fy) < 0.001F;
                        break label33;
                     }

                     var10000 = Objects.equals(x, y);
                  }

                  boolean same = var10000;
                  if (!same) {
                     return false;
                  }
               }
            }

            return true;
         } catch (IllegalAccessException var9) {
            throw new IllegalStateException(var9);
         }
      }
   }

   private static boolean counts(String name, SkyLyricsConfig look) {
      return switch (name) {
         case "color" -> look.colorMode == SkyLyricsConfig.ColorMode.FIXED;
         case "glowColor" -> look.glowPick;
         case "toneColor" -> look.twoTone;
         case "smoothFont", "scriptFont", "roundFont", "boldFont" -> false;
         case "depth" -> look.layout == SkyLyricsConfig.Layout.ARC;
         case "worldFlow" -> look.layout == SkyLyricsConfig.Layout.WORLD;
         default -> true;
      };
   }

   static int font(SkyLyricsConfig cfg) {
      return !cfg.smoothFont ? 4 : (cfg.scriptFont ? 3 : (cfg.roundFont ? 2 : (cfg.boldFont ? 0 : 1)));
   }

   static {
      try {
         for (String name : LOOK) {
            FIELDS.add(SkyLyricsConfig.class.getField(name));
         }

         for (Field f : FIELDS) {
            boolean set = false;

            for (int round = 0; round < 2 && !set; round++) {
               SkyLyricsConfig odd = new SkyLyricsConfig();
               f.set(odd, other(f.getType(), f.get(odd), round));
               Object before = f.get(odd);

               for (Themes.Theme theme : ALL) {
                  theme.look().accept(odd);
                  set |= !Objects.equals(before, f.get(odd));
                  f.set(odd, before);
               }
            }

            if (set) {
               THEMED.add(f);
            }
         }
      } catch (ReflectiveOperationException var8) {
         throw new IllegalStateException(var8);
      }
   }

   public static record Theme(String id, Supplier<String> name, Consumer<SkyLyricsConfig> look) {
      public SkyLyricsConfig preview() {
         SkyLyricsConfig cfg = new SkyLyricsConfig();
         this.look.accept(cfg);
         return cfg;
      }
   }
}
