package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public class NoWeather extends Module implements Module.Tickable {
   private final ModeSetting weather = new ModeSetting(
      "Weather", "Choose the weather rendered by this client", "Clear", List.of("Clear", "Rain", "Thunder", "Snow")
   );

   public NoWeather() {
      super("Weather Changer", "Choose client-side clear, rainy, stormy, or snowy weather", 'W');
      this.addSetting(this.weather);
   }

   @Override
   public void onTick(Minecraft client) {
      ClientLevel level = client.level;
      if (level != null) {
         String selection = this.weather.getValue();
         level.setRainLevel(!selection.equals("Rain") && !selection.equals("Thunder") && !selection.equals("Snow") ? 0.0F : 1.0F);
         level.setThunderLevel(selection.equals("Thunder") ? 1.0F : 0.0F);
      }
   }
}
