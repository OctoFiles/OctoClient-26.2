package dev.octoclient.module.secret;

import dev.octoclient.util.KeyState;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.OctoClient;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;

/** Up-Down-Right-Left arrow combo: unlocks and opens the ??? menu, or locks and closes it again. */
public final class SecretTabUnlock {
   private static final int[] SEQUENCE = new int[]{265, 264, 262, 263};
   private static final int[] ARROW_KEYS = new int[]{265, 264, 263, 262};
   public static final int ACTION_NONE = 0;
   public static final int ACTION_OPEN = 1;
   public static final int ACTION_CLOSE = 2;
   private static boolean unlocked;
   private static final List<Runnable> unlockListeners = new CopyOnWriteArrayList<>();
   private static final boolean[] wasDown = new boolean[ARROW_KEYS.length];
   private static int sequenceIndex;
   private static long sequenceStartedAt;
   private static boolean listenersPending;
   private static int pendingAction = ACTION_NONE;

   private SecretTabUnlock() {
   }

   public static boolean isUnlocked() {
      return unlocked;
   }

   public static void unlock() {
      if (!unlocked) {
         unlocked = true;
         listenersPending = !unlockListeners.isEmpty();
      }
   }

   public static void lock() {
      if (unlocked) {
         unlocked = false;
         listenersPending = !unlockListeners.isEmpty();
      }
   }

   public static void onUnlockChanged(Runnable listener) {
      unlockListeners.add(listener);
   }

   /** Returns the menu action produced by the combo during this tick and clears it. */
   public static int consumeAction() {
      int action = pendingAction;
      pendingAction = ACTION_NONE;
      return action;
   }

   public static void tick(Minecraft client) {
      if (client.getWindow() != null) {
         try {
            runPendingListeners();
            boolean menuScreen = OctoClient.isRShiftMenuScreen(client.gui.screen());
            boolean canEnter = menuScreen || (client.player != null && client.gui.screen() == null);
            long now = System.currentTimeMillis();
            if (sequenceIndex > 0 && now - sequenceStartedAt > 3000L) {
               resetSequence();
            }

            for (int i = 0; i < ARROW_KEYS.length; i++) {
               boolean down = KeyState.isDown(ARROW_KEYS[i]);
               boolean pressed = down && !wasDown[i];
               wasDown[i] = down;
               if (pressed && canEnter) {
                  acceptKey(ARROW_KEYS[i], now);
               }
            }

            if (!canEnter) {
               resetSequence();
            }
         } catch (Throwable var7) {
            System.err.println("[OctoClient] ??? tab input failed: " + var7);
         }
      }
   }

   private static void runPendingListeners() {
      if (listenersPending) {
         listenersPending = false;

         for (Runnable listener : unlockListeners) {
            try {
               listener.run();
            } catch (Throwable var3) {
               System.err.println("[OctoClient] could not refresh after unlocking the ??? tab: " + var3);
            }
         }
      }
   }

   private static void acceptKey(int key, long now) {
      if (key == SEQUENCE[sequenceIndex]) {
         if (sequenceIndex == 0) {
            sequenceStartedAt = now;
         }

         sequenceIndex++;
         if (sequenceIndex == SEQUENCE.length) {
            resetSequence();
            if (!unlocked) {
               unlocked = true;
               listenersPending = !unlockListeners.isEmpty();
               pendingAction = ACTION_OPEN;
            } else {
               unlocked = false;
               listenersPending = !unlockListeners.isEmpty();
               pendingAction = ACTION_CLOSE;
            }
         }
      } else {
         sequenceIndex = key == SEQUENCE[0] ? 1 : 0;
         sequenceStartedAt = sequenceIndex == 1 ? now : 0L;
      }
   }

   private static void resetSequence() {
      sequenceIndex = 0;
      sequenceStartedAt = 0L;
   }
}
