package dev.octoclient.ui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.module.settings.ClientSettings;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Own PNG background images for the main menu and the RightShift menu.
 *
 * The settings store the file path. An empty path means "no custom image".
 * Imported files are copied into config/octoclient/backgrounds so the chosen
 * picture survives a restart even if the original file moves.
 */
public final class CustomMenuImage {
   public static final String MAIN_MENU = "main-menu";
   public static final String SINGLEPLAYER_MENU = "singleplayer-menu";
   public static final String MULTIPLAYER_MENU = "multiplayer-menu";
   public static final String OPTIONS_MENU = "options-menu";
   public static final String RSHIFT_MENU = "rshift-menu";
   private static final Set<String> EXTENSIONS = Set.of("png", "jpg", "jpeg", "bmp", "gif");
   private static final Set<String> PNG_ONLY = Set.of("png");
   private static final Map<String, Loaded> CACHE = new HashMap<>();

   private CustomMenuImage() {
   }

   public static Path directory() {
      return FabricLoader.getInstance().getConfigDir().resolve("octoclient-images");
   }

   private static String configuredPath(String key) {
      return switch (key) {
         case MAIN_MENU -> ClientSettings.mainMenuImagePath();
         case SINGLEPLAYER_MENU -> ClientSettings.singleplayerMenuImagePath();
         case MULTIPLAYER_MENU -> ClientSettings.multiplayerMenuImagePath();
         case OPTIONS_MENU -> ClientSettings.optionsMenuImagePath();
         case RSHIFT_MENU -> ClientSettings.rshiftMenuImagePath();
         default -> throw new IllegalArgumentException("Unknown custom menu image: " + key);
      };
   }

   private static void storePath(String key, String path) {
      switch (key) {
         case MAIN_MENU -> ClientSettings.setMainMenuImagePath(path);
         case SINGLEPLAYER_MENU -> ClientSettings.setSingleplayerMenuImagePath(path);
         case MULTIPLAYER_MENU -> ClientSettings.setMultiplayerMenuImagePath(path);
         case OPTIONS_MENU -> ClientSettings.setOptionsMenuImagePath(path);
         case RSHIFT_MENU -> ClientSettings.setRshiftMenuImagePath(path);
         default -> throw new IllegalArgumentException("Unknown custom menu image: " + key);
      }
   }

   /** Full path of the image that should be drawn, or null when the feature is off. */
   public static Path resolve(String key) {
      Path own = resolveOwn(key);
      if (own != null) {
         return own;
      }

      if (OPTIONS_MENU.equals(key)) {
         return null;
      }

      if (!MAIN_MENU.equals(key) && !RSHIFT_MENU.equals(key)) {
         return resolveOwn(MAIN_MENU);
      }

      return null;
   }

   private static Path resolveOwn(String key) {
      String configured = configuredPath(key);
      if (configured != null && !configured.isBlank()) {
         try {
            Path path = Path.of(configured.trim().replace("\"", ""));
            if (Files.isRegularFile(path)) {
               return path;
            }
         } catch (InvalidPathException ignored) {
         }
      }

      // Flatpak may hide a host path (for example /home/.../Downloads).
      // Fall back to the imported copy inside the game config folder.
            try {
         Path dir = directory();
         if (Files.isDirectory(dir)) {
            Set<String> allowed = allowedExtensions(key);
            try (java.util.stream.Stream<Path> files = Files.list(dir)) {
               return files
                  .filter(Files::isRegularFile)
                  .filter(p -> {
                     String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
                     if (!name.startsWith(key + ".")) {
                        return false;
                     }
                     int dot = name.lastIndexOf(46);
                     return dot >= 0 && allowed.contains(name.substring(dot + 1));
                  })
                  .max(java.util.Comparator.comparingLong(p -> {
                     try {
                        return Files.getLastModifiedTime(p).toMillis();
                     } catch (IOException ignored) {
                        return 0L;
                     }
                  }))
                  .orElse(null);
            }
         }
      } catch (IOException | RuntimeException ignored) {
      }

      return null;
   }

