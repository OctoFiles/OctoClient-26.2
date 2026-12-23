package dev.octoclient.module.utility;

import com.ntr.NoTextureRotations;
import com.ntr.config.Config;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.loader.api.FabricLoader;

public class StreamerMode extends Module {
   private final BooleanSetting hideServer = new BooleanSetting("Hide Server", "Mask the server address", true);
   private final BooleanSetting hideCoords = new BooleanSetting("Hide Coordinates", "Mask your coordinates", false);
   private final ModeSetting playerName = new ModeSetting("Player Name", "How your local player name is displayed", "Hide", List.of("Hide", "Custom", "Normal"));
   private final TextSetting customPlayerName = new TextSetting("Custom Name", "Name shown when Player Name is set to Custom", "Streamer", 24);
   private final ModeSetting f3Coordinates = new ModeSetting(
      "F3 Coordinates", "Hide or randomize coordinates shown on the debug screen", "Randomize", List.of("Hide", "Randomize", "Normal")
   );
   private final BooleanSetting disableTextureRotations = new BooleanSetting("Disable Texture Rotations", "Prevent block texture rotations", true);
   private final BooleanSetting disableTextureOffsets = new BooleanSetting("Disable Texture Offsets", "Prevent block texture offsets", true);
   private final ModeSetting textureMode = new ModeSetting(
      "Texture Mode", "NoTextureRotations behavior", "No Rotations", List.of("No Rotations", "Secure Random", "Random Offset", "Repeating")
   );
   private final double fakeX = ThreadLocalRandom.current().nextDouble(-3.0E7, 3.0E7);
   private final double fakeY = ThreadLocalRandom.current().nextDouble(-64.0, 320.0);
   private final double fakeZ = ThreadLocalRandom.current().nextDouble(-3.0E7, 3.0E7);
   private String lastTextureConfig;
   private boolean missingTextureModLogged;

   public StreamerMode() {
      super("Streamer Mode", "Hide sensitive HUD info while streaming", 'S');
      this.addSetting(this.hideServer);
      this.addSetting(this.hideCoords);
      this.addSetting(this.playerName);
      this.addSetting(this.customPlayerName);
      this.addSetting(this.f3Coordinates);
      this.addSetting(this.disableTextureRotations);
      this.addSetting(this.disableTextureOffsets);
      this.addSetting(this.textureMode);
   }

   public boolean hidesServer() {
      return this.isEnabled() && this.hideServer.isEnabled();
   }

   public boolean hidesCoords() {
      return this.isEnabled() && this.hideCoords.isEnabled();
   }

   public boolean hidesPlayerName() {
      return this.isEnabled() && this.playerName.getValue().equals("Hide");
   }

   public String displayedPlayerName() {
      return this.isEnabled() && this.playerName.getValue().equals("Custom") ? this.customPlayerName.getValue() : null;
   }

   public boolean masksF3Coordinates() {
      return this.isEnabled() && !this.f3Coordinates.getValue().equals("Normal");
   }

   public boolean hidesF3Coordinates() {
      return this.masksF3Coordinates() && this.f3Coordinates.getValue().equals("Hide");
   }

   public double fakeX() {
      return this.fakeX;
   }

   public double fakeY() {
      return this.fakeY;
   }

   public double fakeZ() {
      return this.fakeZ;
   }

   public String maskF3CoordinateLine(String line) {
      if (!this.masksF3Coordinates()) {
         return line;
      } else {
         boolean hide = this.hidesF3Coordinates();
         int x = (int)Math.floor(this.fakeX);
         int y = (int)Math.floor(this.fakeY);
         int z = (int)Math.floor(this.fakeZ);
         if (line.startsWith("XYZ:")) {
            return hide ? "XYZ: hidden" : String.format(Locale.ROOT, "XYZ: %.3f / %.5f / %.3f", this.fakeX, this.fakeY, this.fakeZ);
         } else if (line.startsWith("Block:")) {
            return hide ? "Block: hidden" : String.format(Locale.ROOT, "Block: %d %d %d", x, y, z);
         } else if (line.startsWith("Chunk:")) {
            if (hide) {
               return "Chunk: hidden";
            } else {
               int chunkX = Math.floorDiv(x, 16);
               int chunkZ = Math.floorDiv(z, 16);
               return String.format(
                  Locale.ROOT,
                  "Chunk: %d %d %d [%d %d in r.%d.%d.mca]",
                  chunkX,
                  Math.floorDiv(y, 16),
                  chunkZ,
                  Math.floorMod(chunkX, 32),
                  Math.floorMod(chunkZ, 32),
                  Math.floorDiv(chunkX, 32),
                  Math.floorDiv(chunkZ, 32)
               );
            }
         } else {
            int targetedBlock = line.indexOf("Targeted Block: ");
            int targetedFluid = line.indexOf("Targeted Fluid: ");
            int labelStart = targetedBlock >= 0 ? targetedBlock : targetedFluid;
            if (labelStart >= 0) {
               int valueStart = line.indexOf(": ", labelStart) + 2;
               return line.substring(0, valueStart) + (hide ? "hidden" : String.format(Locale.ROOT, "%d, %d, %d", x, y, z));
            } else {
               return line;
            }
         }
      }
   }

   public void syncTextureProtection() {
      if (!FabricLoader.getInstance().isModLoaded("notexturerotations")) {
         if (!this.missingTextureModLogged) {
            System.err.println("[OctoClient] NoTextureRotations is not loaded; texture protection is inactive.");
            this.missingTextureModLogged = true;
         }
      } else {
         Config config = NoTextureRotations.config.getConfig();
         boolean enabled = this.isEnabled();
         config.disableTextureRotations = enabled && this.disableTextureRotations.isEnabled();
         config.disableOffsets = enabled && this.disableTextureOffsets.isEnabled();
         String state = this.textureMode.getValue();

         config.mode = switch (state) {
            case "Secure Random" -> Config.Mode.SECURE_RANDOM;
            case "Random Offset" -> Config.Mode.RANDOM_OFFSET;
            case "Repeating" -> Config.Mode.REPEATING_SECTION;
            default -> Config.Mode.NO_ROTATIONS;
         };
         state = config.disableTextureRotations + "|" + config.disableOffsets + "|" + config.mode;
         if (!state.equals(this.lastTextureConfig)) {
            NoTextureRotations.config.save();
            this.lastTextureConfig = state;
         }
      }
   }
}
