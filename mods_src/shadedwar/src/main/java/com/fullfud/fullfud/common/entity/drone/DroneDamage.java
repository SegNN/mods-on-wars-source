package com.fullfud.fullfud.common.entity.drone;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DroneDamage {
   private static final double DISC_HALF_THICKNESS = 0.035;
   private static final float REFERENCE_DAMAGE = 6.0F;
   private static final int LEVELS = 15;
   private static final float PROP_GONE = 0.2F;
   private static final int CAMERA_BIT = 65536;
   private static final int CONTROLLER_BIT = 131072;
   private static final int BATTERY_BIT = 262144;
   private static final int INTACT = 65535;
   private int packed = 65535;

   public DroneDamage() {
   }

   public DroneDamage(int packed) {
      this.packed = packed;
   }

   public int packed() {
      return this.packed;
   }

   public void set(int packed) {
      this.packed = packed;
   }

   public void repair() {
      this.packed = 65535;
   }

   public boolean intact() {
      return this.packed == 65535;
   }

   public float thrust(int rotor) {
      return (this.packed >> rotor * 4 & 15) / 15.0F;
   }

   public boolean propGone(int rotor) {
      return this.thrust(rotor) <= 0.0F;
   }

   public float weakestRotor() {
      float min = 1.0F;

      for (int i = 0; i < 4; i++) {
         min = Math.min(min, this.thrust(i));
      }

      return min;
   }

   public boolean cameraLost() {
      return (this.packed & 65536) != 0;
   }

   public boolean controllerLost() {
      return (this.packed & 131072) != 0;
   }

   public boolean batteryPunctured() {
      return (this.packed & 262144) != 0;
   }

   public void replaceBattery() {
      this.packed &= -262145;
   }

   public boolean airworthy(float minimumRotor) {
      return !this.controllerLost() && !this.batteryPunctured() && this.weakestRotor() >= minimumRotor;
   }

   private void setThrust(int rotor, float share) {
      float value = share < 0.2F ? 0.0F : Mth.clamp(share, 0.0F, 1.0F);
      int level = Math.round(value * 15.0F);
      this.packed = this.packed & ~(15 << rotor * 4) | level << rotor * 4;
   }

   public DroneDamage.Outcome apply(DroneDamage.Hit hit, float damage, boolean explosive, RandomSource random) {
      float severity = Mth.clamp(damage / 6.0F, 0.15F, 4.0F);
      switch (hit.part()) {
         case PROP:
            float before = this.thrust(hit.rotor());
            this.setThrust(hit.rotor(), before - (0.32F + random.nextFloat() * 0.18F) * severity);
            return this.propGone(hit.rotor()) ? DroneDamage.Outcome.PROP_LOST : DroneDamage.Outcome.PROP_CHIPPED;
         case MOTOR:
            if (!(severity >= 0.3F) && !(random.nextFloat() < 0.5F)) {
               this.setThrust(hit.rotor(), this.thrust(hit.rotor()) - 0.4F);
               return DroneDamage.Outcome.PROP_CHIPPED;
            }

            this.setThrust(hit.rotor(), 0.0F);
            return DroneDamage.Outcome.MOTOR_LOST;
         case BODY:
            if (!this.controllerLost() && random.nextFloat() < Math.min(0.85F, 0.3F * severity)) {
               this.packed |= 131072;
               return DroneDamage.Outcome.CONTROLLER_LOST;
            }

            return DroneDamage.Outcome.NONE;
         case BATTERY:
            if (!this.batteryPunctured() && random.nextFloat() < Math.min(0.9F, 0.55F * severity)) {
               this.packed |= 262144;
               return DroneDamage.Outcome.BATTERY_PUNCTURED;
            }

            return DroneDamage.Outcome.NONE;
         case CAMERA:
            if (!this.cameraLost() && random.nextFloat() < Math.min(0.95F, 0.7F * severity)) {
               this.packed |= 65536;
               return DroneDamage.Outcome.CAMERA_LOST;
            }

            return DroneDamage.Outcome.NONE;
         case PAYLOAD:
            return explosive && random.nextFloat() < Math.min(0.9F, 0.45F * severity) ? DroneDamage.Outcome.DETONATE : DroneDamage.Outcome.NONE;
         default:
            return DroneDamage.Outcome.NONE;
      }
   }

   public static DroneDamage.Hit resolveShot(DroneDamage.Layout layout, Entity projectile, Vec3 origin, UnaryOperator<Vec3> toLocal) {
      Vec3 motion = projectile.getDeltaMovement();
      if (motion.lengthSqr() < 1.0E-6) {
         return null;
      } else {
         Vec3 from = projectile.position().subtract(motion.scale(0.25)).subtract(origin);
         Vec3 to = projectile.position().add(motion.scale(1.25)).subtract(origin);
         return clip(layout, toLocal.apply(from), toLocal.apply(to));
      }
   }

   public static DroneDamage.Hit clip(DroneDamage.Layout layout, Vec3 start, Vec3 end) {
      Vec3 direction = end.subtract(start);
      if (direction.lengthSqr() < 1.0E-12) {
         return null;
      } else {
         DroneDamage.Hit nearest = null;

         for (int i = 0; i < layout.rotors().length; i++) {
            Vec3 centre = layout.rotors()[i];
            double t = clipDisc(start.subtract(centre), direction, layout.propRadius());
            if (t >= 0.0 && (nearest == null || t < nearest.fraction())) {
               Vec3 at = start.add(direction.scale(t)).subtract(centre);
               boolean motor = at.x * at.x + at.z * at.z <= layout.motorRadius() * layout.motorRadius();
               nearest = new DroneDamage.Hit(motor ? DroneDamage.Part.MOTOR : DroneDamage.Part.PROP, i, t);
            }
         }

         for (DroneDamage.Box box : layout.boxes()) {
            AABB aabb = box.box();
            Vec3 entry = aabb.contains(start) ? start : (Vec3)aabb.clip(start, end).orElse(null);
            if (entry != null) {
               double t = entry.subtract(start).dot(direction) / direction.lengthSqr();
               if (nearest == null || t < nearest.fraction()) {
                  nearest = new DroneDamage.Hit(box.part(), -1, t);
               }
            }
         }

         return nearest;
      }
   }

   private static double clipDisc(Vec3 start, Vec3 direction, double radius) {
      double enter = 0.0;
      double exit = 1.0;
      if (Math.abs(direction.y) < 1.0E-12) {
         if (Math.abs(start.y) > 0.035) {
            return -1.0;
         }
      } else {
         double a = (-0.035 - start.y) / direction.y;
         double b = (0.035 - start.y) / direction.y;
         if (a > b) {
            double swap = a;
            a = b;
            b = swap;
         }

         enter = Math.max(enter, a);
         exit = Math.min(exit, b);
      }

      double qa = direction.x * direction.x + direction.z * direction.z;
      double qb = 2.0 * (start.x * direction.x + start.z * direction.z);
      double qc = start.x * start.x + start.z * start.z - radius * radius;
      if (qa < 1.0E-12) {
         if (qc > 0.0) {
            return -1.0;
         }
      } else {
         double disc = qb * qb - 4.0 * qa * qc;
         if (disc < 0.0) {
            return -1.0;
         }

         double root = Math.sqrt(disc);
         enter = Math.max(enter, (-qb - root) / (2.0 * qa));
         exit = Math.min(exit, (-qb + root) / (2.0 * qa));
      }

      return enter <= exit ? enter : -1.0;
   }

   public void save(CompoundTag tag) {
      tag.putInt("DroneDamage", this.packed);
   }

   public void load(CompoundTag tag) {
      this.packed = tag.contains("DroneDamage") ? tag.getInt("DroneDamage") : '\uffff';
   }

   public record Box(DroneDamage.Part part, AABB box) {
   }

   public record Hit(DroneDamage.Part part, int rotor, double fraction) {
   }

   public record Layout(Vec3[] rotors, double propRadius, double motorRadius, List<DroneDamage.Box> boxes) {
      public DroneDamage.Layout scaled(double scale) {
         Vec3[] r = new Vec3[this.rotors.length];

         for (int i = 0; i < r.length; i++) {
            r[i] = this.rotors[i].scale(scale);
         }

         return new DroneDamage.Layout(
            r, this.propRadius * scale, this.motorRadius * scale, this.boxes.stream().map(b -> new DroneDamage.Box(b.part(), scale(b.box(), scale))).toList()
         );
      }

      private static AABB scale(AABB box, double s) {
         return new AABB(box.minX * s, box.minY * s, box.minZ * s, box.maxX * s, box.maxY * s, box.maxZ * s);
      }
   }

   public static enum Outcome {
      NONE,
      PROP_CHIPPED,
      PROP_LOST,
      MOTOR_LOST,
      CONTROLLER_LOST,
      BATTERY_PUNCTURED,
      CAMERA_LOST,
      DETONATE;
   }

   public static enum Part {
      PROP,
      MOTOR,
      BODY,
      BATTERY,
      CAMERA,
      PAYLOAD;
   }
}
