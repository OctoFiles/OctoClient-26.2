package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.module.secret.SecretTabUnlock;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Dependencies;
import org.polyfrost.oneconfig.api.config.v1.MetaKeys;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.Visualizer;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Exposes OctoClient's runtime module catalog to the unmodified OneConfig GUI.
 *
 * <p>The tree is built from {@link ModuleManager} on every config/profile rebuild, so a module or
 * setting added by a future port appears without editing this class. Values are simple OneConfig
 * properties backed by the original OctoClient settings: OneConfig owns the widgets and the
 * profile files, while {@code octoclient.json} stays the authoritative client config.</p>
 */
public final class OctoOneConfig extends Config {
    /** Config id OneConfig files this client under; its native page is opened with it. */
    public static final String CONFIG_ID = "octoclient";
    /** Category the sidebar's Cosmetics entry preselects on the card page. */
    public static final String COSMETICS_CATEGORY = "Cosmetics";
    private static final String ENABLED_ID = "enabled";
    /** Per-module favorite star; the row title shows it. */
    private static final String FAVORITE_ID = "favorite";
    /** Set when a property wants the tree rebuilt on the next tick. */
    private static boolean rebuildPending;
    private static final String DEFAULT_SUBCATEGORY = "Modules";

    private static OctoOneConfig instance;
    /** True while the tree is rebuilt, so the merge does not save the configs once per property. */
    private static boolean rebuilding;

    private final List<Runnable> valueTasks = new ArrayList<>();
    private final List<Runnable> callbackTasks = new ArrayList<>();
    private final Map<String, Property<Boolean>> moduleToggles = new HashMap<>();
    private final Set<String> usedIds = new HashSet<>();
    /** Module name to its group, so the fold state can be remembered across list scrolling. */
    private final Map<String, Tree> moduleGroups = new HashMap<>();
    /**
     * Modules whose settings the user folded shut. OneConfig's list is lazy, so a row that
     * scrolls out is rebuilt from the tree; without this every group popped open again.
     */
    /**
     * Modules whose settings the user opened. Everything else starts folded, so the
     * list shows the module names instead of a wall of sliders on every open.
     */
    private static final Set<String> EXPANDED_MODULES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /**
     * Extra search words for the config card. OneConfig indexes these next to the
     * titles, so the RSHIFT search finds a module by what people call it.
     */
    private static final List<String> EXTRA_ALIASES = List.of(
            "octo", "octoclient", "hud", "modules", "client", "dashboard",
            "fullbright", "gamma", "bright", "night vision", "esp", "cheat");

    public OctoOneConfig() {
        super(CONFIG_ID, "OctoClient", Config.Category.OTHER);
        instance = this;
        SecretTabUnlock.onUnlockChanged(this::refreshTree);
        for (Module module : ModuleManager.get().getModules()) {
            module.addOnToggle(m -> syncModule(m.getName(), m.isEnabled()));
        }
    }

    /** Keep the OneConfig card in sync when the hidden dashboard tab is unlocked in-game. */
    private void refreshTree() {
        if (tree == null) {
            return;
        }
        tree = null;
        // Registering the new tree overwrites every property of the old one, which runs their
        // change callbacks. Writing the client and theme config for each of those (hundreds of
        // settings) used to stall the tick and could throw its way out of it.
        rebuilding = true;
        try {
            initialize(false);
        } finally {
            rebuilding = false;
        }
    }

    @Override
    protected Tree makeTree() {
        valueTasks.clear();
        callbackTasks.clear();
        moduleToggles.clear();
        moduleGroups.clear();
        usedIds.clear();

        Tree root = new Tree(id, title, "OctoClient modules and settings", null);
        root.addMetadata("mod_card_description",
                "Dark & sleek utility client modules and settings.");
        root.addMetadata("aliases", searchAliases());
        // The client keeps its keys in its own controls category; stop OneConfig
        // from mirroring them into a second "OctoClient (OneConfig)" group.
        root.addMetadata("oc_no_mc_mirror", true);
        for (Module module : orderedModules()) {
            // The secret dashboard tab keeps its arrow-sequence unlock gate.
            if (module.getCategory() == ModuleCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
                continue;
            }
            // Cosmetics are their own sidebar page (a preview gallery), not rows of
            // the module list, so the General view never shows them twice.
            if (isCosmetic(module)) {
                continue;
            }
            addModule(root, module);
        }
        return root;
    }

    /** A cosmetic, whatever category it was registered under. */
    private static boolean isCosmetic(Module module) {
        return module.getCategory() == ModuleCategory.COSMETICS
                || module.getClass().getPackageName().endsWith(".cosmetics");
    }

