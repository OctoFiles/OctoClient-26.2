package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.media.DemoLibrary;
import dev.beli.skylyrics.media.HeardLibrary;
import dev.beli.skylyrics.media.Library;
import dev.beli.skylyrics.media.LibraryItem;
import dev.beli.skylyrics.media.LibraryPlaylist;
import dev.beli.skylyrics.media.SpotifyLibrary;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.render.CoverCache;
import dev.beli.skylyrics.util.TextCut;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BiFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public final class LibraryScreen extends Screen {
   private static final int HEADER_H = 52;
   private static final int TEXT_H = 22;
   static final int SEARCH_W = 130;
   private static final int SHELF_COVER = 84;
   private static final int SHELF_FLOOR = 12;
   private static final int TOGGLE_W = 18;
   static final int TABS_LEFT = 10;
   static final int TAB_PAD = 14;
   static final int TAB_GAP = 4;
   private static final long SEARCH_WAIT_NS = 350000000L;
   private static final float STAGGER = 0.03F;
   private static final float POP = 0.35F;
   private static final float TOAST_TIME = 3.0F;
   private static final float RETRY_AFTER = 4.0F;
   private static final int AUTO_RETRIES = 3;
   private static final int QUEUE = 50;
   private static LibraryScreen.Section lastSection = LibraryScreen.Section.LIKED;
   @Nullable
   private final Screen parent;
   private final SkyLyricsClient mod = SkyLyricsClient.get();
   @Nullable
   private Library library;
   private boolean demo;
   private LibraryScreen.Section section = lastSection;
   private final Map<LibraryScreen.Section, LibraryScreen.Shelf> shelves = new EnumMap<>(LibraryScreen.Section.class);
   @Nullable
   private LibraryScreen.Shelf opened;
   private String openedName = "";
   private String query = "";
   private boolean typing;
   private long typedAt;
   private boolean searchDirty;
   private long openedAtNs = -4611686018427387904L;
   private long closedAtNs = -4611686018427387904L;
   private boolean swallowSpace;
   private int selected = -1;
   private int signInFocus = -1;
   private int openedFrom = -1;
   @Nullable
   private LibraryPlaylist openedList;
   private boolean keyboardLast;
   private boolean wheelPick;
   private final PickInView picks = new PickInView();
   private boolean sayResults;
   private boolean sayNewSection;
   private int stop = -1;
   private boolean footer;
   private String lastStatus = "";
   private boolean closed;
   @Nullable
   private CompletableFuture<String> playing;
   private String playingTitle = "";
   private String toast = "";
   private float toastAge = 3.0F;
   private float clock;
   private long lastFrame;
   private final ClickRescue rescue = new ClickRescue();
   private final ClickRescue.Target rescueTarget = new ClickRescue.Target() {
      {
         Objects.requireNonNull(LibraryScreen.this);
      }

      @Override
      public boolean click(MouseButtonEvent event) {
         return LibraryScreen.this.mouseClicked(event, false);
      }

      @Override
      public boolean drag(MouseButtonEvent event, double dx, double dy) {
         return false;
      }

      @Override
      public boolean release(MouseButtonEvent event) {
         return false;
      }
   };
   private float openAnim;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int viewX;
   private int viewY;
   private int viewW;
   private int viewH;
   private int cols;
   private int cellW;
   private int cellH;
   private int shelfRows;
   private int shelfStride;
   private float carPos;
   private final ScrollSteps carouselSteps = new ScrollSteps();
   private String tip = "";
   private final ScreenFault fault = new ScreenFault("the song library", this::leaveAfterError);
   private boolean closeKeyHeld;
   private int heardClears;
   @Nullable
   private LibraryScreen.Banner banner;
   private static final int FOOTER_RING = 5;
   private static final int GRID_PAD = 3;
   private static final int STOP_BANNER = 0;
   private static final int STOP_VIEW = 1;
   private static final int STOP_CHIP = 2;
   static final int RECENT = 6;
   private static final int CHIP_H = 16;
   private static final int CHIP_GAP = 6;
   private final Map<String, String> initials = new LinkedHashMap<String, String>() {
      {
         Objects.requireNonNull(LibraryScreen.this);
      }

      @Override
      protected boolean removeEldestEntry(Entry<String, String> eldest) {
         return this.size() > 512;
      }
   };
   static final int ERROR_LINES = 3;
   private final LibraryScreen.Wrap toastWrap = new LibraryScreen.Wrap(2);
   private final LibraryScreen.Wrap errorWrap = new LibraryScreen.Wrap(3);
   private final LibraryScreen.Wrap carouselWrap = new LibraryScreen.Wrap(3);
   private final MessageNarration message = new MessageNarration();

   public LibraryScreen(@Nullable Screen parent) {
      super(Component.literal(Tr.t("Song library")));
      this.parent = parent;
      KeyMapping open = this.mod.libraryKey();
      this.closeKeyHeld = open != null && open.isDown();
   }

   @Override
   public boolean keyReleased(KeyEvent event) {
      try {
         return this.onKeyUp(event);
      } catch (LinkageError | RuntimeException var3) {
         return this.fault.failed("a key release", var3);
      }
   }

   private boolean onKeyUp(KeyEvent event) {
      KeyMapping open = this.mod.libraryKey();
      if (open != null && open.matches(event)) {
         this.closeKeyHeld = false;
      }

      return false;
   }

   static boolean stillTrying(boolean tried, boolean canBrowse) {
      return tried && !canBrowse;
   }

   @Override
   protected void init() {
      try {
         this.openLibrary();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("opening", var2);
      }
   }

   private void openLibrary() {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      this.demo = stillTrying(this.demo, this.mod.spotify().canBrowse());
      boolean wantDemo = this.demo || cfg.demoMode;
      Library next = (Library)(wantDemo
         ? new DemoLibrary()
         : (this.mod.spotify().canBrowse() ? this.mod.library() : (cfg.recentSongs ? this.mod.heard() : null)));
      if (!keepsLists(this.library, next, this.heardClears) && (next != null || this.library != null)) {
         this.library = next;
         this.heardClears = next instanceof HeardLibrary heard ? heard.clears() : 0;
         this.shelves.values().forEach(LibraryScreen.Shelf::cancel);
         this.shelves.clear();
         this.closeOpened();
         this.selected = -1;
         this.stop = -1;
         this.footer = false;
      }

      if (this.library instanceof HeardLibrary && this.section == LibraryScreen.Section.PLAYLISTS) {
         this.section = LibraryScreen.Section.LIKED;
      }
   }

   static boolean keepsLists(@Nullable Library shown, @Nullable Library next, int clearsSeen) {
      boolean same = next instanceof DemoLibrary ? shown instanceof DemoLibrary : next == shown;
      return same && (!(next instanceof HeardLibrary heard) || heard.clears() == clearsSeen);
   }

   @Nullable
   private LibraryScreen.Shelf shelf() {
      if (this.library == null) {
         return null;
      } else if (this.opened != null) {
         return this.opened;
      } else {
         Library lib = this.library;
         return this.shelves.computeIfAbsent(this.section, s -> sectionShelf(lib, s, this.query.strip(), () -> (double)this.clock));
      }
   }

   static LibraryScreen.Shelf sectionShelf(Library lib, LibraryScreen.Section s, String q, DoubleSupplier clock) {
      LibraryScreen.Shelf shelf = new LibraryScreen.Shelf(switch (s) {
         case SEARCH -> offset -> lib.search(q, offset);
         case LIKED -> lib::liked;
         case PLAYLISTS -> lib::playlists;
      }, s != LibraryScreen.Section.PLAYLISTS, clock);
      if (s == LibraryScreen.Section.SEARCH && q.isEmpty()) {
         shelf.next = -1;
         shelf.loaded = true;
      } else {
         shelf.more();
      }

      return shelf;
   }

   private static String message(@Nullable Throwable error) {
      return SpotifyLibrary.errorText(error);
   }

   static int panelW(int screenW) {
      return Math.min(460, screenW - 16);
   }

   static int viewWidth(int pw) {
      return pw - 24;
   }

   static int panelH(int screenH) {
      return Math.min(300, screenH - 16);
   }

   static int cellHeight(int viewW) {
      return LibraryGrid.cellWidth(viewW) + 22;
   }

   static int viewHeight(int screenH, int stripH) {
      return panelH(screenH) - 52 - 12 - (stripH > 0 ? stripH + 3 : 0);
   }

   private void layout() {
      this.pw = panelW(this.width);
      this.ph = panelH(this.height);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2 + Math.round((1.0F - this.openAnim) * 8.0F);
      this.viewX = this.px + 12;
      this.viewW = viewWidth(this.pw);
      this.viewY = this.py + 52 + 6 + this.bannerH();
      this.viewH = viewHeight(this.height, this.heardMode() ? this.bannerStripH() : 0);
      this.cols = LibraryGrid.columns(this.viewW);
      this.cellW = LibraryGrid.cellWidth(this.viewW);
      this.cellH = cellHeight(this.viewW);
      this.shelfRows = LibraryViews.shelfRows(this.viewH - 22 - 4, 96);
      this.shelfStride = 92;
   }

   private boolean heardMode() {
      return this.library instanceof HeardLibrary;
   }

   private int bannerH() {
      return this.heardMode() ? this.bannerStripH() + 3 : 0;
   }

   private int bannerStripH() {
      return this.banner().height();
   }

   private int bannerRoom() {
      return this.banner().room();
   }

   private int bannerButtonW() {
      return this.banner().buttonW();
   }

   static int bannerButtonW(int labelW) {
      return labelW + 14;
   }

   static int bannerRoom(int screenW, int buttonW) {
      return panelW(screenW) - 20 - buttonW - 24;
   }

   private LibraryScreen.Banner banner() {
      LibraryScreen.BannerKey key = new LibraryScreen.BannerKey(this.mod.spotify().account(), this.width, this.font, Language.getInstance());
      LibraryScreen.Banner b = this.banner;
      if (b != null && b.key().equals(key)) {
         return b;
      } else {
         int bw = bannerButtonW(this.font.width(Tr.t("Open Music tab")));
         int room = bannerRoom(this.width, bw);
         String text = this.signInText();
         int sh = LibraryViews.bannerStripH(this.font.width(text), room);
         FormattedCharSequence[] lines;
         if (sh == 16) {
            lines = new FormattedCharSequence[]{Ui.visual(Ui.clip(this.font, text, room))};
         } else {
            List<FormattedText> split = this.font.getSplitter().splitLines(text, room, Style.EMPTY);
            boolean rtl = Ui.paragraphRtl(text);
            lines = new FormattedCharSequence[Math.min(2, split.size())];

            for (int i = 0; i < lines.length; i++) {
               String line = split.get(i).getString();
               if (i == 1 && split.size() > 2) {
                  line = Ui.clip(this.font, line + " " + split.get(2).getString(), room);
               }

               lines[i] = Ui.visual(line, rtl);
            }
         }

         this.banner = b = new LibraryScreen.Banner(key, sh, bw, room, lines);
         return b;
      }
   }

   private LibraryScreen.Section[] sections() {
      return this.heardMode() ? new LibraryScreen.Section[]{LibraryScreen.Section.SEARCH, LibraryScreen.Section.LIKED} : LibraryScreen.Section.values();
   }

   private SkyLyricsConfig.LibraryView view() {
      return SkyLyricsConfig.get().libraryView;
   }

   private int carSize() {
      return carSize(this.viewW, this.viewH);
   }

   static int carSize(int viewW, int viewH) {
      return Math.max(40, Math.min(Math.min(viewH - 22 - 16, viewW / 3), 130));
   }

   private int contentHeight(LibraryScreen.Shelf shelf) {
      return LibraryGrid.contentHeight(shelf.items.size(), this.cols, this.cellH, 3, shelf.pending != null, !shelf.error.isEmpty())
         + 10 * (this.gridErrorLines(shelf) - 1)
         + (this.footer ? 5 : 0);
   }

   private int footerY(LibraryScreen.Shelf shelf, int top, int lines) {
      return top + this.contentHeight(shelf) - (this.footer ? 5 : 0) - 12 - 10 * (lines - 1);
   }

   private boolean footerShown(LibraryScreen.Shelf shelf) {
      return !shelf.items.isEmpty() && (shelf.pending != null || !shelf.error.isEmpty());
   }

   private boolean footerFailed(LibraryScreen.Shelf shelf) {
      return this.footerShown(shelf) && shelf.pending == null;
   }

   private static boolean towardFooter(KeyEvent event, SkyLyricsConfig.LibraryView mode) {
      return LibraryKeys.towardFooter(mode, event.isRight(), event.isDown());
   }

   private int pastCard(LibraryScreen.Shelf shelf) {
      return LibraryKeys.pastCard(this.view(), this.selected, this.cols, this.shelfRows, shelf.items.size());
   }

   private int pageStep(SkyLyricsConfig.LibraryView mode) {
      return switch (mode) {
         case GRID -> LibraryGrid.pageRows(this.viewH, this.cellH, 3) * this.cols;
         case SHELF -> LibraryViews.shelfPageColumns(this.viewW, this.shelfStride) * this.shelfRows;
         case CAROUSEL -> 5;
      };
   }

   private String footerWords(LibraryScreen.Shelf shelf) {
      return Narration.footer(shelf.pending != null, Tr.t("Loading"), shelf.error, Tr.t("Try again"), Tr.t("button"));
   }

   private int gridErrorLines(LibraryScreen.Shelf shelf) {
      return shelf.pending == null && !shelf.error.isEmpty() ? this.errorLines(shelf.error).size() : 1;
   }

   private void drawLines(GuiGraphicsExtractor g, List<String> lines, String text, int y) {
      boolean rtl = Ui.paragraphRtl(text);

      for (int i = 0; i < lines.size(); i++) {
         g.centeredText(this.font, Ui.visual(lines.get(i), rtl), this.px + this.pw / 2, y + 10 * i, -6515539);
      }
   }

   private float maxScroll(LibraryScreen.Shelf shelf) {
      if (this.view() == SkyLyricsConfig.LibraryView.SHELF) {
         return (float)LibraryViews.shelfMaxScroll(shelf.items.size(), this.shelfRows, this.shelfStride, 8, this.shelfTailW(shelf), this.viewW);
      } else {
         return this.view() == SkyLyricsConfig.LibraryView.CAROUSEL ? 0.0F : (float)Math.max(0, this.contentHeight(shelf) - this.viewH);
      }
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
      if (this.minecraft.level == null) {
         super.extractBackground(g, mouseX, mouseY, partialTick);
      }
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
      this.rescue.poll((double)mouseX, (double)mouseY, this.rescueTarget);
      long now = System.nanoTime();
      float dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      this.clock += dt;
      this.openAnim = Ui.approach(this.openAnim, 1.0F, dt, 12.0F);
      this.toastAge += dt;
      if (this.searchDirty && now - this.typedAt >= 350000000L) {
         this.searchDirty = false;
         LibraryScreen.Shelf old = this.shelves.remove(LibraryScreen.Section.SEARCH);
         if (old != null) {
            old.cancel();
         }

         this.selected = -1;
      }

      this.pollPlaying();
      if (this.opened != null) {
         this.opened.poll();
         if (this.opened.hidden) {
            this.openedWasHidden();
         }
      }

      this.mod.covers().upload();
      this.layout();
      boolean followPick = this.picks.follow(this.width, this.height);
      Controls.Frame f = new Controls.Frame(g, this.font, mouseX, mouseY, dt, true);
      Ui.rect(g, this.px - 1, this.py - 1, this.pw + 2, this.ph + 2, 9, 1342177280);
      Ui.rect(g, this.px, this.py, this.pw, this.ph, 8, -15462375);
      this.renderHeader(g, f);
      LibraryScreen.Shelf shelf = this.shelf();
      if (shelf == null) {
         this.renderSignIn(g, f);
      } else {
         shelf.poll();
         if (this.footer && !this.footerShown(shelf)) {
            this.footer = false;
            this.selected = this.pastCard(shelf);
            this.reveal(shelf);
            this.afterKeyboardAction();
         }

         String status = this.footer ? this.footerWords(shelf) : this.statusWords(shelf);
         if (!status.equals(this.lastStatus)) {
            this.lastStatus = status;
            this.afterKeyboardAction();
         }

         if (followPick && this.stop < 0) {
            if (this.footer) {
               shelf.scrollTarget = Float.MAX_VALUE;
            } else {
               this.reveal(shelf);
            }
         }

         shelf.scrollTarget = Mth.clamp(shelf.scrollTarget, 0.0F, this.maxScroll(shelf));
         shelf.scroll = Ui.approach(shelf.scroll, shelf.scrollTarget, dt, 18.0F);
         if (this.view() == SkyLyricsConfig.LibraryView.SHELF && Ui.inside((double)mouseX, (double)mouseY, this.viewX, this.viewY, this.viewW, this.viewH)) {
            int hit = this.shelfHitAt(shelf, (double)mouseX, (double)mouseY);
            int was = this.selected;
            this.selected = LibraryKeys.afterShelfFrame(this.selected, hit, this.wheelPick);
            if (this.selected != was) {
               this.footer = false;
               this.picks.scrolledAway();
            }
         }
         boolean nearEnd = switch (this.view()) {
            case SHELF -> shelf.scrollTarget + (float)(this.shelfStride * 2) > this.maxScroll(shelf);
            case CAROUSEL -> this.selected >= shelf.items.size() - 6;
            default -> LibraryGrid.nearEnd(shelf.scrollTarget, this.viewH, this.contentHeight(shelf), this.cellH, this.selected, shelf.items.size(), this.cols);
         };
         if (nearEnd
            && LibraryKeys.mayLoadMore(this.opened == null && this.section == LibraryScreen.Section.SEARCH, this.searchDirty)
            && (shelf.error.isEmpty() || !shelf.items.isEmpty() && this.clock >= shelf.retryAt && shelf.failures < 3)) {
            shelf.more();
         }

         if (this.view() == SkyLyricsConfig.LibraryView.CAROUSEL && this.selected < 0 && !shelf.items.isEmpty() && !this.searchDirty) {
            this.selected = 0;
         }

         this.carPos = LibraryViews.ease(this.carPos, (float)Mth.clamp(this.selected, 0, Math.max(0, shelf.items.size() - 1)), dt, 12.0F);
         this.renderShelf(g, f, shelf);
      }

      this.renderToast(g);
      if (!this.tip.isEmpty()) {
         int w = this.font.width(this.tip) + 8;
         int tx = this.px + this.pw - 10 - w;
         Ui.rect(g, tx, this.py + 52 + 2, w, 12, 4, -267382250);
         g.text(this.font, Ui.visual(this.tip), tx + 4, this.py + 52 + 5, -856328, false);
         this.tip = "";
      }
   }

   private void renderHeader(GuiGraphicsExtractor g, Controls.Frame f) {
      Ui.rect(g, this.px + 10, this.py + 9, 16, 16, 4, -5867265);
      g.centeredText(this.font, "♪", this.px + 18, this.py + 13, -1);
      int textRoom = Ui.headerRoom(this.px + 31, this.library != null ? this.searchX() : this.px + this.pw - 22);
      g.text(this.font, Ui.visual(Ui.clip(this.font, Tr.t("Song library"), textRoom)), this.px + 31, this.py + 8, -856328, false);
      String subtitle = this.library == null
         ? Tr.t("Your Spotify songs")
         : (
            this.library instanceof DemoLibrary
               ? Tr.t("Made-up songs, for trying it out")
               : (this.heardMode() ? Tr.t("Songs you've played lately") : Tr.t("From your Spotify"))
         );
      g.text(this.font, Ui.visual(Ui.clip(this.font, subtitle, textRoom)), this.px + 31, this.py + 18, -7699805, false);
      int cx = this.px + this.pw - 22;
      boolean closeHover = Ui.inside((double)f.mx(), (double)f.my(), cx, this.py + 8, 14, 14);
      if (closeHover) {
         Ui.rect(g, cx, this.py + 8, 14, 14, 4, -13160635);
      }

      g.centeredText(this.font, "×", cx + 7, this.py + 11, closeHover ? -1 : -6515539);
      if (this.library != null) {
         int sx = this.searchX();
         boolean hover = Ui.inside((double)f.mx(), (double)f.my(), sx, this.py + 8, 130, 15);
         Ui.rect(g, sx, this.py + 8, 130, 15, 4, !this.typing && !hover ? -13949642 : -13160635);
         if (this.typing) {
            Ui.outline(g, sx, this.py + 8, 130, 15, 4, -5867265);
         }

         String shown = this.query.isEmpty() && !this.typing ? Tr.t("Search songs") : this.query;
         String clipped = shown.length() > 0 && this.font.width(shown) > 110 ? "…" + this.tail(shown, 104) : shown;
         boolean blinkOn = this.clock % 1.0F < 0.55F;
         g.text(this.font, "⌕", sx + 5, this.py + 12, -7699805, false);

         for (SearchLine.Piece piece : SearchLine.pieces(clipped, sx + 15, this.typing, blinkOn, this.font::width)) {
            g.text(this.font, piece.text(), piece.x(), this.py + 12, this.query.isEmpty() && !this.typing ? -7699805 : -856328, false);
         }
      }

      int y = this.py + 31;
      if (this.opened != null) {
         String back = "‹ " + Tr.t("Playlists");
         int w = this.font.width(back) + 14;
         boolean hover = Ui.inside((double)f.mx(), (double)f.my(), this.px + 10, y, w, 14);
         Ui.rect(g, this.px + 10, y, w, 14, 7, hover ? -13160635 : -13949642);
         g.text(this.font, Ui.visual(back), this.px + 17, y + 3, -856328, false);
         g.text(this.font, Ui.visual(Ui.clip(this.font, this.openedName, this.pw - w - 100)), this.px + 18 + w, y + 3, -6515539, false);
      } else if (this.library != null) {
         int x = this.px + 10;

         for (LibraryScreen.Section s : this.sections()) {
            String name = this.sectionName(s);
            int w = this.font.width(name) + 14;
            boolean hover = Ui.inside((double)f.mx(), (double)f.my(), x, y, w, 14);
            if (s == this.section) {
               Ui.rect(g, x, y, w, 14, 7, 1084651775);
            } else if (hover) {
               Ui.rect(g, x, y, w, 14, 7, 352321535);
            }

            g.text(this.font, Ui.visual(name), x + 7, y + 3, s == this.section ? -1 : (hover ? -856328 : -6515539), false);
            x += w + 4;
         }
      }

      if (this.library != null) {
         this.renderViewToggle(g, f, y);
      }

      g.fill(this.px + 10, this.py + 52 - 1, this.px + this.pw - 10, this.py + 52, -14015437);
      if (this.heardMode()) {
         this.renderBanner(g, f);
      }
   }

   private void renderBanner(GuiGraphicsExtractor g, Controls.Frame f) {
      LibraryScreen.Banner strip = this.banner();
      int y = this.py + 52 + 3;
      int bw = strip.buttonW();
      int sh = strip.height();
      Ui.rect(g, this.px + 10, y, this.pw - 20, sh, 5, -14936283);

      for (int i = 0; i < strip.lines().length; i++) {
         g.text(this.font, strip.lines()[i], this.px + 16, y + (sh == 16 ? 4 : 3 + i * 10), -6515539, false);
      }

      int bx = this.px + this.pw - 10 - bw - 2;
      int by = bannerButtonY(y, sh);
      Controls.drawButton(f, bx, by, bw, 14, Tr.t("Open Music tab"), Ui.inside((double)f.mx(), (double)f.my(), bx, by, bw, 14), true, true);
      if (this.onStop(0, 0)) {
         Ui.outline(g, bx - 2, by - 2, bw + 4, 18, 7, -856328);
      }
   }

   private static int bannerButtonY(int stripY, int stripH) {
      return stripY + (stripH - 14) / 2;
   }

   private List<int[]> stops() {
      List<int[]> out = new ArrayList<>();
      if (this.library == null) {
         return out;
      } else {
         if (this.heardMode()) {
            out.add(new int[]{0, 0});
         }

         for (int i = 0; i < SkyLyricsConfig.LibraryView.values().length; i++) {
            out.add(new int[]{1, i});
         }

         if (this.chipsShown()) {
            for (int i = 0; i < this.recentChips().size(); i++) {
               out.add(new int[]{2, i});
            }
         }

         return out;
      }
   }

   private boolean chipsShown() {
      return this.opened == null && this.section == LibraryScreen.Section.SEARCH && this.query.isBlank() && !recentSearches().isEmpty();
   }

   private boolean onStop(int kind, int which) {
      if (this.stop < 0) {
         return false;
      } else {
         List<int[]> all = this.stops();
         return this.stop < all.size() && all.get(this.stop)[0] == kind && all.get(this.stop)[1] == which;
      }
   }

   private void pressStop(int[] at) {
      switch (at[0]) {
         case 0:
            this.openMusicTab();
            break;
         case 1:
            this.chooseView(at[1]);
            break;
         default:
            this.edit(recentSearches().get(at[1]));
            this.typedAt = 0L;
            this.stop = -1;
            this.sayResults = true;
            this.typing = LibraryKeys.typingAfterRecentSearch();
      }
   }

   private void chooseView(int index) {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      cfg.libraryView = SkyLyricsConfig.LibraryView.values()[index];
      cfg.save();
      this.typing = false;
      this.footer = false;
      LibraryScreen.Shelf current = this.shelf();
      if (current != null) {
         current.scrollTarget = 0.0F;
         current.scroll = 0.0F;
         this.carPos = (float)Math.max(0, this.selected);
         this.reveal(current);
      }
   }

   private String stopNarration(int[] at) {
      return switch (at[0]) {
         case 0 -> Narration.join(this.signInText(), Narration.button(Tr.t("Open Music tab"), Tr.t("button")));
         case 1 -> {
            SkyLyricsConfig.LibraryView v = SkyLyricsConfig.LibraryView.values()[at[1]];

            String name = switch (v) {
               case GRID -> Tr.t("Grid");
               case SHELF -> Tr.t("Shelf");
               case CAROUSEL -> Tr.t("Carousel");
            };
            yield Narration.join(name, Tr.t("button"), v == this.view() ? Tr.t("selected") : "");
         }
         default -> Narration.join(Tr.t("Recent searches"), recentSearches().get(at[1]), Tr.t("button"));
      };
   }

   private int toggleX(int i) {
      return this.px + viewButtonsLeft(this.pw) + i * 20;
   }

   static int viewButtonsLeft(int pw) {
      return pw - 10 - 54 - 4;
   }

   private void renderViewToggle(GuiGraphicsExtractor g, Controls.Frame f, int y) {
      SkyLyricsConfig.LibraryView[] views = SkyLyricsConfig.LibraryView.values();

      for (int i = 0; i < views.length; i++) {
         int x = this.toggleX(i);
         boolean on = views[i] == this.view();
         boolean hover = Ui.inside((double)f.mx(), (double)f.my(), x, y, 18, 14);
         Ui.rect(g, x, y, 18, 14, 5, on ? 1084651775 : (hover ? -13160635 : -13949642));
         int c = on ? -1 : (hover ? -856328 : -6515539);
         int cx = x + 9;
         int cy = y + 7;
         switch (views[i]) {
            case GRID:
               g.fill(cx - 4, cy - 4, cx - 1, cy - 1, c);
               g.fill(cx + 1, cy - 4, cx + 4, cy - 1, c);
               g.fill(cx - 4, cy + 1, cx - 1, cy + 4, c);
               g.fill(cx + 1, cy + 1, cx + 4, cy + 4, c);
               break;
            case SHELF:
               g.fill(cx - 5, cy - 4, cx + 5, cy - 3, c);
               g.fill(cx - 5, cy + 3, cx + 5, cy + 4, c);
               g.fill(cx - 4, cy - 2, cx - 1, cy + 2, c);
               g.fill(cx + 1, cy - 2, cx + 4, cy + 2, c);
               break;
            case CAROUSEL:
               g.fill(cx - 5, cy - 2, cx - 3, cy + 2, c);
               g.fill(cx - 2, cy - 4, cx + 2, cy + 4, c);
               g.fill(cx + 3, cy - 2, cx + 5, cy + 2, c);
         }

         if (this.onStop(1, i)) {
            Ui.outline(g, x - 2, y - 2, 22, 18, 7, -856328);
         }

         if (hover) {
            this.tip = switch (views[i]) {
               case GRID -> Tr.t("Grid");
               case SHELF -> Tr.t("Shelf");
               case CAROUSEL -> Tr.t("Carousel");
            };
         }
      }
   }

   private String tail(String text, int maxW) {
      return TextCut.suffix(text, t -> this.font.width(t) <= maxW);
   }

   private int searchX() {
      return this.px + this.pw - 30 - 130;
   }

   private String sectionName(LibraryScreen.Section s) {
      return switch (s) {
         case SEARCH -> Tr.t("Search");
         case LIKED -> this.heardMode() ? Tr.t("Recently heard") : Tr.t("Liked songs");
         case PLAYLISTS -> Tr.t("Playlists");
      };
   }

   private void renderShelf(GuiGraphicsExtractor g, Controls.Frame f, LibraryScreen.Shelf shelf) {
      boolean searchView = this.opened == null && this.section == LibraryScreen.Section.SEARCH;
      if (searchView && this.searchDirty && !this.query.isBlank()) {
         this.searching(g, Tr.t("Searching"));
      } else if (shelf.items.isEmpty()) {
         if (shelf.waiting()) {
            this.searching(g, searchView ? Tr.t("Searching") : Tr.t("Loading"));
         } else if (searchView && this.query.isBlank() && !recentSearches().isEmpty()) {
            this.renderRecent(g, f);
         } else if (shelf.error.isEmpty()) {
            String empty = this.emptyText();
            if (this.opened != null) {
               List<String> lines = this.errorLines(empty);
               this.drawLines(g, lines, empty, errorTop(this.viewY + this.viewH / 2, lines.size()));
            } else {
               g.centeredText(
                  this.font, Ui.visual(Ui.clip(this.font, empty, this.viewW - 20)), this.px + this.pw / 2, this.viewY + this.viewH / 2 - 10, -6515539
               );
            }
         } else {
            List<String> lines = this.errorLines(shelf.error);
            this.drawLines(g, lines, shelf.error, errorTop(this.viewY + this.viewH / 2, lines.size()));
            int rw = Controls.buttonW(this.font.width(Tr.t("Try again")), 80);
            int bx = this.px + this.pw / 2 - rw / 2;
            int by = this.viewY + this.viewH / 2 + 4;
            Controls.drawButton(f, bx, by, rw, 16, Tr.t("Try again"), Ui.inside((double)f.mx(), (double)f.my(), bx, by, rw, 16), true, true);
            Ui.outline(f.g(), bx - 2, by - 2, rw + 4, 20, 6, -856328);
         }
      } else {
         Track now = this.mod.tracker().track();
         boolean moving = this.mod.tracker().playing();
         boolean inView = Ui.inside((double)f.mx(), (double)f.my(), this.viewX, this.viewY, this.viewW, this.viewH);
         if (this.view() == SkyLyricsConfig.LibraryView.SHELF) {
            this.renderRows(g, f, shelf, now, moving, inView);
         } else if (this.view() == SkyLyricsConfig.LibraryView.CAROUSEL) {
            this.renderCarousel(g, shelf, now, moving);
         } else {
            if (ClipBox.open(g, this.viewX - 4, this.viewY, this.viewX + this.viewW + 4, this.viewY + this.viewH)) {
               try {
                  int top = this.viewY + 3 - Math.round(shelf.scroll);
                  int chosen = this.footer ? -1 : this.selected;
                  int[] seen = LibraryGrid.visibleRange(Math.round(shelf.scroll), this.viewH, this.cellH, this.cols, shelf.items.size(), 3);

                  for (int i = seen[0]; i < seen[1]; i++) {
                     int x = this.viewX + i % this.cols * (this.cellW + 8);
                     int y = top + i / this.cols * (this.cellH + 8);
                     if (y + this.cellH >= this.viewY && y <= this.viewY + this.viewH) {
                        boolean hover = inView && Ui.inside((double)f.mx(), (double)f.my(), x, y, this.cellW, this.cellH);
                        float lift = Ui.approach(shelf.lift.get(i), !hover && i != chosen ? 0.0F : 1.0F, f.dt(), 14.0F);
                        shelf.lift.set(i, lift);
                        float t = Mth.clamp((this.clock - shelf.born.get(i)) / 0.35F, 0.0F, 1.0F);
                        if (!(t <= 0.0F)) {
                           Object entry;
                           boolean var10000;
                           label210: {
                              entry = shelf.items.get(i);
                              if (entry instanceof LibraryItem item && LibraryGrid.isPlaying(item, now)) {
                                 var10000 = true;
                                 break label210;
                              }

                              var10000 = false;
                           }

                           boolean current = var10000;
                           this.renderCard(g, entry, x, y, LibraryGrid.popIn(t), t, lift, i == chosen, current, moving);
                        }
                     }
                  }

                  if (shelf.pending != null) {
                     int y = this.footerY(shelf, top, 1);
                     g.centeredText(this.font, Ui.visual(Tr.t("Loading") + ".".repeat(1 + (int)(this.clock * 3.0F) % 3)), this.px + this.pw / 2, y, -7699805);
                  } else if (!shelf.error.isEmpty()) {
                     List<String> lines = this.errorLines(shelf.error);
                     this.drawLines(g, lines, shelf.error, this.footerY(shelf, top, lines.size()));
                  }

                  if (this.footer && this.footerShown(shelf)) {
                     List<String> lines = shelf.pending != null ? List.of(Tr.t("Loading") + "...") : this.errorLines(shelf.error);
                     int w = 0;

                     for (String line : lines) {
                        w = Math.max(w, this.font.width(line));
                     }

                     int y = this.footerY(shelf, top, lines.size());
                     Ui.outline(g, this.px + this.pw / 2 - w / 2 - 5, y - 4, w + 10, 10 * lines.size() + 6, 6, -856328);
                  }
               } finally {
                  g.disableScissor();
               }
            }

            float max = this.maxScroll(shelf);
            if (max > 0.0F) {
               int barH = Math.max(16, this.viewH * this.viewH / (this.viewH + Math.round(max)));
               int barY = this.viewY + Math.round((float)(this.viewH - barH) * (shelf.scroll / max));
               Ui.rect(g, this.px + this.pw - 7, barY, 2, barH, 1, -12963002);
            }
         }
      }
   }

   private List<String> shelfTail(LibraryScreen.Shelf shelf, int dots) {
      String line = LibraryViews.tailText(shelf.pending != null, shelf.error, Tr.t("Loading") + ".".repeat(dots));
      if (line.isEmpty()) {
         return List.of();
      } else {
         return shelf.pending != null ? List.of(Ui.clip(this.font, line, this.viewW - 20)) : this.errorLines(line);
      }
   }

   private int shelfTailW(LibraryScreen.Shelf shelf) {
      int w = 0;

      for (String line : this.shelfTail(shelf, 3)) {
         w = Math.max(w, this.font.width(line));
      }

      return w;
   }

   private static int shelfTailY(int top, int lines) {
      return top + 42 - 5 * (lines - 1);
   }

   private int shelfTop() {
      return this.viewY + Math.max(0, (this.viewH - 22 - 4 - 96 * this.shelfRows) / 2);
   }

   private void renderRows(GuiGraphicsExtractor g, Controls.Frame f, LibraryScreen.Shelf shelf, Track now, boolean moving, boolean inView) {
      int rowH = 96;
      int top = this.shelfTop();
      int left = Math.round(shelf.scroll);
      int width = LibraryViews.shelfWidth(shelf.items.size(), this.shelfRows, this.shelfStride, 8);
      int chosen = this.footer ? -1 : this.selected;
      if (ClipBox.open(g, this.viewX - 4, this.viewY, this.viewX + this.viewW + 4, this.viewY + this.viewH)) {
         try {
            for (int r = 0; r < this.shelfRows; r++) {
               int fy = top + r * rowH + 84 + 4;
               int end = Math.min(this.viewX + this.viewW, this.viewX - left + width);
               if (end > this.viewX) {
                  g.fill(this.viewX, fy, end, fy + 1, -14015437);
                  g.fill(this.viewX + 2, fy + 1, end - 2, fy + 3, 402653184);
                  g.fill(this.viewX + 6, fy + 3, end - 6, fy + 4, 201326592);
               }
            }

            for (int i = 0; i < shelf.items.size(); i++) {
               int x = this.viewX + LibraryViews.shelfCol(i, this.shelfRows) * this.shelfStride - left;
               int y = top + LibraryViews.shelfRow(i, this.shelfRows) * rowH;
               if (x + 84 >= this.viewX - 4 && x <= this.viewX + this.viewW + 4) {
                  boolean hover = inView && Ui.inside((double)f.mx(), (double)f.my(), x, y, 84, 84);
                  float lift = Ui.approach(shelf.lift.get(i), !hover && i != chosen ? 0.0F : 1.0F, f.dt(), 14.0F);
                  shelf.lift.set(i, lift);
                  float t = Mth.clamp((this.clock - shelf.born.get(i)) / 0.35F, 0.0F, 1.0F);
                  if (!(t <= 0.0F)) {
                     Object entry;
                     boolean var10000;
                     label150: {
                        entry = shelf.items.get(i);
                        if (entry instanceof LibraryItem item && LibraryGrid.isPlaying(item, now)) {
                           var10000 = true;
                           break label150;
                        }

                        var10000 = false;
                     }

                     boolean current = var10000;
                     this.renderCard(g, entry, x, y - Math.round(lift * 3.0F), 84, 1.0F, false, LibraryGrid.popIn(t), t, lift, i == chosen, current, moving);
                  }
               }
            }

            List<String> tail = this.shelfTail(shelf, 1 + (int)(this.clock * 3.0F) % 3);
            boolean rtl = Ui.paragraphRtl(String.join(" ", tail));

            for (int ix = 0; ix < tail.size(); ix++) {
               g.text(
                  this.font,
                  Ui.visual(tail.get(ix), rtl),
                  LibraryViews.tailX(this.viewX, left, width),
                  shelfTailY(top, tail.size()) + 10 * ix,
                  shelf.pending != null ? -7699805 : -6515539,
                  false
               );
            }

            if (this.footer && !tail.isEmpty()) {
               Ui.outline(
                  g,
                  LibraryViews.tailX(this.viewX, left, width) - 4,
                  shelfTailY(top, tail.size()) - 4,
                  this.shelfTailW(shelf) + 8,
                  10 * tail.size() + 6,
                  6,
                  -856328
               );
            }
         } finally {
            g.disableScissor();
         }
      }

      if (chosen >= 0 && chosen < shelf.items.size()) {
         String[] text = labels(shelf.items.get(chosen));
         g.centeredText(this.font, Ui.visual(Ui.clip(this.font, text[0], this.viewW - 20)), this.px + this.pw / 2, this.viewY + this.viewH - 22 + 2, -856328);
         g.centeredText(this.font, Ui.visual(Ui.clip(this.font, text[1], this.viewW - 20)), this.px + this.pw / 2, this.viewY + this.viewH - 22 + 12, -7699805);
      }

      float max = this.maxScroll(shelf);
      if (max > 0.0F) {
         int barW = Math.max(16, this.viewW * this.viewW / (this.viewW + Math.round(max)));
         int barX = this.viewX + Math.round((float)(this.viewW - barW) * (shelf.scroll / max));
         Ui.rect(g, barX, this.viewY + this.viewH - 3, barW, 2, 1, -12963002);
      }
   }

   private List<Integer> carouselOrder(LibraryScreen.Shelf shelf) {
      List<Integer> order = new ArrayList<>();

      for (int i = 0; i < shelf.items.size(); i++) {
         if (LibraryViews.alpha((float)i - this.carPos) > 0.0F) {
            order.add(i);
         }
      }

      order.sort((a, b) -> Float.compare(Math.abs((float)b.intValue() - this.carPos), Math.abs((float)a.intValue() - this.carPos)));
      return order;
   }

   private int carTop(int size) {
      return this.viewY + Math.max(2, (this.viewH - 22 - size) / 2);
   }

   private void renderCarousel(GuiGraphicsExtractor g, LibraryScreen.Shelf shelf, Track now, boolean moving) {
      int size = this.carSize();
      int y = this.carTop(size);
      if (ClipBox.open(g, this.viewX - 4, this.viewY, this.viewX + this.viewW + 4, this.viewY + this.viewH)) {
         try {
            boolean first = true;

            for (int i : this.carouselOrder(shelf)) {
               float o = (float)i - this.carPos;
               float t = Mth.clamp((this.clock - shelf.born.get(i)) / 0.35F, 0.0F, 1.0F);
               if (!(t <= 0.0F)) {
                  if (!first) {
                     g.nextStratum();
                  }

                  first = false;
                  int x = Math.round((float)this.px + (float)this.pw / 2.0F + LibraryViews.spread(o, size) - (float)size / 2.0F);
                  float squash = LibraryViews.squash(o);
                  float scale = LibraryViews.scale(o) * LibraryGrid.popIn(t);
                  g.pose().pushMatrix();

                  try {
                     g.pose().translate((float)x + (float)size / 2.0F, (float)y + (float)size / 2.0F);
                     g.pose().scale(scale * squash, scale);
                     g.pose().translate(-((float)x + (float)size / 2.0F), -((float)y + (float)size / 2.0F));
                     Ui.rect(g, x, y, size, size, 5, Ui.alpha(-15462375, t));
                  } finally {
                     g.pose().popMatrix();
                  }

                  boolean middle;
                  Object entry;
                  boolean var10000;
                  label174: {
                     middle = i == this.selected && !this.footer;
                     entry = shelf.items.get(i);
                     if (entry instanceof LibraryItem) {
                        LibraryItem item = (LibraryItem)entry;
                        if (LibraryGrid.isPlaying(item, now)) {
                           var10000 = true;
                           break label174;
                        }
                     }

                     var10000 = false;
                  }

                  boolean current = var10000;
                  this.renderCard(g, entry, x, y, size, squash, false, scale, LibraryViews.alpha(o) * t, middle ? 1.0F : 0.0F, middle, current, moving);
               }
            }

            LibraryScreen.CarouselTail tail = this.carouselTail(shelf, size, y, 1 + (int)(this.clock * 3.0F) % 3);
            if (tail != null) {
               g.nextStratum();
               boolean rtl = Ui.paragraphRtl(String.join(" ", tail.lines()));

               for (int ix = 0; ix < tail.lines().size(); ix++) {
                  g.text(
                     this.font,
                     Ui.visual(tail.lines().get(ix), rtl),
                     tail.x(),
                     tail.y() + 10 * ix,
                     Ui.alpha(shelf.pending != null ? -7699805 : -6515539, tail.alpha()),
                     false
                  );
               }

               if (this.footer) {
                  Ui.outline(g, tail.x() - 4, tail.y() - 4, tail.w() + 8, 10 * tail.lines().size() + 6, 6, -856328);
               }
            }
         } finally {
            g.disableScissor();
         }
      }

      if (!this.footer && this.selected >= 0 && this.selected < shelf.items.size()) {
         String[] text = labels(shelf.items.get(this.selected));
         int ty = y + size + 6;
         g.centeredText(this.font, Ui.visual(Ui.clip(this.font, text[0], this.viewW - 20)), this.px + this.pw / 2, ty, -856328);
         g.centeredText(this.font, Ui.visual(Ui.clip(this.font, text[1], this.viewW - 20)), this.px + this.pw / 2, ty + 10, -7699805);
      }
   }

   @Nullable
   private LibraryScreen.CarouselTail carouselTail(LibraryScreen.Shelf shelf, int size, int top, int dots) {
      String line = LibraryViews.tailText(shelf.pending != null, shelf.error, Tr.t("Loading") + ".".repeat(dots));
      if (!shelf.items.isEmpty() && !line.isEmpty()) {
         float o = (float)(shelf.items.size() - 1) - this.carPos;
         float alpha = LibraryViews.alpha(Math.max(0.0F, o));
         if (alpha < 0.05F) {
            return null;
         } else {
            int room = LibraryViews.carouselTailRoom(this.viewW, size);
            List<String> lines = shelf.pending != null
               ? List.of(Ui.clip(this.font, line, room))
               : this.carouselWrap.lines(this.font, line, room, LibraryViews.carouselTailLines(size));
            int w = 0;

            for (String l : shelf.pending != null ? List.of(Ui.clip(this.font, Tr.t("Loading") + "...", room)) : lines) {
               w = Math.max(w, this.font.width(l));
            }

            return new LibraryScreen.CarouselTail(
               LibraryViews.carouselTailX((float)this.px + (float)this.pw / 2.0F, o, size),
               LibraryViews.carouselTailY(top, size, lines.size()),
               w,
               lines,
               alpha
            );
         }
      } else {
         return null;
      }
   }

   private void searching(GuiGraphicsExtractor g, String word) {
      int cx = this.px + this.pw / 2;
      int base = this.viewY + this.viewH / 2 + 2;

      for (int i = 0; i < 5; i++) {
         float wave = (Mth.sin((double)((float)((double)(this.clock * 7.0F) - (double)i * 0.9))) + 1.0F) / 2.0F;
         int h = 4 + Math.round(wave * 14.0F);
         int color = Ui.lerp(wave, -5867265, -5867265);
         Ui.rect(g, cx - 22 + i * 9, base - h, 6, h, 2, color);
      }

      String dots = ".".repeat(1 + (int)(this.clock * 3.0F) % 3);
      g.centeredText(this.font, Ui.visual(word + dots), cx, base + 8, -6515539);
   }

   private static List<String> recentSearches() {
      return SkyLyricsConfig.get().recentSearches;
   }

   static List<String> remember(List<String> recent, String search) {
      List<String> out = new ArrayList<>();
      out.add(search);

      for (String old : recent) {
         if (out.size() >= 6 && !old.equalsIgnoreCase(search)) {
            break;
         }

         if (!old.equalsIgnoreCase(search)) {
            out.add(old);
         }
      }

      return out;
   }

   private List<int[]> recentChips() {
      return chipPlaces(recentSearches(), this.viewX, this.viewY, this.viewW, this.viewH, (text, room) -> Ui.clip(this.font, text, room), this.font::width);
   }

   static List<int[]> chipPlaces(
      List<String> recent, int viewX, int viewY, int viewW, int viewH, BiFunction<String, Integer, String> clip, ToIntFunction<String> width
   ) {
      List<int[]> out = new ArrayList<>();
      int x = viewX + 20;
      int y = viewY + 34;
      int right = viewX + viewW - 20;
      int most = Math.min(176, (right - viewX - 20 - 6) / 2);

      for (String q : recent) {
         int w = Math.min(width.applyAsInt(clip.apply(q, 160)) + 16, most);
         if (x + w > right && x > viewX + 20) {
            x = viewX + 20;
            y += 22;
         }

         if (y + 16 + 2 > viewY + viewH) {
            break;
         }

         out.add(new int[]{x, y, w});
         x += w + 6;
      }

      return out;
   }

   private void renderRecent(GuiGraphicsExtractor g, Controls.Frame f) {
      g.text(this.font, Ui.visual(Tr.t("Recent searches")), this.viewX + 20, this.viewY + 16, -6515539, false);
      List<String> recent = recentSearches();
      List<int[]> chips = this.recentChips();

      for (int i = 0; i < chips.size(); i++) {
         int[] c = chips.get(i);
         boolean hover = Ui.inside((double)f.mx(), (double)f.my(), c[0], c[1], c[2], 16);
         Ui.rect(g, c[0], c[1], c[2], 16, 8, hover ? -13160635 : -13949642);
         g.centeredText(this.font, Ui.visual(Ui.clip(this.font, recent.get(i), c[2] - 12)), c[0] + c[2] / 2, c[1] + 4, -856328);
         if (this.onStop(2, i)) {
            Ui.outline(g, c[0] - 2, c[1] - 2, c[2] + 4, 20, 10, -856328);
         }
      }
   }

   private String emptyText() {
      if (this.opened != null) {
         return playlistEmptyText(this.opened);
      } else {
         return switch (this.section) {
            case SEARCH -> this.query.isBlank() ? Tr.t("Type to find a song") : Tr.t("Nothing found for “%s”", this.query.strip());
            case LIKED -> this.heardMode() ? Tr.t("Songs you play will show up here") : Tr.t("No liked songs yet");
            case PLAYLISTS -> Tr.t("No playlists yet");
         };
      }
   }

   static String playlistEmptyText(LibraryScreen.Shelf playlist) {
      return playlist.skipped > 0 ? Tr.t("Local files and podcasts don't show here") : Tr.t("This playlist is empty");
   }

   private void renderCard(
      GuiGraphicsExtractor g, Object entry, int x, int y, float scale, float alpha, float lift, boolean chosen, boolean current, boolean moving
   ) {
      this.renderCard(g, entry, x, y, this.cellW, 1.0F, true, scale, alpha, lift, chosen, current, moving);
   }

   private static String[] labels(Object entry) {
      if (entry instanceof LibraryItem item) {
         return new String[]{item.title(), item.artists()};
      } else {
         LibraryPlaylist list = (LibraryPlaylist)entry;
         return new String[]{list.name(), songWords(list)};
      }
   }

   private static String songWords(LibraryPlaylist list) {
      return list.songs() == 1 ? Tr.t("1 song") : Tr.t("%s songs", list.songs());
   }

   static String songCount(String words, int songs, int room, ToIntFunction<String> width) {
      return width.applyAsInt(words) <= room ? words : "♪ " + songs;
   }

   private void renderCard(
      GuiGraphicsExtractor g,
      Object entry,
      int x,
      int y,
      int size,
      float xSquash,
      boolean withLabels,
      float scale,
      float alpha,
      float lift,
      boolean chosen,
      boolean current,
      boolean moving
   ) {
      String title;
      String under;
      String colorKey;
      String coverUrl;
      if (entry instanceof LibraryItem item) {
         title = item.title();
         under = item.artists();
         colorKey = item.album().isEmpty() ? item.title() : item.album();
         coverUrl = item.coverUrl();
      } else {
         LibraryPlaylist list = (LibraryPlaylist)entry;
         title = list.name();
         under = songCount(songWords(list), list.songs(), size, this.font::width);
         colorKey = list.name();
         coverUrl = list.coverUrl();
      }

      CoverCache.Cover cover = this.mod.covers().get(coverUrl);
      float shown = cover == null ? 0.0F : cover.shown(System.nanoTime());
      int rgb = Mth.hsvToRgb(LibraryGrid.hue(colorKey), 0.55F, 0.8F);
      int glow = cover == null ? rgb : cover.color();
      g.pose().pushMatrix();

      try {
         g.pose().translate((float)x + (float)size / 2.0F, (float)y + (float)size / 2.0F);
         g.pose().scale(scale * xSquash, scale);
         g.pose().translate(-((float)x + (float)size / 2.0F), -((float)y + (float)size / 2.0F));
         if (lift > 0.01F) {
            Ui.rect(g, x - 2, y - 2, size + 4, size + 4, 7, Ui.alpha(0xFF000000 | glow, 0.35F * lift * alpha));
         }

         if (shown < 1.0F) {
            Ui.rect(g, x, y, size, size, 5, Ui.alpha(0xFF000000 | rgb, alpha));
            Ui.rect(g, x, y + size / 2, size, size / 2, 5, Ui.alpha(805306368, alpha));
            String initial = this.initials.computeIfAbsent(title, t -> TextCut.initial(t).toUpperCase(Locale.ROOT));
            if (initial.isEmpty()) {
               initial = "♪";
            }

            g.pose().pushMatrix();

            try {
               g.pose().translate((float)x + (float)size / 2.0F, (float)y + (float)size / 2.0F - 7.0F);
               g.pose().scale(2.0F, 2.0F);
               g.centeredText(this.font, initial, 0, 0, Ui.alpha(-1, 0.85F * alpha));
            } finally {
               g.pose().popMatrix();
            }
         }

         if (cover != null) {
            int s = 128;
            g.blit(RenderPipelines.GUI_TEXTURED, cover.id(), x, y, 0.0F, 0.0F, size, size, s, s, s, s, ARGB.white(alpha * shown));
         }

         if (current) {
            int bw = 16;
            int bh = 12;
            int bx = x + size - bw - 3;
            int by = y + size - bh - 3;
            Ui.rect(g, bx, by, bw, bh, 4, Ui.alpha(-5867265, 0.95F * alpha));

            for (int b = 0; b < 3; b++) {
               int barH = Math.max(2, Math.round(7.0F * (moving ? LibraryGrid.bar(b, this.clock) : 0.35F)));
               Ui.rect(g, bx + 3 + b * 4, by + bh - 2 - barH, 2, barH, 0, Ui.alpha(-1, alpha));
            }
         }

         if (chosen) {
            Ui.outline(g, x - 1, y - 1, size + 2, size + 2, 6, Ui.alpha(-5867265, alpha));
         }

         if (withLabels) {
            g.text(this.font, Ui.visual(Ui.clip(this.font, title, size)), x, y + size + 3, Ui.alpha(current ? -5867265 : -856328, alpha), false);
            g.text(this.font, Ui.visual(Ui.clip(this.font, under, size)), x, y + size + 12, Ui.alpha(-7699805, alpha), false);
         }
      } finally {
         g.pose().popMatrix();
      }
   }

   private String signInText() {
      return switch (this.mod.spotify().account()) {
         case SIGNED_IN -> Tr.t("Sign in to Spotify again so SkyLyrics can see your songs");
         default -> Tr.t("Sign in to Spotify on the Music tab to see your songs here");
      };
   }

   private int[] signInButtons(int x, int y, int w) {
      int w0 = Controls.buttonW(this.font.width(Tr.t("Open Music tab")), 100);
      int w1 = Controls.buttonW(this.font.width(Tr.t("Try made-up songs")), 100);
      return Controls.signInLayout(x + w / 2, y + 50, w0, w1, w);
   }

   private void renderSignIn(GuiGraphicsExtractor g, Controls.Frame f) {
      String text = this.signInText();
      int w = Math.min(300, this.pw - 40);
      int x = this.px + (this.pw - w) / 2;
      int y = this.viewY + this.viewH / 2 - 44;
      int[] b = this.signInButtons(x, y, w);
      Ui.rect(g, x, y, w, b[6], 8, -14936283);
      List<FormattedText> lines = this.font.getSplitter().splitLines(text, w - 24, Style.EMPTY);
      boolean rtl = Ui.paragraphRtl(text);

      for (int i = 0; i < Math.min(2, lines.size()); i++) {
         g.centeredText(this.font, Ui.visual(lines.get(i).getString(), rtl), x + w / 2, y + 14 + i * 11, -856328);
      }

      Controls.drawButton(f, b[0], b[1], b[2], 18, Tr.t("Open Music tab"), Ui.inside((double)f.mx(), (double)f.my(), b[0], b[1], b[2], 18), true, true);
      Controls.drawButton(f, b[3], b[4], b[5], 18, Tr.t("Try made-up songs"), Ui.inside((double)f.mx(), (double)f.my(), b[3], b[4], b[5], 18), false, true);
      if (this.signInFocus >= 0) {
         int k = this.signInFocus * 3;
         Ui.outline(g, b[k] - 2, b[k + 1] - 2, b[k + 2] + 4, 22, 6, -856328);
      }
   }

   static int toastRoom(int pw) {
      return pw - 60;
   }

   static int errorRoom(int viewW) {
      return viewW - 20;
   }

   static List<String> errorLines(StringSplitter splitter, String text, int room) {
      return wrapped(splitter, text, room, 3);
   }

   static int errorTop(int middle, int lines) {
      return middle - 10 * lines;
   }

   static List<String> toastLines(StringSplitter splitter, String text, int room) {
      return wrapped(splitter, text, room, 2);
   }

   static List<String> wrapped(StringSplitter splitter, String text, int room, int most) {
      List<String> lines = splitter.splitLines(text, room, Style.EMPTY).stream().map(line -> line.getString().strip()).toList();
      if (lines.isEmpty()) {
         return List.of(text);
      } else if (lines.size() <= most) {
         return lines;
      } else {
         List<String> out = new ArrayList<>(lines.subList(0, most - 1));
         out.add(Ui.clipBy(String.join(" ", lines.subList(most - 1, lines.size())), room, t -> (int)Math.ceil((double)splitter.stringWidth(t))));
         return List.copyOf(out);
      }
   }

   private List<String> toastLines() {
      return this.toastWrap.lines(this.font, this.toast, toastRoom(this.pw));
   }

   private List<String> errorLines(String error) {
      return this.errorWrap.lines(this.font, error, errorRoom(this.viewW));
   }

   private void renderToast(GuiGraphicsExtractor g) {
      float shown = toastShown();
      if (!this.toast.isEmpty() && !(this.toastAge >= shown)) {
         float a = Mth.clamp(Math.min(this.toastAge * 6.0F, (shown - this.toastAge) * 3.0F), 0.0F, 1.0F);
         List<String> lines = this.toastLines();
         int textW = 0;

         for (String line : lines) {
            textW = Math.max(textW, this.font.width(line));
         }

         int h = 6 + 10 * lines.size();
         int w = textW + 20;
         int x = this.px + (this.pw - w) / 2;
         int y = this.py + this.ph - 8 - h + Math.round((1.0F - a) * 6.0F);
         Ui.rect(g, x, y, w, h, 8, Ui.alpha(-13160635, a));
         boolean rtl = Ui.paragraphRtl(this.toast);

         for (int i = 0; i < lines.size(); i++) {
            g.centeredText(this.font, Ui.visual(lines.get(i), rtl), this.px + this.pw / 2, y + 4 + 10 * i, Ui.alpha(-856328, a));
         }
      }
   }

   private void say(String text) {
      this.toast = text;
      this.toastAge = 0.0F;
      this.message.shown();
      this.afterKeyboardAction();
   }

   private void pollPlaying() {
      if (this.playing != null && this.playing.isDone()) {
         String error;
         try {
            error = this.playing.join();
         } catch (CompletionException var3) {
            error = message(var3.getCause());
         }

         this.playing = null;
         if (error.isEmpty()) {
            this.say(Tr.t("Playing %s", this.playingTitle));
            this.mod.tracker().refresh();
         } else {
            this.say(error);
         }
      }
   }

   private void activate(LibraryScreen.Shelf shelf, int index) {
      if (this.library != null && index >= 0 && index < shelf.items.size() && !this.staleResults()) {
         if (!(this.clock <= shelf.born.get(index))) {
            this.selected = index;
            Object entry = shelf.items.get(index);
            if (entry instanceof LibraryPlaylist list) {
               if (!list.openable()) {
                  this.playFromTheTop(list);
               } else {
                  Library lib = this.library;
                  LibraryScreen.Shelf songs = new LibraryScreen.Shelf(offset -> lib.playlist(list, offset), () -> (double)this.clock);
                  songs.more();
                  this.opened = songs;
                  this.openedAtNs = System.nanoTime();
                  this.openedName = list.name();
                  this.openedFrom = index;
                  this.openedList = list;
                  this.selected = -1;
                  this.footer = false;
                  this.sayNewSection = true;
               }
            } else if (this.playing == null) {
               LibraryItem item = (LibraryItem)entry;
               List<LibraryItem> after = new ArrayList<>();

               for (int i = index + 1; i < shelf.items.size() && after.size() < 50; i++) {
                  if (shelf.items.get(i) instanceof LibraryItem next) {
                     after.add(next);
                  }
               }

               if (this.opened == null && this.section == LibraryScreen.Section.SEARCH && !this.query.isBlank()) {
                  SkyLyricsConfig cfg = SkyLyricsConfig.get();
                  cfg.recentSearches = remember(cfg.recentSearches, this.query.strip());
                  cfg.save();
               }

               this.playingTitle = item.title();
               this.say(Tr.t("Starting %s…", item.title()));
               this.toastAge = 0.0F;
               this.playing = this.library.play(item, after);
            }
         }
      }
   }

   private void playFromTheTop(LibraryPlaylist list) {
      if (this.playing == null && this.library != null) {
         this.playingTitle = list.name();
         this.say(Tr.t("Spotify keeps this playlist's songs hidden, so it plays from the top"));
         this.playing = this.library.playPlaylist(list);
      }
   }

   private void openedWasHidden() {
      LibraryPlaylist list = this.openedList;
      this.closeOpened();
      this.restorePlace();
      this.sayNewSection = true;
      if (list != null) {
         LibraryScreen.Shelf back = this.shelf();
         int at = back == null ? -1 : back.items.indexOf(list);
         if (at >= 0) {
            back.items.set(at, new LibraryPlaylist(list.id(), list.uri(), list.name(), list.coverUrl(), list.songs(), false));
         }

         this.playFromTheTop(list);
      }
   }

   private void restorePlace() {
      LibraryScreen.Shelf back = this.shelf();
      int from = this.openedFrom;
      if (back != null && this.openedList != null && (from < 0 || from >= back.items.size() || back.items.get(from) != this.openedList)) {
         int found = back.items.indexOf(this.openedList);
         from = found >= 0 ? found : from;
      }

      this.openedList = null;
      int at = LibraryKeys.afterClose(from, back == null ? 0 : back.items.size());
      this.openedFrom = -1;
      this.selected = -1;
      if (back != null && at >= 0) {
         this.selected = at;
         this.reveal(back);
         this.selected = !this.keyboardLast && this.view() != SkyLyricsConfig.LibraryView.CAROUSEL ? -1 : at;
      }
   }

   private void closeOpened() {
      this.footer = false;
      if (this.opened != null) {
         this.opened.cancel();
         this.opened = null;
      }
   }

   private boolean staleResults() {
      return LibraryKeys.staleResults(this.opened == null && this.section == LibraryScreen.Section.SEARCH, this.searchDirty);
   }

   private void showSection(LibraryScreen.Section s) {
      this.closeOpened();
      this.section = s;
      this.selected = -1;
      this.openedFrom = -1;
      this.stop = -1;
      this.footer = false;
      this.sayNewSection = true;
      if (s == LibraryScreen.Section.SEARCH) {
         this.typing = true;
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      try {
         return this.onClick(event, doubleClick);
      } catch (LinkageError | RuntimeException var4) {
         return this.fault.failed("a click", var4);
      }
   }

   private boolean onClick(MouseButtonEvent event, boolean doubleClick) {
      this.keyboardLast = false;
      this.picks.scrolledAway();
      this.sayNewSection = false;
      this.sayResults = false;
      this.stop = -1;
      this.footer = false;
      if (!this.rescue.pressed(event.button())) {
         return true;
      } else {
         KeyMapping key = this.mod.libraryKey();
         if (ScreenKeys.closesOnMouse(key, event.button())) {
            this.mod.closedWithKey(key);
            this.onClose();
            return true;
         } else {
            double mx = event.x();
            double my = event.y();
            if (event.button() != ClickRescue.left()) {
               return super.mouseClicked(event, doubleClick);
            } else if (Ui.inside(mx, my, this.px + this.pw - 22, this.py + 8, 14, 14)) {
               this.onClose();
               return true;
            } else if (this.library == null) {
               int w = Math.min(300, this.pw - 40);
               int x = this.px + (this.pw - w) / 2;
               int[] b = this.signInButtons(x, this.viewY + this.viewH / 2 - 44, w);
               if (Ui.inside(mx, my, b[0], b[1], b[2], 18)) {
                  this.pressSignIn(0);
               } else if (Ui.inside(mx, my, b[3], b[4], b[5], 18)) {
                  this.pressSignIn(1);
               }

               return true;
            } else if (this.heardMode()
               && Ui.inside(
                  mx, my, this.px + this.pw - 12 - this.bannerButtonW(), bannerButtonY(this.py + 52 + 3, this.bannerStripH()), this.bannerButtonW(), 14
               )) {
               this.openMusicTab();
               return true;
            } else {
               this.typing = Ui.inside(mx, my, this.searchX(), this.py + 8, 130, 15);
               if (this.typing) {
                  if (this.section != LibraryScreen.Section.SEARCH || this.opened != null) {
                     this.showSection(LibraryScreen.Section.SEARCH);
                  }

                  return true;
               } else {
                  int y = this.py + 31;

                  for (int i = 0; i < 3; i++) {
                     if (Ui.inside(mx, my, this.toggleX(i), y, 18, 14)) {
                        this.chooseView(i);
                        return true;
                     }
                  }

                  if (this.opened != null) {
                     if (Ui.inside(mx, my, this.px + 10, y, this.font.width("‹ " + Tr.t("Playlists")) + 14, 14)) {
                        this.closeOpened();
                        this.restorePlace();
                        this.sayNewSection = true;
                        this.closedAtNs = System.nanoTime();
                     }
                  } else if (my >= (double)y && my < (double)(y + 14)) {
                     LibraryScreen.Section[] all = this.sections();
                     int[] widths = new int[all.length];

                     for (int ix = 0; ix < all.length; ix++) {
                        widths[ix] = this.font.width(this.sectionName(all[ix])) + 14;
                     }

                     int hit = LibraryKeys.sectionAt(mx, this.px + 10, widths, 4, System.nanoTime() - this.closedAtNs);
                     if (hit >= 0) {
                        this.showSection(all[hit]);
                        return true;
                     }
                  }

                  if (this.opened == null && this.section == LibraryScreen.Section.SEARCH && this.query.isBlank()) {
                     List<int[]> chips = this.recentChips();

                     for (int ix = 0; ix < chips.size(); ix++) {
                        int[] c = chips.get(ix);
                        if (Ui.inside(mx, my, c[0], c[1], c[2], 16)) {
                           this.edit(recentSearches().get(ix));
                           this.typedAt = 0L;
                           this.typing = LibraryKeys.typingAfterRecentSearch();
                           return true;
                        }
                     }
                  }

                  LibraryScreen.Shelf shelf = this.shelf();
                  if (shelf != null && Ui.inside(mx, my, this.viewX, this.viewY, this.viewW, this.viewH)) {
                     if (this.staleResults() || LibraryKeys.tooSoonAfterOpen(System.nanoTime() - this.openedAtNs)) {
                        return true;
                     } else if (shelf.items.isEmpty() && !shelf.error.isEmpty()) {
                        shelf.more();
                        return true;
                     } else {
                        int gridEnd = this.viewY + 3 - Math.round(shelf.scroll) + this.contentHeight(shelf);
                        if (!shelf.items.isEmpty()
                           && !shelf.error.isEmpty()
                           && this.view() == SkyLyricsConfig.LibraryView.GRID
                           && my <= (double)gridEnd
                           && my >= (double)(gridEnd - 16 - 10 * (this.gridErrorLines(shelf) - 1))) {
                           shelf.more();
                           return true;
                        } else if (this.view() == SkyLyricsConfig.LibraryView.SHELF) {
                           int tailLines = this.shelfTail(shelf, 3).size();
                           if (!shelf.items.isEmpty()
                              && !shelf.error.isEmpty()
                              && LibraryViews.tailHit(
                                 mx,
                                 my,
                                 this.viewX,
                                 Math.round(shelf.scroll),
                                 LibraryViews.shelfWidth(shelf.items.size(), this.shelfRows, this.shelfStride, 8),
                                 this.shelfTailW(shelf),
                                 shelfTailY(this.shelfTop(), tailLines),
                                 tailLines
                              )) {
                              shelf.more();
                              return true;
                           } else {
                              int hit = this.shelfHitAt(shelf, mx, my);
                              if (hit >= 0) {
                                 this.selected = hit;
                                 this.activate(shelf, hit);
                              }

                              return true;
                           }
                        } else if (this.view() != SkyLyricsConfig.LibraryView.CAROUSEL) {
                           int top = this.viewY + 3 - Math.round(shelf.scroll);
                           int col = (int)((mx - (double)this.viewX) / (double)(this.cellW + 8));
                           int row = (int)Math.floor((my - (double)top) / (double)(this.cellH + 8));
                           int index = row * this.cols + col;
                           if (col < this.cols
                              && row >= 0
                              && Ui.inside(mx, my, this.viewX + col * (this.cellW + 8), top + row * (this.cellH + 8), this.cellW, this.cellH)) {
                              this.activate(shelf, index);
                           }

                           return true;
                        } else {
                           int size = this.carSize();
                           int cy = this.carTop(size);
                           LibraryScreen.CarouselTail tail = shelf.error.isEmpty() ? null : this.carouselTail(shelf, size, cy, 3);
                           if (tail != null && LibraryViews.linesHit(mx, my, tail.x(), tail.y(), tail.w(), tail.lines().size())) {
                              shelf.more();
                              return true;
                           } else {
                              List<Integer> order = this.carouselOrder(shelf);

                              for (int k = order.size() - 1; k >= 0; k--) {
                                 int ixx = order.get(k);
                                 float o = (float)ixx - this.carPos;
                                 int w = Math.round((float)size * LibraryViews.scale(o) * LibraryViews.squash(o));
                                 int h = Math.round((float)size * LibraryViews.scale(o));
                                 int cx = Math.round((float)this.px + (float)this.pw / 2.0F + LibraryViews.spread(o, size));
                                 if (Ui.inside(mx, my, cx - w / 2, cy + (size - h) / 2, w, h)) {
                                    if (ixx == this.selected) {
                                       this.activate(shelf, ixx);
                                    } else {
                                       this.selected = ixx;
                                    }
                                    break;
                                 }
                              }

                              return true;
                           }
                        }
                     }
                  } else {
                     return super.mouseClicked(event, doubleClick);
                  }
               }
            }
         }
      }
   }

   private void pressSignIn(int button) {
      if (button == 0) {
         this.openMusicTab();
      } else {
         this.demo = true;
         this.init();
      }
   }

   private void openMusicTab() {
      if (this.parent instanceof SkyLyricsScreen settings) {
         settings.showSpotify();
         this.minecraft.gui.setScreen(settings);
      } else {
         SkyLyricsScreen settings = new SkyLyricsScreen(this);
         settings.showSpotify();
         this.minecraft.gui.setScreen(settings);
      }
   }

   private int shelfHitAt(LibraryScreen.Shelf shelf, double mx, double my) {
      return LibraryViews.shelfHit(mx, my, this.viewX, this.shelfTop(), Math.round(shelf.scroll), this.shelfStride, 96, 84, this.shelfRows, shelf.items.size());
   }

   @Override
   public void mouseMoved(double mx, double my) {
      try {
         this.onMouseMove(mx, my);
      } catch (LinkageError | RuntimeException var6) {
         this.fault.failed("the mouse moving", var6);
      }
   }

   private void onMouseMove(double mx, double my) {
      LibraryScreen.Shelf shelf = this.shelf();
      if (this.library != null
         && shelf != null
         && this.view() == SkyLyricsConfig.LibraryView.SHELF
         && Ui.inside(mx, my, this.viewX, this.viewY, this.viewW, this.viewH)) {
         int hit = this.shelfHitAt(shelf, mx, my);
         if (hit >= 0) {
            this.footer = false;
            this.picks.scrolledAway();
         }

         this.selected = LibraryKeys.afterHover(this.selected, hit);
      }

      super.mouseMoved(mx, my);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
      try {
         return this.onScroll(mx, my, scrollX, scrollY);
      } catch (LinkageError | RuntimeException var10) {
         return this.fault.failed("the mouse wheel", var10);
      }
   }

   private boolean onScroll(double mx, double my, double scrollX, double scrollY) {
      this.picks.scrolledAway();
      LibraryScreen.Shelf shelf = this.shelf();
      double along = ScrollSteps.along(scrollX, scrollY, false);
      if (shelf != null && this.view() == SkyLyricsConfig.LibraryView.CAROUSEL) {
         int step = this.carouselSteps.step(along);
         if (!shelf.items.isEmpty() && step != 0) {
            this.selected = Mth.clamp(Math.max(0, this.selected) + step, 0, shelf.items.size() - 1);
            this.footer = false;
         }

         return true;
      } else if (shelf != null) {
         this.wheelPick = this.view() == SkyLyricsConfig.LibraryView.SHELF;
         double amount = this.view() == SkyLyricsConfig.LibraryView.SHELF ? along : scrollY;
         shelf.scrollTarget = Mth.clamp(shelf.scrollTarget - (float)amount * 30.0F, 0.0F, this.maxScroll(shelf));
         return true;
      } else {
         return super.mouseScrolled(mx, my, scrollX, scrollY);
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      try {
         return this.onKey(event);
      } catch (LinkageError | RuntimeException var3) {
         return this.fault.failed("a key", var3);
      }
   }

   private boolean onKey(KeyEvent event) {
      this.keyboardLast = true;
      this.wheelPick = false;
      this.picks.keyPicked();
      this.sayNewSection = false;
      this.sayResults = false;
      boolean used = this.handleKey(event);
      if (used && !this.closed) {
         this.afterKeyboardAction();
      }

      return used;
   }

   private boolean handleKey(KeyEvent event) {
      this.swallowSpace = false;
      if (event.isEscape()) {
         if (this.typing) {
            this.typing = false;
            this.sayNewSection = true;
         } else if (this.opened != null) {
            this.closeOpened();
            this.restorePlace();
            this.stop = LibraryKeys.stopAfterClose(this.stop);
            this.sayNewSection = true;
         } else {
            this.onClose();
         }

         return true;
      } else {
         KeyMapping key = this.mod.libraryKey();
         if (key != null && key.matches(event)) {
            if (ScreenKeys.libraryKeyCloses(
               this.typing,
               this.library != null,
               event.key(),
               ScreenKeys.realCtrl(event) || event.hasControlDownWithQuirk(),
               event.hasAltDown(),
               this.closeKeyHeld
            )) {
               this.mod.closedWithKey(key);
               this.onClose();
               return true;
            }

            if (this.closeKeyHeld) {
               return true;
            }
         }

         if (this.library == null) {
            int dir = event.isCycleFocus()
               ? (event.hasShiftDown() ? -1 : 1)
               : (!event.isRight() && !event.isDown() ? (!event.isLeft() && !event.isUp() ? 0 : -1) : 1);
            if (dir != 0) {
               this.signInFocus = LibraryKeys.nextButton(this.signInFocus, 2, dir);
               return true;
            } else if (!event.isConfirmation() && event.key() != 32) {
               return super.keyPressed(event);
            } else {
               this.pressSignIn(Math.max(0, this.signInFocus));
               return true;
            }
         } else {
            if (this.typing) {
               if (event.key() == 259 && LibraryKeys.backspaceEdits(this.typing, this.query)) {
                  this.edit(event.hasControlDownWithQuirk() ? "" : this.query.substring(0, this.query.offsetByCodePoints(this.query.length(), -1)));
                  return true;
               }

               String kept = ScreenKeys.copyOrCut(event, this.query, text -> this.minecraft.keyboardHandler.setClipboard(text));
               if (kept != null) {
                  if (!kept.equals(this.query)) {
                     this.edit(kept);
                  }

                  return true;
               }
            }

            if (event.isPaste()) {
               if (!this.typing) {
                  this.showSection(LibraryScreen.Section.SEARCH);
               }

               this.edit(ScreenKeys.libraryPasted(this.query, this.minecraft.keyboardHandler.getClipboard()));
               return true;
            } else if (event.isCycleFocus()) {
               LibraryScreen.Section[] all = this.sections();
               this.showSection(all[Math.floorMod(this.section.ordinal() + (event.hasShiftDown() ? -1 : 1), all.length)]);
               this.typing = this.section == LibraryScreen.Section.SEARCH;
               return true;
            } else {
               LibraryScreen.Shelf shelf = this.shelf();
               if (shelf == null) {
                  return super.keyPressed(event);
               } else {
                  SkyLyricsConfig.LibraryView mode = this.view();
                  List<int[]> stops = this.stops();
                  boolean arrow = event.isLeft() || event.isRight() || event.isUp() || event.isDown();
                  if (this.stop >= stops.size()) {
                     this.stop = -1;
                  }

                  boolean hasSongs = !shelf.items.isEmpty();
                  if (this.footer && !this.footerShown(shelf)) {
                     this.footer = false;
                  }

                  LibraryKeys.Jump jump = LibraryKeys.jumpOf(event.key());
                  if (jump == null || !hasSongs || this.typing && !LibraryKeys.jumpsWhileTyping(jump)) {
                     if (this.footer && arrow) {
                        if (!towardFooter(event, mode)) {
                           this.footer = false;
                           this.reveal(shelf);
                        }

                        return true;
                     } else {
                        if (this.stop >= 0) {
                           if (event.isConfirmation() || event.key() == 32) {
                              this.swallowSpace = event.key() == 32;
                              this.pressStop(stops.get(this.stop));
                              return true;
                           }

                           if (arrow) {
                              this.stop = event.isDown() && hasSongs
                                 ? -1
                                 : LibraryKeys.stopMove(this.stop, stops.size(), !event.isLeft() && !event.isUp() ? 1 : -1);
                              if (this.stop < 0 && hasSongs && !this.staleResults()) {
                                 this.selected = Math.max(0, this.selected);
                                 this.reveal(shelf);
                              }

                              return true;
                           }
                        } else if (arrow
                           && !stops.isEmpty()
                           && (!this.typing || !event.isLeft() && !event.isRight())
                           && (event.isUp() ? LibraryKeys.atTop(mode, this.selected, this.cols, this.shelfRows) : !hasSongs)) {
                           int firstChip = -1;

                           for (int i = 0; i < stops.size() && firstChip < 0; i++) {
                              if (stops.get(i)[0] == 2) {
                                 firstChip = i;
                              }
                           }

                           int viewStop = (this.heardMode() ? 1 : 0) + mode.ordinal();
                           this.typing = false;
                           this.stop = LibraryKeys.enterStop(hasSongs, viewStop, firstChip);
                           return true;
                        }

                        int rowStep = mode == SkyLyricsConfig.LibraryView.GRID ? this.cols : 1;
                        int step = event.isLeft() ? -1 : (event.isRight() ? 1 : (event.isUp() ? -rowStep : (event.isDown() ? rowStep : 0)));
                        if (step == 0 || this.typing && (event.isLeft() || event.isRight())) {
                           if (LibraryKeys.triesAgain(this.footer, shelf.items.isEmpty() && !shelf.error.isEmpty())
                              && (event.isConfirmation() || !this.typing && event.key() == 32)) {
                              shelf.more();
                              this.swallowSpace = event.key() == 32;
                              return true;
                           } else if ((event.isConfirmation() || event.key() == 32 && LibraryKeys.spacePlays(this.typing, this.selected, shelf.items.size()))
                              && this.selected >= 0) {
                              this.swallowSpace = event.key() == 32;
                              this.activate(shelf, this.selected);
                              return true;
                           } else {
                              return super.keyPressed(event);
                           }
                        } else if (this.staleResults()) {
                           return true;
                        } else {
                           this.typing = false;
                           int from = this.selected;
                           if (mode == SkyLyricsConfig.LibraryView.SHELF) {
                              int dCol = event.isLeft() ? -1 : (event.isRight() ? 1 : 0);
                              int dRow = event.isUp() ? -1 : (event.isDown() ? 1 : 0);
                              this.selected = LibraryViews.shelfMove(this.selected, dCol, dRow, this.shelfRows, shelf.items.size());
                           } else {
                              this.selected = LibraryGrid.move(this.selected, step, shelf.items.size());
                           }

                           if (LibraryKeys.ontoFooter(towardFooter(event, mode), from >= 0 && this.selected == from, this.footerFailed(shelf))) {
                              this.footer = true;
                              shelf.scrollTarget = Float.MAX_VALUE;
                              return true;
                           } else {
                              this.reveal(shelf);
                              return true;
                           }
                        }
                     }
                  } else if (this.staleResults()) {
                     return true;
                  } else {
                     this.typing = false;
                     this.stop = -1;
                     if (!this.footer || jump != LibraryKeys.Jump.END && jump != LibraryKeys.Jump.PAGE_DOWN) {
                        this.footer = false;
                        this.selected = LibraryKeys.jump(jump, this.selected, shelf.items.size(), this.pageStep(mode));
                        this.reveal(shelf);
                        return true;
                     } else {
                        return true;
                     }
                  }
               }
            }
         }
      }
   }

   private void reveal(LibraryScreen.Shelf shelf) {
      if (this.selected >= 0) {
         if (this.view() == SkyLyricsConfig.LibraryView.SHELF) {
            int x = LibraryViews.shelfCol(this.selected, this.shelfRows) * this.shelfStride;
            shelf.scrollTarget = Mth.clamp(LibraryViews.reveal(shelf.scrollTarget, (float)x, 84.0F, (float)this.viewW), 0.0F, this.maxScroll(shelf));
         } else if (this.view() != SkyLyricsConfig.LibraryView.CAROUSEL) {
            shelf.scrollTarget = LibraryGrid.reveal(shelf.scrollTarget, this.selected, this.cols, this.cellH, this.viewH, 3);
         }
      }
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      try {
         return this.onChar(event);
      } catch (LinkageError | RuntimeException var3) {
         return this.fault.failed("typing", var3);
      }
   }

   private boolean onChar(CharacterEvent event) {
      this.sayNewSection = false;
      this.sayResults = false;
      boolean used = this.handleChar(event);
      if (used) {
         this.afterKeyboardAction();
      }

      return used;
   }

   private boolean handleChar(CharacterEvent event) {
      if (this.library == null || !event.isAllowedChatCharacter()) {
         return false;
      } else if (!ScreenKeys.acceptsTypedChar(this.closeKeyHeld)) {
         return true;
      } else {
         LibraryScreen.Shelf now = this.shelf();
         if (event.codepoint() != 32 || !this.swallowSpace && (now == null || !LibraryKeys.spacePlays(this.typing, this.selected, now.items.size()))) {
            if (!this.typing) {
               this.showSection(LibraryScreen.Section.SEARCH);
            }

            if (this.query.length() < 80) {
               this.edit(this.query + event.codepointAsString());
            }

            return true;
         } else {
            this.swallowSpace = false;
            return true;
         }
      }
   }

   private void edit(String text) {
      this.query = TextCut.limit(text, 80);
      this.selected = -1;
      this.footer = false;
      this.typedAt = System.nanoTime();
      this.searchDirty = true;
   }

   private String statusWords(LibraryScreen.Shelf shelf) {
      boolean searchView = this.opened == null && this.section == LibraryScreen.Section.SEARCH;
      boolean busy = shelf.pending != null || searchView && this.searchDirty && !this.query.isBlank();
      String loading = searchView ? Tr.t("Searching") : Tr.t("Loading");
      if (!Narration.countsResults(this.typing, this.sayResults) || !searchView) {
         return Narration.shelfState(shelf.items.size(), shelf.loaded, busy, shelf.error, loading, this.emptyText());
      } else if (!shelf.error.isEmpty()) {
         return shelf.error;
      } else if (this.query.isBlank()) {
         return this.emptyText();
      } else {
         int n = shelf.size();
         return Narration.resultCount(true, busy || !shelf.loaded, n, loading, this.emptyText(), Tr.t("1 result"), Tr.t("%s results", n));
      }
   }

   private String focusNarration() {
      if (this.library == null) {
         return Narration.signIn(this.signInText(), Tr.t("Open Music tab"), Tr.t("Try made-up songs"), this.signInFocus, Tr.t("button"));
      } else {
         List<int[]> all = this.stops();
         if (this.stop >= 0 && this.stop < all.size()) {
            return this.stopNarration(all.get(this.stop));
         } else {
            LibraryScreen.Shelf shelf = this.shelf();
            if (this.typing) {
               String box = Narration.searchBox(Tr.t("Search"), Tr.t("text box"), this.query);
               return shelf == null ? box : Narration.join(box, this.statusWords(shelf));
            } else if (shelf == null) {
               return "";
            } else {
               LibraryScreen.Section[] places = this.sections();
               int placeAt = Arrays.asList(places).indexOf(this.section);
               String where = places.length > 1 && placeAt >= 0 ? Tr.t("%s of %s", placeAt + 1, places.length) : "";
               String name = Narration.section(this.sayNewSection, this.opened != null, this.openedName, Narration.join(this.sectionName(this.section), where));
               if (shelf.items.isEmpty() && !shelf.error.isEmpty()) {
                  return Narration.join(Narration.card(name, shelf.error, "", "", ""), Tr.t("Try again"), Tr.t("button"));
               } else if (this.footer && this.footerShown(shelf)) {
                  return this.footerWords(shelf);
               } else if (this.selected >= 0 && this.selected < shelf.items.size()) {
                  Object entry;
                  String[] text;
                  boolean var10000;
                  label63: {
                     entry = shelf.items.get(this.selected);
                     text = labels(entry);
                     if (entry instanceof LibraryItem item && LibraryGrid.isPlaying(item, this.mod.tracker().track())) {
                        var10000 = true;
                        break label63;
                     }

                     var10000 = false;
                  }

                  boolean current;
                  label58: {
                     current = var10000;
                     if (entry instanceof LibraryPlaylist list && list.openable()) {
                        var15 = Tr.t("Press Enter to open");
                        break label58;
                     }

                     var15 = Tr.t("button");
                  }

                  String action = var15;
                  String tile = Narration.tile(
                     Narration.card(
                        name,
                        shelf.error,
                        text[0],
                        Narration.underPlaying(text[1], current, Tr.t("Now playing")),
                        Tr.t("%s of %s", this.selected + 1, shelf.size())
                     ),
                     action
                  );
                  return this.sayResults ? Narration.join(this.statusWords(shelf), tile) : tile;
               } else {
                  return Narration.join(Narration.card(name, shelf.error, "", "", ""), this.listWords(shelf));
               }
            }
         }
      }
   }

   private String listWords(LibraryScreen.Shelf shelf) {
      int n = shelf.size();
      String one;
      String many;
      if (this.opened == null && this.section == LibraryScreen.Section.SEARCH) {
         one = Tr.t("1 result");
         many = Tr.t("%s results", n);
      } else if (this.opened == null && this.section == LibraryScreen.Section.PLAYLISTS) {
         one = Tr.t("1 playlist");
         many = Tr.t("%s playlists", n);
      } else {
         one = Tr.t("1 song");
         many = Tr.t("%s songs", n);
      }

      return Narration.listState(this.statusWords(shelf), n, one, many);
   }

   private String toastWords() {
      return this.toastAge < toastShown() ? this.toast : "";
   }

   private static float toastShown() {
      return ToastTime.shownFor(3.0F, ToastTime.multiplier());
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
      output.add(NarratedElementType.TITLE, this.getNarrationMessage());
      if (this.library != null) {
         output.add(
            NarratedElementType.USAGE,
            Component.literal(
               Tr.t(
                  "Tab changes the section, arrow keys move, Enter plays or opens, Up from the top row reaches the view buttons and recent searches, Esc goes back, and typing searches"
               )
            )
         );
      }

      String now = this.focusNarration();
      if (!now.isEmpty()) {
         output.nest().add(NarratedElementType.TITLE, Component.literal(now));
      }

      this.message.add(output, this.toastWords());
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private void leaveAfterError() {
      ScreenFault.leave(this, this.parent);
   }

   @Override
   public void added() {
      try {
         this.fault.shown();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("opening", var2);
      }
   }

   @Override
   public void onClose() {
      try {
         this.closed = true;
         this.minecraft.gui.setScreen(this.parent);
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("closing", var2);
      }
   }

   @Override
   public void removed() {
      try {
         lastSection = this.section;
         this.shelves.values().forEach(LibraryScreen.Shelf::cancel);
         if (this.opened != null) {
            this.opened.cancel();
         }
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failedClosing(var2);
      }
   }

   private static record Banner(LibraryScreen.BannerKey key, int height, int buttonW, int room, FormattedCharSequence[] lines) {
   }

   private static record BannerKey(Object account, int screenW, Object font, Object language) {
   }

   private static record CarouselTail(int x, int y, int w, List<String> lines, float alpha) {
   }

   static enum Section {
      SEARCH,
      LIKED,
      PLAYLISTS;
   }

   static final class Shelf {
      final IntFunction<CompletableFuture<? extends SpotifyLibrary.Page<?>>> loader;
      final boolean noRepeats;
      private final DoubleSupplier clock;
      final List<Object> items = new ArrayList<>();
      final List<Float> born = new ArrayList<>();
      final List<Float> lift = new ArrayList<>();
      @Nullable
      CompletableFuture<? extends SpotifyLibrary.Page<?>> pending;
      int next;
      int total;
      boolean loaded;
      String error = "";
      float retryAt;
      int failures;
      int skipped;
      boolean hidden;
      float scroll;
      float scrollTarget;

      Shelf(IntFunction<CompletableFuture<? extends SpotifyLibrary.Page<?>>> loader, DoubleSupplier clock) {
         this(loader, false, clock);
      }

      Shelf(IntFunction<CompletableFuture<? extends SpotifyLibrary.Page<?>>> loader, boolean noRepeats, DoubleSupplier clock) {
         this.loader = loader;
         this.noRepeats = noRepeats;
         this.clock = clock;
      }

      void more() {
         if (this.pending == null && this.next >= 0) {
            this.error = "";
            this.pending = this.loader.apply(this.next);
            this.poll();
         }
      }

      void cancel() {
         if (this.pending != null) {
            this.pending.cancel(true);
            this.pending = null;
         }
      }

      void poll() {
         if (this.pending != null && this.pending.isDone()) {
            float clock = (float)this.clock.getAsDouble();

            try {
               SpotifyLibrary.Page<?> page = (SpotifyLibrary.Page<?>)this.pending.join();
               List<?> fresh = this.noRepeats ? SpotifyLibrary.withoutRepeats(this.items, page.items()) : page.items();

               for (int i = 0; i < fresh.size(); i++) {
                  this.items.add(fresh.get(i));
                  this.born.add(LibraryGrid.revealAt(clock, i, 0.03F));
                  this.lift.add(0.0F);
               }

               this.next = page.next();
               this.total = page.total();
               this.skipped = this.skipped + Math.max(0, page.raw() - page.items().size());
               this.failures = 0;
            } catch (CompletionException var5) {
               this.error = LibraryScreen.message(var5.getCause());
               this.hidden = var5.getCause() instanceof SpotifyLibrary.SongsHidden;
               this.retryAt = clock + 4.0F;
               this.failures++;
            }

            this.pending = null;
            this.loaded = true;
         }
      }

      int size() {
         return LibraryGrid.listSize(this.items.size(), this.next, this.total);
      }

      boolean waiting() {
         return this.error.isEmpty() && (!this.loaded || this.pending != null);
      }
   }

   private static final class Wrap {
      private final int most;
      private List<String> lines = List.of();
      private String text = "";
      private int room = -1;
      private int linesAtMost = -1;
      @Nullable
      private Object font;

      Wrap(int most) {
         this.most = most;
      }

      List<String> lines(Font font, String text, int room) {
         return this.lines(font, text, room, this.most);
      }

      List<String> lines(Font font, String text, int room, int most) {
         if (!text.equals(this.text) || room != this.room || font != this.font || most != this.linesAtMost) {
            this.lines = LibraryScreen.wrapped(font.getSplitter(), text, room, most);
            this.text = text;
            this.room = room;
            this.font = font;
            this.linesAtMost = most;
         }

         return this.lines;
      }
   }
}
