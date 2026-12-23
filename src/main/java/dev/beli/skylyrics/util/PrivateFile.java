package dev.beli.skylyrics.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.UserPrincipal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PrivateFile {
   private static final Logger LOG = LoggerFactory.getLogger("skylyrics");
   private static final AtomicBoolean WARNED = new AtomicBoolean();

   private PrivateFile() {
   }

   public static List<AclEntry> ownerOnlyAcl(UserPrincipal... people) {
      List<AclEntry> acl = new ArrayList<>();
      Set<UserPrincipal> seen = new LinkedHashSet<>();

      for (UserPrincipal who : people) {
         if (who != null && seen.add(who)) {
            acl.add(AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(who).setPermissions(EnumSet.allOf(AclEntryPermission.class)).build());
         }
      }

      return acl;
   }

   public static boolean restrictToOwner(Path file) {
      AclFileAttributeView view = Files.getFileAttributeView(file, AclFileAttributeView.class);
      return view == null ? false : restrict(file, view, PrivateFile::usable);
   }

   public static boolean closeToOthers(Path file) {
      try {
         PosixFileAttributeView view = Files.getFileAttributeView(file, PosixFileAttributeView.class);
         if (view == null) {
            return false;
         } else {
            Set<PosixFilePermission> now = view.readAttributes().permissions();
            Set<PosixFilePermission> ownerOnly = EnumSet.noneOf(PosixFilePermission.class);

            for (PosixFilePermission p : now) {
               if (p == PosixFilePermission.OWNER_READ || p == PosixFilePermission.OWNER_WRITE) {
                  ownerOnly.add(p);
               }
            }

            if (!ownerOnly.equals(now)) {
               view.setPermissions(ownerOnly);
            }

            return true;
         }
      } catch (RuntimeException | IOException var6) {
         warn(file, LogText.of(var6));
         return false;
      }
   }

   static boolean usable(Path file) {
      return Files.isReadable(file) && Files.isWritable(file);
   }

   static boolean restrict(Path file, AclFileAttributeView view, Predicate<Path> usable) {
      try {
         UserPrincipal owner = Files.getOwner(file);
         UserPrincipal me = null;

         try {
            me = file.getFileSystem().getUserPrincipalLookupService().lookupPrincipalByName(System.getProperty("user.name"));
         } catch (RuntimeException | IOException var7) {
         }

         view.setAcl(ownerOnlyAcl(owner, me));
         if (usable.test(file)) {
            return true;
         }

         warn(file, "it would lock you out of it");
      } catch (RuntimeException | IOException var8) {
         warn(file, LogText.of(var8));
      }

      try {
         Files.deleteIfExists(file);
         Files.createFile(file);
      } catch (RuntimeException | IOException var6) {
         warn(file, LogText.of(var6));
      }

      return false;
   }

   static void warnAgain() {
      WARNED.set(false);
   }

   private static void warn(Path file, String why) {
      if (WARNED.compareAndSet(false, true)) {
         LOG.warn("Couldn't limit access to {} to your account: {}", file.getFileName(), why);
      }
   }
}
