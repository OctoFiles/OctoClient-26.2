package dev.octoclient.module.visuals;

import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.ModuleManager;
import xyz.angames.astolfoclient.client.module.setting.ActionSetting;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ConfigureSetting;
import xyz.angames.astolfoclient.client.module.setting.EnumSetting;
import xyz.angames.astolfoclient.client.module.setting.KeybindSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.MultiSelectSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;

public final class AstolfoModules {
   private static final Set<String> COSMETIC_PARTS = Set.of("wings", "cape");
   private static final Set<String> COLORED_PARTS = Set.of(
      "ambients",
      "blockoutline",
      "chinahat",
      "cubeparticles",
      "dashtrail",
      "fireflies",
      "hitglow",
      "hitesp",
      "jumpcircle",
      "killeffect",
      "lineglyphs",
      "particles",
      "ragdoll",
      "rain",
      "shaderhand",
      "targetesp",
      "trails",
      "trajectories"
   );

   private AstolfoModules() {
   }

   public static List<VisualsModules.Entry> create() {
      List<VisualsModules.Entry> entries = new ArrayList<>();
      ModuleManager manager = AstolfoclientClient.moduleManager;
      if (manager == null) {
         return entries;
      } else {
         for (Module module : manager.getModules()) {
            if (module != null && module.getName() != null) {
               if (COSMETIC_PARTS.contains(module.getName().toLowerCase(Locale.ROOT))) {
                  System.out.println("[OctoClient] Visuals: cosmetic \"" + module.getName() + "\" stays on the Skin page");
               } else {
                  entries.add(new VisualsModules.Entry(new AstolfoModules.Adapter(module), icon(module.getName())));
               }
            }
         }

         System.out.println("[OctoClient] Visuals: " + entries.size() + " Astolfo modules registered");
         return entries;
      }
   }

   private static Item icon(String name) {
      String var1 = name.toLowerCase(Locale.ROOT);

      return switch (var1) {
         case "ambients" -> Items.GLOWSTONE;
         case "aspectratio" -> Items.SPYGLASS;
         case "babyplayer" -> Items.PLAYER_HEAD;
         case "blockoutline" -> Items.STONE;
         case "camerautils" -> Items.ENDER_EYE;
         case "chinahat" -> Items.GOLD_BLOCK;
         case "crosshair" -> Items.TARGET;
         case "cubeparticles" -> Items.AMETHYST_SHARD;
         case "damageindicator" -> Items.REDSTONE;
         case "dashtrail" -> Items.FEATHER;
         case "fireflies" -> Items.GLOWSTONE_DUST;
         case "handposition" -> Items.ITEM_FRAME;
         case "hitglow" -> Items.BLAZE_POWDER;
         case "interface" -> Items.PAINTING;
         case "itemchams" -> Items.DIAMOND;
         case "itemphysics" -> Items.ITEM_FRAME;
         case "killeffect" -> Items.NETHER_STAR;
         case "lineglyphs" -> Items.STRING;
         case "models" -> Items.RABBIT_FOOT;
         case "norender" -> Items.TINTED_GLASS;
         case "particles" -> Items.GLOWSTONE_DUST;
         case "ragdoll" -> Items.ARMOR_STAND;
         case "rain" -> Items.WATER_BUCKET;
         case "shaderhand" -> Items.LEATHER;
         case "swinganimation" -> Items.IRON_SWORD;
         case "trails" -> Items.ENDER_PEARL;
         case "fullbright" -> Items.GLOWSTONE;
         case "jumpcircle" -> Items.SLIME_BALL;
         case "targetesp" -> Items.ENDER_EYE;
         case "hitesp" -> Items.BLAZE_ROD;
         case "trajectories" -> Items.ARROW;
         case "wings" -> Items.ELYTRA;
         case "boykisser" -> Items.PLAYER_HEAD;
         case "autorespawn" -> Items.TOTEM_OF_UNDYING;
         case "coordinat hiding", "coords" -> Items.COMPASS;
         case "nameprotect" -> Items.NAME_TAG;
         case "passwordhider" -> Items.INK_SAC;
         default -> Items.PAPER;
      };
   }

   private static final class Adapter extends VisualsModule {
      private final Module delegate;

      private Adapter(Module delegate) {
         super(delegate.getName(), delegate.getDescription() == null ? "" : delegate.getDescription(), '•');
         this.delegate = delegate;

         for (xyz.angames.astolfoclient.client.module.setting.Setting setting : delegate.getSettings()) {
            this.mirror(setting);
         }

         if (AstolfoModules.COLORED_PARTS.contains(delegate.getName().toLowerCase(Locale.ROOT))) {
            String colorName = "Color";

            for (Setting<?> existing : this.getSettings()) {
               if (colorName.equalsIgnoreCase(existing.getName())) {
                  colorName = "Effect Color";
                  break;
               }
            }

            ColorSetting effectColor = new ColorSetting(colorName, "Colour of this visual effect", -7686920);
            this.addSetting(effectColor);
            VisualColorModule.registerEffectColor(delegate.getName(), effectColor);
         }
      }

