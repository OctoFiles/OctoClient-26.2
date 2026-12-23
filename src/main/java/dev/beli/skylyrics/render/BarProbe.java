package dev.beli.skylyrics.render;

import dev.beli.skylyrics.SkyLyricsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

public final class BarProbe {
   private static boolean next;
   private static boolean on;

   private BarProbe() {
   }

   public static void request() {
      next = true;
   }

   static boolean begin(boolean live) {
      if (next && live) {
         next = false;
         on = true;
         return true;
      } else {
         return false;
      }
   }

   static boolean on() {
      return on;
   }

   static void end() {
      on = false;
   }

   private static void log(String format, Object... args) {
      SkyLyricsClient.LOG.info("Test hook: barprobe " + format, args);
   }

   static void line(String text, boolean rtl, float scale, float start, float shift, float pad, float gap, float total, GuiGraphicsExtractor g) {
      log("line \"{}\" rtl={} scale={} start={} shift={} pad={} wordGap={} total={}", text, rtl, scale, start, shift, pad, gap, total);
      log("pose (line level) {} guiScale={} guiWidth={}", pose(g), Minecraft.getInstance().getWindow().getGuiScale(), g.guiWidth());
   }

   static void clip(int left, int right) {
      log("clip left={} right={}", left, right);
   }

   static void highlight(int current, float left, float right, float hlLeft, float hlRight, float x0) {
      log("highlight current={} left={} right={} hlLeft={} hlRight={} x0={}", current, left, right, hlLeft, hlRight, x0);
   }

   static void box(float x, float w, String before, String after) {
      log("box left={} right={} (as passed to roundRectGui) pose before={} after 1/guiScale={}", x, x + w, before, after);
   }

   static void word(Font font, Style style, String text, boolean rtl, float x, float w, float wx, float scale) {
      FormattedCharSequence seq = NowPlayingHud.wordSeq(text, rtl, style);
      float split = font.getSplitter().stringWidth(seq) * scale;
      log("word \"{}\" x={} w={} wx={} advance(splitter)={} advance(Font.width)={}", text, x, w, wx, split, (float)font.width(seq) * scale);
      log("word \"{}\" glyph edges: n/a", text);
   }

   static void wordPose(GuiGraphicsExtractor g) {
      log("pose in word {}", pose(g));
   }

   static String pose(GuiGraphicsExtractor g) {
      Matrix3x2fStack m = g.pose();
      return "translate(" + m.m20() + ", " + m.m21() + ") scale(" + m.m00() + ", " + m.m11() + ")";
   }
}
