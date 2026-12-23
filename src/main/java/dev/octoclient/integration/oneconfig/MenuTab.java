package dev.octoclient.integration.oneconfig

import java.util.Locale
import kotlin.enums.EnumEntries
import kotlin.jvm.internal.SourceDebugExtension

@SourceDebugExtension(["SMAP\nMenuTabs.kt\nKotlin\n*S Kotlin\n*F\n+ 1 MenuTabs.kt\ndev/octoclient/integration/oneconfig/MenuTab\n+ 2 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,259:1\n2091#2,3:260\n*S KotlinDebug\n*F\n+ 1 MenuTabs.kt\ndev/octoclient/integration/oneconfig/MenuTab\n*L\n91#1:260,3\n*E\n"])
enum class MenuTab {
   @JvmStatic
   COMBAT(
      "Combat",
      "combat",
      0,
      CollectionsKt.listOf(
         new java.lang.String[]{
            "kill",
            "aim",
            "reach",
            "hit",
            "crit",
            "combo",
            "velocity",
            "clicker",
            "autoclick",
            "shield",
            "sword",
            "totem",
            "armor",
            "armour",
            "damage",
            "attack",
            "pvp",
            "fight",
            "knockback",
            "weapon",
            "triggerbot",
            "aura"
         }
      )
   ),
   @JvmStatic
   MOVEMENT(
      "Movement",
      "move",
      1,
      CollectionsKt.listOf(
         new java.lang.String[]{
            "sprint",
            "speed",
            "fly",
            "jump",
            "step",
            "nofall",
            "no fall",
            "scaffold",
            "timer",
            "elytra",
            "boat",
            "sneak",
            "walk",
            "strafe",
            "parkour",
            "glide",
            "motion",
            "dash",
            "blink",
            "swim",
            "climb",
            "path"
         }
      )
   ),
   @JvmStatic
   VISUALS("Visuals", "eye", 2, CollectionsKt.emptyList()),
   @JvmStatic
   PLAYER(
      "Player",
      "profiles",
      3,
      CollectionsKt.listOf(
         new java.lang.String[]{
            "name",
            "skin",
            "chat",
            "friend",
            "party",
            "coord",
            "session",
            "ping",
            "fps",
            "inventory",
            "profile",
            "status",
            "watermark",
            "nick",
            "tag",
            "self",
            "client",
            "keystroke",
            "cps",
            "tps",
            "scoreboard",
            "tab list",
            "tooltip"
         }
      )
   ),
   @JvmStatic
   WORLD(
      "World",
      "cloud",
      4,
      CollectionsKt.listOf(
         new java.lang.String[]{
            "world",
            "weather",
            "time",
            "chunk",
            "entity",
            "particle",
            "fog",
            "ambient",
            "light",
            "biome",
            "map",
            "waypoint",
            "render distance",
            "cull",
            "ore",
            "chest",
            "spawner",
            "portal",
            "bed",
            "seed",
            "schematics",
            "mapart",
            "sky",
            "sound",
            "music"
         }
      )
   ),
   @JvmStatic
   HUD("HUD", "hud", 5, CollectionsKt.emptyList()),
   @JvmStatic
   SKIN("Skin", "star", 6, CollectionsKt.emptyList());
   private java.lang.String title;
   private java.lang.String icon;
   private int order;
   private java.util.List<java.lang.String> keywords;

   public final val title: String
   public final val icon: String
   public final val order: Int
   private final val keywords: List<String>

   init {
      this.title = title;
      this.icon = icon;
      this.order = order;
      this.keywords = keywords;
   }

   internal fun matches(haystack: String): Boolean {
      var `$this$any$iv`: java.lang.Iterable = this.keywords;
      var var10000: Boolean;
      if (this.keywords is java.util.Collection && this.keywords.isEmpty()) {
         var10000 = false;
      } else {
         var var4: java.util.Iterator = `$this$any$iv`.iterator();

         while (true) {
            if (!var4.hasNext()) {
               var10000 = false;
               break;
            }

            if (StringsKt.contains$default(haystack, var4.next() as java.lang.String, false, 2, null)) {
               var10000 = true;
               break;
            }
         }
      }

      return var10000;
   }

   public fun pageId(): String {
      var var1: java.lang.String = this.name();
      var var10000: Locale = Locale.ROOT;
      var var2: java.lang.String = var1.toLowerCase(var10000);
      return "octoclient:tab_" + var2;
   }

   @JvmStatic
   fun getEntries(): EnumEntries<MenuTab> {
      return $ENTRIES;
   }
}
