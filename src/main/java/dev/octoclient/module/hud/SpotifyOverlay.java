package dev.octoclient.module.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.WindowsMediaSession;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class SpotifyOverlay extends HudModule implements Module.Tickable {
   private static SpotifyOverlay instance;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private final TextSetting accessToken = new TextSetting("Access Token", "Spotify Web API user access token (stored in client config)", "", 512);
   private final NumberSetting updateInterval = new NumberSetting("Update Interval", "Track refresh interval in seconds", 10.0, 5.0, 60.0, 1.0);
   private final NumberSetting corners = new NumberSetting("Corners", "Overlay corner radius", 10.0, 0.0, 24.0, 1.0);
   private final ModeSetting layout = new ModeSetting("Layout", "Choose the track card arrangement", "Compact", List.of("Compact", "Cover", "Centered"));
   private final BooleanSetting showCover = new BooleanSetting("Show Album Cover", "Show artwork from Windows media controls or iTunes/Deezer lookup", true);
   private final BooleanSetting showText = new BooleanSetting("Show Text", "Show track, artist and time text", true);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Size to the displayed track content", true);
   private final NumberSetting fixedWidth = new NumberSetting("Width", "Fixed overlay width when dynamic padding is off", 220.0, 100.0, 500.0, 5.0);
   private final NumberSetting fixedHeight = new NumberSetting("Height", "Fixed overlay height when dynamic padding is off", 64.0, 30.0, 240.0, 2.0);
   private final ColorSetting albumColor = new ColorSetting("Album Color", "Overlay tint color", -12365718);
   private final NumberSetting coverResolution = new NumberSetting("Cover Resolution", "Preferred album artwork source resolution", 300.0, 64.0, 640.0, 16.0);
   private final BooleanSetting autoHide = new BooleanSetting("Auto Hide", "Hide the overlay when nothing is playing", false);
   private final BooleanSetting marquee = new BooleanSetting("Marquee", "Scroll long track names inside the card", true);
   private final BooleanSetting nametagVisibility = new BooleanSetting("Nametag Visibility", "Show the Spotify source label", false);
   private final BooleanSetting worldTrackText = new BooleanSetting("World Song Text", "Show the current song above your player in the world", false);
   private final BooleanSetting showTimeLabels = new BooleanSetting("Show Time Labels", "Show elapsed and total track time", true);
   private final BooleanSetting showLyricsNavigation = new BooleanSetting("Lyrics Navigation", "Show Track and Lyrics pages in the overlay", false);
   private final ModeSetting overlayPage = new ModeSetting("Overlay Page", "Choose the visible Spotify overlay page", "Track", List.of("Track", "Lyrics"));
   private final KeybindSetting pageToggleKey = new KeybindSetting("Page Toggle Key", "Switch between the Track and Lyrics pages", 0);
   private final BooleanSetting sourceSpotify = new BooleanSetting("Spotify", "Show Spotify playback", true);
   private final BooleanSetting sourceAppleMusic = new BooleanSetting("Apple Music", "Allow Apple Music playback source", false);
   private final BooleanSetting sourceYouTube = new BooleanSetting("YouTube", "Allow YouTube playback source", false);
   private final BooleanSetting sourceAmazonMusic = new BooleanSetting("Amazon Music", "Allow Amazon Music playback source", false);
   private final BooleanSetting sourceSoundCloud = new BooleanSetting("SoundCloud", "Allow SoundCloud playback source", false);
   private final BooleanSetting sourceTidal = new BooleanSetting("Tidal", "Allow Tidal playback source", false);
   private final BooleanSetting sourceCider = new BooleanSetting("Cider", "Allow Cider playback source", false);
   private final BooleanSetting sourceDeezer = new BooleanSetting("Deezer", "Allow Deezer playback source", false);
   private final BooleanSetting allowOther = new BooleanSetting("Allow Other", "Allow unrecognized playback sources", false);
   private final BooleanSetting showArtist = new BooleanSetting("Artist", "Show artist name", true);
   private final BooleanSetting showAlbum = new BooleanSetting("Album", "Show album name", false);
   private final BooleanSetting showProgress = new BooleanSetting("Progress", "Show playback progress bar", true);
   private final BooleanSetting controls = new BooleanSetting("Playback Controls", "Enable the playback hotkeys", true);
   private final KeybindSetting previousKey = new KeybindSetting("Previous Track Key", "Skip to previous track", 298);
   private final KeybindSetting playPauseKey = new KeybindSetting("Play/Pause Key", "Toggle playback", 299);
   private final KeybindSetting nextKey = new KeybindSetting("Next Track Key", "Skip to next track", 300);
   private final KeybindSetting seekBackKey = new KeybindSetting("Seek Back Key", "Rewind the current track", 296);
   private final KeybindSetting seekForwardKey = new KeybindSetting("Seek Forward Key", "Fast-forward the current track", 297);
   private final NumberSetting seekStep = new NumberSetting("Seek Step", "Seconds skipped by the seek keys", 10.0, 1.0, 60.0, 1.0);
   private final boolean[] wasDown = new boolean[5];
   private final AtomicBoolean requestInFlight = new AtomicBoolean();
   private volatile String track = "";
   private volatile String artist = "";
   private volatile String album = "";
   private volatile String mediaSource = "";
   private volatile String status = "Nothing playing";
   private volatile long progressMillis;
   private volatile long durationMillis;
   private volatile long progressSyncedAtNanos;
   private long lastProgressSampleNanos = Long.MIN_VALUE;
   private volatile boolean playing;
   private volatile boolean hasPlayback;
   private volatile String coverUrl = "";
   private volatile byte[] coverBytes;
   private volatile String coverBytesUrl = "";
   private volatile String rejectedCoverUrl = "";
   private volatile String requestedCoverUrl = "";
   private final AtomicBoolean coverRequestInFlight = new AtomicBoolean();
   private Identifier coverTexture;
   private String registeredCoverUrl = "";
   private volatile String lastLoggedError = "";
   private volatile String requestedCoverTrack = "";
   private long nextPollTime;
   private boolean pageKeyWasDown;

   public SpotifyOverlay() {
      super("Spotify Overlay", "Show and control your current Spotify playback", 'S');
      this.addSetting(this.accessToken);
      this.addSetting(this.updateInterval);
      this.addSetting(this.corners);
      this.addSetting(this.layout);
      this.addSetting(this.showCover);
      this.addSetting(this.showText);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.fixedWidth);
      this.addSetting(this.fixedHeight);
      this.addSetting(this.albumColor);
      this.addSetting(this.coverResolution);
      this.addSetting(this.autoHide);
      this.addSetting(this.marquee);
      this.addSetting(this.nametagVisibility);
      this.addSetting(this.worldTrackText);
      this.addSetting(this.showTimeLabels);
      this.addSetting(this.showLyricsNavigation);
      this.addSetting(this.overlayPage);
      this.addSetting(this.pageToggleKey);
      this.addSetting(this.sourceSpotify);
      this.addSetting(this.sourceAppleMusic);
      this.addSetting(this.sourceYouTube);
      this.addSetting(this.sourceAmazonMusic);
      this.addSetting(this.sourceSoundCloud);
      this.addSetting(this.sourceTidal);
      this.addSetting(this.sourceCider);
      this.addSetting(this.sourceDeezer);
      this.addSetting(this.allowOther);
      this.addSetting(this.showArtist);
      this.addSetting(this.showAlbum);
      this.addSetting(this.showProgress);
      this.addSetting(this.controls);
      this.addSetting(this.previousKey);
      this.addSetting(this.playPauseKey);
      this.addSetting(this.nextKey);
      this.addSetting(this.seekBackKey);
      this.addSetting(this.seekForwardKey);
      this.addSetting(this.seekStep);
      this.x = 10.0F;
      this.y = 210.0F;
      instance = this;
   }

   public static boolean hasWorldTrackText(LivingEntity entity) {
      return instance != null
         && instance.isEnabled()
         && instance.worldTrackText.isEnabled()
         && entity == Minecraft.getInstance().player
         && instance.hasPlayback;
   }

   public static Component worldTrackText(Player player) {
      if (!hasWorldTrackText(player)) {
         return null;
      } else {
         String title = instance.track;
         if (!instance.artist.isBlank()) {
            title = title + " - " + instance.artist;
         }

         return Component.literal(title);
      }
   }

   @Override
   public void onTick(Minecraft client) {
      String token = this.accessToken.getValue().trim();
      if (this.showLyricsNavigation.isEnabled() && client.gui.screen() == null) {
         this.triggerPageToggle(client.getWindow().handle());
      } else {
         this.pageKeyWasDown = false;
      }

      if (this.controls.isEnabled() && client.gui.screen() == null) {
         long window = client.getWindow().handle();
         this.triggerControl(window, 0, this.previousKey, "previous");
         this.triggerControl(window, 1, this.playPauseKey, "play-pause");
         this.triggerControl(window, 2, this.nextKey, "next");
         this.triggerSeek(window, 3, this.seekBackKey, -1);
         this.triggerSeek(window, 4, this.seekForwardKey, 1);
      } else {
         this.wasDown[0] = this.wasDown[1] = this.wasDown[2] = this.wasDown[3] = this.wasDown[4] = false;
      }

      if (token.isEmpty()) {
         this.pollWindowsSession();
      } else {
         long now = System.currentTimeMillis();
         if (now >= this.nextPollTime && this.requestInFlight.compareAndSet(false, true)) {
            this.nextPollTime = now + (long)this.updateInterval.getInt() * 1000L;
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/currently-playing"))
               .timeout(Duration.ofSeconds(8L))
               .header("Authorization", "Bearer " + token)
               .header("Accept", "application/json")
               .GET()
               .build();
            HTTP.sendAsync(request, BodyHandlers.ofString()).whenComplete((response, error) -> {
               try {
                  if (error == null) {
                     this.handlePlaybackResponse((HttpResponse<String>)response);
                     return;
                  }

                  this.reportError("Spotify request failed: " + error.getClass().getSimpleName());
                  this.status = "Spotify connection failed";
               } finally {
                  this.requestInFlight.set(false);
               }
            });
         }
      }
   }

   private void pollWindowsSession() {
      WindowsMediaSession.Info info = WindowsMediaSession.info();
      if (info != null) {
         if (info.title().isBlank()) {
            this.hasPlayback = false;
            this.requestedCoverTrack = "";
            this.status = "Nothing playing";
         } else {
            String source = info.source() == null ? "" : info.source().toLowerCase(Locale.ROOT);
            boolean spotify = source.contains("spotify");
            boolean allowed = this.sourceEnabled(source);
            if (!allowed) {
               this.hasPlayback = false;
               this.status = spotify ? "Spotify source disabled" : "Selected source is not integrated";
            } else {
               String nextTrack = info.title();
               String nextArtist = info.artist() == null ? "" : info.artist();
               String nextAlbum = info.album() == null ? "" : info.album();
               boolean trackChanged = !this.track.equals(nextTrack) || !this.artist.equals(nextArtist) || !this.album.equals(nextAlbum);
               if (trackChanged && info.coverKey().isBlank()) {
                  this.coverBytes = null;
                  this.coverBytesUrl = "";
                  this.coverUrl = "";
               }

               this.syncProgress(nextTrack, info.positionMillis(), info.durationMillis(), info.playing(), info.polledAtNanos());
               this.track = nextTrack;
               this.artist = nextArtist;
               this.album = nextAlbum;
               this.mediaSource = sourceName(info.source());
               if (!info.coverKey().isBlank()) {
                  this.syncWindowsCover(info.coverKey());
               }

               if (this.showCover.isEnabled() && this.coverUrl.isBlank()) {
                  this.requestAlbumArtwork(nextTrack, this.artist, this.album);
               }

               this.hasPlayback = true;
               this.status = "";
            }
         }
      }
   }

   private void requestAlbumArtwork(String title, String artistName, String albumName) {
      String trackKey = title + artistName + albumName;
      if (!title.isBlank() && !artistName.isBlank() && !trackKey.equals(this.requestedCoverTrack) && this.coverRequestInFlight.compareAndSet(false, true)) {
         this.requestedCoverTrack = trackKey;
         String term = String.join(" ", title, artistName, albumName).strip();
         URI searchUri = URI.create("https://itunes.apple.com/search?term=" + URLEncoder.encode(term, StandardCharsets.UTF_8) + "&entity=song&limit=10");
         HttpRequest searchRequest = HttpRequest.newBuilder(searchUri).timeout(Duration.ofSeconds(8L)).header("Accept", "application/json").GET().build();
         HTTP.sendAsync(searchRequest, BodyHandlers.ofString()).whenComplete((response, error) -> {
            if (error != null) {
               this.requestDeezerArtwork(title, artistName, albumName);
            } else if (response.statusCode() >= 200 && response.statusCode() < 300) {
               String artworkUrl;
               try {
                  artworkUrl = findAlbumArtwork(response.body(), title, artistName);
               } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException | JsonParseException var8) {
                  this.requestDeezerArtwork(title, artistName, albumName);
                  return;
               }

               if (!this.track.equals(title) || !this.artist.equals(artistName) || !this.album.equals(albumName) || !this.coverUrl.isBlank()) {
                  this.coverRequestInFlight.set(false);
               } else if (artworkUrl == null) {
                  this.requestDeezerArtwork(title, artistName, albumName);
               } else {
                  this.downloadAlbumArtwork(artworkUrl, title, artistName, albumName);
               }
            } else {
               this.requestDeezerArtwork(title, artistName, albumName);
            }
         });
      }
   }

   private void requestDeezerArtwork(String title, String artistName, String albumName) {
      String term = title + " " + artistName;
      URI searchUri = URI.create("https://api.deezer.com/search/track?q=" + URLEncoder.encode(term, StandardCharsets.UTF_8));
      HttpRequest searchRequest = HttpRequest.newBuilder(searchUri).timeout(Duration.ofSeconds(8L)).header("Accept", "application/json").GET().build();
      HTTP.sendAsync(searchRequest, BodyHandlers.ofString()).whenComplete((response, error) -> {
         if (error != null) {
            this.coverRequestInFlight.set(false);
            this.reportError("Album artwork lookup failed: " + error.getClass().getSimpleName());
         } else if (response.statusCode() >= 200 && response.statusCode() < 300) {
            String artworkUrl;
            try {
               artworkUrl = findDeezerArtwork(response.body(), title, artistName);
            } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException | JsonParseException var8) {
               this.coverRequestInFlight.set(false);
               this.reportError("Album artwork lookup response could not be parsed: " + var8.getClass().getSimpleName());
               return;
            }

            if (!this.track.equals(title) || !this.artist.equals(artistName) || !this.album.equals(albumName) || !this.coverUrl.isBlank()) {
               this.coverRequestInFlight.set(false);
            } else if (artworkUrl == null) {
               this.coverRequestInFlight.set(false);
               this.reportError("Album artwork lookup found no matching track");
            } else {
               this.downloadAlbumArtwork(artworkUrl, title, artistName, albumName);
            }
         } else {
            this.coverRequestInFlight.set(false);
            this.reportError("Album artwork lookup returned HTTP " + response.statusCode());
         }
      });
   }

   private void downloadAlbumArtwork(String artworkUrl, String title, String artistName, String albumName) {
      URI artworkUri;
      try {
         artworkUri = URI.create(artworkUrl.replaceFirst("\\d+x\\d+bb", "600x600bb"));
      } catch (IllegalArgumentException var7) {
         this.coverRequestInFlight.set(false);
         this.reportError("Album artwork URL is invalid");
         return;
      }

      HttpRequest artworkRequest = HttpRequest.newBuilder(artworkUri).timeout(Duration.ofSeconds(8L)).GET().build();
      HTTP.sendAsync(artworkRequest, BodyHandlers.ofByteArray()).whenComplete((imageResponse, imageError) -> {
         try {
            if (imageError != null) {
               this.reportError("Album artwork download failed: " + imageError.getClass().getSimpleName());
               return;
            }

            if (imageResponse.statusCode() < 200 || imageResponse.statusCode() >= 300) {
               this.reportError("Album artwork download returned HTTP " + imageResponse.statusCode());
               return;
            }

            if (imageResponse.body().length == 0) {
               this.reportError("Album artwork download returned an empty image");
               return;
            }

            if (this.track.equals(title) && this.artist.equals(artistName) && this.album.equals(albumName) && this.coverUrl.isBlank()) {
               this.coverBytes = imageResponse.body();
               this.coverBytesUrl = artworkUrl;
               this.coverUrl = artworkUrl;
               this.rejectedCoverUrl = "";
            }
         } finally {
            this.coverRequestInFlight.set(false);
         }
      });
   }

   private static String findAlbumArtwork(String responseBody, String title, String artistName) {
      JsonObject response = JsonParser.parseString(responseBody).getAsJsonObject();
      JsonArray results = response.getAsJsonArray("results");
      if (results == null) {
         return null;
      } else {
         String wantedTitle = normalizeArtworkText(title);
         String wantedArtist = normalizeArtworkText(artistName);

         for (JsonElement result : results) {
            if (result.isJsonObject()) {
               JsonObject item = result.getAsJsonObject();
               if (item.has("trackName") && item.has("artistName") && item.has("artworkUrl100")) {
                  String resultTitle = normalizeArtworkText(item.get("trackName").getAsString());
                  String resultArtist = normalizeArtworkText(item.get("artistName").getAsString());
                  if (wantedTitle.equals(resultTitle)
                     && (wantedArtist.equals(resultArtist) || wantedArtist.contains(resultArtist) || resultArtist.contains(wantedArtist))) {
                     return item.get("artworkUrl100").getAsString();
                  }
               }
            }
         }

         return null;
      }
   }

   private static String normalizeArtworkText(String value) {
      return value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
   }

   private static String findDeezerArtwork(String responseBody, String title, String artistName) {
      JsonObject response = JsonParser.parseString(responseBody).getAsJsonObject();
      JsonArray results = response.getAsJsonArray("data");
      if (results == null) {
         return null;
      } else {
         String wantedTitle = normalizeArtworkText(title);
         String wantedArtist = normalizeArtworkText(artistName);

         for (JsonElement result : results) {
            if (result.isJsonObject()) {
               JsonObject item = result.getAsJsonObject();
               if (item.has("title") && item.has("artist") && item.get("artist").isJsonObject() && item.has("album") && item.get("album").isJsonObject()) {
                  JsonObject albumInfo = item.getAsJsonObject("album");
                  if (albumInfo.has("cover_xl")) {
                     String resultTitle = normalizeArtworkText(item.get("title").getAsString());
                     String resultArtist = normalizeArtworkText(item.getAsJsonObject("artist").get("name").getAsString());
                     if (wantedTitle.equals(resultTitle)
                        && (wantedArtist.equals(resultArtist) || wantedArtist.contains(resultArtist) || resultArtist.contains(wantedArtist))) {
                        return albumInfo.get("cover_xl").getAsString();
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   private void syncWindowsCover(String coverKey) {
      if (this.showCover.isEnabled()) {
         if (coverKey == null || coverKey.isBlank()) {
            this.coverBytes = null;
            this.coverBytesUrl = "";
            this.coverUrl = "";
         } else if (!coverKey.equals(this.rejectedCoverUrl)) {
            if (!coverKey.equals(this.coverBytesUrl) || this.coverBytes == null || this.coverBytes.length <= 0) {
               try {
                  Path coverFile = WindowsMediaSession.coverFile();
                  if (coverFile == null || !Files.isRegularFile(coverFile)) {
                     this.coverBytes = null;
                     this.coverBytesUrl = "";
                     this.coverUrl = "";
                     return;
                  }

                  byte[] image = Files.readAllBytes(coverFile);
                  if (image.length == 0) {
                     throw new IOException("Windows media artwork file is empty");
                  }

                  this.coverBytes = image;
                  this.coverBytesUrl = coverKey;
                  this.coverUrl = coverKey;
                  this.rejectedCoverUrl = "";
               } catch (IOException var4) {
                  this.reportError("Windows media artwork could not be read: " + var4.getMessage());
               }
            }
         }
      }
   }

   private boolean sourceEnabled(String source) {
      if (source.contains("spotify")) {
         return this.sourceSpotify.isEnabled();
      } else if (source.contains("apple")) {
         return this.sourceAppleMusic.isEnabled();
      } else if (source.contains("youtube")) {
         return this.sourceYouTube.isEnabled();
      } else if (source.contains("amazon")) {
         return this.sourceAmazonMusic.isEnabled();
      } else if (source.contains("soundcloud")) {
         return this.sourceSoundCloud.isEnabled();
      } else if (source.contains("tidal")) {
         return this.sourceTidal.isEnabled();
      } else if (source.contains("cider")) {
         return this.sourceCider.isEnabled();
      } else {
         return source.contains("deezer") ? this.sourceDeezer.isEnabled() : this.allowOther.isEnabled();
      }
   }

   private static String sourceName(String source) {
      if (source != null && !source.isBlank()) {
         String normalized = source.toLowerCase(Locale.ROOT);
         if (normalized.contains("spotify")) {
            return "Spotify";
         } else if (normalized.contains("apple")) {
            return "Apple Music";
         } else if (normalized.contains("youtube")) {
            return "YouTube";
         } else if (normalized.contains("amazon")) {
            return "Amazon Music";
         } else if (normalized.contains("soundcloud")) {
            return "SoundCloud";
         } else if (normalized.contains("tidal")) {
            return "Tidal";
         } else if (normalized.contains("cider")) {
            return "Cider";
         } else {
            return normalized.contains("deezer") ? "Deezer" : source;
         }
      } else {
         return "Media";
      }
   }

   private void handlePlaybackResponse(HttpResponse<String> response) {
      if (response.statusCode() == 204) {
         this.hasPlayback = false;
         this.status = "Nothing playing";
         this.lastLoggedError = "";
      } else if (response.statusCode() != 200) {
         String message = response.statusCode() == 401 ? "Spotify token expired or unauthorized" : "Spotify API returned HTTP " + response.statusCode();
         this.reportError(message);
         this.status = response.statusCode() == 401 ? "Access token expired" : "Spotify API error";
         this.hasPlayback = false;
      } else {
         try {
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonObject item = root.getAsJsonObject("item");
            if (item == null || item.isJsonNull()) {
               this.hasPlayback = false;
               this.status = "Nothing playing";
               return;
            }

            String nextTrack = item.get("name").getAsString();
            this.mediaSource = "Spotify";
            JsonObject albumObject = item.getAsJsonObject("album");
            this.album = albumObject.get("name").getAsString();
            this.updateCoverUrl(albumObject);
            JsonArray artists = item.getAsJsonArray("artists");
            this.artist = artists.isEmpty() ? "" : artists.get(0).getAsJsonObject().get("name").getAsString();
            long nextProgress = root.has("progress_ms") && !root.get("progress_ms").isJsonNull() ? root.get("progress_ms").getAsLong() : 0L;
            long nextDuration = item.get("duration_ms").getAsLong();
            boolean nextPlaying = root.get("is_playing").getAsBoolean();
            this.syncProgress(nextTrack, nextProgress, nextDuration, nextPlaying, System.nanoTime());
            this.track = nextTrack;
            this.hasPlayback = true;
            this.status = "";
            this.lastLoggedError = "";
         } catch (IllegalStateException | UnsupportedOperationException | JsonParseException var12) {
            this.reportError("Spotify response could not be parsed: " + var12.getClass().getSimpleName());
            this.status = "Invalid Spotify response";
            this.hasPlayback = false;
         }
      }
   }

   private void updateCoverUrl(JsonObject albumObject) {
      JsonArray images = albumObject.getAsJsonArray("images");
      if (images != null && !images.isEmpty()) {
         JsonObject selected = null;
         int bestDifference = Integer.MAX_VALUE;

         for (JsonElement imageElement : images) {
            JsonObject image = imageElement.getAsJsonObject();
            if (image.has("url")) {
               int width = image.has("width") && !image.get("width").isJsonNull() ? image.get("width").getAsInt() : this.coverResolution.getInt();
               int difference = Math.abs(width - this.coverResolution.getInt());
               if (difference < bestDifference) {
                  bestDifference = difference;
                  selected = image;
               }
            }
         }

         if (selected == null) {
            this.coverUrl = "";
         } else {
            String url = selected.get("url").getAsString();
            this.coverUrl = url;
            if (!url.equals(this.requestedCoverUrl) && this.coverRequestInFlight.compareAndSet(false, true)) {
               this.requestedCoverUrl = url;
               HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L)).GET().build();
               HTTP.sendAsync(request, BodyHandlers.ofByteArray()).whenComplete((response, error) -> {
                  try {
                     if (error != null) {
                        this.reportError("Spotify cover request failed: " + error.getClass().getSimpleName());
                        return;
                     }

                     if (response.statusCode() < 200 || response.statusCode() >= 300) {
                        this.reportError("Spotify cover request returned HTTP " + response.statusCode());
                        return;
                     }

                     if (url.equals(this.requestedCoverUrl)) {
                        this.coverBytes = response.body();
                        this.coverBytesUrl = url;
                     }
                  } finally {
                     this.coverRequestInFlight.set(false);
                  }
               });
            }
         }
      } else {
         this.coverUrl = "";
         this.coverBytes = null;
      }
   }

   private void triggerControl(long window, int index, KeybindSetting key, String action) {
      int code = key.getKeyCode();
      boolean down = code != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
      if (down && !this.wasDown[index]) {
         this.sendControl(action);
      }

      this.wasDown[index] = down;
   }

   private void triggerSeek(long window, int index, KeybindSetting key, int direction) {
      int code = key.getKeyCode();
      boolean down = code != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
      if (down && !this.wasDown[index]) {
         this.sendSeek(direction);
      }

      this.wasDown[index] = down;
   }

   private void triggerPageToggle(long window) {
      int code = this.pageToggleKey.getKeyCode();
      boolean down = code != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
      if (down && !this.pageKeyWasDown) {
         this.overlayPage.select(this.overlayPage.getValue().equals("Track") ? "Lyrics" : "Track");
      }

      this.pageKeyWasDown = down;
   }

   private void sendSeek(int direction) {
      long step = (long)(this.seekStep.getFloat() * 1000.0F);
      long target = Math.max(0L, this.currentProgress() + (long)direction * step);
      if (this.durationMillis > 0L) {
         target = Math.min(target, this.durationMillis);
      }

      String token = this.accessToken.getValue().trim();
      if (token.isEmpty()) {
         WindowsMediaSession.seekTo(target);
      } else {
         HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/seek?position_ms=" + target))
            .timeout(Duration.ofSeconds(8L))
            .header("Authorization", "Bearer " + token)
            .PUT(BodyPublishers.noBody())
            .build();
         HTTP.sendAsync(request, BodyHandlers.discarding()).exceptionally(error -> {
            this.reportError("Spotify seek failed: " + error.getClass().getSimpleName());
            return null;
         });
      }

      this.progressMillis = target;
      this.progressSyncedAtNanos = System.nanoTime();
   }

   private void syncProgress(String nextTrack, long nextProgress, long nextDuration, boolean nextPlaying, long sampledAtNanos) {
      long nowNanos = System.nanoTime();
      if (sampledAtNanos <= 0L || sampledAtNanos != this.lastProgressSampleNanos) {
         if (sampledAtNanos > 0L) {
            this.lastProgressSampleNanos = sampledAtNanos;
         }

         long syncAtNanos = sampledAtNanos > 0L ? sampledAtNanos : nowNanos;
         if (this.hasPlayback && this.playing && nextPlaying && this.track.equals(nextTrack)) {
            long expected = this.currentProgress();
            long lag = expected - nextProgress;
            long staleSampleLimitNanos = Math.max(2000L, (long)this.updateInterval.getInt() * 1000L) * 1000000L;
            if (lag > 0L && lag <= staleSampleLimitNanos / 1000000L) {
               nextProgress = expected;
               syncAtNanos = nowNanos;
            }
         }

         this.durationMillis = Math.max(0L, nextDuration);
         this.progressMillis = Math.max(0L, Math.min(nextProgress, this.durationMillis > 0L ? this.durationMillis : Long.MAX_VALUE));
         this.playing = nextPlaying;
         this.progressSyncedAtNanos = syncAtNanos;
      }
   }

   private long currentProgress() {
      long base = this.progressMillis;
      if (this.playing && this.progressSyncedAtNanos > 0L) {
         base += Math.max(0L, System.nanoTime() - this.progressSyncedAtNanos) / 1000000L;
      }

      if (this.durationMillis > 0L) {
         base = Math.min(base, this.durationMillis);
      }

      return base;
   }

   private void sendControl(String action) {
      String token = this.accessToken.getValue().trim();
      if (!token.isEmpty()) {
         String method;
         String endpoint;
         switch (action) {
            case "previous":
               method = "POST";
               endpoint = "previous";
               break;
            case "next":
               method = "POST";
               endpoint = "next";
               break;
            default:
               method = "PUT";
               endpoint = this.playing ? "pause" : "play";
         }

         Builder builder = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/" + endpoint))
            .timeout(Duration.ofSeconds(8L))
            .header("Authorization", "Bearer " + token);
         HttpRequest request = method.equals("POST") ? builder.POST(BodyPublishers.noBody()).build() : builder.PUT(BodyPublishers.noBody()).build();
         HTTP.sendAsync(request, BodyHandlers.discarding()).thenAccept(response -> {
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
               this.playing = endpoint.equals("play") || endpoint.equals("next") || endpoint.equals("previous");
            } else {
               this.reportError("Spotify playback control returned HTTP " + response.statusCode());
               this.status = "Spotify control unavailable";
            }
         }).exceptionally(error -> {
            this.reportError("Spotify control failed: " + error.getClass().getSimpleName());
            this.status = "Spotify control failed";
            return null;
         });
      } else {
         WindowsMediaSession.control(!action.equals("play-pause") && !action.equals("playpause") ? action : "playpause");
         if (action.equals("play-pause")) {
            this.playing = !this.playing;
         }
      }
   }

   private void reportError(String message) {
      if (!message.equals(this.lastLoggedError)) {
         System.err.println("[OctoClient] " + message);
         this.lastLoggedError = message;
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      boolean activePlayback = this.hasPlayback;
      if (!this.autoHide.isEnabled() || activePlayback) {
         String title = activePlayback
            ? this.track
            : (
               this.sourceSpotify.isEnabled()
                  ? this.status
                  : (this.hasExternalSourceEnabled() ? "Selected source is not integrated" : "Spotify source disabled")
            );
         boolean textVisible = this.showText.isEnabled();
         String artistLine = textVisible && activePlayback && this.showArtist.isEnabled() && !this.artist.isBlank() ? this.artist : null;
         String albumLine = textVisible && activePlayback && this.showAlbum.isEnabled() && !this.album.isBlank() ? this.album : null;
         String sourceLine = textVisible && this.nametagVisibility.isEnabled() ? this.mediaSource : null;
         String elapsedTime = this.formatTime(this.currentProgress());
         String trackLength = this.durationMillis > 0L ? this.formatTime(this.durationMillis) : "--:--";
         String timeLine = textVisible && activePlayback && this.showTimeLabels.isEnabled() ? elapsedTime + " / " + trackLength : null;
         boolean navigationVisible = this.showLyricsNavigation.isEnabled();
         boolean lyricsPage = navigationVisible && this.overlayPage.getValue().equals("Lyrics");
         String lyricLine = null;
         if (textVisible && lyricsPage && activePlayback && lyricLine == null) {
            lyricLine = "No lyric line right now";
         }

         int pad = 7;
         int lineHeight = ctx.textHeight() + 2;
         int navigationHeight = navigationVisible ? lineHeight + 4 : 0;
         boolean coverAvailable = this.showCover.isEnabled() && !this.coverUrl.isBlank() && activePlayback;
         int imageSize = coverAvailable ? (this.layout.getValue().equals("Cover") ? 52 : 36) : 0;
         if (textVisible || coverAvailable || navigationVisible || activePlayback && this.showProgress.isEnabled()) {
            String renderedTitle = textVisible
               ? (
                  this.marquee.isEnabled()
                     ? this.marqueeText(
                        title, Math.max(4, (this.dynamicPadding.isEnabled() ? 220 : this.fixedWidth.getInt()) / Math.max(1, ctx.textWidth("M")) - 4)
                     )
                     : title
               )
               : "";
            int textWidth = ctx.textWidth(renderedTitle);
            if (artistLine != null) {
               textWidth = Math.max(textWidth, ctx.textWidth(artistLine));
            }

            if (albumLine != null) {
               textWidth = Math.max(textWidth, ctx.textWidth(albumLine));
            }

            if (sourceLine != null) {
               textWidth = Math.max(textWidth, ctx.textWidth(sourceLine));
            }

            if (timeLine != null) {
               textWidth = Math.max(textWidth, ctx.textWidth(timeLine));
            }

            if (lyricLine != null) {
               textWidth = Math.max(textWidth, ctx.textWidth(lyricLine));
            }

            int lines = (renderedTitle.isEmpty() ? 0 : 1)
               + (sourceLine == null ? 0 : 1)
               + (artistLine == null ? 0 : 1)
               + (albumLine == null ? 0 : 1)
               + (timeLine == null ? 0 : 1)
               + (lyricLine == null ? 0 : 1);
            lines = Math.max(1, lines);
            int naturalWidth = Math.max(imageSize > 0 ? imageSize + pad * 2 : 110, textWidth + pad * 2 + (imageSize > 0 ? imageSize + pad : 0));
            int naturalHeight = pad * 2
               + navigationHeight
               + Math.max(lines * lineHeight, imageSize)
               + (activePlayback && this.showProgress.isEnabled() ? 4 : 0);
            int panelWidth = this.dynamicPadding.isEnabled() ? naturalWidth : this.fixedWidth.getInt();
            int panelHeight = this.dynamicPadding.isEnabled() ? naturalHeight : this.fixedHeight.getInt();
            this.width = (float)panelWidth;
            this.height = (float)panelHeight;
            this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
            this.ensureCoverTexture(ctx);
            float contentY = this.y + (float)pad;
            if (navigationVisible) {
               float navY = this.y + (float)pad;
               float tabWidth = ((float)panelWidth - (float)pad * 2.0F) / 2.0F;
               ctx.fill(
                  this.x + (float)pad,
                  navY,
                  this.x + (float)pad + tabWidth,
                  navY + (float)lineHeight + 2.0F,
                  Theme.withAlpha(lyricsPage ? PX_VIOLET : this.color(), 70)
               );
               ctx.fill(
                  this.x + (float)pad + tabWidth,
                  navY,
                  this.x + (float)panelWidth - (float)pad,
                  navY + (float)lineHeight + 2.0F,
                  Theme.withAlpha(lyricsPage ? this.color() : PX_VIOLET, 70)
               );
               pxText(ctx, "TRACK", this.x + (float)pad + ((tabWidth - (float)ctx.textWidth("TRACK")) / 2.0F), navY + 1.0F, lyricsPage ? PX_LABEL : PX_TEXT);
               pxText(
                  ctx,
                  "LYRICS",
                  this.x + (float)pad + tabWidth + (tabWidth - (float)ctx.textWidth("LYRICS")) / 2.0F,
                  navY + 1.0F,
                  lyricsPage ? PX_TEXT : PX_LABEL
               );
               contentY += (float)navigationHeight;
            }

            int line = 0;
            float textX = this.x + (float)pad + (float)imageSize + (float)(imageSize > 0 ? pad : 0);
            if (this.layout.getValue().equals("Centered")) {
               int textAreaWidth = panelWidth - pad * 2 - (imageSize > 0 ? imageSize + pad : 0);
               textX += Math.max(0.0F, (float)(textAreaWidth - ctx.textWidth(renderedTitle)) / 2.0F);
            }

            int textColor = activePlayback ? PX_TEXT : PX_LABEL;
            if (imageSize > 0 && this.coverTexture != null && this.registeredCoverUrl.equals(this.coverUrl) && !isPreviewTransparent()) {
               int coverX = (int)this.x + pad;
               int coverY = (int)contentY;
               ctx.gfx.blit(this.coverTexture, coverX, coverY, coverX + imageSize, coverY + imageSize, 0.0F, 1.0F, 0.0F, 1.0F);
            }

            if (textVisible) {
               ctx.enableScissor(textX, contentY, this.x + (float)panelWidth - (float)pad, this.y + (float)panelHeight - (float)pad);

               try {
                  if (!renderedTitle.isEmpty()) {
                     pxText(ctx, renderedTitle, textX, contentY + (float)(line * lineHeight), textColor);
                     line++;
                  }

                  if (sourceLine != null) {
                     pxText(ctx, sourceLine, textX, contentY + (float)(line++ * lineHeight), PX_LABEL);
                  }

                  if (artistLine != null) {
                     pxText(ctx, artistLine, textX, contentY + (float)(line++ * lineHeight), PX_TEXT);
                  }

                  if (albumLine != null) {
                     pxText(ctx, albumLine, textX, contentY + (float)(line++ * lineHeight), PX_LABEL);
                  }

                  if (lyricLine != null) {
                     pxText(ctx, lyricLine, textX, contentY + (float)(line++ * lineHeight), PX_TEXT);
                  }

                  if (timeLine != null) {
                     pxText(ctx, timeLine, textX, contentY + (float)(line * lineHeight), PX_LABEL);
                  }
               } finally {
                  ctx.disableScissor();
               }
            }

            if (activePlayback && this.showProgress.isEnabled() && this.durationMillis > 0L && !isEditorPreview()) {
               int barY = (int)this.y + panelHeight - 4;
               int barW = (int)Math.round(
                  (double)(panelWidth - pad * 2) * Math.min(1.0, Math.max(0.0, (double)this.currentProgress() / (double)this.durationMillis))
               );
               ctx.fill(this.x + (float)pad, (float)barY, this.x + (float)panelWidth - (float)pad, (float)(barY + 2), Theme.withAlpha(PX_VIOLET, 100));
               ctx.fill(this.x + (float)pad, (float)barY, this.x + (float)pad + (float)barW, (float)(barY + 2), this.color());
            }
         } else {
            this.width = 0.0F;
            this.height = 0.0F;
         }
      }
   }

   private String marqueeText(String value, int maxCharacters) {
      if (value.length() <= maxCharacters) {
         return value;
      } else {
         String scrolling = value + "     " + value;
         int offset = (int)(System.currentTimeMillis() / 250L % (long)(value.length() + 5));
         return scrolling.substring(offset, Math.min(scrolling.length(), offset + maxCharacters));
      }
   }

   private String formatTime(long millis) {
      long seconds = Math.max(0L, millis / 1000L);
      return String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L);
   }

   private boolean hasExternalSourceEnabled() {
      return this.sourceAppleMusic.isEnabled()
         || this.sourceYouTube.isEnabled()
         || this.sourceAmazonMusic.isEnabled()
         || this.sourceSoundCloud.isEnabled()
         || this.sourceTidal.isEnabled()
         || this.sourceCider.isEnabled()
         || this.sourceDeezer.isEnabled()
         || this.allowOther.isEnabled();
   }

   private void ensureCoverTexture(HudDrawContext ctx) {
      byte[] imageBytes = this.coverBytes;
      String url = this.coverUrl;
      if (imageBytes != null && imageBytes.length != 0 && !url.isEmpty() && url.equals(this.coverBytesUrl) && !url.equals(this.registeredCoverUrl)) {
         try {
            byte[] pngBytes = normalizeCoverImage(imageBytes);

            try (ByteArrayInputStream input = new ByteArrayInputStream(pngBytes)) {
               NativeImage image = NativeImage.read(input);
               this.coverTexture = Identifier.fromNamespaceAndPath("octoclient", "spotify_cover");
               ctx.mc.getTextureManager().register(this.coverTexture, new DynamicTexture(() -> "OctoClient Spotify cover", image));
               this.registeredCoverUrl = url;
            }
         } catch (IOException var10) {
            this.rejectedCoverUrl = url;
            this.coverBytes = null;
            this.coverBytesUrl = "";
            this.coverUrl = "";
            this.coverTexture = null;
            this.registeredCoverUrl = "";
            this.reportError("Album artwork could not be decoded: " + var10.getMessage());
         }
      }
   }

   private static byte[] normalizeCoverImage(byte[] bytes) throws IOException {
      BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
      if (image == null) {
         throw new IOException("Unsupported image format");
      } else {
         byte[] var3;
         try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", output)) {
               throw new IOException("PNG encoder is unavailable");
            }

            var3 = output.toByteArray();
         } finally {
            image.flush();
         }

         return var3;
      }
   }
}
