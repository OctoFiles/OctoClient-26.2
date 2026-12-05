package dev.octoclient.integration.oneconfig;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps OctoClient out of Minecraft's controls screen.
 *
 * <p>OneConfig gives every config option a keybind of its own and mirrors those into the game's
 * key list as an "OctoClient (OneConfig)" group. OctoClient does all of its own key handling in its
 * own {@code OctoClient} category, so that mirrored group is pure noise: this class drops the
 * mirrored bindings from {@link Options#keyMappings} (and their now empty category) whenever
 * OneConfig rebuilds them, e.g. after the config tree is registered or a profile is loaded.</p>
 */
public final class OctoKeybindFilter {
    /** Category id prefix OneConfig derives from our config: {@code oneconfig:octoclient__...}. */
    private static final String MIRROR_PREFIX = "oneconfig:octoclient";

    private static Field mappingsField;
    private static Field sortOrderField;
    private static boolean reported;
    private static int ticks;
    /** Guards the widget rebuild that follows a late strip, so it cannot recurse. */
    private static boolean rebuilding;

    private OctoKeybindFilter() {
    }

    /** Starts the guards that keep the mirrored bindings out of the controls screen. */
    public static void install() {
        strip();
        // The controls screen builds its rows from Options.keyMappings in init(), so the
        // mirror has to be gone before that runs. OneConfig re-registers its bindings
        // whenever it reloads a config, which used to leave the rows in place.
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            if (screen instanceof KeyBindsScreen) {
                strip();
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof KeyBindsScreen) || rebuilding) {
                return;
            }
            if (strip()) {
                // A group slipped in during init: rebuild the rows from the clean list.
                rebuilding = true;
                try {
                    screen.init(screen.width, screen.height);
                } catch (Throwable t) {
                    System.err.println("[OctoClient] could not refresh the controls screen: " + t);
                } finally {
                    rebuilding = false;
                }
            }
        });
        // OneConfig re-registers its bindings when the config tree is rebuilt (profile switch,
        // theme reload). Re-checking twice a second costs nothing and keeps the screen clean.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++ticks % 20 == 0) {
                strip();
            }
        });
    }

    /**
     * Removes OneConfig's mirrored OctoClient bindings from the game's key list.
     *
     * @return whether anything was removed
     */
    public static boolean strip() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null) {
            return false;
        }
        try {
            KeyMapping[] all = mappings(minecraft.options);
            if (all == null || all.length == 0) {
                return false;
            }
            List<KeyMapping> keep = new ArrayList<>(all.length);
            for (KeyMapping mapping : all) {
                if (mapping != null && !isMirror(mapping)) {
                    keep.add(mapping);
                }
            }
            if (keep.size() == all.length) {
                return false;
            }
            mappingsField.set(minecraft.options, keep.toArray(new KeyMapping[0]));
            dropCategory();
            if (!reported) {
                reported = true;
                System.out.println("[OctoClient] removed " + (all.length - keep.size())
                        + " mirrored OneConfig keybinds from the controls screen");
            }
            return true;
        } catch (Throwable t) {
            if (!reported) {
                reported = true;
                System.err.println("[OctoClient] could not clean the controls screen: " + t);
            }
            return false;
        }
    }

    private static boolean isMirror(KeyMapping mapping) {
        KeyMapping.Category category = mapping.getCategory();
        return category != null && category.id().toString().startsWith(MIRROR_PREFIX);
    }

    private static KeyMapping[] mappings(Options options) throws Exception {
        if (mappingsField == null) {
            Field field = Options.class.getDeclaredField("keyMappings");
            field.setAccessible(true);
            mappingsField = field;
        }
        return (KeyMapping[]) mappingsField.get(options);
    }

    /** Removes the now empty "OctoClient (OneConfig)" group from the controls screen order. */
    private static void dropCategory() throws Exception {
        if (sortOrderField == null) {
            Field field = KeyMapping.Category.class.getDeclaredField("SORT_ORDER");
            field.setAccessible(true);
            sortOrderField = field;
        }
        Object value = sortOrderField.get(null);
        if (value instanceof List<?> order) {
            @SuppressWarnings("unchecked")
            List<KeyMapping.Category> categories = (List<KeyMapping.Category>) order;
            categories.removeIf(category -> category.id().toString().startsWith(MIRROR_PREFIX));
        }
    }
}
