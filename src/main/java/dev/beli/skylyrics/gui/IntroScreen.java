package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.config.Themes;
import dev.beli.skylyrics.render.LyricsFont;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.Builder;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class IntroScreen extends Screen {
   static final int PAGES = 5;
   private static final int PANEL_W = 300;
   private static final int PANEL_H = 190;
   private static final int MARGIN = 4;
   static final int SKIP_W = 80;
   static final int SHOW_W = 120;
   static final int BACK_W = 60;
   static final int NEXT_W = 60;
   static final int SETTINGS_W = 100;
   static final int DONE_W = 60;
   static final int LAYOUT_W = 84;
   static final int DEMO_MARGIN = 70;
   @Nullable
   private final Screen parent;
   private final SkyLyricsConfig cfg = SkyLyricsConfig.get();
   private int page;
   private int theme = startLook(this.cfg);
   private int px;
   private int py;
   private int pw = 300;
   private int ph = 190;
   private final Map<String, Button> buttons = new HashMap<>();
   @Nullable
   private String keepFocus;
   private boolean focusRestored;
   private final ScreenFault fault = new ScreenFault("the tour", this::leaveAfterError);
   static boolean broken;
   private boolean unsaved;
   static Consumer<SkyLyricsConfig> save = SkyLyricsConfig::save;

   public IntroScreen(@Nullable Screen parent) {
      super(Component.literal("Beli's SkyLyrics"));
      this.parent = parent;
   }

   static int fit(int window, int wanted) {
      return Math.max(1, Math.min(wanted, window - 8));
   }

   static int vy(int offset, int panelH) {
      return panelH >= 190 ? offset : Math.round((float)offset * (float)panelH / 190.0F);
   }

   static int bw(int wanted, int panelW) {
      return panelW >= 300 ? wanted : Math.max(20, Math.round((float)wanted * (float)panelW / 300.0F));
   }

   static int startLook(SkyLyricsConfig cfg) {
      Themes.Theme active = Themes.active(cfg);
      return active == null ? -1 : Themes.ALL.indexOf(active);
   }

   static int stepLook(int at, int step) {
      return LibraryKeys.nextButton(at, Themes.ALL.size(), step);
   }

   static String arrow(int step, boolean rtlGame) {
      return step < 0 != rtlGame ? "<" : ">";
   }

   public static boolean shouldOpen(@Nullable Object current, Object titleScreen) {
      return !broken && current == titleScreen && !(current instanceof IntroScreen);
   }

   private void leaveAfterError() {
      broken = true;
      ScreenFault.leave(this, this.parent);
   }

   private int textLimit() {
      return textLimit(this.page, this.py, this.ph);
   }

   static int demoY(int py, int ph) {
      return py + Math.min(vy(100, ph) + 28, ph - 28 - 24);
   }

   static int textLimit(int page, int py, int ph) {
      int limit = py + ph - 46;
      return page == 3 ? Math.min(limit, demoY(py, ph) - 3) : limit;
   }

   static List<IntroScreen.Row> rows(List<String> paragraphs, int maxW, int y, int limit, ToIntFunction<String> width) {
      List<IntroScreen.Row> out = new ArrayList<>();

      for (String p : paragraphs) {
         boolean rtl = Ui.paragraphRtl(p);

         for (String line : wrapBy(p, maxW, width)) {
            if (y + 8 > limit) {
               if (!out.isEmpty()) {
                  IntroScreen.Row last = out.remove(out.size() - 1);
                  out.add(new IntroScreen.Row(Ui.clipBy(last.text() + "…", maxW, width), last.y(), last.rtl()));
               }

               return out;
            }

            out.add(new IntroScreen.Row(line, y, rtl));
            y += 11;
         }

         y += 4;
      }

      return out;
   }

   @Nullable
   static String focusAfter(@Nullable String tag, Set<String> present) {
      if (tag != null && !present.contains(tag)) {
         String near = switch (tag) {
            case "back", "skip" -> "next";
            case "next" -> "done";
            default -> null;
         };
         return near != null && present.contains(near) ? near : null;
      } else {
         return tag;
      }
   }

   @Override
   protected void rebuildWidgets() {
      try {
         this.keepFocusAndRebuild();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("rebuilding the page", var2);
      }
   }

   private void keepFocusAndRebuild() {
      if (this.keepFocus == null && this.getFocused() != null) {
         for (Entry<String, Button> e : this.buttons.entrySet()) {
            if (e.getValue() == this.getFocused()) {
               this.keepFocus = e.getKey();
            }
         }
      }

      super.rebuildWidgets();
   }

   @Override
   protected void init() {
      try {
         this.openPage();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("building the page", var2);
      }
   }

   private void openPage() {
      this.focusRestored = false;
      this.build();
      String tag = focusAfter(this.keepFocus, this.buttons.keySet());
      this.keepFocus = null;
      if (tag != null) {
         this.setFocused(this.buttons.get(tag));
         this.focusRestored = true;
      }
   }

   @Override
   protected void setInitialFocus() {
      try {
         this.firstFocus();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("the first focus", var2);
      }
   }

   private void firstFocus() {
      if (this.focusRestored) {
         this.focusRestored = false;
      } else {
         super.setInitialFocus();
      }
   }

   private void build() {
      this.pw = fit(this.width, 300);
      this.ph = fit(this.height, 190);
      this.px = (this.width - this.pw) / 2;
      this.py = Math.max(4, (this.height - this.ph) / 2);
      int bottom = this.py + this.ph - 28;
      int mid = this.py + vy(100, this.ph);
      this.buttons.clear();
      switch (this.page) {
         case 0:
            this.add("skip", Tr.t("Skip"), null, this.px + 12, bottom, bw(80, this.pw), this::finish);
            this.add("next", Tr.t("Show me around"), null, this.px + this.pw - 12 - bw(120, this.pw), bottom, bw(120, this.pw), () -> this.go(1));
            return;
         case 1:
            boolean rtlGame = Language.getInstance().isDefaultRightToLeft();
            this.add("look-", arrow(-1, rtlGame), Tr.t("Previous look"), this.px + 40, mid, 20, () -> this.pickTheme(-1));
            this.add("look+", arrow(1, rtlGame), Tr.t("Next look"), this.px + this.pw - 60, mid, 20, () -> this.pickTheme(1));
            break;
         case 2:
            SkyLyricsConfig.Layout[] layouts = new SkyLyricsConfig.Layout[]{
               SkyLyricsConfig.Layout.WORLD, SkyLyricsConfig.Layout.ARC, SkyLyricsConfig.Layout.LINES
            };
            int w3 = bw(84, this.pw);
            int x = this.px + (this.pw - 3 * w3 - 16) / 2;

            for (SkyLyricsConfig.Layout layout : layouts) {
               String name = layoutName(layout);
               this.add(
                  "layout" + layout.ordinal(),
                  this.cfg.layout == layout ? "> " + name + " <" : name,
                  Narration.join(name, this.cfg.layout == layout ? Tr.t("selected") : ""),
                  x,
                  mid - 24,
                  w3,
                  () -> {
                     this.pickLayout(layout);
                     this.rebuild();
                  }
               );
               x += w3 + 8;
            }
            break;
         case 3:
            this.add(
               "demo",
               this.cfg.demoMode ? Tr.t("Demo song: on") : Tr.t("Demo song: off"),
               null,
               this.px + 70 * this.pw / 300,
               demoY(this.py, this.ph),
               this.pw - 140 * this.pw / 300,
               () -> {
                  this.cfg.demoMode = !this.cfg.demoMode;
                  this.unsaved = true;
                  SkyLyricsClient mod = SkyLyricsClient.get();
                  if (mod != null) {
                     mod.tracker().refresh();
                  }

                  this.rebuild();
               }
            );
            break;
         case 4:
            this.add("back", Tr.t("Back"), null, this.px + 12, bottom, bw(60, this.pw), () -> this.go(3));
            this.add("settings", Tr.t("All settings"), null, this.px + this.pw / 2 - bw(100, this.pw) / 2, bottom, bw(100, this.pw), () -> {
               this.finish();
               this.setScreen(new SkyLyricsScreen(this.parent));
            });
            this.add("done", Tr.t("Done"), null, this.px + this.pw - 12 - bw(60, this.pw), bottom, bw(60, this.pw), this::finish);
            return;
      }

      this.add("back", Tr.t("Back"), null, this.px + 12, bottom, bw(60, this.pw), () -> this.go(this.page - 1));
      this.add("next", Tr.t("Next"), null, this.px + this.pw - 12 - bw(60, this.pw), bottom, bw(60, this.pw), () -> this.go(this.page + 1));
   }

   private void add(String tag, String label, @Nullable String spoken, int x, int y, int w, Runnable action) {
      Builder builder = Button.builder(Component.literal(label), b -> {
         try {
            this.keepFocus = this.getFocused() == b ? tag : null;
            action.run();
            this.keepFocus = null;
            this.afterKeyboardAction();
         } catch (LinkageError | RuntimeException var5x) {
            this.fault.failed("a button", var5x);
         }
      }).bounds(x, y, w, 20);
      if (spoken != null) {
         builder.createNarration(say -> Component.translatable("gui.narrate.button", Component.literal(spoken)));
      }

      Button button = builder.build();
      this.buttons.put(tag, button);
      this.addRenderableWidget(button);
   }

   private void rebuild() {
      this.rebuildWidgets();
   }

   private void go(int to) {
      this.page = Mth.clamp(to, 0, 4);
      this.rebuild();
   }

   void pickTheme(int step) {
      this.theme = stepLook(this.theme, step);
      Themes.apply(Themes.ALL.get(this.theme), this.cfg);
      this.unsaved = true;
   }

   void pickLayout(SkyLyricsConfig.Layout layout) {
      this.cfg.layout = layout;
      this.unsaved = true;
   }

   static String layoutName(SkyLyricsConfig.Layout layout) {
      return switch (layout) {
         case WORLD -> Tr.t("World");
         case ARC -> Tr.t("Arc");
         case LINES -> Tr.t("Lines");
      };
   }

   static IntroPage content(
      int page, boolean mac, @Nullable Themes.Theme look, SkyLyricsConfig.Layout layout, @Nullable String settingsKey, @Nullable String libraryKey
   ) {
      return switch (page) {
         case 0 -> new IntroPage(
         "Beli's SkyLyrics",
         List.of(Tr.t("The lyrics of the song you're playing, floating in the sky and sung along in time."), Tr.t("Let's set it up. It takes a few seconds.")),
         List.of(),
         ""
      );
         case 1 -> new IntroPage(
         Tr.t("Pick a look"), List.of(Tr.t("You can change every part of it later.")), List.of(), look == null ? Tr.t("Custom") : look.name().get()
      );
         case 2 -> new IntroPage(Tr.t("Where should the lyrics go?"), List.of(), List.of(), Narration.join(layoutName(layout), layoutText(layout)));
         case 3 -> new IntroPage(
         Tr.t("Where the songs come from"),
         List.of(
            mac
               ? Tr.t(
                  "Play a song in the Music or Spotify app (browsers can't be read on a Mac) and its lyrics show up. If macOS asks if your launcher may control them, click OK."
               )
               : Tr.t("Play a song in Spotify or your music player and its lyrics show up by themselves."),
            Tr.t("Optional: Spotify Web (needs Premium and a free developer app) follows Spotify on any device."),
            Tr.t("No music right now? Try the demo song.")
         ),
         List.of(),
         ""
      );
         default -> new IntroPage(
         Tr.t("You're all set"),
         List.of(Tr.t("In a world, press these keys. You can change them in Minecraft's Controls settings.")),
         settingsKey == null && libraryKey == null
            ? List.of()
            : List.of(
               Tr.label(Tr.t("Settings"), settingsKey == null ? "-" : settingsKey), Tr.label(Tr.t("Song library"), libraryKey == null ? "-" : libraryKey)
            ),
         ""
      );
      };
   }

   private IntroPage content() {
      SkyLyricsClient mod = SkyLyricsClient.get();
      return content(
         this.page,
         SkyLyricsClient.mac(),
         this.theme < 0 ? null : Themes.ALL.get(this.theme),
         this.cfg.layout,
         mod != null && mod.openSettingsKey() != null ? mod.openSettingsKey().getTranslatedKeyMessage().getString() : null,
         mod != null && mod.libraryKey() != null ? mod.libraryKey().getTranslatedKeyMessage().getString() : null
      );
   }

   @Override
   public Component getNarrationMessage() {
      try {
         return (Component)(this.fault.hasFailed()
            ? CommonComponents.EMPTY
            : Component.literal(this.content().spokenOn(this.getTitle().getString(), place(this.page))));
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("its narration", var2);
         return CommonComponents.EMPTY;
      }
   }

   static String place(int page) {
      return Component.translatable("book.pageIndicator", page + 1, 5).getString();
   }

   @Override
   protected void updateNarrationState(NarrationElementOutput output) {
      try {
         if (!this.fault.hasFailed()) {
            this.narrateScreen(output);
         }
      } catch (LinkageError | RuntimeException var3) {
         this.fault.failed("its narration", var3);
      }
   }

   private void narrateScreen(NarrationElementOutput output) {
      super.updateNarrationState(output);
      String chosen = this.content().chosen();
      if (!chosen.isEmpty()) {
         output.add(NarratedElementType.HINT, Component.literal(chosen));
      }
   }

   private static String layoutText(SkyLyricsConfig.Layout layout) {
      return switch (layout) {
         case WORLD -> Tr.t("Words float around you in the world and drift up into the sky.");
         case ARC -> Tr.t("The line being sung, on a gentle curve across the sky.");
         case LINES -> Tr.t("The previous, current and next line, straight and centred.");
      };
   }

   private void finish() {
      this.cfg.introSeen = true;
      this.unsaved = false;
      save.accept(this.cfg);
      this.setScreen(this.parent);
   }

   @Override
   public void removed() {
      try {
         this.keepPicks();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failedClosing(var2);
      }
   }

   private void keepPicks() {
      if (this.unsaved) {
         this.unsaved = false;
         save.accept(this.cfg);
      }
   }

   @Override
   public void onClose() {
      try {
         this.finish();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("closing", var2);
      }
   }

   private void setScreen(@Nullable Screen screen) {
      this.minecraft.gui.setScreen(screen);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      try {
         if (!this.fault.hasFailed()) {
            this.drawBackdrop(g, mouseX, mouseY, partialTick);
         }
      } catch (LinkageError | RuntimeException var6) {
         ScreenFault.unclip();
         this.fault.failed("drawing", var6);
      }
   }

   private void drawBackdrop(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(g, mouseX, mouseY, partialTick);
      Ui.rect(g, this.px, this.py, this.pw, this.ph, 8, -15462375);
      Ui.outline(g, this.px, this.py, this.pw, this.ph, 8, -14015437);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      try {
         if (!this.fault.hasFailed()) {
            this.drawScreen(g, mouseX, mouseY, partialTick);
         }
      } catch (LinkageError | RuntimeException var6) {
         ScreenFault.unclip();
         this.fault.failed("drawing", var6);
      }
   }

   private void drawScreen(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(g, mouseX, mouseY, partialTick);
      int cx = this.px + this.pw / 2;
      IntroPage text = this.content();
      switch (this.page) {
         case 0:
            this.heading(g, text.heading(), this.py + vy(22, this.ph));
            this.lines(g, this.py + vy(50, this.ph), text.paragraphs().toArray(new String[0]));
            break;
         case 1:
            this.heading(g, text.heading(), this.py + vy(22, this.ph));
            this.lines(g, this.py + vy(42, this.ph), text.paragraphs().toArray(new String[0]));
            if (this.theme < 0) {
               String name = Ui.clip(this.font, Tr.t("Custom"), this.pw - 140 * this.pw / 300);
               g.text(this.font, Ui.visual(name), cx - this.font.width(name) / 2, this.py + vy(106, this.ph), -6515539, false);
            } else {
               Themes.Theme t = Themes.ALL.get(this.theme);
               SkyLyricsConfig look = t.preview();
               String name = Ui.clip(this.font, t.name().get(), this.pw - 140 * this.pw / 300);
               int color = look.colorMode == SkyLyricsConfig.ColorMode.FIXED ? look.color : 10909951;
               Component styled = Component.literal(name).withStyle(LyricsFont.sky(look).withColor(color));
               g.text(this.font, styled, cx - this.font.width(styled) / 2, this.py + vy(106, this.ph), -1, look.shadow);
            }
            break;
         case 2:
            this.heading(g, text.heading(), this.py + vy(22, this.ph));
            this.lines(g, this.py + vy(106, this.ph), layoutText(this.cfg.layout));
            break;
         case 3:
            this.heading(g, text.heading(), this.py + vy(22, this.ph));
            this.lines(g, this.py + vy(38, this.ph), text.paragraphs().toArray(new String[0]));
            break;
         case 4:
            this.heading(g, text.heading(), this.py + vy(22, this.ph));
            SkyLyricsClient mod = SkyLyricsClient.get();
            int y = this.lines(g, this.py + vy(40, this.ph), text.paragraphs().toArray(new String[0]));
            if (mod != null) {
               y = this.keyLine(g, Tr.t("Settings"), mod.openSettingsKey(), y + 2);
               this.keyLine(g, Tr.t("Song library"), mod.libraryKey(), y);
            }
      }

      this.dots(g, cx, this.py + this.ph - 40);
   }

   private void heading(GuiGraphicsExtractor g, String text, int y) {
      g.centeredText(this.font, Ui.visual(text), this.px + this.pw / 2, y, -856328);
   }

   private int lines(GuiGraphicsExtractor g, int y, String... paragraphs) {
      List<IntroScreen.Row> rows = rows(List.of(paragraphs), this.pw - 40, y, this.textLimit(), this.font::width);

      for (IntroScreen.Row row : rows) {
         g.centeredText(this.font, Ui.visual(row.text(), row.rtl()), this.px + this.pw / 2, row.y(), -6515539);
      }

      return rows.isEmpty() ? y : rows.get(rows.size() - 1).y() + 15;
   }

   private int keyLine(GuiGraphicsExtractor g, String what, @Nullable KeyMapping key, int y) {
      String name = key == null ? "-" : key.getTranslatedKeyMessage().getString();
      String label = Ui.clip(this.font, what, this.pw / 2 - 30);
      g.text(this.font, Ui.visual(label), this.px + this.pw / 2 - 10 - this.font.width(label), y, -6515539, false);
      int w = this.font.width(name) + 10;
      Ui.rect(g, this.px + this.pw / 2 + 4, y - 3, w, 14, 3, -13949642);
      g.text(this.font, Ui.visual(name), this.px + this.pw / 2 + 9, y, -856328, false);
      return y + 18;
   }

   private void dots(GuiGraphicsExtractor g, int cx, int y) {
      int x = cx - 23;

      for (int i = 0; i < 5; i++) {
         Ui.rect(g, x + i * 10, y, 6, 6, 3, i == this.page ? -5867265 : -12963002);
      }
   }

   static List<String> wrapBy(String text, int maxW, ToIntFunction<String> width) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String next = line.isEmpty() ? word : line + " " + word;
         if (width.applyAsInt(next) > maxW && !line.isEmpty()) {
            out.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(next);
         }
      }

      if (!line.isEmpty()) {
         out.add(line.toString());
      }

      return out;
   }

   static record Row(String text, int y, boolean rtl) {
   }
}
