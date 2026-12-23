package dev.beli.skylyrics.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class SafeFile {
   public static final int TRIES = 6;
   public static final long PAUSE_MS = 25L;
   public static final int READ_TRIES = 3;
   public static final long READ_PAUSE_MS = 150L;
   public static final long MAX_SMALL_FILE = 1000000L;
   public static final long MAX_SETTINGS_FILE = 10000000L;

   private SafeFile() {
   }

   public static String readText(Path file) throws IOException {
      return readText(file, f -> Files.readString(f, StandardCharsets.UTF_8), 3, 150L);
   }

   public static String readText(Path file, SafeFile.Reader reader, int tries, long pauseMs) throws IOException {
      IOException last = null;

      for (int i = 0; i < tries; i++) {
         try {
            return reader.read(file);
         } catch (NoSuchFileException | CharacterCodingException var10) {
            throw var10;
         } catch (IOException var11) {
            last = var11;
            if (i + 1 < tries && pauseMs > 0L) {
               try {
                  Thread.sleep(pauseMs);
               } catch (InterruptedException var9) {
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }
      }

      throw last != null ? last : new IOException("Couldn't read " + file);
   }

   private static Path freeBadName(Path file) {
      Path target = file.resolveSibling(file.getFileName() + ".bad");

      for (int i = 1; Files.exists(target) && i <= 9; i++) {
         target = file.resolveSibling(file.getFileName() + ".bad." + i);
      }

      return Files.exists(target) ? null : target;
   }

   public static Path moveAside(Path file) throws IOException {
      Path target = freeBadName(file);
      if (target == null) {
         throw new IOException("No free name to move " + file + " aside");
      } else {
         Files.move(file, target);
         return target;
      }
   }

   public static Path keepBad(Path file) throws IOException {
      Path earlier = copyOf(file);
      if (earlier != null) {
         return earlier;
      } else {
         Path target = freeBadName(file);
         if (target == null) {
            Path oldest = null;
            long oldestTime = Long.MAX_VALUE;

            for (int i = 0; i <= 9; i++) {
               Path p = file.resolveSibling(file.getFileName() + (i == 0 ? ".bad" : ".bad." + i));
               long time = Files.getLastModifiedTime(p).toMillis();
               if (time < oldestTime) {
                  oldest = p;
                  oldestTime = time;
               }
            }

            target = oldest;
         }

         Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
         return target;
      }
   }

   private static Path copyOf(Path file) throws IOException {
      long size = Files.size(file);

      for (int i = 0; i <= 9; i++) {
         Path p = file.resolveSibling(file.getFileName() + (i == 0 ? ".bad" : ".bad." + i));

         try {
            if (Files.size(p) == size && Files.mismatch(file, p) == -1L) {
               return p;
            }
         } catch (IOException var6) {
         }
      }

      return null;
   }

   public static boolean tooBig(Path file) {
      return tooBig(file, 1000000L);
   }

   public static boolean tooBig(Path file, long limit) {
      try {
         return Files.size(file) > limit;
      } catch (IOException var4) {
         return false;
      }
   }

   public static void writeDurably(Path tmp, String text) throws IOException {
      writeDurably(tmp, text, true);
   }

   public static void writeDurably(Path tmp, String text, boolean force) throws IOException {
      byte[] bytes = text.getBytes(StandardCharsets.UTF_8);

      try (FileChannel channel = FileChannel.open(tmp, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
         ByteBuffer buffer = ByteBuffer.wrap(bytes);

         while (buffer.hasRemaining()) {
            channel.write(buffer);
         }

         if (force) {
            channel.force(true);
         }
      }
   }

   public static void force(Path file) throws IOException {
      try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE)) {
         channel.force(true);
      }
   }

   public static boolean forceFolder(Path folder) {
      try {
         boolean var2;
         try (FileChannel channel = FileChannel.open(folder, StandardOpenOption.READ)) {
            channel.force(true);
            var2 = true;
         }

         return var2;
      } catch (RuntimeException | IOException var6) {
         return false;
      }
   }

   public static Path writeTarget(Path file) {
      if (!Files.isSymbolicLink(file)) {
         return file;
      } else {
         try {
            return file.toRealPath();
         } catch (RuntimeException | IOException var2) {
            return notYetMade(file);
         }
      }
   }

   private static Path notYetMade(Path link) {
      try {
         Path at = link;

         for (int hops = 0; hops < 40 && Files.isSymbolicLink(at); hops++) {
            at = at.resolveSibling(Files.readSymbolicLink(at));
         }

         Path folder = at.getParent();
         if (folder != null
            && at.getFileName() != null
            && !Files.isSymbolicLink(at)
            && Files.isDirectory(folder)
            && Files.notExists(at, LinkOption.NOFOLLOW_LINKS)) {
            return folder.toRealPath().resolve(at.getFileName());
         }
      } catch (RuntimeException | IOException var3) {
      }

      return link;
   }

   public static void remove(Path file) throws IOException {
      remove(file, Files::deleteIfExists, 6, 25L);
   }

   public static void remove(Path file, SafeFile.Remover remover, int tries, long pauseMs) throws IOException {
      IOException last = null;
      int failures = 0;

      while (failures < tries) {
         try {
            remover.remove(file);
            return;
         } catch (DirectoryNotEmptyException var10) {
            throw var10;
         } catch (IOException var11) {
            last = var11;
            if (++failures < tries && pauseMs > 0L) {
               try {
                  Thread.sleep(pauseMs << Math.min(failures - 1, 10));
               } catch (InterruptedException var9) {
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }
      }

      throw last != null ? last : new IOException("Couldn't remove " + file);
   }

   public static void replace(Path tmp, Path target) throws IOException {
      replace(tmp, target, Files::move, 6, 25L);
   }

   public static void replace(Path tmp, Path target, SafeFile.Mover mover, int tries, long pauseMs) throws IOException {
      boolean atomic = true;
      IOException last = null;
      int failures = 0;

      while (failures < tries) {
         try {
            if (atomic) {
               mover.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } else {
               mover.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }

            return;
         } catch (AtomicMoveNotSupportedException var13) {
            last = var13;
            if (!atomic) {
               failures++;
            }

            atomic = false;
         } catch (IOException var14) {
            last = var14;
            if (++failures < tries && pauseMs > 0L) {
               try {
                  Thread.sleep(pauseMs << Math.min(failures - 1, 10));
               } catch (InterruptedException var12) {
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }
      }

      try {
         Files.deleteIfExists(tmp);
      } catch (IOException var11) {
      }

      throw last != null ? last : new IOException("Couldn't replace " + target);
   }

   @FunctionalInterface
   public interface Mover {
      void move(Path var1, Path var2, CopyOption... var3) throws IOException;
   }

   @FunctionalInterface
   public interface Reader {
      String read(Path var1) throws IOException;
   }

   @FunctionalInterface
   public interface Remover {
      boolean remove(Path var1) throws IOException;
   }
}
