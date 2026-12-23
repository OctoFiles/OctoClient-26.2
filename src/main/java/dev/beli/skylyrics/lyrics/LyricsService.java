package dev.beli.skylyrics.lyrics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.SafeFile;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.IntToLongFunction;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LyricsService {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
   private static final long NOT_FOUND_TTL_MS = 259200000L;
   static final long WEAK_TTL_MS = 604800000L;
   private static final long[] RETRY_DELAYS_MS = new long[]{2000L, 5000L, 10000L, 20000L, 30000L, 45000L, 60000L};
   private static final int DISK_FILES = 3000;
   static final long LOOKUP_WAIT_MS = 400L;
   private static final long NO_WAIT = Long.MIN_VALUE;
   private static final int CACHE_VERSION = 3;
   private static final Pattern CACHE_NAME = Pattern.compile("[0-9a-f]{24}\\.json(\\.[0-9a-f]{8})?(\\.tmp)?");
   private final LyricsSource client;
   private final Path cacheDir;
   private final IntToLongFunction retryDelayMs;
   private final long lookupWaitMs;
   private final BooleanSupplier lookUp;
   private final BooleanSupplier romajiWanted;
   private final ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1, r -> {
      Thread t = new Thread(r, "SkyLyrics lyrics");
      t.setDaemon(true);
      return t;
   });
   private final AtomicLong generation = new AtomicLong();
   private volatile LyricsService.Snapshot current = new LyricsService.Snapshot(Track.NONE, Lyrics.NONE, LyricsService.State.IDLE);
   volatile LocalLrc.Timed localLrc = new LocalLrc.Timed();
   volatile Runnable beforePublish = () -> {
   };
   private volatile Future<?> pendingFetch;
   private final Object fetchLock = new Object();
   private boolean parkedRetry;
   private boolean pendingSkipCache;
   private long askAfterNanos = Long.MIN_VALUE;
   private static final long MAX_DELAY_MS = RETRY_DELAYS_MS[RETRY_DELAYS_MS.length - 1];
   static final long AHEAD_SLACK_MS = 86400000L;
   private static final AtomicInteger SAVES = new AtomicInteger();

   public LyricsService(LyricsSource client, Path cacheDir) {
      this(client, cacheDir, () -> true);
   }

   public LyricsService(LyricsSource client, Path cacheDir, BooleanSupplier lookUp) {
      this(client, cacheDir, lookUp, () -> false);
   }

   public LyricsService(LyricsSource client, Path cacheDir, BooleanSupplier lookUp, BooleanSupplier romajiWanted) {
      this(client, cacheDir, LyricsService::retryDelayMs, lookUp, 400L, romajiWanted);
   }

   LyricsService(LyricsSource client, Path cacheDir, IntToLongFunction retryDelayMs) {
      this(client, cacheDir, retryDelayMs, () -> true);
   }

   LyricsService(LyricsSource client, Path cacheDir, IntToLongFunction retryDelayMs, BooleanSupplier lookUp) {
      this(client, cacheDir, retryDelayMs, lookUp, 0L);
   }

   LyricsService(LyricsSource client, Path cacheDir, IntToLongFunction retryDelayMs, BooleanSupplier lookUp, long lookupWaitMs) {
      this(client, cacheDir, retryDelayMs, lookUp, lookupWaitMs, () -> false);
   }

   LyricsService(LyricsSource client, Path cacheDir, IntToLongFunction retryDelayMs, BooleanSupplier lookUp, long lookupWaitMs, BooleanSupplier romajiWanted) {
      this.client = client;
      this.romajiWanted = romajiWanted;
      this.lookupWaitMs = lookupWaitMs;
      this.cacheDir = cacheDir;
      this.retryDelayMs = retryDelayMs;
      this.lookUp = lookUp;
      this.executor.execute(() -> tidyDisk(cacheDir, 3000));
   }

   static long retryDelayMs(int failures) {
      return RETRY_DELAYS_MS[Math.min(Math.max(failures, 1), RETRY_DELAYS_MS.length) - 1];
   }

   public LyricsService.Snapshot snapshot() {
      return this.current;
   }

   public void swapLyricsForTest(Lyrics l) {
      synchronized (this.fetchLock) {
         this.current = new LyricsService.Snapshot(this.current.track, l, this.current.state);
      }
   }

   public Track track() {
      return this.current.track;
   }

   public Lyrics lyrics() {
      return this.current.lyrics;
   }

   public LyricsService.State state() {
      return this.current.state;
   }

   public void load(Track newTrack) {
      synchronized (this.fetchLock) {
         LyricsService.Snapshot now = this.current;
         Track old = now.track;
         if (!newTrack.isNone() && newTrack.sameSong(old) && newTrack.lengthMs() == old.lengthMs() && !otherFile(old, newTrack)) {
            this.current = new LyricsService.Snapshot(newTrack, now.lyrics, now.state);
         } else {
            long gen = this.generation.incrementAndGet();
            this.cancelRetry();
            this.parkedRetry = false;
            if (newTrack.isNone()) {
               this.current = new LyricsService.Snapshot(newTrack, Lyrics.NONE, LyricsService.State.IDLE);
               this.askAfterNanos = Long.MIN_VALUE;
            } else {
               boolean filledIn = moreDetails(old, newTrack);
               if (!filledIn) {
                  this.askAfterNanos = this.lookupWaitMs > 0L ? System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(this.lookupWaitMs) : Long.MIN_VALUE;
               }

               if ("demo".equals(newTrack.player())) {
                  Lyrics demo = LrcParser.parseSynced(
                     "[00:02.00]Lights come on above the trees\n[00:06.00]Every block is glowing softly\n[00:10.00]Hold the beat and follow me\n[00:14.00]Up where the clouds are slowly drifting\n[00:18.50]\n[00:20.00]Neon skyline, can you hear it\n[00:24.00]Every word is written in the stars\n[00:28.00]Neon skyline, keep it spinning\n[00:32.00]Sing it back to me from where you are\n[00:36.50]\n[00:39.00]Torches flicker down below\n[00:43.00]Rivers carry all the echoes\n[00:47.00]Build it up and let it go\n[00:51.00]Paint the night in purple shadows\n[00:55.50]\n[00:57.00]Neon skyline, can you hear it\n[01:01.00]Every word is written in the stars\n[01:05.00]Neon skyline, keep it spinning\n[01:09.00]Sing it back to me from where you are\n[01:14.00]\n"
                  );
                  this.current = new LyricsService.Snapshot(newTrack, filledIn && demo.sameAs(now.lyrics) ? now.lyrics : demo, LyricsService.State.READY);
               } else if (!this.lookUp.getAsBoolean()) {
                  this.current = new LyricsService.Snapshot(newTrack, Lyrics.NONE, LyricsService.State.IDLE);
                  this.askAfterNanos = Long.MIN_VALUE;
               } else {
                  this.current = filledIn && found(now.lyrics)
                     ? new LyricsService.Snapshot(newTrack, now.lyrics, now.state)
                     : new LyricsService.Snapshot(newTrack, Lyrics.NONE, LyricsService.State.LOADING);
                  long askAfter = this.askAfterNanos;
                  this.pendingFetch = this.executor.submit(() -> this.fetch(newTrack, gen, false, 0, askAfter));
                  this.pendingSkipCache = false;
               }
            }
         }
      }
   }

   private static boolean otherFile(Track old, Track fresh) {
      return LocalLrc.isFileAddress(fresh.uri()) && !fresh.uri().equals(old.uri());
   }

   static boolean moreDetails(Track old, Track fresh) {
      return !old.isNone()
         && old.title().equals(fresh.title())
         && old.artist().equals(fresh.artist())
         && !old.otherUri(fresh)
         && (old.album().equals(fresh.album()) || old.album().isEmpty() || fresh.album().isEmpty());
   }

   public void wake() {
      LyricsService.Snapshot now = this.current;
      if (!this.lookUp.getAsBoolean()) {
         Future<?> pending = this.pendingFetch;
         if (pending != null && !pending.isDone()) {
            this.stopForLyricsOff();
         }
      } else if (now.state == LyricsService.State.IDLE && !now.track.isNone()) {
         synchronized (this.fetchLock) {
            now = this.current;
            Track t = now.track;
            if (now.state == LyricsService.State.IDLE && !t.isNone()) {
               long gen = this.generation.incrementAndGet();
               this.cancelRetry();
               boolean skipCache = this.parkedRetry;
               this.parkedRetry = false;
               this.askAfterNanos = Long.MIN_VALUE;
               this.current = new LyricsService.Snapshot(t, now.lyrics, LyricsService.State.LOADING);

               try {
                  this.pendingFetch = this.executor.submit(() -> this.fetch(t, gen, skipCache, 0, Long.MIN_VALUE));
                  this.pendingSkipCache = skipCache;
               } catch (RejectedExecutionException var9) {
               }
            }
         }
      }
   }

   private void stopForLyricsOff() {
      synchronized (this.fetchLock) {
         Future<?> pending = this.pendingFetch;
         if (pending != null && !pending.isDone() && !this.lookUp.getAsBoolean()) {
            this.generation.incrementAndGet();
            pending.cancel(true);
            LyricsService.Snapshot now = this.current;
            this.current = new LyricsService.Snapshot(now.track, now.lyrics, LyricsService.State.IDLE);
            this.parkedRetry = this.pendingSkipCache;
         }
      }
   }

   private void park(long gen, boolean skipCache) {
      synchronized (this.fetchLock) {
         if (this.generation.get() == gen) {
            this.current = new LyricsService.Snapshot(this.current.track, this.current.lyrics, LyricsService.State.IDLE);
            this.parkedRetry = skipCache;
         }
      }
   }

   public void retry() {
      synchronized (this.fetchLock) {
         LyricsService.Snapshot now = this.current;
         Track t = now.track;
         if (!t.isNone() && !"demo".equals(t.player())) {
            long gen = this.generation.incrementAndGet();
            this.cancelRetry();
            if (!this.lookUp.getAsBoolean()) {
               this.current = new LyricsService.Snapshot(t, now.lyrics, LyricsService.State.IDLE);
               this.parkedRetry = true;
            } else {
               this.askAfterNanos = Long.MIN_VALUE;
               this.current = new LyricsService.Snapshot(t, now.lyrics, LyricsService.State.LOADING);
               this.pendingFetch = this.executor.submit(() -> this.fetch(t, gen, true, 0, Long.MIN_VALUE));
               this.pendingSkipCache = true;
            }
         }
      }
   }

   private void cancelRetry() {
      Future<?> previous = this.pendingFetch;
      if (previous != null) {
         previous.cancel(true);
      }
   }

   static boolean temporary(Exception e) {
      if (e instanceof LrclibClient.StatusException s) {
         int status = s.status();
         return status / 100 == 3 || status == 403 || status == 407 || status == 408 || status == 429 || status >= 500;
      } else {
         return e instanceof IOException || e instanceof JsonParseException;
      }
   }

   static long delayFor(Exception e, long usualMs) {
      if (e instanceof LrclibClient.StatusException s && (s.status() == 429 || s.status() == 403)) {
         long wait = s.retryAfterMs() >= 0L ? Math.max(usualMs, s.retryAfterMs()) : usualMs * 3L;
         return Math.min(wait, MAX_DELAY_MS);
      }

      return usualMs;
   }

   private void fetch(Track t, long gen, boolean skipCache, int failures, long askAfterNanos) {
      if (this.generation.get() == gen) {
         if (!this.lookUp.getAsBoolean()) {
            this.park(gen, skipCache);
         } else {
            Path file = this.cacheFile(t);

            try {
               String local = this.localLrc.read(t.uri());
               if (local != null) {
                  this.apply(t, gen, new LrclibClient.Result(local, null, false), true);
                  return;
               }

               LyricsService.CacheEntry cached = skipCache ? null : readCache(file);
               LyricsService.CacheEntry unchecked = null;
               LyricsService.CacheEntry stale = null;
               LyricsService.CacheEntry noRomaji = null;
               LrclibClient.Result result;
               if (cached != null && keepCached(parse(cached.result(), t.lengthMs()), cached.savedAt, System.currentTimeMillis())) {
                  result = cached.result();
                  file.toFile().setLastModified(System.currentTimeMillis());
                  if (cached.v < 3 && found(parse(result, t.lengthMs()))) {
                     unchecked = cached;
                  } else if (cached.romajiMissing() && this.romajiWanted.getAsBoolean() && found(parse(result, t.lengthMs()))) {
                     noRomaji = cached;
                  } else if (cached.weak() && found(parse(result, t.lengthMs())) && aged(cached.savedAt, System.currentTimeMillis(), 604800000L)) {
                     stale = cached;
                  }
               } else {
                  long remaining = askAfterNanos == Long.MIN_VALUE ? 0L : askAfterNanos - System.nanoTime();
                  if (remaining > 0L) {
                     this.waitBeforeAsking(t, gen, skipCache, askAfterNanos, remaining);
                     return;
                  }

                  result = this.ask(t, gen);
                  if (!result.stopgap()) {
                     writeCache(file, LyricsService.CacheEntry.of(result));
                  }
               }

               if (this.generation.get() != gen) {
                  return;
               }

               if (failures > 0) {
                  LOG.info("Got lyrics after {} failed tries", failures);
                  LOG.debug("Those lyrics were for {}", t.key());
               }

               if (!this.apply(t, gen, result)) {
                  return;
               }

               if (unchecked != null) {
                  this.recheckLater(t, gen, file, unchecked, LyricsService.Recheck.OLDER_VERSION);
               } else if (noRomaji != null) {
                  this.recheckLater(t, gen, file, noRomaji, LyricsService.Recheck.ROMAJI);
               } else if (stale != null) {
                  this.recheckLater(t, gen, file, stale, LyricsService.Recheck.AGED);
               }
            } catch (InterruptedException var20) {
               Thread.currentThread().interrupt();
               if (!this.executor.isShutdown()) {
                  this.park(gen, skipCache);
               }
            } catch (Exception var21) {
               if (this.generation.get() != gen) {
                  return;
               }

               if (!temporary(var21)) {
                  LOG.warn("Couldn't get lyrics: {}", var21.toString());
                  LOG.debug("That was for {}", t.key());
                  this.setNotFound(gen);
                  return;
               }

               long delay = delayFor(var21, this.retryDelayMs.applyAsLong(failures + 1));
               if (failures == 0) {
                  LOG.info("Couldn't get lyrics yet: {}. Trying again while it plays.", var21.toString());
                  LOG.debug("That was for {}", t.key());
               } else {
                  LOG.debug("Still no lyrics for {} ({}), try {} in {} ms", new Object[]{t.key(), var21.toString(), failures + 2, delay});
               }

               this.beforePublish.run();
               synchronized (this.fetchLock) {
                  if (this.generation.get() != gen) {
                     return;
                  }

                  this.current = new LyricsService.Snapshot(this.current.track, this.current.lyrics, LyricsService.State.ERROR);

                  try {
                     this.pendingFetch = this.executor
                        .schedule(() -> this.fetch(t, gen, skipCache, failures + 1, Long.MIN_VALUE), delay, TimeUnit.MILLISECONDS);
                     this.pendingSkipCache = skipCache;
                  } catch (RejectedExecutionException var18) {
                  }
               }
            }
         }
      }
   }

   private void waitBeforeAsking(Track t, long gen, boolean skipCache, long askAfterNanos, long remainingNanos) {
      synchronized (this.fetchLock) {
         if (this.generation.get() == gen) {
            try {
               this.pendingFetch = this.executor.schedule(() -> this.fetch(t, gen, skipCache, 0, askAfterNanos), remainingNanos, TimeUnit.NANOSECONDS);
               this.pendingSkipCache = skipCache;
            } catch (RejectedExecutionException var12) {
            }
         }
      }
   }

   private LrclibClient.Result ask(Track t, long gen) throws IOException, InterruptedException {
      return this.client instanceof FallbackSource sites
         ? sites.find(t, () -> this.generation.get() == gen && this.lookUp.getAsBoolean())
         : this.client.find(t);
   }

   private void recheckLater(Track t, long gen, Path file, LyricsService.CacheEntry old, LyricsService.Recheck why) {
      synchronized (this.fetchLock) {
         if (this.generation.get() == gen) {
            try {
               this.pendingFetch = this.executor.submit(() -> {
                  switch (why) {
                     case OLDER_VERSION:
                        this.recheck(t, gen, file, old);
                        break;
                     case AGED:
                        this.recheckAged(t, gen, file, old);
                        break;
                     case ROMAJI:
                        this.recheckRomaji(t, gen, file, old);
                  }
               });
               this.pendingSkipCache = false;
            } catch (RejectedExecutionException var10) {
            }
         }
      }
   }

   private void recheck(Track t, long gen, Path file, LyricsService.CacheEntry old) {
      if (this.generation.get() == gen && this.lookUp.getAsBoolean()) {
         try {
            LrclibClient.Result result = this.ask(t, gen);
            if (result.stopgap()) {
               return;
            }

            if (!found(parse(result, t.lengthMs()))) {
               try {
                  Files.deleteIfExists(file);
               } catch (IOException var8) {
                  LOG.debug("Couldn't delete the old lyrics file {}: {}", file, var8.toString());
               }

               return;
            }

            boolean same = Objects.equals(result.synced(), old.synced)
               && Objects.equals(result.plain(), old.plain)
               && result.instrumental() == old.instrumental;
            if (!same && found(parse(result, t.lengthMs()))) {
               writeCache(file, LyricsService.CacheEntry.of(result));
               this.apply(t, gen, result);
            } else {
               writeCache(file, old.stamped(old.weak() ? System.currentTimeMillis() : old.savedAt));
            }
         } catch (InterruptedException var9) {
            Thread.currentThread().interrupt();
         } catch (Exception var10) {
            LOG.debug("Couldn't check the saved lyrics for {} again: {}", t.key(), var10.toString());
         }
      }
   }

   private void recheckRomaji(Track t, long gen, Path file, LyricsService.CacheEntry old) {
      if (this.generation.get() == gen && this.lookUp.getAsBoolean() && this.romajiWanted.getAsBoolean()) {
         try {
            LrclibClient.Result result = this.askBackup(t, gen);
            if (result.stopgap()) {
               return;
            }

            if (result.found() && result.hasTimedLines() && found(parse(result, t.lengthMs()))) {
               writeCache(
                  file, new LyricsService.CacheEntry(result.synced(), result.plain(), result.instrumental(), old.savedAt, 3, true, result.romaji(), true)
               );
               this.apply(t, gen, result.asFromBackup());
            } else {
               writeCache(file, new LyricsService.CacheEntry(old.synced, old.plain, old.instrumental, old.savedAt, old.v, old.backup, old.romaji, true));
            }
         } catch (InterruptedException var7) {
            Thread.currentThread().interrupt();
         } catch (Exception var8) {
            LOG.debug("Couldn't ask for the romaji of {}: {}", t.key(), var8.toString());
         }
      }
   }

   private LrclibClient.Result askBackup(Track t, long gen) throws IOException, InterruptedException {
      return this.client instanceof FallbackSource sites
         ? sites.findBackup(t, () -> this.generation.get() == gen && this.lookUp.getAsBoolean())
         : this.client.find(t);
   }

   private void recheckAged(Track t, long gen, Path file, LyricsService.CacheEntry old) {
      if (this.generation.get() == gen && this.lookUp.getAsBoolean()) {
         try {
            LrclibClient.Result result = this.ask(t, gen);
            if (result.stopgap()) {
               return;
            }

            boolean oldSynced = old.result().hasTimedLines();
            boolean better = found(parse(result, t.lengthMs()))
               && (result.hasTimedLines() ? !oldSynced || !result.fromBackup() : !oldSynced && old.backup && !result.fromBackup());
            if (better) {
               writeCache(file, LyricsService.CacheEntry.of(result));
               this.apply(t, gen, result);
            } else {
               writeCache(file, old.stamped(System.currentTimeMillis()));
            }
         } catch (InterruptedException var9) {
            Thread.currentThread().interrupt();
         } catch (Exception var10) {
            LOG.debug("Couldn't check the saved lyrics for {} again: {}", t.key(), var10.toString());
         }
      }
   }

   private boolean apply(Track t, long gen, LrclibClient.Result result) {
      return this.apply(t, gen, result, false);
   }

   private boolean apply(Track t, long gen, LrclibClient.Result result, boolean fromFile) {
      Lyrics parsed = parse(result, t.lengthMs());
      if (fromFile) {
         parsed = parsed.asFromFile();
      }

      this.beforePublish.run();
      synchronized (this.fetchLock) {
         if (this.generation.get() != gen) {
            return false;
         } else {
            Lyrics shown = this.current.lyrics;
            this.current = new LyricsService.Snapshot(
               this.current.track, parsed.sameAs(shown) ? shown : parsed, found(parsed) ? LyricsService.State.READY : LyricsService.State.NOT_FOUND
            );
            return true;
         }
      }
   }

   private void setNotFound(long gen) {
      this.beforePublish.run();
      synchronized (this.fetchLock) {
         if (this.generation.get() == gen) {
            this.current = new LyricsService.Snapshot(this.current.track, this.current.lyrics, LyricsService.State.NOT_FOUND);
         }
      }
   }

   static Lyrics parse(LrclibClient.Result result, long lengthMs) {
      if (result.synced() != null) {
         Lyrics parsed = LrcParser.parseSynced(result.synced());
         if (!parsed.isEmpty()) {
            return LrcParser.withRomaji(parsed, result.romaji());
         }

         if (parsed.instrumental() && (result.instrumental() || !hasPlainWords(result, lengthMs))) {
            return Lyrics.INSTRUMENTAL;
         }
      }

      if (result.plain() != null) {
         Lyrics parsedx = LrcParser.parsePlain(result.plain(), lengthMs);
         if (!parsedx.isEmpty()) {
            return parsedx;
         }
      }

      return result.instrumental() ? Lyrics.INSTRUMENTAL : Lyrics.NONE;
   }

   private static boolean hasPlainWords(LrclibClient.Result result, long lengthMs) {
      return result.plain() == null
         ? false
         : LrcParser.parsePlain(result.plain(), lengthMs).lines().stream().anyMatch(l -> !l.isBreak() && !LrcParser.isMarkerOnly(l.text()));
   }

   private static boolean found(Lyrics l) {
      return !l.isEmpty() || l.instrumental();
   }

   static boolean keepCached(Lyrics parsed, long savedAtMs, long nowMs) {
      return found(parsed) || !aged(savedAtMs, nowMs, 259200000L);
   }

   static boolean aged(long savedAtMs, long nowMs, long ttlMs) {
      long age = nowMs - savedAtMs;
      return age >= ttlMs || age < -86400000L;
   }

   private Path cacheFile(Track t) {
      String id = (t.artist() + "\n" + t.title() + "\n" + t.album() + "\n" + Math.round((double)t.lengthMs() / 2000.0)).toLowerCase(Locale.ROOT);

      try {
         byte[] hash = MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
         return this.cacheDir.resolve(HexFormat.of().formatHex(hash, 0, 12) + ".json");
      } catch (NoSuchAlgorithmException var4) {
         throw new IllegalStateException(var4);
      }
   }

   private static LyricsService.CacheEntry readCache(Path file) {
      try {
         if (Files.isRegularFile(file)) {
            return (LyricsService.CacheEntry)GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), LyricsService.CacheEntry.class);
         }
      } catch (Exception var2) {
         LOG.debug("Ignoring broken lyrics cache file {}", file);
      }

      return null;
   }

   static void writeCache(Path file, LyricsService.CacheEntry entry) {
      writeCache(file, entry, 3000);
   }

   static String withoutLoneSurrogates(String s) {
      StringBuilder b = null;

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         boolean lone = Character.isHighSurrogate(c)
            ? i + 1 >= s.length() || !Character.isLowSurrogate(s.charAt(i + 1))
            : Character.isLowSurrogate(c) && (i == 0 || !Character.isHighSurrogate(s.charAt(i - 1)));
         if (lone && b == null) {
            b = new StringBuilder(s);
         }

         if (lone) {
            b.setCharAt(i, '�');
         }
      }

      return b == null ? s : b.toString();
   }

   static void writeCache(Path file, LyricsService.CacheEntry entry, int keep) {
      if (!Thread.currentThread().isInterrupted()) {
         Path tmp = file.resolveSibling(file.getFileName() + "." + Integer.toHexString(ThreadLocalRandom.current().nextInt() | 268435456) + ".tmp");

         try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, withoutLoneSurrogates(GSON.toJson(entry)), StandardCharsets.UTF_8);
            SafeFile.replace(tmp, file);
         } catch (IOException var15) {
            LOG.debug("Couldn't write lyrics cache: {}", var15.toString());
         } finally {
            try {
               Files.deleteIfExists(tmp);
            } catch (IOException var13) {
            }
         }

         if (SAVES.incrementAndGet() % Math.max(1, keep / 10) == 0 && file.getParent() != null) {
            try {
               tidyDisk(file.getParent(), keep);
            } catch (RuntimeException var14) {
               LOG.debug("Could not trim the lyrics folder", var14);
            }
         }
      }
   }

   static void tidyDisk(Path dir, int keep) {
      File[] files = dir.toFile().listFiles((d, name) -> CACHE_NAME.matcher(name).matches());
      if (files != null && files.length > keep) {
         Map<File, Long> times = new HashMap<>();
         long now = System.currentTimeMillis();

         for (File f : files) {
            long time = f.lastModified();
            times.put(f, time - now > 86400000L ? 0L : time);
         }

         Arrays.sort(files, Comparator.comparingLong(times::get));

         for (int i = 0; i < files.length - keep; i++) {
            files[i].delete();
         }
      }
   }

   public void shutdown() {
      this.executor.shutdownNow();
   }

   boolean shutdownAndWait(long timeout, TimeUnit unit) throws InterruptedException {
      this.executor.shutdownNow();
      return this.executor.awaitTermination(timeout, unit);
   }

   boolean awaitIdle(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException {
      long until = System.nanoTime() + unit.toNanos(timeout);

      while (true) {
         try {
            if (this.executor.submit(() -> {
               this.executor.purge();
               return this.executor.getQueue().isEmpty();
            }).get(Math.max(0L, until - System.nanoTime()), TimeUnit.NANOSECONDS)) {
               return true;
            }
         } catch (TimeoutException var7) {
            return false;
         }

         if (System.nanoTime() - until > 0L) {
            return false;
         }

         Thread.sleep(1L);
      }
   }

   static record CacheEntry(String synced, String plain, boolean instrumental, long savedAt, int v, boolean backup, String romaji, boolean romajiAsked) {
      CacheEntry(String synced, String plain, boolean instrumental, long savedAt, int v, boolean backup, String romaji) {
         this(synced, plain, instrumental, savedAt, v, backup, romaji, false);
      }

      CacheEntry(String synced, String plain, boolean instrumental, long savedAt, int v, boolean backup) {
         this(synced, plain, instrumental, savedAt, v, backup, null);
      }

      CacheEntry(String synced, String plain, boolean instrumental, long savedAt, int v) {
         this(synced, plain, instrumental, savedAt, v, false);
      }

      static LyricsService.CacheEntry of(LrclibClient.Result r) {
         return new LyricsService.CacheEntry(r.synced(), r.plain(), r.instrumental(), System.currentTimeMillis(), 3, r.fromBackup(), r.romaji(), true);
      }

      LyricsService.CacheEntry stamped(long savedAt) {
         return new LyricsService.CacheEntry(this.synced, this.plain, this.instrumental, savedAt, 3, this.backup, this.romaji, this.romajiAsked);
      }

      boolean romajiMissing() {
         return this.backup && !this.romajiAsked && this.romaji == null && this.result().hasTimedLines();
      }

      LrclibClient.Result result() {
         return new LrclibClient.Result(
            LrclibClient.withoutCredits(this.synced), LrclibClient.withoutCredits(this.plain), this.instrumental, false, this.backup, this.romaji
         );
      }

      boolean weak() {
         return this.backup || !this.result().hasTimedLines() && !this.instrumental;
      }
   }

   private static enum Recheck {
      OLDER_VERSION,
      AGED,
      ROMAJI;
   }

   public static record Snapshot(Track track, Lyrics lyrics, LyricsService.State state) {
      public LyricsService.Snapshot forSong(Track playing) {
         return this.track.title().equals(playing.title()) && this.track.artist().equals(playing.artist())
            ? this
            : new LyricsService.Snapshot(playing, Lyrics.NONE, LyricsService.State.IDLE);
      }
   }

   public static enum State {
      IDLE,
      LOADING,
      READY,
      NOT_FOUND,
      ERROR;
   }
}
