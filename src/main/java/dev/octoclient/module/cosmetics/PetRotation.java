package dev.octoclient.module.cosmetics;

import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.joml.Vector3f;

public final class PetRotation {
   public static final String SETTING = "Rotation";
   public static final String Z_UP = "Standing";
   public static final String Z_UP_LEFT = "Turned 90 left";
   public static final String Z_UP_RIGHT = "Turned 90 right";
   public static final String Z_UP_BACK = "Turned around";
   public static final String Y_UP = "Upright";
   public static final String Y_UP_BACK = "Upright, turned around";
   public static final String Y_UP_LEFT = "Upright, 90 left";
   public static final String Y_UP_RIGHT = "Upright, 90 right";
   public static final List<String> OPTIONS = List.of(
      "Standing", "Turned 90 left", "Turned 90 right", "Turned around", "Upright", "Upright, turned around", "Upright, 90 left", "Upright, 90 right"
   );
   private static final Map<Integer, ModeSetting> CATALOG = new ConcurrentHashMap<>();

   private PetRotation() {
   }

   public static ModeSetting create(String defaultValue) {
      return new ModeSetting("Rotation", "Turn this pet so it stands upright and looks where you look", defaultValue, OPTIONS);
   }

   public static void registerCatalog(int id, ModeSetting setting) {
      CATALOG.put(id, setting);
   }

   public static String catalog(int id) {
      ModeSetting setting = CATALOG.get(id);
      return setting == null ? "Standing" : setting.getValue();
   }

   public static String defaultFor(String folder) {
      if (folder == null) {
         return "Standing";
      } else {
         byte var2 = -1;
         switch (folder.hashCode()) {
            case -1350386994:
               if (folder.equals("creeper_pet")) {
                  var2 = 0;
               }
            default:
               return switch (var2) {
                  case 0 -> "Upright, turned around";
                  default -> "Standing";
               };
         }
      }
   }

   public static Vector3f apply(String mode, float x, float y, float z) {
      String up;
      String face;
      switch (mode) {
         case "Turned 90 left":
            up = "+Z";
            face = "-X";
            break;
         case "Turned 90 right":
            up = "+Z";
            face = "+X";
            break;
         case "Turned around":
            up = "+Z";
            face = "+Y";
            break;
         case "Upright":
            up = "+Y";
            face = "-Z";
            break;
         case "Upright, turned around":
            up = "+Y";
            face = "+Z";
            break;
         case "Upright, 90 left":
            up = "+Y";
            face = "-X";
            break;
         case "Upright, 90 right":
            up = "+Y";
            face = "+X";
            break;
         default:
            up = "+Z";
            face = "-Y";
      }

      Vector3f u = axis(up);
      Vector3f f = axis(face);
      Vector3f right = new Vector3f(u).cross(f);
      Vector3f v = new Vector3f(x, y, z);
      return new Vector3f(right.dot(v), -u.dot(v), -f.dot(v));
   }

   private static Vector3f axis(String name) {
      float sign = name.startsWith("-") ? -1.0F : 1.0F;
      String var2 = name.substring(1);

      return switch (var2) {
         case "X" -> new Vector3f(sign, 0.0F, 0.0F);
         case "Y" -> new Vector3f(0.0F, sign, 0.0F);
         default -> new Vector3f(0.0F, 0.0F, sign);
      };
   }
}
