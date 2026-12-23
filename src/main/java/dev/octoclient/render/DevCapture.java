package dev.octoclient.render;

import com.mojang.blaze3d.platform.Window;
import dev.octoclient.OctoClient;
import dev.octoclient.integration.oneconfig.MenuTab;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.mixin.PauseScreenDisconnectAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import java.nio.IntBuffer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;

public final class DevCapture {
   private static final String NAME = System.getProperty("octoclient.screenshot");
   private static final boolean ANY_SCREEN = Boolean.getBoolean("octoclient.screenshotAnyScreen");
   private static final boolean ONE_CONFIG_ONLY = Boolean.getBoolean("octoclient.captureOneConfig");
   private static final int DELAY = Integer.getInteger("octoclient.captureDelay", 90);
   private static final String OPEN_MODULE = System.getProperty("octoclient.openModule");
   private static boolean openedModule;
   private static final boolean THIRD_PERSON = Boolean.getBoolean("octoclient.thirdPerson");
   private static final boolean FRONT_VIEW = Boolean.getBoolean("octoclient.frontView");
   private static final boolean FACE_FORWARD = Boolean.getBoolean("octoclient.faceForward");
   private static int frames;
   private static boolean done;
   private static final boolean PAIR = Boolean.getBoolean("octoclient.pairShots");
   private static boolean secondShot;
   private static final int SERIES = Integer.getInteger("octoclient.series", 0);
   private static int shotIndex;
   private static final int GAP = Integer.getInteger("octoclient.seriesGap", 90);
   private static final int SWEEP_TAB_AT = Integer.getInteger("octoclient.sweepTabAt", 0);
   private static final String SWEEP_TAB = System.getProperty("octoclient.sweepTab");
   private static int sweepFrames;
   private static long lastShotNanos;
   private static final boolean ANIM_LOG = Boolean.getBoolean("octoclient.animLog");
   private static long lastFrameNanos;
   private static final boolean MENU_FPS_LOG = Boolean.getBoolean("octoclient.menuFpsLog");
   private static long menuFpsLastNanos;
   private static final boolean HUD_FPS_LOG = Boolean.getBoolean("octoclient.hudFpsLog");
   private static long hudFpsLastNanos;
   private static final boolean WING_TOGGLE = Boolean.getBoolean("octoclient.wingToggle");
   private static final boolean SHIELD_TOGGLE = Boolean.getBoolean("octoclient.shieldToggle");
   private static final int MONITOR = Integer.getInteger("octoclient.monitor", 0);
   private static boolean monitorApplied;
   private static final boolean CONFIRM_TEST = Boolean.getBoolean("octoclient.confirmTest");
   private static int confirmStep;
   private static int confirmFrames;
   private static boolean confirmDone;
   private static Button confirmButton;
   private static final boolean OPEN_SECRET = Boolean.getBoolean("octoclient.openSecret");
   private static boolean openedSecretMenu;
   private static boolean secretProbeDone;
   private static boolean openedSecretPage;

   public static boolean hideWings() {
      return WING_TOGGLE && (shotIndex & 1) == 1;
   }

   public static boolean hideShield() {
      return SHIELD_TOGGLE && (shotIndex & 1) == 1;
   }

   private DevCapture() {
   }

   private static void shoot(Minecraft minecraft, String name) {
      try {
         Screenshot.grab(
            minecraft.gameDirectory,
            name + ".png",
            minecraft.gameRenderer.mainRenderTarget(),
            1,
            message -> System.out.println("[confirmTest] shot: " + message.getString())
         );
      } catch (Throwable var3) {
         System.err.println("[confirmTest] shot failed: " + var3);
      }
   }

   private static String label(Button button) {
      return button == null ? "null" : button.getMessage().getString();
   }

