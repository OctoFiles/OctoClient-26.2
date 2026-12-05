package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Publishes every OctoClient HUD element to OneConfig's HUD system, so the
 * widgets can be arranged in OneConfig's own "Edit HUD" screen instead of the
 * client's separate editor.
 *
 * <p>OctoClient keeps drawing its HUD; OneConfig only owns the placement. That
 * is exactly what OneConfig's {@code OneConfigHudWrapper} contract is for: the
 * wrapper exposes id, name, position, scale and size, and OneConfig's editor
 * drags it, calling back into the client which stores the new coordinates in
 * {@code octoclient.json}.</p>
 *
 * <p>The HUD API ships in a nested jar that is not on the compile classpath, so
 * the wrapper is a reflective proxy over the interface. Nothing here needs a
 * compile-time dependency on OneConfig's HUD module.</p>
 */
public final class OctoHudBridge {
    /** Interface shipped inside OneConfig's hud jar; absent without OneConfig. */
    private static final String WRAPPER = "org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper";
    /** OneConfig's own wrapper type for compat HUDs (the class itself is package-private). */
    private static final String COMPAT_HUD = "org.polyfrost.oneconfig.api.hud.v1.OneConfigHudCompat";

    /** Interface default bodies, bound per proxy on demand. */
    private static final Map<Method, MethodHandle> DEFAULT_METHODS = new ConcurrentHashMap<>();

    /**
     * Publishes the HUD elements to OneConfig's design studio, so "Edit HUD" opens
     * Polyfrost's own editor. The studio paints a frame around every HUD it knows;
     * the element backgrounds are switched off in {@link #hidePlaceholderBoxes()} and
     * a disabled element reports itself hidden, so switched-off HUDs leave no box.
     */
    private static final boolean PUBLISH_TO_ONECONFIG = true;

    private static boolean installed;

    /** OneConfig config id per module, assigned once so ids never drift. */
    private static final Map<HudModule, String> IDS = new ConcurrentHashMap<>();

    /** Wrappers currently handed to OneConfig; only enabled modules are in here. */
    private static final Map<HudModule, Object> PUBLISHED = new ConcurrentHashMap<>();

    private OctoHudBridge() {
    }

    /** Registers one wrapper per enabled HUD module; safe to call more than once. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            Class.forName(WRAPPER);
        } catch (Throwable t) {
            // OneConfig not installed: the client's own editor stays the only one.
            return;
        }
        if (!PUBLISH_TO_ONECONFIG) {
            System.out.println("[OctoClient] HUD placement stays with OctoClient's own editor");
            return;
        }
        Set<String> usedIds = new HashSet<>();
        for (HudModule module : ModuleManager.get().getHudModules()) {
            String id = "octoclient:" + slug(module.getName());
            if (!usedIds.add(id)) {
                // Two modules share a display name ("Shield Status"); the class
                // name keeps their OneConfig configs and editor entries apart.
                id = "octoclient:" + slug(module.getClass().getSimpleName());
                usedIds.add(id);
            }
            IDS.put(module, id);
        }
        sync();
        hidePlaceholderBoxes();
        PolyTheme.report();
    }

    /**
     * Keeps OneConfig's HUD list equal to the enabled OctoClient HUD modules.
     *
     * <p>OneConfig's studio ignores a HUD that reports itself hidden: it still
     * paints a frame for every element it knows, so switched-off modules stayed
     * on screen as empty boxes. They are therefore taken out of OneConfig
     * entirely and added back when the module is switched on again.</p>
     */
    public static synchronized void sync() {
        if (!installed || !PUBLISH_TO_ONECONFIG) {
            return;
        }
        try {
            Class<?> wrapperType = Class.forName(WRAPPER);
            Class<?> managerType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
            Class<?> hudType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.Hud");
            Object manager = managerType.getField("INSTANCE").get(null);
            Method removeHud = managerType.getMethod("removeHud", hudType, boolean.class);
            Method register = wrapperType.getMethod("register");
            // OneConfig renames ids while loading its profiles, so the elements are
            // matched by the id each instance reports, not by instanceById().
            Map<String, Object> knownById = new java.util.HashMap<>();
            java.lang.reflect.Field idField = hudType.getField("id");
            for (Object hud : (Iterable<?>) managerType.getMethod("getActiveInstances").invoke(manager)) {
                try {
                    knownById.put(String.valueOf(idField.get(hud)), hud);
                } catch (Throwable ignored) {
                    // An element without an id cannot be one of ours.
                }
            }
            int added = 0;
            int removed = 0;
            for (HudModule module : ModuleManager.get().getHudModules()) {
                String id = IDS.get(module);
                if (id == null) {
                    continue;
                }
                boolean published = PUBLISHED.containsKey(module);
                Object known = knownById.get(id);
                if (module.isEnabled() && !published && known == null) {
                    Object wrapper = Proxy.newProxyInstance(OctoHudBridge.class.getClassLoader(),
                            new Class<?>[]{wrapperType}, new Handler(module, id));
                    register.invoke(wrapper);
                    PUBLISHED.put(module, wrapper);
                    added++;
                } else if (!module.isEnabled() && known != null) {
                    removeHud.invoke(manager, known, true);
                    PUBLISHED.remove(module);
                    removed++;
                }
            }
            if (added > 0 || removed > 0) {
                System.out.println("[OctoClient] OneConfig HUD list: +" + added + " / -" + removed
                        + " (now " + PUBLISHED.size() + " elements)");
            }
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not sync the HUD list: " + unwrap(t));
        }
    }

