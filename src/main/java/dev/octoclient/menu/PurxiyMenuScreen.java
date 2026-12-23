package dev.octoclient.menu;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.port.PurxiyModules;
import dev.octoclient.module.settings.ClientSettings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Purxiy-style RightShift menu.
 *
 * It shows every Purxiy module (replacing our rows where both clients have a
 * module of the same name) plus our own modules that Purxiy does not have.
 * The Settings tab switches the RightShift menu between Purxiy, Purxiy Screen and OctoClient.
 */
public final class PurxiyMenuScreen extends Screen {
   private static final int SIDEBAR_X = 18;
   private static final int SIDEBAR_W = 190;
   private static final int SIDEBAR_Y = 18;
   private static final int SIDEBAR_TOP = 96;
   private static final int TAB_H = 24;
   private static final int TAB_GAP = 4;
   private static final int CARD_H = 64;
   private static final int CARD_GAP = 10;
   private static final int GRID_TOP = 82;
   private static final int ACCENT = 0xFF8B5CF6;
   private static final int ACCENT_DIM = 0xFF503A79;
   private static final int TEXT = 0xFFF2F4F8;
   private static final int MUTED = 0xFF9AA3AF;
   private static final int FAINT = 0xFF6F7785;
   private static final int PANEL = 0xFF111318;
   private static final int CARD = 0xFF171A20;
   private static final int CARD_ON = 0xFF1D1830;
   private static final int CARD_HOVER = 0xFF232833;
   private static final int FIELD = 0xFF1B1F26;
   private static List<Item> cachedItems;

   private final Screen parent;
   private final List<String> tabs = new ArrayList<>();
   private String category = "All";
   private boolean searchFocused;
   private boolean settingsTab;
   private final StringBuilder query = new StringBuilder();
   private double scroll;

   private int gridX;
   private int gridY;
   private int gridW;
   private int gridH;
   private int columns = 1;
   private int cardW = 200;
   private int maxScroll;

   public PurxiyMenuScreen(Screen parent) {
      super(Component.literal("Purxiy"));
      this.parent = parent;
      this.tabs.add("All");
      this.tabs.addAll(PurxiyModules.CATEGORIES);
   }

   public static synchronized void invalidateCache() {
      cachedItems = null;
   }

   private static List<Item> allItems() {
      if (cachedItems != null) {
         return cachedItems;
      }

      List<Item> items = new ArrayList<>();
      Set<Module> backed = PurxiyModules.backedModules();

      for (PurxiyModules.Entry entry : PurxiyModules.ENTRIES) {
         Module module = PurxiyModules.backing(entry);
         if (module != null) {
            items.add(
               new Item(
                  entry.name(),
                  entry.description(),
                  PurxiyModules.displayCategory(entry.purxiyCategory()),
                  module,
                  true
               )
            );
         }
      }

      for (Module module : ModuleManager.get().getModules()) {
         if (!backed.contains(module)) {
            items.add(
               new Item(module.getName(), module.getDescription(), PurxiyModules.categoryOf(module), module, false)
            );
         }
      }

      cachedItems = List.copyOf(items);
      return cachedItems;
   }

   private List<Item> filtered() {
      String needle = this.query.toString().trim().toLowerCase(Locale.ROOT);
      List<Item> out = new ArrayList<>();

      for (Item item : allItems()) {
         if (!"All".equals(this.category) && !this.category.equals(item.category)) {
            continue;
         }

         if (!needle.isEmpty()
            && !item.name.toLowerCase(Locale.ROOT).contains(needle)
            && !item.description.toLowerCase(Locale.ROOT).contains(needle)) {
            continue;
         }

         out.add(item);
      }

      out.sort(Comparator.comparing(item -> item.name.toLowerCase(Locale.ROOT)));
      return out;
   }

   private int sidebarBottom() {
      return this.height - SIDEBAR_Y;
   }

   private int settingsButtonY() {
      return this.sidebarBottom() - 34;
   }

   private int tabY(int index) {
      return SIDEBAR_TOP + index * (TAB_H + TAB_GAP);
   }

   private int mainX() {
      return SIDEBAR_X + SIDEBAR_W + 22;
   }

   private int mainRight() {
      return this.width - 22;
   }

   private int searchWidth() {
      return Math.min(240, Math.max(120, (this.mainRight() - this.mainX()) / 3));
   }

   private int searchX() {
      return this.mainRight() - this.searchWidth();
   }

