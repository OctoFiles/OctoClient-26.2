package com.nnpg.glazed.utils.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;

public final class AdminBoard {
   private static final int WIDTH = 168;
   private static final int HEADER = 14;
   private static final int ROW = 20;
   private static final int PAD = 8;
   private static final int FACE = 16;
   private static final int RADIUS = 10;
   private static final long ENTER_MS = 350L;
   private static final long EXIT_MS = 300L;
   private static final long NEW_MS = 5000L;
   private static final int BACKGROUND = -267777522;
   private static final int BORDER = 452984831;
   private static final int DIVIDER = 318767103;
   private static final int ACCENT = -3430665;
   private static final int NAME = -855304;
   private static final int COUNT = -7434598;
   private static final int DOT = -11184801;
   private static final int NOBODY = -6250326;
   private static final int FACE_FALLBACK = -14013910;
   private static final int INITIAL = -8750458;
   private final List<AdminBoard.Line> lines = new ArrayList<>();
   private boolean dragging;
   private double grabX;
   private double grabY;

   public void clear() {
      this.lines.clear();
      this.dragging = false;
   }

   public void sync(Map<String, String> online, List<String> joined, List<String> left, boolean firstScan) {
      long now = System.currentTimeMillis();
      if (firstScan) {
         this.lines.clear();

         for (Entry<String, String> entry : online.entrySet()) {
            this.lines.add(new AdminBoard.Line(entry.getKey(), entry.getValue(), false));
         }

         this.sort();
      } else {
         for (String key : joined) {
            AdminBoard.Line line = this.find(key);
            if (line == null) {
               this.lines.add(new AdminBoard.Line(key, online.get(key), true));
            } else {
               line.leaving = false;
               line.entering = true;
               line.since = now;
            }
         }

         for (String keyx : left) {
            AdminBoard.Line line = this.find(keyx);
            if (line != null && !line.leaving) {
               line.leaving = true;
               line.entering = false;
               line.since = now;
            }
         }

         for (AdminBoard.Line line : this.lines) {
            if (online.containsKey(line.key) && !left.contains(line.key)) {
               line.leaving = false;
               line.display = online.get(line.key);
            } else if (!online.containsKey(line.key) && !line.leaving) {
               line.leaving = true;
               line.entering = false;
               line.since = now;
            }
         }

         this.sort();
         this.prune(now);
      }
   }

   public void drag(Setting<Integer> hudX, Setting<Integer> hudY, Setting<Integer> size) {
      if (MeteorClient.mc.getWindow() != null && MeteorClient.mc.gui.screen() instanceof ChatScreen) {
         float scale = (float)size.get().intValue() / 100.0F;
         int screenWidth = MeteorClient.mc.getWindow().getGuiScaledWidth();
         int screenHeight = MeteorClient.mc.getWindow().getGuiScaledHeight();
         int panelWidth = px(168, scale);
         int panelHeight = px(this.height(), scale);
         int x = this.resolveX(hudX, screenWidth, scale);
         int y = this.resolveY(hudY, screenHeight, scale);
         double mouseX = MeteorClient.mc.mouseHandler.getScaledXPos(MeteorClient.mc.getWindow());
         double mouseY = MeteorClient.mc.mouseHandler.getScaledYPos(MeteorClient.mc.getWindow());
         boolean held = GLFW.glfwGetMouseButton(MeteorClient.mc.getWindow().handle(), 0) == 1;
         if (!held) {
            this.dragging = false;
         } else {
            if (!this.dragging) {
               boolean onHeader = mouseX >= (double)x && mouseX < (double)(x + panelWidth) && mouseY >= (double)y && mouseY < (double)(y + px(14, scale));
               if (!onHeader) {
                  return;
               }

               this.dragging = true;
               this.grabX = mouseX - (double)x;
               this.grabY = mouseY - (double)y;
            }

            int newX = (int)Math.round(Math.max(0.0, Math.min(mouseX - this.grabX, (double)(screenWidth - panelWidth))));
            int newY = (int)Math.round(Math.max(0.0, Math.min(mouseY - this.grabY, (double)(screenHeight - panelHeight))));
            if (hudX.get() != newX) {
               hudX.set(newX);
            }

            if (hudY.get() != newY) {
               hudY.set(newY);
            }
         }
      } else {
         this.dragging = false;
      }
   }

