package dev.octoclient.mixin;

import dev.octoclient.integration.oneconfig.MenuAccent;
import dev.octoclient.integration.oneconfig.ModuleCardTooltip;
import dev.octoclient.menu.ModuleSettingsAccordion;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.ui.CustomMenuImage;
import dev.octoclient.util.ClientSounds;
import dev.octoclient.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the custom backdrop, tooltips and sounds to the Compose menu screen. */
@Mixin({ComposeScreen.class})
public abstract class ComposeScreenBrowserMixin {
   private static OctoMenuScreen octoclient$sounded;

   @Inject(method = {"extractRenderState"}, at = {@At("HEAD")})
   private void octoclient$backdrop(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      Object self = (Object)this;
      if (!(self instanceof OctoMenuScreen screen)) {
         return;
      }

      int panelW = Math.round(screen.width * ClientSettings.menuWidthFraction());
      int panelH = Math.round(screen.height * ClientSettings.menuHeightFraction());
      int x = (screen.width - panelW) / 2;
      int y = (screen.height - panelH) / 2;
      MenuAccent.apply();
      switch (ClientSettings.menuBackground()) {
         case "One Color":
            Draw.roundedRect(gfx, x, y, panelW, panelH, 14, ClientSettings.menuBackgroundColorArgb());
            break;
         case "Frosted Glass":
            Draw.frostedGlass(gfx, x, y, panelW, panelH, 14, 0x101214, 0.62F * ClientSettings.blurStrength(), 0.0F, 0x33FFFFFF);
            break;
         case "Liquid Glass":
            Draw.liquidGlass(gfx, x, y, panelW, panelH, 14, 0x101214, 0.55F * ClientSettings.blurStrength(), 0.0F);
            break;
         default:
            break;
      }

      gfx.enableScissor(x, y, x + panelW, y + panelH);
      boolean hasCustomImage;
      try {
         hasCustomImage = CustomMenuImage.draw(gfx, CustomMenuImage.RSHIFT_MENU, x, y, panelW, panelH);
      } finally {
         gfx.disableScissor();
      }
      if (hasCustomImage) {
         Draw.roundedOutline(gfx, x, y, panelW, panelH, 14, 0x33FFFFFF);
      }
   }

   @Inject(method = {"extractRenderState"}, at = {@At("RETURN")})
   private void octoclient$moduleTooltip(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      if (!((Object)this instanceof OctoMenuScreen)) {
         return;
      }

      if (ClientSettings.tooltipsEnabled()) {
         float scale = (float)Minecraft.getInstance().getWindow().getGuiScale();
         var module = ModuleCardTooltip.at((float)mouseX * scale, (float)mouseY * scale);
         if (module != null && module.getDescription() != null && !module.getDescription().isBlank()) {
            gfx.setTooltipForNextFrame(net.minecraft.network.chat.Component.literal(module.getDescription()), mouseX, mouseY);
         }
      }

      ModuleSettingsAccordion.render(gfx, (OctoMenuScreen)(Object)this, mouseX, mouseY);
   }

   @Inject(method = {"init"}, at = {@At("TAIL")})
   private void octoclient$menuOpenSound(CallbackInfo ci) {
      if ((Object)this instanceof OctoMenuScreen screen) {
         MenuAccent.apply();
         if (octoclient$sounded != screen) {
            octoclient$sounded = screen;
            ClientSounds.open();
         }
      }
   }

   @Inject(method = {"onClose"}, at = {@At("HEAD")})
   private void octoclient$menuCloseSound(CallbackInfo ci) {
      if ((Object)this instanceof OctoMenuScreen) {
         octoclient$sounded = null;
         ClientSounds.close();
      }
   }

   @Inject(method = {"mouseClicked"}, at = {@At("RETURN")})
   private void octoclient$menuClickSound(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      if ((Object)this instanceof OctoMenuScreen && event.button() == 0 && Boolean.TRUE.equals(cir.getReturnValue())) {
         ClientSounds.click();
      }
   }
}
