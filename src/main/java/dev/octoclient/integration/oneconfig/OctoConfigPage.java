package dev.octoclient.integration.oneconfig;

import androidx.compose.runtime.Composer;
import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup;

/**
 * The OctoClient entries in OneConfig's navigation sidebar.
 *
 * <p>"OctoClient" is a OneConfig builtin page whose route is the mod config route of the OctoClient
 * config, so selecting it opens the card page and the sidebar keeps the entry highlighted, exactly
 * like the Themes or Preferences entries do. "Cosmetics" is a separate page of its own
 * ({@link CosmeticsPageKt#cosmeticsPage()}) with Compose content: cosmetics are shown as a gallery
 * of cards with previews and a switch, not as rows of the client config.</p>
 */
public final class OctoConfigPage {
    /** OneConfig prefixes builtin page keys with its own namespace. */
    public static final String PAGE_NAMESPACE = "oneconfig:";
    public static final String OCTOCLIENT_PAGE_KEY = "octoclient_menu";
    public static final String OCTOCLIENT_PAGE_ID = PAGE_NAMESPACE + OCTOCLIENT_PAGE_KEY;
    /** The cosmetics page keeps its own id, because it is not a builtin page. */
    public static final String COSMETICS_PAGE_ID = "octoclient:cosmetics";
    /** Card-style gallery: thumbnails of every style plus a live sample panel. */
    public static final String STYLES_PAGE_ID = "octoclient:styles";
    /** Our own credits page, because OneConfig's is fixed to its own data. */
    public static final String CREDITS_PAGE_ID = "octoclient:credits";

    private static boolean installed;

    private OctoConfigPage() {
    }

    /** Registers the sidebar entries once; safe to call repeatedly. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        registerOctoClientPage();
        registerCosmeticsPage();
        registerStylesPage();
    }

    /** The OctoClient entry opens the module config page, the way it always has. */
    private static void registerOctoClientPage() {
        try {
            Object route = Class.forName(
                            "org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute")
                    .getConstructor(String.class, String.class, String.class)
                    .newInstance(OctoOneConfig.CONFIG_ID, null, null);
            Class<?> pageType = Class.forName(
                    "org.polyfrost.oneconfig.internal.ui.navigation.BuiltinPage");
            Function2<Composer, Integer, Unit> empty = (composer, changed) -> Unit.INSTANCE;
            OneConfigPage page = (OneConfigPage) pageType.getConstructor(String.class, String.class,
                            String.class, PageGroup.class, int.class, Object.class,
                            Function2.class)
                    .newInstance(OCTOCLIENT_PAGE_KEY, "OctoClient", "layers",
                            PageGroup.MODS_AND_OPTIONS, 0, route, empty);
            OneConfigPages.registerIfAbsent(page);
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not register the OctoClient sidebar page: "
                    + unwrap(t));
        }
    }

    /** The Cosmetics entry shows the gallery page with its own Compose content. */
    private static void registerCosmeticsPage() {
        try {
            OneConfigPages.registerIfAbsent(CosmeticsPageKt.cosmeticsPage());
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not register the Cosmetics sidebar page: "
                    + unwrap(t));
        }
    }

    /** The Styles entry shows every card style as a thumbnail and applies it on click. */
    private static void registerStylesPage() {
        try {
            OneConfigPages.registerIfAbsent(StylesPageKt.stylesPage());
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not register the Styles sidebar page: "
                    + unwrap(t));
        }
    }

    private static Throwable unwrap(Throwable t) {
        return t instanceof java.lang.reflect.InvocationTargetException
                && t.getCause() != null ? t.getCause() : t;
    }
}
