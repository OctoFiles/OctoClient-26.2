package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

public class HideScoreboard extends Module {
   private Objective savedObjective = null;

   public HideScoreboard() {
      super(GlazedAddon.CATEGORY, "hide-scoreboard", "Hides the sidebar scoreboard.");
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.level != null) {
         Scoreboard scoreboard = this.mc.level.getScoreboard();
         Objective current = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
         if (current != null) {
            if (this.savedObjective == null) {
               this.savedObjective = current;
            }

            scoreboard.setDisplayObjective(DisplaySlot.SIDEBAR, null);
         }
      }
   }

   @Override
   public void onDeactivate() {
      if (this.mc.level != null && this.savedObjective != null) {
         this.mc.level.getScoreboard().setDisplayObjective(DisplaySlot.SIDEBAR, this.savedObjective);
         this.savedObjective = null;
      }
   }
}
