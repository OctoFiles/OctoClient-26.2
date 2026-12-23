package com.nnpg.glazed.modules.pvp;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import com.nnpg.glazed.utils.glazed.BlockUtil;
import com.nnpg.glazed.utils.glazed.KeyUtils;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import meteordevelopment.meteorclient.events.entity.player.DoItemUseEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixininterface.IMinecraft;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class AnchorMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgDelays = this.settings.createGroup("Delays");
   private final SettingGroup sgChances = this.settings.createGroup("Chances");
   private final Setting<Boolean> oneGlowstone = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("one-glowstone")
            .description("Blow it at one charge instead of waiting for a full four.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> whileUse = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("while-use")
            .description("Keep going even while you're eating, blocking or holding a good tool in offhand.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> lootProtect = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("loot-protect")
            .description("Stop when there's a body or decent loot on the floor near you.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Integer> explodeSlot = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("explode-slot")
            .description("Hotbar slot to hold when detonating.")
            .defaultValue(Integer.valueOf(9))
            .min(1)
            .max(9)
            .sliderRange(1, 9)
            .build()
      );
   private final Setting<Boolean> onlyOwn = this.sgGeneral
      .add(new BoolSetting.Builder().name("only-own").description("Only touch anchors you placed yourself.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> onlyCharge = this.sgGeneral
      .add(new BoolSetting.Builder().name("only-charge").description("Charge but never detonate.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> switchBack = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("switch-back")
            .description("Grab another anchor after blowing one, so you're ready to place the next.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Integer> switchDelay = this.sgDelays
      .add(
         new IntSetting.Builder()
            .name("switch-delay")
            .description("Ticks to wait before changing slot.")
            .defaultValue(Integer.valueOf(1))
            .min(0)
            .max(20)
            .sliderRange(0, 20)
            .build()
      );
   private final Setting<Integer> glowstoneDelay = this.sgDelays
      .add(
         new IntSetting.Builder()
            .name("glowstone-delay")
            .description("Ticks to wait before charging.")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .max(20)
            .sliderRange(0, 20)
            .build()
      );
   private final Setting<Integer> explodeDelay = this.sgDelays
      .add(
         new IntSetting.Builder()
            .name("explode-delay")
            .description("Ticks to wait before detonating.")
            .defaultValue(Integer.valueOf(1))
            .min(0)
            .max(20)
            .sliderRange(0, 20)
            .build()
      );
   private final Setting<Integer> placeChance = this.sgChances
      .add(
         new IntSetting.Builder()
            .name("place-chance")
            .description("Percent chance to act on an uncharged anchor at all.")
            .defaultValue(Integer.valueOf(100))
            .min(0)
            .max(100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> switchChance = this.sgChances
      .add(
         new IntSetting.Builder()
            .name("switch-chance")
            .description("Percent chance to actually change slot once the delay is up.")
            .defaultValue(Integer.valueOf(100))
            .min(0)
            .max(100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> glowstoneChance = this.sgChances
      .add(
         new IntSetting.Builder()
            .name("glowstone-chance")
            .description("Percent chance to actually charge once the delay is up.")
            .defaultValue(Integer.valueOf(100))
            .min(0)
            .max(100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> explodeChance = this.sgChances
      .add(
         new IntSetting.Builder()
            .name("explode-chance")
            .description("Percent chance to actually detonate once the delay is up.")
            .defaultValue(Integer.valueOf(100))
            .min(0)
            .max(100)
            .sliderRange(0, 100)
            .build()
      );
   private final Set<BlockPos> ownedAnchors = new HashSet<>();
   private final Random random = new Random();
   private int switchClock;
   private int glowstoneClock;
   private int explodeClock;

   public AnchorMacro() {
      super(GlazedAddon.pvp, "anchor-macro", "Charges and blows up respawn anchors while you hold use.");
   }

   @Override
   public void onActivate() {
      this.resetClocks();
   }

   @Override
   public void onDeactivate() {
      this.resetClocks();
      this.ownedAnchors.clear();
   }

   private void resetClocks() {
      this.switchClock = 0;
      this.glowstoneClock = 0;
      this.explodeClock = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.gui.screen() == null) {
         if (!this.isUseHeld()) {
            this.resetClocks();
         } else if (this.whileUse.get() || !this.mc.player.isUsingItem() && !this.isGoodTool(this.mc.player.getOffhandItem())) {
            if (!this.lootProtect.get() || !this.bodyNearby() && !this.valuablesNearby()) {
               if (this.mc.hitResult instanceof BlockHitResult hit) {
                  BlockPos pos = hit.getBlockPos();
                  if (BlockUtil.isBlockAtPosition(pos, Blocks.RESPAWN_ANCHOR)) {
                     if (!this.onlyOwn.get() || this.ownedAnchors.contains(pos)) {
                        this.mc.options.keyUse.setDown(false);
                        int wanted = this.oneGlowstone.get() ? 1 : 4;
                        if (this.charges(pos) < wanted) {
                           this.charge();
                        } else {
                           this.detonate(pos);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void charge() {
      if (this.roll() <= this.placeChance.get()) {
         if (!this.mc.player.getMainHandItem().is(Items.GLOWSTONE)) {
            if (this.switchClock < this.switchDelay.get()) {
               this.switchClock++;
            } else {
               if (this.roll() <= this.switchChance.get()) {
                  this.switchClock = 0;
                  this.swapTo(Items.GLOWSTONE);
               }
            }
         } else if (this.glowstoneClock < this.glowstoneDelay.get()) {
            this.glowstoneClock++;
         } else {
            if (this.roll() <= this.glowstoneChance.get()) {
               this.glowstoneClock = 0;
               this.rightClick();
            }
         }
      }
   }

   private void detonate(BlockPos pos) {
      int slot = this.explodeSlot.get() - 1;
      if (VersionUtil.getSelectedSlot(this.mc.player) != slot) {
         if (this.switchClock < this.switchDelay.get()) {
            this.switchClock++;
         } else {
            if (this.roll() <= this.switchChance.get()) {
               this.switchClock = 0;
               VersionUtil.setSelectedSlot(this.mc.player, slot);
            }
         }
      } else if (this.explodeClock < this.explodeDelay.get()) {
         this.explodeClock++;
      } else if (this.roll() <= this.explodeChance.get()) {
         this.explodeClock = 0;
         if (!this.onlyCharge.get()) {
            this.rightClick();
            this.ownedAnchors.remove(pos);
            if (this.switchBack.get()) {
               this.swapTo(Items.RESPAWN_ANCHOR);
            }
         }
      }
   }

   @EventHandler
   private void onItemUse(DoItemUseEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.mc.hitResult instanceof BlockHitResult hit && hit.getType() == Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            if (this.mc.player.getMainHandItem().is(Items.RESPAWN_ANCHOR)) {
               Direction side = hit.getDirection();
               this.ownedAnchors.add(this.mc.level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(side));
            }

            return;
         }
      }
   }

   private void rightClick() {
      ((IMinecraft)this.mc).meteor$rightClick();
   }

   private void swapTo(Item item) {
      FindItemResult found = InvUtils.findInHotbar(item);
      if (found.found()) {
         VersionUtil.setSelectedSlot(this.mc.player, found.slot());
      }
   }

   private int roll() {
      return this.random.nextInt(100) + 1;
   }

   private boolean isUseHeld() {
      Key bound = InputConstants.getKey(this.mc.options.keyUse.saveString());
      return bound != null && !bound.equals(InputConstants.UNKNOWN) ? KeyUtils.isKeyPressed(bound.getValue()) : false;
   }

   private int charges(BlockPos pos) {
      if (this.mc.level == null) {
         return 0;
      } else {
         BlockState state = this.mc.level.getBlockState(pos);
         return !state.is(Blocks.RESPAWN_ANCHOR) ? 0 : state.getValue(RespawnAnchorBlock.CHARGE);
      }
   }

   private boolean isGoodTool(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         boolean tool = stack.is(ItemTags.SWORDS)
            || stack.is(ItemTags.PICKAXES)
            || stack.is(ItemTags.AXES)
            || stack.is(ItemTags.SHOVELS)
            || stack.is(ItemTags.HOES);
         if (!tool) {
            return false;
         } else {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return id.contains("diamond") || id.contains("netherite");
         }
      }
   }

   private boolean bodyNearby() {
      if (this.mc.level != null && this.mc.player != null) {
         for (Entity entity : this.mc.level.players()) {
            if (entity != this.mc.player && !(entity.distanceToSqr(this.mc.player) > 36.0) && entity instanceof LivingEntity living && living.isDeadOrDying()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean valuablesNearby() {
      if (this.mc.level != null && this.mc.player != null) {
         AABB area = new AABB(
            this.mc.player.getX() - 10.0,
            this.mc.player.getY() - 5.0,
            this.mc.player.getZ() - 10.0,
            this.mc.player.getX() + 10.0,
            this.mc.player.getY() + 5.0,
            this.mc.player.getZ() + 10.0
         );
         int goodArmor = 0;

         for (Entity entity : this.mc.level.getEntities(null, area)) {
            if (entity instanceof ItemEntity) {
               ItemEntity item = (ItemEntity)entity;
               ItemStack stack = item.getItem();
               if (!stack.isEmpty()) {
                  if (!this.isArmor(stack)) {
                     if (stack.getCount() > 32
                        && (
                           stack.is(Items.END_CRYSTAL)
                              || stack.is(Items.OBSIDIAN)
                              || stack.is(Items.ENCHANTED_GOLDEN_APPLE)
                              || stack.is(Items.EXPERIENCE_BOTTLE)
                        )) {
                        return true;
                     }
                  } else {
                     String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                     if (id.startsWith("netherite_") || id.startsWith("diamond_")) {
                        goodArmor++;
                     }
                  }
               }
            }
         }

         return goodArmor >= 2;
      } else {
         return false;
      }
   }

   private boolean isArmor(ItemStack stack) {
      return stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR);
   }
}