   private static void confirmTest(Minecraft minecraft) {
      if (CONFIRM_TEST && !confirmDone) {
         if (++confirmFrames >= 60) {
            switch (confirmStep) {
               case 0:
                  if (minecraft.level == null || minecraft.gui.screen() != null) {
                     confirmFrames = 0;
                     return;
                  }

                  Module module = ModuleManager.get().byName("Confirm Disconnect").orElse(null);
                  if (module == null) {
                     System.out.println("[confirmTest] FAIL module 'Confirm Disconnect' not in catalog");
                     confirmDone = true;
                     return;
                  }

                  module.setEnabled(true);
                  System.out.println("[confirmTest] module found, enabled=" + module.isEnabled());
                  minecraft.gui.setScreen(new PauseScreen(true));
                  confirmStep = 1;
                  confirmFrames = 0;
                  break;
               case 1:
                  if (confirmFrames < 25) {
                     return;
                  }

                  if (!(minecraft.gui.screen() instanceof PauseScreen pause)) {
                     System.out.println("[confirmTest] FAIL no pause screen: " + minecraft.gui.screen());
                     confirmDone = true;
                     return;
                  }

                  confirmButton = ((PauseScreenDisconnectAccessor)pause).octoclient$disconnectButton();
                  System.out
                     .println(
                        "[confirmTest] step1 before press: label='" + label(confirmButton) + "' active=" + (confirmButton != null && confirmButton.active)
                     );
                  shoot(minecraft, "confirm-1-before");
                  if (confirmButton == null) {
                     System.out.println("[confirmTest] FAIL leave button is null");
                     confirmDone = true;
                     return;
                  }

                  confirmButton.onPress(null);
                  System.out
                     .println(
                        "[confirmTest] step1 after press: label='"
                           + label(confirmButton)
                           + "' active="
                           + confirmButton.active
                           + " stillPaused="
                           + (minecraft.gui.screen() instanceof PauseScreen)
                           + " levelNull="
                           + (minecraft.level == null)
                     );
                  confirmStep = 2;
                  confirmFrames = 0;
                  break;
               case 2:
                  if (confirmFrames < 3) {
                     return;
                  }

                  shoot(minecraft, "confirm-2-armed");
                  confirmButton.onPress(null);
                  System.out
                     .println(
                        "[confirmTest] step2 after press: stillPaused="
                           + (minecraft.gui.screen() instanceof PauseScreen)
                           + " levelNull="
                           + (minecraft.level == null)
                           + " screen="
                           + (minecraft.gui.screen() == null ? "null" : minecraft.gui.screen().getClass().getSimpleName())
                     );
                  confirmStep = 3;
                  confirmFrames = 0;
                  break;
               case 3:
                  if (confirmFrames < 40) {
                     return;
                  }

                  System.out
                     .println(
                        "[confirmTest] final: levelNull="
                           + (minecraft.level == null)
                           + " screen="
                           + (minecraft.gui.screen() == null ? "null" : minecraft.gui.screen().getClass().getSimpleName())
                     );
                  shoot(minecraft, "confirm-3-after");
                  confirmDone = true;
                  break;
               default:
                  confirmDone = true;
            }
         }
      }
   }

