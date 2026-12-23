package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public class CrystalSwitch extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "Which item to keep in the hand.", "Auto", List.of("Auto", "Crystal", "Obsidian"));
   private final NumberSetting range = new NumberSetting("range", "How far to look for bases and crystals.", 5.0, 0.0, 8.0, 0.1);
   private final BooleanSetting targetOnly = new BooleanSetting("target-only", "Only switches when a target is nearby.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between checks.", 2.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public CrystalSwitch() {
      super("CrystalSwitch", "Automatically holds end crystals or obsidian.", 'C');
      this.addSetting(this.mode);
      this.addSetting(this.range);
      this.addSetting(this.targetOnly);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            this.timer = Math.max(1, this.delay.getInt());
            LivingEntity target = CrystalTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, 8.0, "Players", true, true);
            }

            if (target != null || !this.targetOnly.isEnabled()) {
               String var3 = this.mode.getValue();
               switch (var3) {
                  case "Crystal":
                     this.swap.ensure(client, Items.END_CRYSTAL);
                     break;
                  case "Obsidian":
                     this.swap.ensure(client, Items.OBSIDIAN);
                     break;
                  default:
                     BlockPos base = target != null ? CrystalUtil.bestBase(client, target, this.range.getValue(), 0.0, 20.0, 0) : null;
                     if (base != null) {
                        this.swap.ensure(client, Items.END_CRYSTAL);
                     } else {
                        this.swap.ensure(client, Items.OBSIDIAN);
                     }
               }
            }
         }
      }
   }
}