   private void layoutGrid(int itemCount) {
      this.gridX = this.mainX();
      this.gridY = GRID_TOP;
      this.gridW = Math.max(160, this.mainRight() - this.mainX());
      this.gridH = Math.max(80, this.sidebarBottom() - GRID_TOP);
      this.columns = this.gridW >= 760 ? 3 : (this.gridW >= 480 ? 2 : 1);
      this.cardW = (this.gridW - (this.columns - 1) * CARD_GAP) / this.columns;
      int rows = (itemCount + this.columns - 1) / this.columns;
      int content = rows * (CARD_H + CARD_GAP) - CARD_GAP;
      this.maxScroll = Math.max(0, content - this.gridH);
      this.scroll = Math.max(0.0, Math.min(this.maxScroll, this.scroll));
   }

   private boolean inSidebar(double x, double y) {
      return x >= SIDEBAR_X && x < SIDEBAR_X + SIDEBAR_W && y >= SIDEBAR_Y && y < this.sidebarBottom();
   }

   private boolean inSearch(double x, double y) {
      return x >= this.searchX() && x < this.searchX() + this.searchWidth() && y >= 28 && y < 52;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(gfx, mouseX, mouseY, partialTick);
      gfx.fill(0, 0, this.width, this.height, 0xF20B0C10);
      float scale = ClientSettings.rshiftMenuSize();
      boolean scaled = Math.abs(scale - 1.0F) > 0.0001F;
      if (scaled) {
         gfx.pose().pushMatrix();
         gfx.pose().translate((float)this.width / 2.0F, (float)this.height / 2.0F);
         gfx.pose().scale(scale, scale);
         gfx.pose().translate((float)(-this.width) / 2.0F, (float)(-this.height) / 2.0F);
      }

      int viewMouseX = Math.round(this.toViewX(mouseX));
      int viewMouseY = Math.round(this.toViewY(mouseY));
      this.drawSidebar(gfx, viewMouseX, viewMouseY);

      if (this.settingsTab) {
         this.drawSettings(gfx, viewMouseX, viewMouseY);
      } else {
         this.drawModules(gfx, viewMouseX, viewMouseY);
      }

      if (scaled) {
         gfx.pose().popMatrix();
      }
   }

   private float toViewX(double x) {
      float scale = ClientSettings.rshiftMenuSize();
      return scale <= 0.0F ? (float)x : (float)((x - (double)this.width / 2.0) / (double)scale + (double)this.width / 2.0);
   }

   private float toViewY(double y) {
      float scale = ClientSettings.rshiftMenuSize();
      return scale <= 0.0F ? (float)y : (float)((y - (double)this.height / 2.0) / (double)scale + (double)this.height / 2.0);
   }

   private void drawSidebar(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      gfx.fill(SIDEBAR_X, SIDEBAR_Y, SIDEBAR_X + SIDEBAR_W, this.sidebarBottom(), PANEL);
      gfx.fill(SIDEBAR_X, SIDEBAR_Y, SIDEBAR_X + 3, this.sidebarBottom(), ACCENT);
      gfx.text(this.font, "PURXIY", SIDEBAR_X + 18, SIDEBAR_Y + 18, TEXT, false);
      gfx.text(this.font, "RShift Menu", SIDEBAR_X + 18, SIDEBAR_Y + 36, MUTED, false);
      gfx.fill(SIDEBAR_X + 14, SIDEBAR_Y + 58, SIDEBAR_X + SIDEBAR_W - 14, SIDEBAR_Y + 59, 0xFF262B33);

      for (int i = 0; i < this.tabs.size(); i++) {
         String tab = this.tabs.get(i);
         int y = this.tabY(i);
         if (y + TAB_H > this.settingsButtonY() - 8) {
            break;
         }

         boolean active = !this.settingsTab && tab.equals(this.category);
         boolean hovered = mouseX >= SIDEBAR_X + 10
            && mouseX < SIDEBAR_X + SIDEBAR_W - 10
            && mouseY >= y
            && mouseY < y + TAB_H;
         int fill = active ? ACCENT_DIM : (hovered ? CARD_HOVER : 0);
         if (fill != 0) {
            gfx.fill(SIDEBAR_X + 10, y, SIDEBAR_X + SIDEBAR_W - 10, y + TAB_H, fill);
         }

         gfx.text(this.font, tab, SIDEBAR_X + 22, y + 8, active ? TEXT : MUTED, false);
      }

   }

