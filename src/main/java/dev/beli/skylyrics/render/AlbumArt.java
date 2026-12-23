package dev.beli.skylyrics.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Net;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AlbumArt {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   public static final int SIZE = 64;
   private static final long BODY_TIMEOUT_S = 20L;
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("skylyrics", "dynamic/album_art");
   public static final int FALLBACK_COLOR = 11893759;
   @Nullable
   private volatile HttpClient httpClient;
   private final ExecutorService executor;
   @Nullable
   private volatile Future<?> job;
   @Nullable
   private Track jobTrack;
   private final BooleanSupplier wanted;
   private final AlbumArt.Scheduler scheduler;
   AlbumArt.Fetcher fetcher = this::read;
   @Nullable
   private Future<?> retry;
   @Nullable
   private ScheduledExecutorService timer;
   private final AtomicLong generation = new AtomicLong();
   private final Object accept = new Object();
   volatile int color = 11893759;
   private final AtomicReference<AlbumArt.Pending> pending = new AtomicReference<>();
   private volatile long uploadedGen = -1L;
   private volatile long songStartGen = 0L;
   @Nullable
   private DynamicTexture texture;
   private String loadedUrl = "";
   private static final String RELOAD = "\u0000";
   private String loadedSong = "";
   Consumer<NativeImage> closeStale = NativeImage::close;
   Function<BufferedImage, NativeImage> toImage = image -> shrink(image, 64, 32.0F);
   @Nullable
   private Track parked;
   private volatile boolean anyParked;
   private static final Pattern DRIVE = Pattern.compile("^[A-Za-z]:$");

   private HttpClient http() {
      HttpClient c = this.httpClient;
      if (c == null) {
         synchronized (this) {
            c = this.httpClient;
            if (c == null) {
               this.httpClient = c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NEVER).build();
            }
         }
      }

      return c;
   }

   public AlbumArt() {
      this(() -> true);
   }

   public AlbumArt(BooleanSupplier wanted) {
      this(Executors.newSingleThreadExecutor(r -> {
         Thread t = new Thread(r, "SkyLyrics album art");
         t.setDaemon(true);
         return t;
      }), null, wanted);
   }

   AlbumArt(ExecutorService executor) {
      this(executor, null);
   }

   AlbumArt(ExecutorService executor, @Nullable AlbumArt.Scheduler scheduler) {
      this(executor, scheduler, () -> true);
   }

   AlbumArt(ExecutorService executor, @Nullable AlbumArt.Scheduler scheduler, BooleanSupplier wanted) {
      this.executor = executor;
      this.scheduler = scheduler != null ? scheduler : this::scheduleLater;
      this.wanted = wanted;
   }

   private synchronized Future<?> scheduleLater(Runnable task, long delayMs) {
      if (this.timer == null) {
         ScheduledThreadPoolExecutor t = new ScheduledThreadPoolExecutor(1, r -> {
            Thread thread = new Thread(r, "SkyLyrics album art retry");
            thread.setDaemon(true);
            return thread;
         });
         t.setRemoveOnCancelPolicy(true);
         this.timer = t;
      }

      return this.timer.schedule(task, delayMs, TimeUnit.MILLISECONDS);
   }

   public int color() {
      return this.color;
   }

   public boolean hasTexture() {
      return this.uploadedGen >= this.songStartGen;
   }

   static boolean isCurrent(long coverGen, long currentGen) {
      return coverGen == currentGen;
   }

   void markUploaded(long gen) {
      this.uploadedGen = gen;
   }

   public void wake() {
      if (!this.wanted.getAsBoolean()) {
         Future<?> running = this.job;
         if (running != null && !running.isDone()) {
            this.stopForLyricsOff();
         }
      } else if (this.anyParked) {
         synchronized (this.accept) {
            Track t = this.parked;
            this.parked = null;
            this.anyParked = false;
            if (t != null) {
               this.show(t);
            }
         }
      }
   }

   public void load(Track track) {
      synchronized (this.accept) {
         if (!this.wanted.getAsBoolean()) {
            this.parked = track;
            this.anyParked = true;
            this.dropForParked(track);
         } else {
            this.parked = null;
            this.anyParked = false;
            this.show(track);
         }
      }
   }

   private void stopForLyricsOff() {
      synchronized (this.accept) {
         Future<?> running = this.job;
         Track track = this.jobTrack;
         if (running != null && !running.isDone() && track != null && !this.wanted.getAsBoolean()) {
            this.generation.incrementAndGet();
            this.stopLoading();
            if (this.parked == null) {
               this.parked = track;
            }

            this.anyParked = true;
            this.loadedUrl = "\u0000";
         }
      }
   }

   private void parkAgain(Track track, long gen) {
      synchronized (this.accept) {
         if (this.generation.get() == gen && this.parked == null) {
            this.parked = track;
            this.anyParked = true;
            this.loadedUrl = "\u0000";
         }
      }
   }

   private void dropForParked(Track track) {
      String url = track.artUrl();
      String song = track.title() + "\n" + track.artist();
      if (url.equals(this.loadedUrl)) {
         this.loadedSong = song;
      } else if (!song.equals(this.loadedSong) || url.isEmpty()) {
         this.loadedUrl = "";
         this.songStartGen = this.generation.incrementAndGet();
         this.color = 11893759;
         this.stopLoading();
      }
   }

   private void stopLoading() {
      Future<?> previous = this.job;
      this.job = null;
      this.jobTrack = null;
      if (previous != null) {
         previous.cancel(true);
      }

      Future<?> oldRetry = this.retry;
      this.retry = null;
      if (oldRetry != null) {
         oldRetry.cancel(false);
      }

      AlbumArt.Pending stale = this.pending.getAndSet(null);
      if (stale != null) {
         stale.image().close();
      }
   }

   private void show(Track track) {
      String url = track.artUrl();
      String song = track.title() + "\n" + track.artist();
      if (url.equals(this.loadedUrl)) {
         this.loadedSong = song;
      } else {
         this.loadedUrl = url;
         boolean newSong = !song.equals(this.loadedSong);
         this.loadedSong = song;
         boolean keepOnFail = !newSong && !url.isEmpty();
         synchronized (this.accept) {
            long gen = this.generation.incrementAndGet();
            if (newSong || url.isEmpty()) {
               this.songStartGen = gen;
            }

            if (newSong || url.isEmpty()) {
               this.color = 11893759;
            }

            this.stopLoading();
            if (!url.isEmpty()) {
               this.job = this.executor.submit(this.task(track, url, gen, 0, keepOnFail));
               this.jobTrack = track;
            }
         }
      }
   }

   private Runnable task(Track track, String url, long gen, int failures, boolean keepOnFail) {
      return () -> {
         if (!this.wanted.getAsBoolean()) {
            this.parkAgain(track, gen);
         } else {
            try {
               BufferedImage image = this.fetcher.read(url);
               if (this.generation.get() != gen) {
                  return;
               }

               if (image == null) {
                  if (keepOnFail) {
                     LOG.debug("Corrected album art {} not usable, keeping the current cover", url);
                  }

                  synchronized (this.accept) {
                     if (this.generation.get() == gen && !keepOnFail) {
                        this.color = colorFor(null);
                     }

                     return;
                  }
               }

               int picked = colorFor(image);
               NativeImage scaled = this.toImage.apply(image);
               AlbumArt.Pending old;
               synchronized (this.accept) {
                  if (this.generation.get() != gen) {
                     scaled.close();
                     return;
                  }

                  this.color = picked;
                  old = this.pending.getAndSet(new AlbumArt.Pending(scaled, gen));
               }

               if (old != null) {
                  old.image().close();
               }

               if (this.generation.get() != gen) {
                  AlbumArt.Pending mine = this.pending.getAndSet(null);
                  if (mine != null) {
                     mine.image().close();
                  }
               }
            } catch (OutOfMemoryError | Exception var17) {
               Throwable e = var17;
               LOG.debug("Couldn't load album art {}: {}", url, var17.toString());
               synchronized (this.accept) {
                  if (this.generation.get() == gen) {
                     if (!keepOnFail) {
                        this.color = 11893759;
                     }

                     if (e instanceof Exception && failures < 30 && CoverRetry.temporary(e)) {
                        this.retryLater(track, url, gen, failures + 1, keepOnFail);
                     }
                  }
               }
            }
         }
      };
   }

   private void retryLater(Track track, String url, long gen, int failures, boolean keepOnFail) {
      Future<?> old = this.retry;
      if (old != null) {
         old.cancel(false);
      }

      this.retry = this.scheduler.schedule(() -> {
         synchronized (this.accept) {
            if (this.generation.get() == gen) {
               this.retry = null;
               this.job = this.executor.submit(this.task(track, url, gen, failures, keepOnFail));
               this.jobTrack = track;
            }
         }
      }, CoverRetry.delayMs(failures));
   }

   @Nullable
   AlbumArt.Pending takeIfCurrent() {
      AlbumArt.Pending taken = this.pending.getAndSet(null);
      if (taken != null && !isCurrent(taken.gen(), this.generation.get())) {
         this.closeStale.accept(taken.image());
         return null;
      } else {
         return taken;
      }
   }

   void offer(NativeImage image, long gen) {
      AlbumArt.Pending old = this.pending.getAndSet(new AlbumArt.Pending(image, gen));
      if (old != null) {
         old.image().close();
      }
   }

   public void upload() {
      AlbumArt.Pending taken = this.takeIfCurrent();
      if (taken != null) {
         NativeImage image = taken.image();
         Minecraft mc = Minecraft.getInstance();
         if (this.texture == null) {
            this.texture = new DynamicTexture(() -> "SkyLyrics album art", image) {
               {
                  Objects.requireNonNull(AlbumArt.this);
                  this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
               }
            };
            mc.getTextureManager().register(TEXTURE, this.texture);
         } else {
            this.texture.setPixels(image);
            this.texture.upload();
         }

         this.markUploaded(taken.gen());
      }
   }

   @Nullable
   private BufferedImage read(String url) throws Exception {
      Path path = fileUrlPath(url);
      if (path != null) {
         if (Files.isRegularFile(path) && CoverCache.acceptable(Files.size(path))) {
            BufferedImage var13;
            try (InputStream in = Files.newInputStream(path)) {
               var13 = decode(CoverCache.readCapped(in, 8388608));
            }

            return var13;
         } else {
            return null;
         }
      } else if (!url.startsWith("http://") && !url.startsWith("https://")) {
         return null;
      } else {
         HttpResponse<InputStream> response = Net.getFollowing(this.http(), URI.create(url), Duration.ofSeconds(10L));

         Object bytes;
         try (InputStream in = response.body()) {
            if (CoverRetry.temporaryStatus(response.statusCode())) {
               throw new CoverRetry.TemporaryFailure("Cover server answered " + response.statusCode(), null);
            }

            Net.closeAfter(in, Duration.ofSeconds(20L));
            if (response.statusCode() / 100 == 2 && CoverCache.acceptable(response.headers().firstValueAsLong("Content-Length").orElse(-1L))) {
               try {
                  bytes = CoverCache.readCapped(in, 8388608);
               } catch (IOException var9) {
                  throw new CoverRetry.TemporaryFailure("Cover download broke off", var9);
               }

               return decode(bytes);
            }

            bytes = null;
         }

         return (BufferedImage)bytes;
      }
   }

   @Nullable
   static Path fileUrlPath(@Nullable String url) {
      if (url == null) {
         return null;
      } else {
         try {
            URI uri = URI.create(url);
            if ("file".equalsIgnoreCase(uri.getScheme())) {
               String authority = uri.getRawAuthority();
               if (authority != null && DRIVE.matcher(authority).matches()) {
                  String text = fileUrlString(url);

                  try {
                     return text == null ? null : safe(Path.of(text));
                  } catch (InvalidPathException var6) {
                     return null;
                  }
               }

               if (authority != null && !authority.isEmpty() && !authority.equalsIgnoreCase("localhost")) {
                  return null;
               }

               if (authority == null || authority.isEmpty()) {
                  String raw = uri.getPath();
                  if (raw != null && !uncLike(raw)) {
                     return safe(Path.of(uri));
                  }

                  return null;
               }
            }
         } catch (RuntimeException var7) {
         }

         String decoded = fileUrlString(url);
         if (decoded == null) {
            return null;
         } else {
            try {
               return safe(Path.of(decoded));
            } catch (InvalidPathException var5) {
               return null;
            }
         }
      }
   }

   private static boolean uncLike(String path) {
      return path.length() >= 2 && (path.charAt(0) == '/' || path.charAt(0) == '\\') && (path.charAt(1) == '/' || path.charAt(1) == '\\');
   }

   @Nullable
   private static Path safe(Path path) {
      String text = path.toString();
      return path.isAbsolute() && !text.startsWith("\\\\") && !text.startsWith("//") ? path : null;
   }

   @Nullable
   static String fileUrlString(@Nullable String url) {
      if (url != null && url.length() >= 6 && url.regionMatches(true, 0, "file:", 0, 5)) {
         String rest = url.substring(5);
         if (rest.startsWith("//")) {
            int slash = rest.indexOf(47, 2);
            if (slash < 0) {
               return null;
            }

            String host = rest.substring(2, slash);
            if (DRIVE.matcher(host).matches()) {
               rest = "/" + host + rest.substring(slash);
            } else {
               if (!host.isEmpty() && !host.equalsIgnoreCase("localhost")) {
                  return null;
               }

               rest = rest.substring(slash);
            }
         }

         if (!rest.startsWith("/")) {
            return null;
         } else {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            int i = 0;

            while (i < rest.length()) {
               int cp = rest.codePointAt(i);
               if (cp == 37 && i + 2 < rest.length() && Character.digit(rest.charAt(i + 1), 16) >= 0 && Character.digit(rest.charAt(i + 2), 16) >= 0) {
                  bytes.write(Character.digit(rest.charAt(i + 1), 16) * 16 + Character.digit(rest.charAt(i + 2), 16));
                  i += 3;
               } else {
                  byte[] b = new String(Character.toChars(cp)).getBytes(StandardCharsets.UTF_8);
                  bytes.write(b, 0, b.length);
                  i += Character.charCount(cp);
               }
            }

            String decoded = bytes.toString(StandardCharsets.UTF_8);
            if (decoded.indexOf(0) >= 0) {
               return null;
            } else if (uncLike(decoded)) {
               return null;
            } else {
               if (decoded.length() >= 3
                  && decoded.charAt(0) == '/'
                  && Character.isLetter(decoded.charAt(1))
                  && decoded.charAt(1) < 128
                  && decoded.charAt(2) == ':') {
                  decoded = decoded.substring(1);
               }

               return decoded;
            }
         }
      } else {
         return null;
      }
   }

   @Nullable
   static BufferedImage decode(@Nullable byte[] bytes) throws IOException {
      return bytes != null && CoverCache.dimensionsOk(bytes) ? CoverCache.decodeSmall(bytes, 64) : null;
   }

   static NativeImage shrink(BufferedImage src, int size, float radius) {
      int side = Math.min(src.getWidth(), src.getHeight());
      int x0 = (src.getWidth() - side) / 2;
      int y0 = (src.getHeight() - side) / 2;
      NativeImage out = new NativeImage(size, size, false);

      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            int sx0 = x0 + x * side / size;
            int sx1 = Math.max(sx0 + 1, x0 + (x + 1) * side / size);
            int sy0 = y0 + y * side / size;
            int sy1 = Math.max(sy0 + 1, y0 + (y + 1) * side / size);
            long r = 0L;
            long g = 0L;
            long b = 0L;
            long n = 0L;

            for (int sy = sy0; sy < sy1; sy += Math.max(1, (sy1 - sy0) / 4)) {
               for (int sx = sx0; sx < sx1; sx += Math.max(1, (sx1 - sx0) / 4)) {
                  int p = src.getRGB(sx, sy);
                  r += (long)(p >> 16 & 0xFF);
                  g += (long)(p >> 8 & 0xFF);
                  b += (long)(p & 0xFF);
                  n++;
               }
            }

            int a = Math.round(255.0F * cornerAlpha(x, y, size, radius));
            out.setPixel(x, y, a << 24 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n));
         }
      }

      return out;
   }

   static float cornerAlpha(int x, int y, int size, float radius) {
      float cx = Math.clamp((float)x + 0.5F, radius, (float)size - radius);
      float cy = Math.clamp((float)y + 0.5F, radius, (float)size - radius);
      float dx = (float)x + 0.5F - cx;
      float dy = (float)y + 0.5F - cy;
      return Math.clamp(radius - (float)Math.sqrt((double)(dx * dx + dy * dy)) + 0.5F, 0.0F, 1.0F);
   }

   static int colorFor(@Nullable BufferedImage image) {
      return image == null ? 11893759 : pickColor(image);
   }

   static int pickColor(BufferedImage image) {
      int buckets = 24;
      double[] weight = new double[buckets];
      double[] satSum = new double[buckets];
      int stepX = Math.max(1, image.getWidth() / 48);
      int stepY = Math.max(1, image.getHeight() / 48);
      float[] hsb = new float[3];

      for (int y = 0; y < image.getHeight(); y += stepY) {
         for (int x = 0; x < image.getWidth(); x += stepX) {
            int p = image.getRGB(x, y);
            if (p >>> 24 >= 32) {
               Color.RGBtoHSB(p >> 16 & 0xFF, p >> 8 & 0xFF, p & 0xFF, hsb);
               float sat = hsb[1];
               float bri = hsb[2];
               if (!(sat < 0.25F) && !(bri < 0.2F)) {
                  int bucket = Math.min(buckets - 1, (int)(hsb[0] * (float)buckets));
                  double w = (double)(sat * bri);
                  weight[bucket] += w;
                  satSum[bucket] += (double)sat * w;
               }
            }
         }
      }

      int best = -1;
      double bestWeight = 0.0;

      for (int i = 0; i < buckets; i++) {
         double w = weight[i] + 0.5 * (weight[(i + 1) % buckets] + weight[(i + buckets - 1) % buckets]);
         if (w > bestWeight) {
            bestWeight = w;
            best = i;
         }
      }

      if (best >= 0 && !(weight[best] < 1.5)) {
         float hue = ((float)best + 0.5F) / (float)buckets;
         float sat = (float)Math.max(0.55, Math.min(0.85, satSum[best] / weight[best]));
         return Color.HSBtoRGB(hue, sat, 1.0F) & 16777215;
      } else {
         return 11893759;
      }
   }

   public void close() {
      this.executor.shutdownNow();
      AlbumArt.Pending image = this.pending.getAndSet(null);
      if (image != null) {
         image.image().close();
      }
   }

   interface Fetcher {
      @Nullable
      BufferedImage read(String var1) throws Exception;
   }

   static record Pending(NativeImage image, long gen) {
   }

   interface Scheduler {
      Future<?> schedule(Runnable var1, long var2);
   }
}
