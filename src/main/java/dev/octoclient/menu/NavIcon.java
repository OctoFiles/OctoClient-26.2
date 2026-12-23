package dev.octoclient.menu

import kotlin.enums.EnumEntries

enum class NavIcon {
   @JvmStatic
   GRID,
   @JvmStatic
   HOME,
   @JvmStatic
   COMBAT,
   @JvmStatic
   MOVEMENT,
   @JvmStatic
   VISUALS,
   @JvmStatic
   PLAYER,
   @JvmStatic
   WORLD,
   @JvmStatic
   HUD,
   @JvmStatic
   SKIN,
   @JvmStatic
   SECRET,
   @JvmStatic
   FRIENDS,
   @JvmStatic
   SETTINGS,
   @JvmStatic
   CONFIGS,
   @JvmStatic
   CLOSE,
   @JvmStatic
   FPS,
   @JvmStatic
   CLOCK,
   @JvmStatic
   ARMOR,
   @JvmStatic
   CHAT,
   @JvmStatic
   SWORD,
   @JvmStatic
   SHIELD,
   @JvmStatic
   POTION,
   @JvmStatic
   PARTICLE,
   @JvmStatic
   ZOOM,
   @JvmStatic
   MUSIC,
   @JvmStatic
   MAP,
   @JvmStatic
   CHEST,
   @JvmStatic
   KEY,
   @JvmStatic
   CAMERA,
   @JvmStatic
   TARGET;


   @JvmStatic
   fun getEntries(): EnumEntries<NavIcon> {
      return $ENTRIES;
   }
}
