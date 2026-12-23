package dev.octoclient.integration.oneconfig;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSource;
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSources;

public final class OctoChangelog {
   private static final String RESOURCE = "assets/octoclient/CHANGELOG.md";
   private static ChangelogSource source;
   private static boolean installed;

   private OctoChangelog() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;

         try {
            ChangelogSources.register(source());
            System.out.println("[OctoClient] OctoClient changelog registered for OneConfig's Changelog page");
         } catch (Throwable var1) {
            System.err.println("[OctoClient] could not register the OctoClient changelog: " + var1);
         }
      }
   }

   private static ChangelogSource source() {
      if (source == null) {
         source = new ChangelogSource() {
            public CompletableFuture<String> load() {
               return CompletableFuture.supplyAsync(OctoChangelog::read);
            }

            public String installedVersion() {
               return "1.0.0";
            }
         };
      }

      return source;
   }

   private static String read() {
      try (InputStream stream = OctoChangelog.class.getClassLoader().getResourceAsStream("assets/octoclient/CHANGELOG.md")) {
         return stream != null ? new String(stream.readAllBytes(), StandardCharsets.UTF_8) : "## 1.0.0\n\n### Added\n\n- OctoClient.\n";
      } catch (Throwable var5) {
         return "## 1.0.0\n\n### Added\n\n- OctoClient.\n";
      }
   }
}
