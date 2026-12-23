package com.nnpg.glazed.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GlazedWebhook {
   public static final int COLOR_GLAZED = 7733503;
   private static final Logger LOG = LoggerFactory.getLogger("Glazed");
   private static final String DEFAULT_AVATAR = "https://i.imgur.com/OL2y1cr.png";
   private static final Duration TIMEOUT = Duration.ofSeconds(10L);
   private static final int MAX_RATE_LIMIT_RETRIES = 3;
   private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, new ThreadFactory() {
      private final AtomicInteger counter = new AtomicInteger();

      @Override
      public Thread newThread(Runnable r) {
         Thread thread = new Thread(r, "Glazed-Webhook-" + this.counter.incrementAndGet());
         thread.setDaemon(true);
         return thread;
      }
   });
   private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).executor(EXECUTOR).build();

   private GlazedWebhook() {
   }

   public static GlazedWebhook.Builder to(String url) {
      return new GlazedWebhook.Builder(url);
   }

   public static boolean isValidUrl(String url) {
      if (url == null) {
         return false;
      } else {
         String trimmed = url.trim();
         return trimmed.startsWith("https://discord.com/api/webhooks/")
            || trimmed.startsWith("https://discordapp.com/api/webhooks/")
            || trimmed.startsWith("https://canary.discord.com/api/webhooks/")
            || trimmed.startsWith("https://ptb.discord.com/api/webhooks/");
      }
   }

   public static final class Builder {
      private final String url;
      private final JsonObject embed = new JsonObject();
      private final JsonArray fields = new JsonArray();
      private String username = "Glazed";
      private String avatarUrl = "https://i.imgur.com/OL2y1cr.png";
      private String content = "";
      private Path imageFile;
      private Consumer<String> errorHandler;

      private Builder(String url) {
         this.url = url == null ? "" : url.trim();
         this.embed.addProperty("color", 7733503);
         this.embed.addProperty("timestamp", Instant.now().toString());
         JsonObject footer = new JsonObject();
         footer.addProperty("text", "Sent by Glazed");
         this.embed.add("footer", footer);
      }

      public GlazedWebhook.Builder username(String username) {
         if (username != null && !username.isBlank()) {
            this.username = username;
         }

         return this;
      }

      public GlazedWebhook.Builder avatar(String avatarUrl) {
         if (avatarUrl != null && !avatarUrl.isBlank()) {
            this.avatarUrl = avatarUrl;
         }

         return this;
      }

      public GlazedWebhook.Builder title(String title) {
         this.embed.addProperty("title", title);
         return this;
      }

      public GlazedWebhook.Builder description(String description) {
         this.embed.addProperty("description", description);
         return this;
      }

      public GlazedWebhook.Builder color(int color) {
         this.embed.addProperty("color", color);
         return this;
      }

      public GlazedWebhook.Builder thumbnail(String url) {
         JsonObject thumbnail = new JsonObject();
         thumbnail.addProperty("url", url);
         this.embed.add("thumbnail", thumbnail);
         return this;
      }

      public GlazedWebhook.Builder footer(String text) {
         JsonObject footer = new JsonObject();
         footer.addProperty("text", text);
         this.embed.add("footer", footer);
         return this;
      }

      public GlazedWebhook.Builder field(String name, String value, boolean inline) {
         JsonObject field = new JsonObject();
         field.addProperty("name", name);
         field.addProperty("value", value);
         field.addProperty("inline", inline);
         this.fields.add(field);
         return this;
      }

      public GlazedWebhook.Builder ping(String userId) {
         if (userId != null && !userId.trim().isEmpty()) {
            this.content = "<@" + userId.trim().replaceAll("[^0-9]", "") + ">";
         }

         return this;
      }

      public GlazedWebhook.Builder image(Path imageFile) {
         this.imageFile = imageFile;
         return this;
      }

      public GlazedWebhook.Builder onError(Consumer<String> errorHandler) {
         this.errorHandler = errorHandler;
         return this;
      }

      public CompletableFuture<Boolean> send() {
         if (!GlazedWebhook.isValidUrl(this.url)) {
            this.fail("Webhook URL is not a valid Discord webhook");
            return CompletableFuture.completedFuture(false);
         } else {
            JsonObject payload = new JsonObject();
            payload.addProperty("username", this.username);
            payload.addProperty("avatar_url", this.avatarUrl);
            payload.addProperty("content", this.content);
            if (this.fields.size() > 0) {
               this.embed.add("fields", this.fields);
            }

            JsonArray embeds = new JsonArray();
            embeds.add(this.embed);
            payload.add("embeds", embeds);
            return CompletableFuture.<Boolean>supplyAsync(() -> this.dispatch(payload), GlazedWebhook.EXECUTOR).exceptionally(throwable -> {
               this.fail(throwable.getMessage());
               return false;
            });
         }
      }

      private boolean dispatch(JsonObject payload) {
         for (int attempt = 0; attempt <= 3; attempt++) {
            try {
               HttpResponse<String> response = this.imageFile != null ? this.postMultipart(payload) : this.postJson(payload);
               int status = response.statusCode();
               if (status >= 200 && status < 300) {
                  return true;
               }

               if (status != 429 || attempt >= 3) {
                  this.fail("Webhook rejected with HTTP " + status);
                  return false;
               }

               Thread.sleep(this.retryAfterMillis(response));
            } catch (InterruptedException var5) {
               Thread.currentThread().interrupt();
               return false;
            } catch (Exception var6) {
               this.fail(var6.getMessage());
               return false;
            }
         }

         this.fail("Webhook rate limited, giving up");
         return false;
      }

      private HttpResponse<String> postJson(JsonObject payload) throws IOException, InterruptedException {
         HttpRequest request = HttpRequest.newBuilder(URI.create(this.url))
            .timeout(GlazedWebhook.TIMEOUT)
            .header("Content-Type", "application/json")
            .POST(BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
            .build();
         return GlazedWebhook.CLIENT.send(request, BodyHandlers.ofString());
      }

      private HttpResponse<String> postMultipart(JsonObject payload) throws IOException, InterruptedException {
         String boundary = "GlazedBoundary" + System.nanoTime();
         String fileName = this.imageFile.getFileName().toString();
         List<byte[]> parts = new ArrayList<>();
         parts.add(
            ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"payload_json\"\r\nContent-Type: application/json\r\n\r\n" + payload + "\r\n")
               .getBytes(StandardCharsets.UTF_8)
         );
         parts.add(
            ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"files[0]\"; filename=\"" + fileName + "\"\r\nContent-Type: image/png\r\n\r\n")
               .getBytes(StandardCharsets.UTF_8)
         );
         parts.add(Files.readAllBytes(this.imageFile));
         parts.add(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
         int total = parts.stream().mapToInt(partx -> partx.length).sum();
         byte[] body = new byte[total];
         int offset = 0;

         for (byte[] part : parts) {
            System.arraycopy(part, 0, body, offset, part.length);
            offset += part.length;
         }

         HttpRequest request = HttpRequest.newBuilder(URI.create(this.url))
            .timeout(GlazedWebhook.TIMEOUT)
            .header("Content-Type", "multipart/form-data; boundary=" + boundary)
            .POST(BodyPublishers.ofByteArray(body))
            .build();
         return GlazedWebhook.CLIENT.send(request, BodyHandlers.ofString());
      }

      private long retryAfterMillis(HttpResponse<String> response) {
         return response.headers().firstValue("Retry-After").map(value -> {
            try {
               return (long)(Double.parseDouble(value) * 1000.0);
            } catch (NumberFormatException var2) {
               return 1000L;
            }
         }).orElse(1000L);
      }

      private void fail(String message) {
         String text = message == null ? "unknown error" : message;
         GlazedWebhook.LOG.warn("Webhook send failed: {}", text);
         if (this.errorHandler != null) {
            Minecraft.getInstance().execute(() -> this.errorHandler.accept(text));
         }
      }
   }
}
