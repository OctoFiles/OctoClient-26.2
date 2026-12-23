package dev.octoclient.integration.oneconfig;

import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;

public final class OctoCredits {
   private static boolean installed;

   private OctoCredits() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;

         try {
            OneConfigPages.registerIfAbsent(CreditsPageKt.octoCreditsPage());
            System.out.println("[OctoClient] OctoClient credits page registered");
         } catch (Throwable var1) {
            System.err.println("[OctoClient] could not register the OctoClient credits page: " + var1);
         }
      }
   }
}
