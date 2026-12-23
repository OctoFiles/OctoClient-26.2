package dev.octoclient.module.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;

public class ResourcePackDisplay extends HudModule {
   private final Map<String, Identifier> packIcons = new HashMap<>();
   private final Set<String> missingIcons = new HashSet<>();
   private final ModeSetting view = new ModeSetting("View", "Show the top pack or all selected packs", "Top Pack", List.of("Top Pack", "All Active"));
   private final NumberSetting maxLines = new NumberSetting("Max Lines", "Maximum pack names shown", 4.0, 1.0, 10.0, 1.0);
   private final BooleanSetting showIds = new BooleanSetting("Show IDs", "Append internal pack identifiers", false);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Size to the displayed text", true);
   private final NumberSetting widthSetting = new NumberSetting("Width", "Panel width when dynamic padding is off", 180.0, 40.0, 500.0, 5.0);
   private final NumberSetting heightSetting = new NumberSetting("Height", "Panel height when dynamic padding is off", 30.0, 12.0, 300.0, 2.0);
   private final ColorSetting color = new ColorSetting("Color", "Resource pack text color", -1512206);
   private final BooleanSetting autoMode = new BooleanSetting("Auto Mode", "Position the widget automatically", false);
   private final ModeSetting autoPosition = new ModeSetting(
      "Auto Mode Position", "Automatic screen corner", "Top Left", List.of("Top Left", "Top Right", "Bottom Left", "Bottom Right")
   );
   private final BooleanSetting showImage = new BooleanSetting("Show Image", "Show the selected pack's pack.png icon", false);
   private final BooleanSetting showDescription = new BooleanSetting("Show Description", "Show the pack description", false);
   private final NumberSetting imageSize = new NumberSetting("Image Size", "Pack icon size in pixels", 24.0, 8.0, 64.0, 1.0);
   private final TextSetting customName = new TextSetting("Custom Name", "Optional replacement title", "", 64);
   private final BooleanSetting useCustomName = new BooleanSetting("Use Custom Name", "Use the custom title instead of the pack name", false);

