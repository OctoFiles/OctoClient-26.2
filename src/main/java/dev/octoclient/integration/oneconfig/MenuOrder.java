package dev.octoclient.integration.oneconfig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * User-defined order of the OctoClient rows inside OneConfig's module list.
 *
 * <p>Modules are dragged inside the list; only their names are stored, so a
 * module added by a later update simply lands at the end until it is moved.</p>
 */
public final class MenuOrder {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("octoclient_menu_order.json");
    private static final List<String> ORDER = new ArrayList<>();

    static {
        load();
    }

    private MenuOrder() {
    }

    /** Position of a module in the list; unknown modules sort to the end. */
    static synchronized int rank(String moduleName) {
        int index = ORDER.indexOf(moduleName);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    /** Drops a dragged module onto {@code target}, keeping the rest of the list intact. */
    static synchronized void move(String dragged, String target) {
        if (dragged == null || target == null || dragged.equals(target)) {
            return;
        }
        fill();
        ORDER.remove(dragged);
        int index = ORDER.indexOf(target);
        if (index < 0) {
            ORDER.add(dragged);
        } else {
            ORDER.add(index, dragged);
        }
        save();
    }

    /** Adds modules the file does not know about yet, in catalog order. */
    private static void fill() {
        for (Module module : ModuleManager.get().getModules()) {
            if (!ORDER.contains(module.getName())) {
                ORDER.add(module.getName());
            }
        }
    }

    private static void load() {
        try {
            if (!Files.exists(FILE)) {
                return;
            }
            String json = Files.readString(FILE, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonArray()) {
                return;
            }
            JsonArray array = parsed.getAsJsonArray();
            for (JsonElement element : array) {
                if (element.isJsonPrimitive()) {
                    ORDER.add(element.getAsString());
                }
            }
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not read the menu order: " + t);
        }
    }

    private static void save() {
        try {
            JsonArray array = new JsonArray();
            for (String name : ORDER) {
                array.add(name);
            }
            Path parent = FILE.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(FILE, array.toString(), StandardCharsets.UTF_8);
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not write the menu order: " + t);
        }
    }
}