   public static boolean hasImage(String key) {
      return resolve(key) != null;
   }

   /** True when the title screen needs the custom layout for a picture or a changed setting. */
   public static boolean customMainMenu() {
      return hasImage(MAIN_MENU);
   }

   public static Set<String> allowedExtensions(String key) {
      return RSHIFT_MENU.equals(key) ? PNG_ONLY : EXTENSIONS;
   }

   /** Opens the normal system file picker so the player can pick a picture from any folder. */
   public static boolean pickAndImport(String key) {
      if (!MAIN_MENU.equals(key) && !SINGLEPLAYER_MENU.equals(key) && !MULTIPLAYER_MENU.equals(key) && !OPTIONS_MENU.equals(key) && !RSHIFT_MENU.equals(key)) {
         throw new IllegalArgumentException("Unknown custom menu image: " + key);
      }

      Minecraft minecraft = Minecraft.getInstance();
      String title = RSHIFT_MENU.equals(key) ? "Choose a PNG picture" : "Choose a picture";
      Thread picker = new Thread(() -> {
         Path chosen = chooseNativeFile(key, title);
         if (chosen != null) {
            minecraft.execute(() -> {
               if (importFile(key, chosen)) {
                  System.out.println("[OctoClient] imported menu picture: " + chosen.getFileName());
               }
            });
         }
      }, "OctoClient picture picker");
      picker.setDaemon(true);
      picker.start();
      return false;
   }

   private static @Nullable Path chooseNativeFile(String key, String title) {
      Path home = Path.of(System.getProperty("user.home", ""));
      String folder = Files.isDirectory(home.resolve("Pictures")) ? home.resolve("Pictures").toString() : home.toString();
      boolean pngOnly = RSHIFT_MENU.equals(key);
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (!os.contains("win") && !os.contains("mac")) {
         // On Linux use the KDE/Dolphin file dialog first.
         Chooser kdialog = runChooser("kdialog", "--title", title, "--getopenfilename", folder,
            pngOnly ? "*.png|PNG pictures" : "*.png *.jpg *.jpeg|Pictures");
         if (kdialog.started) {
            return kdialog.path;
         }
         Chooser zenity = runChooser("zenity", "--file-selection", "--title=" + title, "--filename=" + folder + "/",
            pngOnly ? "--file-filter=PNG pictures | *.png" : "--file-filter=Pictures | *.png *.jpg *.jpeg");
         if (zenity.started) {
            return zenity.path;
         }
      }
      try {
         java.awt.FileDialog dialog = new java.awt.FileDialog((java.awt.Frame)null, title, java.awt.FileDialog.LOAD);
         dialog.setMultipleMode(false);
         dialog.setFilenameFilter((dir, name) -> {
            int dot = name == null ? -1 : name.lastIndexOf(46);
            return dot >= 0 && allowedExtensions(key).contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
         });
         dialog.setVisible(true);
         String file = dialog.getFile();
         String dir = dialog.getDirectory();
         if (file != null && !file.isBlank()) {
            return dir == null || dir.isBlank() ? Path.of(file) : Path.of(dir, file);
         }
      } catch (Throwable failure) {
         System.out.println("[OctoClient] file picker unavailable: " + failure);
      }
      return null;
   }

