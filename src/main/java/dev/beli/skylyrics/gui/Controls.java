package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.render.LyricsFont;
import dev.beli.skylyrics.util.GlyphMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

final class Controls {
   static final int BUTTON_PAD = 14;

   private Controls() {
   }

   static int buttonW(int labelW, int minW) {
      return Math.max(minW, labelW + 14);
   }

   static int[] signInLayout(int cx, int by, int w0, int w1, int cardW) {
      if (w0 + w1 + 8 <= cardW - 16) {
         int x0 = cx - (w0 + w1 + 8) / 2;
         return new int[]{x0, by, w0, x0 + w0 + 8, by, w1, 80};
      } else {
         return new int[]{cx - w0 / 2, by, w0, cx - w1 / 2, by + 22, w1, 102};
      }
   }

   static void drawButton(Controls.Frame f, int x, int y, int w, int h, String text, boolean hover, boolean primary, boolean enabled) {
      int bg;
      int fg;
      if (!enabled) {
         bg = -13949642;
         fg = -7699805;
      } else if (primary) {
         bg = hover ? Ui.lerp(0.25F, -5867265, -1) : -5867265;
         fg = -1;
      } else {
         bg = hover ? -13160635 : -13949642;
         fg = hover ? -1 : -856328;
      }

      Ui.rect(f.g(), x, y, w, h, 4, bg);
      f.g().centeredText(f.font(), Ui.visual(Ui.clip(f.font(), text, w - 4)), x + w / 2, y + (h - 8) / 2, fg);
   }

   static record Button(Supplier<String> text, Runnable action, BooleanSupplier enabled, boolean primary) {
      Button(String text, Runnable action) {
         this(() -> text, action, () -> true, false);
      }
   }

   static final class Buttons extends Controls.Row {
      private final List<Controls.Button> buttons;
      private int sub;

      Buttons(String label, @Nullable String desc, Controls.Button... buttons) {
         super(label, desc);
         this.buttons = List.of(buttons);
      }

      private static String text(Controls.Button b) {
         return b.text().get();
      }

      @Override
      String narration() {
         Controls.Button b = this.buttons.get(Math.min(this.sub, this.buttons.size() - 1));
         String of = this.buttons.size() > 1 ? Tr.t("%s of %s", this.sub + 1, this.buttons.size()) : "";
         return Narration.join(
            this.narratedLabel(), text(b), Tr.t("button"), b.enabled().getAsBoolean() ? "" : Tr.t("unavailable"), this.desc == null ? "" : this.desc.get(), of
         );
      }

      @Override
      void renderFocus(Controls.Frame f) {
         super.renderFocus(f);
         if (this.buttons.size() > 1) {
            int bx = this.x + this.w - 10 - this.controlW(f.font());

            for (int i = 0; i < this.buttons.size(); i++) {
               int bw = width(f.font(), this.buttons.get(i));
               if (i == this.sub) {
                  Ui.outline(f.g(), bx - 2, this.controlCy() - 10, bw + 4, 20, 6, -5867265);
               }

               bx += bw + 4;
            }
         }
      }

      @Override
      boolean key(KeyEvent event) {
         if (this.buttons.size() <= 1 || !event.isLeft() && !event.isRight()) {
            if (event.isSelection()) {
               Controls.Button b = this.buttons.get(Math.min(this.sub, this.buttons.size() - 1));
               if (b.enabled().getAsBoolean()) {
                  b.action().run();
               }

               return true;
            } else {
               return false;
            }
         } else {
            this.sub = Math.floorMod(this.sub + (event.isRight() ? 1 : -1), this.buttons.size());
            return true;
         }
      }

      private static int width(Font font, Controls.Button b) {
         return Math.max(font.width(b.text().get()) + 16, 20);
      }

      @Override
      int controlWidth(Font font) {
         int total = 0;

         for (Controls.Button b : this.buttons) {
            total += width(font, b) + 4;
         }

         return total - 4;
      }

