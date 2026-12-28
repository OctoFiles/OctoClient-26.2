package dev.octoclient.module.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.render.AnimatedCapeTextures;
import dev.octoclient.render.CatalogAnimatedTextures;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;

public final class CosmeticCatalog {
   static final int MAX_SHARED_FIELD = 120;
   private static final String SHORT_CODES = "AB=ARM_BAND,AU=AURA,BK=BACK,BN=BANDANA,BL=BELT,BC=BLC_NAMETAG_ICON,BT=BOOTS,BW=BOW,CP=CAPE,EA=EARS,EY=EYES,HT=HAT,IB=INSIDER_NAMETAG_BORDER,II=INSIDER_NAMETAG_ICON,MK=MASK,MO=MOUTH,NK=NECK,NS=NOSE,PT=PET,PP=PLAYER_PET,PJ=PROJECTILE,SH=SHIELD,SP=SPRAY,SD=SWORD,TL=TAIL,WG=WINGS";
   private static final Map<String, String> CODE_TO_TYPE = new HashMap<>();
   private static final Map<String, String> TYPE_TO_CODE = new HashMap<>();
   private static final String RESOURCE = "/assets/octoclient/cosmetics/catalog.json";
   private static final String MODEL_LAYOUT_RESOURCE = "/assets/octoclient/cosmetics/reference/models.json";
   private static final List<CosmeticCatalog.Entry> ENTRIES;
   private static final Map<String, CosmeticCatalog.Entry> BY_KEY;

   private CosmeticCatalog() {
   }

   private static String variantLabel(CosmeticCatalog.Entry entry) {
      String path = entry.texturePath();
      String file = path.substring(path.lastIndexOf(47) + 1);
      int dot = file.lastIndexOf(46);
      if (dot > 0) {
         file = file.substring(0, dot);
      }

      String label = file.replace('_', ' ').trim();
      String lower = label.toLowerCase(Locale.ROOT);
      if (lower.startsWith("wing ")) {
         label = label.substring(5).trim();
      } else if (lower.startsWith("wings ")) {
         label = label.substring(6).trim();
      }

      return !label.isEmpty() && !label.equalsIgnoreCase("wing") && !label.equalsIgnoreCase("wings") && !label.equalsIgnoreCase(entry.name())
         ? label
         : String.valueOf(entry.id());
   }

   private static List<String> readPaths(JsonObject item, String name) {
      JsonArray array = item.getAsJsonArray(name);
      if (array == null) {
         return List.of();
      } else {
         List<String> paths = new ArrayList<>(array.size());

         for (JsonElement path : array) {
            paths.add(path.getAsString());
         }

         return List.copyOf(paths);
      }
   }

   private static Map<String, CosmeticCatalog.ModelLayout> readModelLayouts() {
      Map<String, CosmeticCatalog.ModelLayout> layouts = new HashMap<>();

      try (InputStream stream = ExternalCosmetics.openIfPresent(MODEL_LAYOUT_RESOURCE)) {
         if (stream == null) {
            throw new IllegalStateException("Missing bundled cosmetic model layouts: /assets/octoclient/cosmetics/reference/models.json");
         }

         try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject types = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("modelData");

            for (Map.Entry<String, JsonElement> typeEntry : types.entrySet()) {
               for (Map.Entry<String, JsonElement> modelEntry : typeEntry.getValue().getAsJsonObject().entrySet()) {
                  JsonObject model = modelEntry.getValue().getAsJsonObject();
                  JsonObject translation = model.has("translation") ? model.getAsJsonObject("translation") : null;
                  float scale = model.has("scale") ? model.get("scale").getAsFloat() : Float.NaN;
                  layouts.put(
                     layoutKey(typeEntry.getKey(), modelEntry.getKey()),
                     new CosmeticCatalog.ModelLayout(
                        scale,
                        translation == null ? 0.0F : translation.get("x").getAsFloat(),
                        translation == null ? 0.0F : translation.get("y").getAsFloat(),
                        translation == null ? 0.0F : translation.get("z").getAsFloat(),
                        model.has("flipUVs") && model.get("flipUVs").getAsBoolean()
                     )
                  );
               }
            }
         }
      } catch (RuntimeException | IOException var15) {
         throw new ExceptionInInitializerError(new IllegalStateException("Could not load cosmetic model layouts", var15));
      }

