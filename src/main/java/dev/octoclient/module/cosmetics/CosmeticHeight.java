package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The user-adjustable vertical position of a cosmetic.
 *
 * <p>Every cosmetic module carries its own "Height Offset" row, so a hat, a pair
 * of glasses or a back accessory can be nudged up or down without touching any
 * other item. The renderers read the same setting, which keeps previews and the
 * in-world model in step. Values are model pixels (1/16 block); the Aura's own
 * "Height" row is its ring size and is deliberately a different setting.</p>
 */
public final class CosmeticHeight {
    /** Setting name shared by the dashboard row and the renderers. */
    public static final String SETTING = "Height Offset";

    private static final Map<Integer, NumberSetting> CATALOG = new ConcurrentHashMap<>();

    private CosmeticHeight() {
    }

    /** The setting every cosmetic module adds to its settings list. */
    public static NumberSetting create() {
        return new NumberSetting(SETTING,
                "Move this cosmetic up or down (model pixels)", 0, -4, 4, 0.25);
    }

    /** Catalog modules register their row, so the renderer can find it by entry id. */
    public static void registerCatalog(int id, NumberSetting setting) {
        CATALOG.put(id, setting);
    }

    /** Offset of a catalog entry in model pixels. */
    public static float catalog(int id) {
        NumberSetting setting = CATALOG.get(id);
        return setting == null ? 0f : setting.getFloat();
    }

    /** Offset of the first enabled cosmetic of the given type, in model pixels. */
    public static float active(Class<? extends Module> type) {
        for (Module module : ModuleManager.get().getModules()) {
            if (type.isInstance(module) && module.isEnabled()) {
                return of(module);
            }
        }
        return 0f;
    }

    /** Offset of one module in model pixels; 0 for modules without the row. */
    public static float of(Module module) {
        if (module == null) {
            return 0f;
        }
        for (var setting : module.getSettings()) {
            if (setting instanceof NumberSetting number && number.getName().equals(SETTING)) {
                return number.getFloat();
            }
        }
        return 0f;
    }
}
