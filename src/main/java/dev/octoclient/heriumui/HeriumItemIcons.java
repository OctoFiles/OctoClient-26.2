package dev.octoclient.heriumui;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws one Minecraft item as the icon of each module in the Herium menu. */
final class HeriumItemIcons {
   private static final Map<String, ItemStack> CACHE = new HashMap<>();

   private static final Item[] POOL = new Item[]{
      Items.DIAMOND_SWORD, Items.BOW, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.COMPASS, Items.CLOCK,
      Items.DIAMOND_PICKAXE, Items.TNT, Items.ELYTRA, Items.SHIELD, Items.TOTEM_OF_UNDYING, Items.EXPERIENCE_BOTTLE,
      Items.ENCHANTED_BOOK, Items.REDSTONE, Items.SPYGLASS, Items.FEATHER, Items.TRIDENT, Items.CROSSBOW,
      Items.ARROW, Items.FIREWORK_ROCKET, Items.HEART_OF_THE_SEA, Items.NETHER_STAR, Items.END_CRYSTAL, Items.OAK_BOAT,
      Items.MINECART, Items.CHEST, Items.WATER_BUCKET, Items.BLAZE_POWDER, Items.SLIME_BALL, Items.MAGMA_CREAM,
      Items.PRISMARINE_CRYSTALS, Items.AMETHYST_SHARD, Items.GLOWSTONE_DUST, Items.GOLDEN_CARROT, Items.IRON_SWORD,
      Items.DIAMOND, Items.EMERALD, Items.BOOK, Items.PAINTING, Items.LANTERN, Items.BEACON, Items.TURTLE_HELMET,
      Items.CHORUS_FRUIT, Items.COBWEB, Items.ECHO_SHARD, Items.WIND_CHARGE, Items.MACE, Items.LEATHER_BOOTS,
      Items.NAME_TAG, Items.SHEARS, Items.FISHING_ROD, Items.MAP, Items.HONEYCOMB, Items.CAKE,
      Items.WITHER_SKELETON_SKULL, Items.SWEET_BERRIES, Items.LEAD, Items.LAVA_BUCKET, Items.SNOWBALL, Items.SUGAR
   };

   private static final Map<HCategory, ItemStack> CATEGORY = new HashMap<>();

   private HeriumItemIcons() {
   }

   static ItemStack stack(HCategory category) {
      HCategory key = category == null ? HCategory.ALL : category;
      return CATEGORY.computeIfAbsent(key, k -> new ItemStack(categoryItem(k)));
   }

   private static Item categoryItem(HCategory category) {
      if (category == HCategory.COMBAT) return Items.DIAMOND_SWORD;
      if (category == HCategory.MOVEMENT) return Items.FEATHER;
      if (category == HCategory.RENDER) return Items.ENDER_EYE;
      if (category == HCategory.PLAYER) return Items.GOLDEN_APPLE;
      if (category == HCategory.WORLD) return Items.GRASS_BLOCK;
      if (category == HCategory.UTILITY) return Items.REDSTONE;
      if (category == HCategory.HUD) return Items.PAINTING;
      if (category == HCategory.COSMETICS) return Items.ELYTRA;
      if (category == HCategory.CLIENT) return Items.COMPARATOR;
      if (category == HCategory.SECRET) return Items.WITHER_SKELETON_SKULL;
      return Items.COMPASS;
   }

   static ItemStack stack(HModule module) {
      String name = module == null || module.name == null ? "" : module.name;
      return CACHE.computeIfAbsent(name, key -> new ItemStack(itemFor(name.toLowerCase(Locale.ROOT))));
   }

