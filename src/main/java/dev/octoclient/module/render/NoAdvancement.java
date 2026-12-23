package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.TutorialToast;

public class NoAdvancement extends Module {
   private static NoAdvancement instance;
   private final BooleanSetting advancements = new BooleanSetting("Advancements", "Hide advancement notifications", true);
   private final BooleanSetting recipes = new BooleanSetting("Recipes", "Hide recipe unlock notifications", false);
   private final BooleanSetting system = new BooleanSetting("System", "Hide system notifications", false);
   private final BooleanSetting tutorial = new BooleanSetting("Tutorial", "Hide tutorial prompts", false);
   private final BooleanSetting nowPlaying = new BooleanSetting("Now Playing", "Hide music track notifications", false);

   public NoAdvancement() {
      super("NoAdvancement", "Choose which toast notifications to hide", 'A');
      this.addSetting(this.advancements);
      this.addSetting(this.recipes);
      this.addSetting(this.system);
      this.addSetting(this.tutorial);
      this.addSetting(this.nowPlaying);
      instance = this;
   }

   public static boolean shouldHide(Toast toast) {
      NoAdvancement module = instance;
      return module != null && module.isEnabled()
         ? toast instanceof AdvancementToast && module.advancements.isEnabled()
            || toast instanceof RecipeToast && module.recipes.isEnabled()
            || toast instanceof SystemToast && module.system.isEnabled()
            || toast instanceof TutorialToast && module.tutorial.isEnabled()
            || toast instanceof NowPlayingToast && module.nowPlaying.isEnabled()
         : false;
   }
}