   public void render(GuiGraphicsExtractor context, Setting<Integer> hudX, Setting<Integer> hudY, Setting<Integer> size) {
      if (MeteorClient.mc.getWindow() != null && MeteorClient.mc.font != null) {
         float scale = (float)size.get().intValue() / 100.0F;
         long now = System.currentTimeMillis();
         this.prune(now);
         int x = this.resolveX(hudX, MeteorClient.mc.getWindow().getGuiScaledWidth(), scale);
         int y = this.resolveY(hudY, MeteorClient.mc.getWindow().getGuiScaledHeight(), scale);
         int width = px(168, scale);
         int height = px(this.height(), scale);
         int pad = px(8, scale);
         int face = Math.max(8, px(16, scale));
         int radius = Math.max(3, px(10, scale));
         RoundRect.draw(context, x, y, width, height, radius, -267777522);
         RoundRect.stroke(context, x, y, width, height, radius, 452984831);
         int header = px(14, scale);
         this.drawHeader(context, x, y, width, header, pad, scale);
         int rowY = y + header;
         boolean drewAny = false;

         for (AdminBoard.Line line : this.lines) {
            if (!line.leaving || !(this.progress(line, now) <= 0.01F)) {
               float progress = this.progress(line, now);
               drewAny = true;
               int alpha = Math.max(0, Math.min(255, (int)(progress * 255.0F)));
               int slideX = line.leaving ? 0 : (int)((1.0F - RoundRect.easeOut(progress)) * 8.0F * scale);
               int slideY = line.leaving ? (int)((1.0F - progress) * -6.0F * scale) : 0;
               int lineX = x + pad + slideX;
               int lineY = rowY + slideY;
               this.drawFace(context, line, lineX, lineY + px(2, scale), face, alpha);
               this.text(context, line.display, lineX + face + px(6, scale), lineY + px(6, scale), RoundRect.withAlpha(-855304, alpha), scale);
               this.drawNewTag(context, line, now, x + width - pad, lineY + px(6, scale), alpha, scale);
               rowY += (int)((float)px(20, scale) * progress);
            }
         }

         if (!drewAny) {
            this.text(context, "nobody on", x + pad, y + header + px(4, scale), -6250326, scale);
         }
      }
   }

   private void drawHeader(GuiGraphicsExtractor context, int x, int y, int width, int header, int pad, float scale) {
      int barW = Math.max(1, px(2, scale));
      int barTop = y + Math.max(1, px(4, scale));
      int barBottom = y + header - Math.max(1, px(4, scale));
      context.fill(x + pad, barTop, x + pad + barW, barBottom, -3430665);
      int live = 0;
      long now = System.currentTimeMillis();

      for (AdminBoard.Line line : this.lines) {
         if (!line.leaving || this.progress(line, now) > 0.01F) {
            live++;
         }
      }

      this.text(context, live + " online", x + pad + barW + px(4, scale), y + px(4, scale), -7434598, scale);
      int dot = Math.max(1, px(1, scale));
      int gap = dot * 2;
      int dotY = y + header / 2 - dot / 2;
      int dotX = x + width - pad - (dot * 3 + gap * 2);

      for (int i = 0; i < 3; i++) {
         context.fill(dotX, dotY, dotX + dot, dotY + dot, -11184801);
         dotX += dot + gap;
      }

      context.fill(x + 1, y + header, x + width - 1, y + header + Math.max(1, px(1, scale)), 318767103);
   }

   private void drawNewTag(GuiGraphicsExtractor context, AdminBoard.Line line, long now, int right, int y, int alpha, float scale) {
      if (!line.leaving && line.entering) {
         long age = now - line.since;
         if (age < 5000L) {
            float fade = age > 4400L ? (float)(5000L - age) / 600.0F : 1.0F;
            int tagAlpha = Math.max(0, Math.min(alpha, (int)(fade * 255.0F)));
            if (tagAlpha > 2) {
               int tagWidth = Math.round((float)MeteorClient.mc.font.width("new") * scale);
               this.text(context, "new", right - tagWidth, y, RoundRect.withAlpha(-3430665, tagAlpha), scale);
            }
         }
      }
   }

