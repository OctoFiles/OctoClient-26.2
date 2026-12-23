package dev.octoclient.config;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Cosmetics that the phone app transferred to this PC. Files live in
 * config/octoclient-mobile-cosmetics/ and mirror the jar resource paths
 * below /assets/octoclient/ (for example cosmetics/catalog.json or
 * textures/cosmetics/source/...). Jar resources stay untouched.
 */
public final class ExternalCosmetics {
   private static final String JAR_ROOT = "/assets/octoclient/";
   private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("octoclient-mobile-cosmetics");
   private static final Map<String, Identifier> TEXTURE_IDS = new ConcurrentHashMap<>();
   private static final Map<String, Boolean> MISSING = new ConcurrentHashMap<>();

   private ExternalCosmetics() {
   }

   public static Path root() {
      return ROOT;
   }

   private static Path resolve(String resource) {
      if (resource == null || !resource.startsWith(JAR_ROOT)) {
         return null;
      }

      String relative = resource.substring(JAR_ROOT.length());
      if (relative.isEmpty() || relative.contains("..") || relative.startsWith("/")) {
         return null;
      }

      return ROOT.resolve(relative);
   }

   public static boolean has(String resource) {
      Path path = resolve(resource);
      return path != null && Files.isRegularFile(path);
   }

   public static InputStream openIfPresent(String resource) throws IOException {
      Path path = resolve(resource);
      if (path != null && Files.isRegularFile(path)) {
         return Files.newInputStream(path);
      }

      return ExternalCosmetics.class.getResourceAsStream(resource);
   }

   public static InputStream open(String resource) throws IOException {
      Path path = resolve(resource);
      if (path != null && Files.isRegularFile(path)) {
         return Files.newInputStream(path);
      }

      InputStream stream = ExternalCosmetics.class.getResourceAsStream(resource);
      if (stream == null) {
         throw new IOException("Missing cosmetic resource " + resource);
      }

      return stream;
   }

   /** Dynamic texture id when the catalog texture only exists on disk. */
   public static Identifier textureId(String texturePath) {
      String resource = "/assets/octoclient/textures/cosmetics/" + texturePath;
      if (!has(resource)) {
         return null;
      }

      Identifier id = TEXTURE_IDS.get(texturePath);
      if (id != null) {
         return id;
      }

      id = createTexture(texturePath, resource);
      if (id != null) {
         Identifier previous = TEXTURE_IDS.putIfAbsent(texturePath, id);
         return previous != null ? previous : id;
      }

      return null;
   }

   private static Identifier createTexture(String texturePath, String resource) {
      try {
         String clean = texturePath.replaceAll("[^A-Za-z0-9/_.-]", "_");
         Identifier id = Identifier.fromNamespaceAndPath("octoclient", "dynamic/external_cosmetics/" + clean);
         Minecraft client = Minecraft.getInstance();
         if (client == null || client.getTextureManager() == null) {
            return null;
         }

         if (client.getTextureManager().getTexture(id) == null) {
            try (InputStream stream = open(resource)) {
               NativeImage image = NativeImage.read(stream);
               DynamicTexture texture = new DynamicTexture(() -> "OctoClient Phone " + texturePath, image);
               Runnable register = () -> {
                  try {
                     if (client.getTextureManager().getTexture(id) == null) {
                        client.getTextureManager().register(id, texture);
                     }
                  } catch (Throwable failure) {
                     System.err.println("[OctoClient] Phone cosmetic texture failed " + texturePath + ": " + failure);
                  }
               };
               if (client.isSameThread()) {
                  register.run();
               } else {
                  client.execute(register);
               }
            }
         }

         return id;
      } catch (Throwable failure) {
         System.err.println("[OctoClient] Phone cosmetic texture could not load " + texturePath + ": " + failure);
         return null;
      }
   }
}
