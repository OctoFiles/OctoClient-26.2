package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.integration.JoruAdapter;
import dev.octoclient.module.setting.ActionSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Custom Herium window for Joru modules: switch, settings and reset in the client look. */
public final class JoruGuiScreen extends Screen {
   private final Screen parent;
   private final Module backing;
   private final HModule module;
   private final HeriumPane pane = new HeriumPane();
   private float open;
   private float alpha;
   private float delta;
   private float toggleAnim;
   private float toggleHover;
   private float closeHover;
   private long lastFrame = System.nanoTime();
   private boolean closing;
   private int wx;
   private int wy;
   private int ww;
   private int wh;
   private float z = 1.0F;
   private int vw;
   private int vh;
   private String tooltip;

   public JoruGuiScreen(Screen parent, Module backing) {
      super(Component.literal(backing.getName()));
      this.parent = parent;
      this.backing = backing;
      this.module = new HModule(backing.getName(), backing.getDescription(), HCategory.UTILITY, backing, false, false);
      this.pane.show(this.module, setting -> !(setting instanceof ActionSetting action && "Open Joru GUI".equals(action.getName())));
   }

   private boolean hasSwitch() {
      return !(this.backing instanceof JoruAdapter adapter) || adapter.hasSwitch();
   }

   private int c(int color) {
      return MenuKit.alpha(color, this.alpha);
   }

   private void drawToggle(GuiGraphics context, int x, int y, float on) {
      int accent = MenuKit.accent();
      Smooth.rect(context, x, y, 26, 14, 7, this.c(MenuKit.lerp(754974719, accent, on)));
      Smooth.rect(context, x + 2 + Math.round(12.0F * on), y + 2, 10, 10, 5, this.c(-1));
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      if (!this.closing) {
         this.pane.commit();
         this.closing = true;
         UiSounds.close();
      }
   }

   public void removed() {
      ConfigManager.save();
   }

