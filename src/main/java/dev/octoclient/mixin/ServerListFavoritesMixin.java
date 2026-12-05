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

/**
 * Puts a star on every row of the multiplayer server list.
 *
 * <p>Clicking it stores the server in {@code config/octoclient_servers.json},
 * which the launcher reads to offer the favourites next to the Play button.
 * The star sits in the lower right corner of a row, where vanilla only draws
 * the MOTD text on the left and the ping icon on the top right.</p>
 */
@Mixin(targets = "net.minecraft.client.gui.screens.multiplayer.ServerSelectionList$OnlineServerEntry")
public abstract class ServerListFavoritesMixin {
    private static final int STAR_SIZE = 9;
    private static final int STAR_RIGHT_INSET = 13;
    private static final int STAR_TOP_INSET = 14;
    private static final int STAR_COLOR = 0xFFFFC94D;
    private static final int STAR_IDLE_COLOR = 0xFF8A94A6;

    @Shadow
    public abstract ServerData getServerData();

    @Inject(method = "extractContent", at = @At("TAIL"))
    private void octoclient$drawStar(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            boolean hovered,
            float partialTick,
            CallbackInfo ci
    ) {
        ServerData data = this.getServerData();
        if (data == null || data.ip == null || data.ip.isBlank()) {
            return;
        }
        EntryBoundsMixin bounds = (EntryBoundsMixin) (Object) this;
        boolean favorite = FavoriteServers.isFavorite(data.ip);
        int x = bounds.octoclient$contentRight() - STAR_RIGHT_INSET;
        int y = bounds.octoclient$contentTop() + STAR_TOP_INSET;
        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(favorite ? "★" : "☆"),
                x,
                y,
                favorite ? STAR_COLOR : STAR_IDLE_COLOR
        );
        if (octoclient$overStar(mouseX, mouseY, x, y)) {
            graphics.setTooltipForNextFrame(
                    Component.literal(favorite ? "Favorit entfernen" : "Als Favorit im Launcher anzeigen"),
                    mouseX,
                    mouseY
            );
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void octoclient$clickStar(
            MouseButtonEvent event,
            boolean doubleClick,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (event.button() != 0) {
            return;
        }
        ServerData data = this.getServerData();
        if (data == null || data.ip == null || data.ip.isBlank()) {
            return;
        }
        EntryBoundsMixin bounds = (EntryBoundsMixin) (Object) this;
        int x = bounds.octoclient$contentRight() - STAR_RIGHT_INSET;
        int y = bounds.octoclient$contentTop() + STAR_TOP_INSET;
        if (!octoclient$overStar(event.x(), event.y(), x, y)) {
            return;
        }
        FavoriteServers.toggle(data.name, data.ip);
        // The click belongs to the star, not to the row (no join, no drag).
        cir.setReturnValue(true);
    }

    private boolean octoclient$overStar(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX <= x + STAR_SIZE + 2
                && mouseY >= y - 1 && mouseY <= y + STAR_SIZE;
    }
}
