package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.config.Themes;
import dev.beli.skylyrics.render.LyricsFont;
import dev.beli.skylyrics.render.SkyClock;
import java.awt.Color;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

final class ThemePicker extends Controls.Row {
   private static final int COLS = 3;
   private static final int TILE_H = 24;
   private static final int GAP = 4;
   private static final int TOP = 24;
   private final SkyLyricsConfig cfg;

   ThemePicker(SkyLyricsConfig cfg) {
      super(Tr.t("Pick a look"), null);
      this.cfg = cfg;
   }

   @Override
   int height() {
      int rows = (Themes.ALL.size() + 3 - 1) / 3;
      return 24 + rows * 28 - 4 + 8;
   }

   @Override
   int controlWidth(Font font) {
      return 0;
   }

   static String names(Function<Themes.Theme, String> name) {
      return String.join(" ", Themes.ALL.stream().map(name).toList());
   }

   @Override
   String searchText() {
      return super.searchText() + " " + names(theme -> theme.name().get());
   }

   @Override
   String englishSearchText() {
      return super.englishSearchText() + " " + names(theme -> Tr.english(theme.name().get()));
   }

   @Override
   String narration() {
      Themes.Theme active = Themes.active(this.cfg);
      if (active == null) {
         return Narration.join(this.label, Tr.t("Custom"));
      } else {
         int i = Themes.ALL.indexOf(active);
         return Narration.join(this.label, active.name().get(), Tr.t("selected"), Tr.t("%s of %s", i + 1, Themes.ALL.size()));
      }
   }

   @Override
   boolean key(KeyEvent event) {
      if (!event.isLeft() && !event.isRight()) {
         return false;
      } else {
         Themes.apply(step(this.cfg, event.isRight()), this.cfg);
         return true;
      }
   }

   static Themes.Theme step(SkyLyricsConfig cfg, boolean right) {
      Themes.Theme active = Themes.active(cfg);
      int at = active == null ? -1 : Themes.ALL.indexOf(active);
      return Themes.ALL.get(LibraryKeys.nextButton(at, Themes.ALL.size(), right ? 1 : -1));
   }

   private String current() {
      Themes.Theme active = Themes.active(this.cfg);
      return active == null ? Tr.t("Custom") : active.name().get();
   }

   @Override
   int textRoom(Font font) {
      return this.w - 28 - font.width(this.current());
   }

   @Override
   void render(Controls.Frame f) {
      Themes.Theme active = Themes.active(this.cfg);
      String current = this.current();
      int currentW = f.font().width(current);
      f.g().text(f.font(), Ui.visual(Ui.clip(f.font(), this.label, this.textRoom(f.font()))), this.x + 10, this.y + 8, -856328, false);
      f.g().text(f.font(), Ui.visual(current), this.x + this.w - 10 - currentW, this.y + 8, active == null ? -6515539 : -5867265, false);
      this.renderControl(f);
   }

   @Override
   void renderControl(Controls.Frame f) {
      Themes.Theme active = Themes.active(this.cfg);

      for (int i = 0; i < Themes.ALL.size(); i++) {
         Themes.Theme theme = Themes.ALL.get(i);
         int tx = this.tileX(i);
         int ty = this.tileY(i);
         int tw = this.tileW();
         boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), tx, ty, tw, 24);
         Ui.rect(f.g(), tx, ty, tw, 24, 4, !hover && theme != active ? -13949642 : -13160635);
         if (theme == active) {
            Ui.outline(f.g(), tx, ty, tw, 24, 4, -5867265);
         }

         SkyLyricsConfig look = theme.preview();
         String name = Ui.clip(f.font(), theme.name().get(), tw - 8);
         Style style = LyricsFont.sky(look);
         int nameW = Math.round(LyricsFont.width(f.font(), style, name));
         f.g().text(f.font(), styled(look, style, name), tx + (tw - nameW) / 2, ty + 8, -1, look.shadow);
      }
   }

   private static Component styled(SkyLyricsConfig look, Style style, String name) {
      if (look.colorMode != SkyLyricsConfig.ColorMode.RAINBOW) {
         return Component.literal(name).withStyle(style.withColor(look.color));
      } else {
         MutableComponent out = Component.empty();
         float t = SkyClock.cycle(System.nanoTime(), 4000000000L);
         int n = name.length();

         for (int i = 0; i < n; i++) {
            int rgb = Color.HSBtoRGB((t + (float)i / (float)Math.max(1, n)) % 1.0F, 0.55F, 1.0F) & 16777215;
            out.append(Component.literal(String.valueOf(name.charAt(i))).withStyle(style.withColor(rgb)));
         }

         return out;
      }
   }

   private int tileW() {
      return (this.w - 20 - 8) / 3;
   }

   private int tileX(int i) {
      return this.x + 10 + i % 3 * (this.tileW() + 4);
   }

   private int tileY(int i) {
      return this.y + 24 + i / 3 * 28;
   }

   @Override
   boolean click(double mx, double my) {
      for (int i = 0; i < Themes.ALL.size(); i++) {
         if (Ui.inside(mx, my, this.tileX(i), this.tileY(i), this.tileW(), 24)) {
            Themes.apply(Themes.ALL.get(i), this.cfg);
            return true;
         }
      }

      return false;
   }
}
