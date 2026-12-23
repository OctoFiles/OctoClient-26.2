package dev.beli.skylyrics.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.Net;
import dev.beli.skylyrics.util.SafeFile;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Updater {
   private static final String REPO = "arbelonson-source/belis-skylyrics";
   private static final String LATEST = "https://api.github.com/repos/arbelonson-source/belis-skylyrics/releases/latest";
   private static final String DOWNLOAD_PREFIX = "https://github.com/arbelonson-source/belis-skylyrics/releases/download/";
   static final long MAX_DOWNLOAD = 20971520L;
   private static final int MAX_HOPS = 5;
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final Duration TIMEOUT = Duration.ofSeconds(10L);
   private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(60L);
   private static volatile Updater.Notice notice;
   private static volatile Language startLanguage;
   static final String QUILT_MODS_FOLDER = "loader.modsDir";
   static final String MODS_FOLDER = "fabric.modsFolder";
   static final String PACKWIZ_MANIFEST = "packwiz.json";
   private static final long MAX_PACKWIZ_MANIFEST = 4194304L;
   static final String CURSEFORGE_INSTANCE = "minecraftinstance.json";
   private static final long MAX_MANAGER_FILE = 16777216L;
   static final Updater.Disk DISK = new Updater.Disk() {
      @Override
      public void force(Path file) throws IOException {
         int failures = 0;

         while (true) {
            try {
               SafeFile.force(file);
               return;
            } catch (NoSuchFileException var6) {
               throw var6;
            } catch (IOException var7) {
               if (++failures >= 6) {
                  throw var7;
               }

               try {
                  Thread.sleep(25L << failures - 1);
               } catch (InterruptedException var5) {
                  Thread.currentThread().interrupt();
                  throw var7;
               }
            }
         }
      }

      @Override
      public void forceFolder(Path folder) {
         if (!SafeFile.forceFolder(folder)) {
            Updater.LOG.debug("The mods folder's names could not be forced to the disk; the system writes them soon by itself");
         }
      }
   };
   private static final int MAX_MOD_JSON = 262144;
   private static final int MAX_API_REPLY = 1048576;
   private static final Duration BODY_TIMEOUT = Duration.ofMinutes(5L);
   static final long LEFTOVER_AGE_MS = 86400000L;
   static final int MAX_SWAP_PATH = 250;
   private static final int STAGED_EXTRA = 24;

   private Updater() {
   }

   public static Updater.Notice takeNotice() {
      Language start = startLanguage;
      if (start != null && Language.getInstance() == start) {
         return null;
      } else {
         Updater.Notice n = notice;
         notice = null;
         return n;
      }
   }

   public static void start(SkyLyricsConfig.Updates mode, String runningVersion) {
      Language now = Language.getInstance();
      startLanguage = now instanceof ClientLanguage ? null : now;
      if (mode != SkyLyricsConfig.Updates.OFF) {
         Thread thread = new Thread(() -> quietly(() -> check(mode, runningVersion)), "SkyLyrics-update");
         thread.setDaemon(true);
         thread.start();
      }
   }

   static void quietly(Updater.Attempt attempt) {
      try {
         attempt.run();
      } catch (Exception var2) {
         LOG.info("Update check skipped: {}", LogText.of(var2));
      }
   }

   private static void check(SkyLyricsConfig.Updates mode, String runningVersion) throws Exception {
      String mcKey = UpdateCheck.mcKey(runningVersion);
      Path mods = real(modsFolder(FabricLoader.getInstance().getGameDir(), modsSetting(System::getProperty, onQuilt())));
      Path jar = ownJar(mods);
      if (mcKey != null) {
         if (jar != null) {
            long now = System.currentTimeMillis();
            cleanLeftovers(jar.getParent(), now);
            cleanLeftovers(Path.of(System.getProperty("java.io.tmpdir")), now);
         }

         HttpClient api = HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(Redirect.NEVER).build();
         HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).followRedirects(Redirect.NEVER).build();
         Path memory = FabricLoader.getInstance().getGameDir().resolve(".cache").resolve("skylyrics").resolve("update-refused.json");
         notice = look(
            mode,
            () -> fetchReply(api, "https://api.github.com/repos/arbelonson-source/belis-skylyrics/releases/latest", Updater::allowedApiRedirect),
            http,
            jar,
            mods,
            FabricLoader.getInstance().getGameDir(),
            runningVersion,
            mcKey,
            memory,
            Updater::running
         );
      }
   }

   static String fetchReply(HttpClient api, String url, Predicate<URI> redirectOk) throws IOException, InterruptedException {
      return fetchReply(api, url, redirectOk, REPLY_TIMEOUT);
   }

   static String fetchReply(HttpClient api, String url, Predicate<URI> redirectOk, Duration bodyLimit) throws IOException, InterruptedException {
      if (api.followRedirects() != Redirect.NEVER) {
         throw new IllegalArgumentException("the API client must not follow redirects by itself");
      } else {
         URI uri = URI.create(url);

         for (int hop = 0; hop <= 5; hop++) {
            HttpResponse<InputStream> response = api.send(
               request(uri.toString()).header("Accept", "application/vnd.github+json").build(), BodyHandlers.ofInputStream()
            );

            try (InputStream in = response.body()) {
               int status = response.statusCode();
               if (status != 301 && status != 302 && status != 303 && status != 307 && status != 308) {
                  if (status != 200) {
                     LOG.info("Update check got HTTP {}", status);
                     return null;
                  }

                  return readReply(Net.closeAfter(in, bodyLimit));
               }

               String location = response.headers().firstValue("Location").orElse(null);

               URI next;
               try {
                  next = location == null ? null : uri.resolve(location);
               } catch (IllegalArgumentException var13) {
                  next = null;
               }

               if (next == null || !redirectOk.test(next)) {
                  LOG.info("Update check refused a redirect to {}", next == null ? "nowhere" : next.getHost());
                  return null;
               }

               uri = next;
            }
         }

         LOG.info("Update check refused: too many redirects");
         return null;
      }
   }

   static boolean allowedApiRedirect(URI uri) {
      return allowedRedirect(uri)
         ? true
         : uri != null
            && "https".equalsIgnoreCase(uri.getScheme())
            && uri.getRawUserInfo() == null
            && (uri.getPort() == -1 || uri.getPort() == 443)
            && "api.github.com".equalsIgnoreCase(uri.getHost());
   }

   static String readReply(InputStream in) throws IOException {
      byte[] bytes = readCapped(in, 1048576);
      if (bytes == null) {
         LOG.info("Update check ignored a reply bigger than {} bytes", 1048576);
         return null;
      } else {
         return new String(bytes, StandardCharsets.UTF_8);
      }
   }

   static Updater.Notice look(
      SkyLyricsConfig.Updates mode,
      Updater.Latest latest,
      HttpClient http,
      Path jar,
      String runningVersion,
      String mcKey,
      Path memory,
      UnaryOperator<String> running
   ) throws Exception {
      return look(mode, latest, http, jar, jar == null ? null : jar.getParent(), runningVersion, mcKey, memory, running);
   }

   static Updater.Notice look(
      SkyLyricsConfig.Updates mode,
      Updater.Latest latest,
      HttpClient http,
      Path jar,
      Path mods,
      String runningVersion,
      String mcKey,
      Path memory,
      UnaryOperator<String> running
   ) throws Exception {
      return look(mode, latest, http, jar, mods, null, runningVersion, mcKey, memory, running);
   }

   static Updater.Notice look(
      SkyLyricsConfig.Updates mode,
      Updater.Latest latest,
      HttpClient http,
      Path jar,
      Path mods,
      Path gameDir,
      String runningVersion,
      String mcKey,
      Path memory,
      UnaryOperator<String> running
   ) throws Exception {
      if (mode != SkyLyricsConfig.Updates.OFF && mcKey != null) {
         String body = latest.get();
         UpdateCheck.Release release = body == null ? null : UpdateCheck.parse(body);
         if (release != null && UpdateCheck.compare(release.version(), runningVersion) > 0) {
            UpdateCheck.Asset asset = UpdateCheck.pick(release, mcKey);
            if (asset == null) {
               LOG.info("Release {} has no jar for Minecraft {}", release.version(), mcKey);
               return null;
            } else {
               if (jar == null && mode == SkyLyricsConfig.Updates.INSTALL) {
                  Path there = mods == null ? null : mods.resolve(asset.name());
                  if (there != null && there.getFileName().toString().equals(asset.name()) && alreadyIn(there, asset)) {
                     LOG.info("Update {} is already in the mods folder: another game sharing it installed it", release.version());
                     return new Updater.Notice(release.version(), true);
                  }

                  LOG.info("Update {} not installed: the mod's jar is not a plain file in the mods folder, telling the player instead", release.version());
                  mode = SkyLyricsConfig.Updates.NOTIFY;
               }

               if (jar != null && mode == SkyLyricsConfig.Updates.INSTALL && (packwizKeeps(jar, gameDir) || launcherKeeps(jar, gameDir))) {
                  LOG.info(
                     "Update {} not installed: the modpack's manager (packwiz, the CurseForge app, Prism) keeps {} and would put it back next to the new one, telling the player instead",
                     release.version(),
                     jar.getFileName()
                  );
                  mode = SkyLyricsConfig.Updates.NOTIFY;
               }

               return update(mode, http, jar, release, asset, memory, running);
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static Updater.Notice update(SkyLyricsConfig.Updates mode, HttpClient http, Path jar, UpdateCheck.Release release, UpdateCheck.Asset asset) {
      return update(mode, http, jar, release, asset, null, Updater::running);
   }

   static Updater.Notice update(
      SkyLyricsConfig.Updates mode, HttpClient http, Path jar, UpdateCheck.Release release, UpdateCheck.Asset asset, Path memory, UnaryOperator<String> running
   ) {
      boolean installed = false;
      if (mode == SkyLyricsConfig.Updates.INSTALL) {
         Refusal known = Refusal.read(memory);
         if (known != null && known.matches(asset, running)) {
            LOG.info("Update {} not downloaded again: it needs {}", release.version(), known.unmet().text());
            return new Updater.Notice(release.version(), false, known.unmet());
         }

         try {
            installed = install(http, jar, asset, running);
            Refusal.forget(memory);
         } catch (Updater.Incompatible var10) {
            LOG.info("Update {} not installed: it needs {}", release.version(), var10.unmet.text());
            Refusal.of(asset, running, var10.unmet).write(memory);
            return new Updater.Notice(release.version(), false, var10.unmet);
         } catch (InterruptedException var11) {
            Thread.currentThread().interrupt();
         } catch (Exception var12) {
            LOG.warn("Could not install the update, telling the player instead: {}", LogText.of(var12));
            Refusal.forget(memory);
         }
      }

      return new Updater.Notice(release.version(), installed);
   }

   private static Builder request(String url) {
      return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60L)).header("User-Agent", "belis-skylyrics-updater");
   }

   private static Path ownJar(Path mods) {
      ModContainer container = (ModContainer)FabricLoader.getInstance().getModContainer("skylyrics").orElse(null);
      return container == null ? null : ownJarFrom(mods, () -> container.getOrigin().getPaths());
   }

   static Path ownJarFrom(Path mods, Supplier<? extends Iterable<Path>> origin) {
      Iterable<Path> paths;
      try {
         paths = (Iterable<Path>)origin.get();
      } catch (RuntimeException var4) {
         LOG.info("Own jar not found, the origin gives no paths: {}", LogText.of(var4));
         return null;
      }

      return ownJar(mods, paths);
   }

   static String modsSetting(UnaryOperator<String> props, boolean quilt) {
      return props.apply(quilt ? "loader.modsDir" : "fabric.modsFolder");
   }

   static boolean onQuilt() {
      try {
         Class.forName("org.quiltmc.loader.api.QuiltLoader", false, Updater.class.getClassLoader());
         return true;
      } catch (LinkageError | ClassNotFoundException var1) {
         return false;
      }
   }

   static Path modsFolder(Path gameDir, String setting) {
      if (setting != null) {
         try {
            return Path.of(setting);
         } catch (InvalidPathException var3) {
         }
      }

      return gameDir.resolve("mods");
   }

   static boolean packwizKeeps(Path jar, Path gameDir) {
      Path mods = jar.getParent();
      Path up = mods == null ? null : mods.getParent();
      return up != null && packwizLists(jar, up) || gameDir != null && !gameDir.equals(up) && packwizLists(jar, gameDir);
   }

   static boolean packwizKeeps(Path jar) {
      return packwizKeeps(jar, null);
   }

   private static boolean packwizLists(Path jar, Path pack) {
      Path manifest = pack.resolve("packwiz.json");

      try {
         if (!Files.isRegularFile(manifest) || Files.size(manifest) > 4194304L) {
            return false;
         }

         JsonElement root = JsonParser.parseString(Files.readString(manifest, StandardCharsets.UTF_8));
         if (!root.isJsonObject() || !(root.getAsJsonObject().get("cachedFiles") instanceof JsonObject files)) {
            return false;
         }

         Path own = jar.toAbsolutePath().normalize();
         Path ownReal = real(jar);

         for (Entry<String, JsonElement> entry : files.entrySet()) {
            if (entry.getValue() instanceof JsonObject file) {
               String var15 = string(file, "cachedLocation");
               if (var15 instanceof String) {
                  String at = var15;

                  try {
                     Path listed = pack.resolve(at).toAbsolutePath().normalize();
                     if (listed.equals(own) || real(listed).equals(ownReal)) {
                        return true;
                     }
                  } catch (InvalidPathException var12) {
                  }
               }
            }
         }
      } catch (RuntimeException | IOException var13) {
         LOG.info("Could not read the modpack's {}: {}", "packwiz.json", LogText.of(var13));
      }

      return false;
   }

   static boolean launcherKeeps(Path jar, Path gameDir) {
      String name = jar.getFileName().toString();
      Path mods = jar.getParent();
      Path up = mods == null ? null : mods.getParent();

      for (Path dir : new Path[]{up, gameDir}) {
         if (dir != null && (curseforgeLists(dir, name) || prismLists(dir, name))) {
            return true;
         }
      }

      return false;
   }

   private static String readSmall(Path file) throws IOException {
      return Files.isRegularFile(file) && Files.size(file) <= 16777216L ? Files.readString(file, StandardCharsets.UTF_8) : null;
   }

   private static boolean curseforgeLists(Path instance, String name) {
      try {
         String text = readSmall(instance.resolve("minecraftinstance.json"));
         if (text != null && JsonParser.parseString(text) instanceof JsonObject root && root.get("installedAddons") instanceof JsonArray addons) {
            for (JsonElement addon : addons) {
               if (addon instanceof JsonObject a
                  && (name.equals(string(a, "fileNameOnDisk")) || a.get("installedFile") instanceof JsonObject f && name.equals(string(f, "fileNameOnDisk")))) {
                  return true;
               }
            }
         }
      } catch (RuntimeException | IOException var10) {
         LOG.info("Could not read the CurseForge app's {}: {}", "minecraftinstance.json", LogText.of(var10));
      }

      return false;
   }

   private static boolean prismLists(Path dir, String name) {
      for (Path instance : new Path[]{dir.getParent(), dir}) {
         try {
            String cfg = instance == null ? null : readSmall(instance.resolve("instance.cfg"));
            if (cfg != null && !cfg.lines().noneMatch(l -> l.strip().equalsIgnoreCase("ManagedPack=true"))) {
               String index = readSmall(instance.resolve("mrpack").resolve("modrinth.index.json"));
               if (index != null && JsonParser.parseString(index) instanceof JsonObject root) {
                  JsonElement var25 = root.get("files");
                  if (var25 instanceof JsonArray) {
                     for (JsonElement file : (JsonArray)var25) {
                        if (file instanceof JsonObject f) {
                           String var14 = string(f, "path");
                           if (var14 instanceof String && endsWithFile(var14, name)) {
                              return true;
                           }
                        }
                     }
                  }
               }

               for (String list : new String[]{"mrpack/overrides.txt", "mrpack/client-overrides.txt", "flame/overrides.txt"}) {
                  String text = readSmall(instance.resolve(list));
                  if (text != null && text.lines().anyMatch(l -> endsWithFile(l.strip(), name))) {
                     return true;
                  }
               }

               for (Path gameFolder : new Path[]{instance.resolve(".minecraft"), instance.resolve("minecraft"), dir}) {
                  Path index2 = gameFolder.resolve("mods").resolve(".index");
                  if (Files.isDirectory(index2)) {
                     try (DirectoryStream<Path> toml = Files.newDirectoryStream(index2, "*.pw.toml")) {
                        for (Path t : toml) {
                           String text = readSmall(t);
                           if (text != null && text.lines().anyMatch(l -> l.strip().matches("filename\\s*=\\s*\"" + Pattern.quote(name) + "\""))) {
                              return true;
                           }
                        }
                     }
                  }
               }
            }
         } catch (RuntimeException | IOException var20) {
            LOG.info("Could not read the Prism instance's pack files: {}", LogText.of(var20));
         }
      }

      return false;
   }

   private static boolean endsWithFile(String listed, String name) {
      String p = listed.replace('\\', '/');
      return p.startsWith("mods/") && p.endsWith("/" + name);
   }

   static Path ownJar(Path modsFolder, Iterable<Path> paths) {
      Path mods = real(modsFolder);

      for (Path path : paths) {
         Path p = real(path);
         if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".jar") && p.startsWith(mods)) {
            return p;
         }
      }

      return null;
   }

   private static Path real(Path path) {
      try {
         return path.toRealPath();
      } catch (RuntimeException | IOException var2) {
         return path.toAbsolutePath().normalize();
      }
   }

   static boolean install(HttpClient http, Path oldJar, UpdateCheck.Asset asset) throws Exception {
      return install(http, oldJar, asset, Updater::running);
   }

   static boolean install(HttpClient http, Path oldJar, UpdateCheck.Asset asset, UnaryOperator<String> running) throws Exception {
      return install(http, oldJar, asset, running, Files::move);
   }

   static boolean install(HttpClient http, Path oldJar, UpdateCheck.Asset asset, UnaryOperator<String> running, SafeFile.Mover mover) throws Exception {
      return install(http, oldJar, asset, running, mover, DISK);
   }

   static boolean alreadyIn(Path jar, UpdateCheck.Asset asset) {
      try {
         return Files.isRegularFile(jar) && valid(jar, asset.sha256(), expectedVersion(asset.name()));
      } catch (Exception var3) {
         return false;
      }
   }

   static boolean install(HttpClient http, Path oldJar, UpdateCheck.Asset asset, UnaryOperator<String> running, SafeFile.Mover mover, Updater.Disk disk) throws Exception {
      Path dir = oldJar.getParent();
      Path target = dir.resolve(asset.name());
      if (!target.getFileName().toString().equals(asset.name())) {
         return false;
      } else {
         boolean underNewName = target.equals(oldJar);
         if (!underNewName && Files.exists(target) && !Files.exists(oldJar) && alreadyIn(target, asset)) {
            LOG.info("Another game already installed {}", target.getFileName());
            return true;
         } else if (!allowedDownload(asset.url())) {
            LOG.warn("Update not downloaded: {} is not a release file of this mod", asset.url());
            return false;
         } else if (windows() && !swapPathsSafe(oldJar, target)) {
            LOG.info("Update not downloaded: the mods folder path has a character the swap cannot carry, or is too long");
            return false;
         } else {
            Path part = Files.createTempFile(dir, asset.name() + ".", ".part");

            boolean var11;
            try {
               if (!fetch(http, asset.url(), part, 20971520L, Updater::allowedRedirect)) {
                  Files.deleteIfExists(part);
                  return false;
               }

               if (!valid(part, asset.sha256(), expectedVersion(asset.name()))) {
                  LOG.warn("Downloaded update {} failed its check, discarding it", asset.name());
                  Files.deleteIfExists(part);
                  return false;
               }

               Needs.Unmet unmet = Needs.unmet(dependsOf(part), running);
               if (unmet != null) {
                  Files.deleteIfExists(part);
                  throw new Updater.Incompatible(unmet);
               }

               disk.force(part);
               if (!windows()) {
                  keepMode(!Files.exists(oldJar) && Files.exists(target) ? target : oldJar, part);
                  swap(mover, oldJar, part, target);
                  disk.forceFolder(dir);
                  LOG.info("Updated SkyLyrics: {} replaces {}", target.getFileName(), oldJar.getFileName());
                  return true;
               }

               var11 = installLater(oldJar, part, target);
            } finally {
               try {
                  Files.deleteIfExists(part);
               } catch (IOException var21) {
               }
            }

            return var11;
         }
      }
   }

   private static void swap(SafeFile.Mover mover, Path oldJar, Path part, Path target) throws IOException {
      if (!target.equals(oldJar)) {
         try {
            mover.move(oldJar, target, StandardCopyOption.ATOMIC_MOVE);
         } catch (NoSuchFileException var5) {
            if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS) && otherOwnJar(target)) {
               throw new IOException("another SkyLyrics jar took the old one's place: " + target.getFileName() + " not added");
            }
         }
      }

      mover.move(part, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   private static boolean otherOwnJar(Path target) {
      try {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(target.getParent(), "*.jar")) {
            for (Path f : files) {
               try {
                  if (!f.equals(target) && Files.isRegularFile(f) && valid(f, null, null)) {
                     return true;
                  }
               } catch (Exception var6) {
               }
            }
         }

         return false;
      } catch (RuntimeException | IOException var8) {
         return true;
      }
   }

   static byte[] readCapped(InputStream in, int max) throws IOException {
      byte[] bytes = in.readNBytes(max + 1);
      return bytes.length > max ? null : bytes;
   }

   private static void keepMode(Path oldJar, Path part) {
      try {
         if (part.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(part, Files.getPosixFilePermissions(oldJar));
         }
      } catch (RuntimeException | IOException var3) {
         LOG.info("Could not copy the old jar's permissions to the update: {}", LogText.of(var3));
      }
   }

   static boolean allowedDownload(String url) {
      if (url != null && url.startsWith("https://github.com/arbelonson-source/belis-skylyrics/releases/download/")) {
         try {
            URI uri = new URI(url);
            String path = uri.getPath();
            return allowedRedirect(uri)
               && "github.com".equalsIgnoreCase(uri.getHost())
               && path != null
               && path.startsWith("/arbelonson-source/belis-skylyrics/releases/download/")
               && !path.contains("..");
         } catch (URISyntaxException var3) {
            return false;
         }
      } else {
         return false;
      }
   }

   static boolean allowedRedirect(URI uri) {
      if (uri != null && "https".equalsIgnoreCase(uri.getScheme()) && uri.getRawUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443)) {
         String host = uri.getHost();
         if (host == null) {
            return false;
         } else {
            host = host.toLowerCase(Locale.ROOT);
            return host.equals("github.com") || host.endsWith(".githubusercontent.com");
         }
      } else {
         return false;
      }
   }

   static boolean fetch(HttpClient http, String url, Path file, long max, Predicate<URI> redirectOk) throws IOException, InterruptedException {
      return fetch(http, url, file, max, redirectOk, BODY_TIMEOUT);
   }

   static boolean fetch(HttpClient http, String url, Path file, long max, Predicate<URI> redirectOk, Duration bodyLimit) throws IOException, InterruptedException {
      if (http.followRedirects() != Redirect.NEVER) {
         throw new IllegalArgumentException("the download client must not follow redirects by itself");
      } else {
         URI uri = URI.create(url);

         for (int hop = 0; hop <= 5; hop++) {
            HttpResponse<InputStream> response = http.send(request(uri.toString()).build(), BodyHandlers.ofInputStream());

            try (InputStream body = response.body()) {
               int status = response.statusCode();
               if (status != 301 && status != 302 && status != 303 && status != 307 && status != 308) {
                  if (status != 200) {
                     LOG.info("Update download got HTTP {}", status);
                     return false;
                  }

                  if (response.headers().firstValueAsLong("Content-Length").orElse(-1L) > max) {
                     LOG.warn("Update download refused: it announces more than {} bytes", max);
                     return false;
                  }

                  Net.closeAfter(body, bodyLimit);
                  if (!copyCapped(body, file, max)) {
                     LOG.warn("Update download refused: it is bigger than {} bytes", max);
                     return false;
                  }

                  return true;
               }

               String location = response.headers().firstValue("Location").orElse(null);

               URI next;
               try {
                  next = location == null ? null : uri.resolve(location);
               } catch (IllegalArgumentException var16) {
                  next = null;
               }

               if (next == null || !redirectOk.test(next)) {
                  LOG.warn("Update download refused a redirect to {}", next == null ? "nowhere" : next.getHost());
                  return false;
               }

               uri = next;
            }
         }

         LOG.warn("Update download refused: too many redirects");
         return false;
      }
   }

   static boolean copyCapped(InputStream in, Path file, long max) throws IOException {
      long total = 0L;
      boolean ok = false;

      int n;
      try (OutputStream out = Files.newOutputStream(file)) {
         byte[] buffer = new byte[65536];

         while ((n = in.read(buffer)) > 0) {
            total += (long)n;
            if (total > max) {
               return false;
            }

            out.write(buffer, 0, n);
         }

         ok = true;
         n = 1;
      } finally {
         if (!ok) {
            Files.deleteIfExists(file);
         }
      }

      return (boolean)n;
   }

   static String expectedVersion(String assetName) {
      String prefix = "belis-skylyrics-";
      return assetName.startsWith(prefix) && assetName.endsWith(".jar") ? assetName.substring(prefix.length(), assetName.length() - 4) : null;
   }

   static boolean valid(Path file, String sha256, String expectedVersion) throws Exception {
      if (sha256 != null) {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");

         try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[65536];

            int n;
            while ((n = in.read(buffer)) > 0) {
               digest.update(buffer, 0, n);
            }
         }

         if (!HexFormat.of().formatHex(digest.digest()).equals(sha256)) {
            return false;
         }
      }

      try (ZipFile zip = new ZipFile(file.toFile())) {
         ZipEntry entry = zip.getEntry("fabric.mod.json");
         if (entry == null) {
            return false;
         } else {
            try (InputStream in = zip.getInputStream(entry)) {
               byte[] bytes = readCapped(in, 262144);
               if (bytes == null) {
                  LOG.info("Downloaded update's fabric.mod.json is bigger than {} bytes", 262144);
                  return false;
               } else {
                  if (JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)) instanceof JsonObject json) {
                     return "skylyrics".equals(string(json, "id")) && (expectedVersion == null || expectedVersion.equals(string(json, "version")));
                  }

                  return false;
               }
            }
         }
      }
   }

   static JsonObject dependsOf(Path file) throws IOException {
      JsonObject var12;
      try (ZipFile zip = new ZipFile(file.toFile())) {
         ZipEntry entry = zip.getEntry("fabric.mod.json");
         if (entry == null) {
            return null;
         }

         try (InputStream in = zip.getInputStream(entry)) {
            byte[] bytes = readCapped(in, 262144);
            if (bytes == null) {
               throw new IOException("fabric.mod.json is bigger than 262144 bytes");
            }

            if (!(JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)) instanceof JsonObject json)) {
               throw new IOException("fabric.mod.json isn't a JSON object");
            }

            if (json.has("depends") && !json.get("depends").isJsonNull() && !json.get("depends").isJsonObject()) {
               throw new IOException("fabric.mod.json \"depends\" isn't an object");
            }

            var12 = json.has("depends") && json.get("depends").isJsonObject() ? json.getAsJsonObject("depends") : null;
         }
      }

      return var12;
   }

   static String running(String id) {
      if (id.equals("java")) {
         return String.valueOf(Runtime.version().feature());
      } else {
         FabricLoader loader = FabricLoader.getInstance();
         Optional<ModContainer> container = loader.getModContainer(id);
         if (container.isEmpty() && id.equals("fabric-api")) {
            container = loader.getModContainer("fabric");
         }

         return container.<String>map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(null);
      }
   }

   private static String string(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : null;
   }

   static boolean pathSafe(String s) {
      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c < ' ' || c == '"') {
            return false;
         }
      }

      return true;
   }

   static boolean installLater(Path oldJar, Path part, Path target) throws IOException {
      if (!swapPathsSafe(oldJar, target)) {
         return false;
      } else {
         Path waiting = waitingFor(part, target);
         stage(part, waiting, Files::move);
         ProcessBuilder swap = swapProcess(powershell(), oldJar, waiting, target, ProcessHandle.current().pid());
         Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
               swap.start();
            } catch (IOException var2x) {
            }
         }, "SkyLyrics-update-swap"));
         LOG.info("SkyLyrics {} will replace {} when the game closes", target.getFileName(), oldJar.getFileName());
         return true;
      }
   }

   private static Path waitingName(Path target) {
      return target.resolveSibling(target.getFileName() + ".new");
   }

   static Path waitingFor(Path part, Path target) {
      String name = part.getFileName().toString();
      return name.endsWith(".part") ? part.resolveSibling(name.substring(0, name.length() - 5) + ".new") : waitingName(target);
   }

   static int cleanLeftovers(Path dir, long nowMs) {
      return cleanLeftovers(dir, nowMs, "belis-skylyrics-*", ".part", ".new", ".skylyrics-old") + cleanLeftovers(dir, nowMs, "skylyrics-update-*", ".bat");
   }

   private static int cleanLeftovers(Path dir, long nowMs, String glob, String... endings) {
      int deleted = 0;

      try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, glob)) {
         for (Path f : files) {
            String name = f.getFileName().toString();
            if (!Arrays.stream(endings).noneMatch(name::endsWith)) {
               try {
                  if (Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)
                     && nowMs - Files.getLastModifiedTime(f).toMillis() > 86400000L
                     && Files.deleteIfExists(f)) {
                     deleted++;
                  }
               } catch (RuntimeException | IOException var12) {
                  LOG.info("Could not remove the old leftover {}: {}", name, LogText.of(var12));
               }
            }
         }
      } catch (RuntimeException | IOException var14) {
         LOG.info("Could not look for old update leftovers: {}", LogText.of(var14));
      }

      return deleted;
   }

   static boolean swapPathsSafe(Path oldJar, Path target) {
      for (Path p : List.of(oldJar, waitingName(target), target)) {
         if (!pathSafe(p.toString())) {
            return false;
         }
      }

      return oldJar.toAbsolutePath().toString().length() + ".skylyrics-old".length() < 250 && target.toAbsolutePath().toString().length() + 24 < 250;
   }

   static void stage(Path part, Path waiting, SafeFile.Mover mover) throws IOException {
      SafeFile.replace(part, waiting, mover, 6, 25L);
   }

   static String powershell() {
      String root = System.getenv("SystemRoot");
      if (root != null) {
         Path full = Path.of(root, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
         if (Files.isRegularFile(full)) {
            return full.toString();
         }
      }

      return "powershell.exe";
   }

   static ProcessBuilder swapProcess(String exe, Path oldJar, Path waiting, Path target, long gamePid) {
      ProcessBuilder builder = new ProcessBuilder(swapCommand(exe));
      Map<String, String> env = builder.environment();
      env.remove("PSModulePath");
      env.put("SKYLYRICS_OLD", oldJar.toString());
      env.put("SKYLYRICS_NEW", waiting.toString());
      env.put("SKYLYRICS_TARGET", target.toString());
      env.put("SKYLYRICS_PID", Long.toString(gamePid));
      builder.redirectOutput(java.lang.ProcessBuilder.Redirect.DISCARD).redirectError(java.lang.ProcessBuilder.Redirect.DISCARD);
      return builder;
   }

   static List<String> swapCommand(String exe) {
      return List.of(exe, "-NoLogo", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", swapScript());
   }

   static String swapScript() {
      return String.join(
         ";",
         "$ErrorActionPreference='SilentlyContinue'",
         "$o=$env:SKYLYRICS_OLD",
         "$w=$env:SKYLYRICS_NEW",
         "$t=$env:SKYLYRICS_TARGET",
         "$d=$t.Substring(0,$t.LastIndexOf('\\'))",
         "$re='\\x22id\\x22\\s*:\\s*\\x22skylyrics\\x22'",
         "$full=$ExecutionContext.SessionState.LanguageMode -eq 'FullLanguage'",
         "$vb=$false",
         "if($full){try{Add-Type -AssemblyName Microsoft.VisualBasic -ErrorAction Stop;$vb=$true}catch{}}",
         "function SkyLeaf($p){$p.Substring($p.LastIndexOf('\\')+1)}",
         "function SkyFile($p){Test-Path -LiteralPath $p -PathType Leaf}",
         "function SkyDrop($p){Remove-Item -LiteralPath $p -Force -ErrorAction SilentlyContinue}",
         "function SkyPut($s,$x){$ErrorActionPreference='Stop';if(SkyFile $x){Set-ItemProperty -LiteralPath $x -Name IsReadOnly -Value $false -ErrorAction SilentlyContinue};if($vb){[Microsoft.VisualBasic.FileIO.FileSystem]::MoveFile($s,$x,$true);return};if(-not (SkyFile $x)){Rename-Item -LiteralPath $s -NewName (SkyLeaf $x);return};$b=$x+'.skylyrics-old';SkyDrop $b;Rename-Item -LiteralPath $x -NewName (SkyLeaf $b);try{Rename-Item -LiteralPath $s -NewName (SkyLeaf $x)}catch{Rename-Item -LiteralPath $b -NewName (SkyLeaf $x) -ErrorAction SilentlyContinue;throw};SkyDrop $b}",
         "function SkyOther{if(-not $full){return $true};try{Add-Type -AssemblyName System.IO.Compression.FileSystem -ErrorAction Stop;foreach($f in @(Get-ChildItem -LiteralPath $d -Filter '*.jar' -Force -ErrorAction Stop)){if($f.PSIsContainer -or $f.Name -notlike '*.jar' -or $f.FullName -eq $t){continue};try{$z=[IO.Compression.ZipFile]::OpenRead($f.FullName);try{$e=$z.GetEntry('fabric.mod.json');if($e -and $e.Length -le 262144){$r=[IO.StreamReader]::new($e.Open());try{if($r.ReadToEnd() -match $re){return $true}}finally{$r.Dispose()}}}finally{$z.Dispose()}}catch{}};return $false}catch{return $true}}",
         "if($env:SKYLYRICS_PID){try{Wait-Process -Id ([int]$env:SKYLYRICS_PID) -Timeout 120}catch{}}",
         "if(-not (SkyFile $w)){exit 0}",
         "$up=$false",
         "for($i=0;$i -lt 20 -and -not $up;$i++){if((Test-Path -LiteralPath $t) -and -not (SkyFile $t)){exit 0};if(SkyFile $o){if($o -eq $t){$up=$true}else{try{SkyPut $o $t;$up=$true}catch{Start-Sleep -Seconds 3}}}elseif((SkyFile $t) -or (SkyOther)){SkyDrop $w;exit 0}else{$up=$true}}",
         "if(-not $up){SkyDrop $w;exit 0}",
         "$done=$false",
         "for($i=0;$i -lt 30 -and -not $done;$i++){try{SkyPut $w $t;$done=$true}catch{Start-Sleep -Seconds 1}}",
         "if(-not $done){SkyDrop $w}",
         "exit 0"
      );
   }

   private static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   interface Attempt {
      void run() throws Exception;
   }

   interface Disk {
      void force(Path var1) throws IOException;

      void forceFolder(Path var1);
   }

   static final class Incompatible extends Exception {
      final transient Needs.Unmet unmet;

      Incompatible(Needs.Unmet unmet) {
         super(unmet.text());
         this.unmet = unmet;
      }
   }

   interface Latest {
      String get() throws Exception;
   }

   public static record Notice(String version, boolean downloaded, Needs.Unmet unmet) {
      public Notice(String version, boolean downloaded) {
         this(version, downloaded, null);
      }

      public String needs() {
         return this.unmet == null ? null : this.unmet.text();
      }

      public String what() {
         return this.unmet == null ? null : this.unmet.name();
      }
   }
}