   public ResourcePackDisplay() {
      super("Resource Pack Display", "Show currently enabled resource packs", 'R');
      this.addSetting(this.view);
      this.addSetting(this.maxLines);
      this.addSetting(this.showIds);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.widthSetting);
      this.addSetting(this.heightSetting);
      this.addSetting(this.color);
      this.addSetting(this.autoMode);
      this.addSetting(this.autoPosition);
      this.addSetting(this.showImage);
      this.addSetting(this.showDescription);
      this.addSetting(this.imageSize);
      this.addSetting(this.customName);
      this.addSetting(this.useCustomName);
      this.x = 10.0F;
      this.y = 140.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      this.updateAutoPosition(ctx);
      List<Pack> selected = new ArrayList<>(ctx.mc.getResourcePackRepository().getSelectedPacks());
      selected.removeIf(packx -> packx.getId().equals("vanilla") || packx.getId().equals("fabric"));
      if (selected.isEmpty()) {
         this.drawLines(ctx, List.of("Resource Pack: Default"), null);
      } else if (this.view.getValue().equals("Top Pack")) {
         Pack pack = selected.get(0);
         String title = this.title(pack);
         if (this.showIds.isEnabled()) {
            title = title + " [" + pack.getId() + "]";
         }

         List<String> lines = new ArrayList<>();
         lines.add(title);
         if (this.showDescription.isEnabled()) {
            lines.add(pack.getDescription().getString());
         }

         this.drawLines(ctx, lines, pack);
      } else {
         List<String> lines = new ArrayList<>();
         lines.add(this.useCustomName.isEnabled() && !this.customName.getValue().isBlank() ? this.customName.getValue() : "Resource Packs");

         for (Pack packx : selected.stream().limit((long)this.maxLines.getInt()).toList()) {
            String line = packx.getTitle().getString();
            if (this.showIds.isEnabled()) {
               line = line + " [" + packx.getId() + "]";
            }

            lines.add(line);
            if (this.showDescription.isEnabled()) {
               lines.add(packx.getDescription().getString());
            }
         }

         this.drawLines(ctx, lines, selected.get(0));
      }
   }

   private String title(Pack pack) {
      String name = this.useCustomName.isEnabled() && !this.customName.getValue().isBlank() ? this.customName.getValue() : pack.getTitle().getString();
      return "Resource Pack: " + name;
   }

   private void updateAutoPosition(HudDrawContext ctx) {
      if (this.autoMode.isEnabled()) {
         int margin = 8;
         String var3 = this.autoPosition.getValue();
         switch (var3) {
            case "Top Right":
               this.x = (float)ctx.screenWidth - this.width - (float)margin;
               this.y = (float)margin;
               break;
            case "Bottom Left":
               this.x = (float)margin;
               this.y = (float)ctx.screenHeight - this.height - (float)margin;
               break;
            case "Bottom Right":
               this.x = (float)ctx.screenWidth - this.width - (float)margin;
               this.y = (float)ctx.screenHeight - this.height - (float)margin;
               break;
            default:
               this.x = (float)margin;
               this.y = (float)margin;
         }
      }
   }

   private void drawLines(HudDrawContext ctx, List<String> lines, Pack pack) {
      int image = this.showImage.isEnabled() && pack != null ? this.imageSize.getInt() : 0;
      int pad = 7;
      int lineHeight = 13;
      int contentWidth = lines.stream().mapToInt(ctx::textWidth).max().orElse(0);
      int left = image > 0 ? image + 6 : 12;
      int naturalWidth = contentWidth + left + pad * 2;
      int naturalHeight = Math.max(lines.size() * lineHeight + pad * 2 + 2, image + pad * 2);
      int panelWidth = this.dynamicPadding.isEnabled() ? naturalWidth : Math.max(this.widthSetting.getInt(), naturalWidth);
      int panelHeight = this.dynamicPadding.isEnabled() ? naturalHeight : Math.max(this.heightSetting.getInt(), naturalHeight);
      this.width = (float)panelWidth;
      this.height = (float)panelHeight;
      this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
      int textX = (int)this.x + pad + left;
      if (image > 0) {
         Identifier icon = this.packIcon(ctx, pack);
         if (icon != null) {
            ctx.gfx.blit(icon, (int)this.x + pad, (int)this.y + pad, image, image, 0.0F, 0.0F, 1.0F, 1.0F);
         }
      } else {
         pxIcon(ctx, "box", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
      }

      for (int i = 0; i < lines.size(); i++) {
         int color = i == 0 ? this.color() : PX_TEXT;
         pxText(ctx, lines.get(i), (float)textX, this.y + (float)pad + (float)(i * lineHeight), color);
      }
   }

   private Identifier packIcon(HudDrawContext ctx, Pack pack) {
      String packId = pack.getId();
      Identifier cached = this.packIcons.get(packId);
      if (cached == null && !this.missingIcons.contains(packId)) {
         try {
            Identifier var10;
            try (PackResources resources = pack.open()) {
               IoSupplier<InputStream> iconResource = resources.getRootResource("pack.png");
               if (iconResource == null) {
                  this.missingIcons.add(packId);
                  return null;
               }

               try (InputStream input = iconResource.get()) {
                  NativeImage image = NativeImage.read(input);
                  Identifier textureId = Identifier.fromNamespaceAndPath("octoclient", "pack_icons/" + Integer.toUnsignedString(packId.hashCode(), 16));
                  ctx.mc.getTextureManager().register(textureId, new DynamicTexture(() -> "OctoClient pack icon " + packId, image));
                  this.packIcons.put(packId, textureId);
                  var10 = textureId;
               }
            }

            return var10;
         } catch (IOException var15) {
            this.missingIcons.add(packId);
            System.err.println("[OctoClient] Could not load resource pack icon for " + packId + ": " + var15.getMessage());
            return null;
         }
      } else {
         return cached;
      }
   }
}
