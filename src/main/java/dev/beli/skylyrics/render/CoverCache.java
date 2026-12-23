package dev.beli.skylyrics.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.beli.skylyrics.util.Net;
import dev.beli.skylyrics.util.SafeFile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CoverCache {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   public static final int SIZE = 128;
   private static final float CORNER = 11.428572F;
   private static final int KEEP = 96;
   private static final int THREADS = 4;
   private static final int UPLOADS_PER_FRAME = 4;
   private static final int MAX_WAITING = 48;
   private static final int DISK_FILES = 600;
   private static final long FADE_NS = 250000000L;
   private static final long BODY_TIMEOUT_S = 20L;
   static final long RETRY_NS = 120000000000L;
   static final int MAX_FAILURES = 3;
   private final Path dir;
   private final CoverCache.Reader reader;
   @Nullable
   private volatile HttpClient httpClient;
   private final LinkedHashMap<String, CoverCache.Cover> covers = new LinkedHashMap<>(16, 0.75F, true);
   private final LinkedBlockingDeque<CoverCache.Cover> waiting = new LinkedBlockingDeque<>();
   private final ConcurrentLinkedQueue<CoverCache.Cover> ready = new ConcurrentLinkedQueue<>();
   private final List<Thread> threads = new ArrayList<>();
   private int made;
   private final ArrayDeque<Identifier> freeIds = new ArrayDeque<>();
   CoverCache.Textures textures = new CoverCache.GameTextures();
   Function<BufferedImage, NativeImage> toImage = image -> AlbumArt.shrink(image, 128, 11.428572F);
   static final int MAX_BYTES = 8388608;
   private static final int MAX_SIDE = 4096;
   private static final Set<String> FORMATS = Set.of("png", "jpeg", "jpg", "gif", "bmp");
   static final int MAX_PASSES = 32;
   static final int SHRINK_OVER_BYTES = 204800;
   private static final AtomicInteger SAVES = new AtomicInteger();
   private static final long AHEAD_SLACK_MS = 86400000L;

   public static boolean retryDue(long failedAt, long now) {
      return failedAt != 0L && now - failedAt >= 120000000000L;
   }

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

   public CoverCache(Path dir) {
      this.dir = dir;
      this.reader = this::read;
   }

   CoverCache(Path dir, CoverCache.Reader reader) {
      this.dir = dir;
      this.reader = reader;
   }

   @Nullable
   public CoverCache.Cover get(String url) {
      return this.get(url, System.nanoTime());
   }

   @Nullable
   CoverCache.Cover get(String url, long now) {
      if (!url.startsWith("https://") && !url.startsWith("http://")) {
         return null;
      } else {
         CoverCache.Cover cover = this.covers.get(url);
         if (cover == null) {
            cover = new CoverCache.Cover(url);
            this.covers.put(url, cover);
            this.start();
            this.waiting.offerFirst(cover);

            while (this.waiting.size() > 48) {
               CoverCache.Cover old = this.waiting.pollLast();
               if (old != null) {
                  old.dropped = true;
                  this.covers.remove(old.url, old);
               }
            }

            this.trim();
         }

         if (!cover.uploaded && cover.image == null && cover.failures < 3 && retryDue(cover.failedAt, now)) {
            cover.failedAt = 0L;
            this.waiting.offerFirst(cover);
         }

         return cover.uploaded ? cover : null;
      }
   }

   public void upload() {
      for (int i = 0; i < 4; i++) {
         CoverCache.Cover cover = this.ready.poll();
         if (cover == null) {
            return;
         }

         NativeImage image = cover.image;
         cover.image = null;
         if (image != null) {
            if (cover.dropped) {
               image.close();
            } else {
               Identifier id = this.freeIds.pollFirst();
               if (id == null) {
                  id = Identifier.fromNamespaceAndPath("skylyrics", "dynamic/cover/" + this.made++);
               }

               this.textures.register(id, image);
               cover.id = id;
               cover.uploaded = true;
               cover.shownAt = System.nanoTime();
            }
         }
      }
   }

   private void trim() {
      Iterator<Entry<String, CoverCache.Cover>> it = this.covers.entrySet().iterator();

      while (this.covers.size() > 96 && it.hasNext()) {
         CoverCache.Cover cover = it.next().getValue();
         it.remove();
         this.forget(cover);
      }
   }

   private void forget(CoverCache.Cover cover) {
      cover.dropped = true;
      if (cover.uploaded) {
         cover.uploaded = false;
         this.textures.release(cover.id);
         this.freeIds.add(cover.id);
      }
   }

   private void start() {
      if (this.threads.isEmpty()) {
         for (int i = 0; i < 4; i++) {
            boolean first = i == 0;
            Thread t = new Thread(() -> {
               if (first) {
                  this.tidyDisk();
               }

               this.work();
            }, "SkyLyrics covers " + (i + 1));
            t.setDaemon(true);
            t.start();
            this.threads.add(t);
         }
      }
   }

   private void work() {
      try {
         while (true) {
            CoverCache.Cover cover = this.waiting.takeFirst();
            if (!cover.dropped) {
               this.load(cover);
            }
         }
      } catch (InterruptedException var2) {
      }
   }

   private void load(CoverCache.Cover cover) {
      try {
         BufferedImage image = this.reader.read(cover.url);
         if (cover.dropped) {
            return;
         }

         if (image == null) {
            fail(cover);
            return;
         }

         cover.color = AlbumArt.pickColor(image);
         cover.image = this.toImage.apply(image);
         this.ready.add(cover);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      } catch (IOException var4) {
         if (var4 instanceof IIOException || var4 instanceof CoverCache.Refused) {
            fail(cover);
            LOG.debug("Couldn't {} cover {}: {}", new Object[]{var4 instanceof CoverCache.Refused ? "load" : "decode", cover.url, var4.toString()});
            return;
         }

         cover.failedAt = Math.max(1L, System.nanoTime());
         LOG.debug("Couldn't load cover {}: {}", cover.url, var4.toString());
      } catch (Throwable var5) {
         fail(cover);
         LOG.debug("Couldn't load cover {}: {}", cover.url, var5.toString());
      }
   }

   private static void fail(CoverCache.Cover cover) {
      cover.failures++;
      cover.failedAt = Math.max(1L, System.nanoTime());
   }

   static boolean acceptable(long contentLength) {
      return contentLength <= 8388608L;
   }

   @Nullable
   static byte[] readCapped(InputStream in, int max) throws IOException {
      byte[] bytes = in.readNBytes(max + 1);
      return bytes.length > max ? null : bytes;
   }

   static boolean sizeOk(int width, int height) {
      return width > 0 && height > 0 && width <= 4096 && height <= 4096;
   }

   @Nullable
   private static ImageReader coverReader(ImageInputStream in) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
      if (!readers.hasNext()) {
         return null;
      } else {
         ImageReader reader = readers.next();

         try {
            String format = reader.getFormatName().toLowerCase(Locale.ROOT);
            if (FORMATS.contains(format) && (!"bmp".equals(format) || !holdsAnotherPicture(in))) {
               return reader;
            }
         } catch (RuntimeException | IOException var4) {
         }

         reader.dispose();
         return null;
      }
   }

   private static boolean holdsAnotherPicture(ImageInputStream in) throws IOException {
      byte[] head = new byte[34];
      in.mark();

      try {
         int got = 0;

         int n;
         while (got < head.length && (n = in.read(head, got, head.length - got)) > 0) {
            got += n;
         }

         if (got < head.length) {
            return false;
         }
      } finally {
         in.reset();
      }

      ByteBuffer b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
      long var9 = (long)b.getInt(14) & 4294967295L;
      int compression = b.getInt(30);
      return var9 >= 20L && (compression == 4 || compression == 5);
   }

   private static ImageReadParam limited(ImageReader reader) {
      ImageReadParam param = reader.getDefaultReadParam();
      param.setSourceProgressivePasses(0, 32);
      return param;
   }

   @Nullable
   static BufferedImage decodeSmall(byte[] bytes, int target) throws IOException {
      try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
         ImageReader reader = coverReader(in);
         if (reader == null) {
            return null;
         }

         try {
            reader.setInput(in, true, true);
            int step = subsampling(reader.getWidth(0), reader.getHeight(0), target);
            ImageReadParam param = limited(reader);
            param.setSourceSubsampling(step, step, 0, 0);
            BufferedImage image = reader.read(0, param);
            if (image != null) {
               return image;
            }
         } catch (RuntimeException | IOException var28) {
            LOG.debug("Subsampled cover decode failed, reading whole", var28);
         } finally {
            reader.dispose();
         }
      }

      BufferedImage var33;
      try (MemoryCacheImageInputStream var31 = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
         ImageReader reader = coverReader(var31);
         if (reader == null) {
            return null;
         }

         try {
            reader.setInput(var31, true, true);
            var33 = reader.read(0, limited(reader));
         } finally {
            reader.dispose();
         }
      }

      return var33;
   }

   static int subsampling(int width, int height, int target) {
      int longer = Math.max(width, height);
      int shorter = Math.min(width, height);
      if (longer <= 4 * target) {
         return 1;
      } else {
         int step = (longer + 4 * target - 1) / (4 * target);
         return Math.max(1, Math.min(step, shorter / target));
      }
   }

   static boolean dimensionsOk(byte[] bytes) {
      try {
         boolean var3;
         try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            ImageReader reader = coverReader(in);
            if (reader == null) {
               return false;
            }

            try {
               reader.setInput(in, true, true);
               var3 = sizeOk(reader.getWidth(0), reader.getHeight(0));
            } finally {
               reader.dispose();
            }
         }

         return var3;
      } catch (RuntimeException | IOException var12) {
         return false;
      }
   }

   static boolean countsAsFailure(int status) {
      return !CoverRetry.temporaryStatus(status);
   }

   @Nullable
   private BufferedImage read(String url) throws Exception {
      Path file = this.dir.resolve(fileName(url));
      BufferedImage cached = readCached(file);
      if (cached != null) {
         return cached;
      } else {
         HttpResponse<InputStream> response;
         try {
            response = Net.getFollowing(this.http(), URI.create(url), Duration.ofSeconds(10L));
         } catch (IOException var12) {
            if (CoverRetry.temporary(var12)) {
               throw var12;
            }

            throw new CoverCache.Refused(var12);
         }

         byte[] bytes;
         label84: {
            Object var8;
            try (InputStream body = response.body()) {
               Net.closeAfter(body, Duration.ofSeconds(20L));
               int status = response.statusCode();
               if (status / 100 != 2 && !countsAsFailure(status)) {
                  throw new IOException("HTTP " + status);
               }

               if (status / 100 == 2 && acceptable(response.headers().firstValueAsLong("Content-Length").orElse(-1L))) {
                  bytes = readCapped(body, 8388608);
                  break label84;
               }

               var8 = null;
            }

            return (BufferedImage)var8;
         }

         if (bytes != null && dimensionsOk(bytes)) {
            BufferedImage image;
            try {
               image = decodeSmall(bytes, 128);
            } catch (IIOException var10) {
               throw var10;
            } catch (IOException var11) {
               throw new IIOException("Cover won't decode", var11);
            }

            if (image != null) {
               cache(this.dir, file, image);
            }

            return image;
         } else {
            return null;
         }
      }
   }

   static void cache(Path dir, Path file, BufferedImage image) {
      byte[] small;
      try {
         small = encodeSmall(image);
      } catch (RuntimeException | IOException var5) {
         LOG.debug("Could not encode cover {} for the cache", file, var5);
         return;
      }

      store(dir, file, small);
   }

   static byte[] encodeSmall(BufferedImage src) throws IOException {
      int side = Math.min(src.getWidth(), src.getHeight());
      int x0 = (src.getWidth() - side) / 2;
      int y0 = (src.getHeight() - side) / 2;
      int size = Math.min(side, 128);
      BufferedImage out = new BufferedImage(size, size, 1);

      for (int y = 0; y < size; y++) {
         int sy0 = y0 + y * side / size;
         int sy1 = Math.max(sy0 + 1, y0 + (y + 1) * side / size);

         for (int x = 0; x < size; x++) {
            int sx0 = x0 + x * side / size;
            int sx1 = Math.max(sx0 + 1, x0 + (x + 1) * side / size);
            long r = 0L;
            long g = 0L;
            long b = 0L;
            long n = 0L;

            for (int sy = sy0; sy < sy1; sy++) {
               for (int sx = sx0; sx < sx1; sx++) {
                  int p = src.getRGB(sx, sy);
                  r += (long)(p >> 16 & 0xFF);
                  g += (long)(p >> 8 & 0xFF);
                  b += (long)(p & 0xFF);
                  n++;
               }
            }

            out.setRGB(x, y, (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n));
         }
      }

      ByteArrayOutputStream bytes = new ByteArrayOutputStream();

      try (ImageOutputStream stream = new MemoryCacheImageOutputStream(bytes)) {
         if (!ImageIO.write(out, "png", stream)) {
            throw new IOException("no PNG writer");
         }
      }

      return bytes.toByteArray();
   }

   @Nullable
   static BufferedImage readCached(Path file) {
      if (!Files.isRegularFile(file)) {
         return null;
      } else {
         byte[] bytes;
         try {
            bytes = Files.readAllBytes(file);
         } catch (IOException var4) {
            LOG.debug("Cached cover {} can't be read now", file, var4);
            return null;
         }

         try {
            BufferedImage image = dimensionsOk(bytes) ? decodeSmall(bytes, 128) : null;
            if (image != null) {
               file.toFile().setLastModified(System.currentTimeMillis());
               if (bytes.length > 204800 && file.getParent() != null) {
                  cache(file.getParent(), file, image);
               }

               return image;
            }
         } catch (RuntimeException | IOException var3) {
            LOG.debug("Cached cover {} is damaged", file, var3);
         }

         file.toFile().delete();
         return null;
      }
   }

   static void store(Path dir, Path file, byte[] bytes) {
      store(dir, file, bytes, (x$0, x$1) -> Files.write(x$0, x$1), 600);
   }

   static void store(Path dir, Path file, byte[] bytes, CoverCache.Writer writer) {
      store(dir, file, bytes, writer, 600);
   }

   static void store(Path dir, Path file, byte[] bytes, CoverCache.Writer writer, int keep) {
      Path temp = null;

      try {
         Files.createDirectories(dir);
         temp = Files.createTempFile(dir, "cover", ".part");
         writer.write(temp, bytes);
         SafeFile.replace(temp, file);
         temp = null;
      } catch (RuntimeException | IOException var15) {
         LOG.debug("Could not cache cover {}", file, var15);
      } finally {
         if (temp != null) {
            try {
               Files.deleteIfExists(temp);
            } catch (RuntimeException | IOException var14) {
            }
         }
      }

      if (SAVES.incrementAndGet() % Math.max(1, keep / 10) == 0) {
         tidy(dir.toFile().listFiles(), keep);
      }
   }

   private void tidyDisk() {
      tidy(this.dir.toFile().listFiles(), 600);
   }

   static void tidy(@Nullable File[] files, int keep) {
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

   static String fileName(String url) {
      try {
         byte[] hash = MessageDigest.getInstance("SHA-1").digest(url.getBytes(StandardCharsets.UTF_8));
         return HexFormat.of().formatHex(hash) + ".img";
      } catch (NoSuchAlgorithmException var2) {
         throw new IllegalStateException(var2);
      }
   }

   public void close() {
      this.threads.forEach(Thread::interrupt);

      CoverCache.Cover cover;
      while ((cover = this.ready.poll()) != null) {
         NativeImage image = cover.image;
         if (image != null) {
            image.close();
         }
      }
   }

   public static final class Cover {
      private final String url;
      @Nullable
      private Identifier id;
      @Nullable
      private volatile NativeImage image;
      private volatile boolean dropped;
      private volatile int color = 11893759;
      private volatile long failedAt;
      private volatile int failures;
      private boolean uploaded;
      private long shownAt;

      private Cover(String url) {
         this.url = url;
      }

      public Identifier id() {
         return this.id;
      }

      public int color() {
         return this.color;
      }

      public float shown(long now) {
         return Math.clamp((float)(now - this.shownAt) / 2.5E8F, 0.0F, 1.0F);
      }
   }

   private static final class GameTextures implements CoverCache.Textures {
      @Override
      public void register(Identifier id, NativeImage image) {
         DynamicTexture texture = new DynamicTexture(() -> "SkyLyrics cover", image) {
            {
               Objects.requireNonNull(GameTextures.this);
               this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            }
         };
         Minecraft.getInstance().getTextureManager().register(id, texture);
      }

      @Override
      public void release(Identifier id) {
         Minecraft.getInstance().getTextureManager().release(id);
      }
   }

   interface Reader {
      @Nullable
      BufferedImage read(String var1) throws Exception;
   }

   private static final class Refused extends IOException {
      Refused(IOException cause) {
         super(cause.getMessage(), cause);
      }
   }

   interface Textures {
      void register(Identifier var1, NativeImage var2);

      void release(Identifier var1);
   }

   interface Writer {
      void write(Path var1, byte[] var2) throws IOException;
   }
}
