package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class CatalogCosmetic extends Module implements CosmeticPart {
   private static final Map<Integer, NumberSetting> SIZES = new ConcurrentHashMap<>();
   private final CosmeticCatalog.Entry entry;
   public final NumberSetting heightOffset = CosmeticHeight.create();
   private final NumberSetting size;
   private final ModeSetting petRotation;

   public CatalogCosmetic(CosmeticCatalog.Entry entry) {
      super(
         entry.type().replace('_', ' ') + ": " + entry.name() + " (#" + entry.id() + ")",
         "Wear this catalog cosmetic and share it with other OctoClient users",
         'C'
      );
      this.entry = entry;
      this.addSetting(this.heightOffset);
      CosmeticHeight.registerCatalog(entry.id(), this.heightOffset);
      if (isSizeAdjustable(entry.type())) {
         this.size = new NumberSetting("Size", "Fine-tune the size of this cosmetic", 1.0, 0.5, 1.5, 0.05);
         this.addSetting(this.size);
         SIZES.put(entry.id(), this.size);
      } else {
         this.size = null;
      }
      if (isPet(entry)) {
         this.petRotation = PetRotation.create(PetRotation.defaultFor(this.petFolder()));
         this.addSetting(this.petRotation);
         PetRotation.registerCatalog(entry.id(), this.petRotation);
      } else {
         this.petRotation = null;
      }
   }

   private static boolean isPet(CosmeticCatalog.Entry entry) {
      return entry.type().equals("PET") || entry.type().equals("PLAYER_PET");
   }

   private static boolean isSizeAdjustable(String type) {
      return switch (type) {
         case "HAT", "EYES", "PET", "PLAYER_PET", "TAIL", "BACK", "NECK", "EARS", "NOSE", "MOUTH", "MASK", "BELT", "ARM_BAND" -> true;
         default -> false;
      };
   }

   public static float size(int id) {
      NumberSetting setting = SIZES.get(id);
      return setting == null ? 1.0F : setting.getFloat();
   }

   private String petFolder() {
      List<String> paths = this.entry.modelPaths();
      if (paths != null && !paths.isEmpty() && paths.get(0) != null) {
         String path = paths.get(0);
         int end = path.lastIndexOf(47);
         if (end < 0) {
            return "";
         } else {
            int start = path.lastIndexOf(47, end - 1);
            return path.substring(start + 1, end);
         }
      } else {
         return "";
      }
   }

   public CosmeticCatalog.Entry entry() {
      return this.entry;
   }

   @Override
   public CosmeticKind kind() {
      return this.entry.kind();
   }

   @Override
   protected void onEnable() {
      disableCatalogType(this.entry.type(), this);

      for (Module module : ModuleManager.get().getModules()) {
         String var4 = this.entry.type();

         boolean conflicts = switch (var4) {
            case "CAPE" -> module instanceof Cape;
            case "BANDANA" -> module instanceof Bandana;
            case "WINGS" -> module instanceof Wings;
            case "HAT" -> module instanceof Hat || module instanceof HatDesign;
            case "AURA" -> module instanceof Aura;
            default -> false;
         };
         if (conflicts && module.isEnabled()) {
            module.setEnabled(false);
         }
      }
   }

   public static void disableCatalogType(String type, Module except) {
      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof CatalogCosmetic) {
            CatalogCosmetic cosmetic = (CatalogCosmetic)module;
            if (cosmetic != except && cosmetic.entry.type().equals(type) && cosmetic.isEnabled()) {
               cosmetic.setEnabled(false);
            }
         }
      }
   }

   public static Item iconFor(CosmeticCatalog.Entry entry) {
      String var1 = entry.type();

      return switch (var1) {
         case "CAPE" -> Items.ELYTRA;
         case "BANDANA", "HAT", "EARS", "NOSE", "MOUTH", "EYES", "MASK" -> Items.LEATHER_HELMET;
         case "WINGS" -> Items.PHANTOM_MEMBRANE;
         case "SHIELD" -> Items.SHIELD;
         case "BOW" -> Items.BOW;
         case "SWORD" -> Items.DIAMOND_SWORD;
         case "PET", "PLAYER_PET" -> Items.LEAD;
         case "INSIDER_NAMETAG_ICON", "BLC_NAMETAG_ICON", "INSIDER_NAMETAG_BORDER" -> Items.NAME_TAG;
         case "AURA", "PROJECTILE" -> Items.END_ROD;
         case "SPRAY" -> Items.PAINTING;
         default -> Items.LEATHER_CHESTPLATE;
      };
   }
}
