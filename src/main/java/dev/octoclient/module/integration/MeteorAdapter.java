package dev.octoclient.module.integration;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleSection;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.screens.ModuleScreen;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.LongSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class MeteorAdapter extends Module {
   private final meteordevelopment.meteorclient.systems.modules.Module delegate;
   private boolean meteorOnlySettings;

   public MeteorAdapter(meteordevelopment.meteorclient.systems.modules.Module delegate, ModuleSection section, Item icon) {
      this(delegate, section, icon, delegate.title == null ? delegate.name : delegate.title);
   }

   public MeteorAdapter(meteordevelopment.meteorclient.systems.modules.Module delegate, ModuleSection section, Item icon, String name) {
      super(name, delegate.description == null ? "" : delegate.description, ModuleCategory.SECRET, '•');
      this.delegate = delegate;
      this.withSection(section);
      this.withIconItem(icon);
      this.mirror();
   }

   public meteordevelopment.meteorclient.systems.modules.Module delegate() {
      return this.delegate;
   }

   private void mirror() {
      for (Object groupObject : this.delegate.settings.groups) {
         if (groupObject instanceof SettingGroup) {
            for (Object settingObject : (SettingGroup)groupObject) {
               try {
                  this.mirror((Setting<?>)settingObject);
               } catch (Throwable var7) {
               }
            }
         }
      }

      if (this.meteorOnlySettings) {
         this.addSetting(new MeteorAdapter.OpenInMeteor(this.delegate));
      }
   }

   private void mirror(Setting<?> setting) {
      if (setting != null && setting.module != null && !setting.isVisible()) {
      }

      if (setting instanceof BoolSetting bool) {
         this.addSetting(new MeteorAdapter.Bool(bool));
      } else if (setting instanceof IntSetting integer) {
         this.addSetting(new MeteorAdapter.Num(integer));
      } else if (setting instanceof DoubleSetting decimal) {
         this.addSetting(new MeteorAdapter.Num(decimal));
      } else if (setting instanceof LongSetting whole) {
         this.addSetting(new MeteorAdapter.Num(whole));
      } else if (setting instanceof EnumSetting<?> enumeration) {
         this.addSetting(new MeteorAdapter.EnumMode(enumeration));
      } else if (setting instanceof StringSetting text) {
         this.addSetting(new MeteorAdapter.Text(text));
      } else if (setting instanceof ColorSetting color) {
         this.addSetting(new MeteorAdapter.Color(color));
      } else {
         this.meteorOnlySettings = true;
      }
   }

   private static String title(Setting<?> setting) {
      String title = setting.title;
      if (title == null || title.isBlank()) {
         title = setting.name;
      }

      if (title == null || title.isBlank()) {
         title = "Setting";
      }

      return title;
   }

   @Override
   public boolean isEnabled() {
      return this.delegate.isActive();
   }

   @Override
   public void setEnabled(boolean enabled) {
      if (enabled != this.isEnabled()) {
         if (enabled) {
            this.delegate.enable();
         } else {
            this.delegate.disable();
         }
      }
   }

   @Override
   public void toggle() {
      this.setEnabled(!this.isEnabled());
   }

   private static void openMeteorSettings(meteordevelopment.meteorclient.systems.modules.Module module) {
      Minecraft client = Minecraft.getInstance();
      client.execute(() -> {
         try {
            client.gui.setScreen(new ModuleScreen(GuiThemes.get(), module));
         } catch (Throwable var3) {
            System.out.println("[OctoClient] could not open Meteor's settings for " + module.name + ": " + var3);
         }
      });
   }

   public static Item iconFor(meteordevelopment.meteorclient.systems.modules.Module module) {
      String category = module.category != null && module.category.name != null ? module.category.name.toLowerCase(Locale.ROOT) : "";

      return switch (category) {
         case "combat" -> Items.NETHERITE_SWORD;
         case "player" -> Items.SHIELD;
         case "movement" -> Items.FEATHER;
         case "render" -> Items.ENDER_EYE;
         case "world" -> Items.GRASS_BLOCK;
         case "rejects" -> Items.BARRIER;
         default -> Items.PAPER;
      };
   }

   public static ModuleSection sectionFor(meteordevelopment.meteorclient.systems.modules.Module module) {
      String category = module.category != null && module.category.name != null ? module.category.name.toLowerCase(Locale.ROOT) : "";

      return switch (category) {
         case "combat" -> ModuleSection.COMBAT;
         case "player" -> ModuleSection.DEFENSIVE;
         case "movement" -> ModuleSection.MOVEMENT;
         case "render" -> ModuleSection.RENDER;
         default -> ModuleSection.WORLD;
      };
   }

   private static final class Bool extends BooleanSetting {
      private final BoolSetting source;

      private Bool(BoolSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), Boolean.TRUE.equals(source.get()));
         this.source = source;
      }

      public Boolean getValue() {
         return this.source.get();
      }

      public void setValue(Boolean value) {
         this.source.set(Boolean.valueOf(Boolean.TRUE.equals(value)));
      }
   }

   private static final class Color extends dev.octoclient.module.setting.ColorSetting {
      private final ColorSetting source;

      private Color(ColorSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), argb(source));
         this.source = source;
      }

      private static int argb(ColorSetting source) {
         SettingColor color = source.get();
         return color == null ? -1 : (color.a & 0xFF) << 24 | (color.r & 0xFF) << 16 | (color.g & 0xFF) << 8 | color.b & 0xFF;
      }

      public Integer getValue() {
         return argb(this.source);
      }

      public void setValue(Integer value) {
         if (value != null) {
            SettingColor color = this.source.get();
            if (color != null) {
               color.r = value >> 16 & 0xFF;
               color.g = value >> 8 & 0xFF;
               color.b = value & 0xFF;
               color.a = value >>> 24 & 0xFF;
               this.source.set(color);
            }
         }
      }
   }

   private static final class EnumMode extends ModeSetting {
      private final EnumSetting source;

      private EnumMode(EnumSetting<?> source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), value(source), options(source));
         this.source = source;
      }

      private static String value(EnumSetting<?> source) {
         return source.get() instanceof Enum<?> constant ? constant.name() : "";
      }

      private static List<String> options(EnumSetting<?> source) {
         // $VF: Couldn't be decompiled
         // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
         // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.getInferredExprType(FunctionExprent.java:243)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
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
         // 09: invokevirtual meteordevelopment/meteorclient/settings/EnumSetting.get ()Ljava/lang/Object;
         // 0c: astore 2
         // 0d: aload 2
         // 0e: instanceof java/lang/Enum
         // 11: ifeq 50
         // 14: aload 2
         // 15: checkcast java/lang/Enum
         // 18: astore 3
         // 19: aload 3
         // 1a: invokevirtual java/lang/Enum.getDeclaringClass ()Ljava/lang/Class;
         // 1d: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
         // 20: checkcast [Ljava/lang/Enum;
         // 23: astore 4
         // 25: aload 4
         // 27: arraylength
         // 28: istore 5
         // 2a: bipush 0
         // 2b: istore 6
         // 2d: iload 6
         // 2f: iload 5
         // 31: if_icmpge 50
         // 34: aload 4
         // 36: iload 6
         // 38: aaload
         // 39: astore 7
         // 3b: aload 1
         // 3c: aload 7
         // 3e: checkcast java/lang/Enum
         // 41: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
         // 44: invokeinterface java/util/List.add (Ljava/lang/Object;)Z 2
         // 49: pop
         // 4a: iinc 6 1
         // 4d: goto 2d
         // 50: aload 1
         // 51: areturn
      }

      public String getValue() {
         return value(this.source);
      }

      public void setValue(String value) {
         // $VF: Couldn't be decompiled
         // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
         // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.FunctionExprent.getInferredExprType(FunctionExprent.java:243)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
         //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
         //
         // Bytecode:
         // 00: aload 0
         // 01: getfield dev/octoclient/module/integration/MeteorAdapter$EnumMode.source Lmeteordevelopment/meteorclient/settings/EnumSetting;
         // 04: invokevirtual meteordevelopment/meteorclient/settings/EnumSetting.get ()Ljava/lang/Object;
         // 07: astore 2
         // 08: aload 2
         // 09: instanceof java/lang/Enum
         // 0c: ifeq 18
         // 0f: aload 2
         // 10: checkcast java/lang/Enum
         // 13: astore 3
         // 14: aload 1
         // 15: ifnonnull 19
         // 18: return
         // 19: aload 3
         // 1a: invokevirtual java/lang/Enum.getDeclaringClass ()Ljava/lang/Class;
         // 1d: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
         // 20: checkcast [Ljava/lang/Enum;
         // 23: astore 4
         // 25: aload 4
         // 27: arraylength
         // 28: istore 5
         // 2a: bipush 0
         // 2b: istore 6
         // 2d: iload 6
         // 2f: iload 5
         // 31: if_icmpge 5e
         // 34: aload 4
         // 36: iload 6
         // 38: aaload
         // 39: astore 7
         // 3b: aload 7
         // 3d: checkcast java/lang/Enum
         // 40: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
         // 43: aload 1
         // 44: invokevirtual java/lang/String.equalsIgnoreCase (Ljava/lang/String;)Z
         // 47: ifeq 58
         // 4a: aload 0
         // 4b: getfield dev/octoclient/module/integration/MeteorAdapter$EnumMode.source Lmeteordevelopment/meteorclient/settings/EnumSetting;
         // 4e: aload 7
         // 50: checkcast java/lang/Enum
         // 53: invokevirtual meteordevelopment/meteorclient/settings/EnumSetting.set (Ljava/lang/Object;)Z
         // 56: pop
         // 57: return
         // 58: iinc 6 1
         // 5b: goto 2d
         // 5e: return
      }
   }

   private static final class Num extends NumberSetting {
      private final Setting<?> source;

      private Num(IntSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), value(source), (double)source.min, (double)source.max, 1.0);
         this.source = source;
      }

      private Num(DoubleSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), value(source), source.min, source.max, 0.01);
         this.source = source;
      }

      private Num(LongSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), value(source), (double)source.min, (double)source.max, 1.0);
         this.source = source;
      }

      private static double value(Setting<?> source) {
         return source.get() instanceof Number number ? number.doubleValue() : 0.0;
      }

      public Double getValue() {
         return value(this.source);
      }

      public void setValue(Double value) {
         if (value != null) {
            if (this.source instanceof IntSetting integer) {
               integer.set(Integer.valueOf((int)Math.round(value)));
            } else if (this.source instanceof DoubleSetting decimal) {
               decimal.set(value);
            } else if (this.source instanceof LongSetting whole) {
               whole.set(Long.valueOf(Math.round(value)));
            }
         }
      }
   }

   private static final class OpenInMeteor extends ActionSetting {
      private OpenInMeteor(meteordevelopment.meteorclient.systems.modules.Module module) {
         super(
            "Meteor Settings", "Lists, maps and keys of this module are edited in Meteor's own screen", "Open", () -> MeteorAdapter.openMeteorSettings(module)
         );
      }
   }

   private static final class Text extends TextSetting {
      private final StringSetting source;

      private Text(StringSetting source) {
         super(MeteorAdapter.title(source), MeteorAdapter.title(source), source.get() == null ? "" : source.get(), 512);
         this.source = source;
      }

      public String getValue() {
         return this.source.get() == null ? "" : this.source.get();
      }

      @Override
      public void setValue(String value) {
         this.source.set(value == null ? "" : value);
      }
   }
}