      @Override
      void renderControl(Controls.Frame f) {
         int bx = this.x + this.w - 10 - this.controlW(f.font());

         for (Controls.Button b : this.buttons) {
            int bw = width(f.font(), b);
            boolean hover = this.hovered(f) && Ui.inside((double)f.mx(), (double)f.my(), bx, this.controlCy() - 8, bw, 16);
            Controls.drawButton(f, bx, this.controlCy() - 8, bw, 16, b.text().get(), hover, b.primary(), b.enabled().getAsBoolean());
            bx += bw + 4;
         }
      }

      @Override
      boolean click(double mx, double my) {
         Font font = this.font();
         int bx = this.x + this.w - 10 - this.controlW(font);

         for (int i = 0; i < this.buttons.size(); i++) {
            Controls.Button b = this.buttons.get(i);
            int bw = width(font, b);
            if (Ui.inside(mx, my, bx, this.controlCy() - 9, bw, 18)) {
               this.sub = i;
               if (!b.enabled().getAsBoolean()) {
                  return false;
               }

               b.action().run();
               return true;
            }

            bx += bw + 4;
         }

         return false;
      }
   }

   static record Card(String title, List<Controls.Row> rows) {
      Card(String title, Controls.Row... rows) {
         this(title, List.of(rows));
      }
   }

   static final class Cycle extends Controls.Row {
      private static final int CHEVRON_W = 3;
      private final List<String> labels;
      private final IntSupplier get;
      private final IntConsumer set;

      Cycle(String label, @Nullable String desc, List<String> labels, IntSupplier get, IntConsumer set) {
         super(label, desc);
         this.labels = labels;
         this.get = get;
         this.set = set;
      }

      @Override
      String searchText() {
         return super.searchText() + " " + String.join(" ", this.labels);
      }

      @Override
      String englishSearchText() {
         return super.englishSearchText() + " " + String.join(" ", this.labels.stream().map(Tr::english).toList());
      }

      @Override
      String narration() {
         int i = Mth.clamp(this.get.getAsInt(), 0, this.labels.size() - 1);
         return Narration.choice(this.narratedLabel(), Tr.t("choice"), this.labels.get(i), Tr.t("%s of %s", i + 1, this.labels.size()));
      }

      @Override
      int controlWidth(Font font) {
         return width(font, this.labels);
      }

      static int width(Font font, List<String> names) {
         int widest = 0;

         for (String l : names) {
            widest = Math.max(widest, font.width(l));
         }

         return widest + 32;
      }

      @Override
      void renderControl(Controls.Frame f) {
         Font font = f.font();
         int bw = this.controlW(font);
         int bx = this.x + this.w - 10 - bw;
         int by = this.controlCy() - 8;
         boolean hover = this.hovered(f) && Ui.inside((double)f.mx(), (double)f.my(), bx, by, bw, 16);
         draw(f, bx, by, bw, this.labels.get(Mth.clamp(this.get.getAsInt(), 0, this.labels.size() - 1)), hover);
      }

      static void draw(Controls.Frame f, int bx, int by, int bw, String value, boolean hover) {
         Ui.rect(f.g(), bx, by, bw, 16, 4, hover ? -13160635 : -13949642);
         boolean leftHalf = f.mx() < bx + bw / 2;
         chevron(f.g(), bx + 6, by + 5, false, hover && leftHalf ? -5867265 : -6515539);
         chevron(f.g(), bx + bw - 6 - 3, by + 5, true, hover && !leftHalf ? -5867265 : -6515539);
         f.g().centeredText(f.font(), Ui.visual(value), bx + bw / 2, by + 4, -856328);
      }

      static int side(double mx, double my, int bx, int cy, int bw) {
         if (!Ui.inside(mx, my, bx, cy - 9, bw, 18)) {
            return 0;
         } else {
            return mx < (double)(bx + bw / 2) ? -1 : 1;
         }
      }

      private static void chevron(GuiGraphicsExtractor g, int x, int y, boolean right, int color) {
         int mid = y + 3 - 1;

         for (int c = 0; c < 3; c++) {
            int fromTip = right ? 2 - c : c;
            g.fill(x + c, mid - fromTip, x + c + 1, mid - fromTip + 1, color);
            g.fill(x + c, mid + fromTip, x + c + 1, mid + fromTip + 1, color);
         }
      }

