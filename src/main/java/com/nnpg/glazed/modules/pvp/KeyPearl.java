package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class KeyPearl extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Keybind> activateKey = this.sgGeneral
      .add(new KeybindSetting.Builder().name("activate-key").description("The key to throw the pearl.").defaultValue(Keybind.fromKey(71)).build());
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("delay")
            .description("Delay before throwing pearl (ticks).")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> switchBack = this.sgGeneral
      .add(
         new BoolSetting.Builder().name("switch-back").description("Switch back to previous slot after throwing.").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Integer> switchDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("switch-delay")
            .description("Delay after throwing before switching back (ticks).")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .sliderMax(20)
            .build()
      );
   private int prevSlot = -1;
   private int delayCounter = 0;
   private int switchCounter = 0;
   private boolean throwing = false;
   private boolean keyPressedLastTick = false;

   public KeyPearl() {
      super(GlazedAddon.pvp, "key-pearl", "Switches to an ender pearl and throws it when you press the bind.");
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         boolean keyCurrentlyPressed = this.activateKey.get().isPressed();
         if (keyCurrentlyPressed && !this.keyPressedLastTick) {
            this.throwPearl();
         }

         this.keyPressedLastTick = keyCurrentlyPressed;
         if (this.throwing) {
            if (this.delayCounter < this.delay.get()) {
               this.delayCounter++;
               return;
            }

            if (this.mc.player.getMainHandItem().getItem() == Items.ENDER_PEARL) {
               this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
               this.mc.player.swing(InteractionHand.MAIN_HAND);
            }

            if (this.switchBack.get()) {
               if (this.switchCounter < this.switchDelay.get()) {
                  this.switchCounter++;
                  return;
               }

               if (this.prevSlot != -1) {
                  this.mc.player.getInventory().setSelectedSlot(this.prevSlot);
               }
            }

            this.reset();
         }
      }
   }

   private void throwPearl() {
      if (this.mc.player != null) {
         this.prevSlot = this.mc.player.getInventory().getSelectedSlot();

         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getItem(i).getItem() == Items.ENDER_PEARL) {
               this.mc.player.getInventory().setSelectedSlot(i);
               this.throwing = true;
               this.delayCounter = 0;
               this.switchCounter = 0;
               break;
            }
         }
      }
   }

   private void reset() {
      this.throwing = false;
      this.delayCounter = 0;
      this.switchCounter = 0;
      this.prevSlot = -1;
   }
}
