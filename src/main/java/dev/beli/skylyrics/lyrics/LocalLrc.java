package dev.beli.skylyrics.lyrics;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class LocalLrc {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   static final int MAX_BYTES = 1048576;
   private static final String[] ENDINGS = new String[]{".lrc", ".LRC", ".txt"};
   static final long READ_TIMEOUT_MS = 2000L;

   private LocalLrc() {
   }

   static boolean isFileAddress(@Nullable String uri) {
      return uri != null && uri.regionMatches(true, 0, "file://", 0, 7);
   }

   @Nullable
   static String read(@Nullable String uri) {
      Path song = songFile(uri);
      if (song == null) {
         return null;
      } else {
         String name = song.getFileName().toString();
         int dot = name.lastIndexOf(46);
         if (dot > 0 && ending(name.substring(dot + 1))) {
            String stem = name.substring(0, dot);
            Path folder = song.getParent();
            if (folder == null) {
               return null;
            } else {
               for (String ending : ENDINGS) {
                  try {
                     String text = readFile(folder.resolve(stem + ending));
                     if (text != null && timed(text)) {
                        return text;
                     }
                  } catch (InvalidPathException | SecurityException | IOException var11) {
                     LOG.debug("Couldn't read the lyrics file beside a song: {}", var11.toString());
                  }
               }

               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static boolean ending(String s) {
      if (!s.isEmpty() && s.length() <= 5) {
         for (int i = 0; i < s.length(); i++) {
            if (!Character.isLetterOrDigit(s.charAt(i))) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @Nullable
   static Path songFile(@Nullable String uri) {
      if (!isFileAddress(uri)) {
         return null;
      } else {
         String path;
         try {
            URI u = new URI(uri);
            String authority = u.getAuthority();
            if (authority != null && !authority.isEmpty() && !authority.equalsIgnoreCase("localhost")) {
               return null;
            }

            path = u.getPath();
         } catch (URISyntaxException var6) {
            String rest = uri.substring("file://".length());
            if (rest.regionMatches(true, 0, "localhost/", 0, 10)) {
               rest = rest.substring("localhost".length());
            }

            path = rest;
         }

         if (path != null && path.startsWith("/") && path.indexOf(0) < 0) {
            if (!path.startsWith("//") && (path.indexOf(92) < 0 || File.separatorChar != '\\')) {
               try {
                  Path file = Path.of(new URI("file", null, path, null));
                  if (file.isAbsolute() && file.getFileName() != null) {
                     for (Path part : file) {
                        if (part.toString().equals("..")) {
                           return null;
                        }
                     }

                     return file;
                  } else {
                     return null;
                  }
               } catch (IllegalArgumentException | FileSystemNotFoundException | URISyntaxException var5) {
                  return null;
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   @Nullable
   private static String readFile(Path file) throws IOException {
      BasicFileAttributes attributes;
      try {
         attributes = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      } catch (NoSuchFileException var7) {
         return null;
      }

      if (attributes.isRegularFile() && attributes.size() <= 1048576L) {
         byte[] bytes;
         try (InputStream in = Files.newInputStream(file, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            bytes = in.readNBytes(1048577);
         }

         return bytes.length > 1048576 ? null : decode(bytes);
      } else {
         return null;
      }
   }

   @Nullable
   private static String decode(byte[] bytes) {
      Charset charset = StandardCharsets.UTF_8;
      int skip = 0;
      if (bytes.length >= 2 && (bytes[0] & 255) == 254 && (bytes[1] & 255) == 255) {
         charset = StandardCharsets.UTF_16BE;
         skip = 2;
      } else if (bytes.length >= 2 && (bytes[0] & 255) == 255 && (bytes[1] & 255) == 254) {
         charset = StandardCharsets.UTF_16LE;
         skip = 2;
      } else if (bytes.length >= 3 && (bytes[0] & 255) == 239 && (bytes[1] & 255) == 187 && (bytes[2] & 255) == 191) {
         skip = 3;
      } else if (bytes.length >= 4 && bytes[0] != 0 && bytes[1] == 0 && bytes[2] != 0 && bytes[3] == 0) {
         charset = StandardCharsets.UTF_16LE;
      } else if (bytes.length >= 4 && bytes[0] == 0 && bytes[1] != 0 && bytes[2] == 0 && bytes[3] != 0) {
         charset = StandardCharsets.UTF_16BE;
      }

      try {
         return charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, skip, bytes.length - skip))
            .toString();
      } catch (CharacterCodingException var4) {
         return null;
      }
   }

   private static boolean timed(String text) {
      Lyrics lyrics = LrcParser.parseSynced(text);
      return lyrics.synced() && !lyrics.isEmpty();
   }

   static final class Timed {
      private final Function<String, String> reader;
      private final long timeoutMs;
      private final AtomicBoolean running = new AtomicBoolean();
      private final AtomicBoolean told = new AtomicBoolean();

      Timed() {
         this(LocalLrc::read, 2000L);
      }

      Timed(Function<String, String> reader, long timeoutMs) {
         this.reader = reader;
         this.timeoutMs = timeoutMs;
      }

      boolean stuck() {
         return this.running.get();
      }

      String read(String uri) {
         if (!LocalLrc.isFileAddress(uri)) {
            return null;
         } else if (!this.running.compareAndSet(false, true)) {
            return null;
         } else {
            FutureTask<String> job = new FutureTask<>(() -> {
               String var2x;
               try {
                  var2x = this.reader.apply(uri);
               } finally {
                  this.running.set(false);
               }

               return var2x;
            });

            try {
               Thread t = new Thread(job, "SkyLyrics local lyrics file");
               t.setDaemon(true);
               t.start();
            } catch (OutOfMemoryError | RuntimeException var4) {
               this.running.set(false);
               return null;
            }

            try {
               return job.get(this.timeoutMs, TimeUnit.MILLISECONDS);
            } catch (TimeoutException var5) {
               job.cancel(true);
               if (this.told.compareAndSet(false, true)) {
                  LocalLrc.LOG
                     .warn(
                        "The lyrics file beside a song took over {} ms to read (a network drive that doesn't answer?). Lyrics sites are asked instead",
                        this.timeoutMs
                     );
               }

               return null;
            } catch (InterruptedException var6) {
               job.cancel(true);
               Thread.currentThread().interrupt();
               return null;
            } catch (ExecutionException var7) {
               LocalLrc.LOG.debug("Couldn't read the lyrics file beside a song: {}", var7.toString());
               return null;
            }
         }
      }
   }
}
