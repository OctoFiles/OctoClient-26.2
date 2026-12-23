package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class AntiCrash extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting maxEntities = new NumberSetting("max-entities", "Entity count considered dangerous.", 1200.0, 200.0, 5000.0, 50.0);
   private final BooleanSetting checkPosition = new BooleanSetting("check-position", "Checks the player position for NaN or absurd values.", true);
   private final BooleanSetting warn = new BooleanSetting("warn", "Prints a warning into the action bar.", true);
   private String lastIssue = "";
   private int entities;
   private boolean warned;

   public AntiCrash() {
      super("AntiCrash", "Detects unusual data that could crash the client.", 'C');
      this.addSetting(this.maxEntities);
      this.addSetting(this.checkPosition);
      this.addSetting(this.warn);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         this.entities = 0;

         for (Entity ignored : client.level.entitiesForRendering()) {
            this.entities++;
         }

         String issue = "";
         if (this.checkPosition.isEnabled()) {
            double x = client.player.getX();
            double y = client.player.getY();
            double z = client.player.getZ();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7) {
               issue = "invalid position";
            }
         }

         if (issue.isEmpty() && this.entities > this.maxEntities.getInt()) {
            issue = "entity overload";
         }

         if (!issue.isEmpty() && !issue.equals(this.lastIssue) && this.warn.isEnabled()) {
            client.player.sendOverlayMessage(Component.literal("AntiCrash: " + issue));
            this.warned = true;
         }

         if (issue.isEmpty()) {
            this.warned = false;
         }

         this.lastIssue = issue;
      } else {
         this.lastIssue = "";
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         String text = "entities " + this.entities + (this.lastIssue.isEmpty() ? " · ok" : " · " + this.lastIssue);
         Viz.label(client.player.position().add(0.0, 2.2, 0.0), text, this.lastIssue.isEmpty() ? -11141291 : -48060);
      }
   }
}
