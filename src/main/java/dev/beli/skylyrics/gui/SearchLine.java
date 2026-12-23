package dev.beli.skylyrics.gui;

import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.util.FormattedCharSequence;

final class SearchLine {
   private static final String CARET = "_";

   private SearchLine() {
   }

   static List<SearchLine.Piece> pieces(String shown, int x, boolean typing, boolean blinkOn, ToIntFunction<FormattedCharSequence> width) {
      if (!typing) {
         return List.of(new SearchLine.Piece(x, Ui.visual(shown)));
      } else if (!Ui.paragraphRtl(shown)) {
         return List.of(new SearchLine.Piece(x, Ui.visual(blinkOn ? shown + "_" : shown)));
      } else {
         FormattedCharSequence caret = Ui.visual("_");
         SearchLine.Piece text = new SearchLine.Piece(x + width.applyAsInt(caret), Ui.visual(shown));
         return blinkOn ? List.of(new SearchLine.Piece(x, caret), text) : List.of(text);
      }
   }

   static record Piece(int x, FormattedCharSequence text) {
   }
}
