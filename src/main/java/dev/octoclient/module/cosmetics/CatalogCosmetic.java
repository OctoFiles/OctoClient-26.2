package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** One searchable, mutually exclusive catalog item in the cosmetics dashboard. */
public final class CatalogCosmetic extends Module implements CosmeticPart {
    private final CosmeticCatalog.Entry entry;
    /** Per-item vertical position, so glasses and hats can be nudged into place. */
    public final NumberSetting heightOffset = CosmeticHeight.create();

    public CatalogCosmetic(CosmeticCatalog.Entry entry) {
        super(entry.type().replace('_', ' ') + ": " + entry.name() + " (#" + entry.id() + ")",
                "Wear this catalog cosmetic and share it with other OctoClient users", 'C');
        this.entry = entry;
        addSetting(heightOffset);
        CosmeticHeight.registerCatalog(entry.id(), heightOffset);
        if (isPet(entry)) {
            petRotation = PetRotation.create(PetRotation.defaultFor(petFolder()));
            addSetting(petRotation);
            PetRotation.registerCatalog(entry.id(), petRotation);
        } else {
            petRotation = null;
        }
    }

    /** Pets only: which way this asset has to be turned to stand and look ahead. */
    private final dev.octoclient.module.setting.ModeSetting petRotation;

    private static boolean isPet(CosmeticCatalog.Entry entry) {
        return entry.type().equals("PET") || entry.type().equals("PLAYER_PET");
    }

    private String petFolder() {
        java.util.List<String> paths = entry.modelPaths();
        if (paths == null || paths.isEmpty() || paths.get(0) == null) {
            return "";
        }
        String path = paths.get(0);
        int end = path.lastIndexOf('/');
        if (end < 0) {
            return "";
        }
        int start = path.lastIndexOf('/', end - 1);
        return path.substring(start + 1, end);
    }

    public CosmeticCatalog.Entry entry() {
        return entry;
    }

    @Override
    public CosmeticKind kind() {
        return entry.kind();
    }

    @Override
    protected void onEnable() {
        disableCatalogType(entry.type(), this);
        for (Module module : ModuleManager.get().getModules()) {
            boolean conflicts = switch (entry.type()) {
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
            if (module instanceof CatalogCosmetic cosmetic && cosmetic != except
                    && cosmetic.entry.type().equals(type) && cosmetic.isEnabled()) {
                cosmetic.setEnabled(false);
            }
        }
    }

    public static Item iconFor(CosmeticCatalog.Entry entry) {
        return switch (entry.type()) {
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