      @Override
      boolean click(double mx, double my) {
         Font font = Minecraft.getInstance().font;
         int bw = this.controlWidth(font);
         int dir = side(mx, my, this.x + this.w - 10 - bw, this.controlCy(), bw);
         if (dir == 0) {
            return false;
         } else {
            this.step(dir);
            return true;
         }
      }

      private void step(int dir) {
         this.set.accept(Math.floorMod(this.get.getAsInt() + dir, this.labels.size()));
      }

      @Override
      boolean key(KeyEvent event) {
         if (!event.isLeft() && !event.isRight() && !event.isSelection()) {
            return false;
         } else {
            this.step(event.isLeft() ? -1 : 1);
            return true;
         }
      }
   }

   static record Frame(GuiGraphicsExtractor g, Font font, int mx, int my, float dt, boolean hoverAllowed) {
   }

   static final class Info extends Controls.Row {
      private final Supplier<String> value;

      Info(String label, @Nullable String desc, Supplier<String> value) {
         super(label, desc);
         this.value = value;
      }

      @Override
      String narration() {
         return Narration.join(this.narratedLabel(), this.value.get(), this.desc == null ? "" : this.desc.get());
      }

      @Override
      int controlWidth(Font font) {
         return Math.min(font.width(this.value.get()), Math.max(160, this.w - 28 - font.width(this.label)));
      }

      private int valueRoom(Font font) {
         return this.stacked() ? this.w - 20 : this.controlW(font);
      }

      @Override
      String cutValue(Font font) {
         String text = this.value.get();
         return font.width(text) > this.valueRoom(font) ? text : "";
      }

      @Override
      void renderControl(Controls.Frame f) {
         String text = Ui.clip(f.font(), this.value.get(), this.valueRoom(f.font()));
         f.g().text(f.font(), Ui.visual(text), this.x + this.w - 10 - f.font().width(text), this.controlCy() - 4, -6515539, false);
      }
   }

   static final class Paragraph extends Controls.Row {
      private final Supplier<String> text;
      private List<FormattedCharSequence> lines = List.of();
      private static final String FONT_PROBE = "Mw0♪漢א ع";
      private int linesProbe;
      private int linesMode;
      private int linesWidth = -1;
      private String linesText = "";
      private boolean linesRtl;

      Paragraph(Supplier<String> text) {
         super("", null);
         this.text = text;
      }

      @Override
      String narration() {
         return this.text.get();
      }

      @Override
      int height() {
         return Math.max(1, this.lines.size()) * 10 + 12;
      }

      void measure(Font font, int width) {
         String t = this.text.get();
         int probe = font.width("Mw0♪漢א ع");
         boolean rtl = Ui.paragraphRtl(t);
         int mode = GlyphMode.current();
         if (mode != this.linesMode || width != this.linesWidth || !t.equals(this.linesText) || probe != this.linesProbe || rtl != this.linesRtl) {
            this.linesProbe = probe;
            this.linesMode = mode;
            this.linesRtl = rtl;
            this.lines = font.getSplitter().splitLines(t, Math.max(1, width - 20), Style.EMPTY).stream().map(l -> Ui.visual(l.getString(), rtl)).toList();
            this.linesWidth = width;
            this.linesText = t;
         }
      }

      @Override
      int controlWidth(Font font) {
         return 0;
      }

      @Override
      void render(Controls.Frame f) {
         int ly = this.y + 7;

         for (FormattedCharSequence line : this.lines) {
            f.g().text(f.font(), line, this.x + 10, ly, -6515539, false);
            ly += 10;
         }
      }

      @Override
      void renderControl(Controls.Frame f) {
      }
   }

   abstract static class Row {
      final String label;
      @Nullable
      Supplier<String> desc;
      int x;
      int y;
      int w;
      private BooleanSupplier shownIf = () -> true;
      private boolean searchWhenHidden = true;
      @Nullable
      private String narratedName;
      private boolean narrateHint;
      static final int MIN_LABEL = 48;
      static final int MIN_DESC = 96;
      @Nullable
      private Font preparedFont;
      private int preparedW = -1;
      private boolean preparedStacked;
      private int preparedControlW;
      private int preparedLabelW;