   private static Item itemFor(String name) {
      if (name.contains("totem")) return Items.TOTEM_OF_UNDYING;
      if (name.contains("shield") || name.contains("anti") || name.contains("block") || name.contains("avoid")) return Items.SHIELD;
      if (name.contains("sword") || name.contains("kill") || name.contains("attack") || name.contains("trigger")) return Items.DIAMOND_SWORD;
      if (name.contains("mace") || name.contains("smash")) return Items.MACE;
      if (name.contains("spear")) return Items.TRIDENT;
      if (name.contains("bow") || name.contains("aim") || name.contains("projectile")) return Items.BOW;
      if (name.contains("crossbow")) return Items.CROSSBOW;
      if (name.contains("arrow")) return Items.ARROW;
      if (name.contains("crit") || name.contains("hit") || name.contains("crosshair") || name.contains("reach")) return Items.SPYGLASS;
      if (name.contains("esp") || name.contains("tracer") || name.contains("chams") || name.contains("outline") || name.contains("glow") || name.contains("nametag") || name.contains("hole")) return Items.ENDER_EYE;
      if (name.contains("xray") || name.contains("nuker") || name.contains("mine") || name.contains("harvest")) return Items.DIAMOND_PICKAXE;
      if (name.contains("scaffold") || name.contains("tower")) return Items.SCAFFOLDING;
      if (name.contains("speed") || name.contains("sprint") || name.contains("velocity") || name.contains("fly")) return Items.FEATHER;
      if (name.contains("jump") || name.contains("step")) return Items.SLIME_BALL;
      if (name.contains("chest") || name.contains("inv") || name.contains("item") || name.contains("shulker") || name.contains("container")) return Items.CHEST;
      if (name.contains("chat") || name.contains("suffix") || name.contains("prefix") || name.contains("spam")) return Items.NAME_TAG;
      if (name.contains("fullbright") || name.contains("bright") || name.contains("light") || name.contains("radiance")) return Items.LANTERN;
      if (name.contains("hud") || name.contains("watermark") || name.contains("scoreboard") || name.contains("tab") || name.contains("ping")) return Items.PAINTING;
      if (name.contains("fps") || name.contains("perf") || name.contains("optim") || name.contains("boost")) return Items.CLOCK;
      if (name.contains("cape") || name.contains("wing") || name.contains("halo") || name.contains("ears") || name.contains("hat") || name.contains("cosmetic") || name.contains("crown")) return Items.ELYTRA;
      if (name.contains("cloud") || name.contains("sky") || name.contains("weather") || name.contains("time") || name.contains("fog") || name.contains("mist") || name.contains("haze") || name.contains("ambience")) return Items.WATER_BUCKET;
      if (name.contains("cam") || name.contains("freelook") || name.contains("zoom") || name.contains("glass") || name.contains("shockwave")) return Items.SPYGLASS;
      if (name.contains("blur") || name.contains("motion") || name.contains("shake") || name.contains("ring") || name.contains("ripple")) return Items.ENDER_PEARL;
      if (name.contains("chroma") || name.contains("color") || name.contains("shader") || name.contains("cyber")) return Items.AMETHYST_SHARD;
      if (name.contains("trail") || name.contains("particle") || name.contains("effect") || name.contains("star") || name.contains("sparkle")) return Items.NETHER_STAR;
      if (name.contains("sound") || name.contains("volume") || name.contains("audio") || name.contains("music") || name.contains("spotify")) return Items.NOTE_BLOCK;
      if (name.contains("key") || name.contains("bind") || name.contains("macro") || name.contains("click") || name.contains("auto")) return Items.REDSTONE;
      if (name.contains("armor") || name.contains("health") || name.contains("heart") || name.contains("heal")) return Items.GOLDEN_APPLE;
      if (name.contains("map") || name.contains("chunk") || name.contains("region") || name.contains("world") || name.contains("seed")) return Items.FILLED_MAP;
      if (name.contains("friend") || name.contains("player") || name.contains("team") || name.contains("staff")) return Items.TURTLE_HELMET;
      if (name.contains("sneak") || name.contains("anim") || name.contains("pose")) return Items.LEATHER_BOOTS;
      if (name.contains("garage") || name.contains("mount") || name.contains("vehicle") || name.contains("car")) return Items.MINECART;
      if (name.contains("set") || name.contains("config") || name.contains("client")) return Items.COMPARATOR;
      if (name.contains("font") || name.contains("name") || name.contains("tag")) return Items.BOOK;
      if (name.contains("damage")) return Items.IRON_SWORD;
      int hash = 0;
      for (int i = 0; i < name.length(); i++) {
         hash = hash * 31 + name.charAt(i);
      }
      return POOL[Math.floorMod(hash, POOL.length)];
   }

   static void draw(GuiGraphics context, HModule module, int x, int y, int size) {
      drawItem(context, stack(module), x, y, size);
   }

   static void draw(GuiGraphics context, HCategory category, int x, int y, int size) {
      drawItem(context, stack(category), x, y, size);
   }

   static void drawItem(GuiGraphics context, ItemStack stack, int x, int y, int size) {
      if (context == null || stack == null || size <= 0) {
         return;
      }
      float scale = size / 16.0F;
      var pose = context.pose();
      pose.pushMatrix();
      pose.translate((float)x, (float)y);
      pose.scale(scale, scale);
      context.renderItem(stack, 0, 0);
      pose.popMatrix();
   }
}
