package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class Tracers extends Module {
   private static Tracers instance;
   private final ModeSetting entities = new ModeSetting("entities", "Which entities to draw lines to.", "Players", List.of("Players", "Mobs", "All"));
   private final BooleanSetting ignoreSelf = new BooleanSetting("ignore-self", "Ignores your own player.", false);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Ignores friends.", false);
   private final BooleanSetting showInvisible = new BooleanSetting("show-invisible", "Draws lines to invisible entities.", true);
   private final ModeSetting target = new ModeSetting("target", "The part of the entity the line points at.", "Body", List.of("Body", "Head"));
   private final NumberSetting maxDistance = new NumberSetting("max-distance", "The maximum distance to draw lines.", 256.0, 0.0, 512.0, 8.0);
   private final ColorSetting playersColors = new ColorSetting("players-colors", "The color for players.", 2144193997);
   private final ColorSetting animalsColor = new ColorSetting("animals-color", "The color for animals.", 2140274577);
   private final ColorSetting monstersColor = new ColorSetting("monsters-color", "The color for monsters.", 2147455377);
   private final ColorSetting miscColor = new ColorSetting("misc-color", "The color for everything else.", 2140246417);

   public Tracers() {
      super("Tracers", "Draws lines to entities.", 'T');
      this.addSetting(this.entities);
      this.addSetting(this.ignoreSelf);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.showInvisible);
      this.addSetting(this.target);
      this.addSetting(this.maxDistance);
      this.addSetting(this.playersColors);
      this.addSetting(this.animalsColor);
      this.addSetting(this.monstersColor);
      this.addSetting(this.miscColor);
      instance = this;
   }

   public static void submitTracers(Minecraft client) {
      Tracers module = instance;
      if (module != null && module.isEnabled() && client.level != null && client.player != null) {
         Vec3 start = client.player.getEyePosition();
         double max = module.maxDistance.getValue();

         for (Entity entity : client.level.entitiesForRendering()) {
            if ((entity != client.player || !module.ignoreSelf.isEnabled())
               && entity != client.player
               && entity.isAlive()
               && (module.showInvisible.isEnabled() || !entity.isInvisible())) {
               double distance = client.player.distanceToSqr(entity);
               if (!(distance > max * max)) {
                  int color = module.colorFor(entity);
                  if (color != 0) {
                     Vec3 end = module.target.getValue().equals("Head")
                        ? new Vec3(entity.getX(), entity.getY() + (double)entity.getBbHeight() - 0.2, entity.getZ())
                        : entity.getBoundingBox().getCenter();
                     Gizmos.line(start, end, color, 1.2F);
                  }
               }
            }
         }
      }
   }

   private int colorFor(Entity entity) {
      if (entity instanceof Player player) {
         if (this.ignoreFriends.isEnabled() && Friends.isFriend(player.getName().getString())) {
            return 0;
         } else {
            return this.entities.getValue().equals("Mobs") ? 0 : this.playersColors.getValue();
         }
      } else if (this.entities.getValue().equals("Players")) {
         return 0;
      } else if (entity instanceof ItemEntity) {
         return 0;
      } else if (entity instanceof Enemy) {
         return this.monstersColor.getValue();
      } else if (entity instanceof Animal) {
         return this.animalsColor.getValue();
      } else {
         return !(entity instanceof LivingEntity) && !(entity instanceof Mob) ? this.miscColor.getValue() : this.miscColor.getValue();
      }
   }
}