      Row(String label, @Nullable String desc) {
         this.label = label;
         this.desc = desc == null ? null : () -> desc;
      }

      Controls.Row describe(Supplier<String> text) {
         this.desc = text;
         return this;
      }

      String searchText() {
         return this.label + " " + (this.desc == null ? "" : this.desc.get());
      }

      String englishSearchText() {
         return Tr.english(this.label) + " " + (this.desc == null ? "" : Tr.english(this.desc.get()));
      }

      Controls.Row searchOnlyWhenShown() {
         this.searchWhenHidden = false;
         return this;
      }

      boolean searchWhenHidden() {
         return this.searchWhenHidden && !(this instanceof Controls.Paragraph) && !(this instanceof Controls.Info) && !(this instanceof Controls.Buttons);
      }

      Controls.Row narrateAs(String name) {
         this.narratedName = name;
         return this;
      }

      Controls.Row narrateHint() {
         this.narrateHint = true;
         return this;
      }

      final String narratedLabel() {
         return this.narratedName != null ? this.narratedName : this.label;
      }

      String kind() {
         return "";
      }

      String spoken() {
         return "";
      }

      String narration() {
         return Narration.join(this.narratedLabel(), this.kind(), this.spoken());
      }

      String hint() {
         return this.narrateHint && this.desc != null ? this.desc.get() : "";
      }

      void renderFocus(Controls.Frame f) {
         Ui.outline(f.g(), this.x + 1, this.y, this.w - 2, this.height(), 5, -856328);
      }

      Controls.Row when(BooleanSupplier condition) {
         this.shownIf = condition;
         return this;
      }

      boolean shown() {
         return this.shownIf.getAsBoolean();
      }

      int height() {
         return !this.stacked() ? this.baseHeight() : this.baseHeight() + this.controlHeight();
      }

      final int baseHeight() {
         return this.desc == null ? 24 : 32;
      }

      int controlHeight() {
         return 20;
      }

      static boolean stacks(int rowW, int controlW, int labelW, int descW) {
         return stacks(rowW, controlW, labelW, descW, 48);
      }

      static boolean stacks(int rowW, int controlW, int labelW, int descW, int minLabel) {
         int need = Math.min(Math.max(labelW, descW), descW > 0 ? 96 : minLabel);
         return rowW > 0 && controlW > 0 && rowW - 28 - controlW < need;
      }

      int minLabel() {
         return 48;
      }

      final void prepare(Font font) {
         this.preparedFont = font;
         this.preparedW = this.w;
         this.preparedControlW = this.controlWidth(font);
         this.preparedLabelW = font.width(this.label);
         this.preparedStacked = stacks(this.w, this.preparedControlW, this.preparedLabelW, this.desc == null ? 0 : font.width(this.desc.get()), this.minLabel());
      }

      private boolean isPrepared() {
         return this.preparedFont != null && this.preparedW == this.w;
      }

      final boolean stacked() {
         if (this.isPrepared()) {
            return this.preparedStacked;
         } else {
            Font font = Minecraft.getInstance().font;
            return font == null
               ? false
               : stacks(this.w, this.controlWidth(font), font.width(this.label), this.desc == null ? 0 : font.width(this.desc.get()), this.minLabel());
         }
      }

      final int controlW(Font font) {
         return this.isPrepared() ? this.preparedControlW : this.controlWidth(font);
      }

      final Font font() {
         return this.preparedFont != null ? this.preparedFont : Minecraft.getInstance().font;
      }

