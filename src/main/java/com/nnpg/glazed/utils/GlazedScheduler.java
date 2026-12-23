package com.nnpg.glazed.utils;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

public final class GlazedScheduler {
   private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(runnable -> {
      Thread thread = new Thread(runnable, "Glazed-Scheduler");
      thread.setDaemon(true);
      return thread;
   });

   private GlazedScheduler() {
   }

   public static void schedule(Runnable task, long delay, TimeUnit unit) {
      SCHEDULER.schedule(() -> Minecraft.getInstance().execute(task), delay, unit);
   }

   public static void scheduleSeconds(Runnable task, long seconds) {
      schedule(task, seconds, TimeUnit.SECONDS);
   }
}
