package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.Formats;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.lyrics.LyricsService;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.SpotifyWebSource;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.render.AlbumArt;
import dev.beli.skylyrics.render.LyricsRenderer;
import dev.beli.skylyrics.util.TextCut;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

public final class SkyLyricsScreen extends Screen {
   static final String GITHUB = "https://github.com/arbelonson-source/belis-skylyrics";
   private static final int PLAYER_LABEL_MAX = 24;
   private static final String LRCLIB = "https://lrclib.net";
   private static final int TAB_COUNT = 5;
   private static final int SEARCH_TAB = 5;
   private static final String[] TAB_ICONS = new String[]{"☁", "✦", "♫", "◐", "ℹ"};
   private static final int MUSIC_TAB = 2;
   private static final int[] SWATCHES = new int[]{13095156, 15645416, 11440374, 9231103, 13152924, 16740039, 16734810, 16753228, 16769126, 7077774, 16777215};
   private static final String[] PLAYER_KEYS = SkyLyricsClient.windows()
      ? new String[]{"", "spotify", "chrom", "edge", "firefox", "media player", "spotify-web"}
      : (
         SkyLyricsClient.mac()
            ? new String[]{"", "spotify", "music", "spotify-web"}
            : new String[]{"", "spotify", "firefox", "chrom", "mpv", "vlc", "spotify-web"}
      );
   private static final List<String> PLAYER_NAMES = SkyLyricsClient.windows()
      ? List.of("Spotify", "Chrome", "Edge", "Firefox", "Media Player", "Spotify Web")
      : (SkyLyricsClient.mac() ? List.of("Spotify", "Music", "Spotify Web") : List.of("Spotify", "Firefox", "Chrome", "mpv", "VLC", "Spotify Web"));
   static final int SIDEBAR_W = 96;
   static final int MASTER_TOGGLE_W = 90;
   private static final int TAB_H = 20;
   static final int SEARCH_Y = 35;
   static final int SEARCH_H = 15;
   static final int TABS_Y = 56;
   static final int SWITCH_LINE = 36;
   private static final int HEADER_H = 40;
   private static final int FOOTER_H = 32;
   private static final long SOLO_DELAY_NS = 180000000L;
   private static final long RESET_CONFIRM_NS = 3000000000L;
   private static int lastTab;
   @Nullable
   private final Screen parent;
   private final SkyLyricsConfig cfg = SkyLyricsConfig.get();
   private final SkyLyricsClient mod = SkyLyricsClient.get();
   private final ScreenFault fault = new ScreenFault("the settings", this::leaveAfterError);
   private String spotifyError = "";
   private final List<List<Controls.Card>> tabs = new ArrayList<>();
   private final Controls.Toggle masterToggle;
   private final float[] scroll = new float[6];
   private final float[] scrollTarget = new float[6];
   private String query = "";
   private String searchSaid = "";
   private boolean typing;
   private int searchFrom;
   private int tab;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int viewX;
   private int viewY;
   private int viewW;
   private int viewH;
   private int contentH;
   private boolean scrollToEnd;
   private float indicatorY;
   private float openAnim;
   private float tabAnim;
   private long lastFrame;
   private final ClickRescue rescue;
   private final ClickRescue.Target rescueTarget;
   private boolean dirty;
   private boolean preview;
   private long previewClickedAt;
   private long resetArmedUntil;
   @Nullable
   private Controls.Row active;
   private long activeSince;
   private boolean draggingScrollbar;
   private double scrollbarGrab;
   private int previewX;
   private int previewW;
   private int pillX;
   private int pillW;
   private int resetW;
   @Nullable
   private Object focus;
   private int focusAt;
   private boolean focusVisible;
   private final PickInView picks;
   private final Controls.Row[] tabFocus;
   @Nullable
   private String announcement;
   private boolean mouseMovedYet;
   private double mouseFromX;
   private double mouseFromY;
   private static final int LEAST_TAB_H = 10;
   private static final int TOOLTIP_MAX_W = 240;
   private static final int TOOLTIP_EDGE = 8;
   private static final ClientTooltipPositioner TOOLTIP_PLACE = (screenW, screenH, mx, my, w, h) -> {
      int[] at = tooltipPos(screenW, screenH, mx, my, w, h);
      return new Vector2i(at[0], at[1]);
   };
   private static final int PREVIEW_PAD = 24;
   private static final int PREVIEW_EDGE = 8;
   private boolean closeKeyHeld;
   private long shownAtNs;
   private final HeldKey heldKey;
   private static final int NOW_PLAYING_COVER = 40;

   static boolean heightApplies(SkyLyricsConfig.Layout layout, SkyLyricsConfig.Placement placement, SkyLyricsConfig.Direction direction) {
      return switch (layout) {
         case WORLD -> false;
         case ARC -> placement == SkyLyricsConfig.Placement.SKY && direction != SkyLyricsConfig.Direction.FOLLOW;
         default -> true;
      };
   }

   static boolean flatLayout(SkyLyricsConfig.Layout layout) {
      return layout != SkyLyricsConfig.Layout.WORLD;
   }

   static boolean karaokeApplies(SkyLyricsConfig cfg) {
      return flatLayout(cfg.layout) || cfg.nowPlayingHud && cfg.barLyrics;
   }

   static boolean depthApplies(SkyLyricsConfig cfg) {
      return cfg.layout == SkyLyricsConfig.Layout.ARC;
   }

   static boolean shadowApplies(SkyLyricsConfig cfg) {
      return flatLayout(cfg.layout) && (cfg.layout != SkyLyricsConfig.Layout.ARC || !cfg.depth);
   }

   static boolean showUndergroundApplies(SkyLyricsConfig cfg) {
      return cfg.layer == SkyLyricsConfig.Layer.AUTO && !cfg.hideInCaves && flatLayout(cfg.layout) && !cfg.seeThroughBlocks;
   }

   static boolean anySkyEffect(SkyLyricsConfig cfg) {
      return cfg.sky != SkyLyricsConfig.SkyEffect.OFF || cfg.constellations || cfg.shootingStars || cfg.twinkle;
   }

   static boolean skySpeedApplies(SkyLyricsConfig cfg) {
      return cfg.sky != SkyLyricsConfig.SkyEffect.OFF || cfg.constellations || cfg.twinkle;
   }

   static String distanceBlocks(SkyLyricsConfig.Placement placement, double value, int renderChunks, float reach) {
      return placement == SkyLyricsConfig.Placement.SKY
         ? String.valueOf(Math.round(LyricsRenderer.skyDistance((float)value, renderChunks, reach)))
         : Formats.number(value > 64.0 ? "%.2f" : "%.1f", (double)LyricsRenderer.floatingDistance((float)value));
   }

   private static float skyReach(SkyLyricsConfig cfg) {
      Minecraft mc = Minecraft.getInstance();
      return LyricsRenderer.skyReach(
         cfg.layout == SkyLyricsConfig.Layout.ARC, cfg.size, (double)mc.options.fov().get().intValue(), mc.getWindow().getWidth(), mc.getWindow().getHeight()
      );
   }

   static List<String> playerChoices(String[] keys, List<String> names, String preferred, String auto) {
      List<String> all = Stream.concat(Stream.of(auto), names.stream()).collect(Collectors.toCollection(ArrayList::new));
      if (!preferred.isBlank() && playerIndex(keys, preferred) >= keys.length) {
         all.add(shortKey(preferred));
      }

      return all;
   }

   static String shortKey(String key) {
      return key.codePointCount(0, key.length()) <= 24 ? key : key.substring(0, key.offsetByCodePoints(0, 23)) + "…";
   }

   static int playerIndex(String[] keys, String preferred) {
      for (int i = 0; i < keys.length; i++) {
         if (keys[i].equalsIgnoreCase(preferred)) {
            return i;
         }
      }

      return preferred.isBlank() ? 0 : keys.length;
   }

   private static String tabName(int i) {
      return switch (i) {
         case 0 -> Tr.t("Lyrics");
         case 1 -> Tr.t("Look");
         case 2 -> Tr.t("Music");
         case 3 -> Tr.t("Display");
         default -> Tr.t("About");
         case 5 -> Tr.t("Search");
      };
   }

   private static String tabSubtitle(int i) {
      return switch (i) {
         case 0 -> Tr.t("Where the lyrics go and how they move");
         case 1 -> Tr.t("Colours, glow and style");
         case 2 -> Tr.t("Your music player and lyrics");
         case 3 -> Tr.t("When to show things");
         default -> Tr.t("About this mod");
         case 5 -> Tr.t("Find any setting by its name");
      };
   }

   private static List<String> swatchNames() {
      return List.of(
         Tr.t("Periwinkle"),
         Tr.t("Soft pink"),
         Tr.t("Lavender"),
         Tr.t("Sky blue"),
         Tr.t("Cream"),
         Tr.t("Hot pink"),
         Tr.t("Red"),
         Tr.t("Orange"),
         Tr.t("Yellow"),
         Tr.t("Green"),
         Tr.t("White")
      );
   }

   private static List<String> skyNames() {
      return List.of(
         Tr.t("Off"),
         Tr.t("Aurora"),
         Tr.t("Nebula"),
         Tr.t("Synthwave"),
         Tr.t("Eclipse"),
         Tr.t("Aurora + nebula"),
         Tr.t("Moonlight"),
         Tr.t("Galaxy"),
         Tr.t("Comet"),
         Tr.t("Random")
      );
   }

   public SkyLyricsScreen(@Nullable Screen parent) {
      super(Component.literal("Beli's SkyLyrics"));
      this.tab = lastTab;
      this.indicatorY = Float.NaN;
      this.tabAnim = 1.0F;
      this.rescue = new ClickRescue();
      this.rescueTarget = new ClickRescue.Target() {
         {
            Objects.requireNonNull(SkyLyricsScreen.this);
         }

         @Override
         public boolean click(MouseButtonEvent event) {
            return SkyLyricsScreen.this.mouseClicked(event, false);
         }

         @Override
         public boolean drag(MouseButtonEvent event, double dx, double dy) {
            return SkyLyricsScreen.this.mouseDragged(event, dx, dy);
         }

         @Override
         public boolean release(MouseButtonEvent event) {
            return SkyLyricsScreen.this.mouseReleased(event);
         }
      };
      this.previewClickedAt = -4611686018427387904L;
      this.picks = new PickInView();
      this.tabFocus = new Controls.Row[6];
      this.mouseFromX = Double.NaN;
      this.shownAtNs = -4611686018427387904L;
      this.heldKey = new HeldKey();
      this.parent = parent;
      KeyMapping openKey = this.mod.openSettingsKey();
      this.closeKeyHeld = openKey != null && openKey.isDown();
      this.masterToggle = new Controls.Toggle(Tr.t("Lyrics"), null, () -> this.cfg.enabled, v -> this.cfg.enabled = v);
      this.tabs.add(this.lyricsTab());
      this.tabs.add(this.lookTab());
      this.tabs.add(this.musicTab());
      this.tabs.add(this.displayTab());
      this.tabs.add(this.aboutTab());
      this.tabs.add(List.of());
   }

