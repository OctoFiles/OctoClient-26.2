package dev.octoclient.heriumui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public class GuiGraphics {
   private static Field F_GRS;
   private static Field F_SS;
   public final GuiGraphicsExtractor extractor;
   public GuiRenderState guiRenderState;
   public GuiGraphics.ScissorStack scissorStack;

   public GuiGraphics(GuiGraphicsExtractor var1) {
      this.extractor = var1;

      try {
         this.guiRenderState = (GuiRenderState)F_GRS.get(var1);
         this.scissorStack = new GuiGraphics.ScissorStack(F_SS.get(var1));
      } catch (Throwable var3) {
         throw new RuntimeException(var3);
      }
   }

   public int guiWidth() {
      return this.extractor.guiWidth();
   }

   public int guiHeight() {
      return this.extractor.guiHeight();
   }

   public Matrix3x2fStack pose() {
      return this.extractor.pose();
   }

   public void nextStratum() {
      this.extractor.nextStratum();
   }

   public void blurBeforeThisStratum() {
      this.extractor.blurBeforeThisStratum();
   }

   public void enableScissor(int var1, int var2, int var3, int var4) {
      this.extractor.enableScissor(var1, var2, var3, var4);
   }

   public void disableScissor() {
      this.extractor.disableScissor();
   }

   public void fill(int var1, int var2, int var3, int var4, int var5) {
      this.extractor.fill(var1, var2, var3, var4, var5);
   }

   public void fillGradient(int var1, int var2, int var3, int var4, int var5, int var6) {
      this.extractor.fillGradient(var1, var2, var3, var4, var5, var6);
   }

   public void drawString(Font var1, String var2, int var3, int var4, int var5, boolean var6) {
      this.extractor.text(var1, var2, var3, var4, var5, var6);
   }

   public void drawString(Font var1, Component var2, int var3, int var4, int var5, boolean var6) {
      this.extractor.text(var1, var2, var3, var4, var5, var6);
   }

   public void drawString(Font var1, FormattedCharSequence var2, int var3, int var4, int var5, boolean var6) {
      this.extractor.text(var1, var2, var3, var4, var5, var6);
   }

   public void blit(
      RenderPipeline var1,
      Identifier var2,
      int var3,
      int var4,
      float var5,
      float var6,
      int var7,
      int var8,
      int var9,
      int var10,
      int var11,
      int var12,
      int var13
   ) {
      this.extractor.blit(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13);
   }

   public void blit(
      RenderPipeline var1, Identifier var2, int var3, int var4, float var5, float var6, int var7, int var8, int var9, int var10, int var11, int var12
   ) {
      this.extractor.blit(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12);
   }

   public void blit(RenderPipeline var1, Identifier var2, int var3, int var4, float var5, float var6, int var7, int var8, int var9, int var10, int var11) {
      this.extractor.blit(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11);
   }

   public void renderItem(ItemStack var1, int var2, int var3) {
      this.extractor.item(var1, var2, var3);
   }

   public void renderFakeItem(ItemStack var1, int var2, int var3) {
      this.extractor.fakeItem(var1, var2, var3);
   }

   public void renderItemDecorations(Font var1, ItemStack var2, int var3, int var4) {
      this.extractor.itemDecorations(var1, var2, var3, var4);
   }

   public void setComponentTooltipForNextFrame(Font var1, List<Component> var2, int var3, int var4) {
      this.extractor.setComponentTooltipForNextFrame(var1, var2, var3, var4);
   }

   public void setTooltipForNextFrame(Font var1, List<FormattedCharSequence> var2, int var3, int var4) {
      this.extractor.setTooltipForNextFrame(var1, var2, var3, var4);
   }

   static {
      try {
         F_GRS = GuiGraphicsExtractor.class.getDeclaredField("guiRenderState");
         F_GRS.setAccessible(true);
         F_SS = GuiGraphicsExtractor.class.getDeclaredField("scissorStack");
         F_SS.setAccessible(true);
         GuiGraphics.ScissorStack.init(F_SS.getType());
      } catch (Throwable var1) {
         throw new RuntimeException(var1);
      }
   }

   public static final class ScissorStack {
      private static Method PUSH;
      private static Method POP;
      private static Method PEEK;
      private static Method CONTAINS;
      private final Object real;
      private final ArrayDeque<ScreenRectangle> local = new ArrayDeque<>();

      ScissorStack(Object var1) {
         this.real = var1;
      }

      static void init(Class<?> var0) {
         try {
            PUSH = var0.getMethod("push", ScreenRectangle.class);
            POP = var0.getMethod("pop");
            PEEK = var0.getMethod("peek");
            CONTAINS = var0.getMethod("containsPoint", int.class, int.class);
         } catch (Throwable var2) {
            throw new RuntimeException(var2);
         }
      }

      public ScreenRectangle push(ScreenRectangle var1) {
         try {
            PUSH.invoke(this.real, var1);
         } catch (Throwable var3) {
            throw new RuntimeException(var3);
         }

         this.local.push(var1);
         return var1;
      }

      public ScreenRectangle pop() {
         try {
            POP.invoke(this.real);
         } catch (Throwable var2) {
            throw new RuntimeException(var2);
         }

         return this.local.isEmpty() ? null : this.local.pop();
      }

      public ScreenRectangle peek() {
         try {
            return (ScreenRectangle)PEEK.invoke(this.real);
         } catch (Throwable var2) {
            throw new RuntimeException(var2);
         }
      }

      public boolean containsPoint(int var1, int var2) {
         try {
            return (Boolean)CONTAINS.invoke(this.real, var1, var2);
         } catch (Throwable var4) {
            throw new RuntimeException(var4);
         }
      }
   }
}
