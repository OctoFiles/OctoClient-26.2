package dev.octoclient.util;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

final class LinuxMediaSession {
   private static final char SEP = '\u001f';
   private static final String COVER_FILE = "octoclient_cover.png";
   private static final long COMMAND_TIMEOUT_MS = 1500L;
   private static final long REFRESH_MS = 400L;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "octoclient-mpris");
      thread.setDaemon(true);
      return thread;
   });
   private static final AtomicBoolean POLLING = new AtomicBoolean();
   private static volatile WindowsMediaSession.Info last = WindowsMediaSession.Info.NONE;
   private static volatile long pollRequestedAt;
   private static volatile String chosenPlayer = "";
   private static volatile String chosenArt = "";
   private static volatile Path coverPath;

   private LinuxMediaSession() {
   }

   static WindowsMediaSession.Info info() {
      long now = System.nanoTime();
      if (now - pollRequestedAt >= 400000000L && POLLING.compareAndSet(false, true)) {
         pollRequestedAt = now;
         WORKER.execute(LinuxMediaSession::poll);
      }

      return last;
   }

   private static void poll() {
      try {
         last = readPlayers();
      } catch (Throwable var4) {
      } finally {
         POLLING.set(false);
      }
   }

   private static WindowsMediaSession.Info readPlayers() {
      List<String> players = lines(run("playerctl", "-l"));
      if (players.isEmpty()) {
         clearCover();
         return WindowsMediaSession.Info.NONE;
      } else {
         String format = "{{xesam:title}}\u001f{{xesam:artist}}\u001f{{xesam:album}}\u001f{{mpris:length}}\u001f{{position}}\u001f{{xesam:url}}\u001f{{mpris:artUrl}}";
         List<LinuxMediaSession.Candidate> candidates = new ArrayList<>();

         for (String player : players) {
            String status = run("playerctl", "-p", player, "status");
            if (!status.isBlank()) {
               String meta = run("playerctl", "-p", player, "metadata", "--format", format);
               String[] parts = meta.split(String.valueOf('\u001f'), -1);
               if (parts.length >= 7) {
                  String title = part(parts, 0);
                  if (!title.isBlank()) {
                     String artist = part(parts, 1);
                     if (artist.isBlank()) {
                        String[] split = title.split("\\s*[\\u2022\\u00B7]\\s*", 2);
                        if (split.length == 2 && !split[0].isBlank() && !split[1].isBlank()) {
                           title = split[0].strip();
                           artist = split[1].strip();
                        }
                     }

                     String url = part(parts, 5);
                     boolean playing = status.toLowerCase(Locale.ROOT).contains("playing");
                     String source = sourceOf(player, url);
                     candidates.add(
                        new LinuxMediaSession.Candidate(
                           player,
                           title,
                           artist,
                           part(parts, 2),
                           parseLong(part(parts, 3)) / 1000L,
                           parseLong(part(parts, 4)) / 1000L,
                           playing,
                           source,
                           part(parts, 6)
                        )
                     );
                  }
               }
            }
         }

         LinuxMediaSession.Candidate best = null;
         int bestScore = Integer.MIN_VALUE;

         for (LinuxMediaSession.Candidate candidate : candidates) {
            int score = candidate.score();
            if (best == null || score > bestScore) {
               best = candidate;
               bestScore = score;
            }
         }

         if (best == null) {
            clearCover();
            return WindowsMediaSession.Info.NONE;
         } else {
            chosenPlayer = best.player();
            if (!best.art().equals(chosenArt)) {
               chosenArt = best.art();
               copyCover(best.art());
            }

            return new WindowsMediaSession.Info(
               best.source(),
               best.title(),
               best.artist(),
               best.album(),
               best.playing(),
               best.positionMs(),
               best.lengthMs(),
               best.art().isBlank() ? "" : best.art(),
               System.nanoTime()
            );
         }
      }
   }

   private static String part(String[] parts, int index) {
      return index < parts.length ? parts[index] : "";
   }

   private static String sourceOf(String player, String url) {
      String link = url.toLowerCase(Locale.ROOT);
      String name = player.toLowerCase(Locale.ROOT);
      // Spotube plays Spotify tracks and reports itself as "spotube" with a YouTube stream URL, so check the player name first.
      if (link.contains("spotify") || name.contains("spotify") || name.contains("spotube")) {
         return "spotify";
      } else if (link.contains("youtube") || link.contains("youtu.be")) {
         return "youtube";
      } else if (link.contains("soundcloud")) {
         return "soundcloud";
      } else if (link.contains("music.apple") || link.contains("itunes.apple")) {
         return "apple";
      } else if (link.contains("amazon")) {
         return "amazon";
      } else if (link.contains("tidal")) {
         return "tidal";
      } else {
         return link.contains("deezer") ? "deezer" : player;
      }
   }

   private static List<String> lines(String output) {
      List<String> result = new ArrayList<>();

      for (String line : output.split("\\R")) {
         String trimmed = line.strip();
         if (!trimmed.isEmpty()) {
            result.add(trimmed);
         }
      }

      return result;
   }

   private static long parseLong(String value) {
      try {
         return Long.parseLong(value.strip());
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   private static String run(String... command) {
      ProcessBuilder builder = new ProcessBuilder(command);
      builder.redirectErrorStream(true);
      Process process = null;

      String ignored;
      try {
         process = builder.start();
         process.getOutputStream().close();
         if (process.waitFor(1500L, TimeUnit.MILLISECONDS)) {
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
         }

         ignored = "";
      } catch (Exception var8) {
         return "";
      } finally {
         if (process != null) {
            process.destroy();
         }
      }

      return ignored;
   }

   private static void copyCover(String art) {
      coverPath = null;
      if (!art.isBlank()) {
         try {
            Path source;
            if (art.startsWith("file:")) {
               source = Path.of(URI.create(art));
            } else {
               if (!art.startsWith("/")) {
                  return;
               }

               source = Path.of(art);
            }

            if (!Files.isRegularFile(source)) {
               return;
            }

            String tmp = System.getProperty("java.io.tmpdir");
            if (tmp == null) {
               return;
            }

            Path target = Path.of(tmp, "octoclient_cover.png");
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            coverPath = target;
         } catch (Exception var4) {
         }
      }
   }

   private static void clearCover() {
      chosenArt = "";
      coverPath = null;
   }

   static Path coverFile() {
      Path path = coverPath;
      return path != null && Files.isRegularFile(path) ? path : null;
   }

   static void control(String action) {
      String player = chosenPlayer;
      if (!player.isBlank()) {
         WORKER.execute(() -> {
            String[] var10000 = new String[]{"playerctl", "-p", player, null};

            var10000[3] = switch (action) {
               case "next" -> "next";
               case "previous" -> "previous";
               default -> "play-pause";
            };
            run(var10000);
         });
      }
   }

   static void seekTo(long millis) {
      String player = chosenPlayer;
      if (!player.isBlank()) {
         WORKER.execute(() -> {
            double seconds = (double)Math.max(0L, millis) / 1000.0;
            run("playerctl", "-p", player, "position", String.format(Locale.ROOT, "%.3f", seconds));
         });
      }
   }

   static void shutdown() {
      chosenPlayer = "";
      clearCover();
      POLLING.set(false);
      WORKER.shutdownNow();
   }

   private static record Candidate(
      String player, String title, String artist, String album, long lengthMs, long positionMs, boolean playing, String source, String art
   ) {
      int score() {
         int score = this.playing ? 10 : 0;
         score++;
         if (!this.artist.isBlank()) {
            score += 4;
         }

         if (!this.album.isBlank()) {
            score += 2;
         }

         if ("spotify".equals(this.source)) {
            score += 2;
         }

         if (this.positionMs > 0L) {
            score++;
         }

         if (!this.art.isBlank()) {
            score++;
         }

         return score;
      }
   }
}
