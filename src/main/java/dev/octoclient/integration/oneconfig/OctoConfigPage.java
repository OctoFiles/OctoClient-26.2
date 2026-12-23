package dev.octoclient.integration.oneconfig;

import androidx.compose.runtime.Composer;
import java.lang.reflect.InvocationTargetException;
import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup;

public final class OctoConfigPage {
   public static final String PAGE_NAMESPACE = "oneconfig:";
   public static final String OCTOCLIENT_PAGE_KEY = "octoclient_menu";
   public static final String OCTOCLIENT_PAGE_ID = "oneconfig:octoclient_menu";
   public static final String MODULES_PAGE_ID = "octoclient:modules";
   public static final String COSMETICS_PAGE_ID = "octoclient:cosmetics";
   public static final String STYLES_PAGE_ID = "octoclient:styles";
   public static final String CREDITS_PAGE_ID = "octoclient:credits";
   private static boolean installed;

   private OctoConfigPage() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;
         registerHomePage();
         registerTabPages();
         registerFriendsPage();
         registerSettingsPage();
      }
   }

   private static void registerTabPages() {
      for (MenuTab tab : MenuTab.values()) {
         try {
            OneConfigPages.registerIfAbsent(MenuTabsKt.tabPage(tab));
         } catch (Throwable var5) {
            System.err.println("[OctoClient] could not register the " + tab + " tab: " + unwrap(var5));
         }
      }
   }

   private static void registerFriendsPage() {
      try {
         OneConfigPages.registerIfAbsent(MenuTabsKt.friendsPage());
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not register the friends page: " + unwrap(var1));
      }
   }

   private static void registerSettingsPage() {
      try {
         Object route = Class.forName("org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute")
            .getConstructor(String.class, String.class, String.class)
            .newInstance("octoclient", null, null);
         Class<?> pageType = Class.forName("org.polyfrost.oneconfig.internal.ui.navigation.BuiltinPage");
         Function2<Composer, Integer, Unit> empty = (composer, changed) -> Unit.INSTANCE;
         OneConfigPage page = (OneConfigPage)pageType.getConstructor(
               String.class, String.class, String.class, PageGroup.class, int.class, Object.class, Function2.class
            )
            .newInstance("octoclient_settings", "Settings", "settings", MenuGroups.client, 1, route, empty);
         OneConfigPages.registerIfAbsent(page);
      } catch (Throwable var4) {
         System.err.println("[OctoClient] could not register the settings page: " + unwrap(var4));
      }
   }

   private static void registerHomePage() {
      try {
         OneConfigPages.registerIfAbsent(HomePageKt.homePage());
         System.out.println("[OctoClient] dashboard page registered: octoclient:home");
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not register the dashboard page: " + unwrap(var1));
      }
   }

   private static void registerModulesPage() {
      try {
         OneConfigPages.unregister("oneconfig:octoclient_menu");
      } catch (Throwable var1) {
      }

      registerGridPage("oneconfig:octoclient_menu");
      if (!gridRegistered("oneconfig:octoclient_menu")) {
         registerGridPage("octoclient:modules");
      }
   }

   private static void registerGridPage(String pageId) {
      try {
         OneConfigPages.registerIfAbsent(ModulesPageKt.modulesPageAt(pageId));
         System.out.println("[OctoClient] module grid page registered: " + pageId + " active=" + gridRegistered(pageId));
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not register the module grid page " + pageId + ": " + unwrap(var2));
      }
   }

   public static boolean gridRegistered(String pageId) {
      try {
         return OneConfigPages.byId(pageId) instanceof ModulesOneConfigPage;
      } catch (Throwable var2) {
         return false;
      }
   }

   private static void registerOctoClientPage() {
      try {
         Object route = Class.forName("org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute")
            .getConstructor(String.class, String.class, String.class)
            .newInstance("octoclient", null, null);
         Class<?> pageType = Class.forName("org.polyfrost.oneconfig.internal.ui.navigation.BuiltinPage");
         Function2<Composer, Integer, Unit> empty = (composer, changed) -> Unit.INSTANCE;
         OneConfigPage page = (OneConfigPage)pageType.getConstructor(
               String.class, String.class, String.class, PageGroup.class, int.class, Object.class, Function2.class
            )
            .newInstance("octoclient_menu", "OctoClient", "layers", PageGroup.MODS_AND_OPTIONS, 0, route, empty);
         OneConfigPages.registerIfAbsent(page);
      } catch (Throwable var4) {
         System.err.println("[OctoClient] could not register the OctoClient sidebar page: " + unwrap(var4));
      }
   }

   private static void registerCosmeticsPage() {
      try {
         OneConfigPages.registerIfAbsent(CosmeticsPageKt.cosmeticsPage());
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not register the Cosmetics sidebar page: " + unwrap(var1));
      }
   }

   private static void registerStylesPage() {
      try {
         OneConfigPages.registerIfAbsent(StylesPageKt.stylesPage());
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not register the Styles sidebar page: " + unwrap(var1));
      }
   }

   private static Throwable unwrap(Throwable t) {
      return t instanceof InvocationTargetException && t.getCause() != null ? t.getCause() : t;
   }
}
