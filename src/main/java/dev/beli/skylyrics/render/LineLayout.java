package dev.beli.skylyrics.render;

import java.util.List;

final class LineLayout {
   final String[] texts;
   final float[] x;
   final float[] w;
   private final int[] seen;
   private final int letters;
   final boolean rtl;
   final float extent;
   final float gap;

   private LineLayout(String[] texts, float[] x, float[] w, int[] seen, int letters, boolean rtl, float extent, float gap) {
      this.texts = texts;
      this.x = x;
      this.w = w;
      this.seen = seen;
      this.letters = letters;
      this.rtl = rtl;
      this.extent = extent;
      this.gap = gap;
   }

   int size() {
      return this.texts.length;
   }

   boolean sung(int i, float sungShare) {
      return (float)this.seen[i] <= sungShare * (float)this.letters || sungShare >= 1.0F;
   }

   static LineLayout build(String text, float scale, float gap, LineLayout.Measure measure) {
      int letters = 0;

      for (int i = 0; i < text.length(); i++) {
         letters += text.charAt(i) == ' ' ? 0 : 1;
      }

      List<TopBarWords.Piece> parts = TopBarWords.split(text);
      int n = parts.size();
      boolean rtl = n > 0 && TopBarWords.baseRtl(text);
      float[] widths = new float[n];

      for (int i = 0; i < n; i++) {
         widths[i] = measure.width(parts.get(i).text(), rtl) * scale;
      }

      float[] left = n == 0 ? new float[0] : TopBarWords.leftEdges(parts, widths, gap);
      float total = 0.0F;

      for (int i = 0; i < n; i++) {
         total = Math.max(total, left[i] + widths[i]);
      }

      String[] texts = new String[n];
      float[] x = new float[n];
      int[] seen = new int[n];
      int count = 0;
      float end = 0.0F;

      for (int i = 0; i < n; i++) {
         texts[i] = parts.get(i).text();
         x[i] = rtl ? total - left[i] - widths[i] : left[i];
         seen[i] = count;
         count += texts[i].length();
         end = Math.max(end, x[i] + widths[i]);
      }

      return new LineLayout(texts, x, widths, seen, letters, rtl, end, gap);
   }

   interface Measure {
      float width(String var1, boolean var2);
   }
}