      boolean hovered(Controls.Frame f) {
         return f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), this.x, this.y, this.w, this.height());
      }

      abstract int controlWidth(Font var1);

      abstract void renderControl(Controls.Frame var1);

      int textRoom(Font font) {
         return this.stacked() ? this.w - 20 : this.w - 20 - this.controlW(font) - 8;
      }

      private int labelWidth(Font font) {
         return this.isPrepared() ? this.preparedLabelW : font.width(this.label);
      }

      final List<String> cutTexts(Font font) {
         int room = this.textRoom(font);
         List<String> cut = new ArrayList<>(3);
         if (!this.label.isEmpty() && this.labelWidth(font) > room) {
            cut.add(this.label);
         }

         String value = this.cutValue(font);
         if (!value.isEmpty()) {
            cut.add(value);
         }

         if (this.desc != null) {
            String d = this.desc.get();
            if (font.width(d) > room) {
               cut.add(d);
            }
         }

         return cut;
      }

      String cutValue(Font font) {
         return "";
      }

      void render(Controls.Frame f) {
         Font font = f.font();
         int textW = this.textRoom(font);
         int labelW = this.labelWidth(font);
         if (this.desc == null) {
            f.g().text(font, Ui.visual(Ui.clip(font, this.label, textW, labelW)), this.x + 10, this.y + 8, -856328, false);
         } else {
            String d = this.desc.get();
            int descW = font.width(d);
            f.g().text(font, Ui.visual(Ui.clip(font, this.label, textW, labelW)), this.x + 10, this.y + 7, -856328, false);
            f.g().text(font, Ui.visual(Ui.clip(font, d, textW, descW)), this.x + 10, this.y + 18, -6515539, false);
         }

         this.renderControl(f);
      }

      boolean click(double mx, double my) {
         return false;
      }

      void drag(double mx, double my) {
      }

      void release() {
      }

      boolean key(KeyEvent event) {
         return false;
      }

      boolean presses(KeyEvent event) {
         return event.isSelection() || event.isConfirmation();
      }

      int centerY() {
         return this.y + this.height() / 2;
      }

      int controlCy() {
         return this.stacked() ? this.y + this.baseHeight() + this.controlHeight() / 2 : this.centerY();
      }
   }

   static final class Segmented extends Controls.Row {
      private final String[] options;
      private final IntSupplier get;
      private final IntConsumer set;
      private float animX = Float.NaN;
      private float animW;
      static final int LABEL_KEEP = 56;
      static final int MIN_PAD = 8;

      Segmented(String label, @Nullable String desc, String[] options, IntSupplier get, IntConsumer set) {
         super(label, desc);
         this.options = options;
         this.get = get;
         this.set = set;
      }

      @Override
      String searchText() {
         return super.searchText() + " " + String.join(" ", this.options);
      }

      @Override
      String englishSearchText() {
         return super.englishSearchText() + " " + String.join(" ", Arrays.stream(this.options).map(Tr::english).toList());
      }

      @Override
      String narration() {
         int i = Mth.clamp(this.get.getAsInt(), 0, this.options.length - 1);
         return Narration.choice(this.narratedLabel(), Tr.t("choice"), this.options[i], Tr.t("%s of %s", i + 1, this.options.length));
      }

      private int optionWidth(Font font, int i, int pad) {
         return font.width(this.options[i]) + pad;
      }

      private int pad(Font font) {
         int names = 0;

         for (String o : this.options) {
            names += font.width(o);
         }

         return pad(this.w, font.width(this.label), names, this.options.length);
      }

      static int pad(int rowW, int labelW, int namesW, int count) {
         int room = rowW - 20 - 8 - Math.min(labelW, 56) - 4 - namesW;
         int pad = Math.max(8, Math.min(12, room / count));
         int fit = rowW > 0 ? (rowW - 20 - 4 - namesW) / count : pad;
         return pad > fit ? Math.max(4, fit) : pad;
      }

      private int sideBySide(Font font) {
         int pad = this.pad(font);
         int total = 4;

         for (int i = 0; i < this.options.length; i++) {
            total += this.optionWidth(font, i, pad);
         }

         return total;
      }

      static boolean squeezed(int rowW, int sideBySideW) {
         return rowW > 0 && sideBySideW > rowW - 20;
      }

      @Override
      int controlWidth(Font font) {
         int total = this.sideBySide(font);
         return squeezed(this.w, total) ? Controls.Cycle.width(font, List.of(this.options)) : total;
      }

      private String picked() {
         return this.options[Mth.clamp(this.get.getAsInt(), 0, this.options.length - 1)];
      }

      @Override
      void renderControl(Controls.Frame f) {
         Font font = f.font();
         int pad = this.pad(font);
         int total = 4;

         for (int i = 0; i < this.options.length; i++) {
            total += this.optionWidth(font, i, pad);
         }

         if (squeezed(this.w, total)) {
            int bw = this.controlW(font);
            int bx = this.x + this.w - 10 - bw;
            Controls.Cycle.draw(
               f, bx, this.controlCy() - 8, bw, this.picked(), this.hovered(f) && Ui.inside((double)f.mx(), (double)f.my(), bx, this.controlCy() - 8, bw, 16)
            );
         } else {
            int bx = this.x + this.w - 10 - total;
            int by = this.controlCy() - 8;
            Ui.rect(f.g(), bx, by, total, 16, 4, -13949642);
            int selected = this.get.getAsInt();
            int ox = bx + 2;

            for (int i = 0; i < this.options.length; i++) {
               int ow = this.optionWidth(font, i, pad);
               if (i == selected) {
                  if (Float.isNaN(this.animX)) {
                     this.animX = (float)ox;
                     this.animW = (float)ow;
                  }

                  this.animX = Ui.approach(this.animX, (float)ox, f.dt(), 18.0F);
                  this.animW = Ui.approach(this.animW, (float)ow, f.dt(), 18.0F);
               }

               ox += ow;
            }

            Ui.rect(f.g(), Math.round(this.animX), by + 2, Math.round(this.animW), 12, 3, -5867265);
            ox = bx + 2;

            for (int i = 0; i < this.options.length; i++) {
               int ow = this.optionWidth(font, i, pad);
               boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), ox, by, ow, 16);
               int color = i == selected ? -1 : (hover ? -856328 : -6515539);
               f.g().text(font, Ui.visual(this.options[i]), ox + (ow - font.width(this.options[i])) / 2, by + 4, color, false);
               ox += ow;
            }
         }
      }

      @Override
      boolean click(double mx, double my) {
         Font font = this.font();
         int pad = this.pad(font);
         int total = this.sideBySide(font);
         if (squeezed(this.w, total)) {
            int bw = this.controlWidth(font);
            int dir = Controls.Cycle.side(mx, my, this.x + this.w - 10 - bw, this.controlCy(), bw);
            if (dir != 0) {
               this.set.accept(Math.floorMod(this.get.getAsInt() + dir, this.options.length));
            }

            return dir != 0;
         } else {
            int ox = this.x + this.w - 10 - total + 2;

            for (int i = 0; i < this.options.length; i++) {
               int ow = this.optionWidth(font, i, pad);
               if (Ui.inside(mx, my, ox, this.controlCy() - 9, ow, 18)) {
                  this.set.accept(i);
                  return true;
               }

               ox += ow;
            }

            return false;
         }
      }

      @Override
      boolean key(KeyEvent event) {
         if (!event.isLeft() && !event.isRight() && !event.isSelection()) {
            return false;
         } else {
            int n = this.options.length;
            this.set.accept(Math.floorMod(this.get.getAsInt() + (event.isLeft() ? -1 : 1), n));
            return true;
         }
      }
   }

   static final class Slider extends Controls.Row {
      static final int WIDTH = 96;
      private final double min;
      private final double max;
      private final double step;
      private final DoubleSupplier get;
      private final DoubleConsumer set;
      private final DoubleFunction<String> format;
      boolean dragging;
      private float knobAnim;

      Slider(String label, @Nullable String desc, double min, double max, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> format) {
         super(label, desc);
         this.min = min;
         this.max = max;
         this.step = step;
         this.get = get;
         this.set = set;
         this.format = format;
      }

      @Override
      int controlWidth(Font font) {
         return 104 + Math.max(font.width(this.format.apply(this.min)), font.width(this.format.apply(this.max)));
      }

      private int sx() {
         return this.x + this.w - 10 - 96;
      }

      private int grabY() {
         return this.stacked() ? this.y + this.baseHeight() : this.y;
      }

      private int grabH() {
         return this.stacked() ? this.controlHeight() : this.height();
      }

      @Override
      String kind() {
         return Tr.t("slider");
      }

      @Override
      String spoken() {
         return Narration.speakable(this.format.apply(this.get.getAsDouble()), Tr.t("percent"), Tr.t("degrees"), Tr.t("times"), Tr.t("seconds"));
      }

      @Override
      void renderControl(Controls.Frame f) {
         double v = this.get.getAsDouble();
         float t = (float)Mth.clamp((v - this.min) / (this.max - this.min), 0.0, 1.0);
         int sx = this.sx();
         int cy = this.controlCy();
         boolean hot = this.dragging || this.hovered(f) && Ui.inside((double)f.mx(), (double)f.my(), sx - 4, this.grabY(), 104, this.grabH());
         this.knobAnim = Ui.approach(this.knobAnim, hot ? 1.0F : 0.0F, f.dt(), 16.0F);
         Ui.rect(f.g(), sx, cy - 1, 96, 3, 1, -12963002);
         int filled = Math.round(t * 96.0F);
         Ui.rect(f.g(), sx, cy - 1, filled, 3, 1, -5867265);
         int kw = 6 + Math.round(this.knobAnim * 2.0F);
         int kh = 10 + Math.round(this.knobAnim * 2.0F);
         Ui.rect(f.g(), sx + filled - kw / 2, cy - kh / 2, kw, kh, 2, -1);
         String text = this.format.apply(v);
         f.g().text(f.font(), Ui.visual(LyricsFont.ltrNumber(text)), sx - 8 - f.font().width(text), cy - 4, this.dragging ? -856328 : -6515539, false);
      }

      @Override
      boolean click(double mx, double my) {
         if (!Ui.inside(mx, my, this.sx() - 6, this.grabY(), 108, this.grabH())) {
            return false;
         } else {
            this.dragging = true;
            this.drag(mx, my);
            return true;
         }
      }

      @Override
      void drag(double mx, double my) {
         if (this.dragging) {
            double t = Mth.clamp((mx - (double)this.sx()) / 96.0, 0.0, 1.0);
            this.apply(this.min + t * (this.max - this.min));
         }
      }

      @Override
      void release() {
         this.dragging = false;
      }

      @Override
      boolean key(KeyEvent event) {
         if (!event.isLeft() && !event.isRight()) {
            return false;
         } else {
            this.set.accept(this.stepped(this.get.getAsDouble(), event.isRight()));
            return true;
         }
      }

      private double stepped(double value, boolean up) {
         if (!Double.isFinite(value)) {
            return this.min;
         } else {
            double at = (value - this.min) / this.step;
            double next = up ? Math.floor(at + 1.0E-4) + 1.0 : Math.ceil(at - 1.0E-4) - 1.0;
            return Mth.clamp(next * this.step + this.min, this.min, this.max);
         }
      }

      private void apply(double value) {
         double snapped = (double)Math.round((value - this.min) / this.step) * this.step + this.min;
         this.set.accept(Mth.clamp(snapped, this.min, this.max));
      }
   }

   static final class Swatches extends Controls.Row {
      private static final int SIZE = 12;
      private static final int GAP = 5;
      private static final int LINE = 17;
      private final int[] colors;
      private final List<String> names;
      private final IntSupplier selected;
      private final IntConsumer pick;

      Swatches(String label, @Nullable String desc, int[] colors, List<String> names, IntSupplier selected, IntConsumer pick) {
         super(label, desc);
         this.colors = colors;
         this.names = names;
         this.selected = selected;
         this.pick = pick;
      }

      private int current() {
         int now = this.selected.getAsInt();

         for (int i = 0; i < this.colors.length; i++) {
            if ((this.colors[i] & 16777215) == now) {
               return i;
            }
         }

         return -1;
      }

      @Override
      String narration() {
         int i = this.current();
         return i < 0
            ? Narration.join(this.narratedLabel(), Tr.t("none picked"))
            : Narration.join(this.narratedLabel(), this.names.get(i), Tr.t("selected"), Tr.t("%s of %s", i + 1, this.colors.length));
      }

      @Override
      boolean key(KeyEvent event) {
         if (!event.isLeft() && !event.isRight()) {
            return false;
         } else {
            this.pick.accept(this.colors[LibraryKeys.nextButton(this.current(), this.colors.length, event.isRight() ? 1 : -1)] & 16777215);
            return true;
         }
      }

      @Override
      int controlWidth(Font font) {
         return this.colors.length * 17 - 5 + 2;
      }

      @Override
      int minLabel() {
         return Integer.MAX_VALUE;
      }

      static int perLine(int rowW, int count, boolean stacked) {
         return stacked && rowW > 0 && count * 17 - 5 + 2 > rowW - 20 ? Math.max(1, Math.min(count, (rowW - 20 - 2 + 5) / 17)) : count;
      }

      static int lines(int rowW, int count, boolean stacked) {
         int per = Math.max(1, perLine(rowW, count, stacked));
         return (count + per - 1) / per;
      }

      private int perLine() {
         return perLine(this.w, this.colors.length, this.stacked());
      }

      @Override
      int controlHeight() {
         return lines(this.w, this.colors.length, true) * 17 + 3;
      }

      private int swatchX(int cw, int i, int per) {
         return per >= this.colors.length ? this.x + this.w - 10 - cw + 1 + i * 17 : this.x + 11 + i % per * 17;
      }

      private int swatchY(int i, int per) {
         return per >= this.colors.length ? this.controlCy() - 6 : this.y + this.baseHeight() + 10 + i / per * 17 - 6;
      }

      @Override
      void renderControl(Controls.Frame f) {
         int current = this.selected.getAsInt();
         int per = this.perLine();
         int cw = this.controlW(f.font());

         for (int i = 0; i < this.colors.length; i++) {
            int cx = this.swatchX(cw, i, per);
            int sy = this.swatchY(i, per);
            boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), cx - 2, sy - 2, 16, 16);
            if ((this.colors[i] & 16777215) == current) {
               Ui.outline(f.g(), cx - 2, sy - 2, 16, 16, 4, -1);
            } else if (hover) {
               Ui.outline(f.g(), cx - 2, sy - 2, 16, 16, 4, -6515539);
            }

            Ui.rect(f.g(), cx, sy, 12, 12, 3, 0xFF000000 | this.colors[i]);
         }
      }

      @Override
      boolean click(double mx, double my) {
         Font font = Minecraft.getInstance().font;
         int per = this.perLine();
         int cw = this.controlWidth(font);

         for (int i = 0; i < this.colors.length; i++) {
            if (Ui.inside(mx, my, this.swatchX(cw, i, per) - 2, this.swatchY(i, per) - 3, 16, 18)) {
               this.pick.accept(this.colors[i] & 16777215);
               return true;
            }
         }

         return false;
      }
   }

   static final class Toggle extends Controls.Row {
      private final BooleanSupplier get;
      private final Consumer<Boolean> set;
      private float anim = -1.0F;

      Toggle(String label, @Nullable String desc, BooleanSupplier get, Consumer<Boolean> set) {
         super(label, desc);
         this.get = get;
         this.set = set;
      }

      @Override
      int controlWidth(Font font) {
         return 22;
      }

      @Override
      void renderControl(Controls.Frame f) {
         boolean on = this.get.getAsBoolean();
         this.anim = this.anim < 0.0F ? (float)(on ? 1 : 0) : Ui.approach(this.anim, on ? 1.0F : 0.0F, f.dt(), 14.0F);
         int tx = this.x + this.w - 10 - 22;
         int ty = this.controlCy() - 6;
         int track = Ui.lerp(this.anim, this.hovered(f) ? -13160635 : -12963002, -5867265);
         Ui.rect(f.g(), tx, ty, 22, 12, 6, track);
         int kx = tx + 2 + Math.round(this.anim * 10.0F);
         Ui.rect(f.g(), kx, ty + 2, 8, 8, 4, -1);
      }

      @Override
      String kind() {
         return Tr.t("toggle");
      }

      @Override
      String spoken() {
         return this.get.getAsBoolean() ? Tr.t("On") : Tr.t("Off");
      }

      @Override
      boolean click(double mx, double my) {
         this.set.accept(!this.get.getAsBoolean());
         return true;
      }

      @Override
      boolean key(KeyEvent event) {
         return !event.isSelection() && !event.isConfirmation() ? false : this.click(0.0, 0.0);
      }
   }
}
