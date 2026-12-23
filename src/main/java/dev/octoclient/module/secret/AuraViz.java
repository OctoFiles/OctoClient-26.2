package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AuraViz {
   private static final float LINE = 1.5F;
   private static final int CRYSTAL = -9443073;
   private static final int BASE = -11141291;
   private static final int ANCHOR = -21965;
   private static final int CHARGE = -8107;
   private static final int TARGET = -52395;
   private static final int GAP = -43691;
   private static final int TRAP = -5085441;
   private static final int SELF = -26052;
   private static final Map<Integer, Boolean> TOTEM_STATE = new HashMap<>();

   private AuraViz() {
   }

   public static void submit(Minecraft client) {
      if (client.level != null && client.player != null && client.gui.screen() == null) {
         ModuleManager modules = ModuleManager.get();
         safely(() -> crystalAura(client, modules));
         safely(() -> autoCrystal(client, modules));
         safely(() -> crystalPlace(client, modules));
         safely(() -> crystalBreak(client, modules));
         safely(() -> crystalOptimizer(client, modules));
         safely(() -> crystalPrediction(client, modules));
         safely(() -> crystalDamage(client, modules));
         safely(() -> crystalTarget(client, modules));
         safely(() -> crystalRange(client, modules));
         safely(() -> crystalRotation(client, modules));
         safely(() -> crystalSurround(client, modules));
         safely(() -> crystalAntiTotem(client, modules));
         safely(() -> crystalTrap(client, modules));
         safely(() -> crystalSwitch(client, modules));
         safely(() -> crystalMacro(client, modules));
         safely(() -> anchorAura(client, modules));
         safely(() -> autoAnchor(client, modules));
         safely(() -> anchorPlace(client, modules));
         safely(() -> anchorCharge(client, modules));
         safely(() -> anchorExplode(client, modules));
         safely(() -> anchorPrediction(client, modules));
         safely(() -> anchorDamage(client, modules));
         safely(() -> anchorTarget(client, modules));
         safely(() -> anchorSwitch(client, modules));
         safely(() -> anchorMacro(client, modules));
         safely(() -> multiAura(client, modules));
      }
   }

   private static void safely(Runnable overlay) {
      try {
         overlay.run();
      } catch (RuntimeException var2) {
      }
   }

   private static void crystalAura(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalAura");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "place-range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            double minDamage = num(module, "min-damage", 6.0);
            double maxSelf = num(module, "max-self-damage", 8.0);
            outlineTarget(target);
            if (flag(module, "place", true)) {
               double range = CrystalRange.placeRange(num(module, "place-range", 4.5));
               BlockPos base = CrystalUtil.bestBase(client, target, range, minDamage, maxSelf, predict);
               if (base != null) {
                  drawBase(target, base, predict);
               }
            }

            if (flag(module, "break", true)) {
               double range = CrystalRange.breakRange(num(module, "break-range", 4.5));
               EndCrystal crystal = CrystalUtil.bestCrystal(client, target, range, minDamage, maxSelf, predict);
               if (crystal != null) {
                  drawCrystal(target, crystal, predict);
               }
            }
         }
      }
   }

   private static void autoCrystal(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AutoCrystal");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "place-range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);
            if (flag(module, "place", true)) {
               BlockPos base = CrystalUtil.bestBase(
                  client,
                  target,
                  CrystalRange.placeRange(num(module, "place-range", 4.5)),
                  num(module, "min-damage", 6.0),
                  num(module, "max-self-damage", 8.0),
                  predict
               );
               if (base != null) {
                  drawBase(target, base, predict);
               }
            }

            if (flag(module, "break", true)) {
               EndCrystal crystal = CrystalUtil.bestCrystal(
                  client,
                  target,
                  CrystalRange.breakRange(num(module, "break-range", 4.5)),
                  num(module, "min-damage", 6.0),
                  num(module, "max-self-damage", 8.0),
                  predict
               );
               if (crystal != null) {
                  drawCrystal(target, crystal, predict);
               }
            }
         }
      }
   }

   private static void crystalPlace(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalPlace");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "place-range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);

            for (BlockPos base : bases(
               client,
               target,
               CrystalRange.placeRange(num(module, "place-range", 4.5)),
               num(module, "min-damage", 6.0),
               num(module, "max-self-damage", 8.0),
               predict,
               8
            )) {
               drawBase(target, base, predict);
            }
         }
      }
   }

   private static void crystalBreak(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalBreak");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "break-range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);

            for (EndCrystal crystal : CrystalUtil.crystals(client, CrystalRange.breakRange(num(module, "break-range", 4.5)))) {
               drawCrystal(target, crystal, predict);
            }
         }
      }
   }

   private static void crystalOptimizer(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalOptimizer");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            double minDamage = num(module, "min-damage", 6.0);
            double maxSelf = num(module, "max-self-damage", 8.0);
            outlineTarget(target);
            List<AuraViz.Candidate> ranked = new ArrayList<>();

            for (BlockPos base : bases(client, target, num(module, "range", 4.5), minDamage, maxSelf, predict, 8)) {
               ranked.add(
                  new AuraViz.Candidate(
                     Vec3.atCenterOf(base.above()),
                     CrystalUtil.damageTo(target, Vec3.atCenterOf(base.above()), predict),
                     CrystalUtil.selfDamage(client, Vec3.atCenterOf(base.above()))
                  )
               );
            }

            for (EndCrystal crystal : CrystalUtil.crystals(client, num(module, "range", 4.5))) {
               ranked.add(
                  new AuraViz.Candidate(
                     crystal.position(), CrystalUtil.damageTo(target, crystal.position(), predict), CrystalUtil.selfDamage(client, crystal.position())
                  )
               );
            }

            ranked.removeIf(candidatex -> candidatex.damage() < minDamage || candidatex.self() > maxSelf);
            ranked.sort(Comparator.comparingDouble(AuraViz.Candidate::damage).reversed());
            int rank = 0;

            for (AuraViz.Candidate candidate : ranked) {
               if (rank >= 3) {
                  break;
               }

               rank++;
               Gizmos.cuboid(
                  new AABB(
                     candidate.pos().x - 0.5,
                     candidate.pos().y - 0.5,
                     candidate.pos().z - 0.5,
                     candidate.pos().x + 0.5,
                     candidate.pos().y + 0.5,
                     candidate.pos().z + 0.5
                  ),
                  GizmoStyle.strokeAndFill(-9443073, 1.5F, fill(-9443073, 40))
               );
               label(
                  candidate.pos().add(0.0, 0.9, 0.0),
                  "#" + rank + " " + fmt(candidate.damage()) + " (-" + fmt(candidate.self()) + ")",
                  rank == 1 ? -11141291 : -9443073
               );
            }
         }
      }
   }

   private static void crystalPrediction(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalPrediction");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int ticks = (int)num(module, "predict-ticks", 4.0);
            Vec3 predicted = AuraUtil.predicted(target, ticks);
            Vec3 offset = predicted.subtract(target.position());
            AABB ghost = target.getBoundingBox().move(offset);
            Gizmos.cuboid(ghost, GizmoStyle.strokeAndFill(-5085441, 1.5F, fill(-5085441, 35)));
            Gizmos.line(target.getBoundingBox().getCenter(), ghost.getCenter(), -5085441, 1.5F);
            label(ghost.getCenter().add(0.0, 1.0, 0.0), "target +" + ticks + "t", -5085441);
            BlockPos predictedBase = nearestBase(client, BlockPos.containing(predicted), num(module, "range", 4.5));
            if (predictedBase != null) {
               Gizmos.cuboid(predictedBase.above(), GizmoStyle.stroke(-9443073, 1.5F));
               label(Vec3.atCenterOf(predictedBase.above()).add(0.0, 0.9, 0.0), "predicted", -9443073);
            }
         }
      }
   }

   private static void crystalDamage(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalDamage");
      if (module != null) {
         double range = num(module, "range", 4.5);
         List<LivingEntity> targets = AuraUtil.targets(
            client, range, mode(module, "targets", "Players"), flag(module, "ignore-friends", true), flag(module, "ignore-creative", true)
         );
         if (!targets.isEmpty()) {
            int predict = (int)num(module, "predict-ticks", 0.0);

            for (LivingEntity target : targets) {
               double bestCrystal = 0.0;

               for (EndCrystal crystal : CrystalUtil.crystals(client, range)) {
                  bestCrystal = Math.max(bestCrystal, CrystalUtil.damageTo(target, crystal.position(), predict));
               }

               double bestBase = 0.0;
               BlockPos base = CrystalUtil.bestBase(client, target, range, 0.0, 100.0, predict);
               if (base != null) {
                  bestBase = CrystalUtil.damageTo(target, Vec3.atCenterOf(base.above()), predict);
               }

               if (!(bestCrystal <= 0.0) || !(bestBase <= 0.0)) {
                  Gizmos.cuboid(target.getBoundingBox().inflate(0.08), GizmoStyle.stroke(-52395, 1.5F));
                  label(
                     target.getBoundingBox().getCenter().add(0.0, 1.2, 0.0),
                     "C " + fmt(bestCrystal) + " | B " + fmt(bestBase),
                     bestCrystal > 0.0 ? -9443073 : -11141291
                  );
               }
            }

            label(client.player.position().add(0.0, 2.3, 0.0), "self " + fmt(selfCrystalDamage(client, range)), -26052);
         }
      }
   }

   private static void crystalTarget(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalTarget");
      if (module != null) {
         LivingEntity target = CrystalTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(
               client,
               num(module, "range", 8.0),
               mode(module, "targets", "Players"),
               flag(module, "ignore-friends", true),
               flag(module, "ignore-creative", true)
            );
         }

         if (target != null) {
            Gizmos.cuboid(target.getBoundingBox().inflate(0.1), GizmoStyle.stroke(-52395, 2.0F));
            label(target.getBoundingBox().getCenter().add(0.0, 1.5, 0.0), "TARGET " + fmt((double)target.getHealth()), -52395);
         }
      }
   }

   private static void crystalRange(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalRange");
      if (module != null) {
         Vec3 eye = client.player.getEyePosition();
         double place = CrystalRange.placeRange(4.5);
         double breakRange = CrystalRange.breakRange(4.5);
         Gizmos.circle(client.player.position(), (float)place, GizmoStyle.stroke(-11141291, 1.0F));
         Gizmos.circle(client.player.position(), (float)breakRange, GizmoStyle.stroke(-9443073, 1.0F));
         List<EndCrystal> crystals = CrystalUtil.crystals(client, Math.max(place, breakRange) + 4.0);
         if (!crystals.isEmpty()) {
            EndCrystal crystal = crystals.getFirst();
            Gizmos.line(eye, crystal.position(), -9443073, 1.5F);
            label(crystal.position().add(0.0, 0.7, 0.0), "crystal " + fmt((double)client.player.distanceTo(crystal)), -9443073);
         }

         LivingEntity target = CrystalTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, breakRange + 4.0, "Players", true, true);
         }

         if (target != null) {
            Vec3 center = target.getBoundingBox().getCenter();
            Gizmos.line(eye, center, -52395, 1.5F);
            label(center.add(0.0, 1.1, 0.0), "target " + fmt((double)client.player.distanceTo(target)), -52395);
         }

         label(client.player.position().add(0.0, 2.1, 0.0), "place " + fmt(place) + " / break " + fmt(breakRange), -11141291);
      }
   }

   private static void crystalRotation(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalRotation");
      if (module != null) {
         if (!flag(module, "only-aura", false) || ModuleManager.get().byName("CrystalAura").map(Module::isEnabled).orElse(false)) {
            double range = num(module, "range", 6.0);
            Vec3 eye = client.player.getEyePosition();
            List<EndCrystal> crystals = CrystalUtil.crystals(client, range);
            Vec3 aim = null;
            if (!crystals.isEmpty()) {
               aim = crystals.getFirst().position().add(0.0, 0.5, 0.0);
            } else {
               LivingEntity target = CrystalTarget.lockedTarget(client);
               if (target == null) {
                  target = AuraUtil.target(client, range, "Players", true, true);
               }

               if (target != null) {
                  BlockPos base = CrystalUtil.bestBase(client, target, range, 0.0, 100.0, 0);
                  aim = base != null ? Vec3.atCenterOf(base.above()) : target.getBoundingBox().getCenter();
               }
            }

            if (aim != null) {
               Gizmos.arrow(eye, aim, -8107, 2.0F);
               label(aim.add(0.0, 0.8, 0.0), "aim", -8107);
            }
         }
      }
   }

   private static void crystalSurround(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalSurround");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 5.0));
         if (target != null && client.level != null) {
            outlineTarget(target);
            BlockPos feet = target.blockPosition();
            int[][] offsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            int gaps = 0;
            int covered = 0;

            for (int[] offset : offsets) {
               for (int dy = 0; dy <= 1; dy++) {
                  BlockPos pos = feet.offset(offset[0], dy, offset[1]);
                  BlockState state = client.level.getBlockState(pos);
                  if (!state.isAir() && !state.canBeReplaced()) {
                     if (CrystalUtil.isBase(state)) {
                        Gizmos.cuboid(pos, GizmoStyle.stroke(-11141291, 1.0F));
                        covered++;
                     }
                     break;
                  }

                  if (dy == 1) {
                     Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(-43691, 1.0F, fill(-43691, 35)));
                     gaps++;
                  }
               }
            }

            label(Vec3.atCenterOf(feet).add(0.0, 2.4, 0.0), "gaps " + gaps + " | covered " + covered, gaps > 0 ? -43691 : -11141291);
         }
      }
   }

   private static void crystalAntiTotem(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalAntiTotem");
      if (module != null) {
         double range = num(module, "range", 6.0);

         for (LivingEntity target : AuraUtil.targets(
            client, range, mode(module, "targets", "Players"), flag(module, "ignore-friends", true), flag(module, "ignore-creative", true)
         )) {
            boolean totem = hasTotem(target);
            Boolean before = TOTEM_STATE.put(target.getId(), totem);
            Vec3 above = target.getBoundingBox().getCenter().add(0.0, 1.4, 0.0);
            if (Boolean.TRUE.equals(before) && !totem) {
               label(above, "TOTEM POPPED", -52395);
            } else if (!totem) {
               label(above, "no totem", -26052);
            } else {
               label(above, "totem", -11141291);
            }
         }
      }
   }

   private static void crystalTrap(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalTrap");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 5.0));
         if (target != null && client.level != null) {
            outlineTarget(target);
            BlockPos feet = target.blockPosition();
            int shown = 0;

            for (BlockPos pos : BlockPos.betweenClosed(feet.getX() - 2, feet.getY() + 2, feet.getZ() - 2, feet.getX() + 2, feet.getY() + 4, feet.getZ() + 2)) {
               BlockState state = client.level.getBlockState(pos);
               if (!state.isAir() && !state.canBeReplaced()) {
                  Gizmos.cuboid(pos, GizmoStyle.stroke(-5085441, 1.0F));
                  if (++shown >= 12) {
                     break;
                  }
               }
            }

            AnchorUtil.Spot spot = AnchorUtil.trapSpot(client, target, num(module, "range", 5.0));
            if (spot != null) {
               Gizmos.cuboid(spot.pos(), GizmoStyle.strokeAndFill(-5085441, 1.5F, fill(-5085441, 40)));
               label(Vec3.atCenterOf(spot.pos()).add(0.0, 0.8, 0.0), "trap spot", -5085441);
            }
         }
      }
   }

   private static void crystalSwitch(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalSwitch");
      if (module != null) {
         String mode = mode(module, "mode", "Auto");
         double range = num(module, "range", 5.0);
         LivingEntity target = CrystalTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, 8.0, "Players", true, true);
         }

         if (target != null || !flag(module, "target-only", true)) {
            if (target != null) {
               outlineTarget(target);
            }

            BlockPos base = null;
            String wanted;
            if (mode.equals("Crystal")) {
               wanted = "crystal";
               base = target != null ? CrystalUtil.bestBase(client, target, range, 0.0, 20.0, 0) : null;
            } else if (mode.equals("Obsidian")) {
               wanted = "obsidian";
            } else {
               base = target != null ? CrystalUtil.bestBase(client, target, range, 0.0, 20.0, 0) : null;
               wanted = base != null ? "crystal" : "obsidian";
            }

            if (base != null) {
               Gizmos.cuboid(base, GizmoStyle.stroke(-11141291, 1.5F));
               Gizmos.cuboid(base.above(), GizmoStyle.strokeAndFill(-9443073, 1.5F, fill(-9443073, 30)));
            }

            label(client.player.position().add(0.0, 2.0, 0.0), "switch: " + wanted, -11141291);
         }
      }
   }

   private static void crystalMacro(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "CrystalMacro");
      if (module != null && client.level != null) {
         if (client.hitResult instanceof BlockHitResult hit) {
            BlockPos var8 = hit.getBlockPos();
            if (CrystalUtil.isBase(client.level.getBlockState(var8))) {
               Gizmos.cuboid(var8, GizmoStyle.stroke(-11141291, 1.5F));
               AABB area = new AABB(
                  (double)var8.getX(),
                  (double)(var8.getY() + 1),
                  (double)var8.getZ(),
                  (double)(var8.getX() + 1),
                  (double)(var8.getY() + 2),
                  (double)(var8.getZ() + 1)
               );
               List<EndCrystal> crystals = client.level.getEntitiesOfClass(EndCrystal.class, area);
               if (!crystals.isEmpty()) {
                  EndCrystal crystal = crystals.getFirst();
                  Gizmos.cuboid(crystal.getBoundingBox(), GizmoStyle.stroke(-52395, 1.5F));
                  label(crystal.position().add(0.0, 1.2, 0.0), "macro: break (-" + fmt(CrystalUtil.selfDamage(client, crystal.position())) + ")", -52395);
               } else {
                  Gizmos.cuboid(var8.above(), GizmoStyle.strokeAndFill(-9443073, 1.5F, fill(-9443073, 35)));
                  label(Vec3.atCenterOf(var8.above()).add(0.0, 0.9, 0.0), "macro: place", -9443073);
               }
            }
         }
      }
   }

   private static void anchorAura(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorAura");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            double minDamage = num(module, "min-damage", 6.0);
            double maxSelf = num(module, "max-self-damage", 8.0);
            double range = num(module, "range", 4.5);
            outlineTarget(target);
            if (flag(module, "place", true)) {
               AnchorUtil.Spot spot = AnchorUtil.findSpot(client, target, range, minDamage, maxSelf, predict);
               if (spot != null) {
                  drawAnchorSpot(target, spot.pos(), predict);
               }
            }

            if (flag(module, "charge", true)) {
               BlockPos uncharged = AnchorUtil.bestUncharged(client, target, range);
               if (uncharged != null) {
                  Gizmos.cuboid(uncharged, GizmoStyle.stroke(-8107, 1.5F));
                  label(Vec3.atCenterOf(uncharged).add(0.0, 0.9, 0.0), "glowstone", -8107);
               }
            }

            if (flag(module, "explode", true)) {
               BlockPos charged = AnchorUtil.bestCharged(client, target, range, minDamage, maxSelf, predict);
               if (charged != null) {
                  Gizmos.cuboid(charged, GizmoStyle.strokeAndFill(-52395, 1.5F, fill(-52395, 45)));
                  label(Vec3.atCenterOf(charged).add(0.0, 0.9, 0.0), "ARMED " + fmt(AnchorUtil.damageTo(target, charged, predict)), -52395);
               }
            }
         }
      }
   }

   private static void autoAnchor(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AutoAnchor");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            double range = num(module, "range", 4.5);
            outlineTarget(target);
            AnchorUtil.Spot spot = AnchorUtil.findSpot(client, target, range, num(module, "min-damage", 6.0), num(module, "max-self-damage", 8.0), predict);
            if (spot != null) {
               drawAnchorSpot(target, spot.pos(), predict);
            }

            if (flag(module, "charge", true)) {
               BlockPos uncharged = AnchorUtil.bestUncharged(client, target, range);
               if (uncharged != null) {
                  Gizmos.cuboid(uncharged, GizmoStyle.stroke(-8107, 1.5F));
               }
            }

            if (flag(module, "explode", true)) {
               BlockPos charged = AnchorUtil.bestCharged(client, target, range, num(module, "min-damage", 6.0), num(module, "max-self-damage", 8.0), predict);
               if (charged != null) {
                  Gizmos.cuboid(charged, GizmoStyle.strokeAndFill(-52395, 1.5F, fill(-52395, 45)));
               }
            }
         }
      }
   }

   private static void anchorPlace(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorPlace");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);

            for (BlockPos spot : anchorSpots(
               client, target, num(module, "range", 4.5), num(module, "min-damage", 6.0), num(module, "max-self-damage", 8.0), predict, 8
            )) {
               drawAnchorSpot(target, spot, predict);
            }
         }
      }
   }

   private static void anchorCharge(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorCharge");
      if (module != null && client.level != null) {
         double range = num(module, "range", 4.5);
         LivingEntity target = null;
         if (flag(module, "target-only", false)) {
            target = targetIn(client, module, num(module, "target-range", 8.0));
            if (target == null) {
               return;
            }

            outlineTarget(target);
         }

         int shown = 0;

         for (BlockPos pos : BlockPos.betweenClosed(
            client.player.blockPosition().offset(-((int)range), -3, -((int)range)), client.player.blockPosition().offset((int)range, 3, (int)range)
         )) {
            int charge = AnchorUtil.charge(client.level, pos);
            if (charge >= 0
               && charge < 4
               && AnchorUtil.inRange(client, pos, range)
               && (target == null || !(target.distanceToSqr(Vec3.atCenterOf(pos)) > range * range * 4.0))) {
               Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(-8107, 1.5F, fill(-8107, 30)));
               label(Vec3.atCenterOf(pos).add(0.0, 0.9, 0.0), "charge " + charge + "/4 (+" + (4 - charge) + ")", -8107);
               if (++shown >= 10) {
                  break;
               }
            }
         }
      }
   }

   private static void anchorExplode(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorExplode");
      if (module != null && client.level != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);
            BlockPos center = target.blockPosition();
            int shown = 0;

            for (BlockPos pos : BlockPos.betweenClosed(
               center.getX() - 4, center.getY() - 3, center.getZ() - 4, center.getX() + 4, center.getY() + 3, center.getZ() + 4
            )) {
               int charge = AnchorUtil.charge(client.level, pos);
               if (charge > 0 && AnchorUtil.inRange(client, pos, num(module, "range", 4.5))) {
                  double damage = AnchorUtil.damageTo(target, pos, predict);
                  if (!(damage < num(module, "min-damage", 6.0))) {
                     Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(-52395, 1.5F, fill(-52395, 40)));
                     label(Vec3.atCenterOf(pos).add(0.0, 0.9, 0.0), "ARMED " + fmt(damage), -52395);
                     if (++shown >= 8) {
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   private static void anchorPrediction(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorPrediction");
      if (module != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 4.0);
            double minDamage = num(module, "min-damage", 6.0);
            outlineTarget(target);
            Vec3 predicted = AuraUtil.predicted(target, predict);
            AABB ghost = target.getBoundingBox().move(predicted.subtract(target.position()));
            Gizmos.cuboid(ghost, GizmoStyle.stroke(-5085441, 1.5F));
            label(ghost.getCenter().add(0.0, 1.0, 0.0), "target +" + predict + "t", -5085441);
            AnchorUtil.Spot spot = AnchorUtil.findSpot(client, target, num(module, "range", 4.5), minDamage, num(module, "max-self-damage", 8.0), predict);
            if (spot != null) {
               Vec3 blast = Vec3.atCenterOf(spot.pos());
               double damage = AnchorUtil.damageTo(target, spot.pos(), predict);
               double radius = blastRadius(5.0, Math.max(1.0, minDamage));
               Gizmos.cuboid(spot.pos(), GizmoStyle.strokeAndFill(-21965, 1.5F, fill(-21965, 40)));
               Gizmos.circle(blast, (float)radius, GizmoStyle.stroke(-21965, 1.0F));
               Gizmos.line(blast, predicted, -21965, 1.0F);
               label(blast.add(0.0, 0.9, 0.0), fmt(damage) + " dmg", -21965);
               label(blast.add(radius, 0.4, 0.0), ">=" + fmt(minDamage), -21965);
            }
         }
      }
   }

   private static void anchorDamage(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorDamage");
      if (module != null && client.level != null) {
         LivingEntity target = targetIn(client, module, num(module, "range", 4.5));
         if (target != null) {
            int predict = (int)num(module, "predict-ticks", 0.0);
            outlineTarget(target);
            double range = num(module, "range", 4.5);
            BlockPos center = target.blockPosition();
            int shown = 0;

            for (BlockPos pos : BlockPos.betweenClosed(
               center.getX() - 4, center.getY() - 3, center.getZ() - 4, center.getX() + 4, center.getY() + 3, center.getZ() + 4
            )) {
               int charge = AnchorUtil.charge(client.level, pos);
               if (charge >= 0 && AnchorUtil.inRange(client, pos, range)) {
                  double damage = AnchorUtil.damageTo(target, pos, predict);
                  if (!(damage <= 0.0)) {
                     Gizmos.cuboid(pos, GizmoStyle.stroke(charge > 0 ? -52395 : -21965, 1.0F));
                     label(Vec3.atCenterOf(pos).add(0.0, 0.9, 0.0), (charge > 0 ? "armed " : "cold ") + fmt(damage), charge > 0 ? -52395 : -21965);
                     if (++shown >= 8) {
                        break;
                     }
                  }
               }
            }

            label(client.player.position().add(0.0, 2.3, 0.0), "self " + fmt(selfAnchorDamage(client, target, predict)), -26052);
         }
      }
   }

   private static void anchorTarget(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorTarget");
      if (module != null) {
         LivingEntity target = AnchorTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(
               client,
               num(module, "range", 8.0),
               mode(module, "targets", "Players"),
               flag(module, "ignore-friends", true),
               flag(module, "ignore-creative", true)
            );
         }

         if (target != null) {
            Gizmos.cuboid(target.getBoundingBox().inflate(0.1), GizmoStyle.stroke(-52395, 2.0F));
            label(target.getBoundingBox().getCenter().add(0.0, 1.5, 0.0), "TARGET " + fmt((double)target.getHealth()), -52395);
         }
      }
   }

   private static void anchorSwitch(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorSwitch");
      if (module != null) {
         String mode = mode(module, "mode", "Auto");
         double range = num(module, "range", 5.0);
         LivingEntity target = AnchorTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, 8.0, "Players", true, true);
         }

         if (target != null || !flag(module, "target-only", true)) {
            if (target != null) {
               outlineTarget(target);
            }

            BlockPos charged = null;
            BlockPos uncharged = null;
            String wanted;
            if (mode.equals("Anchor")) {
               wanted = "anchor";
            } else if (mode.equals("Glowstone")) {
               wanted = "glowstone";
            } else if (mode.equals("Detonator")) {
               wanted = "detonator";
            } else {
               charged = target != null ? AnchorUtil.bestCharged(client, target, range, 0.0, 20.0, 0) : null;
               uncharged = target != null ? AnchorUtil.bestUncharged(client, target, range) : null;
               wanted = charged != null ? "detonator" : (uncharged != null ? "glowstone" : "anchor");
            }

            if (charged != null) {
               Gizmos.cuboid(charged, GizmoStyle.strokeAndFill(-52395, 1.5F, fill(-52395, 40)));
               label(Vec3.atCenterOf(charged).add(0.0, 0.9, 0.0), "switch: detonator", -52395);
            }

            if (uncharged != null) {
               Gizmos.cuboid(uncharged, GizmoStyle.strokeAndFill(-8107, 1.5F, fill(-8107, 30)));
               label(Vec3.atCenterOf(uncharged).add(0.0, 0.9, 0.0), "switch: glowstone", -8107);
            }

            if (charged == null && uncharged == null) {
               label(client.player.position().add(0.0, 2.0, 0.0), "switch: " + wanted, -21965);
            }
         }
      }
   }

   private static void anchorMacro(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "AnchorMacro");
      if (module != null && client.level != null) {
         if (client.hitResult instanceof BlockHitResult hit) {
            BlockPos var7 = hit.getBlockPos();
            Level level = client.level;
            if (AnchorUtil.isAnchor(level, var7)) {
               int charge = AnchorUtil.charge(level, var7);
               Gizmos.cuboid(var7, GizmoStyle.stroke(-21965, 1.5F));
               if (charge > 0) {
                  Gizmos.cuboid(var7, GizmoStyle.strokeAndFill(-52395, 1.5F, fill(-52395, 35)));
                  label(Vec3.atCenterOf(var7).add(0.0, 0.9, 0.0), "macro: detonate (-" + fmt(AnchorUtil.selfDamage(client, var7)) + ")", -52395);
               } else {
                  label(Vec3.atCenterOf(var7).add(0.0, 0.9, 0.0), "macro: charge " + charge + "/4", -8107);
               }
            } else {
               BlockPos placePos = var7.relative(hit.getDirection());
               if (AuraUtil.replaceable(level, placePos) && AuraUtil.solid(level, var7)) {
                  Gizmos.cuboid(placePos, GizmoStyle.strokeAndFill(-21965, 1.5F, fill(-21965, 35)));
                  label(Vec3.atCenterOf(placePos).add(0.0, 0.9, 0.0), "macro: place anchor", -21965);
               }
            }
         }
      }
   }

   private static void multiAura(Minecraft client, ModuleManager modules) {
      Module module = enabled(modules, "MultiAura");
      if (module != null) {
         int max = (int)num(module, "max-targets", 3.0);
         List<LivingEntity> targets = AuraUtil.targets(
            client, num(module, "range", 4.5), mode(module, "targets", "Players"), flag(module, "ignore-friends", true), flag(module, "ignore-creative", true)
         );
         int index = 0;

         for (LivingEntity target : targets) {
            if (index >= max) {
               break;
            }

            index++;
            Gizmos.cuboid(target.getBoundingBox().inflate(0.08), GizmoStyle.stroke(-52395, 1.5F));
            label(target.getBoundingBox().getCenter().add(0.0, 1.2, 0.0), "#" + index + " " + fmt((double)target.getHealth()), -52395);
         }
      }
   }

   private static void drawBase(LivingEntity target, BlockPos base, int predict) {
      BlockPos above = base.above();
      double damage = CrystalUtil.damageTo(target, Vec3.atCenterOf(above), predict);
      Gizmos.cuboid(above, GizmoStyle.strokeAndFill(-9443073, 1.5F, fill(-9443073, 40)));
      label(Vec3.atCenterOf(above).add(0.0, 0.9, 0.0), fmt(damage), -9443073);
   }

   private static void drawCrystal(LivingEntity target, EndCrystal crystal, int predict) {
      double damage = CrystalUtil.damageTo(target, crystal.position(), predict);
      Gizmos.cuboid(crystal.getBoundingBox(), GizmoStyle.stroke(-9443073, 1.5F));
      label(crystal.position().add(0.0, 1.3, 0.0), fmt(damage), -9443073);
   }

   private static void drawAnchorSpot(LivingEntity target, BlockPos pos, int predict) {
      double damage = AnchorUtil.damageTo(target, pos, predict);
      Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(-21965, 1.5F, fill(-21965, 40)));
      label(Vec3.atCenterOf(pos).add(0.0, 0.9, 0.0), fmt(damage), -21965);
   }

   private static void outlineTarget(LivingEntity target) {
      Gizmos.cuboid(target.getBoundingBox().inflate(0.08), GizmoStyle.stroke(-52395, 1.5F));
   }

   private static void label(Vec3 pos, String text, int color) {
      Gizmos.billboardText(text, pos, Style.forColorAndCentered(color).withScale(0.8F));
   }

   private static int fill(int color, int alpha) {
      return color & 16777215 | Math.max(0, Math.min(255, alpha)) << 24;
   }

   private static String fmt(double value) {
      return String.format(Locale.ROOT, "%.1f", value);
   }

   private static List<BlockPos> bases(Minecraft client, LivingEntity target, double range, double minDamage, double maxSelf, int predict, int limit) {
      List<BlockPos> found = new ArrayList<>();
      Level level = client.level;
      if (level == null) {
         return found;
      } else {
         BlockPos center = target.blockPosition();

         for (BlockPos base : BlockPos.betweenClosed(
            center.getX() - 3, center.getY() - 2, center.getZ() - 3, center.getX() + 3, center.getY() + 2, center.getZ() + 3
         )) {
            if (CrystalUtil.isBase(level.getBlockState(base))) {
               BlockPos above = base.above();
               if (AuraUtil.replaceable(level, above) && CrystalUtil.inRange(client, base, range)) {
                  Vec3 blast = Vec3.atCenterOf(above);
                  if (!(CrystalUtil.damageTo(target, blast, predict) < minDamage) && !(CrystalUtil.selfDamage(client, blast) > maxSelf)) {
                     found.add(base.immutable());
                  }
               }
            }
         }

         found.sort(Comparator.comparingDouble(b -> -CrystalUtil.damageTo(target, Vec3.atCenterOf(b.above()), predict)));
         return (List<BlockPos>)(found.size() > limit ? new ArrayList<>(found.subList(0, limit)) : found);
      }
   }

   private static List<BlockPos> anchorSpots(Minecraft client, LivingEntity target, double range, double minDamage, double maxSelf, int predict, int limit) {
      List<BlockPos> found = new ArrayList<>();
      Level level = client.level;
      if (level == null) {
         return found;
      } else {
         BlockPos center = target.blockPosition();

         for (BlockPos pos : BlockPos.betweenClosed(
            center.getX() - 2, center.getY() - 1, center.getZ() - 2, center.getX() + 2, center.getY() + 1, center.getZ() + 2
         )) {
            if (AuraUtil.replaceable(level, pos)
               && AnchorUtil.inRange(client, pos, range)
               && AnchorUtil.supportFace(level, pos) != null
               && !(AnchorUtil.damageTo(target, pos, predict) < minDamage)
               && !(AnchorUtil.selfDamage(client, pos) > maxSelf)) {
               found.add(pos.immutable());
            }
         }

         found.sort(Comparator.comparingDouble(p -> -AnchorUtil.damageTo(target, p, predict)));
         return (List<BlockPos>)(found.size() > limit ? new ArrayList<>(found.subList(0, limit)) : found);
      }
   }

   private static BlockPos nearestBase(Minecraft client, BlockPos around, double range) {
      Level level = client.level;
      if (level == null) {
         return null;
      } else {
         BlockPos best = null;
         double bestDistance = Double.MAX_VALUE;

         for (BlockPos base : BlockPos.betweenClosed(
            around.getX() - 3, around.getY() - 2, around.getZ() - 3, around.getX() + 3, around.getY() + 2, around.getZ() + 3
         )) {
            if (CrystalUtil.isBase(level.getBlockState(base)) && AuraUtil.replaceable(level, base.above()) && CrystalUtil.inRange(client, base, range)) {
               double distance = base.distSqr(around);
               if (distance < bestDistance) {
                  bestDistance = distance;
                  best = base.immutable();
               }
            }
         }

         return best;
      }
   }

   private static Module enabled(ModuleManager modules, String name) {
      Module module = modules.byName(name).orElse(null);
      return module != null && module.isEnabled() ? module : null;
   }

   private static LivingEntity targetIn(Minecraft client, Module module, double range) {
      LivingEntity locked = CrystalTarget.lockedTarget(client);
      if (locked == null) {
         locked = AnchorTarget.lockedTarget(client);
      }

      return locked != null && client.player != null && (double)client.player.distanceTo(locked) <= range + 4.0
         ? locked
         : AuraUtil.target(client, range, mode(module, "targets", "Players"), flag(module, "ignore-friends", true), flag(module, "ignore-creative", true));
   }

   private static boolean flag(Module module, String name, boolean fallback) {
      for (Setting<?> setting : module.getSettings()) {
         if (setting.getName().equals(name) && setting instanceof BooleanSetting bool) {
            return bool.isEnabled();
         }
      }

      return fallback;
   }

   private static double num(Module module, String name, double fallback) {
      for (Setting<?> setting : module.getSettings()) {
         if (setting.getName().equals(name) && setting instanceof NumberSetting number) {
            return number.getValue();
         }
      }

      return fallback;
   }

   private static String mode(Module module, String name, String fallback) {
      for (Setting<?> setting : module.getSettings()) {
         if (setting.getName().equals(name) && setting instanceof ModeSetting mode) {
            return mode.getValue();
         }
      }

      return fallback;
   }

   private static boolean hasTotem(LivingEntity entity) {
      return entity.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || entity.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
   }

   private static double selfCrystalDamage(Minecraft client, double range) {
      double worst = 0.0;

      for (EndCrystal crystal : CrystalUtil.crystals(client, range)) {
         worst = Math.max(worst, CrystalUtil.selfDamage(client, crystal.position()));
      }

      return worst;
   }

   private static double selfAnchorDamage(Minecraft client, LivingEntity target, int predict) {
      BlockPos charged = AnchorUtil.bestCharged(client, target, 8.0, 0.0, 100.0, predict);
      return charged == null ? 0.0 : AnchorUtil.selfDamage(client, charged);
   }

   private static double blastRadius(double power, double damage) {
      double k = Math.max(0.0, (damage - 1.0) / (7.0 * power));
      double impact = (-1.0 + Math.sqrt(1.0 + 8.0 * k)) / 2.0;
      return Math.max(0.0, (1.0 - impact) * power * 2.0);
   }

   private static record Candidate(Vec3 pos, double damage, double self) {
   }
}
