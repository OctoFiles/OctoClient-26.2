package xyz.angames.astolfoclient.client.gui.clickgui;

import com.google.common.base.Supplier;
import dev.sxmurxy.mre.builders.Builder;
import dev.sxmurxy.mre.builders.states.QuadColorState;
import dev.sxmurxy.mre.builders.states.QuadRadiusState;
import dev.sxmurxy.mre.builders.states.SizeState;
import dev.sxmurxy.mre.msdf.MsdfFont;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.setting.ActionSetting;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ConfigureSetting;
import xyz.angames.astolfoclient.client.module.setting.EnumSetting;
import xyz.angames.astolfoclient.client.module.setting.KeybindSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.MultiSelectSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;
import xyz.angames.astolfoclient.client.module.setting.Setting;
import xyz.angames.astolfoclient.client.render.GuiTransforms;
import xyz.angames.astolfoclient.client.util.ModSounds;

@Environment(EnvType.CLIENT)
public class UniversalSettingsPanel {
   private final Module module;
   private final List<Object> rows = new ArrayList<>();
   private static final float SLIDER_H = 23.0F;
   private static final float BOOL_H = 18.0F;
   private static final float MODE_H = 22.0F;
   private static final float MODE_ITEM_H = 15.0F;
   private static final float KEYBIND_H = 20.0F;
   private static final float ACTION_H = 22.0F;
   private static final Color C_LABEL_OFF = new Color(145, 145, 160, 255);
   private static final Color C_LABEL_ON = new Color(255, 255, 255, 255);
   private static final Color C_TRACK_BG = new Color(14, 14, 18, 255);
   private static final Color C_BOX_BG = new Color(10, 10, 14, 255);
   private static final Color C_SWITCH_OFF = new Color(20, 20, 26, 255);
   private static final Color C_POPUP_BG = new Color(6, 6, 8, 250);
   private static final Supplier<MsdfFont> MEDIUM_FONT = ClickGuiIcons.MEDIUM_FONT;
   private int draggingSlider = -1;
   private boolean isListening = false;
   private KeybindSetting listeningSetting = null;
   private final Map<BooleanSetting, Float> boolAnimMap = new HashMap<>();
   private final Map<NumberSetting, Float> sliderRatioAnimMap = new HashMap<>();
   private final Map<NumberSetting, Float> sliderHoverAnimMap = new HashMap<>();
   private final Map<ActionSetting, Float> actionHoverMap = new HashMap<>();

   public UniversalSettingsPanel(Module module) {
      this.module = module;
   }

   public void updateRows() {
      this.rows.clear();

      for (Setting baseSetting : this.module.getSettings()) {
         if (baseSetting != null && baseSetting.isVisible()) {
            this.rows.add(baseSetting);
         }
      }
   }

   public boolean hasSettings() {
      for (Object row : this.rows) {
         if (row instanceof Setting) {
            return true;
         }
      }

      return false;
   }

   public float getTotalHeight() {
      if (this.rows.isEmpty()) {
         return 0.0F;
      } else {
         float h = 4.0F;

         for (Object r : this.rows) {
            h += this.rowH(r);
         }

         return h + 4.0F;
      }
   }

