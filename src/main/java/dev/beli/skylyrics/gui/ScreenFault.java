package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ScreenFault {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   static final int MORE_LOGGED = 5;
   private final String name;
   private final Runnable leave;
   private boolean failed;
   private int more;

   ScreenFault(String name, Runnable leave) {
      this.name = name;
      this.leave = leave;
   }

   boolean hasFailed() {
      return this.failed;
   }

   boolean failed(String what, Throwable error) {
      if (this.failed) {
         this.more(what, error);
         return true;
      } else {
         this.failed = true;
         LOG.error("Error in {} ({}); it closed back to the screen it was opened from", new Object[]{this.name, what, error});

         try {
            this.leave.run();
         } catch (LinkageError | RuntimeException var4) {
            LOG.error("{} could not close after its error: {}", this.name, var4.toString());
         }

         return true;
      }
   }

   void shown() {
      this.failed = false;
   }

   void failedClosing(Throwable error) {
      if (this.failed) {
         this.more("closing", error);
      } else {
         LOG.error("Error in {} while it closed", this.name, error);
      }
   }

   private void more(String what, Throwable error) {
      if (this.more < 5) {
         this.more++;
         LOG.warn("Another error in {} ({}) after its first: {}", new Object[]{this.name, what, error.toString()});
      }
   }

   static void leave(Screen screen, @Nullable Screen parent) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.screen() == screen) {
         mc.gui.setScreen(parent);
      }

      SkyLyricsClient.toast(mc, SkyLyricsClient.Pop.SCREEN_FAULT, screen.getTitle(), Component.literal(Tr.t("Something went wrong, try again")));
   }

   static void unclip() {
   }
}
