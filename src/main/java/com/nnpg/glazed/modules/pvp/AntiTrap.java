package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.entity.EntityAddedEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

public class AntiTrap extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> removeExisting = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("remove-existing")
            .description("Remove existing trap entities when enabled.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> preventSpawn = this.sgGeneral
      .add(new BoolSetting.Builder().name("prevent-spawn").description("Prevent new trap entities from spawning.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> armorStands = this.sgGeneral
      .add(new BoolSetting.Builder().name("armor-stands").description("Target armor stands.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> chestMinecarts = this.sgGeneral
      .add(new BoolSetting.Builder().name("chest-minecarts").description("Target chest minecarts.").defaultValue(Boolean.valueOf(true)).build());

   public AntiTrap() {
      super(GlazedAddon.pvp, "anti-trap", "Allows you to escape from armor stands and chest minecarts.");
   }

   @Override
   public void onActivate() {
      if (this.removeExisting.get()) {
         this.removeTrapEntities();
      }
   }

   @EventHandler
   private void onEntityAdded(EntityAddedEvent event) {
      if (this.preventSpawn.get()) {
         Entity entity = event.entity;
         if (this.isTrapEntity(entity)) {
            entity.discard();
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.level != null) {
         if (this.mc.player.tickCount % 20 == 0) {
            List<Entity> toRemove = new ArrayList<>();

            for (Entity entity : this.mc.level.entitiesForRendering()) {
               if (this.isTrapEntity(entity)) {
                  toRemove.add(entity);
               }
            }

            for (Entity entityx : toRemove) {
               entityx.discard();
            }
         }
      }
   }

   private void removeTrapEntities() {
      if (this.mc.level != null) {
         List<Entity> trapEntities = new ArrayList<>();

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (this.isTrapEntity(entity)) {
               trapEntities.add(entity);
            }
         }

         for (Entity entityx : trapEntities) {
            entityx.discard();
         }

         if (!trapEntities.isEmpty() && this.notifications.get()) {
            this.info("Removed %d trap entities", new Object[]{trapEntities.size()});
         }
      }
   }

   private boolean isTrapEntity(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         EntityType<?> type = entity.getType();
         return this.armorStands.get() && type == EntityTypes.ARMOR_STAND ? true : this.chestMinecarts.get() && type == EntityTypes.CHEST_MINECART;
      }
   }
}