   private void drawFace(GuiGraphicsExtractor context, AdminBoard.Line line, int x, int y, int size, int alpha) {
      PlayerSkin skin = this.skinOf(line);
      if (skin != null) {
         PlayerFaceExtractor.extractRenderState(context, skin, x, y, size);
      } else {
         context.fill(x, y, x + size, y + size, RoundRect.withAlpha(-14013910, alpha));
         String initial = line.display.isEmpty() ? "?" : line.display.substring(0, 1).toUpperCase(Locale.ROOT);
         int textX = x + (size - MeteorClient.mc.font.width(initial)) / 2;
         int textY = y + (size - 8) / 2;
         context.text(MeteorClient.mc.font, initial, textX, textY, RoundRect.withAlpha(-8750458, alpha), false);
      }
   }

   private PlayerSkin skinOf(AdminBoard.Line line) {
      if (MeteorClient.mc.getConnection() != null) {
         PlayerInfo entry = MeteorClient.mc.getConnection().getPlayerInfoIgnoreCase(line.display);
         if (entry == null) {
            entry = MeteorClient.mc.getConnection().getPlayerInfoIgnoreCase(line.key);
         }

         if (entry != null) {
            line.skin = entry.getSkin();
         }
      }

      return line.skin;
   }

   private void text(GuiGraphicsExtractor context, String value, int x, int y, int argb, float scale) {
      if (value != null && !value.isEmpty()) {
         if (scale == 1.0F) {
            context.text(MeteorClient.mc.font, value, x, y, argb, true);
         } else {
            context.pose().pushMatrix();
            context.pose().translate((float)x, (float)y);
            context.pose().scale(scale, scale);
            context.text(MeteorClient.mc.font, value, 0, 0, argb, true);
            context.pose().popMatrix();
         }
      }
   }

   private int height() {
      long now = System.currentTimeMillis();
      int visible = 0;

      for (AdminBoard.Line line : this.lines) {
         if (!line.leaving || this.progress(line, now) > 0.01F) {
            visible++;
         }
      }

      return visible == 0 ? 38 : 14 + visible * 20 + 8;
   }

   private int resolveX(Setting<Integer> hudX, int screenWidth, float scale) {
      int value = hudX.get();
      return value >= 0 && value <= screenWidth - 20 ? value : Math.max(0, screenWidth - px(168, scale) - 10);
   }

   private int resolveY(Setting<Integer> hudY, int screenHeight, float scale) {
      int value = hudY.get();
      return value >= 0 && value <= screenHeight - 20 ? Math.min(value, Math.max(0, screenHeight - px(this.height(), scale))) : 10;
   }

   private static int px(int value, float scale) {
      return Math.max(1, Math.round((float)value * scale));
   }

   private AdminBoard.Line find(String key) {
      for (AdminBoard.Line line : this.lines) {
         if (line.key.equals(key)) {
            return line;
         }
      }

      return null;
   }

   private void sort() {
      this.lines.sort(Comparator.comparing(line -> line.display.toLowerCase(Locale.ROOT)));
   }

   private void prune(long now) {
      Iterator<AdminBoard.Line> it = this.lines.iterator();

      while (it.hasNext()) {
         AdminBoard.Line line = it.next();
         if (line.leaving && this.progress(line, now) <= 0.01F) {
            it.remove();
         }
      }
   }

   private float progress(AdminBoard.Line line, long now) {
      long elapsed = now - line.since;
      if (line.leaving) {
         return 1.0F - RoundRect.easeOut(Math.min(1.0F, (float)elapsed / 300.0F));
      } else {
         return line.entering ? RoundRect.easeOut(Math.min(1.0F, (float)elapsed / 350.0F)) : 1.0F;
      }
   }

   private static final class Line {
      private final String key;
      private String display;
      private PlayerSkin skin;
      private boolean entering;
      private boolean leaving;
      private long since = System.currentTimeMillis();

      private Line(String key, String display, boolean animate) {
         this.key = key;
         this.display = display == null ? key : display;
         this.entering = animate;
      }
   }
}
