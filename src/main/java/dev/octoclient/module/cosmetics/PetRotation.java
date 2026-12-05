package dev.octoclient.module.cosmetics;

import dev.octoclient.module.setting.ModeSetting;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How a companion pet's authored axes are turned into player space.
 *
 * <p>The catalogue pets come from several exporters and do not agree on which
 * axis is up or where the face points, so every pet carries its own "Rotation"
 * row instead of a shared guess. The options cover the cases that actually
 * occur: standing on Z (the Doom 3 layout most pets use), standing on Y, turned
 * around, or turned a quarter turn either way.</p>
 *
 * <p>Every rotation maps the pet's up axis onto the player's up and its face
 * onto the player's forward direction, where player space has X to the right,
 * Y pointing down and the face toward -Z.</p>
 */
public final class PetRotation {
    /** Setting name shared by the dashboard row and the renderer. */
    public static final String SETTING = "Rotation";

    public static final String Z_UP = "Standing";
    public static final String Z_UP_LEFT = "Turned 90 left";
    public static final String Z_UP_RIGHT = "Turned 90 right";
    public static final String Z_UP_BACK = "Turned around";
    public static final String Y_UP = "Upright";
    public static final String Y_UP_BACK = "Upright, turned around";
    public static final String Y_UP_LEFT = "Upright, 90 left";
    public static final String Y_UP_RIGHT = "Upright, 90 right";

    public static final List<String> OPTIONS = List.of(Z_UP, Z_UP_LEFT, Z_UP_RIGHT, Z_UP_BACK,
            Y_UP, Y_UP_BACK, Y_UP_LEFT, Y_UP_RIGHT);

    private static final Map<Integer, ModeSetting> CATALOG = new ConcurrentHashMap<>();

    private PetRotation() {
    }

    /** The dashboard row every pet module adds, starting from its asset default. */
    public static ModeSetting create(String defaultValue) {
        return new ModeSetting(SETTING,
                "Turn this pet so it stands upright and looks where you look",
                defaultValue, OPTIONS);
    }

    public static void registerCatalog(int id, ModeSetting setting) {
        CATALOG.put(id, setting);
    }

    /** The rotation of a catalogue pet, by catalogue id. */
    public static String catalog(int id) {
        ModeSetting setting = CATALOG.get(id);
        return setting == null ? Z_UP : setting.getValue();
    }

    /**
     * Starting rotation for a pet asset. Most pets are Doom 3 meshes that stand
     * on Z and look along -Y, which was confirmed in game; the ones the player
     * reported separately get their own start value so the list is usable out of
     * the box.
     */
    public static String defaultFor(String folder) {
        // The renderer already corrects the exporters' differing root joint, so
        // most pets start at the value the bee, the black cat and the bird render
        // correctly with. Only assets whose authoring disagrees need a different
        // start value; each of them was checked in game.
        if (folder == null) {
            return Z_UP;
        }
        return switch (folder) {
            // Its face sits on the up axis, so it has to be tipped onto its feet.
            case "creeper_pet" -> Y_UP_BACK;
            default -> Z_UP;
        };
    }

    /** Maps an authored pet vertex into player space for the given rotation. */
    public static Vector3f apply(String mode, float x, float y, float z) {
        String up;
        String face;
        switch (mode) {
            case Z_UP_LEFT -> {
                up = "+Z";
                face = "-X";
            }
            case Z_UP_RIGHT -> {
                up = "+Z";
                face = "+X";
            }
            case Z_UP_BACK -> {
                up = "+Z";
                face = "+Y";
            }
            case Y_UP -> {
                up = "+Y";
                face = "-Z";
            }
            case Y_UP_BACK -> {
                up = "+Y";
                face = "+Z";
            }
            case Y_UP_LEFT -> {
                up = "+Y";
                face = "-X";
            }
            case Y_UP_RIGHT -> {
                up = "+Y";
                face = "+X";
            }
            default -> {
                up = "+Z";
                face = "-Y";
            }
        }
        Vector3f u = axis(up);
        Vector3f f = axis(face);
        Vector3f right = new Vector3f(u).cross(f);
        Vector3f v = new Vector3f(x, y, z);
        // Player space: right = +X, up = -Y, forward = -Z. The axis triple
        // (right, up, face) is right-handed on both sides, so this stays a
        // rotation and never mirrors the pet.
        return new Vector3f(right.dot(v), -u.dot(v), -f.dot(v));
    }

    private static Vector3f axis(String name) {
        float sign = name.startsWith("-") ? -1f : 1f;
        return switch (name.substring(1)) {
            case "X" -> new Vector3f(sign, 0f, 0f);
            case "Y" -> new Vector3f(0f, sign, 0f);
            default -> new Vector3f(0f, 0f, sign);
        };
    }
}
