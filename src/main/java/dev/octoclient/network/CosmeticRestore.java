package dev.octoclient.network;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.module.render.Nametags;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Puts a loadout fetched from the shared API back onto the local modules.
 *
 * <p>The modules are the single source of truth for what is equipped (the loadout
 * is built from them every tick), so restoring means switching the same modules
 * on and writing the same settings a manual selection would write. Sibling
 * cosmetics disable each other through their own {@code onEnable}, so the stored
 * selection is enabled the way the gallery would enable it.</p>
 */
public final class CosmeticRestore {
    private CosmeticRestore() {
    }

    /** Re-equips the cosmetics a stored loadout lists. Safe to call repeatedly. */
    public static void apply(CosmeticLoadout loadout) {
        if (loadout == null || loadout.isEmpty()) {
            return;
        }
        List<Module> modules = ModuleManager.get().getModules();
        List<Module> targets = new ArrayList<>();

        Bandana bandana = find(modules, Bandana.class,
                module -> module.getName().equals(loadout.bandana()));
        Wings wings = find(modules, Wings.class,
                module -> module.designName().equals(loadout.wings()));
        Cape cape = find(modules, Cape.class,
                module -> module.fileName().equals(loadout.cape()));
        Accessory accessory = find(modules, Accessory.class,
                module -> module.designName().equals(loadout.accessory()));
        Aura aura = find(modules, Aura.class,
                module -> module.designName().equals(loadout.auraShape()));
        // The stored shape may name an aura this build does not bundle any more;
        // fall back to the first design rather than dropping the aura.
        if (aura == null && loadout.aura()) {
            aura = find(modules, Aura.class, module -> true);
        }

        // Hat and hat design exclude each other, so only one of them is restored.
        HatDesign hatDesign = loadout.hatDesign().isEmpty() ? null
                : find(modules, HatDesign.class,
                        module -> module.designName().equals(loadout.hatDesign()));
        Hat hat = hatDesign != null || !loadout.hat() ? null
                : find(modules, Hat.class, module -> true);

        if (!loadout.bandana().isEmpty() && bandana != null) {
            targets.add(bandana);
        }
        if (!loadout.wings().isEmpty() && wings != null) {
            targets.add(wings);
        }
        if (!loadout.cape().isEmpty() && cape != null) {
            targets.add(cape);
        }
        if (hatDesign != null) {
            targets.add(hatDesign);
        } else if (hat != null) {
            targets.add(hat);
        }
        if (loadout.halo()) {
            Halo halo = find(modules, Halo.class, module -> true);
            if (halo != null) {
                halo.color.setValue(loadout.haloColor());
                targets.add(halo);
            }
        }
        if (loadout.aura() && aura != null) {
            aura.color.setValue(loadout.auraColor());
            targets.add(aura);
        }
        if (!loadout.accessory().isEmpty() && accessory != null) {
            targets.add(accessory);
        }
        // The catalogue selection is the launcher-shared form of the same
        // cosmetics; enabling it takes precedence over the classic modules.
        for (CosmeticCatalog.Entry entry : CosmeticCatalog.fromSelection(loadout.catalogSelection())) {
            CatalogCosmetic catalog = find(modules, CatalogCosmetic.class,
                    module -> module.entry().key().equals(entry.key()));
            if (catalog != null) {
                targets.add(catalog);
            }
        }

        // Anything selectable that the stored loadout does not list is cleared,
        // so a stale local cape cannot stay on beside the restored one.
        for (Module module : modules) {
            if (isSelectable(module) && module.isEnabled() && !targets.contains(module)) {
                module.setEnabled(false);
            }
        }
        for (Module target : targets) {
            target.setEnabled(true);
        }

        if (hat != null) {
            hat.color.setValue(loadout.hatColor());
        }
        if (accessory != null && !loadout.minimeSkinUser().isEmpty()) {
            applyMinecraftUser(accessory, loadout.minimeSkinUser());
        }
        if (cape != null) {
            applyCapeSettings(cape, loadout.capeSettings());
        }
        applyNametags(loadout);
        ConfigManager.save();
    }

    /** The modules a loadout can select; unrelated cosmetic toggles stay put. */
    private static boolean isSelectable(Module module) {
        return module instanceof Cape || module instanceof Bandana || module instanceof Wings
                || module instanceof Accessory || module instanceof Hat
                || module instanceof HatDesign || module instanceof Halo
                || module instanceof Aura || module instanceof CatalogCosmetic;
    }

    private static <T extends Module> T find(List<Module> modules, Class<T> type,
                                            Predicate<T> match) {
        for (Module module : modules) {
            if (type.isInstance(module)) {
                T candidate = type.cast(module);
                if (match.test(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void applyMinecraftUser(Accessory accessory, String user) {
        for (var setting : accessory.getSettings()) {
            if (setting instanceof TextSetting text && text.getName().equals("Minecraft User")) {
                text.setValue(user);
                return;
            }
        }
    }

    private static void applyCapeSettings(Cape cape, String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return;
        }
        CapeSettings settings = CapeSettings.decode(encoded);
        cape.style.select(settings.style());
        cape.windMode.select(settings.windMode());
        cape.movement.select(settings.movement());
        cape.gravity.setRaw(settings.gravity());
        cape.heightMultiplier.setRaw(settings.heightMultiplier());
        cape.computeGravityVector.setValue(settings.computeGravityVector());
    }

    private static void applyNametags(CosmeticLoadout loadout) {
        Nametags nametags = ModuleManager.get().byName("Nametags", Nametags.class).orElse(null);
        if (nametags == null) {
            return;
        }
        nametags.setEnabled(loadout.nametagEnabled());
        if (!loadout.nametagEnabled()) {
            return;
        }
        nametags.setting("Health", BooleanSetting.class).setValue(loadout.nametagHealth());
        nametags.setting("Distance", BooleanSetting.class).setValue(loadout.nametagDistance());
        nametags.setting("Name Color", ColorSetting.class).setValue(loadout.nametagColor());
        nametags.setting("Animation", ModeSetting.class).select(loadout.nametagAnimation());
        NumberSetting height = nametags.setting("Animation Height", NumberSetting.class);
        height.setRaw(loadout.nametagAnimationHeight());
    }
}
