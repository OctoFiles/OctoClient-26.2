package com.nnpg.glazed.antivanish;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import org.lwjgl.glfw.GLFW;

public final class StaffPanel {
   public static final String WATCHING_YOU = "WATCHING YOU";
   private static final int WIDTH = 168;
   private static final int HEADER_H = 22;
   private static final int ROW_H = 20;
   private static final int PAD = 8;
   private static final int HEAD = 16;
   private static final int RADIUS = 10;
   private static final long ENTER_MS = 350L;
   private static final long EXIT_MS = 300L;
   private static final long ALERT_MS = 4000L;
   private static final double PULSE_MS = 500.0;
   private static final int BG_RGB = 657934;
   private static final int TITLE = -1;
   private static final int NAME = -855304;
   private static final int EMPTY = -6250326;
   private static final int DIM = -6249300;
   private static final int WARN = -47814;
   private static final int FACE_FALLBACK = -14013910;
   private final List<StaffPanel.Line> lines = new ArrayList<>();
   private int more;
   private boolean dragging;
   private double dragOffX;
   private double dragOffY;
   private static final Comparator<StaffPanel.Line> ORDER = Comparator.<StaffPanel.Line>comparingInt(l -> l.order)
      .thenComparing(l -> l.row.name().toLowerCase(Locale.ROOT));

   public void clear() {
      this.lines.clear();
      this.more = 0;
      this.dragging = false;
   }

   public void sync(List<StaffPanel.Row> current, int more, boolean initialSeed) {
      long now = System.currentTimeMillis();
      this.more = more;
      Map<String, StaffPanel.Row> byKey = new LinkedHashMap<>();
      Map<String, Integer> orders = new LinkedHashMap<>();
      int index = 0;

      for (StaffPanel.Row row : current) {
         String key = row.id().toString();
         byKey.put(key, row);
         orders.put(key, index++);
      }

      if (!initialSeed) {
         for (StaffPanel.Line line : this.lines) {
            StaffPanel.Row row = byKey.get(line.key);
            if (row != null) {
               line.row = row;
               line.order = orders.get(line.key);
               if (line.leaving) {
                  line.leaving = false;
                  line.entering = true;
                  line.since = now;
               }
            } else if (!line.leaving) {
               line.leaving = true;
               line.entering = false;
               line.since = now;
            }
         }

         for (StaffPanel.Row row : current) {
            if (this.find(row.id().toString()) == null) {
               StaffPanel.Line linex = new StaffPanel.Line(row, true);
               linex.order = orders.get(linex.key);
               this.lines.add(linex);
            }
         }

         this.lines.sort(ORDER);
         this.prune(now);
      } else {
         this.lines.clear();

         for (StaffPanel.Row rowx : current) {
            StaffPanel.Line linex = new StaffPanel.Line(rowx, false);
            linex.order = orders.get(linex.key);
            this.lines.add(linex);
         }

         this.lines.sort(ORDER);
      }
   }

   public boolean isEmpty() {
      return this.lines.isEmpty();
   }

