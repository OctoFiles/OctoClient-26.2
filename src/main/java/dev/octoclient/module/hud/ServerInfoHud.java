package dev.octoclient.module.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.utility.StreamerMode;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public class ServerInfoHud extends HudModule {
   private final NumberSetting corners = new NumberSetting("Corners", "Widget corner radius", 10.0, 0.0, 24.0, 1.0);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Size to the server name", true);
   private final NumberSetting panelWidth = new NumberSetting("Width", "Fixed panel width when dynamic padding is off", 180.0, 40.0, 500.0, 5.0);
   private final NumberSetting panelHeight = new NumberSetting("Height", "Fixed panel height when dynamic padding is off", 28.0, 12.0, 150.0, 2.0);
   private final ColorSetting color = new ColorSetting("Color", "Server label color", -1512206);
   private final BooleanSetting showImage = new BooleanSetting("Show Image", "Show the server icon", false);
   private final NumberSetting imageSize = new NumberSetting("Image Size", "Server icon size in pixels", 20.0, 8.0, 48.0, 1.0);
   private Identifier serverIcon;
   private int serverIconHash;

   public ServerInfoHud() {
      super("Server Info", "Show server name and IP", 'S');
      this.addSetting(this.corners);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.panelWidth);
      this.addSetting(this.panelHeight);
      this.addSetting(this.color);
      this.addSetting(this.showImage);
      this.addSetting(this.imageSize);
      this.x = 10.0F;
      this.y = 100.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      float s = this.sizeSetting().getFloat();
      int pad = 6;
      Minecraft mc = Minecraft.getInstance();
      String serverName = "Singleplayer";
      if (mc.getCurrentServer() != null) {
         ServerData data = mc.getCurrentServer();
         serverName = data.name != null && !data.name.isEmpty() ? data.name : (data.ip != null ? data.ip : "Multiplayer");
      }

      StreamerMode streamer = ModuleManager.get().byName("Streamer Mode", StreamerMode.class).orElse(null);
      boolean hideServer = streamer != null && streamer.hidesServer() && mc.getCurrentServer() != null;
      if (hideServer) {
         serverName = "Hidden";
      }

      int image = this.showImage.isEnabled() && !hideServer && mc.getCurrentServer() != null && this.serverIcon(ctx, mc.getCurrentServer()) != null
         ? this.imageSize.getInt()
         : 0;
      int textW = (int)((float)ctx.textWidth(serverName) * s);
      int textH = (int)((float)ctx.textHeight() * s);
      int left = image > 0 ? image + 6 : 22;
      int naturalWidth = left + textW + pad + 1;
      int naturalHeight = Math.max(20, image + 8);
      this.width = this.dynamicPadding.isEnabled() ? (float)naturalWidth : (float)Math.max(this.panelWidth.getInt(), naturalWidth);
      this.height = this.dynamicPadding.isEnabled() ? (float)naturalHeight : (float)Math.max(this.panelHeight.getInt(), naturalHeight);
      this.pxPanel(ctx, (int)this.x, (int)this.y, (int)Math.ceil(this.width), (int)Math.ceil(this.height));
      int innerH = (int)this.height;
      if (image > 0 && this.serverIcon != null) {
         int iy = (int)this.y + (innerH - image) / 2;
         ctx.gfx.blit(this.serverIcon, (int)this.x + 6, iy, (int)this.x + 6 + image, iy + image, 0.0F, 1.0F, 0.0F, 1.0F);
      } else {
         pxIcon(ctx, "globe", this.x + 12.0F, this.y + (float)innerH / 2.0F, 10.0F, this.color());
      }

      float textX = this.x + (float)left;
      float textY = this.y + ((float)innerH - (float)textH) / 2.0F + 0.5F;
      pxTextScaled(ctx, serverName, textX, textY, PX_TEXT, s);
   }

   private Identifier serverIcon(HudDrawContext ctx, ServerData data) {
      byte[] icon = data.getIconBytes();
      if (icon != null && icon.length != 0) {
         int hash = Arrays.hashCode(icon);
         if (this.serverIcon != null && hash == this.serverIconHash) {
            return this.serverIcon;
         } else {
            try {
               Identifier var7;
               try (ByteArrayInputStream input = new ByteArrayInputStream(icon)) {
                  NativeImage image = NativeImage.read(input);
                  this.serverIcon = Identifier.fromNamespaceAndPath("octoclient", "server_icon");
                  ctx.mc.getTextureManager().register(this.serverIcon, new DynamicTexture(() -> "OctoClient server icon", image));
                  this.serverIconHash = hash;
                  var7 = this.serverIcon;
               }

               return var7;
            } catch (IOException var10) {
               this.serverIcon = null;
               System.err.println("[OctoClient] Could not load server icon: " + var10.getMessage());
               return null;
            }
         }
      } else {
         this.serverIcon = null;
         return null;
      }
   }
}
