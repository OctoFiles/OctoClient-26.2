package dev.octoclient.mixin;

import dev.octoclient.ui.ServerListDrag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerList;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Drag-and-drop ordering for the multiplayer server list.
 *
 * <p>A row keeps behaving exactly as before on a normal click: the press still
 * selects it, the icon block still joins or nudge the row one step, and the star
 * still toggles the favourite. Only a press on the free part of a row arms the
 * drag, which then follows the pointer in {@code mouseDragged} and is committed
 * on release.</p>
 *
 * <p>The hook sits on {@code AbstractContainerWidget} because that is where the
 * mouse methods are declared; every handler leaves immediately unless it runs
 * for the server list.</p>
 */
@Mixin(AbstractContainerWidget.class)
public class ServerListDragMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void octoclient$beginDrag(MouseButtonEvent event, boolean doubleClick,
                                      CallbackInfoReturnable<Boolean> cir) {
        // A click always ends a drag that never saw its release.
        ServerListDrag.cancel();
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT
                || !((Object) this instanceof ServerSelectionList list)) {
            return;
        }
        JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
        if (screen == null) {
            return;
        }
        ServerList servers = screen.getServers();
        if (servers.size() < 2) {
            return;
        }
        int row = ServerListDrag.rowAt(list, event.x(), event.y());
        if (row < 0 || row >= list.children().size()) {
            return;
        }
        if (!(list.children().get(row) instanceof ServerSelectionList.OnlineServerEntry entry)) {
            return;
        }
        if (ServerListDrag.onControl(entry, event.x(), event.y())) {
            return;
        }
        int index = ServerListDrag.indexOf(servers, entry.getServerData());
        if (index >= 0) {
            ServerListDrag.begin(index);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void octoclient$drag(MouseButtonEvent event, double dragX, double dragY,
                                 CallbackInfoReturnable<Boolean> cir) {
        if (!ServerListDrag.active()) {
            return;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT
                || !((Object) this instanceof ServerSelectionList list)) {
            ServerListDrag.cancel();
            return;
        }
        JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
        if (screen == null) {
            ServerListDrag.cancel();
            return;
        }
        int source = ServerListDrag.source();
        int rowTop = list.getRowTop(source);
        int rowHeight = list.getRowBottom(source) - rowTop;
        ServerListDrag.hover(event.y(), rowTop, rowHeight, screen.getServers().size());
        cir.setReturnValue(true);
    }

    /**
     * Commits the move. The release is not consumed: vanilla still clears the
     * list's drag state afterwards, only with the rows already reordered.
     */
    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void octoclient$drop(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!ServerListDrag.active()) {
            return;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT
                || !((Object) this instanceof ServerSelectionList list)) {
            ServerListDrag.cancel();
            return;
        }
        JoinMultiplayerScreen screen = octoclient$multiplayerScreen();
        if (screen == null) {
            ServerListDrag.cancel();
            return;
        }
        ServerListDrag.apply(screen.getServers(), list);
    }

    private static JoinMultiplayerScreen octoclient$multiplayerScreen() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.gui.screen() instanceof JoinMultiplayerScreen screen
                ? screen : null;
    }
}