   public void render(GuiGraphicsExtractor context, float x, float y, float width, float alpha, int mouseX, int mouseY, float deltaTime) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:261)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:141)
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
      // 000: fload 5
      // 002: ldc 0.05
      // 004: fcmpg
      // 005: ifle 2d1
      // 008: aload 0
      // 009: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 00c: invokeinterface java/util/List.isEmpty ()Z 1
      // 011: ifne 2d1
      // 014: aload 1
      // 015: invokevirtual net/minecraft/client/gui/GuiGraphicsExtractor.pose ()Lorg/joml/Matrix3x2fStack;
      // 018: invokestatic xyz/angames/astolfoclient/client/render/GuiTransforms.matrix (Lorg/joml/Matrix3x2fc;)Lorg/joml/Matrix4f;
      // 01b: astore 9
      // 01d: new java/awt/Color
      // 020: dup
      // 021: lconst_0
      // 022: invokestatic xyz/angames/astolfoclient/client/config/ThemeManager.getThemedColor (J)I
      // 025: invokespecial java/awt/Color.<init> (I)V
      // 028: astore 10
      // 02a: aload 0
      // 02b: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 02e: invokeinterface java/util/List.iterator ()Ljava/util/Iterator; 1
      // 033: astore 11
      // 035: aload 11
      // 037: invokeinterface java/util/Iterator.hasNext ()Z 1
      // 03c: ifeq 0a2
      // 03f: aload 11
      // 041: invokeinterface java/util/Iterator.next ()Ljava/lang/Object; 1
      // 046: astore 12
      // 048: aload 12
      // 04a: instanceof xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 04d: ifeq 09f
      // 050: aload 12
      // 052: checkcast xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 055: astore 13
      // 057: aload 0
      // 058: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.boolAnimMap Ljava/util/Map;
      // 05b: aload 13
      // 05d: aload 13
      // 05f: invokevirtual xyz/angames/astolfoclient/client/module/setting/BooleanSetting.get ()Z
      // 062: ifeq 069
      // 065: fconst_1
      // 066: goto 06a
      // 069: fconst_0
      // 06a: invokestatic java/lang/Float.valueOf (F)Ljava/lang/Float;
      // 06d: invokeinterface java/util/Map.getOrDefault (Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object; 3
      // 072: checkcast java/lang/Float
      // 075: invokevirtual java/lang/Float.floatValue ()F
      // 078: fstore 14
      // 07a: aload 0
      // 07b: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.boolAnimMap Ljava/util/Map;
      // 07e: aload 13
      // 080: fload 14
      // 082: aload 13
      // 084: invokevirtual xyz/angames/astolfoclient/client/module/setting/BooleanSetting.get ()Z
      // 087: ifeq 08e
      // 08a: fconst_1
      // 08b: goto 08f
      // 08e: fconst_0
      // 08f: ldc 18.0
      // 091: fload 8
      // 093: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.animate (FFFF)F
      // 096: invokestatic java/lang/Float.valueOf (F)Ljava/lang/Float;
      // 099: invokeinterface java/util/Map.put (Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object; 3
      // 09e: pop
      // 09f: goto 035
      // 0a2: invokestatic dev/sxmurxy/mre/builders/Builder.rectangle ()Ldev/sxmurxy/mre/builders/impl/RectangleBuilder;
      // 0a5: new dev/sxmurxy/mre/builders/states/SizeState
      // 0a8: dup
      // 0a9: fload 4
      // 0ab: ldc 20.0
      // 0ad: fsub
      // 0ae: fconst_1
      // 0af: invokespecial dev/sxmurxy/mre/builders/states/SizeState.<init> (FF)V
      // 0b2: invokevirtual dev/sxmurxy/mre/builders/impl/RectangleBuilder.size (Ldev/sxmurxy/mre/builders/states/SizeState;)Ldev/sxmurxy/mre/builders/impl/RectangleBuilder;
      // 0b5: new dev/sxmurxy/mre/builders/states/QuadRadiusState
      // 0b8: dup
      // 0b9: fconst_0
      // 0ba: invokespecial dev/sxmurxy/mre/builders/states/QuadRadiusState.<init> (F)V
      // 0bd: invokevirtual dev/sxmurxy/mre/builders/impl/RectangleBuilder.radius (Ldev/sxmurxy/mre/builders/states/QuadRadiusState;)Ldev/sxmurxy/mre/builders/impl/RectangleBuilder;
      // 0c0: new dev/sxmurxy/mre/builders/states/QuadColorState
      // 0c3: dup
      // 0c4: new java/awt/Color
      // 0c7: dup
      // 0c8: bipush 24
      // 0ca: bipush 24
      // 0cc: bipush 32
      // 0ce: invokespecial java/awt/Color.<init> (III)V
      // 0d1: fload 5
      // 0d3: ldc 0.8
      // 0d5: fmul
      // 0d6: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.withAlpha (Ljava/awt/Color;F)Ljava/awt/Color;
      // 0d9: invokespecial dev/sxmurxy/mre/builders/states/QuadColorState.<init> (Ljava/awt/Color;)V
      // 0dc: invokevirtual dev/sxmurxy/mre/builders/impl/RectangleBuilder.color (Ldev/sxmurxy/mre/builders/states/QuadColorState;)Ldev/sxmurxy/mre/builders/impl/RectangleBuilder;
      // 0df: invokevirtual dev/sxmurxy/mre/builders/impl/RectangleBuilder.build ()Ljava/lang/Object;
      // 0e2: checkcast dev/sxmurxy/mre/renderers/impl/BuiltRectangle
      // 0e5: aload 9
      // 0e7: fload 2
      // 0e8: ldc 10.0
      // 0ea: fadd
      // 0eb: fload 3
      // 0ec: fconst_1
      // 0ed: fadd
      // 0ee: invokevirtual dev/sxmurxy/mre/renderers/impl/BuiltRectangle.render (Lorg/joml/Matrix4f;FF)V
      // 0f1: fload 3
      // 0f2: ldc 5.0
      // 0f4: fadd
      // 0f5: fstore 11
      // 0f7: bipush 0
      // 0f8: istore 12
      // 0fa: iload 12
      // 0fc: aload 0
      // 0fd: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 100: invokeinterface java/util/List.size ()I 1
      // 105: if_icmpge 2d1
      // 108: aload 0
      // 109: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 10c: iload 12
      // 10e: invokeinterface java/util/List.get (I)Ljava/lang/Object; 2
      // 113: astore 13
      // 115: aload 13
      // 117: instanceof xyz/angames/astolfoclient/client/module/setting/NumberSetting
      // 11a: ifeq 14c
      // 11d: aload 13
      // 11f: checkcast xyz/angames/astolfoclient/client/module/setting/NumberSetting
      // 122: astore 14
      // 124: aload 0
      // 125: aload 9
      // 127: fload 11
      // 129: aload 14
      // 12b: aload 10
      // 12d: fload 2
      // 12e: fload 4
      // 130: fload 5
      // 132: iload 6
      // 134: iload 7
      // 136: fload 8
      // 138: iload 12
      // 13a: aload 0
      // 13b: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.draggingSlider I
      // 13e: if_icmpne 145
      // 141: bipush 1
      // 142: goto 146
      // 145: bipush 0
      // 146: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderSlider (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/NumberSetting;Ljava/awt/Color;FFFIIFZ)V
      // 149: goto 2c0
      // 14c: aload 13
      // 14e: instanceof xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 151: ifeq 175
      // 154: aload 13
      // 156: checkcast xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 159: astore 15
      // 15b: aload 0
      // 15c: aload 9
      // 15e: fload 11
      // 160: aload 15
      // 162: aload 10
      // 164: fload 2
      // 165: fload 4
      // 167: fload 5
      // 169: iload 6
      // 16b: iload 7
      // 16d: fload 8
      // 16f: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderBool (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/BooleanSetting;Ljava/awt/Color;FFFIIF)V
      // 172: goto 2c0
      // 175: aload 13
      // 177: instanceof xyz/angames/astolfoclient/client/module/setting/ModeSetting
      // 17a: ifeq 1ad
      // 17d: aload 13
      // 17f: checkcast xyz/angames/astolfoclient/client/module/setting/ModeSetting
      // 182: astore 16
      // 184: aload 0
      // 185: aload 9
      // 187: fload 11
      // 189: aload 16
      // 18b: aload 16
      // 18d: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.getName ()Ljava/lang/String;
      // 190: aload 16
      // 192: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.get ()Ljava/lang/String;
      // 195: aload 16
      // 197: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.getModes ()Ljava/util/List;
      // 19a: aload 10
      // 19c: fload 2
      // 19d: fload 4
      // 19f: fload 5
      // 1a1: iload 6
      // 1a3: iload 7
      // 1a5: fload 8
      // 1a7: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderMode (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/Setting;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/awt/Color;FFFIIF)V
      // 1aa: goto 2c0
      // 1ad: aload 13
      // 1af: instanceof xyz/angames/astolfoclient/client/module/setting/EnumSetting
      // 1b2: ifeq 1bf
      // 1b5: aload 13
      // 1b7: checkcast xyz/angames/astolfoclient/client/module/setting/EnumSetting
      // 1ba: astore 17
      // 1bc: goto 261
      // 1bf: aload 13
      // 1c1: instanceof xyz/angames/astolfoclient/client/module/setting/KeybindSetting
      // 1c4: ifeq 1e6
      // 1c7: aload 13
      // 1c9: checkcast xyz/angames/astolfoclient/client/module/setting/KeybindSetting
      // 1cc: astore 18
      // 1ce: aload 0
      // 1cf: aload 9
      // 1d1: fload 11
      // 1d3: aload 18
      // 1d5: aload 10
      // 1d7: fload 2
      // 1d8: fload 4
      // 1da: fload 5
      // 1dc: iload 6
      // 1de: iload 7
      // 1e0: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderKeybind (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/KeybindSetting;Ljava/awt/Color;FFFII)V
      // 1e3: goto 25e
      // 1e6: aload 13
      // 1e8: instanceof xyz/angames/astolfoclient/client/module/setting/ActionSetting
      // 1eb: ifeq 20f
      // 1ee: aload 13
      // 1f0: checkcast xyz/angames/astolfoclient/client/module/setting/ActionSetting
      // 1f3: astore 19
      // 1f5: aload 0
      // 1f6: aload 9
      // 1f8: fload 11
      // 1fa: aload 19
      // 1fc: aload 10
      // 1fe: fload 2
      // 1ff: fload 4
      // 201: fload 5
      // 203: iload 6
      // 205: iload 7
      // 207: fload 8
      // 209: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderAction (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/ActionSetting;Ljava/awt/Color;FFFIIF)V
      // 20c: goto 25e
      // 20f: aload 13
      // 211: instanceof xyz/angames/astolfoclient/client/module/setting/ConfigureSetting
      // 214: ifeq 238
      // 217: aload 13
      // 219: checkcast xyz/angames/astolfoclient/client/module/setting/ConfigureSetting
      // 21c: astore 20
      // 21e: aload 0
      // 21f: aload 9
      // 221: fload 11
      // 223: aload 20
      // 225: aload 10
      // 227: fload 2
      // 228: fload 4
      // 22a: fload 5
      // 22c: iload 6
      // 22e: iload 7
      // 230: fload 8
      // 232: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderConfigure (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/ConfigureSetting;Ljava/awt/Color;FFFIIF)V
      // 235: goto 25e
      // 238: aload 13
      // 23a: instanceof xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting
      // 23d: ifeq 25e
      // 240: aload 13
      // 242: checkcast xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting
      // 245: astore 21
      // 247: aload 0
      // 248: aload 9
      // 24a: fload 11
      // 24c: aload 21
      // 24e: aload 10
      // 250: fload 2
      // 251: fload 4
      // 253: fload 5
      // 255: iload 6
      // 257: iload 7
      // 259: fload 8
      // 25b: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderMultiSelect (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/MultiSelectSetting;Ljava/awt/Color;FFFIIF)V
      // 25e: goto 2c0
      // 261: new java/util/ArrayList
      // 264: dup
      // 265: invokespecial java/util/ArrayList.<init> ()V
      // 268: astore 18
      // 26a: aload 17
      // 26c: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getValues ()[Ljava/lang/Enum;
      // 26f: astore 19
      // 271: aload 19
      // 273: arraylength
      // 274: istore 20
      // 276: bipush 0
      // 277: istore 21
      // 279: iload 21
      // 27b: iload 20
      // 27d: if_icmpge 29a
      // 280: aload 19
      // 282: iload 21
      // 284: aaload
      // 285: astore 22
      // 287: aload 18
      // 289: aload 22
      // 28b: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
      // 28e: invokeinterface java/util/List.add (Ljava/lang/Object;)Z 2
      // 293: pop
      // 294: iinc 21 1
      // 297: goto 279
      // 29a: aload 0
      // 29b: aload 9
      // 29d: fload 11
      // 29f: aload 17
      // 2a1: aload 17
      // 2a3: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getName ()Ljava/lang/String;
      // 2a6: aload 17
      // 2a8: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getValue ()Ljava/lang/Enum;
      // 2ab: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
      // 2ae: aload 18
      // 2b0: aload 10
      // 2b2: fload 2
      // 2b3: fload 4
      // 2b5: fload 5
      // 2b7: iload 6
      // 2b9: iload 7
      // 2bb: fload 8
      // 2bd: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.renderMode (Lorg/joml/Matrix4f;FLxyz/angames/astolfoclient/client/module/setting/Setting;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/awt/Color;FFFIIF)V
      // 2c0: fload 11
      // 2c2: aload 0
      // 2c3: aload 13
      // 2c5: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rowH (Ljava/lang/Object;)F
      // 2c8: fadd
      // 2c9: fstore 11
      // 2cb: iinc 12 1
      // 2ce: goto 0fa
      // 2d1: return
   }

   private void renderSlider(
      Matrix4f mx, float rowY, NumberSetting ns, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY, float deltaTime, boolean isDragging
   ) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      float val = (float)ns.get();
      float targetRatio = Mth.clamp((val - (float)ns.getMin()) / ((float)ns.getMax() - (float)ns.getMin()), 0.0F, 1.0F);
      float animRatio = this.sliderRatioAnimMap.getOrDefault(ns, targetRatio);
      animRatio = GuiUtils.animate(animRatio, targetRatio, 20.0F, deltaTime);
      this.sliderRatioAnimMap.put(ns, animRatio);
      boolean isHov = isDragging || GuiUtils.isMouseOver((float)mouseX, (float)mouseY, sx, rowY, sw, 23.0F);
      float hovAnim = this.sliderHoverAnimMap.getOrDefault(ns, 0.0F);
      hovAnim = GuiUtils.animate(hovAnim, isHov ? 1.0F : 0.0F, 14.0F, deltaTime);
      this.sliderHoverAnimMap.put(ns, hovAnim);
      String valStr = String.format(ns.getIncrement() > 0.0 && ns.getIncrement() < 1.0 ? "%.2f" : "%.1f", val);
      MsdfFont medFont = (MsdfFont)MEDIUM_FONT.get();
      float textY = rowY + 1.5F;
      Color labelCol = GuiUtils.interpolateColor(C_LABEL_OFF, Color.WHITE, hovAnim * 0.4F);
      this.renderMediumText(mx, ns.getName(), sx, textY, GuiUtils.withAlpha(labelCol, alpha), 8.5F);
      float valW = medFont.getWidth(valStr, 8.5F);
      this.renderMediumText(mx, valStr, sx + sw - valW, textY, GuiUtils.withAlpha(Color.WHITE, alpha), 8.5F);
      float trackY = rowY + 13.5F;
      float trackH = 3.0F;
      Builder.rectangle()
         .size(new SizeState(sw, trackH))
         .radius(new QuadRadiusState(1.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(C_TRACK_BG, alpha)))
         .build()
         .render(mx, sx, trackY);
      if (animRatio > 0.001F) {
         Builder.rectangle()
            .size(new SizeState(sw * animRatio, trackH))
            .radius(new QuadRadiusState(1.5F))
            .color(new QuadColorState(GuiUtils.withAlpha(themeColor, alpha)))
            .build()
            .render(mx, sx, trackY);
      }

      float knobX = sx + sw * animRatio;
      float knobY = trackY + trackH / 2.0F;
      float knobSize = 6.5F + 1.5F * hovAnim;
      Builder.rectangle()
         .size(new SizeState(knobSize, knobSize))
         .radius(new QuadRadiusState(knobSize / 2.0F))
         .color(new QuadColorState(GuiUtils.withAlpha(Color.WHITE, alpha)))
         .build()
         .render(mx, knobX - knobSize / 2.0F, knobY - knobSize / 2.0F);
   }

   private void renderBool(Matrix4f mx, float rowY, BooleanSetting bs, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY, float deltaTime) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      boolean on = bs.get();
      float anim = this.boolAnimMap.getOrDefault(bs, on ? 1.0F : 0.0F);
      anim = GuiUtils.animate(anim, on ? 1.0F : 0.0F, 18.0F, deltaTime);
      this.boolAnimMap.put(bs, anim);
      Color labelColor = GuiUtils.interpolateColor(C_LABEL_OFF, C_LABEL_ON, anim);
      this.renderMediumText(mx, bs.getName(), sx, rowY + 3.5F, GuiUtils.withAlpha(labelColor, alpha), 8.5F);
      float switchW = 18.0F;
      float switchH = 9.0F;
      float switchX = sx + sw - switchW;
      float switchY = rowY + 4.0F;
      Color trackColor = GuiUtils.interpolateColor(C_SWITCH_OFF, themeColor, anim);
      Builder.rectangle()
         .size(new SizeState(switchW, switchH))
         .radius(new QuadRadiusState(4.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(trackColor, alpha)))
         .build()
         .render(mx, switchX, switchY);
      float thumbSize = 7.0F;
      float thumbX = switchX + 1.0F + (switchW - thumbSize - 2.0F) * anim;
      float thumbY = switchY + 1.0F;
      Builder.rectangle()
         .size(new SizeState(thumbSize, thumbSize))
         .radius(new QuadRadiusState(3.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(Color.WHITE, alpha)))
         .build()
         .render(mx, thumbX, thumbY);
   }

   private void renderMode(
      Matrix4f mx,
      float rowY,
      Setting setting,
      String name,
      String cur,
      List<String> modes,
      Color themeColor,
      float x,
      float w,
      float alpha,
      int mouseX,
      int mouseY,
      float deltaTime
   ) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      float boxH = 15.0F;
      MsdfFont medFont = (MsdfFont)MEDIUM_FONT.get();
      this.renderMediumText(mx, name, sx, rowY + 3.5F, GuiUtils.withAlpha(C_LABEL_OFF, alpha), 8.5F);
      boolean isOpen = ModePopupState.isSettingOpen(setting);
      String displayStr = cur + " >";
      float strW = medFont != null ? medFont.getWidth(displayStr, 7.5F) : 30.0F;
      float pillW = Math.max(strW + 10.0F, 38.0F);
      float pillX = sx + sw - pillW;
      float pillY = rowY + 2.5F;
      boolean pillHov = GuiUtils.isMouseOver((float)mouseX, (float)mouseY, pillX, pillY, pillW, boxH);
      Color pillBg = isOpen ? new Color(28, 28, 38, 255) : (pillHov ? new Color(20, 20, 26, 255) : C_BOX_BG);
      Builder.rectangle()
         .size(new SizeState(pillW, boxH))
         .radius(new QuadRadiusState(3.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(pillBg, alpha)))
         .build()
         .render(mx, pillX, pillY);
      Color textColor = isOpen ? themeColor : (pillHov ? themeColor : new Color(220, 220, 235));
      float textX = pillX + (pillW - strW) / 2.0F;
      this.renderMediumText(mx, displayStr, textX, pillY + 3.5F, GuiUtils.withAlpha(textColor, alpha), 7.5F);
   }

   private void renderKeybind(Matrix4f mx, float rowY, KeybindSetting ks, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      float boxH = 15.0F;
      MsdfFont medFont = (MsdfFont)MEDIUM_FONT.get();
      this.renderMediumText(mx, ks.getName(), sx, rowY + 3.5F, GuiUtils.withAlpha(C_LABEL_OFF, alpha), 8.5F);
      boolean listening = this.isListening && this.listeningSetting == ks;
      String cur = listening ? "..." : (ks.getKey() == 0 ? "NONE" : ks.getKeyName());
      float curW = medFont.getWidth(cur, 8.0F);
      float pillW = Math.max(curW + 10.0F, 30.0F);
      float pillX = sx + sw - pillW;
      float pillY = rowY + 2.5F;
      boolean hov = GuiUtils.isMouseOver((float)mouseX, (float)mouseY, pillX, pillY, pillW, boxH);
      Color pillBg = listening ? new Color(50, 25, 20, 255) : (hov ? new Color(24, 24, 32, 255) : C_BOX_BG);
      Color textColor = listening ? new Color(255, 200, 80) : Color.WHITE;
      Builder.rectangle()
         .size(new SizeState(pillW, boxH))
         .radius(new QuadRadiusState(3.0F))
         .color(new QuadColorState(GuiUtils.withAlpha(pillBg, alpha)))
         .build()
         .render(mx, pillX, pillY);
      float textX = pillX + (pillW - curW) / 2.0F;
      this.renderMediumText(mx, cur, textX, pillY + 3.5F, GuiUtils.withAlpha(textColor, alpha), 8.0F);
   }

   private void renderAction(
      Matrix4f mx, float rowY, ActionSetting as, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY, float deltaTime
   ) {
      float bx = x + 10.0F;
      float bw = w - 20.0F;
      float bh = 18.0F;
      boolean hov = GuiUtils.isMouseOver((float)mouseX, (float)mouseY, bx, rowY + 2.0F, bw, bh);
      float hovA = this.actionHoverMap.getOrDefault(as, 0.0F);
      hovA = GuiUtils.animate(hovA, hov ? 1.0F : 0.0F, 15.0F, deltaTime);
      this.actionHoverMap.put(as, hovA);
      Color btnBg = GuiUtils.interpolateColor(C_BOX_BG, new Color(26, 26, 36), hovA);
      Builder.rectangle()
         .size(new SizeState(bw, bh))
         .radius(new QuadRadiusState(4.0F))
         .color(new QuadColorState(GuiUtils.withAlpha(btnBg, alpha)))
         .build()
         .render(mx, bx, rowY + 2.0F);
      String label = as.getName();
      float tw = ((MsdfFont)MEDIUM_FONT.get()).getWidth(label, 8.5F);
      float tx = bx + (bw - tw) / 2.0F;
      this.renderMediumText(mx, label, tx, rowY + 5.5F, GuiUtils.withAlpha(Color.WHITE, alpha), 8.5F);
   }

   private void renderConfigure(
      Matrix4f mx, float rowY, ConfigureSetting cs, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY, float deltaTime
   ) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      float boxH = 15.0F;
      MsdfFont medFont = (MsdfFont)MEDIUM_FONT.get();
      this.renderMediumText(mx, cs.getName(), sx, rowY + 3.5F, GuiUtils.withAlpha(C_LABEL_OFF, alpha), 8.5F);
      boolean isOpen = SubSettingsPopupState.isSettingOpen(cs);
      String displayStr = cs.getButtonText() + " >";
      float strW = medFont != null ? medFont.getWidth(displayStr, 7.5F) : 38.0F;
      float pillW = Math.max(strW + 10.0F, 44.0F);
      float pillX = sx + sw - pillW;
      float pillY = rowY + 2.5F;
      boolean pillHov = GuiUtils.isMouseOver((float)mouseX, (float)mouseY, pillX, pillY, pillW, boxH);
      Color pillBg = isOpen ? new Color(28, 28, 38, 255) : (pillHov ? new Color(20, 20, 26, 255) : C_BOX_BG);
      Builder.rectangle()
         .size(new SizeState(pillW, boxH))
         .radius(new QuadRadiusState(3.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(pillBg, alpha)))
         .build()
         .render(mx, pillX, pillY);
      Color textColor = isOpen ? themeColor : (pillHov ? themeColor : new Color(220, 220, 235));
      float textX = pillX + (pillW - strW) / 2.0F;
      this.renderMediumText(mx, displayStr, textX, pillY + 3.5F, GuiUtils.withAlpha(textColor, alpha), 7.5F);
   }

   private void renderMultiSelect(
      Matrix4f mx, float rowY, MultiSelectSetting mss, Color themeColor, float x, float w, float alpha, int mouseX, int mouseY, float deltaTime
   ) {
      float sx = x + 10.0F;
      float sw = w - 20.0F;
      float boxH = 15.0F;
      MsdfFont medFont = (MsdfFont)MEDIUM_FONT.get();
      this.renderMediumText(mx, mss.getName(), sx, rowY + 3.5F, GuiUtils.withAlpha(C_LABEL_OFF, alpha), 8.5F);
      boolean isOpen = MultiSelectPopupState.isSettingOpen(mss);
      String displayStr = mss.getButtonText() + " >";
      float strW = medFont != null ? medFont.getWidth(displayStr, 7.5F) : 38.0F;
      float pillW = Math.max(strW + 10.0F, 42.0F);
      float pillX = sx + sw - pillW;
      float pillY = rowY + 2.5F;
      boolean pillHov = GuiUtils.isMouseOver((float)mouseX, (float)mouseY, pillX, pillY, pillW, boxH);
      Color pillBg = isOpen ? new Color(28, 28, 38, 255) : (pillHov ? new Color(20, 20, 26, 255) : C_BOX_BG);
      Builder.rectangle()
         .size(new SizeState(pillW, boxH))
         .radius(new QuadRadiusState(3.5F))
         .color(new QuadColorState(GuiUtils.withAlpha(pillBg, alpha)))
         .build()
         .render(mx, pillX, pillY);
      Color textColor = isOpen ? themeColor : (pillHov ? themeColor : new Color(220, 220, 235));
      float textX = pillX + (pillW - strW) / 2.0F;
      this.renderMediumText(mx, displayStr, textX, pillY + 3.5F, GuiUtils.withAlpha(textColor, alpha), 7.5F);
   }

   private void renderMediumText(Matrix4f matrix, String text, float tx, float ty, Color color, float size) {
      if (text != null && !text.isEmpty() && color.getAlpha() > 4) {
         try {
            Builder.text().font((MsdfFont)MEDIUM_FONT.get()).text(text).color(color).size(size).build().render(matrix, tx, ty);
         } catch (Exception var8) {
         }
      }
   }

   public boolean mouseClicked(double mx, double my, int button, float startX, float startY, float w) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:146)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.DoStatement.toJava(DoStatement.java:141)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:261)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
      //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
      //
      // Bytecode:
      // 000: aload 0
      // 001: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.isListening Z
      // 004: ifeq 027
      // 007: aload 0
      // 008: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.listeningSetting Lxyz/angames/astolfoclient/client/module/setting/KeybindSetting;
      // 00b: ifnull 01b
      // 00e: aload 0
      // 00f: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.listeningSetting Lxyz/angames/astolfoclient/client/module/setting/KeybindSetting;
      // 012: iload 5
      // 014: bipush 100
      // 016: iadd
      // 017: ineg
      // 018: invokevirtual xyz/angames/astolfoclient/client/module/setting/KeybindSetting.setKey (I)V
      // 01b: aload 0
      // 01c: bipush 0
      // 01d: putfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.isListening Z
      // 020: aload 0
      // 021: aconst_null
      // 022: putfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.listeningSetting Lxyz/angames/astolfoclient/client/module/setting/KeybindSetting;
      // 025: bipush 1
      // 026: ireturn
      // 027: fload 7
      // 029: ldc 5.0
      // 02b: fadd
      // 02c: fstore 9
      // 02e: bipush 0
      // 02f: istore 10
      // 031: iload 10
      // 033: aload 0
      // 034: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 037: invokeinterface java/util/List.size ()I 1
      // 03c: if_icmpge 3fd
      // 03f: aload 0
      // 040: getfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rows Ljava/util/List;
      // 043: iload 10
      // 045: invokeinterface java/util/List.get (I)Ljava/lang/Object; 2
      // 04a: astore 11
      // 04c: aload 0
      // 04d: aload 11
      // 04f: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.rowH (Ljava/lang/Object;)F
      // 052: fstore 12
      // 054: aload 11
      // 056: instanceof xyz/angames/astolfoclient/client/module/setting/NumberSetting
      // 059: ifeq 08f
      // 05c: aload 11
      // 05e: checkcast xyz/angames/astolfoclient/client/module/setting/NumberSetting
      // 061: astore 13
      // 063: dload 1
      // 064: d2f
      // 065: dload 3
      // 066: d2f
      // 067: fload 6
      // 069: ldc 10.0
      // 06b: fadd
      // 06c: fload 9
      // 06e: fload 8
      // 070: ldc 20.0
      // 072: fsub
      // 073: ldc_w 23.0
      // 076: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 079: ifeq 3f0
      // 07c: aload 0
      // 07d: iload 10
      // 07f: putfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.draggingSlider I
      // 082: aload 0
      // 083: dload 1
      // 084: fload 6
      // 086: fload 8
      // 088: aload 13
      // 08a: invokevirtual xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.applySlider (DFFLxyz/angames/astolfoclient/client/module/setting/NumberSetting;)V
      // 08d: bipush 1
      // 08e: ireturn
      // 08f: aload 11
      // 091: instanceof xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 094: ifeq 0bd
      // 097: aload 11
      // 099: checkcast xyz/angames/astolfoclient/client/module/setting/BooleanSetting
      // 09c: astore 14
      // 09e: dload 1
      // 09f: d2f
      // 0a0: dload 3
      // 0a1: d2f
      // 0a2: fload 6
      // 0a4: ldc 10.0
      // 0a6: fadd
      // 0a7: fload 9
      // 0a9: fload 8
      // 0ab: ldc 20.0
      // 0ad: fsub
      // 0ae: ldc 18.0
      // 0b0: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 0b3: ifeq 3f0
      // 0b6: aload 14
      // 0b8: invokevirtual xyz/angames/astolfoclient/client/module/setting/BooleanSetting.toggle ()V
      // 0bb: bipush 1
      // 0bc: ireturn
      // 0bd: aload 11
      // 0bf: instanceof xyz/angames/astolfoclient/client/module/setting/ModeSetting
      // 0c2: ifeq 15e
      // 0c5: aload 11
      // 0c7: checkcast xyz/angames/astolfoclient/client/module/setting/ModeSetting
      // 0ca: astore 15
      // 0cc: fload 6
      // 0ce: ldc 10.0
      // 0d0: fadd
      // 0d1: fstore 21
      // 0d3: fload 8
      // 0d5: ldc 20.0
      // 0d7: fsub
      // 0d8: fstore 22
      // 0da: aload 15
      // 0dc: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.get ()Ljava/lang/String;
      // 0df: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "\u0001 >" ]
      // 0e4: astore 23
      // 0e6: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 0e9: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 0ee: ifnull 107
      // 0f1: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 0f4: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 0f9: checkcast dev/sxmurxy/mre/msdf/MsdfFont
      // 0fc: aload 23
      // 0fe: ldc_w 7.5
      // 101: invokevirtual dev/sxmurxy/mre/msdf/MsdfFont.getWidth (Ljava/lang/String;F)F
      // 104: goto 10a
      // 107: ldc_w 30.0
      // 10a: fstore 24
      // 10c: fload 24
      // 10e: ldc 10.0
      // 110: fadd
      // 111: ldc_w 38.0
      // 114: invokestatic java/lang/Math.max (FF)F
      // 117: fstore 25
      // 119: fload 21
      // 11b: fload 22
      // 11d: fadd
      // 11e: fload 25
      // 120: fsub
      // 121: fstore 26
      // 123: dload 1
      // 124: d2f
      // 125: dload 3
      // 126: d2f
      // 127: fload 26
      // 129: fload 9
      // 12b: ldc_w 2.5
      // 12e: fadd
      // 12f: fload 25
      // 131: ldc_w 15.0
      // 134: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 137: ifeq 15b
      // 13a: invokestatic xyz/angames/astolfoclient/client/util/ModSounds.playModeOpen ()V
      // 13d: aload 15
      // 13f: aload 15
      // 141: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.getName ()Ljava/lang/String;
      // 144: aload 15
      // 146: invokevirtual xyz/angames/astolfoclient/client/module/setting/ModeSetting.getModes ()Ljava/util/List;
      // 149: fload 26
      // 14b: fload 9
      // 14d: ldc_w 2.5
      // 150: fadd
      // 151: fload 25
      // 153: ldc_w 15.0
      // 156: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/ModePopupState.open (Lxyz/angames/astolfoclient/client/module/setting/Setting;Ljava/lang/String;Ljava/util/List;FFFF)V
      // 159: bipush 1
      // 15a: ireturn
      // 15b: goto 3f0
      // 15e: aload 11
      // 160: instanceof xyz/angames/astolfoclient/client/module/setting/EnumSetting
      // 163: ifeq 238
      // 166: aload 11
      // 168: checkcast xyz/angames/astolfoclient/client/module/setting/EnumSetting
      // 16b: astore 16
      // 16d: fload 6
      // 16f: ldc 10.0
      // 171: fadd
      // 172: fstore 21
      // 174: fload 8
      // 176: ldc 20.0
      // 178: fsub
      // 179: fstore 22
      // 17b: aload 16
      // 17d: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getValue ()Ljava/lang/Enum;
      // 180: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
      // 183: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "\u0001 >" ]
      // 188: astore 23
      // 18a: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 18d: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 192: ifnull 1ab
      // 195: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 198: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 19d: checkcast dev/sxmurxy/mre/msdf/MsdfFont
      // 1a0: aload 23
      // 1a2: ldc_w 7.5
      // 1a5: invokevirtual dev/sxmurxy/mre/msdf/MsdfFont.getWidth (Ljava/lang/String;F)F
      // 1a8: goto 1ae
      // 1ab: ldc_w 30.0
      // 1ae: fstore 24
      // 1b0: fload 24
      // 1b2: ldc 10.0
      // 1b4: fadd
      // 1b5: ldc_w 38.0
      // 1b8: invokestatic java/lang/Math.max (FF)F
      // 1bb: fstore 25
      // 1bd: fload 21
      // 1bf: fload 22
      // 1c1: fadd
      // 1c2: fload 25
      // 1c4: fsub
      // 1c5: fstore 26
      // 1c7: dload 1
      // 1c8: d2f
      // 1c9: dload 3
      // 1ca: d2f
      // 1cb: fload 26
      // 1cd: fload 9
      // 1cf: ldc_w 2.5
      // 1d2: fadd
      // 1d3: fload 25
      // 1d5: ldc_w 15.0
      // 1d8: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 1db: ifeq 235
      // 1de: new java/util/ArrayList
      // 1e1: dup
      // 1e2: invokespecial java/util/ArrayList.<init> ()V
      // 1e5: astore 27
      // 1e7: aload 16
      // 1e9: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getValues ()[Ljava/lang/Enum;
      // 1ec: astore 28
      // 1ee: aload 28
      // 1f0: arraylength
      // 1f1: istore 29
      // 1f3: bipush 0
      // 1f4: istore 30
      // 1f6: iload 30
      // 1f8: iload 29
      // 1fa: if_icmpge 217
      // 1fd: aload 28
      // 1ff: iload 30
      // 201: aaload
      // 202: astore 31
      // 204: aload 27
      // 206: aload 31
      // 208: invokevirtual java/lang/Enum.name ()Ljava/lang/String;
      // 20b: invokeinterface java/util/List.add (Ljava/lang/Object;)Z 2
      // 210: pop
      // 211: iinc 30 1
      // 214: goto 1f6
      // 217: invokestatic xyz/angames/astolfoclient/client/util/ModSounds.playModeOpen ()V
      // 21a: aload 16
      // 21c: aload 16
      // 21e: invokevirtual xyz/angames/astolfoclient/client/module/setting/EnumSetting.getName ()Ljava/lang/String;
      // 221: aload 27
      // 223: fload 26
      // 225: fload 9
      // 227: ldc_w 2.5
      // 22a: fadd
      // 22b: fload 25
      // 22d: ldc_w 15.0
      // 230: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/ModePopupState.open (Lxyz/angames/astolfoclient/client/module/setting/Setting;Ljava/lang/String;Ljava/util/List;FFFF)V
      // 233: bipush 1
      // 234: ireturn
      // 235: goto 3f0
      // 238: aload 11
      // 23a: instanceof xyz/angames/astolfoclient/client/module/setting/KeybindSetting
      // 23d: ifeq 281
      // 240: aload 11
      // 242: checkcast xyz/angames/astolfoclient/client/module/setting/KeybindSetting
      // 245: astore 17
      // 247: dload 1
      // 248: d2f
      // 249: dload 3
      // 24a: d2f
      // 24b: fload 6
      // 24d: ldc 10.0
      // 24f: fadd
      // 250: fload 9
      // 252: fload 8
      // 254: ldc 20.0
      // 256: fsub
      // 257: ldc 20.0
      // 259: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 25c: ifeq 3f0
      // 25f: iload 5
      // 261: bipush 1
      // 262: if_icmpeq 279
      // 265: iload 5
      // 267: bipush 2
      // 268: if_icmpeq 279
      // 26b: aload 0
      // 26c: bipush 1
      // 26d: putfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.isListening Z
      // 270: aload 0
      // 271: aload 17
      // 273: putfield xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.listeningSetting Lxyz/angames/astolfoclient/client/module/setting/KeybindSetting;
      // 276: goto 27f
      // 279: aload 17
      // 27b: bipush 0
      // 27c: invokevirtual xyz/angames/astolfoclient/client/module/setting/KeybindSetting.setKey (I)V
      // 27f: bipush 1
      // 280: ireturn
      // 281: aload 11
      // 283: instanceof xyz/angames/astolfoclient/client/module/setting/ActionSetting
      // 286: ifeq 2b1
      // 289: aload 11
      // 28b: checkcast xyz/angames/astolfoclient/client/module/setting/ActionSetting
      // 28e: astore 18
      // 290: dload 1
      // 291: d2f
      // 292: dload 3
      // 293: d2f
      // 294: fload 6
      // 296: ldc 10.0
      // 298: fadd
      // 299: fload 9
      // 29b: fconst_2
      // 29c: fadd
      // 29d: fload 8
      // 29f: ldc 20.0
      // 2a1: fsub
      // 2a2: ldc 18.0
      // 2a4: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 2a7: ifeq 3f0
      // 2aa: aload 18
      // 2ac: invokevirtual xyz/angames/astolfoclient/client/module/setting/ActionSetting.run ()V
      // 2af: bipush 1
      // 2b0: ireturn
      // 2b1: aload 11
      // 2b3: instanceof xyz/angames/astolfoclient/client/module/setting/ConfigureSetting
      // 2b6: ifeq 352
      // 2b9: aload 11
      // 2bb: checkcast xyz/angames/astolfoclient/client/module/setting/ConfigureSetting
      // 2be: astore 19
      // 2c0: fload 6
      // 2c2: ldc 10.0
      // 2c4: fadd
      // 2c5: fstore 21
      // 2c7: fload 8
      // 2c9: ldc 20.0
      // 2cb: fsub
      // 2cc: fstore 22
      // 2ce: aload 19
      // 2d0: invokevirtual xyz/angames/astolfoclient/client/module/setting/ConfigureSetting.getButtonText ()Ljava/lang/String;
      // 2d3: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "\u0001 >" ]
      // 2d8: astore 23
      // 2da: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 2dd: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 2e2: ifnull 2fb
      // 2e5: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 2e8: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 2ed: checkcast dev/sxmurxy/mre/msdf/MsdfFont
      // 2f0: aload 23
      // 2f2: ldc_w 7.5
      // 2f5: invokevirtual dev/sxmurxy/mre/msdf/MsdfFont.getWidth (Ljava/lang/String;F)F
      // 2f8: goto 2fe
      // 2fb: ldc_w 38.0
      // 2fe: fstore 24
      // 300: fload 24
      // 302: ldc 10.0
      // 304: fadd
      // 305: ldc_w 44.0
      // 308: invokestatic java/lang/Math.max (FF)F
      // 30b: fstore 25
      // 30d: fload 21
      // 30f: fload 22
      // 311: fadd
      // 312: fload 25
      // 314: fsub
      // 315: fstore 26
      // 317: dload 1
      // 318: d2f
      // 319: dload 3
      // 31a: d2f
      // 31b: fload 26
      // 31d: fload 9
      // 31f: ldc_w 2.5
      // 322: fadd
      // 323: fload 25
      // 325: ldc_w 15.0
      // 328: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 32b: ifeq 34f
      // 32e: invokestatic xyz/angames/astolfoclient/client/util/ModSounds.playModeOpen ()V
      // 331: aload 19
      // 333: aload 19
      // 335: invokevirtual xyz/angames/astolfoclient/client/module/setting/ConfigureSetting.getName ()Ljava/lang/String;
      // 338: aload 19
      // 33a: invokevirtual xyz/angames/astolfoclient/client/module/setting/ConfigureSetting.getSubSettings ()Ljava/util/List;
      // 33d: fload 26
      // 33f: fload 9
      // 341: ldc_w 2.5
      // 344: fadd
      // 345: fload 25
      // 347: ldc_w 15.0
      // 34a: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/SubSettingsPopupState.open (Lxyz/angames/astolfoclient/client/module/setting/Setting;Ljava/lang/String;Ljava/util/List;FFFF)V
      // 34d: bipush 1
      // 34e: ireturn
      // 34f: goto 3f0
      // 352: aload 11
      // 354: instanceof xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting
      // 357: ifeq 3f0
      // 35a: aload 11
      // 35c: checkcast xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting
      // 35f: astore 20
      // 361: fload 6
      // 363: ldc 10.0
      // 365: fadd
      // 366: fstore 21
      // 368: fload 8
      // 36a: ldc 20.0
      // 36c: fsub
      // 36d: fstore 22
      // 36f: aload 20
      // 371: invokevirtual xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting.getButtonText ()Ljava/lang/String;
      // 374: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "\u0001 >" ]
      // 379: astore 23
      // 37b: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 37e: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 383: ifnull 39c
      // 386: getstatic xyz/angames/astolfoclient/client/gui/clickgui/UniversalSettingsPanel.MEDIUM_FONT Lcom/google/common/base/Supplier;
      // 389: invokeinterface com/google/common/base/Supplier.get ()Ljava/lang/Object; 1
      // 38e: checkcast dev/sxmurxy/mre/msdf/MsdfFont
      // 391: aload 23
      // 393: ldc_w 7.5
      // 396: invokevirtual dev/sxmurxy/mre/msdf/MsdfFont.getWidth (Ljava/lang/String;F)F
      // 399: goto 39f
      // 39c: ldc_w 38.0
      // 39f: fstore 24
      // 3a1: fload 24
      // 3a3: ldc 10.0
      // 3a5: fadd
      // 3a6: ldc_w 42.0
      // 3a9: invokestatic java/lang/Math.max (FF)F
      // 3ac: fstore 25
      // 3ae: fload 21
      // 3b0: fload 22
      // 3b2: fadd
      // 3b3: fload 25
      // 3b5: fsub
      // 3b6: fstore 26
      // 3b8: dload 1
      // 3b9: d2f
      // 3ba: dload 3
      // 3bb: d2f
      // 3bc: fload 26
      // 3be: fload 9
      // 3c0: ldc_w 2.5
      // 3c3: fadd
      // 3c4: fload 25
      // 3c6: ldc_w 15.0
      // 3c9: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/GuiUtils.isMouseOver (FFFFFF)Z
      // 3cc: ifeq 3f0
      // 3cf: invokestatic xyz/angames/astolfoclient/client/util/ModSounds.playModeOpen ()V
      // 3d2: aload 20
      // 3d4: aload 20
      // 3d6: invokevirtual xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting.getName ()Ljava/lang/String;
      // 3d9: aload 20
      // 3db: invokevirtual xyz/angames/astolfoclient/client/module/setting/MultiSelectSetting.getOptions ()Ljava/util/List;
      // 3de: fload 26
      // 3e0: fload 9
      // 3e2: ldc_w 2.5
      // 3e5: fadd
      // 3e6: fload 25
      // 3e8: ldc_w 15.0
      // 3eb: invokestatic xyz/angames/astolfoclient/client/gui/clickgui/MultiSelectPopupState.open (Lxyz/angames/astolfoclient/client/module/setting/MultiSelectSetting;Ljava/lang/String;Ljava/util/List;FFFF)V
      // 3ee: bipush 1
      // 3ef: ireturn
      // 3f0: fload 9
      // 3f2: fload 12
      // 3f4: fadd
      // 3f5: fstore 9
      // 3f7: iinc 10 1
      // 3fa: goto 031
      // 3fd: bipush 0
      // 3fe: ireturn
   }

   public boolean mouseDragged(double mx, double my, float startX, float w) {
      if (this.draggingSlider >= 0 && this.draggingSlider < this.rows.size() && this.rows.get(this.draggingSlider) instanceof NumberSetting ns) {
         this.applySlider(mx, startX, w, ns);
         return true;
      } else {
         return false;
      }
   }

   public void mouseReleased() {
      this.draggingSlider = -1;
   }

   public void keyPressed(int key) {
      if (this.isListening && this.listeningSetting != null) {
         this.listeningSetting.setKey(key != 256 && key != 261 && key != 259 ? key : 0);
         this.isListening = false;
         this.listeningSetting = null;
      }
   }

   private float rowH(Object row) {
      if (row instanceof NumberSetting) {
         return 23.0F;
      } else if (row instanceof BooleanSetting) {
         return 18.0F;
      } else if (row instanceof KeybindSetting) {
         return 20.0F;
      } else if (row instanceof ActionSetting) {
         return 22.0F;
      } else if (row instanceof ConfigureSetting) {
         return 22.0F;
      } else if (row instanceof MultiSelectSetting) {
         return 22.0F;
      } else {
         return !(row instanceof ModeSetting) && !(row instanceof EnumSetting) ? 22.0F : 22.0F;
      }
   }

   private void applySlider(double mx, float startX, float w, NumberSetting ns) {
      float sw = w - 20.0F;
      float ratio = (float)Mth.clamp((mx - (double)(startX + 10.0F)) / (double)sw, 0.0, 1.0);
      double range = ns.getMax() - ns.getMin();
      double rawVal = ns.getMin() + (double)ratio * range;
      double inc = ns.getIncrement();
      if (inc > 0.0) {
         rawVal = (double)Math.round(rawVal / inc) * inc;
      }

      double oldVal = ns.get();
      double newVal = Mth.clamp(rawVal, ns.getMin(), ns.getMax());
      if (Double.compare(oldVal, newVal) != 0) {
         ns.set(newVal);
         ModSounds.playSliderMove();
      }
   }
}
