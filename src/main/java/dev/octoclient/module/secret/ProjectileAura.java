package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class ProjectileAura extends Module implements Module.Tickable {
   private final ModeSetting item = new ModeSetting("item", "Which projectile to throw.", "Auto", List.of("Auto", "Snowball", "Egg", "Pearl", "XP", "Potion"));
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to throw at.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum throw distance.", 8.0, 2.0, 24.0, 0.5);
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "Leads the target by this many ticks.", 4.0, 0.0, 20.0, 1.0);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between throws.", 4.0, 0.0, 20.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the predicted position.", true);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only throws while you hold the attack key.", false);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to a projectile automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never throws at friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private int idleTicks;

   public ProjectileAura() {
      super("ProjectileAura", "Throws projectiles at nearby targets automatically.", 'P');
      this.addSetting(this.item);
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.predictTicks);
      this.addSetting(this.delay);
      this.addSetting(this.rotate);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
            this.idle(client);
         } else {
            LivingEntity target = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target == null) {
               this.idle(client);
            } else {
               this.idleTicks = 0;
               Vec3 aim = AuraUtil.predictedEye(target, this.predictTicks.getInt());
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, aim);
               }

               if (this.timer > 0) {
                  this.timer--;
               } else {
                  if (!this.matches(client.player.getMainHandItem()) && this.autoSwitch.isEnabled()) {
                     this.swap.ensure(client, this::matches);
                  }

                  if (this.matches(client.player.getMainHandItem())) {
                     client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                     client.player.swing(InteractionHand.MAIN_HAND, false);
                     this.timer = Math.max(1, this.delay.getInt());
                  }
               }
            }
         }
      }
   }

   private boolean matches(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String path = AuraUtil.pathOf(stack);
         String var3 = this.item.getValue();

         return switch (var3) {
            case "Snowball" -> path.equals("snowball");
            case "Egg" -> path.equals("egg");
            case "Pearl" -> path.equals("ender_pearl");
            case "XP" -> path.equals("experience_bottle");
            case "Potion" -> path.equals("splash_potion") || path.equals("lingering_potion");
            default -> path.equals("snowball")
            || path.equals("egg")
            || path.equals("ender_pearl")
            || path.equals("experience_bottle")
            || path.equals("splash_potion")
            || path.equals("lingering_potion");
         };
      } else {
         return false;
      }
   }

   private void idle(Minecraft client) {
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