   public void extractBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      GuiGraphics context = new GuiGraphics(gfx);
      if (this.minecraft.level == null) {
         context.fill(0, 0, this.width, this.height, 0xFF101014);
      } else {
         MenuKit.virtualBackground(context, this.minecraft, this.width, this.height, this.alpha);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partial) {
      GuiGraphics context = new GuiGraphics(gfx);
      long now = System.nanoTime();
      this.delta = Math.min(0.06F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      this.open = MenuKit.approach(this.open, this.closing ? 0.0F : 1.0F, this.closing ? 11.0F : 8.0F, this.delta);
      if (this.closing && this.open < 0.03F) {
         this.minecraft.gui.setScreen(this.parent);
         return;
      }

      this.alpha = 1.0F - (float)Math.pow(1.0F - this.open, 3.0);
      super.extractRenderState(gfx, mouseX, mouseY, partial);
      this.z = Math.max(0.5F, Math.min(this.width / 388.0F, this.height / 258.0F));
      this.vw = Math.round(this.width / this.z);
      this.vh = Math.round(this.height / this.z);
      this.ww = Math.clamp(Math.round(this.vw * 0.46F), Math.min(380, this.vw - 16), this.vw - 16);
      this.wh = Math.clamp(Math.round(this.vh * 0.74F), Math.min(250, this.vh - 16), this.vh - 16);
      this.wx = (this.vw - this.ww) / 2;
      this.wy = (this.vh - this.wh) / 2;
      int mx = Math.round(mouseX / this.z);
      int my = Math.round(mouseY / this.z);
      context.pose().pushMatrix();
      context.pose().scale(this.z, this.z);
      context.pose().translate(0.0F, (1.0F - this.open) * (this.closing ? -1.0F : 1.0F) * 18.0F);
      float centerY = this.wy + this.wh / 2.0F;
      float scale = 0.92F + 0.08F * this.open;
      context.pose().translate(0.0F, centerY);
      context.pose().scale(scale, scale);
      context.pose().translate(0.0F, -centerY);
      this.tooltip = null;
      int glowR = Math.round(Math.min(220.0F, this.ww * 0.36F));
      MenuKit.shadow(context, this.wx, this.wy, this.ww, this.wh, 8, this.alpha);
      Smooth.rect(context, this.wx, this.wy, this.ww, this.wh, 8, this.c(0xC40B0C11));
      context.enableScissor(this.wx + 1, this.wy + 1, this.wx + this.ww - 1, this.wy + this.wh - 1);
      Smooth.glow(context, this.wx + Math.round(this.ww * 0.5F), this.wy - 26, glowR, this.c(MenuKit.withAlpha(16777215, 26)));
      Smooth.glow(context, this.wx + Math.round(this.ww * 0.5F), this.wy + this.wh + 26, glowR, this.c(MenuKit.withAlpha(16777215, 14)));
      context.disableScissor();
      Smooth.rect(context, this.wx + 1, this.wy + 1, this.ww - 2, 22, 8, this.c(MenuKit.withAlpha(16777215, 10)));
      Smooth.outline(context, this.wx, this.wy, this.ww, this.wh, 8, this.c(0x33FFFFFF));
      String title = MenuKit.fit(Theme.label(this.backing.getName()), this.ww - 110.0F, 10.0F, true);
      CrispText.draw(context, title, "geist-semibold.ttf", this.wx + 18.0F, this.wy + 22.0F, 10.0F, 0.0F, this.c(-723723));
      String description = this.backing.getDescription() == null ? "" : this.backing.getDescription();
      String desc = MenuKit.fit(description, this.ww - 40.0F, 6.4F, false);
      CrispText.draw(context, desc, "geist-medium.ttf", this.wx + 18.0F, this.wy + 36.0F, 6.4F, 0.0F, this.c(-10724252));
      context.fill(this.wx + 1, this.wy + 46, this.wx + this.ww - 1, this.wy + 47, this.c(385875967));
      boolean closeHovered = mx >= this.wx + this.ww - 32 && mx < this.wx + this.ww - 10 && my >= this.wy + 8 && my < this.wy + 30;
      this.closeHover = MenuKit.approach(this.closeHover, closeHovered ? 1.0F : 0.0F, 12.0F, this.delta);
      Icons.draw(context, Icons.Icon.CLOSE, this.wx + this.ww - 26, this.wy + 12, 9, this.c(MenuKit.lerp(-10724252, -723723, this.closeHover)));
      if (closeHovered) {
         this.tooltip = "Close";
      }

      if (this.hasSwitch()) {
         int tx = this.wx + this.ww - 68;
         int ty = this.wy + 15;
         boolean toggleHovered = mx >= tx - 4 && mx < tx + 34 && my >= ty - 4 && my < ty + 18;
         this.toggleHover = MenuKit.approach(this.toggleHover, toggleHovered ? 1.0F : 0.0F, 12.0F, this.delta);
         this.toggleAnim = MenuKit.approach(this.toggleAnim, this.backing.isEnabled() ? 1.0F : 0.0F, 12.0F, this.delta);
         if (toggleHovered) {
            Smooth.glow(context, tx + 15, ty + 7, 24, this.c(MenuKit.withAlpha(16777215, Math.round(20.0F * this.toggleHover))));
            this.tooltip = this.backing.isEnabled() ? "Turn off" : "Turn on";
         }

         this.drawToggle(context, tx, ty, this.toggleAnim);
      }

      int bx = this.wx + 14;
      int by = this.wy + 54;
      int bw = this.ww - 28;
      int bh = this.wh - 54 - 12;
      this.pane.render(context, bx, by, bw, bh, mx, my, this.alpha, this.delta);
      String tip = this.pane.tooltip();
      if (tip == null || tip.isEmpty()) {
         tip = this.tooltip;
      }

      if (tip != null && !tip.isEmpty()) {
         MenuKit.tooltip(context, tip, mx, my, this.vw, this.vh, this.alpha);
      }

      context.pose().popMatrix();
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return true;
      }

      double mx = event.x() / this.z;
      double my = event.y() / this.z;
      int button = event.button();
      if (button == 0 && mx >= this.wx + this.ww - 32 && mx < this.wx + this.ww - 10 && my >= this.wy + 8 && my < this.wy + 30) {
         this.onClose();
         return true;
      }

      if (this.hasSwitch() && button == 0) {
         int tx = this.wx + this.ww - 68;
         int ty = this.wy + 15;
         if (mx >= tx - 4 && mx < tx + 34 && my >= ty - 4 && my < ty + 18) {
            this.backing.toggle();
            ConfigManager.save();
            UiSounds.moduleToggle(this.backing.isEnabled());
            return true;
         }
      }

      this.pane.click(mx, my, button, doubleClick);
      return true;
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.closing) {
         return true;
      }

      return this.pane.drag(event.x() / this.z, event.y() / this.z) || super.mouseDragged(event, dx, dy);
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.closing) {
         return true;
      }

      return this.pane.release() || super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      boolean ctrl = InputConstants.isKeyDown(this.minecraft.getWindow(), 341) || InputConstants.isKeyDown(this.minecraft.getWindow(), 345);
      boolean shift = InputConstants.isKeyDown(this.minecraft.getWindow(), 340);
      if (this.pane.scroll(mouseX / this.z, mouseY / this.z, scrollY, ctrl, shift)) {
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.closing) {
         return true;
      }

      if (this.pane.key(event)) {
         return true;
      }

      int key = event.key();
      if (key == 256 || key == 344) {
         this.onClose();
         return true;
      }

      return super.keyPressed(event);
   }

   public boolean charTyped(CharacterEvent event) {
      if (!this.closing && event.isAllowedChatCharacter()) {
         this.pane.typed(event);
      }

      return true;
   }
}
