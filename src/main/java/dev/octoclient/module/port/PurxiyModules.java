package dev.octoclient.module.port;

import dev.octoclient.integration.oneconfig.MenuTabsKt;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.ModuleSection;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Catalog of every Purxiy module, merged into OctoClient.
 * Purxiy entries take the place of our rows when both clients have a module of the same name,
 * while our own modules that Purxiy does not have stay registered.
 */
public final class PurxiyModules {
   public static final List<String> CATEGORIES = List.of(
      "Combat", "Movement", "Render", "Player", "World", "Utility", "HUD", "Cosmetics", "Perks", "Christmas", "Client"
   );
   public static final List<Entry> ENTRIES = List.of(
      new Entry("aim_assist", "Aim Assist", "Gently pulls your crosshair onto your target", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("auto_clicker", "Auto Clicker", "Clicks for you while you hold attack", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("auto_gapple", "Auto Gapple", "Eat a hotbar or offhand golden apple when health is low", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("auto_potion", "Auto Potion", "Splash missing combat buffs from your hotbar", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("auto_totem", "Auto Totem", "Refill your offhand and keep a spare totem on your hotbar", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("backtrack", "Backtrack", "Shows your targets a moment in the past, so you still hit them as they back off", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("click_pearl", "Click Pearl", "Throw a hotbar pearl with middle click or your action key", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("crystal_assist", "Crystal Assist", "Hold right click for crystals or silent anchors", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("crystal_aura", "Crystal Aura", "Controls aim, crystals and movement; disables other combat automation", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("fake_lag", "Fake Lag", "Delay outgoing gameplay packets while preserving their order", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("hit_flick", "Hit Flick", "Steers where your sprint hits send them", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("hit_select", "Hit Select", "Lets your hits through only when they count", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("hit_splash", "Hit Splash", "Glowing splashes where your hits land", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("ripple", "Ripple", "A wave of light where every hit lands", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("shield_breaker", "Shield Breaker", "Knocks a raised shield out with your axe", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("silent_aura", "Silent Aura", "Aims and hits for you, your view stays yours", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("spear_lance", "Spear Lance", "Flies spear charges at full speed: the faster you come, the harder it hits", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("target_strafe", "Target Strafe", "Close in, circle and land charged hits automatically", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("triggerbot", "Triggerbot", "Hits the moment your crosshair is on your target", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("velocity", "Velocity", "Fast bridging with automatic aim, placement and edge crouching", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("w_tap", "W-Tap", "Resets your sprint after every hit", "COMBAT", ModuleCategory.SECRET, ModuleSection.COMBAT, List.of()),
      new Entry("auto_elytra", "Auto Elytra", "Flies you to coordinates on fireworks", "MOVEMENT", ModuleCategory.SECRET, ModuleSection.MOVEMENT, List.of()),
      new Entry("elytra_recast", "Elytra Recast", "Repeat elytra hops while you hold forward", "MOVEMENT", ModuleCategory.SECRET, ModuleSection.MOVEMENT, List.of()),
      new Entry("grim_bypasses", "Grim Bypasses", "Conditional flight, elytra hopping and experimental mining controls", "MOVEMENT", ModuleCategory.SECRET, ModuleSection.MOVEMENT, List.of()),
      new Entry("inventory_move", "Inventory Move", "Move in your inventory; briefly stop to apply clicks", "MOVEMENT", ModuleCategory.SECRET, ModuleSection.MOVEMENT, List.of()),
      new Entry("water_speed", "Water Speed", "Automatically sprint forward in water", "MOVEMENT", ModuleCategory.SECRET, ModuleSection.MOVEMENT, List.of()),
      new Entry("afterglow", "Afterglow", "The fallen dissolve into drifting light", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("ambience", "Ambience", "Glowing particles drifting through the world around you", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("block_entity_debug", "Block Entity Debug", "What the server sends about block entities, live", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("block_esp", "Block ESP", "The blocks you choose, through walls", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("block_outline", "Block Outline", "A cleaner outline for the block you target", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("bokeh", "Bokeh", "Sharp where you look, creamy light behind", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("chroma", "Chroma", "The world waits in grey, and colour blooms wherever you walk", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("custom_crosshair", "Custom Crosshair", "Your aim, in Purxiy colours. Make it yours.", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("cute_world", "Cute World", "Sparkling eyes, rosy cheeks and a world full of little smiles", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("cyberspace", "Cyberspace", "Step into a digital dimension of light, wires and data", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("freelook", "Freelook", "Look around without turning", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("fullbright", "Fullbright", "See in the dark: plain light, or lamps all around you", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("glass", "Glass", "Players and items made of glass", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("haze", "Haze", "A soft haze of colour over the world around you", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("mist", "Mist", "Soft autumn mist that hangs low in the world", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("name_tags", "Name Tags", "Clean tags for players, pets and the items around you", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("place_animation", "Place Animation", "Blocks grow into place as you build", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("player_esp", "Player ESP", "Every player around you, through walls", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("mounts", "Purxiy Garage", "Real cars and bikes that follow your own movement", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("radiance", "Radiance", "Glowing outlines on hands, items and mobs", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("shockwave", "Shockwave", "Land, and a wave runs through the ground", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("sky", "Sky", "Eight living skies, from cosmic light to snow clouds and fire", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("storage_esp", "Storage ESP", "Chests and every other storage, through walls", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("target_esp", "Target ESP", "A clean animation of light around your target", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("time_changer", "Time", "Set your own time and daylight, only for your view", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of("Time Changer")),
      new Entry("weather", "Weather", "Sculpt the weather: glassy rain, soft snowfall and ember showers", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of("Weather Changer", "No Weather")),
      new Entry("xray", "X-Ray", "See the bones of every player", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("zoom", "Zoom", "A smooth lens, one key away", "RENDER", ModuleCategory.SECRET, ModuleSection.RENDER, List.of()),
      new Entry("auto_tool", "AutoTool", "The best tool from your hotbar while you mine, and your item back after", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("bypass", "Bypass", "Received construction blocks and Peace Debug's sky signal", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("face_use", "Face Use", "Use selected items faster while holding use", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("freecam", "Freecam", "Fly the camera freely, through walls, while your body stays put", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("hand_movement", "Hand Movement", "Place, swing and move your hand your way", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("low_fire", "Low Fire", "Low, soft flames in the Purxiy colours", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("nick_hider", "Nick Hider", "Hide your name in screenshots and streams", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("roles", "Roles", "DonutSMP staff roles before your name. Only you see them", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("stream_pro", "Stream Pro", "Viewers and recordings see plain Minecraft; all of Purxiy shows only on your screen", "PLAYER", ModuleCategory.SECRET, null, List.of()),
      new Entry("chunk_finder", "Chunk Finder", "Finds hidden bases under Y 0 from above", "WORLD", ModuleCategory.SECRET, ModuleSection.WORLD, List.of()),
      new Entry("light_debug", "Light Debug", "Light in the open blocks below you, through walls", "WORLD", ModuleCategory.SECRET, ModuleSection.WORLD, List.of()),
      new Entry("sus_chunk_finder", "Sus Chunk Finder", "Finds where players spent time, from the geodes that grew", "WORLD", ModuleCategory.SECRET, ModuleSection.WORLD, List.of()),
      new Entry("anti_vanish", "Anti Vanish", "Know when staff are watching from spectator", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("auto_tpa", "AutoTPA", "Keeps asking players to teleport until they accept", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("fake_pay", "FakePay", "A /pay only you see, with the server's message and sounds. For clips", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("fake_stats", "FakeStats", "Your sidebar shows the money, shards and kills you type. Only on your screen", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("goliath_atlas", "Goliath Atlas", "Every goliath of Donut SMP on one big map, with the staff and media on each", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("goliath_rtp", "Goliath RTP", "Pick goliaths on the map, and it uses /rtp until you land on one of them", "UTILITY", ModuleCategory.SECRET, null, List.of()),
      new Entry("active_modules", "Active Modules", "Every module you have switched on, as a list", "HUD", ModuleCategory.HUD, null, List.of("Arraylist")),
      new Entry("armor_status", "Armor Status", "Durability of everything you wear", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("clock", "Clock", "Real-world time", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("coordinates", "Coordinates", "Where you are, always in view", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("cps", "CPS", "Clicks per second, left and right", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("direction", "Direction", "A compass strip that glides with your view", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("fps", "FPS", "Frames per second, with a live frame graph", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("freecam_speed", "Freecam Speed", "Freecam's speed while the camera flies", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("goliath_checker", "Goliath Checker", "Whether Donut SMP's staff or media are on the goliath you are on", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("hotbar", "Hotbar", "Your hotbar as rounded glass, with a selection that flows between the slots", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("hud_hider", "HUD Hider", "Choose which Minecraft HUD elements to hide", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("inventory", "Inventory", "Your inventory, chests, furnaces and crafting table as rounded glass, with gliding slots", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("keybinds_hud", "Keybinds HUD", "Your keys on screen, lit while their module is on", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("keystrokes", "Keystrokes", "Your movement keys and clicks, live", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("memory", "Memory", "How much memory the game is using", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("notifications", "Notifications", "A quiet message when a keybind toggles a module", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("ping", "Ping", "Your connection to the server", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("potion_effects", "Potion Effects", "Active effects and their timers", "HUD", ModuleCategory.HUD, null, List.of("Potion Status")),
      new Entry("radar", "Radar", "The players around you, on a dish that turns with you", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("region_map", "Region Map", "Donut SMP's regions, and which one you are in", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("server_info", "Server", "The address of the server you are on", "HUD", ModuleCategory.HUD, null, List.of("Server Info")),
      new Entry("session_time", "Session Time", "How long you have been playing", "HUD", ModuleCategory.HUD, null, List.of("Session")),
      new Entry("speed", "Speed", "How fast you are moving", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("spotify_player", "Spotify Player", "Your music on screen, with lyrics to sing along", "HUD", ModuleCategory.HUD, null, List.of("SpotifyHUD", "Spotify Hud", "Spotify Overlay")),
      new Entry("staff_list", "Staff List", "Which of the server's staff are online", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("target_hud", "Target HUD", "Health and fight stats of whoever you aim at", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("watermark", "Watermark", "The Purxiy logo, small like your other pills", "HUD", ModuleCategory.HUD, null, List.of()),
      new Entry("emotes", "Emotes", "Gestures and props on a wheel", "PERKS", ModuleCategory.UTILITY, null, List.of()),
      new Entry("christmas_hat", "Christmas Hat", "A Santa hat with a floppy tip, antlers or a beanie", "CHRISTMAS", ModuleCategory.UTILITY, null, List.of()),
      new Entry("christmas_radio", "Christmas Radio", "Christmas music from live radio stations", "CHRISTMAS", ModuleCategory.UTILITY, null, List.of()),
      new Entry("snowy_menus", "Snowy Menus", "Snow falls in the menus and settles on them", "CHRISTMAS", ModuleCategory.UTILITY, null, List.of()),
      new Entry("winter_menu", "Winter Menu", "The main menu's world under snow, with a Christmas tree and a snowman", "CHRISTMAS", ModuleCategory.UTILITY, null, List.of()),
      new Entry("creamy_keys", "Creamy Keys", "Your keyboard, with a sound of its own", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("hud", "HUD", "Scale, glass and the HUD editor", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("interface", "Interface", "Your colour, language, scale and the look of the menu", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("keybinds", "Keybinds", "Every key you have bound, in one place", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("main_menu", "Main Menu", "The world behind the menus, the loading screen and the look of Minecraft's menus", "CLIENT", ModuleCategory.SETTINGS, null, List.of("Main Menu Picture")),
      new Entry("motion", "Motion", "Animation speeds for every kind of animation", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("profile", "Profile", "What your profile keeps, and whether purxiy.com shows it", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("self_destruct", "Self-Destruct", "Turn off all modules", "CLIENT", ModuleCategory.SETTINGS, null, List.of()),
      new Entry("sound", "Sound", "Volume and which sounds you hear", "CLIENT", ModuleCategory.SETTINGS, null, List.of())
   );
   private static final Map<String, Module> BACKING = new LinkedHashMap<>();
   private static boolean installed;
   private static boolean tickHookRegistered;

   private PurxiyModules() {
   }

   public static synchronized void install(ModuleManager manager) {
      if (installed) {
         return;
      }

      installed = true;
      if (!tickHookRegistered) {
         tickHookRegistered = true;
         try {
            ClientTickEvents.END_CLIENT_TICK.register(client -> PurxiyModule.tickSave());
         } catch (Throwable ignored) {
         }
      }

      for (Entry entry : ENTRIES) {
         Module existing = find(manager, entry);
         if (existing == null) {
            manager.addExternalIfAbsent(new PurxiyModule(entry));
         } else if (existing instanceof PortedModule) {
            manager.replaceWithExternal(new PurxiyModule(entry), true);
         }
      }

      rebind(manager);
   }

   /** Refresh the entry -> live module map after the module list changed (for example when Meteor adapters replace ours). */
   public static synchronized void rebind() {
      rebind(ModuleManager.get());
   }

   private static synchronized void rebind(ModuleManager manager) {
      if (manager == null) {
         return;
      }

      BACKING.clear();

      for (Entry entry : ENTRIES) {
         Module module = find(manager, entry);
         if (module != null) {
            BACKING.put(entry.id(), module);
         }
      }
   }

   public static Module backing(Entry entry) {
      return BACKING.get(entry.id());
   }

   public static Set<Module> backedModules() {
      Set<Module> set = Collections.newSetFromMap(new IdentityHashMap<>());
      set.addAll(BACKING.values());
      return set;
   }

   private static Module find(ModuleManager manager, Entry entry) {
      List<String> names = new ArrayList<>();
      names.add(entry.name());
      names.addAll(entry.aliases());
      Set<String> wanted = new HashSet<>();

      for (String name : names) {
         wanted.add(normalize(name));
      }

      Module fallback = null;

      for (Module module : manager.getModules()) {
         String key = normalize(module.getName());
         if (!wanted.contains(key)) {
            continue;
         }

         if (module.getCategory() == entry.category()) {
            return module;
         }

         if (fallback == null) {
            fallback = module;
         }
      }

      return fallback;
   }

   public static String normalize(String name) {
      if (name == null) {
         return "";
      }

      String lower = name.toLowerCase(Locale.ROOT);
      StringBuilder out = new StringBuilder(lower.length());

      for (int i = 0; i < lower.length(); i++) {
         char c = lower.charAt(i);
         if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
            out.append(c);
         }
      }

      return out.toString();
   }

   public static String displayCategory(String purxiyCategory) {
      return switch (purxiyCategory) {
         case "COMBAT" -> "Combat";
         case "MOVEMENT" -> "Movement";
         case "RENDER" -> "Render";
         case "PLAYER" -> "Player";
         case "WORLD" -> "World";
         case "UTILITY" -> "Utility";
         case "HUD" -> "HUD";
         case "COSMETICS" -> "Cosmetics";
         case "PERKS" -> "Perks";
         case "CHRISTMAS" -> "Christmas";
         case "CLIENT" -> "Client";
         default -> "Utility";
      };
   }

   /** Category of one of our own modules when it is shown inside the Purxiy menu. */
   public static String categoryOf(Module module) {
      switch (module.getCategory()) {
         case HUD:
            return "HUD";
         case RENDER:
            return "Render";
         case UTILITY:
            return "Utility";
         case COSMETICS:
            return "Cosmetics";
         case SETTINGS:
            return "Client Settings".equals(module.getName()) ? "Client" : "Utility";
         case SECRET:
         default:
            ModuleSection section = module.getSection();
            if (section != null) {
               switch (section.name()) {
                  case "COMBAT":
                  case "CRYSTAL":
                  case "ANCHOR":
                  case "MACE":
                     return "Combat";
                  case "MOVEMENT":
                     return "Movement";
                  case "WORLD":
                  case "DEFENSIVE":
                     return "World";
                  case "RENDER":
                     return "Render";
                  default:
                     return "Utility";
               }
            }

            String tab = MenuTabsKt.tabOf(module).getTitle();

            return switch (tab) {
               case "Combat" -> "Combat";
               case "Movement" -> "Movement";
               case "Visuals" -> "Render";
               case "Player" -> "Player";
               case "World" -> "World";
               case "HUD" -> "HUD";
               case "Skin" -> "Cosmetics";
               default -> "Utility";
            };
      }
   }

   public record Entry(String id, String name, String description, String purxiyCategory, ModuleCategory category, ModuleSection section, List<String> aliases) {
   }
}
