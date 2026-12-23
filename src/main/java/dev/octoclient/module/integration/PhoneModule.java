package dev.octoclient.module.integration;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.phonemod.phone.Phone;
import net.minecraft.world.item.Items;

public final class PhoneModule extends Module {
   private boolean enabled = true;

   public PhoneModule() {
      super("Phone", "In-game phone (NoxPhone). Turn this off to disable the phone completely.", ModuleCategory.UTILITY, '•');
      this.withIconItem(Items.CLOCK);
   }

   @Override
   public boolean isEnabled() {
      return this.enabled;
   }

   @Override
   public void setEnabled(boolean enabled) {
      if (!enabled) {
         // Put the phone away so it does not stay on screen.
         Phone phone = Phone.get();
         phone.putAway();
         phone.out = 0.0F;
         phone.outPrev = 0.0F;
      }

      this.enabled = enabled;
   }

   @Override
   public void toggle() {
      this.setEnabled(!this.isEnabled());
   }
}
