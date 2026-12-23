package dev.sxmurxy.mre.providers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class ResourceProvider {
   private static final Gson GSON = new Gson();

   public static Identifier getShaderIdentifier(String name) {
      return Identifier.fromNamespaceAndPath("mre", "core/" + name);
   }

   public static JsonObject toJson(Identifier identifier) {
      return JsonParser.parseString(toString(identifier)).getAsJsonObject();
   }

   public static <T> T fromJsonToInstance(Identifier identifier, Class<T> clazz) {
      return (T)GSON.fromJson(toString(identifier), clazz);
   }

   public static String toString(Identifier identifier) {
      return toString(identifier, "\n");
   }

   public static String toString(Identifier identifier, String delimiter) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.getResourceManager() != null) {
         try {
            String var22;
            try (InputStream inputStream2 = client.getResourceManager().open(identifier)) {
               String string;
               try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream2))) {
                  string = reader.lines().collect(Collectors.joining(delimiter));
               }

               var22 = string;
            }

            return var22;
         } catch (Throwable var18) {
         }
      }

      String path = "/assets/" + identifier.getNamespace() + "/" + identifier.getPath();

      try {
         String var23;
         try (InputStream inputStream = ResourceProvider.class.getResourceAsStream(path)) {
            if (inputStream == null) {
               throw new RuntimeException("Failed to load resource: " + identifier);
            }

            String string;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
               string = reader.lines().collect(Collectors.joining(delimiter));
            }

            var23 = string;
         }

         return var23;
      } catch (Throwable var16) {
         throw new RuntimeException("Failed to load resource: " + identifier);
      }
   }
}