   private static void placeWindow(Minecraft minecraft) {
      if (MONITOR > 0 && !monitorApplied) {
         Window window = minecraft.getWindow();
         PointerBuffer monitors = GLFW.glfwGetMonitors();
         if (window != null && monitors != null && monitors.limit() >= MONITOR) {
            long target = monitors.get(MONITOR - 1);
            IntBuffer x = BufferUtils.createIntBuffer(1);
            IntBuffer y = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetMonitorPos(target, x, y);
            GLFW.glfwSetWindowPos(window.handle(), x.get(0), y.get(0));
            GLFW.glfwFocusWindow(window.handle());
            monitorApplied = true;
         }
      }
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      placeWindow(minecraft);
      confirmTest(minecraft);
      if (OPEN_SECRET) {
         Screen probe = minecraft.gui.screen();
         if (!openedSecretMenu && probe instanceof TitleScreen) {
            minecraft.setScreenAndShow(new OctoMenuScreen(probe));
            openedSecretMenu = true;
            OctoMenuState.openSecret();
            System.out.println("[OctoClient] openSecret: page=" + OctoMenuState.INSTANCE.getPage());
         }
      }
      if (HUD_FPS_LOG) {
         long t = System.nanoTime();
         boolean hudOn = OctoClient.hudBlinkVisible();
         if (hudFpsLastNanos != 0L) {
            System.out.println("HUDFRAME " + (hudOn ? 1 : 0) + " " + (t - hudFpsLastNanos) / 1000L);
         }

         hudFpsLastNanos = t;
      }

      if (MENU_FPS_LOG) {
         long t = System.nanoTime();
         boolean open = minecraft.gui.screen() instanceof OctoMenuScreen;
         if (menuFpsLastNanos != 0L) {
            System.out.println("MENUFRAME " + (open ? 1 : 0) + " " + (t - menuFpsLastNanos) / 1000L);
         }

         menuFpsLastNanos = t;
      }

      if (ANIM_LOG && minecraft.gui.screen() != null && minecraft.level == null) {
         long t = System.nanoTime();
         if (lastFrameNanos != 0L) {
            System.out.println("ANIMFRAME " + (t - lastFrameNanos) / 1000L);
         }

         lastFrameNanos = t;
      }

      if (NAME != null && !NAME.isEmpty() && !done) {
         if (SWEEP_TAB != null && !SWEEP_TAB.isEmpty() && minecraft.level == null && minecraft.gui.screen() != null && ++sweepFrames == SWEEP_TAB_AT) {
            for (MenuTab tab : MenuTab.values()) {
               if (tab.name().equalsIgnoreCase(SWEEP_TAB)) {
                  OctoMenuState.openTab(tab);
                  System.out.println("[OctoClient] sweep: switched to " + tab.name());
                  break;
               }
            }
         }

         if (THIRD_PERSON && minecraft.level != null && minecraft.gui.screen() == null) {
            boolean front = FRONT_VIEW || secondShot;
            CameraType wanted = front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK;
            if (minecraft.options.getCameraType() != wanted) {
               minecraft.options.setCameraType(wanted);
            }
         }

         if (FACE_FORWARD && minecraft.player != null) {
            minecraft.player.setYRot(0.0F);
            minecraft.player.setYHeadRot(0.0F);
            minecraft.player.setYBodyRot(0.0F);
         }

         if (frames == 1 && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand("time set noon");
            minecraft.player.connection.sendCommand("weather clear");
            String position = System.getProperty("octoclient.capturePos");
            if (position != null && !position.isEmpty()) {
               minecraft.player.connection.sendCommand("tp @s " + position);
            }

            String extra = System.getProperty("octoclient.captureCommand");
            if (extra != null && !extra.isEmpty()) {
               for (String command : extra.split(";")) {
                  if (!command.isBlank()) {
                     minecraft.player.connection.sendCommand(command.trim());
                  }
               }
            }
         }

         Screen screen = minecraft.gui.screen();
         if (!ANY_SCREEN && screen == null) {
            frames = 0;
         } else {
            if (ONE_CONFIG_ONLY && screen != null) {
               String screenName = screen.getClass().getName();
               if (screenName.contains("LoadingOverlay") || screenName.endsWith("TitleScreen")) {
                  frames = 0;
                  return;
               }
            }

            if (ANY_SCREEN && (minecraft.level == null || minecraft.gui.screen() != null)) {
               frames = 0;
            } else if (OPEN_MODULE != null && !OPEN_MODULE.isEmpty() && !openedModule && screen instanceof OctoMenuScreen) {
               OctoMenuState.openModuleSettings(OPEN_MODULE);
               openedModule = true;
               frames = 0;
            } else if (++frames >= DELAY) {
               long now = System.nanoTime();
               long sinceShot = lastShotNanos == 0L ? 0L : (now - lastShotNanos) / 1000000L;
               lastShotNanos = now;
               String shotName = (secondShot ? NAME + "-front" : NAME) + (SERIES > 0 ? "-s" + shotIndex : "");
               done = true;
               System.out
                  .println(
                     "[OctoClient] capture camera="
                        + minecraft.options.getCameraType()
                        + " frontView="
                        + FRONT_VIEW
                        + " thirdPerson="
                        + THIRD_PERSON
                        + " name="
                        + shotName
                        + " since="
                        + sinceShot
                        + "ms enabled="
                        + ModuleManager.get().getByCategory(ModuleCategory.COSMETICS).stream().filter(Module::isEnabled).map(Module::getName).toList()
                        + " "
                        + CosmeticLayers.capeDebug()
                  );

               try {
                  Screenshot.grab(
                     minecraft.gameDirectory,
                     shotName + ".png",
                     minecraft.gameRenderer.mainRenderTarget(),
                     1,
                     message -> System.out.println("[OctoClient] capture: " + message.getString())
                  );
               } catch (Throwable var8) {
                  System.err.println("[OctoClient] capture failed: " + var8);
               }

               if (PAIR && !secondShot) {
                  secondShot = true;
                  done = false;
                  frames = 0;
               } else if (SERIES > 0 && ++shotIndex < SERIES) {
                  done = false;
                  frames = Math.max(0, DELAY - GAP);
               }
            }
         }
      }
   }
}
