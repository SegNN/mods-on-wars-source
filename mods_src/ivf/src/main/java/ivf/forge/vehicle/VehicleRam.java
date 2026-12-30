package ivf.forge.vehicle;

import ivf.forge.ForgeCollisionScene;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

final class VehicleRam {
   static final double MIN_SPEED = 2.0;
   static final double HEAVY_MIN_SPEED = 0.8;
   static final double HEAVY_MASS = 10000.0;
   static final double PER_SPEED = 2.1;
   static final double REFERENCE_MASS = 2500.0;
   static final double MASS_POWER = 0.4;
   static final double MIN_FACTOR = 0.45;
   static final double MAX_FACTOR = 3.5;
   static final double REACH = 0.35;
   static final int COOLDOWN = 10;
   static final int SLOTS = 8;
   static final double MIN_ALIGN = 0.2;
   private static final ResourceKey<DamageType> TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("ivf:vehicle_ram"));
   private final int[] ids = new int[8];
   private final long[] until = new long[8];

   static VehicleRam tick(Entity vehicle, VehicleRam ram, BodyState hull, double mass) {
      if (vehicle.level() instanceof ServerLevel level && hull != null) {
         double floor = mass >= 10000.0 ? 0.8 : 2.0;
         Vec3 v = hull.linearVelocity();
         double reach = Math.hypot(v.x(), v.z()) + Math.abs(hull.angularVelocity().y()) * 3.0;
         if (!(reach >= floor)) {
            return ram;
         } else {
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, vehicle.getBoundingBox().inflate(0.55), e -> candidate(vehicle, e));
            if (!near.isEmpty() && !VehicleSafeZones.safe(vehicle)) {
               long now = level.getGameTime();
               Vec3 com = hull.centerOfMass();
               LivingEntity driver = vehicle.getControllingPassenger();
               DamageSource source = null;

               for (LivingEntity victim : near) {
                  if ((ram == null || !ram.cooling(victim.getId(), now)) && !(victim.getY() > com.y() + 0.2)) {
                     Vec3 centre = new Vec3(victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ());
                     Vec3 pv = hull.pointVelocity(centre);
                     double sx = pv.x();
                     double sz = pv.z();
                     double speed = Math.hypot(sx, sz);
                     if (!(speed < floor)) {
                        double dx = centre.x() - com.x();
                        double dz = centre.z() - com.z();
                        double distance = Math.hypot(dx, dz);
                        double align = distance < 0.001 ? 1.0 : (sx * dx + sz * dz) / (speed * distance);
                        if (!(align < 0.2)) {
                           double closing = speed * Math.min(1.0, align * 1.5);
                           float damage = damage(closing, mass);
                           if (!(damage <= 0.0F) && ForgeCollisionScene.touching(victim, vehicle, 0.35)) {
                              if (ram == null) {
                                 ram = new VehicleRam();
                              }

                              ram.mark(victim.getId(), now);
                              if (source == null) {
                                 source = source(level, vehicle, driver);
                              }

                              float healthBefore = victim.getHealth() + victim.getAbsorptionAmount();
                              boolean applied = victim.hurt(source, damage);
                              if (victim instanceof net.minecraft.server.level.ServerPlayer player) {
                                 double lost = Math.max(0, healthBefore - victim.getHealth() - victim.getAbsorptionAmount());
                                 ru.front.field.Medicine.ram(player, lost, mass, closing, sx * dz - sz * dx > 0);
                              }
                              if (applied) {
                                 double throwSpeed = Math.min(closing, 20.0) * 0.05 * 0.6;
                                 victim.setDeltaMovement(
                                    victim.getDeltaMovement().add(sx / speed * throwSpeed, Math.min(0.5, 0.1 + closing * 0.02), sz / speed * throwSpeed)
                                 );
                                 victim.hurtMarked = true;
                              }
                           }
                        }
                     }
                  }
               }

               return ram;
            } else {
               return ram;
            }
         }
      } else {
         return ram;
      }
   }

   static float damage(double closing, double mass) {
      double floor = mass >= 10000.0 ? 0.8 : 2.0;
      double over = closing - floor;
      if (!(over > 0.0)) {
         return 0.0F;
      } else {
         double factor = Math.max(0.45, Math.min(3.5, Math.pow(Math.max(1.0, mass) / 2500.0, 0.4)));
         return (float)(over * 2.1 * factor);
      }
   }

   private static boolean candidate(Entity vehicle, LivingEntity e) {
      return e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.noPhysics && !(e instanceof ArmorStand) && e.getVehicle() == null && !vehicle.hasPassenger(e);
   }

   static DamageSource source(ServerLevel level, Entity vehicle, LivingEntity driver) {
      return level.registryAccess()
         .registryOrThrow(Registries.DAMAGE_TYPE)
         .getHolder(TYPE)
         .map(type -> new DamageSource(type, vehicle, driver))
         .orElseGet(() -> driver != null ? level.damageSources().mobAttack(driver) : level.damageSources().flyIntoWall());
   }

   private boolean cooling(int id, long now) {
      for (int i = 0; i < 8; i++) {
         if (this.ids[i] == id && this.until[i] > now) {
            return true;
         }
      }

      return false;
   }

   private void mark(int id, long now) {
      int slot = 0;

      for (int i = 0; i < 8; i++) {
         if (this.ids[i] == id) {
            slot = i;
            break;
         }

         if (this.until[i] < this.until[slot]) {
            slot = i;
         }
      }

      this.ids[slot] = id;
      this.until[slot] = now + 10L;
   }
}
