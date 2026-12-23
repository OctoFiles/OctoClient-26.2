package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class Hitbox extends Module {
   private static Hitbox instance;
   private final Hitbox.CategorySettings self = new Hitbox.CategorySettings("Self", -11141121);
   private final Hitbox.CategorySettings players = new Hitbox.CategorySettings("Players", -43691);
   private final Hitbox.CategorySettings mobs = new Hitbox.CategorySettings("Mobs", -21965);
   private final Hitbox.CategorySettings items = new Hitbox.CategorySettings("Items", -11141291);
   private final Hitbox.CategorySettings projectiles = new Hitbox.CategorySettings("Projectiles", -171);
   private final Hitbox.CategorySettings experienceOrbs = new Hitbox.CategorySettings("Experience Orbs", -11141206);

   public Hitbox() {
      super("Hitbox", "Draw configurable outlines around entity categories", ModuleCategory.SECRET, 'B');
      this.self.addTo(this);
      this.players.addTo(this);
      this.mobs.addTo(this);
      this.items.addTo(this);
      this.projectiles.addTo(this);
      this.experienceOrbs.addTo(this);
      instance = this;
   }

   public static void submitWorldHitboxes(Minecraft client) {
      Hitbox module = instance;
      if (module != null && module.isEnabled() && client.level != null && client.player != null) {
         for (Entity entity : client.level.entitiesForRendering()) {
            Hitbox.CategorySettings settings = module.settingsFor(entity, client.player);
            if (settings != null && settings.visible.isEnabled() && (entity == client.player || !entity.isInvisible())) {
               boolean targeted = settings.targetHighlight.isEnabled() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() == entity;
               int color = targeted ? settings.facingColor.getValue() : settings.color.getValue();
               Gizmos.cuboid(entity.getBoundingBox(), GizmoStyle.stroke(color, settings.lineWidth.getFloat()));
               if (settings.lookVector.isEnabled()) {
                  Vec3 start = entity.getEyePosition();
                  Vec3 end = start.add(entity.getLookAngle().scale(1.5));
                  Gizmos.line(start, end, settings.facingColor.getValue(), settings.lineWidth.getFloat());
               }
            }
         }
      }
   }

   private Hitbox.CategorySettings settingsFor(Entity entity, Player localPlayer) {
      if (entity == localPlayer) {
         return this.self;
      } else if (entity instanceof Player) {
         return this.players;
      } else if (entity instanceof ItemEntity) {
         return this.items;
      } else if (entity instanceof ExperienceOrb) {
         return this.experienceOrbs;
      } else if (entity instanceof Projectile) {
         return this.projectiles;
      } else {
         return entity instanceof LivingEntity ? this.mobs : null;
      }
   }

   private static final class CategorySettings {
      private final BooleanSetting visible;
      private final NumberSetting lineWidth;
      private final ColorSetting color;
      private final BooleanSetting targetHighlight;
      private final BooleanSetting lookVector;
      private final ColorSetting facingColor;

      private CategorySettings(String category, int defaultColor) {
         this.visible = new BooleanSetting(category + " Visible", "Render " + category.toLowerCase() + " hitboxes", false);
         this.lineWidth = new NumberSetting(category + " Line Width", "Hitbox line thickness", 1.5, 0.5, 5.0, 0.25);
         this.color = new ColorSetting(category + " Color", "Hitbox outline color", defaultColor);
         this.targetHighlight = new BooleanSetting(category + " Target Highlight", "Use the facing color when this entity is targeted", true);
         this.lookVector = new BooleanSetting(category + " Look Vector", "Draw the entity's facing direction", false);
         this.facingColor = new ColorSetting(category + " Facing Color", "Facing vector and target highlight color", -1);
      }

      private void addTo(Hitbox module) {
         module.addSetting(this.visible);
         module.addSetting(this.lineWidth);
         module.addSetting(this.color);
         module.addSetting(this.targetHighlight);
         module.addSetting(this.lookVector);
         module.addSetting(this.facingColor);
      }
   }
}
