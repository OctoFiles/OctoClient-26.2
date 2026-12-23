package dev.octoclient.module.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ItemModel extends Module {
   private static ItemModel instance;
   private final NumberSetting scale = new NumberSetting("Scale", "First-person item model size", 0.9, 0.5, 1.5, 0.05);
   private final NumberSetting offsetX = new NumberSetting("Offset X", "Horizontal item position", 0.0, -0.5, 0.5, 0.01);
   private final NumberSetting offsetY = new NumberSetting("Offset Y", "Vertical item position", 0.0, -0.5, 0.5, 0.01);
   private final NumberSetting offsetZ = new NumberSetting("Offset Z", "Depth item position", 0.0, -0.5, 0.5, 0.01);
   private final NumberSetting rotationX = new NumberSetting("Rotation X", "Item rotation around X", 0.0, -180.0, 180.0, 1.0);
   private final NumberSetting rotationY = new NumberSetting("Rotation Y", "Item rotation around Y", 0.0, -180.0, 180.0, 1.0);
   private final NumberSetting rotationZ = new NumberSetting("Rotation Z", "Item rotation around Z", 0.0, -180.0, 180.0, 1.0);
   private final TextSetting savedProfiles = new TextSetting("Item Profiles Data", "Persistent item transform profiles", "{}", 100000);
   private final Map<String, ItemModel.ItemProfile> profiles = new LinkedHashMap<>();

   public ItemModel() {
      super("Item Model", "Customize first-person 3D item models", 'I');
      this.addSetting(this.scale);
      this.addSetting(this.offsetX);
      this.addSetting(this.offsetY);
      this.addSetting(this.offsetZ);
      this.addSetting(this.rotationX);
      this.addSetting(this.rotationY);
      this.addSetting(this.rotationZ);
      this.addSetting(
         new ActionSetting(
            "Create Held Item Profile", "Add individual transform settings for the item in your hand", "Create Profile", this::createHeldItemProfile
         )
      );
      this.addSetting(
         new ActionSetting(
            "Remove Held Item Profile", "Remove individual transform settings for the item in your hand", "Remove Profile", this::removeHeldItemProfile
         )
      );
      instance = this;
   }

   @Override
   public List<Setting<?>> getConfigSettings() {
      List<Setting<?>> settings = new ArrayList<>(super.getConfigSettings());
      settings.add(this.savedProfiles);
      return List.copyOf(settings);
   }

   public static void persistSavedProfiles() {
      if (instance != null) {
         instance.savedProfiles.setValue(instance.serializeProfiles());
      }
   }

   public static void loadSavedProfiles() {
      if (instance != null) {
         instance.profiles.clear();

         try {
            JsonObject stored = JsonParser.parseString(instance.savedProfiles.getValue()).getAsJsonObject();

            for (Entry<String, JsonElement> entry : stored.entrySet()) {
               if (entry.getValue().isJsonObject()) {
                  instance.addProfile(entry.getKey(), entry.getValue().getAsJsonObject());
               }
            }
         } catch (RuntimeException var3) {
            System.err.println("[OctoClient] Could not load item model profiles: " + var3.getMessage());
         }
      }
   }

   public static boolean shouldApply(ItemStack stack, ItemDisplayContext context) {
      return instance != null && instance.isEnabled() && !stack.isEmpty() && firstPerson(context);
   }

   public static void transform(ItemStack stack, PoseStack pose) {
      ItemModel.ItemProfile profile = instance.profiles.get(itemId(stack));
      NumberSetting scale = profile == null ? instance.scale : profile.scale;
      NumberSetting offsetX = profile == null ? instance.offsetX : profile.offsetX;
      NumberSetting offsetY = profile == null ? instance.offsetY : profile.offsetY;
      NumberSetting offsetZ = profile == null ? instance.offsetZ : profile.offsetZ;
      NumberSetting rotationX = profile == null ? instance.rotationX : profile.rotationX;
      NumberSetting rotationY = profile == null ? instance.rotationY : profile.rotationY;
      NumberSetting rotationZ = profile == null ? instance.rotationZ : profile.rotationZ;
      pose.translate(offsetX.getSnapped(), offsetY.getSnapped(), offsetZ.getSnapped());
      pose.mulPose(Axis.XP.rotationDegrees(rotationX.getFloat()));
      pose.mulPose(Axis.YP.rotationDegrees(rotationY.getFloat()));
      pose.mulPose(Axis.ZP.rotationDegrees(rotationZ.getFloat()));
      float size = scale.getFloat();
      pose.scale(size, size, size);
   }

   private void createHeldItemProfile() {
      ItemStack held = heldItem();
      if (held.isEmpty()) {
         System.err.println("[OctoClient] Hold an item before creating its item model profile");
      } else {
         String id = itemId(held);
         if (!this.profiles.containsKey(id)) {
            JsonObject defaults = new JsonObject();
            defaults.addProperty("Scale", this.scale.getValue());
            defaults.addProperty("Offset X", this.offsetX.getValue());
            defaults.addProperty("Offset Y", this.offsetY.getValue());
            defaults.addProperty("Offset Z", this.offsetZ.getValue());
            defaults.addProperty("Rotation X", this.rotationX.getValue());
            defaults.addProperty("Rotation Y", this.rotationY.getValue());
            defaults.addProperty("Rotation Z", this.rotationZ.getValue());
            this.addProfile(id, defaults);
            ConfigManager.save();
         }
      }
   }

   private void removeHeldItemProfile() {
      ItemStack held = heldItem();
      if (held.isEmpty()) {
         System.err.println("[OctoClient] Hold an item before removing its item model profile");
      } else {
         ItemModel.ItemProfile profile = this.profiles.remove(itemId(held));
         if (profile != null) {
            profile.settings().forEach(x$0 -> this.removeSetting(x$0));
            ConfigManager.save();
         }
      }
   }

   private void addProfile(String id, JsonObject values) {
      String prefix = "Item " + id + " - ";
      ItemModel.ItemProfile profile = new ItemModel.ItemProfile(
         numberSetting(values, "Scale", this.scale, prefix + "Scale", "First-person item model size", 0.5, 1.5, 0.05),
         numberSetting(values, "Offset X", this.offsetX, prefix + "Offset X", "Horizontal item position", -0.5, 0.5, 0.01),
         numberSetting(values, "Offset Y", this.offsetY, prefix + "Offset Y", "Vertical item position", -0.5, 0.5, 0.01),
         numberSetting(values, "Offset Z", this.offsetZ, prefix + "Offset Z", "Depth item position", -0.5, 0.5, 0.01),
         numberSetting(values, "Rotation X", this.rotationX, prefix + "Rotation X", "Item rotation around X", -180.0, 180.0, 1.0),
         numberSetting(values, "Rotation Y", this.rotationY, prefix + "Rotation Y", "Item rotation around Y", -180.0, 180.0, 1.0),
         numberSetting(values, "Rotation Z", this.rotationZ, prefix + "Rotation Z", "Item rotation around Z", -180.0, 180.0, 1.0)
      );
      this.profiles.put(id, profile);
      profile.settings().forEach(x$0 -> this.addSetting(x$0));
   }

   private static NumberSetting numberSetting(
      JsonObject values, String valueName, NumberSetting fallback, String name, String description, double min, double max, double step
   ) {
      double value = values.has(valueName) ? values.get(valueName).getAsDouble() : fallback.getValue();
      return new NumberSetting(name, description, value, min, max, step);
   }

   private String serializeProfiles() {
      JsonObject stored = new JsonObject();
      this.profiles.forEach((id, profile) -> {
         JsonObject values = new JsonObject();
         values.addProperty("Scale", profile.scale.getValue());
         values.addProperty("Offset X", profile.offsetX.getValue());
         values.addProperty("Offset Y", profile.offsetY.getValue());
         values.addProperty("Offset Z", profile.offsetZ.getValue());
         values.addProperty("Rotation X", profile.rotationX.getValue());
         values.addProperty("Rotation Y", profile.rotationY.getValue());
         values.addProperty("Rotation Z", profile.rotationZ.getValue());
         stored.add(id, values);
      });
      return stored.toString();
   }

   private static ItemStack heldItem() {
      Minecraft client = Minecraft.getInstance();
      if (client.player == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack mainHand = client.player.getMainHandItem();
         return mainHand.isEmpty() ? client.player.getOffhandItem() : mainHand;
      }
   }

   private static String itemId(ItemStack stack) {
      return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
   }

   static boolean firstPerson(ItemDisplayContext context) {
      return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
   }

   private static record ItemProfile(
      NumberSetting scale,
      NumberSetting offsetX,
      NumberSetting offsetY,
      NumberSetting offsetZ,
      NumberSetting rotationX,
      NumberSetting rotationY,
      NumberSetting rotationZ
   ) {
      private List<NumberSetting> settings() {
         return List.of(this.scale, this.offsetX, this.offsetY, this.offsetZ, this.rotationX, this.rotationY, this.rotationZ);
      }
   }
}