   private List<Controls.Card> lyricsTab() {
      Controls.Row layout = new Controls.Segmented(
            Tr.t("Layout"),
            null,
            new String[]{Tr.t("Arc"), Tr.t("Lines"), Tr.t("World")},
            () -> this.cfg.layout.ordinal(),
            i -> this.cfg.layout = SkyLyricsConfig.Layout.values()[i]
         )
         .describe(() -> {
            return switch (this.cfg.layout) {
               case WORLD -> Tr.t("Words appear around you");
               case ARC -> Tr.t("One line on a gentle curve");
               case LINES -> Tr.t("The previous, current and next line");
            };
         });
      Controls.Row placement = new Controls.Segmented(
            Tr.t("Placement"),
            Tr.t("Far up in the sky, or close by"),
            new String[]{Tr.t("Sky"), Tr.t("Floating")},
            () -> this.cfg.placement.ordinal(),
            i -> this.cfg.placement = SkyLyricsConfig.Placement.values()[i]
         )
         .when(() -> this.cfg.layout != SkyLyricsConfig.Layout.WORLD);
      Controls.Row direction = new Controls.Segmented(
            Tr.t("Direction"),
            Tr.t("Follow keeps them where you look"),
            new String[]{Tr.t("Follow"), Tr.t("N"), Tr.t("E"), Tr.t("S"), Tr.t("W")},
            () -> this.cfg.direction == SkyLyricsConfig.Direction.FOLLOW ? 0 : this.cfg.direction.ordinal() + 1,
            i -> this.cfg.direction = i == 0 ? SkyLyricsConfig.Direction.FOLLOW : SkyLyricsConfig.Direction.values()[i - 1]
         )
         .when(() -> this.cfg.placement == SkyLyricsConfig.Placement.SKY || this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row lazyFollow = new Controls.Toggle(
            Tr.t("Lazy follow"), Tr.t("Wait until you turn away, then glide over"), () -> this.cfg.lazyFollow, v -> this.cfg.lazyFollow = v
         )
         .when(
            () -> this.cfg.placement == SkyLyricsConfig.Placement.SKY
                  && this.cfg.layout != SkyLyricsConfig.Layout.WORLD
                  && this.cfg.direction == SkyLyricsConfig.Direction.FOLLOW
         );
      Controls.Row viewLock = new Controls.Toggle(
            Tr.t("View lock"), Tr.t("Pin the lyrics where you look now"), () -> this.cfg.viewLock, v -> this.cfg.viewLock = v
         )
         .when(() -> this.cfg.placement == SkyLyricsConfig.Placement.SKY || this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row height = new Controls.Slider(
            Tr.t("Height"),
            Tr.t("How high above the horizon"),
            -10.0,
            80.0,
            1.0,
            () -> (double)this.cfg.height,
            v -> this.cfg.height = (float)v,
            v -> Math.round(v) + "°"
         )
         .when(() -> heightApplies(this.cfg.layout, this.cfg.placement, this.cfg.direction));
      Controls.Row distance = new Controls.Slider(
            Tr.t("Distance"),
            Tr.t("How far away they float"),
            8.0,
            160.0,
            1.0,
            () -> (double)this.cfg.distance,
            v -> this.cfg.distance = (float)v,
            v -> Tr.t("%s blocks", distanceBlocks(this.cfg.placement, v, Minecraft.getInstance().options.getEffectiveRenderDistance(), skyReach(this.cfg)))
         )
         .when(() -> this.cfg.layout != SkyLyricsConfig.Layout.WORLD);
      Controls.Row worldDistance = new Controls.Slider(
            Tr.t("Distance"),
            Tr.t("How far away they float"),
            0.5,
            2.0,
            0.05,
            () -> (double)this.cfg.worldDistance,
            v -> this.cfg.worldDistance = (float)v,
            SkyLyricsScreen::times
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row size = new Controls.Slider(
         Tr.t("Size"), null, 0.3, 3.0, 0.05, () -> (double)this.cfg.size, v -> this.cfg.size = (float)v, SkyLyricsScreen::times
      );
      Controls.Row worldWords = new Controls.Slider(
            Tr.t("Words at once"),
            Tr.t("How many words float around you"),
            1.0,
            10.0,
            1.0,
            () -> (double)this.cfg.worldWords,
            v -> this.cfg.worldWords = (int)Math.round(v),
            v -> String.valueOf(Math.round(v))
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD && (!this.cfg.worldFlow || !this.cfg.worldHold));
      Controls.Row linger = new Controls.Slider(
            Tr.t("Linger"),
            Tr.t("How slowly sung words fade"),
            0.8,
            6.0,
            0.1,
            () -> (double)this.cfg.worldFade,
            v -> this.cfg.worldFade = (float)v,
            SkyLyricsScreen::linger
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row tilt = new Controls.Slider(
            Tr.t("Tilt"),
            Tr.t("How much the words turn and lean, 0 faces you"),
            0.0,
            2.0,
            0.05,
            () -> (double)this.cfg.worldTilt,
            v -> this.cfg.worldTilt = (float)v,
            SkyLyricsScreen::percent
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row rise = new Controls.Slider(
            Tr.t("Float up"),
            Tr.t("How far the words drift up, 0 keeps them still"),
            0.0,
            2.0,
            0.05,
            () -> (double)this.cfg.worldRise,
            v -> this.cfg.worldRise = (float)v,
            SkyLyricsScreen::percent
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row flow = new Controls.Toggle(
            Tr.t("Flowing line"), Tr.t("Words read left to right instead of scattering"), () -> this.cfg.worldFlow, v -> this.cfg.worldFlow = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row curve = new Controls.Slider(
            Tr.t("Line curve"),
            Tr.t("How much a flowing line slopes and bends, 0 keeps it straight"),
            0.0,
            2.0,
            0.05,
            () -> (double)this.cfg.worldCurve,
            v -> this.cfg.worldCurve = (float)v,
            SkyLyricsScreen::percent
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD && this.cfg.worldFlow);
      Controls.Row hold = new Controls.Toggle(
            Tr.t("Keep the whole line"), Tr.t("Earlier words stay lit until the line ends"), () -> this.cfg.worldHold, v -> this.cfg.worldHold = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row nudge = new Controls.Toggle(
            Tr.t("Slide apart"), Tr.t("Words that overlap glide out of each other's way"), () -> this.cfg.worldNudge, v -> this.cfg.worldNudge = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row middle = new Controls.Toggle(
            Tr.t("Keep the middle clear"),
            Tr.t("Words float off to the side so you can always see the game"),
            () -> this.cfg.worldClearMiddle,
            v -> this.cfg.worldClearMiddle = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row avoid = new Controls.Toggle(
            Tr.t("Keep off players"),
            Tr.t("Words move out of the way of other players, for PvP"),
            () -> this.cfg.worldAvoidPlayers,
            v -> this.cfg.worldAvoidPlayers = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row knock = new Controls.Toggle(
            Tr.t("Hit to knock"), Tr.t("Hitting a word knocks it away and it springs back"), () -> this.cfg.worldKnock, v -> this.cfg.worldKnock = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row tint = new Controls.Toggle(
            Tr.t("Sky tint"), Tr.t("Words take on a little of the sky colour"), () -> this.cfg.worldTint, v -> this.cfg.worldTint = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row glide = new Controls.Toggle(
            Tr.t("Elytra mode"), Tr.t("Words travel with you when you glide, ride or fly"), () -> this.cfg.worldGlide, v -> this.cfg.worldGlide = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row death = new Controls.Toggle(
            Tr.t("Death animation"), Tr.t("Words drop out of the sky when you die"), () -> this.cfg.worldDeath, v -> this.cfg.worldDeath = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row songTitle = new Controls.Toggle(
            Tr.t("Song title"), Tr.t("A new song's name floats up in the sky"), () -> this.cfg.worldTitle, v -> this.cfg.worldTitle = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row previous = new Controls.Toggle(
            Tr.t("Previous line"), Tr.t("The line that just ended, faded"), () -> this.cfg.showPrevious, v -> this.cfg.showPrevious = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.LINES);
      Controls.Row next = new Controls.Toggle(Tr.t("Next line"), Tr.t("What's coming up, dimmed"), () -> this.cfg.showNext, v -> this.cfg.showNext = v)
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.LINES);
      Controls.Row karaoke = new Controls.Toggle(
            Tr.t("Karaoke fill"), Tr.t("Words light up as they are sung, in the lyrics and in the top bar"), () -> this.cfg.karaoke, v -> this.cfg.karaoke = v
         )
         .when(() -> karaokeApplies(this.cfg));
      Controls.Row grow = new Controls.Toggle(
            Tr.t("Bigger current word"), Tr.t("The word being sung grows a little"), () -> this.cfg.growWord, v -> this.cfg.growWord = v
         )
         .when(() -> flatLayout(this.cfg.layout) && this.cfg.karaoke);
      Controls.Row animation = new Controls.Segmented(
            Tr.t("Animation"),
            Tr.t("How lines come in"),
            new String[]{Tr.t("Words"), Tr.t("Fade"), Tr.t("Rise"), Tr.t("Pop"), Tr.t("Type"), Tr.t("Slide")},
            () -> this.cfg.animation.ordinal(),
            i -> this.cfg.animation = SkyLyricsConfig.Animation.values()[i]
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.LINES);
      Controls.Row arrival = new Controls.Segmented(
            Tr.t("Arrival"),
            null,
            new String[]{Tr.t("Pop"), Tr.t("Drop"), Tr.t("Zoom"), Tr.t("Fade"), Tr.t("Type")},
            () -> this.cfg.worldArrival.ordinal(),
            i -> this.cfg.worldArrival = SkyLyricsConfig.WorldArrival.values()[i]
         )
         .describe(() -> {
            return switch (this.cfg.worldArrival) {
               case POP -> Tr.t("Words pop up, or glide in on a flowing line");
               case DROP -> Tr.t("Each word drops in from above and bounces");
               case ZOOM -> Tr.t("Each word grows out of nothing");
               case FADE -> Tr.t("Each word slowly fades in");
               case TYPE -> Tr.t("Each word's letters appear one by one, as if typed");
            };
         })
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row leaving = new Controls.Segmented(
            Tr.t("Leaving"),
            null,
            new String[]{Tr.t("Shrink"), Tr.t("Float"), Tr.t("Blow"), Tr.t("Sink"), Tr.t("Dissolve")},
            () -> this.cfg.worldLeave.ordinal(),
            i -> this.cfg.worldLeave = SkyLyricsConfig.WorldLeave.values()[i]
         )
         .describe(() -> {
            return switch (this.cfg.worldLeave) {
               case SHRINK -> Tr.t("Each sung word fades and shrinks a little");
               case FLOAT -> Tr.t("Each sung word floats up as it fades");
               case BLOW -> Tr.t("Each sung word blows away on the wind");
               case SINK -> Tr.t("Each sung word sinks down as it fades");
               case DISSOLVE -> Tr.t("Each sung word comes apart letter by letter");
            };
         })
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row soft = new Controls.Toggle(
            Tr.t("Soft edges"), Tr.t("Only a glow round the letters, no dark shadow or outline"), () -> this.cfg.worldSoft, v -> this.cfg.worldSoft = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row big = new Controls.Toggle(
            Tr.t("One big word"), Tr.t("One word in each line is drawn bigger than the rest"), () -> this.cfg.worldBig, v -> this.cfg.worldBig = v
         )
         .when(() -> this.cfg.layout == SkyLyricsConfig.Layout.WORLD);
      Controls.Row pulse = new Controls.Toggle(Tr.t("Pulse"), Tr.t("The glow flares up as each new line starts"), () -> this.cfg.pulse, v -> this.cfg.pulse = v)
         .when(() -> flatLayout(this.cfg.layout));
      Controls.Row capitals = new Controls.Toggle(
         Tr.t("CAPITALS"), Tr.t("Write every lyric in capital letters"), () -> this.cfg.uppercase, v -> this.cfg.uppercase = v
      );
      Controls.Row romaji = new Controls.Toggle(
            Tr.t("Romaji"), Tr.t("Latin letters under Japanese and Korean lines, if any"), () -> this.cfg.showRomaji, v -> this.cfg.showRomaji = v
         )
         .when(() -> flatLayout(this.cfg.layout));
      return List.of(
         new Controls.Card(
            Tr.t("Position"),
            layout,
            placement,
            direction,
            viewLock,
            lazyFollow,
            height,
            distance,
            worldDistance,
            size,
            worldWords,
            linger,
            tilt,
            rise,
            flow,
            curve,
            hold,
            middle,
            nudge,
            avoid,
            knock,
            tint,
            glide,
            death,
            songTitle
         ),
         new Controls.Card(Tr.t("Lines"), previous, next, karaoke, grow, animation, arrival, leaving, soft, big, pulse, capitals, romaji)
      );
   }

   private List<Controls.Card> lookTab() {
      Controls.Row mode = new Controls.Segmented(
         Tr.t("Colour"),
         Tr.t("From the album cover, or your own"),
         new String[]{Tr.t("Album"), Tr.t("Pick"), Tr.t("Rainbow"), Tr.t("Time of day"), Tr.t("Each line")},
         () -> this.cfg.colorMode.ordinal(),
         i -> this.cfg.colorMode = SkyLyricsConfig.ColorMode.values()[i]
      );
      Controls.Row swatches = new Controls.Swatches(
            Tr.t("Pick a colour"), null, SWATCHES, swatchNames(), () -> this.cfg.colorMode == SkyLyricsConfig.ColorMode.FIXED ? this.cfg.color : -1, c -> {
               this.cfg.color = c;
               this.cfg.colorMode = SkyLyricsConfig.ColorMode.FIXED;
            }
         )
         .narrateAs(Tr.t("Lyrics colour"));
      Controls.Row albumColor = new Controls.Info(Tr.t("Album colour"), null, () -> {
         Track track = this.mod.tracker().track();
         if (track == Track.NONE) {
            return Tr.t("no song playing");
         } else {
            return this.mod.art().hasTexture() ? String.format(Locale.ROOT, "#%06X", this.mod.art().color() & 16777215) : Tr.t("no album cover");
         }
      }).when(() -> this.cfg.colorMode == SkyLyricsConfig.ColorMode.ALBUM);
      Controls.Row twoTone = new Controls.Toggle(
         Tr.t("Two-tone"), Tr.t("Each line fades into a second colour"), () -> this.cfg.twoTone, v -> this.cfg.twoTone = v
      );
      Controls.Row toneSwatches = new Controls.Swatches(
            Tr.t("Second colour"), null, SWATCHES, swatchNames(), () -> this.cfg.toneColor, c -> this.cfg.toneColor = c
         )
         .when(() -> this.cfg.twoTone);
      Controls.Row font = new Controls.Segmented(
         Tr.t("Font"),
         Tr.t("Letter style"),
         new String[]{Tr.t("Bold"), Tr.t("Smooth"), Tr.t("Round"), Tr.t("Handwritten"), Tr.t("Minecraft")},
         () -> !this.cfg.smoothFont ? 4 : (this.cfg.scriptFont ? 3 : (this.cfg.roundFont ? 2 : (this.cfg.boldFont ? 0 : 1))),
         i -> {
            this.cfg.smoothFont = i != 4;
            this.cfg.scriptFont = i == 3;
            this.cfg.roundFont = i == 2;
            if (i < 2) {
               this.cfg.boldFont = i == 0;
            }
         }
      );
      Controls.Row depth = new Controls.Toggle(
            Tr.t("Depth"), Tr.t("A solid edge that makes the letters look 3D"), () -> this.cfg.depth, v -> this.cfg.depth = v
         )
         .when(() -> depthApplies(this.cfg));
      Controls.Row glow = new Controls.Slider(
         Tr.t("Glow"),
         Tr.t("Soft light around the letters"),
         0.0,
         1.0,
         0.05,
         () -> (double)this.cfg.glow,
         v -> this.cfg.glow = (float)v,
         SkyLyricsScreen::percent
      );
      Controls.Row glowMode = new Controls.Segmented(
            Tr.t("Glow colour"),
            Tr.t("The words' colour, or one of its own"),
            new String[]{Tr.t("Same"), Tr.t("Pick")},
            () -> this.cfg.glowPick ? 1 : 0,
            i -> this.cfg.glowPick = i == 1
         )
         .when(() -> this.cfg.glow > 0.01F);
      Controls.Row glowSwatches = new Controls.Swatches(
            Tr.t("Pick a colour"), null, SWATCHES, swatchNames(), () -> this.cfg.glowPick ? this.cfg.glowColor : -1, c -> {
               this.cfg.glowColor = c;
               this.cfg.glowPick = true;
            }
         )
         .narrateAs(Tr.t("Glow colour"))
         .when(() -> this.cfg.glow > 0.01F && this.cfg.glowPick);
      Controls.Row shadow = new Controls.Toggle(
            Tr.t("Shadow"), Tr.t("A dark edge so text reads on bright skies"), () -> this.cfg.shadow, v -> this.cfg.shadow = v
         )
         .when(() -> shadowApplies(this.cfg));
      Controls.Row opacity = new Controls.Slider(
         Tr.t("Opacity"), null, 0.2, 1.0, 0.05, () -> (double)this.cfg.opacity, v -> this.cfg.opacity = (float)v, SkyLyricsScreen::percent
      );
      Controls.Row seeThrough = new Controls.Toggle(
         Tr.t("See through blocks"), Tr.t("Stay visible behind hills and walls"), () -> this.cfg.seeThroughBlocks, v -> this.cfg.seeThroughBlocks = v
      );
      Controls.Row layer = new Controls.Segmented(Tr.t("Draw on top"), null, new String[]{Tr.t("Auto"), Tr.t("Always"), Tr.t("Never")}, () -> {
         return switch (this.cfg.layer) {
            case AUTO -> 0;
            case SCREEN -> 1;
            case WORLD -> 2;
         };
      }, i -> this.cfg.layer = i == 0 ? SkyLyricsConfig.Layer.AUTO : (i == 1 ? SkyLyricsConfig.Layer.SCREEN : SkyLyricsConfig.Layer.WORLD)).describe(() -> {
         return switch (this.cfg.layer) {
            case AUTO -> Tr.t("On top when needed: shaders, rain, See through blocks");
            case SCREEN -> Tr.t("Over everything: shaders and clouds can't dim it");
            case WORLD -> Tr.t("In the world: hills hide it, shaders light it");
         };
      }).when(() -> flatLayout(this.cfg.layout));
      Controls.Row night = new Controls.Cycle(
         Tr.t("Night sky"),
         Tr.t("Shows at night with music"),
         skyNames(),
         () -> this.cfg.sky.ordinal(),
         i -> this.cfg.sky = SkyLyricsConfig.SkyEffect.values()[i]
      );
      BooleanSupplier anySky = () -> anySkyEffect(this.cfg);
      Controls.Row shootingStars = new Controls.Toggle(
         Tr.t("Shooting stars"), Tr.t("Now and then, more when the lyrics are busy"), () -> this.cfg.shootingStars, v -> this.cfg.shootingStars = v
      );
      Controls.Row twinkle = new Controls.Toggle(
         Tr.t("Twinkling stars"), Tr.t("Soft sparkles around the lyrics"), () -> this.cfg.twinkle, v -> this.cfg.twinkle = v
      );
      Controls.Row skyColors = new Controls.Segmented(
            Tr.t("Sky colours"),
            null,
            new String[]{Tr.t("Classic"), Tr.t("Album"), Tr.t("Lyrics")},
            () -> this.cfg.skyColors.ordinal(),
            i -> this.cfg.skyColors = SkyLyricsConfig.SkyColors.values()[i]
         )
         .when(anySky);
      Controls.Row skySpeed = new Controls.Segmented(
            Tr.t("Sky speed"),
            null,
            new String[]{Tr.t("Slow"), Tr.t("Normal"), Tr.t("Fast")},
            () -> this.cfg.skySpeed.ordinal(),
            i -> this.cfg.skySpeed = SkyLyricsConfig.SkySpeed.values()[i]
         )
         .when(() -> skySpeedApplies(this.cfg));
      Controls.Row skyStrength = new Controls.Slider(
            Tr.t("Strength"), null, 0.1, 1.0, 0.05, () -> (double)this.cfg.skyStrength, v -> this.cfg.skyStrength = (float)v, SkyLyricsScreen::percent
         )
         .when(anySky);
      Controls.Row skyPulse = new Controls.Toggle(
            Tr.t("Pulse with the lyrics"), Tr.t("Brightens as each new line starts"), () -> this.cfg.skyPulse, v -> this.cfg.skyPulse = v
         )
         .when(anySky);
      Controls.Row constellations = new Controls.Toggle(
         Tr.t("Constellations"), Tr.t("Star patterns joined by thin lines"), () -> this.cfg.constellations, v -> this.cfg.constellations = v
      );
      Controls.Row hat = new Controls.Cycle(
         Tr.t("Hat"),
         Tr.t("See it in third person (F5). Only you can see it"),
         List.of(
            Tr.t("None"),
            Tr.t("Halo"),
            Tr.t("Neon headphones"),
            Tr.t("Conical hat"),
            Tr.t("Crown"),
            Tr.t("Cat ears"),
            Tr.t("Pumpkin head"),
            Tr.t("Top hat"),
            Tr.t("Devil horns"),
            Tr.t("Music notes"),
            Tr.t("Neon shades"),
            Tr.t("Antennae"),
            Tr.t("Flower crown"),
            Tr.t("Propeller cap")
         ),
         () -> this.cfg.hat.ordinal(),
         i -> this.cfg.hat = SkyLyricsConfig.Hat.values()[i]
      );
      Controls.Row hatPulse = new Controls.Toggle(
            Tr.t("Glow with the lyrics"), Tr.t("Flares up with each new line"), () -> this.cfg.hatPulse, v -> this.cfg.hatPulse = v
         )
         .when(() -> this.cfg.hat != SkyLyricsConfig.Hat.NONE);
      Controls.Row crosshair = new Controls.Cycle(
         Tr.t("Crosshair"),
         Tr.t("Drawn in your lyrics colour"),
         List.of(Tr.t("Normal"), Tr.t("Dot"), Tr.t("Cross"), Tr.t("Circle"), Tr.t("Corners"), Tr.t("Note"), Tr.t("Heart"), Tr.t("Diamond")),
         () -> this.cfg.crosshair.ordinal(),
         i -> this.cfg.crosshair = SkyLyricsConfig.Crosshair.values()[i]
      );
      Controls.Row crosshairPulse = new Controls.Toggle(
            Tr.t("Flash with the lyrics"), Tr.t("Brightens as each new line starts"), () -> this.cfg.crosshairPulse, v -> this.cfg.crosshairPulse = v
         )
         .when(() -> this.cfg.crosshair != SkyLyricsConfig.Crosshair.NORMAL);
      return List.of(
         new Controls.Card(Tr.t("Themes"), new ThemePicker(this.cfg)),
         new Controls.Card(Tr.t("Colour"), mode, swatches, albumColor, twoTone, toneSwatches),
         new Controls.Card(Tr.t("Style"), font, depth, glow, glowMode, glowSwatches, shadow, opacity, seeThrough, layer),
         new Controls.Card(Tr.t("Sky"), night, constellations, shootingStars, twinkle, skyColors, skySpeed, skyStrength, skyPulse),
         new Controls.Card(Tr.t("Hat"), hat, hatPulse),
         new Controls.Card(Tr.t("Crosshair"), crosshair, crosshairPulse)
      );
   }

   private List<Controls.Card> musicTab() {
      MediaTracker tracker = this.mod.tracker();
      LyricsService service = this.mod.lyrics();
      Controls.Row status = new Controls.Buttons(
            Tr.t("Lyrics"),
            "",
            new Controls.Button(
               () -> Tr.t("Retry"),
               service::retry,
               () -> service.state() == LyricsService.State.NOT_FOUND || service.state() == LyricsService.State.ERROR,
               false
            )
         )
         .describe(this::lyricsStatus);
      String savedPlayer = this.cfg.preferredPlayer;
      Controls.Row player = new Controls.Cycle(
         Tr.t("Player"),
         Tr.t("Which app to follow"),
         playerChoices(PLAYER_KEYS, PLAYER_NAMES, savedPlayer, Tr.t("Auto")),
         () -> playerIndex(PLAYER_KEYS, this.cfg.preferredPlayer),
         i -> {
            this.cfg.preferredPlayer = i < PLAYER_KEYS.length ? PLAYER_KEYS[i] : savedPlayer;
            tracker.refresh();
         }
      );
      Controls.Row connection = new Controls.Info(
         Tr.t("Status"),
         null,
         () -> {
            if (this.cfg.demoMode) {
               return Tr.t("Playing the demo song");
            } else if (!tracker.connected()) {
               String error = tracker.error();
               return error != null && !error.isEmpty() ? error : Tr.t("Can't reach music players");
            } else {
               return tracker.track() == Track.NONE
                  ? (
                     SkyLyricsClient.mac() && !"spotify-web".equals(this.cfg.preferredPlayer)
                        ? Tr.t("No Spotify or Music playing (browsers can't be read on a Mac)")
                        : Tr.t("No music playing")
                  )
                  : Tr.t("Following %s", tracker.sourceName());
            }
         }
      );
      Controls.Row connectionHelp = new Controls.Paragraph(() -> tracker.error())
         .when(() -> !this.cfg.demoMode && !tracker.connected() && !tracker.error().isEmpty());
      Controls.Row timing = new Controls.Slider(
            Tr.t("Timing"),
            Tr.t("Late? Move right. Early? Left"),
            -5000.0,
            5000.0,
            50.0,
            () -> (double)this.cfg.syncOffsetMs,
            v -> this.cfg.syncOffsetMs = (int)Math.round(v),
            SkyLyricsScreen::seconds
         )
         .narrateHint();
      Controls.Row songTiming = new Controls.Slider(
            Tr.t("This song"),
            Tr.t("Added to Timing, for this song only"),
            -5000.0,
            5000.0,
            50.0,
            () -> (double)this.cfg.songOffset(tracker.track()),
            v -> this.cfg.setSongOffset(tracker.track(), (int)Math.round(v)),
            SkyLyricsScreen::seconds
         )
         .when(() -> tracker.track() != Track.NONE)
         .searchOnlyWhenShown();
      Controls.Row demo = new Controls.Toggle(Tr.t("Demo song"), Tr.t("A built-in song for trying things out"), () -> this.cfg.demoMode, v -> {
         this.cfg.demoMode = v;
         tracker.refresh();
      });
      Controls.Row plain = new Controls.Toggle(
         Tr.t("Untimed lyrics"), Tr.t("If a song has no timing, spread the lines out"), () -> this.cfg.showPlainLyrics, v -> this.cfg.showPlainLyrics = v
      );
      Controls.Row library = new Controls.Buttons(
         Tr.t("Song library"),
         Tr.t("Pick a song to play (key: %s)", keyName(this.mod.libraryKey())),
         new Controls.Button(Tr.t("Open"), () -> this.minecraft.gui.setScreen(new LibraryScreen(this)))
      );
      Controls.Row recent = new Controls.Toggle(
         Tr.t("Recently heard"),
         Tr.t("Remember the songs you play, to pick from the song library. Kept on this computer only"),
         () -> this.cfg.recentSongs,
         v -> this.cfg.recentSongs = v
      );
      Controls.Row forget = new Controls.Buttons(
            Tr.t("Forget recently heard"), Tr.t("Empties the Recently heard list"), new Controls.Button(Tr.t("Clear"), () -> this.mod.heard().clear())
         )
         .when(() -> this.cfg.recentSongs);
      return List.of(
         new Controls.Card(Tr.t("Now playing"), new SkyLyricsScreen.NowPlayingRow(), status, library, recent, forget),
         new Controls.Card(Tr.t("Player"), player, connection, connectionHelp, timing, songTiming, demo, plain),
         this.spotifyCard()
      );
   }

   private Controls.Card spotifyCard() {
      SpotifyWebSource spotify = this.mod.spotify();
      BooleanSupplier web = () -> "spotify-web".equals(this.cfg.preferredPlayer);
      Controls.Row help = new Controls.Paragraph(
            () -> Tr.t(
                  "Follows your Spotify account on any device, even your phone. Spotify needs you to make a free app for this: open the dashboard, create an app with the Redirect URI below and Web API ticked, then paste its Client ID here."
               )
         )
         .when(web);
      Controls.Row dashboard = new Controls.Buttons(
            Tr.t("Spotify dashboard"),
            Tr.t("Needs a Spotify Premium account"),
            new Controls.Button(Tr.t("Open"), () -> ConfirmLinkScreen.confirmLinkNow(this, URI.create("https://developer.spotify.com/dashboard")))
         )
         .when(web);
      Controls.Row redirect = new Controls.Buttons(
            Tr.t("Redirect URI"),
            "http://127.0.0.1:43827/callback",
            new Controls.Button(Tr.t("Copy"), () -> this.minecraft.keyboardHandler.setClipboard("http://127.0.0.1:43827/callback"))
         )
         .when(web);
      Controls.Row clientId = new Controls.Buttons(Tr.t("Client ID"), "", new Controls.Button(Tr.t("Paste"), () -> {
         String next = SpotifyWebSource.pastedClientId(this.minecraft.keyboardHandler.getClipboard());
         if (!next.equals(this.cfg.spotifyClientId)) {
            spotify.cancelLogin();
         }

         this.cfg.spotifyClientId = next;
         this.tracker().refresh();
      })).describe(() -> {
         String id = this.cfg.spotifyClientId;
         if (id.isEmpty()) {
            return Tr.t("Not set yet");
         } else {
            return SpotifyWebSource.validClientId(id) ? id.substring(0, 4) + "…" + id.substring(28) : Tr.t("That isn't a Client ID");
         }
      }).when(web);
      Controls.Row account = new Controls.Buttons(Tr.t("Account"), "", new Controls.Button(() -> {
         return switch (spotify.account()) {
            case WAITING -> Tr.t("Cancel");
            case SIGNED_IN -> Tr.t("Sign out");
            default -> Tr.t("Sign in");
         };
      }, () -> {
         switch (spotify.account()) {
            case WAITING:
               spotify.cancelLogin();
               break;
            case SIGNED_IN:
               this.spotifyError = "";
               spotify.signOut();
               break;
            default:
               this.spotifyError = "";

               try {
                  ConfirmLinkScreen.confirmLinkNow(this, URI.create(spotify.startLogin()));
               } catch (IOException var3x) {
                  this.spotifyError = var3x.getMessage();
               }
         }

         this.tracker().refresh();
      }, () -> spotify.account() != SpotifyWebSource.Account.NO_CLIENT_ID, true)).describe(() -> {
         return switch (spotify.account()) {
            case NO_CLIENT_ID -> Tr.t("Paste your Client ID first");
            case SIGNED_OUT -> Tr.t("Not signed in");
            case WAITING -> Tr.t("Waiting for your browser…");
            case SIGNED_IN -> Tr.t("Signed in");
         };
      }).when(web);
      Controls.Row problem = new Controls.Paragraph(() -> spotifyNote(spotify.account(), spotify.problem(), this.spotifyError))
         .when(() -> web.getAsBoolean() && !spotifyNote(spotify.account(), spotify.problem(), this.spotifyError).isEmpty());
      return new Controls.Card(Tr.t("Spotify account"), help, dashboard, redirect, clientId, account, problem);
   }

   static String spotifyNote(SpotifyWebSource.Account account, String problem, @Nullable String error) {
      if (account == SpotifyWebSource.Account.SIGNED_IN) {
         return "";
      } else {
         String note = !problem.isEmpty() ? problem : (error == null ? "" : error);
         return note.isEmpty() && account == SpotifyWebSource.Account.WAITING
            ? Tr.t("If Spotify shows INVALID_CLIENT, check the Client ID and that your app has the Redirect URI above, exactly as shown")
            : note;
      }
   }

   private MediaTracker tracker() {
      return this.mod.tracker();
   }

   public static String seconds(double ms) {
      return Math.abs(ms) < 5.0 ? Formats.seconds("%.0f", 0.0) : Formats.seconds("%+.2f", ms / 1000.0);
   }

   static String linger(double seconds) {
      return Formats.seconds("%.1f", seconds);
   }

   static String times(double value) {
      return Formats.number("%.2f×", value);
   }

   private List<Controls.Card> displayTab() {
      Controls.Row f1 = new Controls.Toggle(Tr.t("Hide with F1"), Tr.t("When you hide the HUD"), () -> this.cfg.hideWithF1, v -> this.cfg.hideWithF1 = v);
      Controls.Row menus = new Controls.Toggle(
         Tr.t("Hide in menus"), Tr.t("When a menu or chat is open"), () -> this.cfg.hideInMenus, v -> this.cfg.hideInMenus = v
      );
      Controls.Row paused = new Controls.Toggle(
         Tr.t("Hide when paused"), Tr.t("When the music is paused"), () -> this.cfg.hideWhenPaused, v -> this.cfg.hideWhenPaused = v
      );
      Controls.Row nether = new Controls.Toggle(Tr.t("Hide in the Nether"), null, () -> this.cfg.hideInNether, v -> this.cfg.hideInNether = v);
      Controls.Row end = new Controls.Toggle(Tr.t("Hide in the End"), null, () -> this.cfg.hideInEnd, v -> this.cfg.hideInEnd = v);
      Controls.Row water = new Controls.Toggle(
         Tr.t("Hide underwater"), Tr.t("While your head is underwater"), () -> this.cfg.hideUnderwater, v -> this.cfg.hideUnderwater = v
      );
      Controls.Row caves = new Controls.Toggle(
         Tr.t("Hide in caves"), Tr.t("When there's no open sky above you"), () -> this.cfg.hideInCaves, v -> this.cfg.hideInCaves = v
      );
      Controls.Row underground = new Controls.Toggle(
            Tr.t("Show underground too"),
            Tr.t("With See through blocks off, lyrics stay visible in caves and under roofs"),
            () -> this.cfg.showUnderground,
            v -> this.cfg.showUnderground = v
         )
         .when(() -> showUndergroundApplies(this.cfg));
      Controls.Row multiplayer = new Controls.Toggle(
         Tr.t("Hide in multiplayer"), Tr.t("Only show things in your own worlds"), () -> this.cfg.hideInMultiplayer, v -> this.cfg.hideInMultiplayer = v
      );
      Controls.Row card = new Controls.Toggle(
         Tr.t("Top bar"), Tr.t("Song and lyrics in a bar on screen"), () -> this.cfg.nowPlayingHud, v -> this.cfg.nowPlayingHud = v
      );
      Controls.Row barLyrics = new Controls.Toggle(
            Tr.t("Lyrics in the bar"), Tr.t("The line being sung, word by word"), () -> this.cfg.barLyrics, v -> this.cfg.barLyrics = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row clock = new Controls.Toggle(Tr.t("Clock"), Tr.t("The time on the left of the bar"), () -> this.cfg.barClock, v -> this.cfg.barClock = v)
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row ping = new Controls.Toggle(
            Tr.t("Ping"), Tr.t("Signal bars for your connection to the server"), () -> this.cfg.barPing, v -> this.cfg.barPing = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row frameRate = new Controls.Toggle(
            Tr.t("FPS"), Tr.t("Frames per second, right of the bar"), () -> this.cfg.barStats, v -> this.cfg.barStats = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row onlyOnChange = new Controls.Toggle(
            Tr.t("Song name only on change"),
            Tr.t("The song name shows for a few seconds, then hides"),
            () -> this.cfg.hudOnlyOnChange,
            v -> this.cfg.hudOnlyOnChange = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row showBar = new Controls.Segmented(
            Tr.t("Show bar"),
            Tr.t("Can hide while you see the lyrics in the world"),
            new String[]{Tr.t("Always"), Tr.t("Lyrics out of view")},
            () -> this.cfg.barShow.ordinal(),
            i -> this.cfg.barShow = SkyLyricsConfig.BarShow.values()[i]
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barPosition = new Controls.Segmented(
            Tr.t("Bar position"),
            Tr.t("Bottom sits just above the hotbar"),
            new String[]{Tr.t("Top"), Tr.t("Bottom")},
            () -> this.cfg.barPosition.ordinal(),
            i -> this.cfg.barPosition = SkyLyricsConfig.BarPosition.values()[i]
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barSize = new Controls.Slider(
            Tr.t("Bar size"), null, 0.75, 1.5, 0.05, () -> (double)this.cfg.barSize, v -> this.cfg.barSize = (float)v, SkyLyricsScreen::percent
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barBackground = new Controls.Slider(
            Tr.t("Background"),
            Tr.t("How dark the bar and the Record card are"),
            0.0,
            1.0,
            0.05,
            () -> (double)this.cfg.barBackground,
            v -> this.cfg.barBackground = (float)v,
            SkyLyricsScreen::percent
         )
         .when(() -> this.cfg.nowPlayingHud || this.cfg.recordCard);
      Controls.Row barAccent = new Controls.Segmented(
            Tr.t("Accent colour"),
            Tr.t("Highlight, equaliser, progress and signal bars"),
            new String[]{Tr.t("Album"), Tr.t("Lyrics"), Tr.t("Pick")},
            () -> this.cfg.barAccent.ordinal(),
            i -> this.cfg.barAccent = SkyLyricsConfig.BarAccent.values()[i]
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barSwatches = new Controls.Swatches(
            Tr.t("Pick a colour"),
            null,
            SWATCHES,
            swatchNames(),
            () -> this.cfg.barAccent == SkyLyricsConfig.BarAccent.FIXED ? this.cfg.barAccentColor : -1,
            c -> {
               this.cfg.barAccentColor = c;
               this.cfg.barAccent = SkyLyricsConfig.BarAccent.FIXED;
            }
         )
         .narrateAs(Tr.t("Accent colour"))
         .when(() -> this.cfg.nowPlayingHud && this.cfg.barAccent == SkyLyricsConfig.BarAccent.FIXED);
      Controls.Row barArt = new Controls.Toggle(Tr.t("Album cover"), Tr.t("The round album cover on the left"), () -> this.cfg.barArt, v -> this.cfg.barArt = v)
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barSpin = new Controls.Toggle(
            Tr.t("Spin like a record"), Tr.t("The album cover turns slowly while the song plays"), () -> this.cfg.barSpin, v -> this.cfg.barSpin = v
         )
         .when(() -> this.cfg.nowPlayingHud && this.cfg.barArt);
      Controls.Row barEq = new Controls.Toggle(
            Tr.t("Equaliser"), Tr.t("Bars that move with the music"), () -> this.cfg.barEqualiser, v -> this.cfg.barEqualiser = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row barProgress = new Controls.Toggle(
            Tr.t("Song progress"), Tr.t("A line that fills up as the song plays"), () -> this.cfg.barProgress, v -> this.cfg.barProgress = v
         )
         .when(() -> this.cfg.nowPlayingHud);
      Controls.Row effects = new Controls.Segmented(
         Tr.t("Effects"),
         Tr.t("Less glow, more FPS"),
         new String[]{Tr.t("Auto"), Tr.t("Full"), Tr.t("Light")},
         () -> this.cfg.effects.ordinal(),
         i -> this.cfg.effects = SkyLyricsConfig.Effects.values()[i]
      );
      Controls.Row effectsNow = new Controls.Info(Tr.t("Right now"), null, () -> {
         int fps = Math.round(this.mod.renderer().fps());
         String state = this.mod.renderer().lightEffects() ? Tr.t("light effects") : Tr.t("full effects");
         return fps > 0 ? fps + " FPS · " + state : state;
      }).when(() -> this.cfg.effects == SkyLyricsConfig.Effects.AUTO);
      Controls.Row title = new Controls.Toggle(
         Tr.t("Lyrics on the title screen"), Tr.t("Under the buttons of the main menu"), () -> this.cfg.titleScreenLyrics, v -> this.cfg.titleScreenLyrics = v
      );
      Controls.Row openKey = new Controls.Info(Tr.t("Open settings"), null, () -> keyName(this.mod.openSettingsKey()));
      Controls.Row controls = new Controls.Buttons(
         Tr.t("More keys"),
         Tr.t("Toggle lyrics, play/pause, skip songs"),
         new Controls.Button(Tr.t("Controls"), () -> this.minecraft.gui.setScreen(new KeyBindsScreen(this, this.minecraft.options)))
      );
      Controls.Row record = new Controls.Toggle(
         Tr.t("Record card"),
         Tr.t("A small card in a corner with a spinning record, the song and how far it has played"),
         () -> this.cfg.recordCard,
         v -> this.cfg.recordCard = v
      );
      Controls.Row recordCorner = new Controls.Segmented(
            Tr.t("Corner"),
            Tr.t("Which corner of the screen the record card sits in"),
            new String[]{Tr.t("Bottom right"), Tr.t("Bottom left"), Tr.t("Top left"), Tr.t("Top right")},
            () -> this.cfg.cardCorner.ordinal(),
            i -> this.cfg.cardCorner = SkyLyricsConfig.CardCorner.values()[i]
         )
         .when(() -> this.cfg.recordCard);
      Controls.Row recordLyrics = new Controls.Toggle(
            Tr.t("Lyric line"), Tr.t("The card also shows the line being sung, under the record"), () -> this.cfg.cardLyrics, v -> this.cfg.cardLyrics = v
         )
         .when(() -> this.cfg.recordCard);
      Controls.Row recordLines = new Controls.Segmented(
            Tr.t("Card lines"),
            Tr.t("Just the line being sung, or the line before and after it too"),
            new String[]{Tr.t("1 line"), Tr.t("3 lines")},
            () -> this.cfg.cardLines >= 3 ? 1 : 0,
            i -> this.cfg.cardLines = i == 1 ? 3 : 1
         )
         .when(() -> this.cfg.recordCard && this.cfg.cardLyrics);
      return List.of(
         new Controls.Card(Tr.t("Hide"), f1, menus, paused, nether, end, water, caves, underground, multiplayer),
         new Controls.Card(
            Tr.t("Top bar"),
            card,
            barLyrics,
            clock,
            ping,
            frameRate,
            onlyOnChange,
            showBar,
            barPosition,
            barSize,
            barBackground,
            barAccent,
            barSwatches,
            barArt,
            barSpin,
            barEq,
            barProgress
         ),
         new Controls.Card(Tr.t("Record card"), record, recordCorner, recordLyrics, recordLines),
         new Controls.Card(Tr.t("Main menu"), title),
         new Controls.Card(Tr.t("Performance"), effects, effectsNow),
         new Controls.Card(Tr.t("Keys"), openKey, controls)
      );
   }

   private List<Controls.Card> aboutTab() {
      String version = FabricLoader.getInstance().getModContainer("skylyrics").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
      Controls.Row intro = new Controls.Paragraph(
         () -> Tr.t(
               "Beli's SkyLyrics shows the words of whatever song you are playing, floating in the Minecraft sky. It is free and open source (AGPL licence)."
            )
      );
      Controls.Row versionRow = new Controls.Info(Tr.t("Version"), null, () -> version);
      Controls.Row how = new Controls.Paragraph(
         () -> SkyLyricsClient.windows()
               ? Tr.t(
                  "On Windows the song comes from the media controls that pop up when you press a media key, so Spotify, browsers and most players work. Lyrics come from LRCLIB, a free community lyrics library, or from NetEase Cloud Music when LRCLIB is down or doesn't have the song. They're saved on your computer for next time."
               )
               : (
                  SkyLyricsClient.mac()
                     ? Tr.t(
                        "On macOS the mod asks the Spotify and Music apps what's playing. The first time, macOS asks if your launcher may control them: click OK. Browsers and other players can't be seen on a Mac. Lyrics come from LRCLIB, a free community lyrics library, or from NetEase Cloud Music when LRCLIB is down or doesn't have the song. They're saved on your computer for next time."
                     )
                     : Tr.t(
                        "The song comes from your music app through MPRIS, the same Linux feature your media keys use, so Spotify, browsers and most players work. Lyrics come from LRCLIB, a free community lyrics library, or from NetEase Cloud Music when LRCLIB is down or doesn't have the song. They're saved on your computer for next time."
                     )
               )
      );
      Controls.Row compat = new Controls.Paragraph(() -> Tr.t("Works with Sodium, Iris and shader packs."));
      Controls.Row links = new Controls.Buttons(
         Tr.t("Links"),
         null,
         new Controls.Button("GitHub", () -> ConfirmLinkScreen.confirmLinkNow(this, URI.create("https://github.com/arbelonson-source/belis-skylyrics"))),
         new Controls.Button("LRCLIB", () -> ConfirmLinkScreen.confirmLinkNow(this, URI.create("https://lrclib.net")))
      );
      Controls.Row updates = new Controls.Segmented(
            Tr.t("Updates"),
            Tr.t("Checked once when the game starts"),
            new String[]{Tr.t("Install"), Tr.t("Tell me"), Tr.t("Off")},
            () -> this.cfg.updates.ordinal(),
            i -> this.cfg.updates = SkyLyricsConfig.Updates.values()[i]
         )
         .describe(() -> {
            return switch (this.cfg.updates) {
               case INSTALL -> Tr.t("Download new versions by itself");
               case NOTIFY -> Tr.t("Only say when a new version is out");
               case OFF -> Tr.t("Never look for updates");
            };
         });
      return List.of(
         new Controls.Card("Beli's SkyLyrics", intro, versionRow),
         new Controls.Card(Tr.t("How it works"), how, compat, links),
         new Controls.Card(Tr.t("Updates"), updates)
      );
   }

   private String lyricsStatus() {
      return lyricsStatus(this.mod.tracker().track(), this.mod.lyrics().snapshot(), this.cfg.enabled);
   }

   static String lyricsStatus(Track playing, LyricsService.Snapshot snap, boolean lyricsOn) {
      if (playing == Track.NONE) {
         return Tr.t("Waiting for a song");
      } else if (!lyricsOn && snap.state() == LyricsService.State.IDLE) {
         return Component.translatable("skylyrics.lyrics.off").getString();
      } else {
         Lyrics lyrics = snap.lyrics();

         return switch (snap.state()) {
            case IDLE -> Tr.t("Waiting for a song");
            case LOADING -> Tr.t("Looking for lyrics…");
            case READY -> lyrics.instrumental()
            ? Tr.t("Instrumental, no words")
            : (lyrics.fromFile() ? Tr.t("Found, in the song's .lrc file") : (lyrics.synced() ? Tr.t("Found, with timing") : Tr.t("Found, without timing")));
            case NOT_FOUND -> Tr.t("No lyrics found for this song. Try Retry.");
            case ERROR -> Tr.t("Couldn't reach the lyrics sites. Check your internet, then press Retry.");
         };
      }
   }

   static String percent(double v) {
      return Formats.percent(Math.round(v * 100.0));
   }

   private static String keyName(@Nullable KeyMapping key) {
      return key != null && !key.isUnbound() ? key.getTranslatedKeyMessage().getString() : Tr.t("not set");
   }

   static int rowWidth(int screenW) {
      return Math.max(1, Math.min(440, screenW - 16) - 96 - 24);
   }

   private void layout() {
      this.pw = Math.min(440, this.width - 16);
      this.ph = Math.min(272, this.height - 16);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2 + Math.round((1.0F - this.openAnim) * 8.0F);
      this.viewX = this.px + 96 + 12;
      this.viewW = rowWidth(this.width);
      this.viewY = this.py + 40;
      this.viewH = this.ph - 40 - 32;
      int y = this.viewY + 2 - Math.round(this.scroll[this.tab]);
      int x = this.viewX + Math.round((1.0F - this.tabAnim) * 8.0F);
      int start = y;

      for (Controls.Card card : this.tabs.get(this.tab)) {
         List<Controls.Row> rows = this.shownRows(card);
         if (!rows.isEmpty()) {
            y += 12;

            for (Controls.Row row : rows) {
               if (row instanceof Controls.Paragraph p) {
                  p.measure(this.font, this.viewW);
               }

               row.x = x;
               row.w = this.viewW;
               row.y = y;
               row.prepare(this.font);
               y += row.height() + 1;
            }

            y += 9;
         }
      }

      this.contentH = y - start;
      this.scrollTarget[this.tab] = Focus.settleScroll(this.scrollTarget[this.tab], this.scrollToEnd && this.tab == 2, this.contentH, this.viewH);
      if (this.tab == 2) {
         this.scrollToEnd = false;
      }

      this.masterToggle.x = this.px + 4;
      this.masterToggle.w = 90;
      this.masterToggle.y = this.py + this.ph - 30;
   }

   private float maxScroll() {
      return Focus.maxScroll(this.contentH, this.viewH);
   }

   private List<Controls.Row> shownRows(Controls.Card card) {
      if (this.tab == 5) {
         return card.rows();
      } else {
         List<Controls.Row> rows = new ArrayList<>(card.rows().size());

         for (Controls.Row row : card.rows()) {
            if (row.shown()) {
               rows.add(row);
            }
         }

         return rows;
      }
   }

   private boolean inView(double mx, double my) {
      return Ui.inside(mx, my, this.viewX - 2, this.viewY, this.viewW + 4, this.viewH);
   }

   @Nullable
   private Controls.Row rowAt(double mx, double my) {
      if (!this.inView(mx, my)) {
         return null;
      } else {
         for (Controls.Card card : this.tabs.get(this.tab)) {
            for (Controls.Row row : this.shownRows(card)) {
               if (Ui.inside(mx, my, row.x, row.y, row.w, row.height())) {
                  return row;
               }
            }
         }

         return null;
      }
   }

   private boolean solo() {
      return this.active instanceof Controls.Slider && System.nanoTime() - this.activeSince > 180000000L;
   }

   private SkyLyricsScreen.Ring ring() {
      List<Object> stops = new ArrayList<>();
      stops.add(this.masterToggle);
      stops.add(SkyLyricsScreen.Chrome.PREVIEW);

      for (Controls.Card card : this.tabs.get(this.tab)) {
         stops.addAll(card.rows());
      }

      stops.add(SkyLyricsScreen.Chrome.RESET);
      stops.add(SkyLyricsScreen.Chrome.DONE);
      boolean[] available = new boolean[stops.size()];

      for (int i = 0; i < available.length; i++) {
         boolean var10002;
         label24: {
            if (stops.get(i) instanceof Controls.Row row && row != this.masterToggle && this.tab != 5 && !row.shown()) {
               var10002 = false;
               break label24;
            }

            var10002 = true;
         }

         available[i] = var10002;
      }

      return new SkyLyricsScreen.Ring(stops, available);
   }

   private void moveFocus(int dir) {
      this.moveFocus(dir, false);
   }

   private void moveFocus(int dir, boolean fromSearchBox) {
      this.layout();
      SkyLyricsScreen.Ring ring = this.ring();
      int from = this.focus == null ? -1 : ring.stops().indexOf(this.focus);
      if (fromSearchBox) {
         from = Focus.fromSearchBox(from, this.tab == 5);
      }

      int to = Focus.step(ring.available(), from, dir, 2);
      if (to >= 0) {
         this.focus = ring.stops().get(to);
         this.focusAt = to;
         this.focusVisible = true;
         this.announcement = this.focus instanceof Controls.Row landed ? this.landing(landed) : null;
         if (this.focus instanceof Controls.Row row && row != this.masterToggle) {
            this.tabFocus[this.tab] = row;
            this.scrollIntoView(row);
         }

         this.afterKeyboardAction();
      }
   }

   private void scrollIntoView(Controls.Row row) {
      int top = row.y - this.viewY + Math.round(this.scroll[this.tab]);
      this.scrollTarget[this.tab] = Focus.scrollIntoView(this.scrollTarget[this.tab], top, top + row.height(), this.viewH, 14, this.maxScroll());
   }

   private void validateFocus() {
      if (this.focus instanceof Controls.Row row && row != this.masterToggle) {
         SkyLyricsScreen.Ring ring = this.ring();
         int at = ring.stops().indexOf(row);
         if (at >= 0 && ring.available()[at]) {
            this.focusAt = at;
            return;
         }

         int to = at < 0 ? -1 : Focus.afterHidden(this.rowsThatShow(ring), ring.available(), at);
         this.focus = to < 0 ? null : ring.stops().get(to);
         this.focusAt = Math.max(to, 0);
         if (this.focus instanceof Controls.Row now && now != this.masterToggle) {
            this.tabFocus[this.tab] = now;
         }

         if (to >= 0 && this.focusVisible) {
            if (this.focus instanceof Controls.Row now && now != this.masterToggle) {
               this.scrollIntoView(now);
            }

            this.announcement = this.focus instanceof Controls.Row now ? this.landing(now) : this.focusedNarration();
            this.afterKeyboardAction();
         }

         return;
      }
   }

   private void switchTab(int dir) {
      int to = Math.floorMod((this.tab == 5 ? this.searchFrom : this.tab) + dir, 5);
      this.selectTab(to);
      if (this.focus == null) {
         this.focus = this.rowBackOnTab(this.tabFocus[to]);
      }

      if (this.focus instanceof Controls.Row row && row != this.masterToggle) {
         this.layout();
         this.scrollIntoView(row);
      }

      this.focusVisible = true;
      this.mouseMovedYet = false;
      this.mouseFromX = Double.NaN;
      this.announcement = this.tabSaid(to, this.focus instanceof Controls.Row row ? this.landing(row) : "");
      this.afterKeyboardAction();
   }

   private String tabSaid(int i, String row) {
      return Narration.tab(tabName(i), Tr.t("tab"), Tr.t("%s of %s", i + 1, 5), row);
   }

   @Nullable
   private Controls.Row rowBackOnTab(@Nullable Controls.Row remembered) {
      SkyLyricsScreen.Ring ring = this.ring();
      int at = Focus.backOnTab(this.rowsThatShow(ring), ring.stops().indexOf(remembered));
      return at < 0 ? null : (Controls.Row)ring.stops().get(at);
   }

   private boolean[] rowsThatShow(SkyLyricsScreen.Ring ring) {
      boolean[] rows = new boolean[ring.stops().size()];

      for (int i = 0; i < rows.length; i++) {
         rows[i] = ring.available()[i] && ring.stops().get(i) instanceof Controls.Row row && row != this.masterToggle;
      }

      return rows;
   }

   private void press(SkyLyricsScreen.Chrome button) {
      switch (button) {
         case PREVIEW:
            this.preview = true;
            this.previewClickedAt = -4611686018427387904L;
            break;
         case RESET:
            this.pressReset();
            break;
         case DONE:
            this.onClose();
      }
   }

   private void pressReset() {
      this.cfg.resetToDefaults();
      this.cfg.save();
      this.dirty = false;
      this.mod.tracker().refresh();
      this.announcement = resetSaid(true);
   }

   static String resetSaid(boolean reset) {
      return reset ? Tr.t("Settings reset") : Narration.button(Tr.t("Click again to reset"), Tr.t("button"));
   }

   static boolean resetConfirms(long now, long armedUntil) {
      return now < armedUntil && now - (armedUntil - 3000000000L) >= 400000000L;
   }

   private int doneW() {
      return Controls.buttonW(this.font.width(Tr.t("Done")), 56);
   }

   private int[] chromeRect(SkyLyricsScreen.Chrome button) {
      int fy = this.py + this.ph - 32 + 8;

      return switch (button) {
         case PREVIEW -> new int[]{this.previewX, this.py + 12, this.previewW, 16};
         case RESET -> new int[]{this.viewX, fy, this.resetW, 16};
         case DONE -> new int[]{this.px + this.pw - 12 - this.doneW(), fy, this.doneW(), 16};
      };
   }

   private String focusNarration() {
      return Narration.previewOr(this.preview, this.previewText(), this.keyboardNarration());
   }

   private String keyboardNarration() {
      if (this.announcement != null) {
         return this.announcement;
      } else {
         return this.typing ? Narration.join(Tr.t("Search"), Tr.t("text box"), this.query, this.searchSaid) : this.focusedNarration();
      }
   }

   private String focusedNarration() {
      if (this.focus instanceof Controls.Row row) {
         return this.rowNarration(row);
      } else if (this.focus instanceof SkyLyricsScreen.Chrome button) {
         String name = switch (button) {
            case PREVIEW -> Tr.t("Preview");
            case RESET -> System.nanoTime() < this.resetArmedUntil ? Tr.t("Click again to reset") : Tr.t("Reset all");
            case DONE -> Tr.t("Done");
         };
         return Narration.join(name, Tr.t("button"));
      } else {
         return "";
      }
   }

   private String landing(Controls.Row row) {
      return Narration.landed(this.rowNarration(row), this.placeText(row), row.hint());
   }

   private String placeText(Controls.Row row) {
      SkyLyricsScreen.Ring ring = this.ring();
      Focus.Place place = Focus.place(this.rowsThatShow(ring), ring.stops().indexOf(row));
      return place == null ? "" : Component.translatable("narrator.position.list", place.n(), place.of()).getString();
   }

   private String rowNarration(Controls.Row row) {
      return Narration.row(row.narration(), this.tab == 5 && row != this.masterToggle && !row.shown(), Tr.t("not in use now"));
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
      if (Double.isNaN(this.mouseFromX)) {
         this.mouseFromX = mx;
         this.mouseFromY = my;
      } else if (Focus.mouseMoved(this.mouseFromX, this.mouseFromY, mx, my)) {
         this.mouseMovedYet = true;
      }

      super.mouseMoved(mx, my);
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
      output.add(NarratedElementType.USAGE, Component.literal(keysHint(SkyLyricsClient.mac())));
      String now = this.focusNarration();
      if (!now.isEmpty()) {
         output.nest().add(NarratedElementType.TITLE, Component.literal(now));
      }
   }

   static String keysHint(boolean mac) {
      return Tr.t(
         "Tab or Up and Down to move, Left and Right to change, Enter to press, Page Up and Page Down to scroll, Ctrl+Tab for the next tab, %s to search",
         mac ? "Cmd+F" : Tr.t("Ctrl+F")
      );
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
      this.openAnim = Ui.approach(this.openAnim, 1.0F, dt, 12.0F);
      this.tabAnim = Ui.approach(this.tabAnim, 1.0F, dt, 14.0F);
      this.scroll[this.tab] = Ui.approach(this.scroll[this.tab], this.scrollTarget[this.tab], dt, 18.0F);
      this.layout();
      if (this.picks.follow(this.width, this.height) && this.ringShows() && this.focus instanceof Controls.Row row && row != this.masterToggle) {
         this.scrollIntoView(row);
      }

      this.validateFocus();
      if (this.preview) {
         this.renderPreviewHint(g);
      } else if (this.solo()) {
         Controls.Row row = this.active;
         Ui.rect(g, row.x - 4, row.y - 4, row.w + 8, row.height() + 8, 8, -15462375);
         row.render(new Controls.Frame(g, this.font, mouseX, mouseY, dt, true));
      } else {
         Controls.Frame frame = new Controls.Frame(g, this.font, mouseX, mouseY, dt, this.active == null);
         Ui.rect(g, this.px - 1, this.py - 1, this.pw + 2, this.ph + 2, 9, 1342177280);
         Ui.rect(g, this.px, this.py, this.pw, this.ph, 8, -15462375);
         this.renderSidebar(g, frame);
         this.renderHeader(g, frame);
         this.renderContent(g, frame);
         this.renderFooter(g, frame);
         if (this.ringShows() && this.focus instanceof SkyLyricsScreen.Chrome button) {
            int[] r = this.chromeRect(button);
            Ui.outline(g, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, 6, -856328);
         }
      }
   }

   private boolean ringShows() {
      return Focus.ringShows(this.focusVisible, this.typing);
   }

   static int tabStep(int ph) {
      int room = ph - 36 - 56;
      int step = (room - 20) / 4;
      return step >= 20 ? Math.min(22, step) : Math.max(10, room / 5);
   }

   static int tabHeight(int ph) {
      return Math.min(20, tabStep(ph));
   }

   private void renderSidebar(GuiGraphicsExtractor g, Controls.Frame f) {
      Ui.rect(g, this.px, this.py, 96, this.ph, 8, -15791083);
      g.fill(this.px + 96 - 8, this.py, this.px + 96, this.py + this.ph, -15791083);
      g.fill(this.px + 96, this.py, this.px + 96 + 1, this.py + this.ph, -14015437);
      Ui.rect(g, this.px + 10, this.py + 11, 16, 16, 4, -5867265);
      g.centeredText(this.font, "♪", this.px + 18, this.py + 15, -1);
      g.text(this.font, Ui.visual("SkyLyrics"), this.px + 31, this.py + 10, -856328, false);
      g.text(this.font, Ui.visual(Tr.t("by Beli")), this.px + 31, this.py + 20, -7699805, false);
      int tabsY = this.py + 56;
      int step = tabStep(this.ph);
      int tabH = tabHeight(this.ph);
      this.renderSearch(g, f);
      int iy = this.indicatorAt(f.dt());
      if (this.tab != 5) {
         Ui.rect(g, this.px + 6, iy, 84, tabH, 5, 1084651775);
         Ui.rect(g, this.px + 6, iy + tabH / 4, 2, tabH - 2 * (tabH / 4), 1, -5867265);
      }

      for (int i = 0; i < 5; i++) {
         int ty = tabsY + i * step;
         boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), this.px + 6, ty, 84, tabH);
         if (hover && i != this.tab) {
            Ui.rect(g, this.px + 6, ty, 84, tabH, 5, 352321535);
         }

         int color = i == this.tab ? -1 : (hover ? -856328 : -6515539);
         g.text(this.font, Ui.visual(TAB_ICONS[i]), this.px + 14, ty + (tabH - 8) / 2, i == this.tab ? -5867265 : color, false);
         g.text(this.font, Ui.visual(tabName(i)), this.px + 28, ty + (tabH - 8) / 2, color, false);
      }

      g.fill(this.px + 10, this.py + this.ph - 36, this.px + 96 - 10, this.py + this.ph - 36 + 1, -14015437);
      this.masterToggle.render(f);
      if (this.ringShows() && this.focus == this.masterToggle) {
         this.masterToggle.renderFocus(f);
      }
   }

   private int indicatorAt(float dt) {
      int at = this.tab == 5 ? this.searchFrom : this.tab;
      float target = (float)(this.py + 56 + at * tabStep(this.ph));
      this.indicatorY = Float.isNaN(this.indicatorY) ? target : Ui.approach(this.indicatorY, target, dt, 16.0F);
      return Math.round(this.indicatorY);
   }

   private void renderSearch(GuiGraphicsExtractor g, Controls.Frame f) {
      int sx = this.px + 8;
      int sy = this.py + 35;
      int sw = 80;
      boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), sx, sy, sw, 15);
      Ui.rect(g, sx, sy, sw, 15, 4, !this.typing && !hover ? -13949642 : -13160635);
      if (this.typing) {
         Ui.outline(g, sx, sy, sw, 15, 4, -5867265);
      }

      g.text(this.font, "⌕", sx + 4, sy + 4, -7699805, false);
      int textW = sw - 16 - (this.query.isEmpty() ? 0 : 10);
      boolean placeholder = this.query.isEmpty() && !this.typing;
      String shown = placeholder ? Tr.t("Search") : this.query;
      if (this.font.width(shown) > textW) {
         shown = placeholder ? Ui.clip(this.font, shown, textW) : "…" + this.tail(shown, textW - this.font.width("…"));
      }

      boolean blinkOn = System.currentTimeMillis() % 1000L < 550L;

      for (SearchLine.Piece piece : SearchLine.pieces(shown, sx + 13, this.typing, blinkOn, this.font::width)) {
         g.text(this.font, piece.text(), piece.x(), sy + 4, placeholder ? -7699805 : -856328, false);
      }

      if (!this.query.isEmpty()) {
         boolean clearHover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), sx + sw - 12, sy, 12, 15);
         g.text(this.font, "×", sx + sw - 9, sy + 4, clearHover ? -856328 : -7699805, false);
      }
   }

   private String tail(String text, int maxW) {
      return TextCut.suffix(text, t -> this.font.width(t) <= maxW);
   }

   private List<Controls.Card> searchResults() {
      List<Controls.Card> found = new ArrayList<>();
      List<Controls.Card> waiting = new ArrayList<>();

      for (int i = 0; i < 5; i++) {
         for (Controls.Card card : this.tabs.get(i)) {
            List<Controls.Row> rows = new ArrayList<>();
            List<Controls.Row> hidden = new ArrayList<>();

            for (Controls.Row row : card.rows()) {
               String text = card.title() + " " + row.searchText() + " " + Tr.english(card.title()) + " " + row.englishSearchText();
               if (!(row instanceof Controls.Paragraph) && SettingsSearch.matches(text, this.query)) {
                  if (row.shown()) {
                     rows.add(row);
                  } else if (row.searchWhenHidden()) {
                     hidden.add(row);
                  }
               }
            }

            String title = tabName(i) + " · " + card.title();
            if (!rows.isEmpty()) {
               found.add(new Controls.Card(title, rows));
            }

            if (!hidden.isEmpty()) {
               waiting.add(new Controls.Card(title + " · " + Tr.t("not in use now"), hidden));
            }
         }
      }

      found.addAll(waiting);
      return found;
   }

   private void editSearch(String text) {
      this.query = TextCut.limit(text, 60);
      if (this.query.isBlank()) {
         if (this.tab == 5) {
            this.tab = this.searchFrom;
            this.tabAnim = 0.0F;
            this.layout();
            this.validateFocus();
         }
      } else if (this.tab != 5) {
         this.searchFrom = this.tab;
         this.tab = 5;
         this.tabAnim = 0.0F;
      }

      this.tabs.set(5, this.query.isBlank() ? List.of() : this.searchResults());
      int found = this.tabs.get(5).stream().mapToInt(c -> c.rows().size()).sum();
      this.searchSaid = this.query.isBlank()
         ? ""
         : Narration.resultCount(true, false, found, "", Tr.t("Nothing matches, try another word"), Tr.t("1 result"), Tr.t("%s results", found));
      this.scrollTarget[5] = 0.0F;
      this.scroll[5] = 0.0F;
   }

   public void search(String text) {
      this.typing = true;
      this.editSearch(text);
   }

   private void clearSearch() {
      this.query = "";
      this.searchSaid = "";
      this.typing = false;
      this.tabs.set(5, List.of());
      if (this.tab == 5) {
         this.tab = this.searchFrom;
         this.tabAnim = 0.0F;
      }
   }

   private void escapeSearch() {
      boolean typed = !this.query.isEmpty();
      this.clearSearch();
      this.layout();
      this.validateFocus();
      String where = this.focus instanceof Controls.Row row ? this.landing(row) : this.focusedNarration();
      this.announcement = Narration.searchCleared(typed, Tr.t("Search cleared"), where, this.tabSaid(this.tab, ""));
      this.afterKeyboardAction();
   }

   private void renderHeader(GuiGraphicsExtractor g, Controls.Frame f) {
      int bw = this.font.width(Tr.t("Preview")) + 16;
      int bx = this.px + this.pw - 12 - bw;
      int textRoom = Ui.headerRoom(this.viewX, bx);
      g.text(this.font, Ui.visual(Ui.clip(this.font, tabName(this.tab), textRoom)), this.viewX, this.py + 12, -856328, false);
      g.text(this.font, Ui.visual(Ui.clip(this.font, tabSubtitle(this.tab), textRoom)), this.viewX, this.py + 23, -6515539, false);
      this.previewX = bx;
      this.previewW = bw;
      this.pillW = 0;
      boolean hoverPreview = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), bx, this.py + 12, bw, 16);
      Controls.drawButton(f, bx, this.py + 12, bw, 16, Tr.t("Preview"), hoverPreview, false, true);
      int titleW = Math.max(this.font.width(tabName(this.tab)), this.font.width(tabSubtitle(this.tab)));
      int room = bx - 6 - (this.viewX + titleW + 10);
      if (room >= 60) {
         Track track = this.mod.tracker().track();
         String text = track == Track.NONE ? Tr.t("Nothing playing") : (track.artist().isEmpty() ? track.title() : track.title() + " · " + track.artist());
         this.pillW = Math.min(room, Math.min(150, this.font.width(text) + 22));
         this.pillX = bx - 6 - this.pillW;
         boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), this.pillX, this.py + 12, this.pillW, 16);
         Ui.rect(g, this.pillX, this.py + 12, this.pillW, 16, 8, hover ? -13160635 : -13949642);
         int dot = track == Track.NONE ? -7699805 : (this.mod.tracker().playing() ? 0xFF000000 | this.mod.art().color() : -6515539);
         Ui.rect(g, this.pillX + 7, this.py + 18, 4, 4, 2, dot);
         g.text(this.font, Ui.visual(Ui.clip(this.font, text, this.pillW - 22)), this.pillX + 15, this.py + 16, hover ? -1 : -856328, false);
      }
   }

   static List<String> tooltipLines(StringSplitter splitter, String text, int screenW) {
      int room = Math.max(1, Math.min(240, screenW - 16));
      return splitter.splitLines(text, room, Style.EMPTY).stream().map(FormattedText::getString).toList();
   }

   static int[] tooltipPos(int screenW, int screenH, int mx, int my, int w, int h) {
      int x = mx + 12;
      int y = my - 12;
      if (x + w + 8 > screenW) {
         x = mx - 12 - w;
      }

      x = Math.max(8, Math.min(x, screenW - 8 - w));
      if (y + h + 3 > screenH) {
         y = screenH - h - 3;
      }

      return new int[]{x, y};
   }

   private List<FormattedCharSequence> tooltip(List<String> texts) {
      List<FormattedCharSequence> lines = new ArrayList<>();

      for (String text : texts) {
         boolean rtl = Ui.paragraphRtl(text);
         tooltipLines(this.font.getSplitter(), text, this.width).forEach(line -> lines.add(Ui.visual(line, rtl)));
      }

      return lines;
   }

   private void renderContent(GuiGraphicsExtractor g, Controls.Frame f) {
      boolean hoverOk = f.hoverAllowed() && this.inView((double)f.mx(), (double)f.my());
      Controls.Frame inner = new Controls.Frame(g, this.font, f.mx(), f.my(), f.dt(), hoverOk);
      if (ClipBox.open(g, this.viewX - 4, this.viewY, this.px + this.pw - 4, this.viewY + this.viewH)) {
         for (Controls.Card card : this.tabs.get(this.tab)) {
            List<Controls.Row> rows = this.shownRows(card);
            if (!rows.isEmpty()) {
               Controls.Row first = rows.getFirst();
               Controls.Row last = rows.getLast();
               int top = first.y;
               int bottom = last.y + last.height();
               if (bottom >= this.viewY - 20 && top - 12 <= this.viewY + this.viewH) {
                  g.text(this.font, Ui.visual(Ui.clip(this.font, card.title().toUpperCase(Locale.ROOT), first.w - 4)), first.x + 2, top - 10, -7699805, false);
                  Ui.rect(g, first.x, top, first.w, bottom - top, 6, -14936283);

                  for (Controls.Row row : rows) {
                     if (row != first) {
                        g.fill(row.x + 10, row.y - 1, row.x + row.w - 10, row.y, -14015437);
                     }

                     if (!(row instanceof Controls.Paragraph) && (row.hovered(inner) || row == this.active)) {
                        Ui.rect(g, row.x + 2, row.y + 1, row.w - 4, row.height() - 2, 4, -14475986);
                     }

                     row.render(inner);
                     if (this.ringShows() && row == this.focus) {
                        row.renderFocus(inner);
                     }

                     List<String> cut = row.hovered(inner) ? row.cutTexts(this.font) : List.of();
                     if (!cut.isEmpty()) {
                        List<FormattedCharSequence> tip = this.tooltip(cut);
                        g.setTooltipForNextFrame(this.font, tip, TOOLTIP_PLACE, f.mx(), f.my(), false);
                     }
                  }
               }
            }
         }

         g.disableScissor();
      }

      if (this.tab == 5 && this.tabs.get(this.tab).stream().allMatch(c -> this.shownRows(c).isEmpty())) {
         String hint = this.query.isBlank() ? Tr.t("Type what you're looking for") : Tr.t("Nothing matches, try another word");
         g.centeredText(this.font, Ui.visual(hint), this.viewX + this.viewW / 2, this.viewY + 30, -7699805);
      }

      float max = this.maxScroll();
      if (max > 0.0F) {
         int trackX = this.px + this.pw - 7;
         int barH = Math.max(16, Math.round((float)this.viewH * ((float)this.viewH / ((float)this.viewH + max))));
         int barY = this.viewY + Math.round((float)(this.viewH - barH) * (this.scroll[this.tab] / max));
         boolean hover = this.draggingScrollbar || f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), trackX - 3, this.viewY, 8, this.viewH);
         Ui.rect(g, trackX, barY, 2, barH, 1, hover ? -6515539 : -12963002);
      }
   }

   static int[] footerButtons(int pw, int resetLabelW, int doneW) {
      int resetX = 108;
      int doneX = pw - 12 - doneW;
      return new int[]{resetX, Math.max(0, Math.min(resetLabelW + 16, doneX - 6 - resetX)), doneX};
   }

   private void renderFooter(GuiGraphicsExtractor g, Controls.Frame f) {
      int fy = this.py + this.ph - 32 + 8;
      g.fill(this.viewX, fy - 8, this.px + this.pw - 12, fy - 7, -14015437);
      boolean armed = System.nanoTime() < this.resetArmedUntil;
      String reset = armed ? Tr.t("Click again to reset") : Tr.t("Reset all");
      int dw = this.doneW();
      int dx = this.px + this.pw - 12 - dw;
      int rw = footerButtons(this.pw, this.font.width(reset), dw)[1];
      this.resetW = rw;
      boolean hoverReset = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), this.viewX, fy, rw, 16);
      Controls.drawButton(f, this.viewX, fy, rw, 16, reset, hoverReset, false, true);
      if (armed) {
         Ui.outline(g, this.viewX, fy, rw, 16, 4, -38037);
      }

      boolean hoverDone = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), dx, fy, dw, 16);
      Controls.drawButton(f, dx, fy, dw, 16, Tr.t("Done"), hoverDone, true, true);
      String hint = this.closeHint();
      int hintX = (this.viewX + rw + dx) / 2 - this.font.width(hint) / 2;
      if (hintX > this.viewX + rw + 6 && hintX + this.font.width(hint) < dx - 6) {
         g.text(this.font, Ui.visual(hint), hintX, fy + 4, -7699805, false);
      }
   }

   private String closeHint() {
      KeyMapping openKey = this.mod.openSettingsKey();
      return openKey != null && !ScreenKeys.onMouseButton(openKey, ClickRescue.left()) && !openKey.isUnbound()
         ? Tr.t("%s or Esc to close", keyName(openKey))
         : Tr.t("Esc to close");
   }

   static List<String> previewLines(StringSplitter splitter, String text, int screenW) {
      int room = Math.max(1, screenW - 16 - 24);
      return splitter.splitLines(text, room, Style.EMPTY).stream().map(FormattedText::getString).toList();
   }

   private String previewText() {
      return this.mod.tracker().track() == Track.NONE
         ? Tr.t("Nothing is playing. Turn on the demo song on the Music tab to try it.")
         : Tr.t("Previewing. Click or press any key to go back.");
   }

   private void renderPreviewHint(GuiGraphicsExtractor g) {
      String text = this.previewText();
      List<String> lines = previewLines(this.font.getSplitter(), text, this.width);
      boolean rtl = Ui.paragraphRtl(text);
      int textW = 0;

      for (String line : lines) {
         textW = Math.max(textW, this.font.width(line));
      }

      int w = textW + 24;
      int h = 8 + 10 * lines.size();
      int x = (this.width - w) / 2;
      int y = this.height - 26 - h;
      Ui.rect(g, x, y, w, h, 9, -535556071);
      Ui.rect(g, x + 8, y + 7, 4, 4, 2, -5867265);

      for (int i = 0; i < lines.size(); i++) {
         g.text(this.font, Ui.visual(lines.get(i), rtl), x + 17, y + 5 + 10 * i, -856328, false);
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
      this.announcement = null;
      this.picks.scrolledAway();
      if (!this.rescue.pressed(event.button())) {
         return true;
      } else if (secondClickOfOpening(System.nanoTime() - this.shownAtNs)) {
         return true;
      } else {
         double mx = event.x();
         double my = event.y();
         if (this.preview) {
            if (!LibraryKeys.tooSoonAfterOpen(System.nanoTime() - this.previewClickedAt)) {
               this.preview = false;
            }

            return true;
         } else {
            KeyMapping open = this.mod.openSettingsKey();
            if (ScreenKeys.closesOnMouse(open, event.button())) {
               this.mod.closedWithKey(open);
               this.onClose();
               return true;
            } else if (event.button() != ClickRescue.left()) {
               return super.mouseClicked(event, doubleClick);
            } else if (Ui.inside(mx, my, this.px + 8, this.py + 35, 80, 15)) {
               if (!this.query.isEmpty() && mx >= (double)(this.px + 96 - 20)) {
                  this.clearSearch();
               } else {
                  this.typing = true;
               }

               return true;
            } else {
               this.typing = false;
               this.focusVisible = false;
               int tabsY = this.py + 56;

               for (int i = 0; i < 5; i++) {
                  if (Ui.inside(mx, my, this.px + 6, tabsY + i * tabStep(this.ph), 84, tabHeight(this.ph))) {
                     this.selectTab(i);
                     this.announcement = this.tabSaid(i, "");
                     return true;
                  }
               }

               if (Ui.inside(mx, my, this.masterToggle.x, this.masterToggle.y, this.masterToggle.w, this.masterToggle.height())) {
                  this.masterToggle.click(mx, my);
                  this.focus = this.masterToggle;
                  this.dirty = true;
                  return true;
               } else if (Ui.inside(mx, my, this.previewX, this.py + 12, this.previewW, 16)) {
                  this.preview = true;
                  this.previewClickedAt = System.nanoTime();
                  this.focus = SkyLyricsScreen.Chrome.PREVIEW;
                  return true;
               } else if (this.pillW > 0 && Ui.inside(mx, my, this.pillX, this.py + 12, this.pillW, 16)) {
                  this.selectTab(2);
                  this.announcement = this.tabSaid(2, "");
                  return true;
               } else {
                  int fy = this.py + this.ph - 32 + 8;
                  boolean armed = System.nanoTime() < this.resetArmedUntil;
                  int rw = footerButtons(this.pw, this.font.width(armed ? Tr.t("Click again to reset") : Tr.t("Reset all")), this.doneW())[1];
                  if (Ui.inside(mx, my, this.viewX, fy, rw, 16)) {
                     this.focus = SkyLyricsScreen.Chrome.RESET;
                     this.pressReset();
                     return true;
                  } else if (Ui.inside(mx, my, this.px + this.pw - 12 - this.doneW(), fy, this.doneW(), 16)) {
                     this.onClose();
                     return true;
                  } else {
                     float max = this.maxScroll();
                     if (max > 0.0F && Ui.inside(mx, my, this.px + this.pw - 10, this.viewY, 8, this.viewH)) {
                        this.draggingScrollbar = true;
                        this.scrollbarGrab = my;
                        return true;
                     } else {
                        Controls.Row row = this.rowAt(mx, my);
                        if (row != null) {
                           this.focus = row;
                           this.tabFocus[this.tab] = row;
                        }

                        if (row != null && row.click(mx, my)) {
                           this.dirty = true;
                           if (row instanceof Controls.Slider s && s.dragging) {
                              this.active = row;
                              this.activeSince = System.nanoTime();
                           }

                           return true;
                        } else {
                           return Ui.inside(mx, my, this.px, this.py, this.pw, this.ph) || super.mouseClicked(event, doubleClick);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      try {
         return this.onDrag(event, dx, dy);
      } catch (LinkageError | RuntimeException var7) {
         return this.fault.failed("a drag", var7);
      }
   }

   private boolean onDrag(MouseButtonEvent event, double dx, double dy) {
      if (this.active != null) {
         this.active.drag(event.x(), event.y());
         this.dirty = true;
         return true;
      } else if (this.draggingScrollbar) {
         float max = this.maxScroll();
         int barH = Math.max(16, Math.round((float)this.viewH * ((float)this.viewH / ((float)this.viewH + max))));
         float perPixel = max / (float)Math.max(1, this.viewH - barH);
         this.scrollTarget[this.tab] = Mth.clamp(this.scrollTarget[this.tab] + (float)(event.y() - this.scrollbarGrab) * perPixel, 0.0F, max);
         this.scroll[this.tab] = this.scrollTarget[this.tab];
         this.scrollbarGrab = event.y();
         return true;
      } else {
         return super.mouseDragged(event, dx, dy);
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      try {
         return this.onRelease(event);
      } catch (LinkageError | RuntimeException var3) {
         return this.fault.failed("a mouse release", var3);
      }
   }

   private boolean onRelease(MouseButtonEvent event) {
      if (!ClickRescue.endsDrag(event.button(), ClickRescue.left())) {
         return super.mouseReleased(event);
      } else if (!this.rescue.released()) {
         return true;
      } else if (this.active != null) {
         this.active.release();
         this.active = null;
         return true;
      } else if (this.draggingScrollbar) {
         this.draggingScrollbar = false;
         return true;
      } else {
         return super.mouseReleased(event);
      }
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
      if (!this.preview && this.active == null) {
         this.picks.scrolledAway();
         if (Ui.inside(mx, my, this.px + 96, this.py, this.pw - 96, this.ph)) {
            this.scrollTarget[this.tab] = Mth.clamp(this.scrollTarget[this.tab] - (float)scrollY * 24.0F, 0.0F, this.maxScroll());
            return true;
         } else {
            return super.mouseScrolled(mx, my, scrollX, scrollY);
         }
      } else {
         return true;
      }
   }

   static boolean secondClickOfOpening(long sinceShownNs) {
      return LibraryKeys.tooSoonAfterOpen(sinceShownNs);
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
      this.heldKey.released(event.key());
      KeyMapping open = this.mod.openSettingsKey();
      if (open != null && open.matches(event)) {
         this.closeKeyHeld = false;
      }

      return false;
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
      this.announcement = null;
      this.picks.keyPicked();
      this.heldKey.shownAt(this.shownAtNs);
      if (this.heldKey.isRepeat(event.key())) {
         return true;
      } else if (this.preview) {
         this.preview = false;
         this.heldKey.hold(event.key());
         return true;
      } else if (this.typing) {
         String kept = ScreenKeys.copyOrCut(event, this.query, text -> this.minecraft.keyboardHandler.setClipboard(text));
         if (kept != null) {
            if (!kept.equals(this.query)) {
               this.editSearch(kept);
            }

            return true;
         } else {
            if (event.isEscape()) {
               this.escapeSearch();
               this.heldKey.hold(event.key());
            } else if (event.isConfirmation()) {
               this.typing = false;
               if (!this.tabs.get(5).isEmpty()) {
                  this.moveFocus(1, true);
               }

               this.heldKey.hold(event.key());
            } else if (ScreenKeys.tabStep(event) != 0) {
               this.typing = false;
               this.switchTab(ScreenKeys.tabStep(event));
            } else if (!event.isCycleFocus() && !event.isDown() && !event.isUp()) {
               if (event.key() == 259 && !this.query.isEmpty()) {
                  this.editSearch(event.hasControlDownWithQuirk() ? "" : this.query.substring(0, this.query.offsetByCodePoints(this.query.length(), -1)));
               } else if (event.isPaste()) {
                  this.editSearch(SettingsSearch.pasted(this.query, this.minecraft.keyboardHandler.getClipboard()));
               }
            } else {
               this.typing = false;
               this.moveFocus(ScreenKeys.focusDir(event.isCycleFocus(), event.hasShiftDown(), event.isUp()), true);
            }

            return true;
         }
      } else if (ScreenKeys.isCtrlF(ScreenKeys.shortcutLetter(event), event.hasControlDownWithQuirk(), event.hasShiftDown(), event.hasAltDown())) {
         this.typing = true;
         this.afterKeyboardAction();
         return true;
      } else if (this.tab == 5 && event.isEscape()) {
         this.escapeSearch();
         this.heldKey.hold(event.key());
         return true;
      } else {
         KeyMapping open = this.mod.openSettingsKey();
         if (open != null && open.matches(event)) {
            if (!this.closeKeyHeld) {
               this.mod.closedWithKey(open);
               this.onClose();
            }

            return true;
         } else if (ScreenKeys.tabStep(event) != 0) {
            this.switchTab(ScreenKeys.tabStep(event));
            return true;
         } else if (!event.isCycleFocus() && !event.isUp() && !event.isDown()) {
            if (this.active != null || event.key() != 266 && event.key() != 267) {
               if (this.active == null && event.key() == 268) {
                  this.picks.scrolledAway();
                  this.scrollTarget[this.tab] = 0.0F;
                  return true;
               } else if (this.active == null && event.key() == 269) {
                  this.picks.scrolledAway();
                  this.scrollTarget[this.tab] = this.maxScroll();
                  return true;
               } else {
                  if (this.active == null) {
                     if (this.focus instanceof SkyLyricsScreen.Chrome button && event.isSelection()) {
                        this.press(button);
                        this.heldKey.hold(event.key());
                        this.focusVisible = true;
                        this.afterKeyboardAction();
                        return true;
                     }

                     Focus.KeyTarget target = Focus.keyTarget(this.focus != null, this.mouseMovedYet);
                     if (target == Focus.KeyTarget.FIRST_ROW && (event.isLeft() || event.isRight() || event.isSelection())) {
                        this.moveFocus(1);
                        this.heldKey.hold(event.key());
                        return true;
                     }

                     Controls.Row row = this.focus instanceof Controls.Row focused
                        ? focused
                        : (target == Focus.KeyTarget.MOUSE_ROW ? this.rowUnderMouse() : null);
                     if (row != null && row.key(event)) {
                        if (row.presses(event)) {
                           this.heldKey.hold(event.key());
                        }

                        this.dirty = true;
                        if (row == this.focus) {
                           this.focusVisible = true;
                        } else {
                           this.announcement = Narration.hinted(this.rowNarration(row), row.hint());
                        }

                        this.afterKeyboardAction();
                        return true;
                     }
                  }

                  return super.keyPressed(event);
               }
            } else {
               this.picks.scrolledAway();
               this.scrollTarget[this.tab] = Focus.page(this.scrollTarget[this.tab], event.key() == 266 ? -1 : 1, this.viewH, this.maxScroll());
               return true;
            }
         } else {
            this.moveFocus(ScreenKeys.focusDir(event.isCycleFocus(), event.hasShiftDown(), event.isUp()));
            return true;
         }
      }
   }

   @Nullable
   private Controls.Row rowUnderMouse() {
      return this.rowAt(
         this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow()), this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow())
      );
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
      if (this.typing && event.isAllowedChatCharacter()) {
         if (this.query.length() < 60) {
            this.editSearch(this.query + event.codepointAsString());
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean coversTopBar() {
      return !this.preview && this.py < 30;
   }

   public void setPreview(boolean on) {
      this.preview = on;
   }

   public void selectTab(int index) {
      if (this.tab == 5) {
         this.clearSearch();
      }

      if (index != this.tab) {
         this.tab = index;
         this.tabAnim = 0.0F;
         if (this.focus instanceof Controls.Row row && row != this.masterToggle) {
            this.focus = null;
         }
      }
   }

   public void showSpotify() {
      this.selectTab(2);
      this.scrollToEnd = true;
   }

   private void leaveAfterError() {
      ScreenFault.leave(this, this.parent);
   }

   @Override
   public void added() {
      try {
         this.shownAtNs = System.nanoTime();
         this.fault.shown();
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("opening", var2);
      }
   }

   @Override
   public void onClose() {
      try {
         this.minecraft.gui.setScreen(this.parent);
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failed("closing", var2);
      }
   }

   @Override
   public void removed() {
      try {
         lastTab = this.tab == 5 ? this.searchFrom : this.tab;
         if (this.dirty) {
            this.cfg.save();
            this.dirty = false;
         }
      } catch (LinkageError | RuntimeException var2) {
         this.fault.failedClosing(var2);
      }
   }

   static int idleHintRoom(int rowW) {
      return rowW - 14 - 40 - 10;
   }

   static String cutIdleHint(Font font, String hint, int rowW) {
      return font.width(hint) > idleHintRoom(rowW) ? hint : "";
   }

   static String nowPlayingNarration(Track track, boolean playing, String idleHint) {
      return track == Track.NONE
         ? Narration.join(Tr.t("Now playing"), Tr.t("Nothing playing"), idleHint)
         : Narration.join(Tr.t("Now playing"), track.title(), track.artist(), playing ? Tr.t("Playing") : Tr.t("Paused"), Tr.t("button"));
   }

   private static enum Chrome {
      PREVIEW,
      RESET,
      DONE;
   }

   private final class NowPlayingRow extends Controls.Row {
      private static final int COVER = 40;

      NowPlayingRow() {
         Objects.requireNonNull(SkyLyricsScreen.this);
         super("", null);
      }

      @Override
      int height() {
         return 54;
      }

      @Override
      int controlWidth(Font font) {
         return 0;
      }

      @Override
      void renderControl(Controls.Frame f) {
      }

      private String idleHint() {
         return MediaTracker.idleHint(
            SkyLyricsScreen.this.mod.tracker().connected(), SkyLyricsClient.mac(), "spotify-web".equals(SkyLyricsScreen.this.cfg.preferredPlayer)
         );
      }

      @Override
      String cutValue(Font font) {
         return SkyLyricsScreen.this.mod.tracker().snapshot().track() == Track.NONE ? SkyLyricsScreen.cutIdleHint(font, this.idleHint(), this.w) : "";
      }

      private int buttonX(int i) {
         return this.x + this.w - 10 - (3 - i) * 20 + 2;
      }

      private int barX() {
         return this.x + 14 + 40;
      }

      private int barW() {
         return this.w - 14 - 40 - 10;
      }

      @Override
      void render(Controls.Frame f) {
         GuiGraphicsExtractor g = f.g();
         MediaTracker tracker = SkyLyricsScreen.this.mod.tracker();
         Snapshot reading = tracker.snapshot();
         Track track = reading.track();
         int cx = this.x + 7;
         int cy = this.y + 7;
         AlbumArt art = SkyLyricsScreen.this.mod.art();
         if (track != Track.NONE && art.hasTexture()) {
            g.blit(RenderPipelines.GUI_TEXTURED, AlbumArt.TEXTURE, cx, cy, 0.0F, 0.0F, 40, 40, 64, 64, 64, 64);
         } else {
            Ui.rect(g, cx, cy, 40, 40, 4, -13949642);
            g.centeredText(SkyLyricsScreen.this.font, "♪", cx + 20, cy + 20 - 4, -6515539);
         }

         int tx = this.barX();
         if (track == Track.NONE) {
            g.text(SkyLyricsScreen.this.font, Ui.visual(Tr.t("Nothing playing")), tx, this.y + 13, -856328, false);
            g.text(
               SkyLyricsScreen.this.font,
               Ui.visual(Ui.clip(SkyLyricsScreen.this.font, this.idleHint(), SkyLyricsScreen.idleHintRoom(this.w))),
               tx,
               this.y + 25,
               -6515539,
               false
            );
         } else {
            int textW = this.w - (tx - this.x) - 60 - 14;
            g.text(SkyLyricsScreen.this.font, Ui.visual(Ui.clip(SkyLyricsScreen.this.font, track.title(), textW)), tx, this.y + 8, -856328, false);
            String sub = track.artist().isEmpty() ? tracker.sourceName() : track.artist();
            g.text(SkyLyricsScreen.this.font, Ui.visual(Ui.clip(SkyLyricsScreen.this.font, sub, textW)), tx, this.y + 19, -6515539, false);
            String[] glyphs = new String[]{"◀◀", reading.playing() ? "❚❚" : "▶", "▶▶"};

            for (int i = 0; i < 3; i++) {
               int bx = this.buttonX(i);
               boolean hover = f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), bx, this.y + 7, 18, 18);
               if (hover || i == 1) {
                  Ui.rect(g, bx, this.y + 7, 18, 18, 9, i == 1 ? (hover ? Ui.lerp(0.25F, -5867265, -1) : -5867265) : -13160635);
               }

               int gw = SkyLyricsScreen.this.font.width(glyphs[i]);
               g.text(
                  SkyLyricsScreen.this.font,
                  Ui.visual(glyphs[i]),
                  bx + 9 - gw / 2 + (gw % 2 == 0 ? 0 : 1),
                  this.y + 12,
                  i != 1 && !hover ? -6515539 : -1,
                  false
               );
            }

            long length = track.lengthMs();
            long pos = Math.max(0L, tracker.positionMs(reading));
            float t = length > 0L ? Mth.clamp((float)pos / (float)length, 0.0F, 1.0F) : 0.0F;
            int bx = this.barX();
            int bw = this.barW();
            int barY = this.y + 34;
            boolean hoverBar = length > 0L && f.hoverAllowed() && Ui.inside((double)f.mx(), (double)f.my(), bx, barY - 3, bw, 9);
            Ui.rect(g, bx, barY, bw, hoverBar ? 4 : 3, 1, -12963002);
            Ui.rect(g, bx, barY, Math.round((float)bw * t), hoverBar ? 4 : 3, 1, 0xFF000000 | art.color());
            g.text(SkyLyricsScreen.this.font, Ui.visual(time(pos)), bx, barY + 7, -7699805, false);
            String total = length > 0L ? time(length) : "--:--";
            g.text(SkyLyricsScreen.this.font, Ui.visual(total), bx + bw - SkyLyricsScreen.this.font.width(total), barY + 7, -7699805, false);
         }
      }

      @Override
      boolean click(double mx, double my) {
         MediaTracker tracker = SkyLyricsScreen.this.mod.tracker();
         if (tracker.track() == Track.NONE) {
            return false;
         } else {
            for (int i = 0; i < 3; i++) {
               if (Ui.inside(mx, my, this.buttonX(i), this.y + 7, 18, 18)) {
                  switch (i) {
                     case 0:
                        tracker.previous();
                        break;
                     case 1:
                        tracker.playPause();
                        break;
                     default:
                        tracker.next();
                  }

                  return true;
               }
            }

            long length = tracker.track().lengthMs();
            if (length > 0L && Ui.inside(mx, my, this.barX(), this.y + 31, this.barW(), 9)) {
               double t = Mth.clamp((mx - (double)this.barX()) / (double)this.barW(), 0.0, 1.0);
               tracker.seek(Math.round(t * (double)length));
               return true;
            } else {
               return false;
            }
         }
      }

      @Override
      String narration() {
         MediaTracker tracker = SkyLyricsScreen.this.mod.tracker();
         return SkyLyricsScreen.nowPlayingNarration(tracker.track(), tracker.playing(), this.idleHint());
      }

      @Override
      boolean presses(KeyEvent event) {
         return super.presses(event) || event.isLeft() || event.isRight();
      }

      @Override
      boolean key(KeyEvent event) {
         if (event.isSelection()) {
            SkyLyricsScreen.this.mod.tracker().playPause();
            return true;
         } else if (SkyLyricsScreen.this.mod.tracker().track() != Track.NONE && (event.isLeft() || event.isRight())) {
            if (event.isLeft()) {
               SkyLyricsScreen.this.mod.tracker().previous();
            } else {
               SkyLyricsScreen.this.mod.tracker().next();
            }

            return true;
         } else {
            return false;
         }
      }

      private static String time(long ms) {
         long s = ms / 1000L;
         return s / 60L + ":" + String.format(Locale.ROOT, "%02d", s % 60L);
      }
   }

   private static record Ring(List<Object> stops, boolean[] available) {
   }
}
