package dev.octoclient.module.utility;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.HudDrawContext;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class Sprint extends HudModule implements Module.Tickable {
   private static Sprint instance;
   private final ModeSetting direction = new ModeSetting("Direction", "Movement directions that enable sprint", "Forward", List.of("Forward", "Any"));
   private final BooleanSetting allowUsingItems = new BooleanSetting("While Using Items", "Keep sprint active while using an item", false);
   private final BooleanSetting notification = new BooleanSetting("HUD Notification", "Show a brief status message when toggled", true);
   private final TextSetting textFormat = new TextSetting("Text Format", "Use {status} for the current sprint state", "Sprint: {status}", 48);
   private final ColorSetting color = new ColorSetting("Color", "Sprint status text color", -1);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Size padding to the rendered text", true);
   private final NumberSetting fixedWidth = new NumberSetting("Width", "Fixed HUD width; zero uses text width", 0.0, 0.0, 400.0, 1.0);
   private final NumberSetting fixedHeight = new NumberSetting("Height", "Fixed HUD height; zero uses text height", 0.0, 0.0, 100.0, 1.0);
   private final BooleanSetting showHud = new BooleanSetting("Show in HUD", "Show sprint state on the HUD", true);
   private final BooleanSetting enableFlyBoost = new BooleanSetting("Enable Fly Boost", "Apply the configured speed while flying", false);
   private final NumberSetting flyBoost = new NumberSetting("Fly Boost Value", "Player flying speed while boosted", 0.1, 0.01, 1.0, 0.01);
   private final BooleanSetting changeBoostByScrolling = new BooleanSetting("Change Boost by Scrolling", "Adjust fly boost with the mouse wheel", false);
   private final NumberSetting flyBoostScrollIncrement = new NumberSetting(
      "Fly Boost Scroll Increment", "Fly speed change per scroll notch", 0.01, 0.001, 0.1, 0.001
   );
   private float originalFlyingSpeed;
   private boolean boostApplied;

   public Sprint() {
      super("ToggleSprint", "Automatically sprint while moving", 'R');
      this.addSetting(this.direction);
      this.addSetting(this.allowUsingItems);
      this.addSetting(this.notification);
      this.addSetting(this.textFormat);
      this.addSetting(this.color);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.fixedWidth);
      this.addSetting(this.fixedHeight);
      this.addSetting(this.showHud);
      this.addSetting(this.enableFlyBoost);
      this.addSetting(this.flyBoost);
      this.addSetting(this.changeBoostByScrolling);
      this.addSetting(this.flyBoostScrollIncrement);
      this.x = 4.0F;
      this.y = 28.0F;
      instance = this;
   }

   @Override
   protected void onEnable() {
      this.showNotification("ToggleSprint enabled");
   }

   @Override
   protected void onDisable() {
      this.restoreFlyingSpeed();
      this.showNotification("ToggleSprint disabled");
   }

   private void showNotification(String text) {
      Minecraft client = Minecraft.getInstance();
      if (this.notification.isEnabled() && client.gui != null && client.player != null) {
         client.player.sendOverlayMessage(Component.literal(text));
      }
   }

   @Override
   public void onTick(Minecraft client) {
      LocalPlayer player = client.player;
      if (player != null) {
         if (player.getAbilities().mayfly && player.getAbilities().flying && this.enableFlyBoost.isEnabled()) {
            if (!this.boostApplied) {
               this.originalFlyingSpeed = player.getAbilities().getFlyingSpeed();
               this.boostApplied = true;
            }

            player.getAbilities().setFlyingSpeed(this.flyBoost.getFloat());
         } else {
            this.restoreFlyingSpeed();
         }

         if (client.gui.screen() == null && (this.allowUsingItems.isEnabled() || !player.isUsingItem())) {
            boolean moving = this.direction.getValue().equals("Any")
               ? client.options.keyUp.isDown() || client.options.keyDown.isDown() || client.options.keyLeft.isDown() || client.options.keyRight.isDown()
               : client.options.keyUp.isDown() && !client.options.keyDown.isDown();
            if (moving) {
               player.setSprinting(true);
            }
         }
      }
   }

   private void restoreFlyingSpeed() {
      Minecraft client = Minecraft.getInstance();
      if (this.boostApplied && client.player != null) {
         client.player.getAbilities().setFlyingSpeed(this.originalFlyingSpeed);
      }

      this.boostApplied = false;
   }

   public static boolean adjustFlyBoostFromScroll(double vertical) {
      Sprint module = instance;
      Minecraft client = Minecraft.getInstance();
      if (module != null
         && module.isEnabled()
         && module.enableFlyBoost.isEnabled()
         && module.changeBoostByScrolling.isEnabled()
         && vertical != 0.0
         && client.player != null
         && client.gui.screen() == null
         && client.player.getAbilities().flying
         && client.player.getAbilities().mayfly) {
         double direction = Math.signum(vertical);
         module.flyBoost.setRaw(module.flyBoost.getValue() + direction * module.flyBoostScrollIncrement.getSnapped());
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (this.showHud.isEnabled() && ctx.player() != null) {
         String status = ctx.player().isSprinting() ? "On" : "Off";
         String text = this.textFormat.getValue().replace("{status}", status);
         int textWidth = ctx.textWidth(text);
         int textHeight = ctx.textHeight();
         int padding = this.dynamicPadding.isEnabled() ? 6 : 0;
         int panelWidth = this.fixedWidth.getInt() == 0 ? textWidth + padding * 2 : Math.max(this.fixedWidth.getInt(), textWidth);
         int panelHeight = this.fixedHeight.getInt() == 0 ? textHeight + padding * 2 : Math.max(this.fixedHeight.getInt(), textHeight);
         this.width = (float)panelWidth;
         this.height = (float)panelHeight;
         this.drawPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight, this.cornerRadiusPx(), 9344964, 0.94F, 0.0F, 70);
         ctx.drawText(text, this.x + (float)(panelWidth - textWidth) / 2.0F, this.y + (float)(panelHeight - textHeight) / 2.0F, this.color.getValue(), false);
      }
   }
}
