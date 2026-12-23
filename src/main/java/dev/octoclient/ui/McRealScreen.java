package dev.octoclient.ui;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class McRealScreen extends Screen {
   private static final int ROW_HEIGHT = 18;
   private static final int MAX_ROWS = 16;
   private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
   private final Path folder;
   private final List<McRealScreen.ScreenshotEntry> screenshots;
   private final String loadError;
   private int scroll;
   private String status = "Click a screenshot to open it";

   public McRealScreen(Path folder) {
      super(Component.literal("McReal Local Gallery"));
      this.folder = folder;
      List<McRealScreen.ScreenshotEntry> files = List.of();
      String error = "";

      try {
         if (Files.isDirectory(folder)) {
            try (Stream<Path> stream = Files.list(folder)) {
               List<McRealScreen.ScreenshotEntry> loaded = new ArrayList<>();

               for (Path path : stream.filter(x$0 -> Files.isRegularFile(x$0)).filter(McRealScreen::isImage).toList()) {
                  try {
                     loaded.add(new McRealScreen.ScreenshotEntry(path, Files.getLastModifiedTime(path).toMillis()));
                  } catch (IOException var10) {
                     System.err.println("[OctoClient] Could not read screenshot date for " + path + ": " + var10.getMessage());
                  }
               }

               files = loaded.stream().sorted(Comparator.comparingLong(McRealScreen.ScreenshotEntry::modifiedAt).reversed()).limit(200L).toList();
            }
         }
      } catch (IOException var12) {
         error = "Could not read screenshot folder: " + var12.getMessage();
         System.err.println("[OctoClient] " + error);
      }

      this.screenshots = files;
      this.loadError = error;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.fill(0, 0, this.width, this.height, -267382768);
      graphics.centeredText(this.font, "McReal - Local Screenshot Gallery", this.width / 2, 18, -14249);
      graphics.centeredText(this.font, this.folder.toString(), this.width / 2, 34, -4670520);
      graphics.centeredText(this.font, "Up/Down to scroll; click an entry to open it; Esc to close", this.width / 2, 50, -4670520);
      if (!this.loadError.isEmpty()) {
         graphics.centeredText(this.font, this.loadError, this.width / 2, 80, -41107);
      } else if (this.screenshots.isEmpty()) {
         graphics.centeredText(this.font, "No screenshots found in this folder", this.width / 2, 80, -1);
      } else {
         int rows = Math.min(16, this.screenshots.size() - this.scroll);
         int startY = 68;

         for (int i = 0; i < rows; i++) {
            int index = this.scroll + i;
            McRealScreen.ScreenshotEntry entry = this.screenshots.get(index);
            Path path = entry.path();
            int y = startY + i * 18;
            if (mouseX >= 28 && mouseX <= this.width - 28 && mouseY >= y && mouseY < y + 18) {
               graphics.fill(28, y, this.width - 28, y + 18, 1716146288);
            }

            String row = path.getFileName() + "    " + DATE_FORMAT.format(Instant.ofEpochMilli(entry.modifiedAt()));
            graphics.text(this.font, row, 38, y + 4, -1, true);
         }
      }

      graphics.centeredText(this.font, this.status, this.width / 2, this.height - 24, -4670520);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !this.screenshots.isEmpty()) {
         int row = ((int)event.y() - 68) / 18 + this.scroll;
         int visibleRows = Math.min(16, this.screenshots.size() - this.scroll);
         if (!(event.x() < 28.0)
            && !(event.x() > (double)(this.width - 28))
            && !(event.y() < 68.0)
            && row >= this.scroll
            && row < this.scroll + visibleRows
            && row < this.screenshots.size()) {
            this.openScreenshot(this.screenshots.get(row).path());
            return true;
         } else {
            return super.mouseClicked(event, doubleClick);
         }
      } else {
         return super.mouseClicked(event, doubleClick);
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 264) {
         this.scroll = Math.min(Math.max(0, this.screenshots.size() - 16), this.scroll + 1);
         return true;
      } else if (event.key() == 265) {
         this.scroll = Math.max(0, this.scroll - 1);
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   private void openScreenshot(Path screenshot) {
      if (!Desktop.isDesktopSupported()) {
         this.status = "Opening images is not supported on this system";
      } else {
         try {
            Desktop.getDesktop().open(screenshot.toFile());
            this.status = "Opened " + screenshot.getFileName();
         } catch (UnsupportedOperationException | IOException var3) {
            this.status = "Could not open screenshot: " + var3.getMessage();
            System.err.println("[OctoClient] " + this.status);
         }
      }
   }

   private static boolean isImage(Path path) {
      String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
      return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg");
   }

   private static record ScreenshotEntry(Path path, long modifiedAt) {
   }
}