   private void drawModules(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      List<Item> items = this.filtered();
      this.layoutGrid(items.size());

      gfx.text(this.font, this.category, this.mainX(), 26, TEXT, false);
      int enabled = 0;

      for (Item item : items) {
         if (item.module.isEnabled()) {
            enabled++;
         }
      }

      gfx.text(this.font, enabled + " of " + items.size() + " enabled", this.mainX(), 44, MUTED, false);

      gfx.fill(this.searchX(), 28, this.searchX() + this.searchWidth(), 52, FIELD);
      if (this.searchFocused) {
         gfx.outline(this.searchX(), 28, this.searchWidth(), 24, ACCENT);
      }

      String shown = this.query.length() == 0 ? "Search modules" : this.query.toString();
      int color = this.query.length() == 0 ? FAINT : TEXT;
      gfx.text(this.font, shown, this.searchX() + 10, 36, color, false);

      if (items.isEmpty()) {
         gfx.centeredText(this.font, "No modules match", this.gridX + this.gridW / 2, this.gridY + 40, MUTED);
         return;
      }

      gfx.enableScissor(this.gridX, this.gridY, this.gridX + this.gridW, this.gridY + this.gridH);
      int offset = (int)Math.round(this.scroll);

      for (int i = 0; i < items.size(); i++) {
         int col = i % this.columns;
         int row = i / this.columns;
         int x = this.gridX + col * (this.cardW + CARD_GAP);
         int y = this.gridY + row * (CARD_H + CARD_GAP) - offset;
         if (y + CARD_H < this.gridY || y > this.gridY + this.gridH) {
            continue;
         }

         boolean hovered = mouseX >= x && mouseX < x + this.cardW && mouseY >= y && mouseY < y + CARD_H;
         this.drawCard(gfx, items.get(i), x, y, hovered);
      }

      gfx.disableScissor();

      if (this.maxScroll > 0) {
         int barH = Math.max(24, this.gridH * this.gridH / (this.gridH + this.maxScroll));
         int barY = this.gridY + (int)((this.gridH - barH) * (this.scroll / this.maxScroll));
         gfx.fill(this.gridX + this.gridW + 4, this.gridY, this.gridX + this.gridW + 7, this.gridY + this.gridH, 0xFF1B1F26);
         gfx.fill(this.gridX + this.gridW + 4, barY, this.gridX + this.gridW + 7, barY + barH, ACCENT);
      }
   }

   private void drawCard(GuiGraphicsExtractor gfx, Item item, int x, int y, boolean hovered) {
      boolean on = item.module.isEnabled();
      int fill = hovered ? CARD_HOVER : (on ? CARD_ON : CARD);
      gfx.fill(x, y, x + this.cardW, y + CARD_H, fill);
      if (on) {
         gfx.fill(x, y, x + 3, y + CARD_H, ACCENT);
      }

      gfx.text(this.font, item.name, x + 14, y + 10, TEXT, false);
      String desc = this.font.plainSubstrByWidth(item.description == null ? "" : item.description, this.cardW - 76);
      gfx.text(this.font, desc, x + 14, y + 28, MUTED, false);
      gfx.text(this.font, item.purxiy ? "Purxiy" : "OctoClient", x + 14, y + 46, item.purxiy ? 0xFFB9A0FF : FAINT, false);

      int pillX = x + this.cardW - 52;
      int pillY = y + 12;
      gfx.fill(pillX, pillY, pillX + 38, pillY + 18, on ? ACCENT : 0xFF2B3038);
      int knobX = on ? pillX + 22 : pillX + 4;
      gfx.fill(knobX, pillY + 3, knobX + 12, pillY + 15, 0xFFF2F4F8);
      gfx.text(this.font, on ? "ON" : "OFF", pillX, pillY + 24, on ? 0xFFB9A0FF : FAINT, false);
   }

