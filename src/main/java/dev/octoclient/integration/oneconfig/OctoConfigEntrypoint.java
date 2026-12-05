package dev.octoclient.integration.oneconfig;

import dev.octoclient.OctoClient;
import org.polyfrost.oneconfig.api.config.v1.ConfigEntrypoint;

/**
 * Registers OctoClient's dynamic settings tree with OneConfig's unchanged GUI.
 *
 * <p>This entrypoint is only loaded when OneConfig is installed, matching the contract documented
 * by {@link ConfigEntrypoint}. The menu is the client's only settings window: no "open original"
 * dashboard is registered. The HUD elements are handed to OneConfig here as well, so its Edit HUD
 * screen can arrange them.</p>
 */
public final class OctoConfigEntrypoint implements ConfigEntrypoint {
    @Override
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
