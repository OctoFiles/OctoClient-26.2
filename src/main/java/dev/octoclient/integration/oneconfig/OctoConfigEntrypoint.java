package dev.octoclient.integration.oneconfig;

import dev.octoclient.OctoClient;
import org.polyfrost.oneconfig.api.config.v1.ConfigEntrypoint;
import org.polyfrost.oneconfig.api.config.v1.ConfigEntrypoint.Context;

public final class OctoConfigEntrypoint implements ConfigEntrypoint {
   public void registerConfigs(Context context) {
      context.register(new OctoOneConfig());
      OctoKeybindFilter.install();
      OctoConfigTheme.install();
      OctoOneConfigUi.install();
      OctoHudBridge.install();
      OctoChangelog.install();
      OctoCredits.install();
      OctoClient.takeOverOneConfigKeybind();
   }
}