   private static Chooser runChooser(String... command) {
      try {
         Process process = new ProcessBuilder(command).redirectErrorStream(false).start();
         String line;
         try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()))) {
            line = reader.readLine();
         }
         int code = process.waitFor();
         if (code == 0 && line != null && !line.isBlank()) {
            return new Chooser(true, Path.of(line.trim()));
         }
         return new Chooser(true, null);
      } catch (Throwable ignored) {
         return new Chooser(false, null);
      }
   }

   private record Chooser(boolean started, @Nullable Path path) {
   }

   /** Copies a chosen picture into the config folder and stores its path. */
   public static boolean importFile(String key, Path source) {
      if (!MAIN_MENU.equals(key) && !SINGLEPLAYER_MENU.equals(key) && !MULTIPLAYER_MENU.equals(key) && !OPTIONS_MENU.equals(key) && !RSHIFT_MENU.equals(key)) {
         return false;
      }

      try {
         if (source == null || !Files.isRegularFile(source)) {
            return false;
         }

         String fileName = source.getFileName().toString();
         int dot = fileName.lastIndexOf(46);
         String extension = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
         if (!allowedExtensions(key).contains(extension)) {
            return false;
         }

         Files.createDirectories(directory());
         Path target = directory().resolve(key + "." + extension);
         Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
         storePath(key, target.toString());
         forget(key);
         return true;
      } catch (IOException | RuntimeException failure) {
         System.out.println("[OctoClient] picture import failed: " + failure);
         return false;
      }
   }

   public static void forget(String key) {
      Loaded loaded = CACHE.remove(key);
      if (loaded != null) {
         Minecraft.getInstance().getTextureManager().release(loaded.id);
      }
   }

   private static Loaded load(String key) {
      Path path = resolve(key);
      if (path == null) {
         return null;
      }

      long now = System.currentTimeMillis();
      Loaded cached = CACHE.get(key);
      if (cached != null && cached.path.equals(path) && now - cached.checked < 750L) {
         return cached;
      }

      long stamp = 0L;

      try {
         stamp = Files.getLastModifiedTime(path).toMillis();
      } catch (IOException var17) {
         return null;
      }

      if (cached != null && cached.path.equals(path) && cached.stamp == stamp) {
         Loaded refreshed = new Loaded(cached.id, cached.width, cached.height, cached.path, cached.stamp, now);
         CACHE.put(key, refreshed);
         return refreshed;
      }

      if (cached != null) {
         Minecraft.getInstance().getTextureManager().release(cached.id);
         CACHE.remove(key);
      }

      try {
         BufferedImage image = ImageIO.read(path.toFile());
         if (image == null) {
            return null;
         }

         ByteArrayOutputStream png = new ByteArrayOutputStream();
         if (!ImageIO.write(image, "png", png)) {
            return null;
         }

         NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
         Identifier id = Identifier.fromNamespaceAndPath("octoclient", "custom/" + key + "_" + Integer.toHexString((int)stamp));
         Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "octoclient custom background", nativeImage));
         Loaded loaded = new Loaded(id, nativeImage.getWidth(), nativeImage.getHeight(), path, stamp, now);
         CACHE.put(key, loaded);
         System.out.println("[OctoClient] loaded menu picture: " + path.getFileName());
         return loaded;
      } catch (IOException | RuntimeException var16) {
         System.out.println("[OctoClient] picture load failed for " + path + ": " + var16);
         return null;
      }
   }

   public static boolean draw(GuiGraphicsExtractor gfx, String key, int screenWidth, int screenHeight) {
      return draw(gfx, key, 0, 0, screenWidth, screenHeight);
   }

   public static boolean draw(GuiGraphicsExtractor gfx, String key, int x, int y, int width, int height) {
      if (width <= 0 || height <= 0) {
         return false;
      }

      Loaded loaded = load(key);
      if (loaded == null) {
         return false;
      }

      float scale = Math.max((float)width / (float)loaded.width, (float)height / (float)loaded.height);
      int regionW = Math.min(loaded.width, Math.round((float)width / scale));
      int regionH = Math.min(loaded.height, Math.round((float)height / scale));
      float u = (float)(loaded.width - regionW) / 2.0F;
      float v = (float)(loaded.height - regionH) / 2.0F;
      gfx.blit(RenderPipelines.GUI_TEXTURED, loaded.id, x, y, u, v, width, height, regionW, regionH, loaded.width, loaded.height);
      return true;
   }

   private static record Loaded(Identifier id, int width, int height, Path path, long stamp, long checked) {
   }
}
