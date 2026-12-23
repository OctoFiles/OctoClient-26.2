package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class AutoArmor extends Module implements Module.Tickable {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private final ModeSetting preferredProtection = new ModeSetting(
      "preferred-protection", "The type of protection to prioritize.", "Protection", List.of("Protection", "Blast", "Fire", "Projectile", "Feather")
   );
   private final NumberSetting swapDelay = new NumberSetting("swap-delay", "The delay between swapping items, in ticks.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting blastProtLeggings = new BooleanSetting("blast-prot-leggings", "Prefers blast protection on leggings.", true);
   private final BooleanSetting antiBreak = new BooleanSetting("anti-break", "Swaps out armor that is about to break.", false);
   private final BooleanSetting ignoreElytra = new BooleanSetting("ignore-elytra", "Does not replace an equipped elytra.", true);
   private int ticks;

   public AutoArmor() {
      super("AutoArmor", "Automatically equips the best armor.", 'A');
      this.addSetting(this.preferredProtection);
      this.addSetting(this.swapDelay);
      this.addSetting(this.blastProtLeggings);
      this.addSetting(this.antiBreak);
      this.addSetting(this.ignoreElytra);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.gameMode != null && client.gui.screen() == null) {
         if (this.ticks < this.swapDelay.getInt()) {
            this.ticks++;
         } else {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
               ItemStack equipped = client.player.getItemBySlot(slot);
               if (!this.ignoreElytra.isEnabled() || slot != EquipmentSlot.CHEST || equipped.getItem() != Items.ELYTRA) {
                  double current = this.antiBreak.isEnabled()
                        && !equipped.isEmpty()
                        && equipped.getMaxDamage() > 0
                        && equipped.getMaxDamage() - equipped.getDamageValue() <= 5
                     ? -1.0
                     : this.score(equipped, slot);
                  int bestSlot = -1;
                  double best = current;

                  for (int inv = 0; inv < 36; inv++) {
                     ItemStack stack = client.player.getInventory().getItem(inv);
                     if (!stack.isEmpty() && armorSlotOf(stack) == slot) {
                        double value = this.score(stack, slot);
                        if (value > best) {
                           best = value;
                           bestSlot = inv;
                        }
                     }
                  }

                  if (bestSlot >= 0) {
                     client.gameMode.handleContainerInput(0, AutoTotem.menuSlot(bestSlot), 0, ContainerInput.QUICK_MOVE, client.player);
                     this.ticks = 0;
                     return;
                  }
               }
            }
         }
      }
   }

   private double score(ItemStack stack, EquipmentSlot slot) {
      if (stack.isEmpty()) {
         return 0.0;
      } else {
         double armor = 0.0;
         ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
         if (modifiers != null) {
            armor = modifiers.compute(Attributes.ARMOR, 0.0, slot);
         }

         ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
         double protection = 0.0;
         String value = this.preferredProtection.getValue();

         ResourceKey<Enchantment> preferred = switch (value) {
            case "Blast" -> Enchantments.BLAST_PROTECTION;
            case "Fire" -> Enchantments.FIRE_PROTECTION;
            case "Projectile" -> Enchantments.PROJECTILE_PROTECTION;
            case "Feather" -> Enchantments.FEATHER_FALLING;
            default -> Enchantments.PROTECTION;
         };

         for (Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            ResourceKey<Enchantment> key = (ResourceKey<Enchantment>)((Holder)entry.getKey()).unwrapKey().orElse(null);
            if (key != null) {
               if (key.equals(preferred)) {
                  protection += (double)entry.getIntValue() * 2.0;
               } else if (key.equals(Enchantments.PROTECTION)) {
                  protection += (double)entry.getIntValue();
               }
            }
         }

         double value = armor + protection;
         if (this.blastProtLeggings.isEnabled() && slot == EquipmentSlot.LEGS) {
            for (Entry<Holder<Enchantment>> entryx : enchantments.entrySet()) {
               ResourceKey<Enchantment> key = (ResourceKey<Enchantment>)((Holder)entryx.getKey()).unwrapKey().orElse(null);
               if (key != null && key.equals(Enchantments.BLAST_PROTECTION)) {
                  value += (double)entryx.getIntValue() * 2.0;
               }
            }
         }

         return value;
      }
   }

   private static EquipmentSlot armorSlotOf(ItemStack stack) {
      String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
      if (path.endsWith("_helmet") || path.equals("turtle_helmet")) {
         return EquipmentSlot.HEAD;
      } else if (path.endsWith("_chestplate")) {
         return EquipmentSlot.CHEST;
      } else if (path.endsWith("_leggings")) {
         return EquipmentSlot.LEGS;
      } else {
         return path.endsWith("_boots") ? EquipmentSlot.FEET : null;
      }
   }
}
