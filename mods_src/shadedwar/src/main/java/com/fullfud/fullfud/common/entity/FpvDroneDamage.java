package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import com.fullfud.fullfud.core.FullfudRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class FpvDroneDamage {
   private static final DroneDamage.Layout FRAME = new DroneDamage.Layout(
      new Vec3[]{new Vec3(0.3, 0.2, 0.32), new Vec3(-0.3, 0.2, 0.32), new Vec3(-0.3, 0.2, -0.32), new Vec3(0.3, 0.2, -0.32)},
      0.2,
      0.05,
      List.of(
         new DroneDamage.Box(DroneDamage.Part.CAMERA, new AABB(-0.07, 0.13, 0.15, 0.07, 0.3, 0.27)),
         new DroneDamage.Box(DroneDamage.Part.BATTERY, new AABB(-0.06, 0.19, -0.175, 0.06, 0.34, 0.12)),
         new DroneDamage.Box(DroneDamage.Part.BODY, new AABB(-0.12, 0.07, -0.23, 0.12, 0.21, 0.23))
      )
   );
   private static final DroneDamage.Box WARHEAD = new DroneDamage.Box(DroneDamage.Part.PAYLOAD, new AABB(-0.07, -0.03, -0.3, 0.07, 0.1, 0.38));
   private static final DroneDamage.Box LAUNCHER = new DroneDamage.Box(DroneDamage.Part.PAYLOAD, new AABB(-0.08, -0.12, -0.45, 0.08, 0.06, 0.45));
   private static final double FRAME_LIFT = -0.05;
   private static final double WARHEAD_LIFT = 0.04;
   private static final double SHOT_KICK = 0.6;

   private FpvDroneDamage() {
   }

   static DroneDamage.Layout layout(FpvDroneEntity drone) {
      boolean launcher = drone.isRpgLoaded();
      boolean warhead = !launcher && drone.carriesWarhead();
      double lift = launcher ? 0.03 : (warhead ? 0.04 : -0.05);
      Vec3[] rotors = new Vec3[4];

      for (int i = 0; i < 4; i++) {
         rotors[i] = FRAME.rotors()[i].add(0.0, lift, 0.0);
      }

      List<DroneDamage.Box> boxes = new ArrayList<>();

      for (DroneDamage.Box box : FRAME.boxes()) {
         boxes.add(new DroneDamage.Box(box.part(), box.box().move(0.0, lift, 0.0)));
      }

      if (launcher) {
         boxes.add(LAUNCHER);
      }

      if (warhead) {
         boxes.add(WARHEAD);
      }

      return new DroneDamage.Layout(rotors, FRAME.propRadius(), FRAME.motorRadius(), boxes).scaled(drone.getModelScale());
   }

   static boolean shot(FpvDroneEntity drone, Entity projectile, float amount) {
      if (amount <= 0.0F) {
         return false;
      } else {
         Quaternionf toLocal = new Quaternionf(drone.qRotation).conjugate();
         DroneDamage.Hit hit = DroneDamage.resolveShot(layout(drone), projectile, drone.position(), offset -> {
            Vector3f v = toLocal.transform(new Vector3f((float)offset.x, (float)offset.y, (float)offset.z));
            return new Vec3(v.x, v.y, v.z);
         });
         if (hit == null) {
            return false;
         } else {
            DroneDamage damage = drone.getDamage();
            boolean explosive = FpvDroneImpact.isExplosivePreset(drone) || drone.isRpgLoaded();
            DroneDamage.Outcome outcome = damage.apply(hit, amount, explosive, drone.level().getRandom());
            drone.setDamage(damage);
            if (drone.firstHitBy(projectile)) {
               drone.level()
                  .playSound(
                     null,
                     drone.getX(),
                     drone.getY(),
                     drone.getZ(),
                     (SoundEvent)FullfudRegistries.CAMERA_DRONE_HIT.get(),
                     SoundSource.NEUTRAL,
                     0.9F,
                     1.05F + drone.level().getRandom().nextFloat() * 0.25F
                  );
               Vec3 motion = projectile.getDeltaMovement();
               if (motion.lengthSqr() > 1.0E-6) {
                  drone.linearVelocity = drone.linearVelocity.add(motion.normalize().scale(0.6));
               }
            }

            switch (outcome) {
               case DETONATE:
                  FpvDroneImpact.destroyOnImpact(drone, drone.position());
                  break;
               case BATTERY_PUNCTURED:
                  drone.batteryFireTicks = 20 + drone.level().getRandom().nextInt(40);
                  tellPilot(drone, "battery");
                  break;
               case PROP_LOST:
                  tellPilot(drone, "prop_lost");
                  break;
               case PROP_CHIPPED:
                  tellPilot(drone, "prop_damaged");
                  break;
               case MOTOR_LOST:
                  tellPilot(drone, "motor_lost");
                  break;
               case CONTROLLER_LOST:
                  tellPilot(drone, "controller_lost");
                  break;
               case CAMERA_LOST:
                  tellPilot(drone, "camera_lost");
            }

            return true;
         }
      }
   }

   static void tickBattery(FpvDroneEntity drone) {
      if (drone.getDamage().batteryPunctured()) {
         if (drone.level() instanceof ServerLevel level && drone.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, drone.getX(), drone.getY() + 0.2, drone.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
         }

         if (drone.batteryFireTicks > 0 && --drone.batteryFireTicks == 0) {
            drone.getEntityData().set(FpvDroneEntity.DATA_BATTERY, 0);
            drone.setSecondsOnFire(12);
            tellPilot(drone, "battery_fire");
         }
      }
   }

   private static void tellPilot(FpvDroneEntity drone, String key) {
      ServerPlayer pilot = drone.getController();
      if (pilot != null) {
         pilot.displayClientMessage(Component.translatable("message.fullfud.drone_damage." + key), true);
      }
   }
}
