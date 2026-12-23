package com.nnpg.glazed;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.utils.network.Http;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyScreen extends WindowScreen {
   private static final Logger LOG = LoggerFactory.getLogger("Glazed");
   private static volatile boolean hasCheckedThisSession = false;
   private volatile String latestVersion = null;
   private volatile boolean isVersionFetched = false;
   private volatile boolean fetchFailed = false;

   public MyScreen(GuiTheme theme) {
      super(theme, "Version Check");
      this.fetchLatestVersion();
   }

   public static void checkVersionOnServerJoin() {
      if (!hasCheckedThisSession) {
         hasCheckedThisSession = true;
         MeteorExecutor.execute(() -> {
            String latest = fetchVersion();
            if (latest != null) {
               if (isNewerThanInstalled(latest)) {
                  Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new MyScreen(GuiThemes.get())));
               }
            }
         });
      }
   }

   public static void resetSessionCheck() {
      hasCheckedThisSession = false;
   }

   @Override
   public void initWidgets() {
      this.buildUI();
   }

   private void fetchLatestVersion() {
      MeteorExecutor.execute(() -> {
         String latest = fetchVersion();
         this.latestVersion = latest;
         this.fetchFailed = latest == null;
         this.isVersionFetched = true;
         Minecraft.getInstance().execute(this::reload);
      });
   }

   private static String fetchVersion() {
      try {
         String versionString = Http.get("https://glazedclient.com/versions/normal26.2.txt").sendString();
         return versionString != null && !versionString.isBlank() ? versionString.trim() : null;
      } catch (Exception var1) {
         LOG.warn("Version check failed", var1);
         return null;
      }
   }

   private static boolean isNewerThanInstalled(String latest) {
      return compareVersions(latest, GlazedAddon.VERSION) > 0;
   }

   static int compareVersions(String a, String b) {
      String[] left = a.split("\\.");
      String[] right = b.split("\\.");

      for (int i = 0; i < Math.max(left.length, right.length); i++) {
         int l = segment(left, i);
         int r = segment(right, i);
         if (l != r) {
            return Integer.compare(l, r);
         }
      }

      return 0;
   }

   private static int segment(String[] parts, int index) {
      if (index >= parts.length) {
         return 0;
      } else {
         try {
            return Integer.parseInt(parts[index].replaceAll("[^0-9]", ""));
         } catch (NumberFormatException var3) {
            return 0;
         }
      }
   }

   private void buildUI() {
      this.addWrappedMessage("Welcome to Glazed Client version checker. Here you can see your current version and check for updates.");
      this.add(this.theme.horizontalSeparator()).padVertical(this.theme.scale(4.0)).expandX();
      this.addMessage(String.format("Installed Version: %s", GlazedAddon.VERSION));
      if (!this.isVersionFetched) {
         this.addMessage("Latest Version: Checking...");
      } else if (this.fetchFailed) {
         this.addMessage("Latest Version: Unavailable");
      } else {
         this.addMessage(String.format("Latest Version: %s", this.latestVersion));
      }

      this.add(this.theme.horizontalSeparator()).padVertical(this.theme.scale(8.0)).expandX();
      if (!this.isVersionFetched) {
         this.addWrappedMessage("Checking for updates...");
      } else if (this.fetchFailed) {
         this.addWrappedMessage("Could not reach the update server, so your version could not be checked. Try again later.");
      } else if (isNewerThanInstalled(this.latestVersion)) {
         this.addWrappedMessage(
            "You're using an outdated version of the Glazed addon. Please update to the latest version. Newer versions may include important bug fixes, improvements, and additional features."
         );
      } else {
         this.addWrappedMessage("You're using the latest version of the Glazed addon. No update needed.");
      }

      this.add(this.theme.horizontalSeparator()).padVertical(this.theme.scale(8.0)).expandX();
      WHorizontalList buttonsContainer = this.add(this.theme.horizontalList()).expandX().widget();
      WButton githubButton = buttonsContainer.add(this.theme.button("GitHub")).expandX().widget();
      githubButton.action = () -> Util.getPlatform().openUri("https://github.com/realnnpg/glazed");
      WButton websiteButton = buttonsContainer.add(this.theme.button("Website")).expandX().widget();
      websiteButton.action = () -> Util.getPlatform().openUri("https://glazedclient.com");
   }

   private void addMessage(String message) {
      WHorizontalList l = this.add(this.theme.horizontalList()).expandX().widget();
      l.add(this.theme.label(message)).expandX();
   }

   private void addWrappedMessage(String message) {
      StringBuilder currentLine = new StringBuilder();

      for (String word : message.split(" ")) {
         if (!currentLine.isEmpty() && currentLine.length() + word.length() + 1 > 60) {
            this.addMessage(currentLine.toString());
            currentLine.setLength(0);
         }

         if (!currentLine.isEmpty()) {
            currentLine.append(' ');
         }

         currentLine.append(word);
      }

      if (!currentLine.isEmpty()) {
         this.addMessage(currentLine.toString());
      }
   }
}