   private void drawSettings(GuiGraphicsExtractor gfx, int mouseX, int mouseY) {
      int x = this.mainX();
      int w = Math.max(320, this.mainRight() - x);
      gfx.text(this.font, "Settings", x, 26, TEXT, false);
      gfx.text(this.font, "RightShift menu and client options", x, 44, MUTED, false);

      int cardY = 82;
      gfx.fill(x, cardY, x + w, cardY + 128, PANEL);
      gfx.text(this.font, "RShift Menu", x + 18, cardY + 16, TEXT, false);
      gfx.text(this.font, "Choose which menu opens when you press Right Shift.", x + 18, cardY + 34, MUTED, false);

      String current = ClientSettings.rshiftMenuStyle();
      int buttonY = cardY + 68;
      int buttonW = Math.max(90, Math.min(150, (w - 36 - 20) / 3));
      int buttonH = 34;
      this.drawOption(gfx, ClientSettings.RSHIFT_PURXIY, x + 18, buttonY, buttonW, buttonH, ClientSettings.RSHIFT_PURXIY.equals(current), mouseX, mouseY);
      this.drawOption(gfx, ClientSettings.RSHIFT_OCTOCLIENT, x + 18 + buttonW + 10, buttonY, buttonW, buttonH, ClientSettings.RSHIFT_OCTOCLIENT.equals(current), mouseX, mouseY);
      this.drawOption(gfx, ClientSettings.RSHIFT_PURXIY_SCREEN, x + 18 + (buttonW + 10) * 2, buttonY, buttonW, buttonH, ClientSettings.RSHIFT_PURXIY_SCREEN.equals(current), mouseX, mouseY);
      String active = ClientSettings.RSHIFT_OCTOCLIENT.equals(current)
         ? "Active: OctoClient menu"
         : (ClientSettings.isPurxiyScreenStyle(current) ? "Active: Purxiy screen menu (starts in the category page)" : "Active: Purxiy menu (Purxiy modules + our own modules)");
      gfx.text(this.font, active, x + 18, cardY + 108, FAINT, false);

      int card2Y = cardY + 144;
      gfx.fill(x, card2Y, x + w, card2Y + 92, PANEL);
      gfx.text(this.font, "Menu Size", x + 18, card2Y + 16, TEXT, false);
      gfx.text(this.font, "How big the RightShift menu is in every menu style.", x + 18, card2Y + 34, MUTED, false);
      int sizeY = card2Y + 52;
      int minusX = x + 18;
      int plusX = minusX + 28 + 68;
      boolean minusHover = mouseX >= minusX && mouseX < minusX + 28 && mouseY >= sizeY && mouseY < sizeY + 28;
      boolean plusHover = mouseX >= plusX && mouseX < plusX + 28 && mouseY >= sizeY && mouseY < sizeY + 28;
      gfx.fill(minusX, sizeY, minusX + 28, sizeY + 28, minusHover ? CARD_HOVER : 0xFF20252C);
      gfx.fill(plusX, sizeY, plusX + 28, sizeY + 28, plusHover ? CARD_HOVER : 0xFF20252C);
      gfx.text(this.font, "-", minusX + 11, sizeY + 10, TEXT, false);
      gfx.text(this.font, "+", plusX + 10, sizeY + 10, TEXT, false);
      gfx.text(this.font, Math.round(ClientSettings.rshiftMenuSize() * 100.0F) + "%", minusX + 36, sizeY + 10, TEXT, false);

      int card3Y = card2Y + 108;
      gfx.fill(x, card3Y, x + w, card3Y + 92, PANEL);
      gfx.text(this.font, "Client Settings", x + 18, card3Y + 16, TEXT, false);
      gfx.text(this.font, "Open the full OctoClient settings page.", x + 18, card3Y + 34, MUTED, false);
      boolean hovered = mouseX >= x + 18 && mouseX < x + 18 + 170 && mouseY >= card3Y + 52 && mouseY < card3Y + 52 + 28;
      gfx.fill(x + 18, card3Y + 52, x + 18 + 170, card3Y + 52 + 28, hovered ? ACCENT_DIM : 0xFF20252C);
      gfx.text(this.font, "Open Settings", x + 30, card3Y + 62, TEXT, false);

      int purxiyCount = PurxiyModules.ENTRIES.size();
      int ours = allItems().size() - purxiyCount;
      gfx.text(
         this.font,
         purxiyCount + " Purxiy modules, " + ours + " OctoClient-only modules",
         x,
         card3Y + 112,
         FAINT,
         false
      );
   }

