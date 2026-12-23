package dev.beli.skylyrics.render;

import java.util.function.Supplier;
import net.minecraft.locale.Language;

final class LangText {
   private final Supplier<String> translate;
   private Object language;
   private String shown;

   LangText(Supplier<String> translate) {
      this.translate = translate;
   }

   String get() {
      return this.get(Language.getInstance());
   }

   String get(Object currentLanguage) {
      if (this.shown == null || currentLanguage != this.language) {
         this.shown = this.translate.get();
         this.language = currentLanguage;
      }

      return this.shown;
   }
}