      private void mirror(xyz.angames.astolfoclient.client.module.setting.Setting setting) {
         if (setting != null) {
            if (setting instanceof BooleanSetting bool) {
               this.addSetting(new AstolfoModules.Bool(bool));
            } else if (setting instanceof NumberSetting number) {
               this.addSetting(new AstolfoModules.Num(number));
            } else if (setting instanceof EnumSetting<?> enumeration) {
               this.addSetting(new AstolfoModules.EnumMode(enumeration));
            } else if (setting instanceof ModeSetting mode) {
               this.addSetting(new AstolfoModules.Mode(mode));
            } else if (setting instanceof KeybindSetting keybind) {
               this.addSetting(new AstolfoModules.Key(keybind));
            } else if (setting instanceof ActionSetting action) {
               this.addSetting(new dev.octoclient.module.setting.ActionSetting(action.getName(), action.getName(), action.getName(), action::run));
            } else if (setting instanceof ConfigureSetting configure) {
               for (xyz.angames.astolfoclient.client.module.setting.Setting nested : configure.getSubSettings()) {
                  this.mirror(nested);
               }
            } else if (setting instanceof MultiSelectSetting multi) {
               for (BooleanSetting option : multi.getOptions()) {
                  this.addSetting(new AstolfoModules.Bool(option));
               }
            }
         }
      }

      @Override
      public boolean isEnabled() {
         return this.delegate.isEnabled();
      }

      @Override
      public void setEnabled(boolean enabled) {
         this.delegate.setEnabled(enabled);
      }

      @Override
      public void toggle() {
         this.delegate.toggle();
      }
   }

   private static final class Bool extends dev.octoclient.module.setting.BooleanSetting {
      private final BooleanSetting source;

      private Bool(BooleanSetting source) {
         super(source.getName(), source.getName(), source.get());
         this.source = source;
      }

      public Boolean getValue() {
         return this.source.get();
      }

      public void setValue(Boolean value) {
         this.source.set(Boolean.TRUE.equals(value));
      }
   }

   private static final class EnumMode extends dev.octoclient.module.setting.ModeSetting {
      private final EnumSetting<?> source;

      private EnumMode(EnumSetting<?> source) {
         super(source.getName(), source.getName(), source.getValue().name(), names(source));
         this.source = source;
      }

      private static List<String> names(EnumSetting<?> source) {
         // $VF: Couldn't be decompiled
         // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
         // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:503)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:339)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:339)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.getCastedExprent(ExprProcessor.java:966)
         //   at org.jetbrains.java.decompiler.modules.decompiler.exps.ExitExprent.toJava(ExitExprent.java:86)
         //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.listToJava(ExprProcessor.java:895)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.BasicBlockStatement.toJava(BasicBlockStatement.java:90)
         //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
         //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
         //
         // Bytecode:
         // 00: aload 0
         // 01: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getValues ()[Ljava/lang/Enum;
         // 04: invokestatic java/util/Arrays.stream ([Ljava/lang/Object;)Ljava/util/stream/Stream;
         // 07: invokedynamic apply ()Ljava/util/function/Function; bsm=java/lang/invoke/LambdaMetafactory.metafactory (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite; args=[ (Ljava/lang/Object;)Ljava/lang/Object;, dev/octoclient/module/visuals/AstolfoModules$EnumMode.lambda$names$0 (Ljava/lang/Enum;)Ljava/lang/String;, (Ljava/lang/Enum;)Ljava/lang/String; ]
         // 0c: invokeinterface java/util/stream/Stream.map (Ljava/util/function/Function;)Ljava/util/stream/Stream; 2
         // 11: invokeinterface java/util/stream/Stream.toList ()Ljava/util/List; 1
         // 16: areturn
      }

      public String getValue() {
         return this.source.getValue().name();
      }

      public void setValue(String value) {
         this.source.setByName(value);
      }
   }

   private static final class Key extends dev.octoclient.module.setting.KeybindSetting {
      private final KeybindSetting source;

      private Key(KeybindSetting source) {
         super(source.getName(), source.getName(), source.getKey());
         this.source = source;
      }

      public Integer getValue() {
         return this.source.getKey();
      }

      public void setValue(Integer value) {
         this.source.setKey(value == null ? 0 : value);
      }
   }

   private static final class Mode extends dev.octoclient.module.setting.ModeSetting {
      private final ModeSetting source;

      private Mode(ModeSetting source) {
         super(source.getName(), source.getName(), source.get(), source.getModes());
         this.source = source;
      }

      public String getValue() {
         return this.source.get();
      }

      public void setValue(String value) {
         this.source.set(value);
      }
   }

   private static final class Num extends dev.octoclient.module.setting.NumberSetting {
      private final NumberSetting source;

      private Num(NumberSetting source) {
         super(source.getName(), source.getName(), source.get(), source.getMin(), source.getMax(), source.getIncrement());
         this.source = source;
      }

      public Double getValue() {
         return this.source.get();
      }

      public void setValue(Double value) {
         this.source.set(value == null ? this.source.get() : value);
      }
   }
}