    /**
     * Turns OneConfig's own background off for the bridged HUDs.
     *
     * <p>A compat wrapper draws nothing itself; OctoClient paints the element. OneConfig
     * still fills a dark placeholder box behind every HUD, which in the editor looked like
     * a row of black bars over the world. The boxes carry no information, so they are
     * switched off; the element's own text stays visible and draggable.</p>
     */
    public static void hidePlaceholderBoxes() {
        try {
            Class<?> managerClass = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
            Object manager = managerClass.getField("INSTANCE").get(null);
            Object instances = managerClass.getMethod("getActiveInstances").invoke(manager);
            if (!(instances instanceof Iterable<?> huds)) {
                return;
            }
            // Every bridged element is wrapped in OneConfig's own compat HUD, so the
            // type alone identifies ours without reaching into OneConfig's config ids.
            Class<?> hudType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.Hud");
            java.lang.reflect.Method setBackground = hudType.getMethod("setShowBackground", boolean.class);
            int hidden = 0;
            int foreign = 0;
            for (Object hud : huds) {
                // Subclasses of the wrapper count as well, so check the prefix.
                if (hud.getClass().getName().startsWith(COMPAT_HUD)) {
                    setBackground.invoke(hud, false);
                    hidden++;
                } else {
                    foreign++;
                    System.out.println("[OctoClient] foreign OneConfig HUD: " + describe(hudType, hud));
                }
            }
            System.out.println("[OctoClient] OneConfig knows " + hidden + " bridged and " + foreign
                    + " other HUD elements");
            System.out.println("[OctoClient] hid OneConfig's HUD background on " + hidden + " elements");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not hide OneConfig's HUD placeholder boxes: " + t);
        }
    }

    /** One line per HUD, for the report when OneConfig's own elements show up. */
    private static String describe(Class<?> hudType, Object hud) {
        StringBuilder line = new StringBuilder(hud.getClass().getSimpleName());
        for (String method : new String[]{"getName", "getModId", "getHidden", "getStaticWidth"}) {
            try {
                line.append(' ').append(method).append('=').append(hudType.getMethod(method).invoke(hud));
            } catch (Throwable ignored) {
                // Method not in this OneConfig build.
            }
        }
        return line.toString();
    }

    private static Throwable unwrap(Throwable t) {
        return t instanceof InvocationTargetException && t.getCause() != null ? t.getCause() : t;
    }

    private static String slug(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    /** Maps OneConfig's wrapper calls onto one OctoClient HUD module. */
    private static final class Handler implements InvocationHandler {
        private final HudModule module;
        private final String id;

        Handler(HudModule module, String id) {
            this.module = module;
            this.id = id;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == args[0];
            }
            if ("toString".equals(name)) {
                return "OctoHud[" + id + "]";
            }
            try {
                switch (name) {
                    case "getId":
                        return id;
                    case "setId":
                        return null;
                    case "getName":
                        return module.getName();
                    case "setName":
                        return null;
                    case "getModId":
                        return "octoclient";
                    case "getX":
                        return module.x;
                    case "setX":
                        module.x = args == null ? 0f : asFloat(args[0]);
                        return null;
                    case "getY":
                        return module.y;
                    case "setY":
                        module.y = args == null ? 0f : asFloat(args[0]);
                        return null;
                    case "getScale":
                        return module.sizeSetting().getFloat();
                    case "setScale":
                        if (args != null) {
                            module.sizeSetting().setRaw(asFloat(args[0]));
                        }
                        return null;
                    case "getScaledWidth":
                        return module.width;
                    case "setScaledWidth":
                        module.width = args == null ? module.width : asFloat(args[0]);
                        return null;
                    case "getScaledHeight":
                        return module.height;
                    case "setScaledHeight":
                        module.height = args == null ? module.height : asFloat(args[0]);
                        return null;
                    case "getHidden":
                        // A disabled module must report hidden: OneConfig otherwise keeps
                        // an empty white placeholder box for every switched-off HUD in its
                        // "Edit HUD" studio, which covered the world with blank tiles.
                        // OneConfig skips hidden HUDs, so only the active widgets remain.
                        return !module.isEnabled();
                    case "setHidden":
                        module.setEnabled(args == null || !Boolean.TRUE.equals(args[0]));
                        return null;
                    case "getSupportsScale":
                        return true;
                    case "getPlacementReady":
                        return true;
                    case "getOwnsPlacement":
                        return false;
                    case "save":
                    case "onDragEnd":
                        ConfigManager.save();
                        return null;
                    default:
                        // register(), linkedProperties(), getResizeAxes() and the other
                        // default methods must run OneConfig's own implementation: the
                        // proxy swallows them otherwise, and register() is what actually
                        // adds the element to OneConfig's HUD manager and editor.
                        if (method.isDefault()) {
                            return invokeDefault(proxy, method, args);
                        }
                        return null;
                }
            } catch (Throwable t) {
                System.err.println("[OctoClient] HUD bridge '" + id + "' failed in " + name + ": " + t);
                return null;
            }
        }

        private static Object invokeDefault(Object proxy, Method method, Object[] args) throws Throwable {
            MethodHandle handle = DEFAULT_METHODS.get(method);
            if (handle == null) {
                Class<?> declaring = method.getDeclaringClass();
                handle = MethodHandles.privateLookupIn(declaring, MethodHandles.lookup())
                        .unreflectSpecial(method, declaring);
                DEFAULT_METHODS.put(method, handle);
            }
            return handle.bindTo(proxy).invokeWithArguments(args == null ? new Object[0] : args);
        }

        private static float asFloat(Object value) {
            return value instanceof Number number ? number.floatValue() : 0f;
        }
    }
}
