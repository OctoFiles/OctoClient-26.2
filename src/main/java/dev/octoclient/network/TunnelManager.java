package dev.octoclient.network;

import com.google.gson.JsonObject;
import dev.octoclient.config.ConfigManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Starts a Cloudflare quick tunnel for the local API and announces its URL
 * (plus access key) on a public discovery topic, so the phone app can connect
 * from anywhere.
 */
final class TunnelManager {
   static final String NTFY_TOPIC = "octoclient-remote-9f2c7ab41d6e4c83";
   private static final Pattern URL_PATTERN = Pattern.compile("https://[a-z0-9-]+\\.trycloudflare\\.com");
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private static final Object LOCK = new Object();
   private static volatile Process process;
   private static volatile String publicUrl = "";
   private static volatile String accessKey = "";
   private static volatile boolean started;
   private static volatile boolean enabled;

   private TunnelManager() {
   }

   static void start(int port) {
      if (started) {
         return;
      }

      started = true;
      loadKey();
      enabled = readEnabled();
      if (!enabled) {
         System.out.println("[OctoClient] Tunnel: auto tunnel disabled in config/octoclient_tunnel.json");
         return;
      }

      Path binary = findBinary();
      if (binary == null) {
         System.err.println("[OctoClient] Tunnel: cloudflared not found (config/octoclient-cloudflared or PATH)");
         return;
      }

      try {
         ProcessBuilder builder = new ProcessBuilder(binary.toString(), "tunnel", "--no-autoupdate", "--url", "http://127.0.0.1:" + port);
         builder.redirectErrorStream(true);
         Process proc = builder.start();
         process = proc;

         Thread reader = new Thread(() -> {
            try (BufferedReader readerStream = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
               String line;
               while ((line = readerStream.readLine()) != null) {
                  if (!publicUrl.isEmpty()) {
                     continue;
                  }

                  Matcher matcher = URL_PATTERN.matcher(line);
                  if (matcher.find()) {
                     publicUrl = matcher.group();
                     System.out.println("[OctoClient] Tunnel aktiv: " + publicUrl + " (von ueberall erreichbar)");
                     announce();
                  }
               }
            } catch (Throwable ignored) {
            }
         }, "OctoClient-Tunnel");
         reader.setDaemon(true);
         reader.start();

         Thread announcer = new Thread(() -> {
            while (process == proc && proc.isAlive()) {
               if (!publicUrl.isEmpty()) {
                  announce();
               }

               try {
                  Thread.sleep(45000L);
               } catch (InterruptedException interrupted) {
                  break;
               }
            }
         }, "OctoClient-Tunnel-Announce");
         announcer.setDaemon(true);
         announcer.start();
      } catch (Throwable failure) {
         System.err.println("[OctoClient] Tunnel: konnte cloudflared nicht starten: " + failure);
      }
   }

   static void stop() {
      Process current = process;
      if (current != null) {
         try {
            current.destroy();
         } catch (Throwable ignored) {
         }
      }

      process = null;
      publicUrl = "";
      started = false;
      enabled = false;
   }

   static boolean checkKey(String key) {
      String expected = accessKey;
      return expected.isEmpty() || expected.equals(key == null ? "" : key.trim());
   }

   static boolean isLocalHost(String hostHeader) {
      if (hostHeader == null || hostHeader.trim().isEmpty()) {
         return true;
      }

      String host = hostHeader.trim().toLowerCase(Locale.ROOT);
      if (host.startsWith("[")) {
         int end = host.indexOf(93);
         host = end > 0 ? host.substring(1, end) : host;
      } else {
         int colon = host.lastIndexOf(58);
         if (colon > 0) {
            host = host.substring(0, colon);
         }
      }

      if (host.equals("localhost")
         || host.equals("127.0.0.1")
         || host.equals("::1")
         || host.equals("0:0:0:0:0:0:0:1")
         || host.startsWith("192.168.")
         || host.startsWith("10.")
         || host.startsWith("169.254.")
         || host.endsWith(".local")) {
         return true;
      }

      if (host.startsWith("172.")) {
         String[] parts = host.split("\\.");
         if (parts.length == 4) {
            try {
               int second = Integer.parseInt(parts[1]);
               if (second >= 16 && second <= 31) {
                  return true;
               }
            } catch (NumberFormatException ignored) {
            }
         }
      }

      return false;
   }

   private static void loadKey() {
      try {
         Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_mobile_key.txt");
         if (Files.isRegularFile(file)) {
            accessKey = Files.readString(file).trim();
         }

         if (accessKey.isEmpty()) {
            byte[] random = new byte[12];
            new SecureRandom().nextBytes(random);
            StringBuilder hex = new StringBuilder();
            for (byte value : random) {
               hex.append(String.format("%02x", value));
            }

            accessKey = hex.toString();
            Files.createDirectories(file.getParent());
            Files.writeString(file, accessKey + System.lineSeparator());
         }
      } catch (Throwable failure) {
         System.err.println("[OctoClient] Tunnel: key error: " + failure);
      }
   }

   private static boolean readEnabled() {
      try {
         Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_tunnel.json");
         if (!Files.isRegularFile(file)) {
            JsonObject defaults = new JsonObject();
            defaults.addProperty("enabled", true);
            Files.createDirectories(file.getParent());
            Files.writeString(file, defaults.toString());
            return true;
         }

         JsonObject root = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         return !root.has("enabled") || root.get("enabled").getAsBoolean();
      } catch (Throwable failure) {
         return true;
      }
   }

   private static Path findBinary() {
      try {
         Path local = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient-cloudflared");
         if (Files.isRegularFile(local) && Files.isExecutable(local)) {
            return local;
         }

         String path = System.getenv("PATH");
         if (path != null) {
            for (String dir : path.split(java.io.File.pathSeparator)) {
               Path candidate = Path.of(dir).resolve("cloudflared");
               if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                  return candidate;
               }
            }
         }
      } catch (Throwable ignored) {
      }

      return null;
   }

   private static void announce() {
      try {
         synchronized (LOCK) {
            String url = publicUrl;
            if (url.isEmpty()) {
               return;
            }

            String body = "octo-v1|" + url + "|" + accessKey;
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://ntfy.sh/" + NTFY_TOPIC))
               .timeout(Duration.ofSeconds(8L))
               .header("Content-Type", "text/plain")
               .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
               .build();
            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() / 100 != 2) {
               System.err.println("[OctoClient] Tunnel: announce HTTP " + response.statusCode());
            }
         }
      } catch (Throwable failure) {
         System.err.println("[OctoClient] Tunnel: announce failed: " + failure);
      }
   }
}
