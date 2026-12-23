package dev.beli.skylyrics.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.beli.skylyrics.media.SongNames080;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Leftovers;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.OnceGate;
import dev.beli.skylyrics.util.SafeFile;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyLyricsConfig {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   public boolean enabled = true;
   public SkyLyricsConfig.Placement placement = SkyLyricsConfig.Placement.SKY;
   public SkyLyricsConfig.Direction direction = SkyLyricsConfig.Direction.FOLLOW;
   public boolean lazyFollow = false;
   public boolean viewLock = false;
   public SkyLyricsConfig.Layout layout = SkyLyricsConfig.Layout.WORLD;
   public int worldWords = 7;
   public float worldFade = 1.2F;
   public float worldDistance = 1.0F;
   public float worldTilt = 1.0F;
   public float worldRise = 1.0F;
   public boolean worldFlow = false;
   public float worldCurve = 1.0F;
   public boolean worldHold = true;
   public boolean worldNudge = true;
   public SkyLyricsConfig.WorldArrival worldArrival = SkyLyricsConfig.WorldArrival.POP;
   public SkyLyricsConfig.WorldLeave worldLeave = SkyLyricsConfig.WorldLeave.SHRINK;
   public boolean worldSoft = false;
   public boolean worldBig = true;
   public boolean worldClearMiddle = true;
   public boolean worldAvoidPlayers = true;
   public boolean worldKnock = true;
   public boolean worldTint = true;
   public boolean worldGlide = true;
   public boolean worldDeath = true;
   public boolean worldTitle = true;
   public boolean showPrevious = true;
   public boolean showNext = true;
   public boolean karaoke = true;
   public boolean growWord = false;
   public boolean uppercase = false;
   public SkyLyricsConfig.Animation animation = SkyLyricsConfig.Animation.WORDS;
   public int syncOffsetMs = 0;
   public Map<String, Integer> songOffsets = new LinkedHashMap<>();
   public boolean showPlainLyrics = true;
   public boolean showRomaji = false;
   public SkyLyricsConfig.ColorMode colorMode = SkyLyricsConfig.ColorMode.FIXED;
   public int color = 13095156;
   public boolean smoothFont = true;
   public boolean scriptFont = false;
   public boolean boldFont = true;
   public boolean roundFont = false;
   public boolean depth = true;
   public float glow = 0.0F;
   public boolean glowPick = false;
   public int glowColor = 16748504;
   public boolean twoTone = false;
   public int toneColor = 16740039;
   public boolean pulse = true;
   public boolean shadow = true;
   public float opacity = 1.0F;
   public SkyLyricsConfig.Effects effects = SkyLyricsConfig.Effects.AUTO;
   public SkyLyricsConfig.SkyEffect sky = SkyLyricsConfig.SkyEffect.AURORA;
   public float skyStrength = 0.7F;
   public boolean constellations = true;
   public SkyLyricsConfig.SkyColors skyColors = SkyLyricsConfig.SkyColors.CLASSIC;
   public SkyLyricsConfig.SkySpeed skySpeed = SkyLyricsConfig.SkySpeed.NORMAL;
   public boolean shootingStars = false;
   public boolean twinkle = false;
   public boolean skyPulse = false;
   public SkyLyricsConfig.Hat hat = SkyLyricsConfig.Hat.NONE;
   public boolean hatPulse = true;
   public SkyLyricsConfig.Crosshair crosshair = SkyLyricsConfig.Crosshair.NORMAL;
   public boolean crosshairPulse = false;
   public float size = 1.0F;
   public float height = 22.0F;
   public float distance = 64.0F;
   public boolean seeThroughBlocks = true;
   public SkyLyricsConfig.Layer layer = SkyLyricsConfig.Layer.AUTO;
   public boolean hideInMenus = false;
   public boolean titleScreenLyrics = true;
   public boolean hideWhenPaused = false;
   public boolean hideWithF1 = true;
   public boolean hideInNether = false;
   public boolean hideInEnd = false;
   public boolean hideUnderwater = false;
   public boolean hideInCaves = false;
   public boolean showUnderground = true;
   public boolean hideInMultiplayer = false;
   public boolean nowPlayingHud = true;
   public boolean hudOnlyOnChange = true;
   public boolean barLyrics = true;
   public boolean barClock = true;
   public boolean barStats = true;
   public boolean barPing = true;
   public SkyLyricsConfig.BarShow barShow = SkyLyricsConfig.BarShow.ALWAYS;
   public SkyLyricsConfig.BarPosition barPosition = SkyLyricsConfig.BarPosition.TOP;
   public float barSize = 1.0F;
   public float barBackground = 1.0F;
   public SkyLyricsConfig.BarAccent barAccent = SkyLyricsConfig.BarAccent.FIXED;
   public int barAccentColor = 9596126;
   public boolean barArt = true;
   public boolean barSpin = false;
   public boolean barEqualiser = true;
   public boolean barProgress = false;
   public boolean recordCard = false;
   public SkyLyricsConfig.CardCorner cardCorner = SkyLyricsConfig.CardCorner.BOTTOM_RIGHT;
   public boolean cardLyrics = true;
   public int cardLines = 1;
   public String preferredPlayer = "";
   public String spotifyClientId = "";
   public boolean demoMode = false;
   public boolean introSeen = false;
   public boolean keysMigrated = false;
   public SkyLyricsConfig.LibraryView libraryView = SkyLyricsConfig.LibraryView.GRID;
   public boolean recentSongs = true;
   public List<String> recentSearches = new ArrayList<>();
   public SkyLyricsConfig.Updates updates = SkyLyricsConfig.Updates.OFF;
   private static SkyLyricsConfig instance;
   transient boolean saveBlocked;
   transient boolean blockedLogged;
   private static final OnceGate SAVE_LOG = new OnceGate();
   transient SafeFile.Reader reader;
   private static final List<String> FORMER_FORK_KEYS = List.of("configVersion", "maxWordsPerGroup", "youtubeMusicLyrics", "estimateUnsyncedLyrics", "aiModel");
   public static final int MAX_RECENT_SEARCHES = 6;
   private static final int MAX_SEARCH_CHARS = 100;
   private static final int MAX_SONG_OFFSET = 5000;
   private static final int MAX_SONGS = 500;
   private static volatile SkyLyricsConfig.Keyed keyed;
   final transient SkyLyricsConfig.Queue queue = new SkyLyricsConfig.Queue();
   static Consumer<Runnable> writerExec = new Consumer<Runnable>() {
      private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
         Thread t = new Thread(r, "SkyLyrics settings writer");
         t.setDaemon(true);
         return t;
      });

      public void accept(Runnable task) {
         this.pool.execute(task);
      }
   };
   transient volatile long closeWaitMs = -1L;
   transient volatile String baseText;
   transient volatile JsonObject baseTree;
   transient volatile long baseGen;
   static final int MAX_NESTING = 200;
   static Consumer<Runnable> mainThread = task -> Minecraft.getInstance().execute(task);
   static final long[] REREAD_DELAYS_MS = new long[]{2000L, 10000L, 60000L};
   static Predicate<Path> readable = Files::isReadable;
   private static final Set<String> KEPT_ON_RESET = Set.of("introSeen", "keysMigrated", "updates", "spotifyClientId", "songOffsets", "recentSearches");

   public static SkyLyricsConfig get() {
      if (instance == null) {
         instance = load();
      }

      return instance;
   }

   public SkyLyricsConfig.Updates updatesAtStart() {
      return this.saveBlocked ? SkyLyricsConfig.Updates.OFF : this.updates;
   }

   private static SkyLyricsConfig load() {
      Path file = file();
      SkyLyricsConfig cfg = load(file, SafeFile::readText);
      if (cfg.saveBlocked) {
         rereadSoon(cfg, file, REREAD_DELAYS_MS);
      }

      return cfg;
   }

   static SkyLyricsConfig load(Path file, SafeFile.Reader reader) {
      return load(file, reader, 3, 150L);
   }

   static SkyLyricsConfig load(Path file, SafeFile.Reader reader, int tries, long pauseMs) {
      Leftovers.cleanTempsOf(file, System.currentTimeMillis());
      if (!Files.isRegularFile(file)) {
         return new SkyLyricsConfig();
      } else if (SafeFile.tooBig(file, 10000000L)) {
         keepCopy(file);
         LOG.warn("Settings file is far too big to be ours, kept a copy as skylyrics.json.bad and using defaults");
         return damagedStart();
      } else {
         String text;
         try {
            text = SafeFile.readText(file, reader, tries, pauseMs);
         } catch (NoSuchFileException var9) {
            return new SkyLyricsConfig();
         } catch (CharacterCodingException var10) {
            keepCopy(file);
            LOG.warn("Settings file isn't valid text, kept a copy as skylyrics.json.bad and using defaults: {}", LogText.of(var10));
            return damagedStart();
         } catch (IOException var11) {
            LOG.warn(
               "Couldn't read {}; your settings won't be saved this session. Check the file's permissions or whether another program has it open: {}",
               LogText.of(file),
               LogText.of(var11)
            );
            SkyLyricsConfig blocked = new SkyLyricsConfig();
            blocked.saveBlocked = true;
            blocked.reader = reader;
            blocked.introSeen = true;
            blocked.keysMigrated = true;
            return blocked;
         }

         if (text.strip().isEmpty() || text.equals("\ufeff")) {
            return new SkyLyricsConfig();
         } else if (!formerForkSettings(text)) {
            try {
               SkyLyricsConfig.Parsed parsed = parse(text);
               if (parsed.damaged()) {
                  keepCopy(file);
                  LOG.warn("Settings file had problems, kept a copy as skylyrics.json.bad. {}", parsed.describe());
               }

               parsed.config().remember(text);
               return parsed.config();
            } catch (RuntimeException var8) {
               LOG.warn("Couldn't read the settings file, using defaults: {}", LogText.of(var8));
               keepCopy(file);
               return damagedStart();
            }
         } else if (setAside(file)) {
            return new SkyLyricsConfig();
         } else {
            SkyLyricsConfig blocked = new SkyLyricsConfig();
            blocked.saveBlocked = true;
            blocked.reader = reader;
            return blocked;
         }
      }
   }

   static boolean formerForkSettings(String text) {
      try {
         if (JsonParser.parseString(text) instanceof JsonObject object) {
            for (String key : FORMER_FORK_KEYS) {
               if (object.has(key)) {
                  return true;
               }
            }
         }
      } catch (RuntimeException var4) {
      }

      return false;
   }

   static boolean setAside(Path file) {
      Path target = file.resolveSibling(file.getFileName() + ".old");

      try {
         for (int n = 1; Files.exists(target); n++) {
            target = file.resolveSibling(file.getFileName() + ".old." + n);
         }

         Files.move(file, target);
         LOG.warn(
            "The settings file is from the old SkyLyrics fork, whose settings this mod doesn't share. Kept it as {} and started on this mod's defaults.",
            target.getFileName()
         );
         return true;
      } catch (RuntimeException | IOException var3) {
         LOG.warn("Couldn't set the old SkyLyrics settings file aside: {}", LogText.of(var3));
         return false;
      }
   }

   private static SkyLyricsConfig damagedStart() {
      SkyLyricsConfig cfg = new SkyLyricsConfig();
      cfg.updates = SkyLyricsConfig.Updates.NOTIFY;
      return cfg;
   }

   static void keepCopy(Path file) {
      try {
         SafeFile.keepBad(file);
      } catch (RuntimeException | IOException var2) {
         LOG.warn("Couldn't keep a copy of the damaged settings file: {}", LogText.of(var2));
      }
   }

   private static boolean wholeNumberFits(Class<?> type, JsonElement value) {
      if (type != boolean.class && type != Boolean.class) {
         boolean isInt = type == int.class || type == Integer.class;
         boolean isLong = type == long.class || type == Long.class;
         if ((isInt || isLong) && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            try {
               BigDecimal number = new BigDecimal(value.getAsString());
               if (isInt) {
                  number.intValueExact();
               } else {
                  number.longValueExact();
               }

               return true;
            } catch (NumberFormatException | ArithmeticException var5) {
               return false;
            }
         } else {
            return true;
         }
      } else {
         return value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
      }
   }

   static JsonObject readObject(String text) {
      for (String tried = text; tried != null; tried = tried == text ? withoutTrailingCommas(text) : null) {
         try {
            JsonElement var3 = JsonParser.parseString(tried);
            if (var3 instanceof JsonObject) {
               return (JsonObject)var3;
            }

            return null;
         } catch (RuntimeException var4) {
         }
      }

      return null;
   }

   static String withoutTrailingCommas(String text) {
      StringBuilder out = new StringBuilder(text.length());
      boolean dropped = false;
      int n = text.length();

      for (int i = 0; i < n; i++) {
         char c = text.charAt(i);
         if (c != '"' && c != '\'') {
            if (c == ',' && afterBlanks(text, i + 1) < n && text.charAt(afterBlanks(text, i + 1)) == '}') {
               dropped = true;
            } else {
               int skip = afterComment(text, i);
               out.append(text, i, skip > i ? skip : i + 1);
               i = Math.max(i, skip - 1);
            }
         } else {
            int end = i + 1;

            while (end < n && text.charAt(end) != c) {
               end += text.charAt(end) == '\\' ? 2 : 1;
            }

            end = Math.min(end, n - 1);
            out.append(text, i, end + 1);
            i = end;
         }
      }

      return dropped ? out.toString() : null;
   }

   private static int afterBlanks(String text, int at) {
      while (at < text.length()) {
         int skip = afterComment(text, at);
         if (skip > at) {
            at = skip;
         } else {
            if (Character.isWhitespace(text.charAt(at))) {
               at++;
               continue;
            }
            break;
         }
      }

      return at;
   }

   private static int afterComment(String text, int at) {
      boolean slash = text.startsWith("//", at);
      if (slash || text.startsWith("#", at)) {
         int end = text.indexOf(10, at);
         return end < 0 ? text.length() : end;
      } else if (text.startsWith("/*", at)) {
         int end = text.indexOf("*/", at + 2);
         return end < 0 ? text.length() : end + 2;
      } else {
         return at;
      }
   }

   static SkyLyricsConfig.Parsed parse(String text) {
      SkyLyricsConfig config = new SkyLyricsConfig();
      List<String> bad = new ArrayList<>();
      JsonObject json = readObject(text);
      if (json == null) {
         config.updates = SkyLyricsConfig.Updates.NOTIFY;
         return new SkyLyricsConfig.Parsed(config, bad, true);
      } else {
         for (Field field : SkyLyricsConfig.class.getDeclaredFields()) {
            int mods = field.getModifiers();
            if (!Modifier.isStatic(mods) && !Modifier.isTransient(mods) && !field.isSynthetic()) {
               JsonElement value = json.get(field.getName());
               if (value != null && !value.isJsonNull()) {
                  try {
                     if (!wholeNumberFits(field.getType(), value)) {
                        throw new NumberFormatException(field.getName());
                     }

                     Object read;
                     if (field.getName().equals("songOffsets") && value.isJsonObject()) {
                        Map<String, Integer> offsets = new LinkedHashMap<>();
                        boolean skipped = false;

                        for (Entry<String, JsonElement> e : value.getAsJsonObject().entrySet()) {
                           try {
                              if (!wholeNumberFits(int.class, e.getValue())) {
                                 throw new NumberFormatException(e.getKey());
                              }

                              Integer ms = (Integer)GSON.fromJson(e.getValue(), Integer.class);
                              if (ms == null) {
                                 throw new NumberFormatException("null");
                              }

                              offsets.put(e.getKey(), ms);
                           } catch (Exception var16) {
                              skipped = true;
                           }
                        }

                        if (skipped) {
                           bad.add(field.getName());
                        }

                        read = offsets;
                     } else {
                        read = GSON.fromJson(value, field.getGenericType());
                     }

                     if (read != null) {
                        field.setAccessible(true);
                        field.set(config, read);
                     } else if (field.getName().equals("updates")) {
                        config.updates = SkyLyricsConfig.Updates.NOTIFY;
                     }
                  } catch (Exception var17) {
                     bad.add(field.getName());
                     if (field.getName().equals("updates")) {
                        config.updates = SkyLyricsConfig.Updates.NOTIFY;
                     }
                  }
               }
            }
         }

         if (!json.has("barPing")) {
            config.barPing = config.barStats;
         }

         if (!json.has("introSeen")) {
            config.introSeen = true;
         }

         if (!json.has("worldFade")) {
            config.worldFade = fadeFrom(json, config.worldFade);
         }

         config.fix();
         return new SkyLyricsConfig.Parsed(config, bad, false);
      }
   }

   static float fadeFrom(JsonObject json, float fallback) {
      if (json.get("worldLinger") instanceof JsonPrimitive old && old.isNumber()) {
         float seconds = old.getAsFloat();
         return Math.abs(seconds - 2.2F) < 0.01F ? fallback : seconds;
      }

      return fallback;
   }

   private void fix() {
      SkyLyricsConfig d = new SkyLyricsConfig();
      if (this.placement == null) {
         this.placement = d.placement;
      }

      if (this.direction == null) {
         this.direction = d.direction;
      }

      if (this.colorMode == null) {
         this.colorMode = d.colorMode;
      }

      if (this.animation == null) {
         this.animation = d.animation;
      }

      if (this.layer == null) {
         this.layer = d.layer;
      }

      if (this.sky == null) {
         this.sky = d.sky;
      }

      if (this.layout == null) {
         this.layout = d.layout;
      }

      if (this.barPosition == null) {
         this.barPosition = d.barPosition;
      }

      if (this.cardCorner == null) {
         this.cardCorner = d.cardCorner;
      }

      if (this.barAccent == null) {
         this.barAccent = d.barAccent;
      }

      if (this.barShow == null) {
         this.barShow = d.barShow;
      }

      if (this.skyColors == null) {
         this.skyColors = d.skyColors;
      }

      if (this.skySpeed == null) {
         this.skySpeed = d.skySpeed;
      }

      if (this.effects == null) {
         this.effects = d.effects;
      }

      if (this.updates == null) {
         this.updates = d.updates;
      }

      if (this.hat == null) {
         this.hat = d.hat;
      }

      if (this.worldArrival == null) {
         this.worldArrival = d.worldArrival;
      }

      if (this.worldLeave == null) {
         this.worldLeave = d.worldLeave;
      }

      if (this.crosshair == null) {
         this.crosshair = d.crosshair;
      }

      if (this.libraryView == null) {
         this.libraryView = d.libraryView;
      }

      this.recentSearches = cleanSearches(this.recentSearches);
      this.preferredPlayer = this.preferredPlayer == null ? "" : this.preferredPlayer.strip().toLowerCase(Locale.ROOT);
      this.spotifyClientId = this.spotifyClientId == null ? "" : this.spotifyClientId.strip();
      this.glow = clamp(this.glow, 0.0F, 1.0F, d.glow);
      this.opacity = clamp(this.opacity, 0.2F, 1.0F, d.opacity);
      this.skyStrength = clamp(this.skyStrength, 0.1F, 1.0F, d.skyStrength);
      this.size = clamp(this.size, 0.3F, 3.0F, d.size);
      this.worldWords = Math.max(1, Math.min(10, this.worldWords));
      this.worldFade = clamp(this.worldFade, 0.8F, 6.0F, d.worldFade);
      this.worldDistance = clamp(this.worldDistance, 0.5F, 2.0F, d.worldDistance);
      this.worldTilt = clamp(this.worldTilt, 0.0F, 2.0F, d.worldTilt);
      this.worldRise = clamp(this.worldRise, 0.0F, 2.0F, d.worldRise);
      this.worldCurve = clamp(this.worldCurve, 0.0F, 2.0F, d.worldCurve);
      this.cardLines = this.cardLines >= 3 ? 3 : 1;
      this.barSize = clamp(this.barSize, 0.75F, 1.5F, d.barSize);
      this.barBackground = clamp(this.barBackground, 0.0F, 1.0F, d.barBackground);
      this.height = clamp(this.height, -10.0F, 80.0F, d.height);
      this.distance = clamp(this.distance, 8.0F, 160.0F, d.distance);
      this.syncOffsetMs = Math.max(-5000, Math.min(5000, this.syncOffsetMs));
      if (this.songOffsets == null) {
         this.songOffsets = new LinkedHashMap<>();
      }

      this.songOffsets.values().removeIf(v -> v == null || v == 0);
      this.songOffsets = rekeyed(this.songOffsets);
      this.songOffsets.replaceAll((k, v) -> Math.max(-5000, Math.min(5000, v)));
      Iterator<String> oldest = this.songOffsets.keySet().iterator();

      for (int extra = this.songOffsets.size() - 500; extra > 0 && oldest.hasNext(); extra--) {
         oldest.next();
         oldest.remove();
      }

      this.color &= 16777215;
      this.barAccentColor &= 16777215;
      this.glowColor &= 16777215;
      this.toneColor &= 16777215;
   }

   private static Map<String, Integer> rekeyed(Map<String, Integer> old) {
      Map<String, Integer> out = new LinkedHashMap<>();

      for (Entry<String, Integer> e : old.entrySet()) {
         String key = cleanKey(e.getKey());
         if (!key.isEmpty()) {
            out.remove(key);
            out.put(key, e.getValue());
         }
      }

      return out;
   }

   private static String cleanKey(String saved) {
      return cutLikeToday(Track.clean(saved).toLowerCase(Locale.ROOT).strip());
   }

   static String cutLikeToday(String key) {
      int max = 500;
      if (key.length() <= max) {
         return key;
      } else {
         String named = key.replace("i̇", "İ");
         if (named.length() <= max) {
            return key;
         } else {
            boolean noArtist = named.startsWith("- ");
            int first = noArtist ? -1 : named.indexOf(" - ");
            if (!noArtist && first < 0) {
               return key;
            } else {
               int at = first;

               while (true) {
                  int artist = Math.max(0, at);
                  int title = named.length() - (at < 0 ? 2 : at + 3);
                  if (artist <= max && title <= max) {
                     return key;
                  }

                  int next = named.indexOf(" - ", at + 1);
                  if (next < 0) {
                     return (noArtist
                           ? "- " + Track.cap(named.substring(2), max)
                           : Track.cap(named.substring(0, first), max) + " - " + Track.cap(named.substring(first + 3), max))
                        .toLowerCase(Locale.ROOT);
                  }

                  at = next;
               }
            }
         }
      }
   }

   private static List<String> removeSpellings(JsonObject map, String key, boolean timings) {
      List<String> found = new ArrayList<>();

      for (String saved : map.keySet()) {
         if (timings ? cleanKey(saved).equals(key) : saved.equals(key)) {
            found.add(saved);
         }
      }

      found.forEach(map::remove);
      return found;
   }

   static List<String> cleanSearches(List<String> raw) {
      List<String> out = new ArrayList<>();
      if (raw == null) {
         return out;
      } else {
         for (String s : raw) {
            if (s != null) {
               s = s.strip();
               if (s.length() > 100) {
                  int end = Character.isHighSurrogate(s.charAt(99)) ? 99 : 100;
                  s = s.substring(0, end).strip();
               }

               if (!s.isEmpty()) {
                  boolean seen = false;

                  for (String o : out) {
                     if (o.equalsIgnoreCase(s)) {
                        seen = true;
                        break;
                     }
                  }

                  if (!seen) {
                     out.add(s);
                     if (out.size() >= 6) {
                        break;
                     }
                  }
               }
            }
         }

         return out;
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("skylyrics.json");
   }

   public static String songKey(Track track) {
      return keyed(track).key;
   }

   private static SkyLyricsConfig.Keyed keyed(Track track) {
      SkyLyricsConfig.Keyed k = keyed;
      if (k != null && k.track == track) {
         return k;
      } else {
         String key = makeKey(track);
         Track named080 = SongNames080.named080(track);
         String key080 = named080 == null ? null : makeKey(named080);
         k = new SkyLyricsConfig.Keyed(track, key, key.equals(key080) ? null : key080);
         keyed = k;
         return k;
      }
   }

   private String savedKey(Track track) {
      SkyLyricsConfig.Keyed k = keyed(track);
      return k.key080 != null && !this.songOffsets.containsKey(k.key) && this.songOffsets.containsKey(k.key080) ? k.key080 : k.key;
   }

   static String makeKey(Track track) {
      return (track.artist() + " - " + track.title()).toLowerCase(Locale.ROOT).strip();
   }

   public int songOffset(Track track) {
      return track == Track.NONE ? 0 : this.songOffsets.getOrDefault(this.savedKey(track), 0);
   }

   public long offsetFor(Track track) {
      return (long)(this.syncOffsetMs + this.songOffset(track));
   }

   public void setSongOffset(Track track, int ms) {
      if (track != Track.NONE) {
         String key = this.savedKey(track);
         SkyLyricsConfig.Keyed k = keyed(track);
         this.songOffsets.remove(k.key);
         if (k.key080 != null) {
            this.songOffsets.remove(k.key080);
         }

         ms = Math.max(-5000, Math.min(5000, ms));
         if (ms != 0) {
            this.songOffsets.put(key, ms);
         }

         Iterator<String> oldest = this.songOffsets.keySet().iterator();

         while (this.songOffsets.size() > 500 && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
         }
      }
   }

   private static float clamp(float v, float min, float max, float fallback) {
      return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
   }

   public void save() {
      this.saveLater(file());
   }

   void saveLater(Path file) {
      SkyLyricsConfig.Pending now = new SkyLyricsConfig.Pending(file, GSON.toJsonTree(this).getAsJsonObject(), this.baseTree, this.baseGen);
      boolean start;
      synchronized (this.queue) {
         this.queue.pending = now;
         start = !this.queue.draining;
         this.queue.draining = true;
      }

      if (start) {
         this.startWriter();
      }

      long wait = this.closeWaitMs;
      if (wait >= 0L) {
         this.flush(wait);
      }
   }

   private void startWriter() {
      try {
         writerExec.accept(this::drain);
      } catch (RuntimeException var5) {
         synchronized (this.queue) {
            this.queue.draining = false;
            this.queue.notifyAll();
         }

         LOG.warn("Couldn't start the settings writer: {}", var5.toString());
      }
   }

   private void drain() {
      boolean clean = false;
      SkyLyricsConfig.Pending next = null;

      try {
         while (true) {
            synchronized (this.queue) {
               next = this.queue.pending;
               this.queue.pending = null;
               if (next == null) {
                  this.queue.draining = false;
                  this.queue.notifyAll();
                  clean = true;
                  return;
               }
            }

            boolean written = false;

            try {
               written = this.write(next.file(), next.snapshot(), next.base(), next.baseGen(), task -> mainThread.accept(task));
            } catch (RuntimeException var24) {
               saveFailed(var24);
            }

            synchronized (this.queue) {
               this.queue.failed = written ? null : next;
            }
         }
      } catch (Throwable var27) {
         LOG.warn("The settings writer stopped: {}", var27.toString());
         synchronized (this.queue) {
            this.queue.failed = next;
         }

         throw var27;
      } finally {
         if (!clean) {
            boolean restart;
            synchronized (this.queue) {
               restart = this.queue.pending != null;
               if (!restart) {
                  this.queue.draining = false;
                  this.queue.notifyAll();
               }
            }

            if (restart) {
               this.startWriter();
            }
         }
      }
   }

   public boolean close(long timeoutMs) {
      this.closeWaitMs = Math.max(0L, timeoutMs);
      return this.flush(timeoutMs);
   }

   public boolean flush(long timeoutMs) {
      long end = System.nanoTime() + timeoutMs * 1000000L;
      synchronized (this.queue) {
         while (this.queue.pending != null || this.queue.draining) {
            long left = (end - System.nanoTime()) / 1000000L;
            if (left <= 0L) {
               return false;
            }

            try {
               this.queue.wait(left);
            } catch (InterruptedException var10) {
               Thread.currentThread().interrupt();
               return false;
            }
         }
      }

      return this.retryFailed();
   }

   private boolean retryFailed() {
      SkyLyricsConfig.Pending again;
      synchronized (this.queue) {
         again = this.queue.failed;
         this.queue.failed = null;
      }

      if (again == null) {
         return true;
      } else {
         try {
            return this.write(again.file(), again.snapshot(), again.base(), again.baseGen(), Runnable::run);
         } catch (RuntimeException var4) {
            saveFailed(var4);
            return false;
         }
      }
   }

   private static void saveFailed(Exception e) {
      if (SAVE_LOG.shouldLog()) {
         LOG.warn("Couldn't save settings (not logged again until a save works): {}", LogText.of(e));
      }
   }

   void save(Path file) {
      this.write(file, GSON.toJsonTree(this).getAsJsonObject(), this.baseTree, this.baseGen, Runnable::run);
   }

   private boolean write(Path file, JsonObject mine, JsonObject base, long baseGen, Consumer<Runnable> applier) {
      synchronized (this) {
         if (this.saveBlocked && !this.reread(file, mine, applier)) {
            return true;
         } else {
            Path tmp = null;

            boolean out;
            try {
               Files.createDirectories(file.getParent());
               JsonObject from = this.queue.lastSnapshot != null && this.queue.lastGen > baseGen ? this.queue.lastSnapshot : base;
               JsonObject outx = this.mergeWithDisk(file, mine, from);
               String text = GSON.toJson(outx == null ? mine : outx);
               Path target = SafeFile.writeTarget(file);
               tmp = Files.createTempFile(target.getParent(), file.getFileName() + ".", ".tmp");
               SafeFile.writeDurably(tmp, text);
               SafeFile.replace(tmp, target);
               tmp = null;
               SkyLyricsConfig.Parsed parsed = parse(text);
               JsonObject tree = GSON.toJsonTree(parsed.config()).getAsJsonObject();
               boolean merged = outx != null;
               long gen = this.queue.gens.incrementAndGet();
               this.queue.lastSnapshot = mine;
               this.queue.lastGen = gen;
               applier.accept(() -> {
                  if (merged) {
                     this.copyFrom(parsed.config(), mine);
                  }

                  this.setBase(text, tree, gen);
               });
               SAVE_LOG.reset();
               return true;
            } catch (IOException var30) {
               saveFailed(var30);
               out = false;
            } finally {
               if (tmp != null) {
                  try {
                     Files.deleteIfExists(tmp);
                  } catch (RuntimeException | IOException var29) {
                  }
               }
            }

            return out;
         }
      }
   }

   private void setBase(String text, JsonObject tree, long gen) {
      if (gen > this.baseGen) {
         this.baseText = text;
         this.baseTree = tree;
         this.baseGen = gen;
      }
   }

   private void remember(String text) {
      this.setBase(text, GSON.toJsonTree(parse(text).config()).getAsJsonObject(), this.queue.gens.incrementAndGet());
   }

   private JsonObject mergeWithDisk(Path file, JsonObject mine, JsonObject baseOrNull) {
      String disk;
      try {
         disk = SafeFile.readText(file, this.reader != null ? this.reader : SafeFile::readText, 1, 0L);
      } catch (RuntimeException | IOException var21) {
         return null;
      }

      JsonObject theirs = readObject(disk);
      if (theirs == null) {
         return null;
      } else {
         for (String name : new ArrayList(theirs.keySet())) {
            if (nestedDeeperThan(theirs.get(name), 200)) {
               if (mine.has(name)) {
                  theirs.add(name, mine.get(name));
               } else {
                  theirs.remove(name);
               }
            }
         }

         JsonObject base = baseOrNull != null ? baseOrNull : GSON.toJsonTree(new SkyLyricsConfig()).getAsJsonObject();

         for (String namex : parse(disk).badFields()) {
            if (mine.has(namex)) {
               theirs.add(namex, mine.get(namex));
            }
         }

         for (Entry<String, JsonElement> entry : mine.entrySet()) {
            String namexx = entry.getKey();
            JsonElement now = entry.getValue();
            JsonElement then = base.get(namexx);
            if (!now.equals(then)) {
               JsonElement there = theirs.get(namexx);
               if (now.isJsonObject() && there != null && there.isJsonObject() && then != null && then.isJsonObject()) {
                  JsonObject merged = there.getAsJsonObject();
                  JsonObject before = then.getAsJsonObject();
                  boolean timings = namexx.equals("songOffsets");

                  for (String key : new ArrayList(before.keySet())) {
                     if (!now.getAsJsonObject().has(key)) {
                        removeSpellings(merged, key, timings);
                     }
                  }

                  for (Entry<String, JsonElement> e : now.getAsJsonObject().entrySet()) {
                     if (!e.getValue().equals(before.get(e.getKey()))) {
                        List<String> spellings = removeSpellings(merged, e.getKey(), timings);
                        if (spellings.isEmpty()) {
                           spellings = List.of(e.getKey());
                        }

                        for (String saved : spellings) {
                           merged.add(saved, e.getValue());
                        }
                     }
                  }
               } else {
                  theirs.add(namexx, now);
               }
            } else if (!theirs.has(namexx)) {
               theirs.add(namexx, now);
            }
         }

         return theirs;
      }
   }

   static boolean nestedDeeperThan(JsonElement value, int max) {
      List<JsonElement> level = List.of(value);
      int depth = 0;

      while (true) {
         List<JsonElement> inner = new ArrayList<>();
         boolean nested = false;

         for (JsonElement element : level) {
            if (element.isJsonArray()) {
               nested = true;
               element.getAsJsonArray().forEach(inner::add);
            } else if (element.isJsonObject()) {
               nested = true;
               element.getAsJsonObject().entrySet().forEach(e -> inner.add((JsonElement)e.getValue()));
            }
         }

         if (!nested) {
            return false;
         }

         if (depth + 1 > max) {
            return true;
         }

         level = inner;
         depth++;
      }
   }

   private boolean reread(Path file, JsonObject snapshot, Consumer<Runnable> applier) {
      String text;
      try {
         text = SafeFile.readText(file, this.reader, 1, 0L);
      } catch (NoSuchFileException var6) {
         this.saveBlocked = false;
         return true;
      } catch (CharacterCodingException var7) {
         keepCopy(file);
         this.saveBlocked = false;
         return true;
      } catch (IOException var8) {
         if (!this.blockedLogged) {
            this.blockedLogged = true;
            LOG.warn("Settings not saved: {} still can't be read ({})", LogText.of(file), LogText.of(var8));
         }

         return false;
      }

      this.adopt(file, text, snapshot, applier);
      return false;
   }

   private void adopt(Path file, String text) {
      this.adopt(file, text, null, Runnable::run);
   }

   private void adopt(Path file, String text, JsonObject snapshot, Consumer<Runnable> applier) {
      SkyLyricsConfig.Parsed parsed = parse(text);
      if (parsed.damaged()) {
         keepCopy(file);
      }

      JsonObject tree = GSON.toJsonTree(parsed.config()).getAsJsonObject();
      long gen = this.queue.gens.incrementAndGet();
      applier.accept(() -> {
         this.copyFrom(parsed.config(), snapshot);
         this.setBase(text, tree, gen);
      });
      this.saveBlocked = false;
      LOG.info("The settings file could be read again and was loaded.");
   }

   private void copyFrom(SkyLyricsConfig other, JsonObject snapshot) {
      JsonObject now = snapshot == null ? null : GSON.toJsonTree(this).getAsJsonObject();

      for (Field field : SkyLyricsConfig.class.getDeclaredFields()) {
         int mods = field.getModifiers();
         if (!Modifier.isStatic(mods) && !Modifier.isTransient(mods) && !field.isSynthetic()) {
            try {
               if (now == null || Objects.equals(now.get(field.getName()), snapshot.get(field.getName()))) {
                  field.setAccessible(true);
                  field.set(this, field.get(other));
               }
            } catch (IllegalAccessException var10) {
               throw new IllegalStateException(var10);
            }
         }
      }
   }

   static Thread rereadSoon(SkyLyricsConfig blocked, Path file, long[] delaysMs) {
      Thread t = new Thread(() -> {
         for (long delay : delaysMs) {
            try {
               Thread.sleep(delay);
            } catch (InterruptedException var9) {
               return;
            }

            try {
               String text = SafeFile.readText(file, blocked.reader, 1, 0L);
               mainThread.accept(() -> {
                  synchronized (blocked) {
                     if (blocked.saveBlocked) {
                        blocked.adopt(file, text);
                     }
                  }
               });
               return;
            } catch (IOException var10) {
            }
         }

         blocked.giveUpOnUnreadable(file);
      }, "SkyLyrics settings reread");
      t.setDaemon(true);
      t.start();
      return t;
   }

   private synchronized void giveUpOnUnreadable(Path file) {
      if (this.saveBlocked && !readable.test(file)) {
         try {
            Path moved = SafeFile.moveAside(file);
            this.saveBlocked = false;
            LOG.warn(
               "The settings file {} can't be read (permissions), so it was moved to {} and your settings will be saved to a new one.",
               LogText.of(file),
               LogText.of(moved)
            );
         } catch (RuntimeException | IOException var3) {
            LOG.warn(
               "The settings file {} can't be read and couldn't be moved aside, so settings stay unsaved this session: {}", LogText.of(file), LogText.of(var3)
            );
         }
      }
   }

   public void resetToDefaults() {
      SkyLyricsConfig d = new SkyLyricsConfig();

      for (Field field : SkyLyricsConfig.class.getDeclaredFields()) {
         if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers()) && !KEPT_ON_RESET.contains(field.getName())) {
            try {
               field.set(this, field.get(d));
            } catch (IllegalAccessException var7) {
               throw new IllegalStateException(var7);
            }
         }
      }
   }

   public static enum Animation {
      WORDS,
      FADE,
      RISE,
      POP,
      TYPEWRITER,
      SLIDE;
   }

   public static enum BarAccent {
      ALBUM,
      LYRICS,
      FIXED;
   }

   public static enum BarPosition {
      TOP,
      BOTTOM;
   }

   public static enum BarShow {
      ALWAYS,
      LYRICS_OUT_OF_VIEW;
   }

   public static enum CardCorner {
      BOTTOM_RIGHT,
      BOTTOM_LEFT,
      TOP_LEFT,
      TOP_RIGHT;
   }

   public static enum ColorMode {
      ALBUM,
      FIXED,
      RAINBOW,
      TIME,
      EACH_LINE;
   }

   public static enum Crosshair {
      NORMAL,
      DOT,
      CROSS,
      CIRCLE,
      CORNERS,
      NOTE,
      HEART,
      DIAMOND;
   }

   public static enum Direction {
      NORTH(180.0F),
      EAST(-90.0F),
      SOUTH(0.0F),
      WEST(90.0F),
      FOLLOW(Float.NaN);

      public final float yaw;

      private Direction(float yaw) {
         this.yaw = yaw;
      }
   }

   public static enum Effects {
      AUTO,
      FULL,
      LIGHT;
   }

   public static enum Hat {
      NONE,
      HALO,
      HEADPHONES,
      CONICAL,
      CROWN,
      CAT_EARS,
      PUMPKIN,
      TOP_HAT,
      DEVIL_HORNS,
      MUSIC_NOTES,
      SHADES,
      ANTENNAE,
      FLOWER_CROWN,
      PROPELLER_CAP;
   }

   private static record Keyed(Track track, String key, @Nullable String key080) {
   }

   public static enum Layer {
      AUTO,
      WORLD,
      SCREEN;
   }

   public static enum Layout {
      ARC,
      LINES,
      WORLD;
   }

   public static enum LibraryView {
      GRID,
      SHELF,
      CAROUSEL;
   }

   static record Parsed(SkyLyricsConfig config, List<String> badFields, boolean unreadable) {
      boolean damaged() {
         return this.unreadable || !this.badFields.isEmpty();
      }

      String describe() {
         return this.unreadable ? "The file isn't valid settings JSON, using defaults." : "Reset to defaults: " + String.join(", ", this.badFields);
      }
   }

   private static record Pending(Path file, JsonObject snapshot, JsonObject base, long baseGen) {
   }

   public static enum Placement {
      SKY,
      FLOATING;
   }

   private static final class Queue {
      SkyLyricsConfig.Pending pending;
      boolean draining;
      final AtomicLong gens = new AtomicLong();
      JsonObject lastSnapshot;
      long lastGen;
      SkyLyricsConfig.Pending failed;
   }

   public static enum SkyColors {
      CLASSIC,
      ALBUM,
      LYRICS;
   }

   public static enum SkyEffect {
      OFF,
      AURORA,
      NEBULA,
      SYNTHWAVE,
      ECLIPSE,
      BOTH,
      MOONLIGHT,
      GALAXY,
      COMET,
      RANDOM;
   }

   public static enum SkySpeed {
      SLOW(0.5F),
      NORMAL(1.0F),
      FAST(2.0F);

      public final float factor;

      private SkySpeed(float factor) {
         this.factor = factor;
      }
   }

   public static enum Updates {
      INSTALL,
      NOTIFY,
      OFF;
   }

   public static enum WorldArrival {
      POP,
      DROP,
      ZOOM,
      FADE,
      TYPE;
   }

   public static enum WorldLeave {
      SHRINK,
      FLOAT,
      BLOW,
      SINK,
      DISSOLVE;
   }
}
