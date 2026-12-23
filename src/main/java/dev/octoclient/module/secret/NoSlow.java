package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;

public class NoSlow extends Module {
   private static NoSlow instance;
   private final BooleanSetting items = new BooleanSetting("items", "Removes the slowdown from using items.", true);
   private final ModeSetting web = new ModeSetting("web", "Removes the slowdown from cobwebs.", "Vanilla", List.of("Vanilla", "None"));
   private final NumberSetting webTimer = new NumberSetting("web-timer", "The timer to use in cobwebs.", 10.0, 1.0, 20.0, 1.0);
   private final BooleanSetting honeyBlock = new BooleanSetting("honey-block", "Removes the slowdown from honey blocks.", true);
   private final BooleanSetting soulSand = new BooleanSetting("soul-sand", "Removes the slowdown from soul sand.", true);
   private final BooleanSetting slimeBlock = new BooleanSetting("slime-block", "Removes the slowdown from slime blocks.", true);
   private final BooleanSetting berryBush = new BooleanSetting("berry-bush", "Removes the slowdown from sweet berry bushes.", true);
   private final BooleanSetting airStrict = new BooleanSetting("air-strict", "Only applies while on the ground.", false);
   private final BooleanSetting fluidDrag = new BooleanSetting("fluid-drag", "Removes the drag from fluids.", false);
   private final BooleanSetting sneaking = new BooleanSetting("sneaking", "Removes the slowdown from sneaking.", false);
   private final BooleanSetting hunger = new BooleanSetting("hunger", "Removes the slowdown from hunger.", false);
   private final BooleanSetting slowness = new BooleanSetting("slowness", "Removes the slowdown from the slowness effect.", false);

   public NoSlow() {
      super("NoSlow", "Removes the slowdown from using items and blocks.", 'N');
      this.addSetting(this.items);
      this.addSetting(this.web);
      this.addSetting(this.webTimer);
      this.addSetting(this.honeyBlock);
      this.addSetting(this.soulSand);
      this.addSetting(this.slimeBlock);
      this.addSetting(this.berryBush);
      this.addSetting(this.airStrict);
      this.addSetting(this.fluidDrag);
      this.addSetting(this.sneaking);
      this.addSetting(this.hunger);
      this.addSetting(this.slowness);
      instance = this;
   }

   public static boolean shouldRemoveSlowdown(LocalPlayer player) {
      NoSlow module = instance;
      return module != null && module.isEnabled() && module.items.isEnabled() && player != null ? !module.airStrict.isEnabled() || player.onGround() : false;
   }

   public static boolean shouldRemoveBlockSlowdown() {
      NoSlow module = instance;
      return module != null && module.isEnabled() ? module.honeyBlock.isEnabled() || module.soulSand.isEnabled() || module.slimeBlock.isEnabled() : false;
   }

   public static boolean shouldRemoveSneakSlowdown() {
      NoSlow module = instance;
      return module != null && module.isEnabled() && module.sneaking.isEnabled();
   }
}
