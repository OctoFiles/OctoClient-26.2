package dev.octoclient.menu;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Dev-only placeholder. Older dev hooks still link against this name; the
 * RightShift menu itself is the stock Compose menu and is not replaced.
 */
public final class SaturnModulesScreen extends Screen {
   public SaturnModulesScreen(Screen parent) {
      super(Component.literal("Modules"));
   }
}
