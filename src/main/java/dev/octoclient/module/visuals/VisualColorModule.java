package dev.octoclient.module.visuals;

import dev.octoclient.module.setting.ColorSetting;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class VisualColorModule extends VisualsModule {
   private static VisualColorModule instance;
   private static final Map<String, ColorSetting> EFFECT_COLORS = new ConcurrentHashMap<>();
   public static final int DEFAULT_COLOR = -7686920;
   public final ColorSetting color = new ColorSetting("Color", "Default colour for Visuals effects without their own colour", -7686920);

   public VisualColorModule() {
      super("Visual Color", "Default colour for Visuals; every visual can set its own", 'C');
      this.addSetting(this.color);
      instance = this;
      this.setEnabled(true);
   }

   public static int argb() {
      VisualColorModule current = instance;
      return current == null ? -7686920 : current.color.getValue();
   }

   public static int rgb() {
      return argb() & 16777215;
   }

   public static void registerEffectColor(String moduleName, ColorSetting setting) {
      if (moduleName != null && !moduleName.isBlank() && setting != null) {
         EFFECT_COLORS.put(moduleName.toLowerCase(Locale.ROOT), setting);
      }
   }

   public static int argb(String moduleName) {
      ColorSetting own = moduleName == null ? null : EFFECT_COLORS.get(moduleName.toLowerCase(Locale.ROOT));
      return own == null ? argb() : own.getValue();
   }

   public static int rgb(String moduleName) {
      return argb(moduleName) & 16777215;
   }
}
