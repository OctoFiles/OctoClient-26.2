package dev.beli.skylyrics.render;

import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class ScreenLayer {
   private static final Matrix4f viewProjection = new Matrix4f();
   private static final Vector4f clip = new Vector4f();
   private static final FrustumIntersection frustum = new FrustumIntersection();
   private static float pixelsPerUnit;
   private static float unitsAcross;
   private static float lookX;
   private static float lookY;
   private static float lookZ;
   private static float tanHalfH;
   private static float tanHalfV;
   private static boolean captured;
   private static Method irisInstance;
   private static Method irisShadersOn;
   private static boolean irisLookedUp;
   private static long frames;
   private static long shadersAskedFrame = -1L;
   private static long shadersAskedAt;
   private static boolean shadersAnswer;
   private static boolean shaderFlipped;
   private static final long SHADERS_KEEP_NS = 50000000L;

   private ScreenLayer() {
   }

   public static void capture(Matrix4fc view, Matrix4fc projection) {
      viewProjection.set(projection).mul(view);
      frustum.set(viewProjection);
      pixelsPerUnit = projection.m11();
      unitsAcross = projection.m00();
      lookX = -view.m02();
      lookY = -view.m12();
      lookZ = -view.m22();
      tanHalfH = 1.0F / projection.m00();
      tanHalfV = 1.0F / projection.m11();
      captured = true;
      frames++;
   }

   static SkyView lookInto(SkyView view) {
      return captured ? view.set(lookX, lookY, lookZ, tanHalfH, tanHalfV) : view.clear();
   }

   static long frames() {
      return frames;
   }

   static float tanHalfV() {
      return captured ? tanHalfV : 0.0F;
   }

   static float tanHalfH() {
      return captured ? tanHalfH : 0.0F;
   }

   public static boolean ready() {
      return captured;
   }

   public static boolean active(SkyLyricsConfig cfg) {
      if (Minecraft.getInstance().gui.hud.isHidden()) {
         return false;
      } else {
         boolean showUnderground = cfg.showUnderground && !cfg.hideInCaves;
         boolean rain = raining();
         boolean underground = (showUnderground || rain) && Visibility.underground(Minecraft.getInstance());
         return wanted(cfg.layer, cfg.seeThroughBlocks, shadersOn(), rain, underground, showUnderground);
      }
   }

   static boolean wanted(SkyLyricsConfig.Layer layer, boolean seeThrough, boolean shaders, boolean rain, boolean underground, boolean showUnderground) {
      if (layer == SkyLyricsConfig.Layer.SCREEN) {
         return true;
      } else {
         return switch (layer) {
            case SCREEN -> true;
            case WORLD -> false;
            case AUTO -> seeThrough || shaders || rain && !underground || underground && showUnderground;
         };
      }
   }

   static boolean raining() {
      ClientLevel level = Minecraft.getInstance().level;
      return level != null && raining(level.getRainLevel(1.0F), level.dimensionType().hasSkyLight(), level.dimensionType().hasCeiling());
   }

   static boolean raining(float rainLevel, boolean hasSkyLight, boolean hasCeiling) {
      return rainLevel > 0.0F && hasSkyLight && !hasCeiling;
   }

   public static Vector3f project(Vector3f offset, int width, int height) {
      clip.set(offset.x, offset.y, offset.z, 1.0F).mul(viewProjection);
      if (clip.w < 0.05F) {
         return null;
      } else {
         float x = (clip.x / clip.w * 0.5F + 0.5F) * (float)width;
         float y = (0.5F - clip.y / clip.w * 0.5F) * (float)height;
         return new Vector3f(x, y, (float)height * 0.5F * pixelsPerUnit / clip.w);
      }
   }

   static boolean inView(Vector3f centre, float halfW, float halfH, float margin) {
      if (!captured) {
         return false;
      } else {
         clip.set(centre.x, centre.y, centre.z, 1.0F).mul(viewProjection);
         if (clip.w < 0.05F) {
            return false;
         } else {
            float x = Math.abs(clip.x / clip.w) - halfW * unitsAcross / clip.w;
            float y = Math.abs(clip.y / clip.w) - halfH * pixelsPerUnit / clip.w;
            return x < 1.0F + 2.0F * margin && y < 1.0F + 2.0F * margin;
         }
      }
   }

   static boolean ballInView(Vector3f centre, float radius) {
      return captured && frustum.testSphere(centre.x, centre.y, centre.z, radius);
   }

   static boolean takeShaderFlip() {
      boolean flipped = shaderFlipped;
      shaderFlipped = false;
      return flipped;
   }

   public static boolean shadersOn() {
      long now = System.nanoTime();
      if (answerKept(shadersAskedFrame, frames, shadersAskedAt, now)) {
         return shadersAnswer;
      } else {
         boolean answer = askIris();
         if (shadersAskedFrame != -1L && answer != shadersAnswer) {
            shaderFlipped = true;
         }

         shadersAnswer = answer;
         shadersAskedFrame = frames;
         shadersAskedAt = now;
         return shadersAnswer;
      }
   }

   static boolean answerKept(long askedFrame, long frame, long askedAt, long now) {
      return askedFrame == frame && now - askedAt < 50000000L;
   }

   private static boolean askIris() {
      if (!irisLookedUp) {
         irisLookedUp = true;
         if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
               Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               irisInstance = api.getMethod("getInstance");
               irisShadersOn = api.getMethod("isShaderPackInUse");
            } catch (RuntimeException | LinkageError | ReflectiveOperationException var1) {
               SkyLyricsClient.LOG.warn("Couldn't reach the Iris API, assuming no shaders: {}", var1.toString());
               SkyLyricsClient.LOG.debug("Iris API lookup failed", var1);
            }
         }
      }

      return irisShadersOn == null ? false : askShaders(irisInstance, irisShadersOn, ex -> {
         irisShadersOn = null;
         SkyLyricsClient.LOG.warn("Iris's shader question failed, assuming no shaders from now on: {}", ex.toString());
         SkyLyricsClient.LOG.debug("Iris shader question failed", ex);
      });
   }

   static boolean askShaders(Method instance, Method inUse, Consumer<Throwable> failed) {
      try {
         return (Boolean)inUse.invoke(instance.invoke(null));
      } catch (LinkageError | Exception var4) {
         failed.accept((Throwable)(var4 instanceof InvocationTargetException && var4.getCause() != null ? var4.getCause() : var4));
         return false;
      }
   }
}
