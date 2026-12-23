package dev.octoclient.module.setting;

public class ActionSetting extends Setting<String> {
   private final Runnable action;

   public ActionSetting(String name, String description, String buttonLabel, Runnable action) {
      super(name, description, buttonLabel);
      this.action = action;
   }

   public void activate() {
      this.action.run();
   }
}
