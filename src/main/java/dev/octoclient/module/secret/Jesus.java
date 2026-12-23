package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public class Jesus extends Module implements Module.Tickable {
   private static Jesus instance;
   private final BooleanSetting powderSnow = new BooleanSetting("powder-snow", "Walk on powder snow.", true);
   private final BooleanSetting ncpBypass = new BooleanSetting("ncp-bypass", "Whether to apply a bypass for NCP.", false);
   private final BooleanSetting slowDown = new BooleanSetting("slow-down", "Further movement option to try bypassing NCP", false);
   private final ModeSetting waterMode = new ModeSetting("Water Mode", "How to treat the water.", "Solid", List.of("Solid", "Ignore"));
   private final BooleanSetting dipIfBurning = new BooleanSetting("dip-if-burning", "Lets you go into the water when you are burning.", true);
   private final BooleanSetting dipOnSneakWater = new BooleanSetting("dip-on-sneak", "Lets you go into the water when your sneak key is held.", true);
   private final BooleanSetting dipOnFallWater = new BooleanSetting("dip-on-fall", "Lets you go into the water when you fall over a certain height.", true);
   private final NumberSetting dipFallHeightWater = new NumberSetting(
      "dip-fall-height", "The fall height at which you will go into the water.", 4.0, 1.0, 255.0, 1.0
   );
   private final ModeSetting lavaMode = new ModeSetting("Lava Mode", "How to treat the lava.", "Solid", List.of("Solid", "Ignore"));
   private final BooleanSetting dipIfFireResistant = new BooleanSetting(
      "dip-if-resistant", "Lets you go into the lava if you have Fire Resistance effect.", true
   );
   private final BooleanSetting dipOnSneakLava = new BooleanSetting("dip-on-sneak (Lava)", "Lets you go into the lava when your sneak key is held.", true);
   private final BooleanSetting dipOnFallLava = new BooleanSetting("dip-on-fall (Lava)", "Lets you go into the lava when you fall over a certain height.", true);
   private final NumberSetting dipFallHeightLava = new NumberSetting(
      "dip-fall-height (Lava)", "The fall height at which you will go into the lava.", 4.0, 1.0, 255.0, 1.0
   );
   private int ascending;
   private int swimmingTicks;

   public Jesus() {
      super("Jesus", "Walk on water and lava like it is solid.", 'J');
      this.addSetting(this.powderSnow);
      this.addSetting(this.ncpBypass);
      this.addSetting(this.slowDown);
      this.addSetting(this.waterMode);
      this.addSetting(this.dipIfBurning);
      this.addSetting(this.dipOnSneakWater);
      this.addSetting(this.dipOnFallWater);
      this.addSetting(this.dipFallHeightWater);
      this.addSetting(this.lavaMode);
      this.addSetting(this.dipIfFireResistant);
      this.addSetting(this.dipOnSneakLava);
      this.addSetting(this.dipOnFallLava);
      this.addSetting(this.dipFallHeightLava);
      instance = this;
   }

   @Override
   protected void onEnable() {
      this.ascending = 0;
      this.swimmingTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      Player player = client.player;
      if (player != null && client.level != null) {
         if (!player.isVisuallySwimming()) {
            if (!player.isInWater() || this.waterShouldBeSolid(client)) {
               if (!player.isInLava() || this.lavaShouldBeSolid(client)) {
                  Entity moving = (Entity)(player.isPassenger() && player.getVehicle() != null ? player.getVehicle() : player);
                  if (!moving.isInWater() && !moving.isInLava()) {
                     BlockPos below = moving.blockPosition().below();
                     BlockState belowState = client.level.getBlockState(below);
                     boolean waterLogged = belowState.getValueOrElse(BlockStateProperties.WATERLOGGED, Boolean.valueOf(false));
                     if (this.ascending == 0) {
                        Vec3 delta = moving.getDeltaMovement();
                        moving.setDeltaMovement(delta.x, 0.11, delta.z);
                     } else if (this.ascending == 1 && (belowState.getBlock() == Blocks.WATER || belowState.getBlock() == Blocks.LAVA || waterLogged)) {
                        Vec3 delta = moving.getDeltaMovement();
                        moving.setDeltaMovement(delta.x, 0.0, delta.z);
                     }

                     this.ascending++;
                  } else {
                     Vec3 delta = moving.getDeltaMovement();
                     moving.setDeltaMovement(delta.x, 0.11, delta.z);
                     this.ascending = 0;
                  }
               }
            }
         }
      }
   }

   public static boolean canWalkOnFluid(FluidState state, Minecraft client) {
      Jesus module = instance;
      if (module == null || !module.isEnabled() || client.player == null || client.player.isSwimming()) {
         return false;
      } else if (isWater(state)) {
         return module.waterMode.getValue().equals("Solid") && module.waterShouldBeSolid(client);
      } else {
         return !isLava(state) ? false : module.lavaMode.getValue().equals("Solid") && module.lavaShouldBeSolid(client);
      }
   }

   public static boolean canWalkOnPowderSnow(Minecraft client) {
      return instance != null && instance.isEnabled() && instance.powderSnow.isEnabled();
   }

   private static boolean isWater(FluidState state) {
      return state.getType() == Fluids.WATER || state.getType() == Fluids.FLOWING_WATER;
   }

   private static boolean isLava(FluidState state) {
      return state.getType() == Fluids.LAVA || state.getType() == Fluids.FLOWING_LAVA;
   }

   private boolean waterShouldBeSolid(Minecraft client) {
      Player player = client.player;
      if (player.isSpectator() || player.getAbilities().flying) {
         return false;
      } else if (this.dipIfBurning.isEnabled() && player.isOnFire()) {
         return false;
      } else if (this.dipOnSneakWater.isEnabled() && client.options.keyShift.isDown()) {
         return false;
      } else {
         return this.dipOnFallWater.isEnabled() && player.fallDistance > this.dipFallHeightWater.getValue() ? false : this.waterMode.getValue().equals("Solid");
      }
   }

   private boolean lavaShouldBeSolid(Minecraft client) {
      Player player = client.player;
      if (!player.isSpectator() && !player.getAbilities().flying) {
         if (this.isLavaDangerous(player) && this.lavaMode.getValue().equals("Solid")) {
            return true;
         } else if (this.dipOnSneakLava.isEnabled() && client.options.keyShift.isDown()) {
            return false;
         } else {
            return this.dipOnFallLava.isEnabled() && player.fallDistance > this.dipFallHeightLava.getValue() ? false : this.lavaMode.getValue().equals("Solid");
         }
      } else {
         return false;
      }
   }

   private boolean isLavaDangerous(Player player) {
      if (!this.dipIfFireResistant.isEnabled()) {
         return true;
      } else {
         MobEffectInstance effect = player.getEffect(MobEffects.FIRE_RESISTANCE);
         return effect == null || effect.getDuration() <= 300;
      }
   }
}
