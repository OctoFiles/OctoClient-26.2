package dev.octoclient.ui;

import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

import java.util.List;

/**
 * Drag state of the multiplayer server list.
 *
 * <p>The vanilla list moves one row per click with the small arrow buttons in a
 * row's icon block; this adds the pointer variant: a press on the row itself
 * arms a drag, moving the pointer picks the row it would land on, and releasing
 * writes the new order back to {@code servers.dat}. Only the state and the
 * reorder live here, so the two mixins that forward the mouse events and draw
 * the drop hint stay free of bookkeeping.</p>
 */
public final class ServerListDrag {
    /** The join icon and both arrow buttons share the left block of a row. */
    private static final int CONTROL_BLOCK = 32;
    /** Favourite star geometry, matching the star the server list draws. */
    private static final int STAR_SIZE = 9;
    private static final int STAR_RIGHT_INSET = 13;
    private static final int STAR_TOP_INSET = 14;

    private static int source = -1;
    private static int target = -1;

    private ServerListDrag() {
    }

    /** True while a row is held. */
    public static boolean active() {
        return source >= 0;
    }

    /** Index of the row being moved. */
    public static int source() {
        return source;
    }

    /** Index the held row would be dropped at. */
    public static int target() {
        return target;
    }

    public static void begin(int index) {
        source = index;
        target = index;
    }

    public static void cancel() {
        source = -1;
        target = -1;
    }

    /**
     * Follows the pointer: the drop slot is the row whose middle the pointer has
     * passed, so a row only moves on once the pointer is more than half way into
     * the next one instead of flickering at every pixel.
     */
    public static void hover(double mouseY, int rowTop, int rowHeight, int count) {
        if (!active() || count <= 0) {
            return;
        }
        int height = Math.max(1, rowHeight);
        double offset = mouseY - rowTop - height / 2.0;
        int rows = (int) Math.round(offset / height);
        target = Math.max(0, Math.min(count - 1, source + rows));
    }

    /** Index of the list row under the pointer, or -1 for empty list space. */
    public static int rowAt(AbstractSelectionList<?> list, double x, double y) {
        List<?> rows = list.children();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) instanceof GuiEventListener row && row.isMouseOver(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Index of a server in the saved list, compared by identity: two entries
     * may carry the same name, and a copy would make the wrong row move.
     */
    public static int indexOf(ServerList servers, ServerData data) {
        for (int i = 0; i < servers.size(); i++) {
            if (servers.get(i) == data) {
                return i;
            }
        }
        return -1;
    }

    /** True when a press landed on the join/arrow block or the favourite star. */
    public static boolean onControl(ServerSelectionList.OnlineServerEntry row, double x, double y) {
        int left = row.getContentX();
        int top = row.getContentY();
        if (x >= left && x < left + CONTROL_BLOCK && y >= top && y < top + CONTROL_BLOCK) {
            return true;
        }
        int starX = row.getContentRight() - STAR_RIGHT_INSET;
        int starY = top + STAR_TOP_INSET;
        return x >= starX && x <= starX + STAR_SIZE + 2
                && y >= starY - 1 && y <= starY + STAR_SIZE;
    }

    /**
     * Moves the held row to the drop slot, shifting the rows in between instead
     * of swapping two of them, then saves the list and rebuilds the rows.
     */
    public static void apply(ServerList servers, ServerSelectionList list) {
        int from = source;
        int to = target;
        cancel();
        if (from < 0 || from >= servers.size()) {
            return;
        }
        to = Math.max(0, Math.min(to, servers.size() - 1));
        if (to == from) {
            return;
        }
        ServerData moved = servers.get(from);
        if (to > from) {
            for (int i = from; i < to; i++) {
                servers.replace(i, servers.get(i + 1));
            }
        } else {
            for (int i = from; i > to; i--) {
                servers.replace(i, servers.get(i - 1));
            }
        }
        servers.replace(to, moved);
        // One save for the whole move, not one per shifted row.
        servers.save();
        list.updateOnlineServers(servers);
    }
}
