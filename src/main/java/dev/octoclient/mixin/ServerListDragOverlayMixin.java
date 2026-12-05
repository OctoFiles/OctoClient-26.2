package dev.octoclient.mixin;

import dev.octoclient.ui.ServerListDrag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Draws the drop hint of a server list drag.
 *
 * <p>The held row gets a translucent veil and an accent edge so it is clear
 * which entry is moving; the row it would land on gets an insertion line on the
 * side it comes from. The scissor is already off at this point, so the hint is
 * not clipped at the list border.</p>
 */
@Mixin(AbstractSelectionList.class)
public class ServerListDragOverlayMixin {
    private static final int VEIL = 0x554A90FF;
    private static final int EDGE = 0xFF7FC4FF;
    private static final int DROP_LINE = 0xFFFFC857;

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void octoclient$drawDragHint(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         float partialTick, CallbackInfo ci) {
        if (!ServerListDrag.active()
                || !((Object) this instanceof ServerSelectionList list)) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || !(client.gui.screen() instanceof JoinMultiplayerScreen screen)) {
            return;
        }
        ServerList servers = screen.getServers();
        int source = ServerListDrag.source();
        int target = ServerListDrag.target();
        List<ServerSelectionList.Entry> rows = list.children();
        for (ServerSelectionList.Entry row : rows) {
            if (!(row instanceof ServerSelectionList.OnlineServerEntry entry)) {
                continue;
            }
            int index = ServerListDrag.indexOf(servers, entry.getServerData());
            if (index < 0) {
                continue;
            }
            int left = entry.getX() + 1;
            int right = entry.getX() + entry.getWidth() - 1;
            int top = entry.getY() + 1;
            int bottom = entry.getY() + entry.getHeight() - 1;
            if (index == source) {
                graphics.fill(left, top, right, bottom, VEIL);
                graphics.fill(left, top, left + 2, bottom, EDGE);
            }
            if (index == target && target != source) {
                // Below the row when moving down, above it when moving up.
                int y = target > source ? bottom - 1 : top;
                graphics.fill(left, y, right, y + 2, DROP_LINE);
            }
        }
    }
}
