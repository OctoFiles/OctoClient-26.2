package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SafeWalk extends Module implements Module.Tickable {
   private static SafeWalk instance;
   private final NumberSetting fallDistance = new NumberSetting(
      "minimum-fall-distance", "The minimum number of blocks you are expected to fall before the module activates.", 1.0, 1.0, 255.0, 1.0
   );
   private final BooleanSetting sneak = new BooleanSetting("sneak", "Sneak when approaching edge of block.", false);
   private final BooleanSetting safeSneak = new BooleanSetting("safe-sneak", "Prevent you from falling if sneak doesn't trigger correctly.", true);
   private final BooleanSetting sneakSprint = new BooleanSetting("sneak-on-sprint", "Sneak even when sprinting at the block edge.", true);
   private final NumberSetting edgeDistance = new NumberSetting("edge-distance", "Distance offset before reaching an edge.", 0.3, 0.0, 0.3, 0.01);
   private final BooleanSetting render = new BooleanSetting("render", "Render edge distance helper.", false);
   private final BooleanSetting renderPlayerBox = new BooleanSetting("render-player-box", "Render player box helper.", false);

   public SafeWalk() {
      super("SafeWalk", "Prevents you from walking off blocks.", 'W');
      this.addSetting(this.fallDistance);
      this.addSetting(this.sneak);
      this.addSetting(this.safeSneak);
      this.addSetting(this.sneakSprint);
      this.addSetting(this.edgeDistance);
      this.addSetting(this.render);
      this.addSetting(this.renderPlayerBox);
      instance = this;
   }

   @Override
   public void onTick(Minecraft client) {
      Player player = client.player;
      if (player != null && this.sneak.isEnabled()) {
         if (!this.isSprinting(client) && player.onGround() && this.isCloseToEdge(client, player) && player instanceof LocalPlayer local) {
            Input keys = local.input.keyPresses;
            if (!keys.shift()) {
               local.input.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), true, keys.sprint());
            }
         }
      }
   }

   public static boolean shouldClip(Minecraft client) {
      SafeWalk module = instance;
      if (module != null && module.isEnabled() && client.player != null && client.level != null) {
         Player player = client.player;
         if (!player.onGround()) {
            return false;
         } else if (!module.isSafeDrop(client, player)) {
            return false;
         } else if (module.sneak.isEnabled()) {
            boolean sprinting = module.isSprinting(client);
            if (sprinting) {
               return false;
            } else {
               return module.isCloseToEdge(client, player) ? false : module.safeSneak.isEnabled();
            }
         } else {
            return !player.isShiftKeyDown();
         }
      } else {
         return false;
      }
   }

   private boolean isSprinting(Minecraft client) {
      return !this.sneakSprint.isEnabled() && client.options.keySprint.isDown();
   }

   private boolean isCloseToEdge(Minecraft client, Player player) {
      AABB box = player.getBoundingBox()
         .expandTowards(0.0, (double)(-player.maxUpStep()), 0.0)
         .inflate(-this.edgeDistance.getValue(), 0.0, -this.edgeDistance.getValue());
      return client.level.noCollision(player, box) && player.onGround();
   }

   private boolean isSafeDrop(Minecraft client, Player player) {
      if (this.fallDistance.getValue() <= 1.0) {
         return true;
      } else {
         BlockHitResult hit = client.level
            .clip(
               new ClipContext(player.position(), new Vec3(player.getX(), (double)client.level.getMinY(), player.getZ()), Block.COLLIDER, Fluid.WATER, player)
            );
         if (hit.getType() == Type.MISS) {
            return true;
         } else {
            double drop = player.getY() - (double)hit.getBlockPos().above().getY();
            return drop >= this.fallDistance.getValue();
         }
      }
   }
}