    /** Catalog in the order the user arranged by dragging rows in the menu. */
    private static List<Module> orderedModules() {
        List<Module> ordered = new ArrayList<>(ModuleManager.get().getModules());
        ordered.sort(Comparator.comparingInt(module -> MenuOrder.rank(module.getName())));
        return ordered;
    }

    /** Rebuilds the list after a row was dragged, so the new order shows at once. */
    static void rebuild() {
        OctoOneConfig config = instance;
        if (config == null) {
            return;
        }
        try {
            config.refreshTree();
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not rebuild the OneConfig menu: " + t);
        }
    }

    @Override
    protected void onInitialized(Tree tree) {
        super.onInitialized(tree);
        // OneConfig may have overwritten the simple properties from its profile file while the
        // tree was registered. Push the authoritative OctoClient values back before wiring the
        // callbacks, then let future GUI edits flow into the original settings.
        for (Runnable task : valueTasks) {
            task.run();
        }
        for (Runnable task : callbackTasks) {
            task.run();
        }
        save();
    }

    /** Pushes the authoritative client values into the visible OneConfig widgets. */
    public static void syncFromClient() {
        OctoOneConfig config = instance;
        if (config == null) {
            return;
        }
        for (Runnable task : config.valueTasks) {
            task.run();
        }
    }

    /** Asks for the tree to be rebuilt once the current click or tick has finished. */
    public static void requestRebuild() {
        rebuildPending = true;
    }

    /** Applies a rebuild requested by a property, at a safe point in the tick. */
    public static void applyPendingRebuild() {
        if (!rebuildPending) {
            return;
        }
        rebuildPending = false;
        rebuild();
    }

    /**
     * Keeps the OneConfig module switch in step with keybind, row and dashboard toggles.
     *
     * <p>The property has to be set through {@code set}, not silently: the switch draws
     * from a callback that only fires on a real set, so a silent write left it showing the
     * old state after a row click had already switched the module.</p>
     */
    private static void syncModule(String moduleName, boolean enabled) {
        OctoOneConfig config = instance;
        if (config == null) {
            return;
        }
        Property<Boolean> property = config.moduleToggles.get(moduleName);
        if (property != null && !Objects.equals(property.get(), enabled)) {
            property.set(enabled);
        }
    }

    private void addModule(Tree root, Module module) {
        Tree group = new Tree(uniqueId("module." + module.getCategory().id + "." + module.getName()),
                module.getName(), module.getDescription(), null);
        group.addMetadata(MetaKeys.CATEGORY.getName(), module.getCategory().title);
        group.addMetadata(MetaKeys.SUBCATEGORY.getName(), subcategory(module));
        moduleGroups.put(module.getName(), group);
        if (!EXPANDED_MODULES.contains(module.getName())) {
            group.addMetadata(MetaKeys.COLLAPSED.getName(), Boolean.TRUE);
        }

        Property<Boolean> toggle = option(group, ENABLED_ID, module.getName(), module.getDescription(),
                Boolean.class, module.isEnabled(), module.isEnabled(), null,
                module::setEnabled, module::isEnabled);
        group.addMetadata("enableToggle", toggle);
        moduleToggles.put(module.getName(), toggle);
        toggle.addMetadata(OctoOneConfigUi.MODULE_METADATA, module.getName());
        Dependencies.disableAllUnless(group, ENABLED_ID);

        // The old dashboard's favorite star lives here now: a card click is the module
        // switch, so the star gets its own row instead of a card gesture. The row title
        // carries the star and is refreshed by the deferred rebuild.
        option(group, FAVORITE_ID, "Favorite", "Show a star on this module's row",
                Boolean.class, module.isFavorited(), Boolean.FALSE, null,
                next -> {
                    if (next == null || next == module.isFavorited()) {
                        return;
                    }
                    module.setFavorited(next);
                    saved();
                    requestRebuild();
                },
                module::isFavorited);

        int index = 0;
        for (Setting<?> setting : module.getConfigSettings()) {
            addSetting(group, setting, index++);
        }
        addKeybind(group, module, index++);
        // The dashboard adds its Reset row separately; keep that behavior here too.
        if (!module.getConfigSettings().contains(module.resetAction())) {
            addButton(group, module.resetAction(), uniqueId("setting." + index + ".reset"));
        }
        root.put(group);
    }

    private static String subcategory(Module module) {
        if (module.getCategory() == ModuleCategory.SECRET && module.getSection() != null) {
            return module.getSection().label;
        }
        return DEFAULT_SUBCATEGORY;
    }

