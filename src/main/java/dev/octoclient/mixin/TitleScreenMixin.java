package dev.octoclient.mixin;

import dev.octoclient.OctoClient;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.ui.CustomMenuImage;
import dev.octoclient.util.ClientSounds;
import dev.octoclient.util.Draw;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Saturn main menu in the mono style: one logo, one wordmark, four flat
 * buttons and three icon buttons. All stock title widgets are hidden, the
 * layout is painted in one palette and the imported picture is the backdrop.
 */
@Mixin({TitleScreen.class})
public abstract class TitleScreenMixin {
   private static final int BLOCK_W = 290;
   private static final int BUTTON_H = 30;
   private static final int ROW = 36;
   private static final int LOGO = 92;
   private static final Identifier OCTO$LOGO = Identifier.fromNamespaceAndPath("octoclient", "textures/gui/sprites/logo_silver.png");
   private static final Identifier SATURN$ICON_HUD = Identifier.fromNamespaceAndPath("octoclient", "textures/gui/title/icon_hud.png");
   private static final Identifier SATURN$ICON_SETTINGS = Identifier.fromNamespaceAndPath("octoclient", "textures/gui/title/icon_settings.png");
   private static final Identifier SATURN$ICON_CLOAK = Identifier.fromNamespaceAndPath("octoclient", "textures/gui/title/icon_cloak.png");
   private static final Identifier SATURN$FONT = Identifier.fromNamespaceAndPath("octoclient", "inter");
   private static final int SHEET = -15987187;
   private static final int INK = -1051656;
   private static final int INK_DIM = -6775905;
   private static Field octoclient$childrenField;
   private static Field octoclient$onPressField;

   private static boolean octoclient$purxiySkin(Screen screen) {
      try {
         Class<?> skin = Class.forName("dev.purxiy.home.MenuSkin");
         Object active = skin.getMethod("skins", Screen.class).invoke(null, screen);
         return Boolean.TRUE.equals(active);
      } catch (Throwable ignored) {
         return false;
      }
   }

   private static int octoclient$blockLeft(Screen screen) {
      return (screen.width - BLOCK_W) / 2;
   }

   private static int octoclient$blockTop(Screen screen) {
      return screen.height / 2 - 30;
   }

   private static int octoclient$iconTop(Screen screen) {
      return screen.height / 2 + 118;
   }

   private static Component octoclient$text(String value) {
      return Component.literal(value).withStyle(Style.EMPTY.withFont(new Resource(SATURN$FONT)));
   }

   private static List<AbstractWidget> octoclient$allWidgets(Screen screen) {
      try {
         if (octoclient$childrenField == null) {
            Field field = Screen.class.getDeclaredField("children");
            field.setAccessible(true);
            octoclient$childrenField = field;
         }

         if (octoclient$childrenField.get(screen) instanceof List<?> children) {
            List<AbstractWidget> widgets = new ArrayList<>();

            for (Object child : children) {
               if (child instanceof AbstractWidget widget) {
                  widgets.add(widget);
               }
            }

            return widgets;
         } else {
            return List.of();
         }
      } catch (Throwable var7) {
         return List.of();
      }
   }

   private static String octoclient$key(AbstractWidget widget) {
      if (widget instanceof Button button) {
         Component message = button.getMessage();
         return message.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : message.getString();
      } else {
         return "";
      }
   }

   private static Button octoclient$find(List<AbstractWidget> widgets, String key) {
      for (AbstractWidget widget : widgets) {
         if (widget instanceof Button button && key.equals(octoclient$key(button))) {
            return button;
         }
      }

      return null;
   }

   private static OnPress octoclient$action(Button button) {
      try {
         if (octoclient$onPressField == null) {
            Field field = Button.class.getDeclaredField("onPress");
            field.setAccessible(true);
            octoclient$onPressField = field;
         }

         return octoclient$onPressField.get(button) instanceof OnPress press ? press : null;
      } catch (Throwable var3) {
         return null;
      }
   }

   private static Runnable octoclient$press(Button vanilla) {
      OnPress press = octoclient$action(vanilla);
      return press == null ? () -> {
      } : () -> press.onPress(vanilla);
   }

   private static void octoclient$place(Button button, int x, int y, int width, int height) {
      button.setX(x);
      button.setY(y);
      button.setWidth(width);
      button.setHeight(height);
      button.visible = true;
      button.active = true;
   }

   private static void octoclient$add(Screen screen, AbstractWidget widget) {
      try {
         for (Method method : Screen.class.getDeclaredMethods()) {
            if (method.getName().equals("addRenderableWidget") && method.getParameterCount() == 1) {
               method.setAccessible(true);
               method.invoke(screen, widget);
               return;
            }
         }
      } catch (Throwable var6) {
      }
   }

   private static void octoclient$add(Screen screen, List<AbstractWidget> widgets) {
      for (AbstractWidget widget : widgets) {
         widget.setAlpha(0.0F);
         octoclient$add(screen, widget);
      }
   }

