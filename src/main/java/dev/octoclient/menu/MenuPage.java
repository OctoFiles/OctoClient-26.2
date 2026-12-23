package dev.octoclient.menu

import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.integration.oneconfig.MenuTab

sealed interface MenuPage {
   @StabilityInferred(parameters = 1)
   data object Configs private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Configs INSTANCE = new MenuPage.Configs();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Configs";
      }

      public override fun hashCode(): Int {
         return 485521509;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Configs;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Cosmetics private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Cosmetics INSTANCE = new MenuPage.Cosmetics();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Cosmetics";
      }

      public override fun hashCode(): Int {
         return -1225623176;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Cosmetics;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Friends private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Friends INSTANCE = new MenuPage.Friends();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Friends";
      }

      public override fun hashCode(): Int {
         return -1065689975;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Friends;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Home private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Home INSTANCE = new MenuPage.Home();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Home";
      }

      public override fun hashCode(): Int {
         return -489724309;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Home;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Mods private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Mods INSTANCE = new MenuPage.Mods();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Mods";
      }

      public override fun hashCode(): Int {
         return -489575619;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Mods;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Secret private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Secret INSTANCE = new MenuPage.Secret();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Secret";
      }

      public override fun hashCode(): Int {
         return 2126744892;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Secret;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Settings private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Settings INSTANCE = new MenuPage.Settings();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Settings";
      }

      public override fun hashCode(): Int {
         return -113932369;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Settings;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data object Studios private constructor() : MenuPage {
      @JvmStatic
      public MenuPage.Studios INSTANCE = new MenuPage.Studios();
      @JvmField
      @JvmStatic
      public int $stable;


      public override fun toString(): String {
         return "Studios";
      }

      public override fun hashCode(): Int {
         return 1950229585;
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else {
            return other is MenuPage.Studios;
         }
      }
   }

   @StabilityInferred(parameters = 1)
   data class Tab(tab: MenuTab) : MenuPage {
      @JvmField
      @JvmStatic
      public int $stable;

      public final val tab: MenuTab

      init {
         this.tab = tab;
      }

      public operator fun component1(): MenuTab {
         return this.tab;
      }

      public fun copy(tab: MenuTab): dev.octoclient.menu.MenuPage.Tab {
         return new MenuPage.Tab(tab);
      }

      public override fun toString(): String {
         return "Tab(tab=" + this.tab + ")";
      }

      public override fun hashCode(): Int {
         return this.tab.hashCode();
      }

      public override operator fun equals(other: Any?): Boolean {
         if (this === other) {
            return true;
         } else if (other !is MenuPage.Tab) {
            return false;
         } else {
            return this.tab === (other as MenuPage.Tab).tab;
         }
      }
   }
}