    private void addSetting(Tree group, Setting<?> setting, int index) {
        String optionId = uniqueId("setting." + index + "." + setting.getName());
        String name = setting.getName();
        String description = setting.getDescription();

        if (setting instanceof BooleanSetting value) {
            option(group, optionId, name, description, Boolean.class,
                    value.getValue(), value.getDefaultValue(), Visualizer.SwitchVisualizer.class,
                    value::setValue, value::getValue);
            return;
        }
        if (setting instanceof NumberSetting value) {
            Property<Double> property = option(group, optionId, name, description, Double.class,
                    snapped(value, value.getValue()), snapped(value, value.getDefaultValue()),
                    Visualizer.SliderVisualizer.class,
                    next -> {
                        if (next != null) {
                            value.setRaw(next);
                            saved();
                        }
                    },
                    () -> snapped(value, value.getValue()));
            property.addMetadata(MetaKeys.MIN.getName(), value.getMin());
            property.addMetadata(MetaKeys.MAX.getName(), value.getMax());
            if (value.getStep() > 0d) {
                property.addMetadata(MetaKeys.STEP.getName(), value.getStep());
            }
            return;
        }
        if (setting instanceof ModeSetting value) {
            List<String> options = value.getOptions();
            Property<Integer> property = option(group, optionId, name, description, Integer.class,
                    modeIndex(options, value.getValue()), modeIndex(options, value.getDefaultValue()),
                    Visualizer.DropdownVisualizer.class,
                    next -> {
                        if (next != null && next >= 0 && next < options.size()) {
                            value.select(options.get(next));
                            saved();
                        }
                    },
                    () -> modeIndex(options, value.getValue()));
            property.addMetadata(MetaKeys.OPTIONS.getName(), new ArrayList<>(options));
            return;
        }
        if (setting instanceof ColorSetting value) {
            option(group, optionId, name, description, PolyColor.class,
                    polyColor(value.getValue()), polyColor(value.getDefaultValue()),
                    Visualizer.ColorVisualizer.class,
                    next -> {
                        if (next != null) {
                            value.setValue(next.getRawArgb());
                            saved();
                        }
                    },
                    () -> polyColor(value.getValue()));
            return;
        }
        if (setting instanceof TextSetting value) {
            Property<String> property = option(group, optionId, name, description, String.class,
                    value.getValue(), value.getDefaultValue(), Visualizer.TextVisualizer.class,
                    next -> {
                        value.setValue(next);
                        saved();
                    },
                    value::getValue);
            property.addMetadata("placeholder", "Enter text");
            property.addMetadata("multiline", false);
            // OneConfig's text widget enforces the regex while typing; TextSetting still truncates
            // on write so the client's own limit remains authoritative.
            property.addMetadata("regex", "^.{0," + value.getMaxLength() + "}$");
            return;
        }
        // Module keys stay in the client: exposing them here made OneConfig register one
        // Minecraft keybind per module, which filled the game's controls list with an
        // "OctoClient (OneConfig)" group and, once the ??? tab was unlocked, hundreds of rows.
        if (setting instanceof KeybindSetting) {
            return;
        }
        if (setting instanceof ActionSetting value) {
            addButton(group, value, optionId);
        }
    }