   @Inject(
      method = {"init"},
      at = {@At("TAIL")}
   )
   private void octoclient$saturnLayout(CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (!CustomMenuImage.customMainMenu() || octoclient$purxiySkin(self)) {
         return;
      }

      List<AbstractWidget> widgets = octoclient$allWidgets(self);
      Button single = octoclient$find(widgets, "menu.singleplayer");
      Button multi = octoclient$find(widgets, "menu.multiplayer");
      if (single == null) {
         single = octoclient$find(widgets, "menu.playdemo");
      }

      if (multi == null) {
         multi = octoclient$find(widgets, "menu.resetdemo");
      }

      Button options = octoclient$find(widgets, "menu.options");
      Button quit = octoclient$find(widgets, "menu.quit");
      if (single != null && multi != null && options != null && quit != null) {

         for (AbstractWidget widget : widgets) {
            widget.visible = false;
            widget.active = false;
         }

         // Keep the vanilla buttons and only move them onto the picture layout.
         int x = octoclient$blockLeft(self);
         int top = octoclient$blockTop(self);
         octoclient$place(single, x, top, BLOCK_W, BUTTON_H);
         octoclient$place(multi, x, top + ROW, BLOCK_W, BUTTON_H);
         octoclient$place(options, x, top + ROW * 2, 142, BUTTON_H);
         octoclient$place(quit, x + 148, top + ROW * 2, 142, BUTTON_H);
      }
   }

   @ModifyArg(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
      )},
      index = 3
   )
   private int octoclient$hideStockVersion(int y) {
      if (!CustomMenuImage.customMainMenu()) {
         return y;
      }
      try {
         Screen current = Minecraft.getInstance().gui.screen();
         if (current != null && octoclient$purxiySkin(current)) {
            return y;
         }
      } catch (Throwable ignored) {
      }
      return -10000;
   }

   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   private void octoclient$drawSaturn(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (!CustomMenuImage.customMainMenu() || octoclient$purxiySkin(self)) {
         return;
      }

      boolean picture = CustomMenuImage.draw(gfx, CustomMenuImage.MAIN_MENU, self.width, self.height);
      gfx.fill(0, 0, self.width, self.height, picture ? 0x55000000 : ClientSettings.mainMenuBackgroundArgb());
      Font font = Minecraft.getInstance().font;
      int centerX = self.width / 2;
      int centerY = self.height / 2;
      int logoX = centerX - LOGO / 2;
      int logoY = centerY - 186;
      octoclient$texture(gfx, OCTO$LOGO, logoX, logoY, LOGO, LOGO);
      octoclient$wordmark(gfx, font, centerX, centerY - 84, ClientSettings.menuTitleText());
      int x = octoclient$blockLeft(self);
      int top = octoclient$blockTop(self);
      // The background paints over the widgets, so the vanilla buttons are drawn again on top.
      List<AbstractWidget> widgets = octoclient$allWidgets(self);
      String[][] keys = new String[][]{
         {"menu.singleplayer", "menu.playdemo"}, {"menu.multiplayer", "menu.resetdemo"}, {"menu.options"}, {"menu.quit"}
      };

      for (String[] group : keys) {
         Button stock = null;

         for (String key : group) {
            stock = octoclient$find(widgets, key);
            if (stock != null) {
               break;
            }
         }

         if (stock != null) {
            octoclient$button(
               gfx,
               font,
               stock.getX(),
               stock.getY(),
               stock.getWidth(),
               stock.getHeight(),
               stock.getMessage().getString(),
               mouseX,
               mouseY
            );
         }
      }

   }

   private static void octoclient$button(GuiGraphicsExtractor gfx, Font font, int x, int y, int width, int height, String label, int mouseX, int mouseY) {
      boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
      int base = ClientSettings.buttonColorRgb();
      Draw.roundedRect(gfx, x, y, width, height, 9, hovered ? octoclient$lift(base, 18) : base);
      Draw.roundedOutline(gfx, x, y, width, height, 9, hovered ? INK : INK_DIM);
      Component labelText = octoclient$label(label, false);
      gfx.text(font, labelText, x + (width - font.width(labelText)) / 2, y + (height - font.lineHeight) / 2 + 1, hovered ? -1 : ClientSettings.menuTextColorArgb(), false);
   }

   private static Component octoclient$label(String text, boolean bold) {
      return Component.literal(text).withStyle(Style.EMPTY.withBold(bold).withFont(new Resource(SATURN$FONT)));
   }

   private static int octoclient$lift(int argb, int amount) {
      int r = Math.min(255, (argb >> 16 & 0xFF) + amount);
      int g = Math.min(255, (argb >> 8 & 0xFF) + amount);
      int b = Math.min(255, (argb & 0xFF) + amount);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static void octoclient$wordmark(GuiGraphicsExtractor gfx, Font font, int centerX, int y, String text) {
      int spacing = 2;
      int width = 0;

      for (int i = 0; i < text.length(); i++) {
         width += font.width(octoclient$label(String.valueOf(text.charAt(i)), true)) + spacing;
      }

      int x = centerX - (width - spacing) / 2;

      for (int i = 0; i < text.length(); i++) {
         Component glyph = octoclient$label(String.valueOf(text.charAt(i)), true);
         gfx.text(font, glyph, x, y, ClientSettings.menuTextColorArgb(), false);
         x += font.width(glyph) + spacing;
      }
   }

   private static void octoclient$texture(GuiGraphicsExtractor gfx, Identifier texture, int x, int y, int width, int height) {
      gfx.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, width, height);
   }

   static final class SaturnIconButton extends Button {
      private SaturnIconButton(int x, int y, Identifier icon, Runnable onClick) {
         super(x, y, 29, 29, Component.empty(), b -> {
            ClientSounds.click();
            onClick.run();
         }, DEFAULT_NARRATION);
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      }
   }

   static final class SaturnMenuButton extends Button {
      private SaturnMenuButton(int x, int y, int width, int height, Runnable onPress) {
         super(x, y, width, height, Component.empty(), b -> {
            ClientSounds.click();
            onPress.run();
         }, DEFAULT_NARRATION);
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      }
   }
}