   private void drawOption(GuiGraphicsExtractor gfx, String label, int x, int y, int w, int h, boolean selected, int mouseX, int mouseY) {
      boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
      int fill = selected ? ACCENT : (hovered ? CARD_HOVER : 0xFF20252C);
      gfx.fill(x, y, x + w, y + h, fill);
      if (selected) {
         gfx.outline(x, y, w, h, 0xFFD6C7FF);
      }

      gfx.text(this.font, label, x + 14, y + 12, selected ? 0xFF0B0C10 : TEXT, false);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mx = this.toViewX(event.x());
      double my = this.toViewY(event.y());

      if (this.inSidebar(mx, my)) {
         for (int i = 0; i < this.tabs.size(); i++) {
            int y = this.tabY(i);
            if (y + TAB_H > this.settingsButtonY() - 8) {
               break;
            }

            if (my >= y && my < y + TAB_H) {
               this.category = this.tabs.get(i);
               this.settingsTab = false;
               this.scroll = 0.0;
               this.searchFocused = false;
               return true;
            }
         }

         int sy = this.settingsButtonY();
         if (my >= sy && my < sy + 28) {
            this.settingsTab = true;
            this.searchFocused = false;
            return true;
         }

         return true;
      }

      if (this.settingsTab) {
         int x = this.mainX();
         int w = Math.max(320, this.mainRight() - x);
         int cardY = 82;
         int buttonY = cardY + 68;
         int buttonW = Math.max(90, Math.min(150, (w - 36 - 20) / 3));
         int buttonH = 34;
         if (event.button() == 0) {
            if (my >= buttonY && my < buttonY + buttonH) {
               if (mx >= x + 18 && mx < x + 18 + buttonW) {
                  ClientSettings.setRshiftMenuStyle(ClientSettings.RSHIFT_PURXIY);
                  return true;
               }

               if (mx >= x + 18 + buttonW + 10 && mx < x + 18 + buttonW * 2 + 10) {
                  ClientSettings.setRshiftMenuStyle(ClientSettings.RSHIFT_OCTOCLIENT);
                  return true;
               }

               if (mx >= x + 18 + (buttonW + 10) * 2 && mx < x + 18 + buttonW * 3 + 20) {
                  ClientSettings.setRshiftMenuStyle(ClientSettings.RSHIFT_PURXIY_SCREEN);
                  return true;
               }
            }

            int card2Y = cardY + 144;
            int sizeY = card2Y + 52;
            if (my >= sizeY && my < sizeY + 28) {
               float size = ClientSettings.rshiftMenuSize();
               if (mx >= x + 18 && mx < x + 18 + 28) {
                  ClientSettings.setRshiftMenuSize(size - 0.05F);
                  return true;
               }

               if (mx >= x + 18 + 28 + 68 && mx < x + 18 + 28 + 68 + 28) {
                  ClientSettings.setRshiftMenuSize(size + 0.05F);
                  return true;
               }
            }

            int card3Y = card2Y + 108;
            if (mx >= x + 18 && mx < x + 18 + 170 && my >= card3Y + 52 && my < card3Y + 52 + 28) {
               OctoMenuState.openSettings();
               Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this));
               return true;
            }
         }

         return super.mouseClicked(event, doubleClick);
      }

      if (this.inSearch(mx, my)) {
         this.searchFocused = true;
         return true;
      }

      this.searchFocused = false;
      List<Item> items = this.filtered();
      this.layoutGrid(items.size());

      if (!this.settingsTab && mx >= this.gridX && mx < this.gridX + this.gridW && my >= this.gridY && my < this.gridY + this.gridH) {
         int col = (int)((mx - this.gridX) / (this.cardW + CARD_GAP));
         int row = (int)((my - this.gridY + this.scroll) / (CARD_H + CARD_GAP));
         if (col >= 0 && col < this.columns && row >= 0) {
            int index = row * this.columns + col;
            if (index >= 0 && index < items.size()) {
               int cardX = this.gridX + col * (this.cardW + CARD_GAP);
               int cardY = this.gridY + row * (CARD_H + CARD_GAP) - (int)Math.round(this.scroll);
               if (mx >= cardX && mx < cardX + this.cardW && my >= cardY && my < cardY + CARD_H) {
                  Item item = items.get(index);
                  if (event.button() == 0) {
                     item.module.toggle();
                     ConfigManager.save();
                     return true;
                  }

                  if (event.button() == 1) {
                     OctoMenuState.openModuleSettings(item.module);
                     Minecraft.getInstance().setScreenAndShow(new OctoMenuScreen(this));
                     return true;
                  }
               }
            }
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      double mx = this.toViewX(mouseX);
      double my = this.toViewY(mouseY);
      if (mx >= this.gridX && mx < this.gridX + this.gridW && my >= this.gridY && my < this.gridY + this.gridH) {
         this.scroll = Math.max(0.0, Math.min(this.maxScroll, this.scroll - scrollY * 42.0));
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (this.searchFocused && !this.settingsTab && event.isAllowedChatCharacter() && this.query.length() < 40) {
         this.query.append((char)event.codepoint());
         this.scroll = 0.0;
         return true;
      }

      return super.charTyped(event);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (this.searchFocused) {
         if (key == 259) {
            if (this.query.length() > 0) {
               this.query.deleteCharAt(this.query.length() - 1);
            }

            return true;
         }

         if (key == 256) {
            if (this.query.length() > 0) {
               this.query.setLength(0);
            } else {
               this.searchFocused = false;
            }

            return true;
         }

         if (key == 257 || key == 335) {
            this.searchFocused = false;
            return true;
         }
      }

      if (key == 344 || key == 256) {
         this.onClose();
         return true;
      }

      return super.keyPressed(event);
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().gui.setScreen(this.parent);
   }

   private record Item(String name, String description, String category, Module module, boolean purxiy) {
   }
}