    /**
     * One row for the module's own key. The bind never mirrors into Minecraft's
     * controls list: the client keeps its keys in its own category, and a mirror per
     * module is exactly what filled that list with rows.
     */
    private void addKeybind(Tree group, Module module, int index) {
        KeybindSetting setting = module.toggleKeySetting();
        OneConfigKeybind bind = newKeybind(setting.getKeyCode());
        Property<OneConfigKeybind> property = Properties.simple(
                uniqueId("setting." + index + ".hotkey"),
                "Hotkey", "Press this key to toggle the module", bind, OneConfigKeybind.class);
        property.addMetadata("oc_no_mc_mirror", true);
        property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.KeybindVisualizer.class);
        property.addMetadata("default", newKeybind(setting.getDefaultValue()));
        group.put(property);
        callbackTasks.add(() -> property.addCallback((Predicate<OneConfigKeybind>) next -> {
            if (next == null) {
                return false;
            }
            int[] codes = next.getKeyCodes();
            int key = codes == null || codes.length == 0 ? 0 : codes[0];
            if (key != setting.getKeyCode()) {
                setting.setValue(key);
                saved();
            }
            return false;
        }));
    }

    private static OneConfigKeybind newKeybind(int keyCode) {
        OneConfigKeybind bind = new OneConfigKeybind(
                keyCode == 0 ? null : new int[]{keyCode}, null, (byte) 0, 0L,
                pressed -> Boolean.FALSE);
        // The key is handled by the client itself (Module#pollToggleKey), so nothing
        // may be mirrored into the game's controls screen.
        bind.setMirrorToVanilla(false);
        return bind;
    }

    /** Search words for the config card: modules, categories and common names. */
    private static List<String> searchAliases() {
        List<String> aliases = new ArrayList<>(EXTRA_ALIASES);
        for (Module module : ModuleManager.get().getModules()) {
            if (!aliases.contains(module.getName())) {
                aliases.add(module.getName());
            }
            if (!aliases.contains(module.getCategory().title)) {
                aliases.add(module.getCategory().title);
            }
        }
        return aliases;
    }

    /**
     * Remembers whether a module's settings are folded. OneConfig's option list is
     * lazy, so a row that scrolls out is rebuilt from the tree; without this record
     * every group came back open.
     */
    static void setModuleCollapsed(String moduleName, boolean collapsed) {
        if (collapsed) {
            EXPANDED_MODULES.remove(moduleName);
        } else {
            EXPANDED_MODULES.add(moduleName);
        }
        OctoOneConfig config = instance;
        Tree group = config == null ? null : config.moduleGroups.get(moduleName);
        if (group == null) {
            return;
        }
        if (collapsed) {
            group.addMetadata(MetaKeys.COLLAPSED.getName(), Boolean.TRUE);
        } else {
            group.removeMetadata(MetaKeys.COLLAPSED.getName());
        }
    }

    static boolean isModuleCollapsed(String moduleName) {
        return !EXPANDED_MODULES.contains(moduleName);
    }


    private void addButton(Tree group, ActionSetting setting, String optionId) {
        Property<Void> property = Properties.dummy(optionId, setting.getName(), setting.getDescription());
        property.addMetadata("oc_no_mc_mirror", true);
        property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.ButtonVisualizer.class);
        property.addMetadata("text", setting.getValue());
        property.addMetadata("runnable", (Runnable) () -> {
            setting.activate();
            saved();
        });
        group.put(property);
    }

    private <T> Property<T> option(Tree group, String id, String title, String description,
                                   Class<T> type, T value, T defaultValue,
                                   Class<? extends Visualizer> visualizer,
                                   Consumer<T> writer, Supplier<T> current) {
        Property<T> property = Properties.simple(id, title, description, value, type);
        if (defaultValue != null) {
            property.addMetadata("default", defaultValue);
        }
        // OneConfig mirrors keybind properties into the game's controls list as its
        // own "OctoClient (OneConfig)" category. The client keeps every key in its
        // own OctoClient category, so nothing here may be mirrored.
        property.addMetadata("oc_no_mc_mirror", true);
        if (visualizer != null) {
            property.addMetadata(MetaKeys.VISUALIZER.getName(), visualizer);
        }
        group.put(property);
        valueTasks.add(() -> property.setAsSilently(current.get()));
        callbackTasks.add(() -> property.addCallback((Predicate<T>) next -> {
            writer.accept(next);
            saved();
            return false;
        }));
        return property;
    }

    /** Persist to the authoritative client config and keep the OneConfig theme in sync. */
    private static void saved() {
        if (rebuilding) {
            return;
        }
        try {
            ConfigManager.save();
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not save the OneConfig values: " + t);
        }
        try {
            OctoConfigTheme.refresh();
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not refresh the OneConfig theme: " + t);
        }
    }

    private String uniqueId(String base) {
        String clean = slug(base);
        String candidate = clean;
        int suffix = 2;
        while (!usedIds.add(candidate)) {
            candidate = clean + "." + suffix++;
        }
        return candidate;
    }

    private static String slug(String value) {
        // OneConfig serializes IDs as NightConfig paths, so a dot would silently turn a flat
        // node into a nested tree. That breaks the round-trip of dynamically built configs.
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        return slug.isEmpty() ? "item" : slug;
    }

    private static double snapped(NumberSetting setting, double value) {
        double snapped = Math.max(setting.getMin(), Math.min(setting.getMax(), value));
        if (setting.getStep() > 0d) {
            snapped = setting.getMin()
                    + Math.round((snapped - setting.getMin()) / setting.getStep()) * setting.getStep();
        }
        return Math.max(setting.getMin(), Math.min(setting.getMax(), snapped));
    }

    private static int modeIndex(List<String> options, String value) {
        int index = options.indexOf(value);
        return index < 0 ? 0 : index;
    }

    private static PolyColor polyColor(int packedArgb) {
        return new PolyColor(packedArgb, false, 1f);
    }
}