      return Map.copyOf(layouts);
   }

   private static CosmeticCatalog.Entry applyModelLayout(CosmeticCatalog.Entry entry, CosmeticCatalog.ModelLayout layout) {
      if (layout != null && usesCompatibleSourceLayout(entry.type())) {
         float scale = Float.isFinite(layout.scale()) && layout.scale() != 0.0F ? layout.scale() : entry.scale();
         return new CosmeticCatalog.Entry(
            entry.type(),
            entry.id(),
            entry.name(),
            entry.hasModel(),
            entry.texturePath(),
            entry.modelPaths(),
            entry.animationPaths(),
            scale,
            layout.flipUVs(),
            layout.x(),
            layout.y(),
            layout.z()
         );
      } else {
         return entry;
      }
   }

   private static boolean usesCompatibleSourceLayout(String type) {
      return type.equals("BACK") || type.equals("TAIL");
   }

   private static String modelName(CosmeticCatalog.Entry entry) {
      if (entry.modelPaths().isEmpty()) {
         return "";
      } else {
         String path = entry.modelPaths().getFirst();
         int slash = path.lastIndexOf(47);
         int dot = path.lastIndexOf(46);
         return path.substring(slash + 1, dot < slash ? path.length() : dot);
      }
   }

   private static String layoutKey(String type, String modelName) {
      return type + ":" + modelName;
   }

   public static List<CosmeticCatalog.Entry> entries() {
      return ENTRIES;
   }

   public static CosmeticCatalog.Entry byKey(String type, int id) {
      return BY_KEY.get(type + ":" + id);
   }

   private static final java.util.concurrent.ConcurrentHashMap<String, List<CosmeticCatalog.Entry>> SELECTION_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

   public static List<CosmeticCatalog.Entry> fromSelection(String selection) {
      if (selection != null && !selection.isEmpty()) {
         List<CosmeticCatalog.Entry> cached = SELECTION_CACHE.get(selection);
         if (cached != null) {
            return cached;
         }

         List<CosmeticCatalog.Entry> entries = new ArrayList<>();
         Set<String> selectedTypes = new HashSet<>();
         boolean compact = selection.charAt(0) == '~';

         for (String token : selection.split(",", -1)) {
            CosmeticCatalog.Entry entry = resolveToken(token, compact);
            if (entry != null && selectedTypes.add(entry.type())) {
               entries.add(entry);
            }
         }

         List<CosmeticCatalog.Entry> result = List.copyOf(entries);
         if (SELECTION_CACHE.size() >= 256) {
            SELECTION_CACHE.clear();
         }

         SELECTION_CACHE.put(selection, result);
         return result;
      } else {
         return List.of();
      }
   }

   public static String encodeSelection(Collection<CosmeticCatalog.Entry> entries) {
      Map<String, CosmeticCatalog.Entry> byType = new TreeMap<>();

      for (CosmeticCatalog.Entry entry : entries) {
         if (entry != null) {
            byType.putIfAbsent(entry.type(), entry);
         }
      }

      String plain = byType.values().stream().map(CosmeticCatalog.Entry::key).collect(Collectors.joining(","));
      if (plain.length() <= 120) {
         return plain;
      } else {
         StringBuilder compact = new StringBuilder("~");
         boolean first = true;

         for (CosmeticCatalog.Entry entryx : byType.values()) {
            String code = TYPE_TO_CODE.get(entryx.type());
            if (code != null) {
               if (!first) {
                  compact.append(',');
               }

               first = false;
               compact.append(code).append(entryx.id());
            }
         }

         return compact.toString();
      }
   }

   private static CosmeticCatalog.Entry resolveToken(String token, boolean compact) {
      if (!compact) {
         return BY_KEY.get(token);
      } else {
         String body = token.startsWith("~") ? token.substring(1) : token;
         if (body.length() < 3) {
            return null;
         } else {
            String type = CODE_TO_TYPE.get(body.substring(0, 2));
            if (type == null) {
               return null;
            } else {
               try {
                  return BY_KEY.get(type + ":" + Integer.parseInt(body.substring(2)));
               } catch (NumberFormatException var5) {
                  return null;
               }
            }
         }
      }
   }

   public static boolean isValidSelection(String selection) {
      if (selection == null || selection.length() > 1024) {
         return false;
      } else if (selection.isEmpty()) {
         return true;
      } else {
         Set<String> types = new HashSet<>();
         boolean compact = selection.charAt(0) == '~';

         for (String token : selection.split(",", -1)) {
            CosmeticCatalog.Entry entry = resolveToken(token, compact);
            if (entry == null || !types.add(entry.type())) {
               return false;
            }
         }

         return true;
      }
   }

   private static void readCatalog(InputStream stream, Map<String, CosmeticCatalog.ModelLayout> modelLayouts, List<CosmeticCatalog.Entry> entries, Map<String, CosmeticCatalog.Entry> byKey, boolean strict) throws IOException {
      try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
         JsonArray items = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("items");
         if (items == null) {
            throw new IllegalStateException("Cosmetic catalog has no items array");
         }

         for (JsonElement element : items) {
            JsonObject item = element.getAsJsonObject();
            List<String> modelPaths = readPaths(item, "modelPaths");
            List<String> animationPaths = readPaths(item, "animationPaths");
            String type = item.get("type").getAsString();
            if ("BLC_NAMETAG_ICON".equals(type) || "INSIDER_NAMETAG_ICON".equals(type) || "INSIDER_NAMETAG_BORDER".equals(type)) {
               continue;
            }

            if ("SPRAY".equals(type)) {
               continue;
            }

            CosmeticCatalog.Entry entry = new CosmeticCatalog.Entry(
               type,
               item.get("id").getAsInt(),
               item.get("name").getAsString(),
               item.get("hasModel").getAsBoolean(),
               item.get("texture").getAsString(),
               modelPaths,
               animationPaths,
               item.get("scale").getAsFloat(),
               item.get("flipUVs").getAsBoolean(),
               item.get("translationX").getAsFloat(),
               item.get("translationY").getAsFloat(),
               item.get("translationZ").getAsFloat()
            );
            entry = applyModelLayout(entry, modelLayouts.get(layoutKey(type, modelName(entry))));
            if (byKey.putIfAbsent(entry.key(), entry) != null) {
               if (strict) {
                  throw new IllegalStateException("Duplicate cosmetic catalog key: " + entry.key());
               }
               continue;
            }

            entries.add(entry);
         }
      }
   }

   static {
      for (String pair : "AB=ARM_BAND,AU=AURA,BK=BACK,BN=BANDANA,BL=BELT,BC=BLC_NAMETAG_ICON,BT=BOOTS,BW=BOW,CP=CAPE,EA=EARS,EY=EYES,HT=HAT,IB=INSIDER_NAMETAG_BORDER,II=INSIDER_NAMETAG_ICON,MK=MASK,MO=MOUTH,NK=NECK,NS=NOSE,PT=PET,PP=PLAYER_PET,PJ=PROJECTILE,SH=SHIELD,SP=SPRAY,SD=SWORD,TL=TAIL,WG=WINGS"
         .split(",")) {
         int split = pair.indexOf(61);
         if (split > 0) {
            CODE_TO_TYPE.put(pair.substring(0, split), pair.substring(split + 1));
            TYPE_TO_CODE.put(pair.substring(split + 1), pair.substring(0, split));
         }
      }

      List<CosmeticCatalog.Entry> entries = new ArrayList<>();
      Map<String, CosmeticCatalog.Entry> byKey = new HashMap<>();
      Map<String, CosmeticCatalog.ModelLayout> modelLayouts = readModelLayouts();

      try (InputStream stream = CosmeticCatalog.class.getResourceAsStream(RESOURCE)) {
         if (stream == null) {
            throw new IllegalStateException("Missing bundled cosmetic catalog: " + RESOURCE);
         }

         readCatalog(stream, modelLayouts, entries, byKey, true);
      } catch (IllegalStateException | IOException var17) {
         throw new ExceptionInInitializerError(new IllegalStateException("Could not load bundled cosmetic catalog", var17));
      }

      if (ExternalCosmetics.has(RESOURCE)) {
         try (InputStream external = ExternalCosmetics.open(RESOURCE)) {
            readCatalog(external, modelLayouts, entries, byKey, false);
            System.out.println("[OctoClient] Phone-Cosmetics: Full-Katalog aus dem Handy-Ordner geladen");
         } catch (IllegalStateException | IOException var18) {
            System.err.println("[OctoClient] Phone-Cosmetics: Full-Katalog konnte nicht geladen werden: " + var18);
         }
      }

      Map<String, Integer> nameCounts = new HashMap<>();

      for (CosmeticCatalog.Entry entry : entries) {
         nameCounts.merge(entry.type() + "|" + entry.name(), 1, Integer::sum);
      }

      Map<String, Integer> seen = new HashMap<>();
      List<CosmeticCatalog.Entry> named = new ArrayList<>(entries.size());

      for (CosmeticCatalog.Entry entry : entries) {
         String key = entry.type() + "|" + entry.name();
         CosmeticCatalog.Entry resolved = entry;
         if (nameCounts.getOrDefault(key, 0) > 1 || "WINGS".equals(entry.type())) {
            seen.merge(key, 1, Integer::sum);
            resolved = entry.renamed(entry.name() + " " + variantLabel(entry));
         }

         named.add(resolved);
         byKey.put(resolved.key(), resolved);
      }

      named.sort(Comparator.comparing(CosmeticCatalog.Entry::type).thenComparingInt(CosmeticCatalog.Entry::id));
      ENTRIES = List.copyOf(named);
      BY_KEY = Map.copyOf(byKey);
   }

   public static record Entry(
      String type,
      int id,
      String name,
      boolean hasModel,
      String texturePath,
      List<String> modelPaths,
      List<String> animationPaths,
      float scale,
      boolean flipUVs,
      float translationX,
      float translationY,
      float translationZ
   ) {
      public Entry(
         String type,
         int id,
         String name,
         boolean hasModel,
         String texturePath,
         List<String> modelPaths,
         List<String> animationPaths,
         float scale,
         boolean flipUVs,
         float translationX,
         float translationY,
         float translationZ
      ) {
         modelPaths = List.copyOf(modelPaths);
         animationPaths = List.copyOf(animationPaths);
         this.type = type;
         this.id = id;
         this.name = name;
         this.hasModel = hasModel;
         this.texturePath = texturePath;
         this.modelPaths = modelPaths;
         this.animationPaths = animationPaths;
         this.scale = scale;
         this.flipUVs = flipUVs;
         this.translationX = translationX;
         this.translationY = translationY;
         this.translationZ = translationZ;
      }

      public String key() {
         return this.type + ":" + this.id;
      }

      public CosmeticCatalog.Entry renamed(String newName) {
         return new CosmeticCatalog.Entry(
            this.type,
            this.id,
            newName,
            this.hasModel,
            this.texturePath,
            this.modelPaths,
            this.animationPaths,
            this.scale,
            this.flipUVs,
            this.translationX,
            this.translationY,
            this.translationZ
         );
      }

      public CosmeticKind kind() {
         String var1 = this.type;

         return switch (var1) {
            case "CAPE" -> CosmeticKind.CAPE;
            case "BANDANA" -> CosmeticKind.BANDANA;
            case "SHIELD" -> CosmeticKind.SHIELD;
            case "WINGS" -> CosmeticKind.WINGS;
            case "PET", "PLAYER_PET" -> CosmeticKind.PET;
            case "HAT", "EARS", "NOSE", "MOUTH", "EYES", "NECK", "MASK" -> CosmeticKind.HAT;
            case "BLC_NAMETAG_ICON" -> CosmeticKind.BLC_ICONS;
            case "INSIDER_NAMETAG_ICON", "INSIDER_NAMETAG_BORDER" -> CosmeticKind.NAMETAG;
            case "AURA" -> CosmeticKind.AURA;
            default -> CosmeticKind.ACCESSORY;
         };
      }

      public Identifier texture() {
         Identifier animated = AnimatedCapeTextures.catalogTextureId(this.texturePath);
         if (animated != null) {
            return animated;
         }

         Identifier catalogAnim = CatalogAnimatedTextures.textureId(this.texturePath);
         if (catalogAnim != null) {
            return catalogAnim;
         }

         Identifier external = ExternalCosmetics.textureId(this.texturePath);
         return external != null ? external : Identifier.fromNamespaceAndPath("octoclient", "textures/cosmetics/" + this.texturePath);
      }
   }

   private static record ModelLayout(float scale, float x, float y, float z, boolean flipUVs) {
   }
}
