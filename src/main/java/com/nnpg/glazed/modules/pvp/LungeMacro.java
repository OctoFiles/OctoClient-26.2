package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Locale;
import java.util.Random;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.MinecraftAccessor;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class LungeMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgSwapBack = this.settings.createGroup("Swap Back");
   private final Setting<Keybind> trigger = this.sgGeneral
      .add(new KeybindSetting.Builder().name("trigger").description("Key that fires a lunge.").defaultValue(Keybind.none()).build());
   private final Setting<Boolean> continuous = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("continuous")
            .description("Lunge on its own every time your main item's attack recharges.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Integer> continuousDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("continuous-delay")
            .description("Milliseconds between auto lunges. Stops it swapping back and forth when the spear isn't charged.")
            .defaultValue(Integer.valueOf(450))
            .min(0)
            .max(2000)
            .sliderRange(0, 2000)
            .visible(this.continuous::get)
            .build()
      );
   private final Setting<Boolean> swapBack = this.sgSwapBack
      .add(new BoolSetting.Builder().name("swap-back").description("Go back to whatever you were holding.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> swapBackDelay = this.sgSwapBack
      .add(
         new IntSetting.Builder()
            .name("swap-back-delay")
            .description("Ticks the spear stays in hand before swapping back.")
            .defaultValue(Integer.valueOf(1))
            .min(1)
            .max(10)
            .sliderRange(1, 10)
            .visible(this.swapBack::get)
            .build()
      );
   private final Setting<Boolean> randomize = this.sgSwapBack
      .add(
         new BoolSetting.Builder()
            .name("randomize")
            .description("Add up to one extra tick to the hold, so it isn't the same number every time.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Random random = new Random();
   private boolean swapping;
   private boolean triggerWasDown;
   private int previousSlot = -1;
   private int heldTicks;
   private int holdFor = 1;
   private long lastLunge;

   public LungeMacro() {
      super(GlazedAddon.pvp, "lunge-macro", "Swaps to a lunge spear, lunges, and swaps back.");
   }

   @Override
   public void onActivate() {
      this.swapping = false;
      this.triggerWasDown = false;
      this.previousSlot = -1;
      this.heldTicks = 0;
      this.lastLunge = 0L;
   }

   @Override
   public void onDeactivate() {
      this.swapping = false;
      this.previousSlot = -1;
      this.heldTicks = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player == null) {
         this.swapping = false;
      } else if (this.swapping) {
         this.heldTicks++;
         if (this.heldTicks >= this.holdFor) {
            if (this.swapBack.get() && this.previousSlot != -1) {
               this.equip(this.previousSlot);
            }

            this.swapping = false;
         }
      } else {
         boolean down = this.mc.gui.screen() == null && this.trigger.get().isSet() && this.trigger.get().isPressed();
         boolean pressed = down && !this.triggerWasDown;
         this.triggerWasDown = down;
         boolean auto = this.continuous.get()
            && this.mc.gui.screen() == null
            && System.currentTimeMillis() - this.lastLunge >= (long)this.continuousDelay.get().intValue()
            && this.mc.player.getAttackStrengthScale(0.0F) >= 1.0F;
         if (pressed || auto) {
            this.lunge();
         }
      }
   }

   private void lunge() {
      int spear = this.findSpear();
      if (spear != -1) {
         this.lastLunge = System.currentTimeMillis();
         this.previousSlot = VersionUtil.getSelectedSlot(this.mc.player);
         this.holdFor = this.swapBackDelay.get();
         if (this.randomize.get()) {
            this.holdFor = this.holdFor + this.random.nextInt(2);
         }

         this.equip(spear);
         this.swapping = true;
         this.heldTicks = 0;
         if (this.mc.player.getAttackStrengthScale(0.0F) >= 1.0F) {
            ((MinecraftAccessor)this.mc).meteor$leftClick();
         }
      }
   }

   private int findSpear() {
      for (int i = 0; i < 9; i++) {
         if (this.isLungeSpear(this.mc.player.getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private boolean isLungeSpear(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         boolean spear = stack.is(Items.TRIDENT) || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains("spear");
         if (!spear) {
            return false;
         } else {
            ItemEnchantments enchants = stack.get(DataComponents.ENCHANTMENTS);
            if (enchants == null) {
               return false;
            } else {
               for (Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
                  Holder<Enchantment> enchantment = (Holder<Enchantment>)entry.getKey();
                  String id = enchantment.unwrapKey().map(ResourceKey::identifier).map(Identifier::toString).orElse("").toLowerCase(Locale.ROOT);
                  if (id.contains("lunge")) {
                     return true;
                  }

                  String name = Enchantment.getFullname(enchantment, entry.getIntValue()).getString().toLowerCase(Locale.ROOT);
                  if (name.contains("lunge")) {
                     return true;
                  }
               }

               return false;
            }
         }
      }
   }

   private void equip(int slot) {
      if (this.mc.player != null && slot >= 0 && slot <= 8) {
         VersionUtil.setSelectedSlot(this.mc.player, slot);
      }
   }
}
