package com.nnpg.glazed.modules.main;

import com.mojang.blaze3d.platform.NativeImage;
import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.hud.SpotifyBoard;
import de.labystudio.spotifyapi.SpotifyAPI;
import de.labystudio.spotifyapi.SpotifyAPIFactory;
import de.labystudio.spotifyapi.SpotifyListener;
import de.labystudio.spotifyapi.model.Track;
import java.awt.image.BufferedImage;
import java.util.Objects;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public class SpotifyHud extends Module {
   private static final Identifier ART_TEXTURE = Identifier.fromNamespaceAndPath("glazed", "spotify_art");
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgHud = this.settings.createGroup("HUD");
   private final Setting<Boolean> showAlbumArt = this.sgGeneral
      .add(new BoolSetting.Builder().name("album-art").description("Show the cover of the track that is playing.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showProgress = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("progress-bar")
            .description("Show the elapsed time, total time and seek bar.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> showEqualizer = this.sgGeneral
      .add(new BoolSetting.Builder().name("equalizer").description("Show the bouncing bars.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Double> equalizerSensitivity = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("equalizer-sensitivity")
            .description("How hard the bars react.")
            .defaultValue(0.5)
            .range(0.0, 1.0)
            .sliderRange(0.0, 1.0)
            .visible(this.showEqualizer::get)
            .build()
      );
   private final Setting<Integer> panelWidth = this.sgHud
      .add(
         new IntSetting.Builder().name("width").description("Panel width.").defaultValue(Integer.valueOf(280)).min(200).max(500).sliderRange(200, 500).build()
      );
   private final Setting<Integer> hudX = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("hud-x")
            .description("Panel X. -1 parks it top right.")
            .defaultValue(Integer.valueOf(-1))
            .min(-1)
            .sliderRange(-1, 4000)
            .build()
      );
   private final Setting<Integer> hudY = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("hud-y")
            .description("Panel Y. -1 parks it top right.")
            .defaultValue(Integer.valueOf(-1))
            .min(-1)
            .sliderRange(-1, 4000)
            .build()
      );
   private final Setting<Integer> scale = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("scale")
            .description("Size of the panel and text.")
            .defaultValue(Integer.valueOf(100))
            .min(70)
            .max(150)
            .sliderRange(70, 150)
            .build()
      );
   private final SpotifyBoard board = new SpotifyBoard();
   private final Object lock = new Object();
   private SpotifyAPI api;
   private Track track;
   private int position;
   private boolean playing;
   private long lastUpdate;
   private boolean started;
   private volatile BufferedImage pendingArt;
   private DynamicTexture artTexture;
   private boolean hasArt;

   public SpotifyHud() {
      super(GlazedAddon.CATEGORY, "spotify-hud", "Shows the track playing in the desktop Spotify app.");
   }

   @Override
   public void onActivate() {
      this.board.reset();
      if (!this.started) {
         this.started = true;
         Thread thread = new Thread(this::connect, "glazed-spotify");
         thread.setDaemon(true);
         thread.start();
      }
   }

   @Override
   public void onDeactivate() {
      this.board.reset();
   }

   private void connect() {
      try {
         this.api = SpotifyAPIFactory.create();
         this.api.registerListener(new SpotifyListener() {
            {
               Objects.requireNonNull(SpotifyHud.this);
            }

            @Override
            public void onConnect() {
            }

            @Override
            public void onTrackChanged(Track changed) {
               synchronized (SpotifyHud.this.lock) {
                  SpotifyHud.this.track = changed;
                  SpotifyHud.this.lastUpdate = System.currentTimeMillis();
               }

               if (changed != null && changed.getCoverArt() != null) {
                  SpotifyHud.this.pendingArt = changed.getCoverArt();
               }
            }

            @Override
            public void onPositionChanged(int changed) {
               synchronized (SpotifyHud.this.lock) {
                  SpotifyHud.this.position = changed;
                  SpotifyHud.this.lastUpdate = System.currentTimeMillis();
               }
            }

            @Override
            public void onPlayBackChanged(boolean changed) {
               synchronized (SpotifyHud.this.lock) {
                  SpotifyHud.this.playing = changed;
                  SpotifyHud.this.lastUpdate = System.currentTimeMillis();
               }
            }

            @Override
            public void onSync() {
            }

            @Override
            public void onDisconnect(Exception exception) {
            }
         });
         this.api.initialize();
      } catch (Throwable var2) {
      }
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      this.uploadPendingArt();
      this.board.drag(this.hudX, this.hudY, this.panelWidth, this.scale);
      this.board
         .render(
            event.graphics,
            this.snapshot(),
            this.hasArt && this.showAlbumArt.get() ? ART_TEXTURE : null,
            this.hudX,
            this.hudY,
            this.panelWidth,
            this.scale,
            this.showAlbumArt.get(),
            this.showProgress.get(),
            this.showEqualizer.get(),
            this.equalizerSensitivity.get()
         );
   }

   private SpotifyBoard.Track snapshot() {
      synchronized (this.lock) {
         if (this.track == null) {
            return SpotifyBoard.Track.idle();
         } else {
            int duration = this.track.getLength() / 1000;
            long elapsed = this.playing ? System.currentTimeMillis() - this.lastUpdate : 0L;
            int seconds = this.position / 1000;
            if (this.playing) {
               seconds = Math.min(seconds + (int)(elapsed / 1000L), duration);
            }

            String title = this.track.getName() == null ? "" : this.track.getName();
            String artist = this.track.getArtist() == null ? "" : this.track.getArtist();
            return new SpotifyBoard.Track(title, artist, seconds, duration, this.playing, (long)this.position + elapsed);
         }
      }
   }

   private void uploadPendingArt() {
      BufferedImage image = this.pendingArt;
      if (image != null) {
         this.pendingArt = null;

         try {
            int width = image.getWidth();
            int height = image.getHeight();
            NativeImage native0 = new NativeImage(width, height, false);

            for (int y = 0; y < height; y++) {
               for (int x = 0; x < width; x++) {
                  int argb = image.getRGB(x, y);
                  int a = argb >>> 24 & 0xFF;
                  int r = argb >>> 16 & 0xFF;
                  int g = argb >>> 8 & 0xFF;
                  int b = argb & 0xFF;
                  native0.setPixelABGR(x, y, a << 24 | b << 16 | g << 8 | r);
               }
            }

            if (this.artTexture != null) {
               this.mc.getTextureManager().release(ART_TEXTURE);
               this.artTexture.close();
            }

            this.artTexture = new DynamicTexture(() -> "glazed-spotify-art", native0);
            this.mc.getTextureManager().register(ART_TEXTURE, this.artTexture);
            this.hasArt = true;
         } catch (Throwable var12) {
            this.hasArt = false;
         }
      }
   }
}
