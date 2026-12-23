package dev.octoclient.util;

import androidx.compose.ui.text.font.Font;
import androidx.compose.ui.text.font.FontFamily;
import androidx.compose.ui.text.font.FontFamilyKt;
import androidx.compose.ui.text.font.FontWeight;
import androidx.compose.ui.text.platform.ResourceFont;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ComposeUiFonts {
   private static final Map<String, FontFamily> FAMILIES = new ConcurrentHashMap<>();

   private ComposeUiFonts() {
   }

   public static FontFamily family(String name) {
      return FAMILIES.computeIfAbsent(name, ComposeUiFonts::load);
   }

   private static FontFamily load(String name) {
      String path = switch (name) {
         case "Vanilla" -> "assets/octoclient/font/mc/mc_regular.ttf";
         case "Bold" -> "assets/octoclient/font/mc/mc_bold.ttf";
         case "Italic" -> "assets/octoclient/font/mc/mc_italic.ttf";
         case "Bold Italic" -> "assets/octoclient/font/mc/mc_bold_italic.ttf";
         case "Galactic" -> "assets/octoclient/font/mc/mc_galactic.ttf";
         case "Illageralt" -> "assets/octoclient/font/mc/mc_illageralt.ttf";
         default -> "assets/octoclient/font/segoeui.ttf";
      };
      try {
         Constructor<ResourceFont> constructor = ResourceFont.class.getDeclaredConstructor(String.class, FontWeight.class, int.class);
         constructor.setAccessible(true);
         Font font = constructor.newInstance(path, FontWeight.Companion.getNormal(), 0);
         return FontFamilyKt.FontFamily(font);
      } catch (NoSuchMethodException | IllegalAccessException | InstantiationException | InvocationTargetException exception) {
         throw new IllegalStateException("Could not load the RightShift menu font: " + name, exception);
      }
   }
}
