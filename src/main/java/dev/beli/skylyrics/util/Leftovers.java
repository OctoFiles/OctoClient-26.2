package dev.beli.skylyrics.util;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.regex.Pattern;

public final class Leftovers {
   public static final long AGE_MS = 86400000L;

   private Leftovers() {
   }

   public static int cleanTemps(Path dir, String base, long nowMs) {
      return cleanTemps(dir, Pattern.compile(Pattern.quote(base) + "(\\.\\d+)?\\.tmp"), nowMs);
   }

   public static int cleanTempsOf(Path file, long nowMs) {
      Path dir = file.getParent();
      if (dir != null && file.getFileName() != null) {
         String base = file.getFileName().toString();
         int deleted = cleanTemps(dir, base, nowMs);
         Path shared = SafeFile.writeTarget(file).getParent();
         if (shared != null && !shared.equals(dir)) {
            deleted += cleanTemps(shared, base, nowMs);
         }

         return deleted;
      } else {
         return 0;
      }
   }

   public static int cleanTemps(Path dir, Pattern name, long nowMs) {
      int deleted = 0;

      try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
         for (Path f : files) {
            if (name.matcher(f.getFileName().toString()).matches()) {
               try {
                  if (Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)
                     && nowMs - Files.getLastModifiedTime(f).toMillis() > 86400000L
                     && Files.deleteIfExists(f)) {
                     deleted++;
                  }
               } catch (RuntimeException | IOException var10) {
               }
            }
         }
      } catch (RuntimeException | IOException var12) {
      }

      return deleted;
   }
}
