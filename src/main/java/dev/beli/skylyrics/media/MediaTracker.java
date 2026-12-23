package dev.beli.skylyrics.media;

import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.util.LogText;
import java.io.IOException;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MediaTracker {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final long SEEK_THRESHOLD_MS = 350L;
   private final MediaSource player;
   private final DemoSource demo = new DemoSource();
   private final BooleanSupplier demoMode;
   private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "SkyLyrics media");
      t.setDaemon(true);
      return t;
   });
   private volatile Snapshot snapshot = Snapshot.NOTHING;
   private volatile long seekRequestedAt;
   private volatile String sourceName = "";
   private volatile boolean connected;
   private volatile String error = "";
   private volatile long failingSince = Long.MIN_VALUE;
   private volatile boolean networkDown;
   private static final long NOT_FAILING = Long.MIN_VALUE;
   static final long TOAST_AFTER_NS = 10000000000L;
   private Consumer<Track> onTrackChange = t -> {
   };
   private Consumer<Track> onCoverChange = t -> {
   };
   private Consumer<Track> onDetailsChange = t -> {
   };
   static final int MAX_COVER_CHANGES = 2;
   private int coverChanges;
   private boolean loggedError;
   private boolean loggedFault;
   volatile int outageWarnings;
   volatile int recoveries;
   private static final int EMPTY_POLLS_HELD = 3;
   private static final int ARTISTLESS_POLLS_HELD = 1;
   private static final int ZERO_POLLS_TRUSTED = 3;
   static final long START_OVER_AFTER_END_MS = 2000L;
   private int emptyPolls;
   private int zeroPolls;
   @Nullable
   private Snapshot zeroRunBase;
   private boolean noPosition;
   @Nullable
   private MediaSource lastSource;
   @Nullable
   private Track pending;
   private int pendingCount;
   private volatile boolean stopping;
   private volatile boolean readFailureShown;

   public MediaTracker(MediaSource player, BooleanSupplier demoMode) {
      this.player = player;
      this.demoMode = demoMode;
   }

   public void start(long pollMs) {
      this.executor.scheduleWithFixedDelay(this::pollOnce, 0L, pollMs, TimeUnit.MILLISECONDS);
   }

   public void onTrackChange(Consumer<Track> listener) {
      this.onTrackChange = listener;
   }

   public void onDetailsChange(Consumer<Track> listener) {
      this.onDetailsChange = listener;
   }

   public void onCoverChange(Consumer<Track> listener) {
      this.onCoverChange = listener;
   }

   private MediaSource source() {
      return (MediaSource)(this.demoMode.getAsBoolean() ? this.demo : this.player);
   }

   private static boolean lateFill(Track old, Track fresh) {
      if (!old.isNone() && old.title().equals(fresh.title()) && old.player().equals(fresh.player()) && !old.otherUri(fresh)) {
         boolean artistOk = old.artist().equals(fresh.artist()) || old.artist().isEmpty() && !fresh.artist().isEmpty();
         boolean albumOk = old.album().equals(fresh.album()) || old.album().isEmpty() && !fresh.album().isEmpty();
         return artistOk && albumOk;
      } else {
         return false;
      }
   }

   static String errorText(@Nullable String message, String fallback) {
      return message != null && !message.isBlank() ? message.strip() : fallback;
   }

   static boolean networkFailure(@Nullable Throwable e) {
      int depth = 0;

      while (e != null && depth < 8) {
         if (e instanceof MprisSource.BusFailure) {
            return false;
         }

         if (e instanceof UnknownHostException
            || e instanceof ConnectException
            || e instanceof NoRouteToHostException
            || e instanceof SocketTimeoutException
            || e instanceof HttpTimeoutException
            || e instanceof UnresolvedAddressException
            || e instanceof SpotifyWebSource.Unreachable) {
            return true;
         }

         if (e.getClass() == IOException.class && e.getMessage() == null) {
            return true;
         }

         depth++;
         e = e.getCause();
      }

      return false;
   }

   static String rawDetail(Throwable failure, String shown) {
      return failure.getCause() == null && shown.equals(failure.getMessage()) ? "" : " (" + LogText.chain(failure) + ")";
   }

   static boolean setupPending(@Nullable Throwable e) {
      return e instanceof SpotifyWebSource.NotSetUp;
   }

   public static String idleHint(boolean reading, boolean mac, boolean webPlayer) {
      if (!reading) {
         return "";
      } else if (webPlayer) {
         return Tr.t("Play a song in Spotify on any device");
      } else {
         return mac ? Tr.t("Play a song in Spotify or the Music app") : Tr.t("Play a song in Spotify, a browser or any player");
      }
   }

   static String failureText(Throwable e) {
      if (networkFailure(e)) {
         return Tr.t("Can't reach the internet or Spotify");
      } else {
         String fallback = Tr.t("Couldn't read your music player");
         return e instanceof IOException ? errorText(e.getMessage(), fallback) : fallback;
      }
   }

   private static boolean filledIn(Track old, Track fresh) {
      return lateFill(old, fresh)
         && (
            old.lengthMs() <= 0L && fresh.lengthMs() > 0L
               || old.artUrl().isEmpty() && !fresh.artUrl().isEmpty()
               || old.artist().isEmpty() && !fresh.artist().isEmpty()
         );
   }

   private void pollOnce() {
      try {
         this.pollInner();
         this.loggedFault = false;
      } catch (Throwable var2) {
         if (!this.loggedFault && !this.stopping) {
            LOG.warn("Media poll failed, carrying on: {}{}", LogText.chain(var2), LogText.frames(var2, 5));
            this.loggedFault = true;
         }
      }
   }

   private void pollInner() {
      MediaSource source = this.source();
      if (switchedToDemo(source, this.lastSource, this.demo)) {
         this.demo.restart();
         if (this.lastSource == this.player) {
            this.player.standBy();
         }
      }

      Snapshot fresh;
      Throwable failure;
      try {
         fresh = source.poll();
         failure = source.failing();
      } catch (Throwable var9) {
         failure = var9;
         fresh = Snapshot.NOTHING;
      }

      if (!this.stopping) {
         if (failure != null) {
            this.connected = false;
            this.error = failureText(failure);
            this.networkDown = networkFailure(failure);
            if (setupPending(failure)) {
               this.failingSince = Long.MIN_VALUE;
            } else if (this.failingSince == Long.MIN_VALUE) {
               this.failingSince = System.nanoTime();
            }

            if (!this.loggedError) {
               if (setupPending(failure)) {
                  LOG.debug("The music player isn't set up yet: {}", LogText.scrub(this.error));
               } else {
                  LOG.warn("Couldn't read the music player: {}{}", LogText.redact(this.error, System.getProperty("user.home")), rawDetail(failure, this.error));
               }

               this.loggedError = true;
               this.outageWarnings++;
            }
         } else {
            this.connected = true;
            this.error = "";
            this.failingSince = Long.MIN_VALUE;
            this.networkDown = false;
            if (this.loggedError) {
               LOG.info("The music player can be read again");
               this.loggedError = false;
               this.recoveries++;
            }
         }

         Snapshot old = this.snapshot;
         boolean sameSource = source == this.lastSource;
         this.lastSource = source;
         if (sameSource && fresh.track().isNone() && !old.track().isNone()) {
            if (++this.emptyPolls <= 3) {
               this.sourceName = source.displayName();
               return;
            }
         } else {
            this.emptyPolls = 0;
         }

         if (fresh.track().isNone()) {
            this.zeroPolls = 0;
            this.zeroRunBase = null;
         }

         Track freshTrack = fresh.track();
         boolean newSong = !freshTrack.sameSong(old.track()) && !lateFill(old.track(), freshTrack);
         if (newSong && !freshTrack.isNone() && freshTrack.artist().isEmpty()) {
            if (this.pending != null && freshTrack.sameSong(this.pending)) {
               this.pendingCount++;
            } else {
               this.pending = freshTrack;
               this.pendingCount = 1;
            }

            if (this.pendingCount <= 1) {
               this.sourceName = source.displayName();
               return;
            }
         }

         this.pending = null;
         this.pendingCount = 0;
         if (newSong) {
            this.coverChanges = 0;
            this.snapshot = fresh;
            this.zeroPolls = 0;
            this.zeroRunBase = null;
            this.noPosition = false;
            this.noteZero(fresh);
            this.sourceName = source.displayName();
            this.onTrackChange.accept(freshTrack);
         } else if (filledIn(old.track(), freshTrack)) {
            this.followSameSong(old, fresh);
            this.sourceName = source.displayName();
            this.onDetailsChange.accept(freshTrack);
         } else {
            boolean coverChanged = !old.track().artUrl().isEmpty()
               && !freshTrack.artUrl().isEmpty()
               && !old.track().artUrl().equals(freshTrack.artUrl())
               && ++this.coverChanges <= 2;
            this.followSameSong(old, fresh);
            this.sourceName = source.displayName();
            if (coverChanged) {
               this.onCoverChange.accept(freshTrack);
            }
         }
      }
   }

   private void followSameSong(Snapshot old, Snapshot fresh) {
      Track freshTrack = fresh.track();
      long predicted = positionAt(old, fresh.readAtNanos());
      boolean jumped = Math.abs(predicted - fresh.positionMs()) > 350L;
      if (this.zeroPolls >= 1 && this.zeroRunBase != null && old.playing() && fresh.playing() && fresh.positionMs() == 0L) {
         jumped = false;
      }

      if (fresh.positionMs() != 0L) {
         this.noPosition = false;
      }

      boolean changed = fresh.playing() != old.playing() || fresh.rate() != old.rate();
      if (this.noPosition) {
         this.snapshot = changed
            ? new Snapshot(freshTrack, predicted, fresh.playing(), fresh.readAtNanos(), fresh.rate())
            : new Snapshot(freshTrack, old.positionMs(), old.playing(), old.readAtNanos(), old.rate());
      } else if (!jumped && !changed) {
         this.snapshot = new Snapshot(freshTrack, old.positionMs(), old.playing(), old.readAtNanos(), old.rate());
      } else {
         this.snapshot = fresh;
      }

      if (this.noteZero(fresh) > 3 && this.zeroRunBase != null) {
         this.noPosition = true;
         Snapshot base = this.zeroRunBase;
         this.snapshot = new Snapshot(freshTrack, base.positionMs(), base.playing(), base.readAtNanos(), base.rate());
      }

      if (this.noPosition) {
         this.startOverIfPastTheEnd(fresh);
      }
   }

   private void startOverIfPastTheEnd(Snapshot fresh) {
      Snapshot s = this.snapshot;
      long length = s.track().lengthMs();
      if (s.playing() && length > 0L) {
         long ran = s.positionMs() + (long)((double)(fresh.readAtNanos() - s.readAtNanos()) / 1000000.0 * s.rate());
         if (ran >= length + 2000L) {
            this.snapshot = new Snapshot(s.track(), (ran - length) % length, true, fresh.readAtNanos(), s.rate());
            if (this.zeroRunBase != null) {
               this.zeroRunBase = this.snapshot;
            }
         }
      }
   }

   private int noteZero(Snapshot reading) {
      if (!reading.playing() || reading.positionMs() != 0L) {
         this.zeroPolls = 0;
         this.zeroRunBase = null;
      } else if (++this.zeroPolls == 1) {
         this.zeroRunBase = this.snapshot;
      }

      return this.zeroPolls;
   }

   private static long positionAt(Snapshot s, long nanos) {
      if (!s.playing()) {
         return s.positionMs();
      } else {
         long pos = s.positionMs() + (long)((double)(nanos - s.readAtNanos()) / 1000000.0 * s.rate());
         long length = s.track().lengthMs();
         return length > 0L ? Math.min(pos, length) : pos;
      }
   }

   public long positionMs() {
      return positionAt(this.snapshot, System.nanoTime());
   }

   public Snapshot snapshot() {
      return this.snapshot;
   }

   public long positionMs(Snapshot reading) {
      return positionAt(reading, System.nanoTime());
   }

   public Track track() {
      return this.snapshot.track();
   }

   public boolean playing() {
      return this.snapshot.playing();
   }

   static boolean toastDue(long failingForNs, boolean alreadyShown) {
      return !alreadyShown && failingForNs >= 10000000000L;
   }

   public boolean takeReadFailure() {
      long since = this.failingSince;
      if (since != Long.MIN_VALUE && toastDue(System.nanoTime() - since, this.readFailureShown)) {
         this.readFailureShown = true;
         return true;
      } else {
         return false;
      }
   }

   public boolean networkDown() {
      return this.networkDown;
   }

   public boolean connected() {
      return this.connected;
   }

   public String error() {
      return this.error;
   }

   public String sourceName() {
      return this.sourceName;
   }

   public void playPause() {
      this.executor.execute(() -> safely(this.source()::playPause));
   }

   public void next() {
      this.executor.execute(() -> safely(this.source()::next));
   }

   public void previous() {
      this.executor.execute(() -> safely(this.source()::previous));
   }

   public long seekRequestedNanos() {
      return this.seekRequestedAt;
   }

   public void seek(long positionMs) {
      long at = System.nanoTime();
      this.seekRequestedAt = at == 0L ? 1L : at;
      this.executor.execute(() -> safely(() -> this.source().seek(positionMs)));
   }

   static boolean switchedToDemo(MediaSource source, @Nullable MediaSource last, MediaSource demo) {
      return source == demo && last != demo;
   }

   public void refresh() {
      this.executor.execute(this::pollOnce);
   }

   public void reconnect() {
      this.executor.execute(() -> {
         this.player.close();
         this.pollOnce();
      });
   }

   private static void safely(Runnable r) {
      try {
         r.run();
      } catch (Throwable var2) {
         LOG.debug("Player control failed: {}", LogText.chain(var2));
      }
   }

   public void shutdown() {
      this.stopping = true;
      this.executor.shutdownNow();
      this.player.close();
   }
}