   public void handleDrag(Setting<Integer> hudX, Setting<Integer> hudY, Setting<Integer> size) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getWindow() != null && mc.gui.screen() instanceof ChatScreen) {
         float scale = scaleOf(size);
         int screenW = mc.getWindow().getGuiScaledWidth();
         int screenH = mc.getWindow().getGuiScaledHeight();
         int panelW = this.measureWidth(scale);
         int panelH = scaled(this.panelHeight(), scale);
         int headerH = scaled(22, scale);
         int x = this.resolveX(hudX, screenW, panelW);
         int y = this.resolveY(hudY, screenH, scale);
         double windowScale = (double)mc.getWindow().getGuiScale();
         double mouseX = mc.mouseHandler.xpos() / windowScale;
         double mouseY = mc.mouseHandler.ypos() / windowScale;
         boolean mouseDown = GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == 1;
         boolean overHeader = mouseX >= (double)x && mouseX < (double)(x + panelW) && mouseY >= (double)y && mouseY < (double)(y + headerH);
         if (mouseDown && overHeader && !this.dragging) {
            this.dragging = true;
            this.dragOffX = mouseX - (double)x;
            this.dragOffY = mouseY - (double)y;
         }

         if (!mouseDown) {
            this.dragging = false;
         } else if (this.dragging) {
            int newX = (int)Math.round(Math.max(0.0, Math.min(mouseX - this.dragOffX, (double)(screenW - panelW))));
            int newY = (int)Math.round(Math.max(0.0, Math.min(mouseY - this.dragOffY, (double)(screenH - panelH))));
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

   public void render(GuiGraphicsExtractor g, Setting<Integer> hudX, Setting<Integer> hudY, Setting<Integer> size, int opacity) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.getWindow() != null && mc.font != null) {
         float scale = scaleOf(size);
         int screenW = mc.getWindow().getGuiScaledWidth();
         int screenH = mc.getWindow().getGuiScaledHeight();
         int w = this.measureWidth(scale);
         int h = scaled(this.panelHeight(), scale);
         int x = this.resolveX(hudX, screenW, w);
         int y = this.resolveY(hudY, screenH, scale);
         int pad = scaled(8, scale);
         int head = Math.max(8, scaled(16, scale));
         int headerH = scaled(22, scale);
         int rowH = scaled(20, scale);
         int radius = Math.max(3, scaled(10, scale));
         int bgAlpha = Math.max(0, Math.min(255, Math.round((float)opacity / 100.0F * 255.0F)));
         long now = System.currentTimeMillis();
         this.prune(now);
         SmoothRoundRect.draw(g, x + 2, y + 2, w, h, radius, 1426063360);
         SmoothRoundRect.draw(g, x, y, w, h, radius, bgAlpha << 24 | 657934);
         drawText(g, "Online Admin List", x + pad, y + scaled(7, scale), -1, scale, 1.05F);
         int liveCount = 0;

         for (StaffPanel.Line line : this.lines) {
            if (!line.leaving) {
               liveCount++;
            }
         }

         if (liveCount > 0 || this.more > 0) {
            String count = Integer.toString(liveCount + this.more);
            drawText(g, count, x + w - pad - textWidth(count, scale, 1.05F), y + scaled(7, scale), -6249300, scale, 1.05F);
         }

         int rowY = y + headerH;
         boolean any = false;

         for (StaffPanel.Line linex : this.lines) {
            float progress = this.progress(linex, now);
            if (!(progress <= 0.01F) || !linex.leaving) {
               any = true;
               StaffPanel.Row row = linex.row;
               int alpha = Math.max(0, Math.min(255, (int)(progress * 255.0F)));
               int slideX = linex.leaving ? 0 : (int)((1.0F - easeOut(progress)) * 8.0F * scale);
               int slideY = linex.leaving ? (int)((1.0F - progress) * -6.0F * scale) : 0;
               int rx = x + pad + slideX;
               int ry = rowY + slideY;
               if (row.marked()) {
                  this.drawWatchGlow(g, row, x, ry, w, rowH, scale, alpha, now);
               }

               this.drawFace(g, row, rx, ry + scaled(2, scale), head, alpha);
               int nameX = rx + head + scaled(6, scale);
               int textY = ry + scaled(5, scale);
               drawText(g, row.name(), nameX, textY, withAlpha(-855304, alpha), scale, 1.05F);
               String status = statusOf(row);
               if (!status.isEmpty() && !row.marked()) {
                  int sw = textWidth(status, scale, 0.85F);
                  drawText(g, status, x + w - pad - sw, textY + scaled(1, scale), withAlpha(-47814, alpha), scale, 0.85F);
               }

               if (row.marked()) {
                  int nameEnd = nameX + textWidth(row.name(), scale, 1.05F);
                  if (!status.isEmpty()) {
                     drawText(g, status, nameEnd + scaled(6, scale), textY + scaled(1, scale), withAlpha(-47814, alpha), scale, 0.85F);
                  }

                  String value = valueOf(row, now);
                  int valueW = textWidth(value, scale, 1.05F);
                  int tagW = textWidth("WATCHING YOU", scale, 0.85F);
                  int valueX = x + w - pad - valueW;
                  int tagX = valueX - scaled(4, scale) - tagW;
                  drawText(g, "WATCHING YOU", tagX, textY + scaled(1, scale), withAlpha(-47814, alpha), scale, 0.85F);
                  drawText(g, value, valueX, textY, withAlpha(row.nearby() ? -855304 : -6249300, alpha), scale, 1.05F);
               }

               rowY += (int)((float)rowH * progress);
            }
         }

         if (this.more > 0) {
            drawText(g, "+" + this.more + " more", x + pad + head + scaled(6, scale), rowY + scaled(5, scale), -6249300, scale, 0.95F);
            any = true;
         }

         if (!any) {
            drawText(g, "No admins online", x + pad, y + scaled(28, scale), -6250326, scale, 1.05F);
         }
      }
   }

   private void drawWatchGlow(GuiGraphicsExtractor g, StaffPanel.Row row, int panelX, int rowTop, int panelW, int rowH, float scale, int alpha, long now) {
      float level = row.highlightUntil() <= now ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float)(row.highlightUntil() - now) / 4000.0F));
      float glow = 0.14F;
      if (level > 0.0F) {
         double elapsed = (1.0 - (double)level) * 4000.0;
         float wave = 0.5F + 0.5F * (float)Math.cos(elapsed * 2.0 * Math.PI / 500.0);
         glow += 0.24F * level * wave;
      }

      int tint = Math.round(255.0F * glow * ((float)alpha / 255.0F));
      int inset = scaled(3, scale);
      int top = rowTop + 1;
      int bottom = rowTop + rowH - 1;
      g.fill(panelX + inset, top, panelX + panelW - inset, bottom, Math.max(0, Math.min(255, tint)) << 24 | 16729402);
      g.fill(panelX + inset, top + scaled(3, scale), panelX + inset + Math.max(1, scaled(2, scale)), bottom - scaled(3, scale), withAlpha(-47814, alpha));
   }

   private void drawFace(GuiGraphicsExtractor g, StaffPanel.Row row, int x, int y, int size, int alpha) {
      FaceSkins.Skin skin = FaceSkins.get(row.id(), row.name());
      int color = alpha << 24 | 16777215;
      if (skin != null && skin.texture() != null) {
         g.blit(RenderPipelines.GUI_TEXTURED, skin.texture(), x, y, 8.0F, 8.0F, size, size, 8, 8, skin.width(), skin.height(), color);
         g.blit(RenderPipelines.GUI_TEXTURED, skin.texture(), x, y, 40.0F, 8.0F, size, size, 8, 8, skin.width(), skin.height(), color);
      } else {
         g.fill(x, y, x + size, y + size, withAlpha(-14013910, alpha));
      }
   }

   private static String statusOf(StaffPanel.Row row) {
      return switch (row.presence()) {
         case ONLINE -> "";
         case SPECTATOR -> "SPECTATOR";
         case VANISHED -> "VANISHED";
      };
   }

   private static String valueOf(StaffPanel.Row row, long now) {
      return row.nearby() ? Math.round(row.distance()) + "m" : formatAge(now - row.provenAt());
   }

   public static String formatAge(long ms) {
      long total = Math.max(0L, ms) / 1000L;
      long hours = total / 3600L;
      long minutes = total / 60L % 60L;
      long seconds = total % 60L;
      StringBuilder out = new StringBuilder(8);
      if (hours > 0L) {
         out.append(hours).append(minutes < 10L ? ":0" : ":");
      }

      return out.append(minutes).append(seconds < 10L ? ":0" : ":").append(seconds).toString();
   }

   private int measureWidth(float scale) {
      Minecraft mc = Minecraft.getInstance();
      int base = scaled(168, scale);
      if (mc.font == null) {
         return base;
      } else {
         int pad = scaled(8, scale);
         int head = Math.max(8, scaled(16, scale));
         long now = System.currentTimeMillis();
         int widest = 0;

         for (StaffPanel.Line line : this.lines) {
            if (!line.leaving || !(this.progress(line, now) <= 0.01F)) {
               StaffPanel.Row row = line.row;
               int rowW = head + scaled(6, scale) + textWidth(row.name(), scale, 1.05F);
               String status = statusOf(row);
               if (row.marked()) {
                  if (!status.isEmpty()) {
                     rowW += scaled(6, scale) + textWidth(status, scale, 0.85F);
                  }

                  rowW += scaled(14, scale) + textWidth("WATCHING YOU", scale, 0.85F) + scaled(4, scale) + textWidth(valueOf(row, now), scale, 1.05F);
               } else if (!status.isEmpty()) {
                  rowW += scaled(14, scale) + textWidth(status, scale, 0.85F);
               }

               widest = Math.max(widest, rowW);
            }
         }

         return Math.max(base, widest + pad * 2);
      }
   }

   private static void drawText(GuiGraphicsExtractor g, String text, int x, int y, int argb, float hudScale, float factor) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.font != null && text != null && !text.isEmpty()) {
         float fontScale = factor * hudScale;
         g.pose().pushMatrix();
         g.pose().translate((float)x, (float)y);
         g.pose().scale(fontScale, fontScale);
         g.text(mc.font, text, 0, 0, argb, true);
         g.pose().popMatrix();
      }
   }

   private static int textWidth(String text, float hudScale, float factor) {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.font != null && text != null ? Math.round((float)mc.font.width(text) * factor * hudScale) : 0;
   }

   private static int withAlpha(int argb, int alpha) {
      return Math.min(alpha, argb >>> 24 & 0xFF) << 24 | argb & 16777215;
   }

   private int panelHeight() {
      long now = System.currentTimeMillis();
      int visibleRows = 0;

      for (StaffPanel.Line line : this.lines) {
         if (!line.leaving || this.progress(line, now) > 0.01F) {
            visibleRows++;
         }
      }

      if (this.more > 0) {
         visibleRows++;
      }

      return visibleRows == 0 ? 50 : 22 + visibleRows * 20 + 8;
   }

   private int resolveX(Setting<Integer> hudX, int screenW, int panelW) {
      int value = hudX.get();
      return value >= 0 && value <= screenW - 20 ? Math.min(value, Math.max(0, screenW - panelW)) : Math.max(0, screenW - panelW - 10);
   }

   private int resolveY(Setting<Integer> hudY, int screenH, float scale) {
      int value = hudY.get();
      int panelH = scaled(this.panelHeight(), scale);
      return value >= 0 && value <= screenH - 20 ? Math.min(value, Math.max(0, screenH - panelH)) : 10;
   }

   private static float scaleOf(Setting<Integer> size) {
      return (float)size.get().intValue() / 100.0F;
   }

   private static int scaled(int value, float scale) {
      return Math.max(1, Math.round((float)value * scale));
   }

   private StaffPanel.Line find(String key) {
      for (StaffPanel.Line line : this.lines) {
         if (line.key.equals(key)) {
            return line;
         }
      }

      return null;
   }

   private void prune(long now) {
      Iterator<StaffPanel.Line> it = this.lines.iterator();

      while (it.hasNext()) {
         StaffPanel.Line line = it.next();
         if (line.leaving && this.progress(line, now) <= 0.01F) {
            it.remove();
         }
      }
   }

   private float progress(StaffPanel.Line line, long now) {
      long elapsed = now - line.since;
      if (line.leaving) {
         return 1.0F - easeOut(Math.min(1.0F, (float)elapsed / 300.0F));
      } else {
         return line.entering ? easeOut(Math.min(1.0F, (float)elapsed / 350.0F)) : 1.0F;
      }
   }

   private static float easeOut(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static final class Line {
      private final String key;
      private StaffPanel.Row row;
      private int order;
      private boolean entering;
      private boolean leaving;
      private long since = System.currentTimeMillis();

      private Line(StaffPanel.Row row, boolean animateEnter) {
         this.key = row.id().toString();
         this.row = row;
         this.entering = animateEnter;
      }
   }

   public static enum Presence {
      ONLINE,
      SPECTATOR,
      VANISHED;
   }

   public static record Row(
      UUID id, String name, StaffPanel.Presence presence, boolean marked, long provenAt, boolean nearby, float distance, long highlightUntil
   ) {
   }
}
