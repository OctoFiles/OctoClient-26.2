package dev.octoclient.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class WindowsMediaSession {
   private static final char SEP = '\u001f';
   private static final String COVER_FILE = "octoclient_cover.png";
   private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   private static volatile WindowsMediaSession.Info last = WindowsMediaSession.Info.NONE;
   private static volatile Process process;
   private static volatile long nextStartAttempt;
   private static volatile boolean stopping;

   private WindowsMediaSession() {
   }

   public static WindowsMediaSession.Info info() {
      if (!WINDOWS) {
         return LinuxMediaSession.info();
      } else {
         ensureRunning();
         return last;
      }
   }

   public static Path coverFile() {
      if (!WINDOWS) {
         return LinuxMediaSession.coverFile();
      } else {
         String tmp = System.getProperty("java.io.tmpdir");
         return tmp == null ? null : Path.of(tmp, "octoclient_cover.png");
      }
   }

   private static synchronized void ensureRunning() {
      if (process == null || !process.isAlive()) {
         long now = System.currentTimeMillis();
         if (now >= nextStartAttempt) {
            nextStartAttempt = now + 10000L;

            try {
               Path script = extractScript();
               ProcessBuilder builder = new ProcessBuilder(
                  "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString()
               );
               builder.redirectErrorStream(true);
               Process started = builder.start();
               process = started;
               stopping = false;
               Thread reader = new Thread(() -> readLoop(started), "octoclient-media-session");
               reader.setDaemon(true);
               reader.start();
            } catch (IOException var6) {
               process = null;
            }
         }
      }
   }

   private static Path extractScript() throws IOException {
      Path target = Files.createTempFile("octoclient_media_session", ".ps1");

      try (InputStream input = WindowsMediaSession.class.getResourceAsStream("/assets/octoclient/media_session.ps1")) {
         if (input == null) {
            throw new IOException("media_session.ps1 missing from resources");
         }

         Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
      }

      target.toFile().deleteOnExit();
      return target;
   }

   private static void readLoop(Process started) {
      try {
         String line;
         try (BufferedReader reader = new BufferedReader(new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8))) {
            while ((line = reader.readLine()) != null && !stopping) {
               parse(line.trim());
            }
         } catch (IOException var11) {
         }
      } finally {
         if (process == started) {
            process = null;
         }
      }
   }

   private static void parse(String line) {
      if (!line.isEmpty()) {
         if (line.startsWith("ERROR:")) {
            System.err.println("[OctoClient] Media-session artwork error: " + line.substring("ERROR:".length()).trim());
         } else if (line.equals("NONE")) {
            last = new WindowsMediaSession.Info("", "", "", "", false, 0L, 0L, "", System.nanoTime());
         } else {
            String[] parts = line.split(String.valueOf('\u001f'), -1);
            if (parts.length >= 7) {
               long position = parseLong(parts[5]);
               long duration = parseLong(parts[6]);
               String coverKey = parts.length > 7 ? parts[7] : "";
               last = new WindowsMediaSession.Info(
                  parts[0],
                  parts[1],
                  parts[2],
                  parts[3],
                  parts[4].toLowerCase(Locale.ROOT).contains("playing"),
                  position,
                  duration,
                  coverKey,
                  System.nanoTime()
               );
            }
         }
      }
   }

   public static void control(String action) {
      if (!WINDOWS) {
         LinuxMediaSession.control(action);
      } else {
         String command = switch (action) {
            case "next" -> "$null = Await ($s.TrySkipNextAsync()) ([bool])";
            case "previous" -> "$null = Await ($s.TrySkipPreviousAsync()) ([bool])";
            default -> "$null = Await ($s.TryTogglePlayPauseAsync()) ([bool])";
         };
         run(setup() + "$s = $mgr.GetCurrentSession(); if ($null -eq $s) { exit }\n" + command);
      }
   }

   public static void seekTo(long millis) {
      if (!WINDOWS) {
         LinuxMediaSession.seekTo(millis);
      } else {
         long ticks = Math.max(0L, millis) * 10000L;
         run(setup() + "$s = $mgr.GetCurrentSession(); if ($null -eq $s) { exit }\n$null = Await ($s.TryChangePlaybackPositionAsync(" + ticks + ")) ([bool])");
      }
   }

   private static String setup() {
      return "[Console]::OutputEncoding=[System.Text.Encoding]::UTF8\n$ErrorActionPreference='SilentlyContinue'\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\n$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]\nfunction Await($WinRtTask, $ResultType) { $asTask = $asTaskGeneric.MakeGenericMethod($ResultType); $netTask = $asTask.Invoke($null, @($WinRtTask)); $netTask.Wait(-1) | Out-Null; $netTask.Result }\n$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]\n$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])\n";
   }

   private static void run(String script) {
      ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", script);
      builder.redirectErrorStream(true);
      Process controlProcess = null;

      try {
         controlProcess = builder.start();
         controlProcess.getOutputStream().close();
         if (!controlProcess.waitFor(8L, TimeUnit.SECONDS)) {
            controlProcess.destroyForcibly();
         }
      } catch (InterruptedException | IOException var7) {
         if (var7 instanceof InterruptedException) {
            Thread.currentThread().interrupt();
         }
      } finally {
         if (controlProcess != null) {
            controlProcess.destroy();
         }
      }
   }

   private static long parseLong(String value) {
      try {
         return Long.parseLong(value.trim());
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   public static void shutdown() {
      if (!WINDOWS) {
         LinuxMediaSession.shutdown();
      } else {
         stopping = true;
         Process current = process;
         process = null;
         if (current != null) {
            current.destroy();
         }
      }
   }

   static {
      Runtime.getRuntime().addShutdownHook(new Thread(WindowsMediaSession::shutdown, "octoclient-media-session-shutdown"));
   }

   public static record Info(
      String source, String title, String artist, String album, boolean playing, long positionMillis, long durationMillis, String coverKey, long polledAtNanos
   ) {
      public static final WindowsMediaSession.Info NONE = new WindowsMediaSession.Info("", "", "", "", false, 0L, 0L, "", 0L);
   }
}
