package dev.octoclient.mixin;

import dev.octoclient.config.FavoriteServers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"net.minecraft.client.gui.screens.multiplayer.ServerSelectionList$OnlineServerEntry"}
)
public abstract class ServerListFavoritesMixin {
   private static final int STAR_SIZE = 9;
   private static final int STAR_RIGHT_INSET = 13;
   private static final int STAR_TOP_INSET = 14;
   private static final int STAR_COLOR = -14003;
   private static final int STAR_IDLE_COLOR = -7695194;

   @Shadow
   public abstract ServerData getServerData();

   @Inject(
      method = {"extractContent"},
      at = {@At("TAIL")}
   )
   private void octoclient$drawStar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick, CallbackInfo ci) {
      ServerData data = this.getServerData();
      if (data != null && data.ip != null && !data.ip.isBlank()) {
         EntryBoundsMixin bounds = (EntryBoundsMixin)this;
         boolean favorite = FavoriteServers.isFavorite(data.ip);
         int x = bounds.octoclient$contentRight() - 13;
         int y = bounds.octoclient$contentTop() + 14;
         graphics.text(Minecraft.getInstance().font, Component.literal(favorite ? "★" : "☆"), x, y, favorite ? -14003 : -7695194);
         if (this.octoclient$overStar((double)mouseX, (double)mouseY, x, y)) {
            graphics.setTooltipForNextFrame(Component.literal(favorite ? "Favorit entfernen" : "Als Favorit im Launcher anzeigen"), mouseX, mouseY);
         }
      }
   }

   @Inject(
      method = {"mouseClicked"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$clickStar(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      if (event.button() == 0) {
         ServerData data = this.getServerData();
         if (data != null && data.ip != null && !data.ip.isBlank()) {
            EntryBoundsMixin bounds = (EntryBoundsMixin)this;
            int x = bounds.octoclient$contentRight() - 13;
            int y = bounds.octoclient$contentTop() + 14;
            if (this.octoclient$overStar(event.x(), event.y(), x, y)) {
               FavoriteServers.toggle(data.name, data.ip);
               cir.setReturnValue(true);
            }
         }
      }
   }

   private boolean octoclient$overStar(double mouseX, double mouseY, int x, int y) {
      return mouseX >= (double)x && mouseX <= (double)(x + 9 + 2) && mouseY >= (double)(y - 1) && mouseY <= (double)(y + 9);
   }
}
