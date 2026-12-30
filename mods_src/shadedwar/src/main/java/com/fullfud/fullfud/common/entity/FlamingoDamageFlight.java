package com.fullfud.fullfud.common.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class FlamingoDamageFlight {
   public static final int DETONATION_HITS = 3;

   private FlamingoDamageFlight() {
   }

   public static Vec3 step(Vec3 velocity, int hits) {
      double remainingLift = hits >= 2 ? 0.1 : 0.35;
      double gravity = 0.024525 * (1.0 - remainingLift);
      double horizontalDrag = hits >= 2 ? 0.998 : 0.999;
      double verticalDrag = 1.0 / (1.0 + Math.abs(velocity.y) * 0.0012);
      return new Vec3(velocity.x * horizontalDrag, velocity.y * verticalDrag - gravity, velocity.z * horizontalDrag);
   }

   public static float pitch(Vec3 velocity) {
      return (float)Math.toDegrees(Math.atan2(-velocity.y, velocity.horizontalDistance()));
   }

   public static float roll(int hits, int ticks, float side) {
      return side * (hits >= 2 ? 22.0F : 12.0F) + (float)Math.sin(ticks * 0.06) * (hits >= 2 ? 5.0F : 3.0F);
   }

   public static final class Hits {
      private int count;
      private final int detonationHits;
      private final UUID[] projectiles;
      private int projectileCount;

      public Hits() {
         this(3);
      }

      public Hits(int detonationHits) {
         this.detonationHits = Math.max(1, detonationHits);
         this.projectiles = new UUID[this.detonationHits];
      }

      public int count() {
         return this.count;
      }

      public boolean accept(float amount, UUID projectile) {
         if (Float.isFinite(amount) && !(amount <= 0.0F) && this.count < this.detonationHits) {
            if (projectile != null) {
               for (int i = 0; i < this.projectileCount; i++) {
                  if (projectile.equals(this.projectiles[i])) {
                     return false;
                  }
               }

               this.projectiles[this.projectileCount++] = projectile;
            }

            this.count++;
            return true;
         } else {
            return false;
         }
      }

      public void save(CompoundTag tag) {
         tag.putInt("DamageHits", this.count);
         tag.putInt("DamageProjectileCount", this.projectileCount);

         for (int i = 0; i < this.projectileCount; i++) {
            tag.putUUID("DamageProjectile" + i, this.projectiles[i]);
         }
      }

      public void load(CompoundTag tag) {
         this.count = Mth.clamp(tag.getInt("DamageHits"), 0, this.detonationHits);
         this.projectileCount = 0;
         int saved = Mth.clamp(tag.getInt("DamageProjectileCount"), 0, this.count);

         for (int i = 0; i < saved; i++) {
            if (tag.hasUUID("DamageProjectile" + i)) {
               this.projectiles[this.projectileCount++] = tag.getUUID("DamageProjectile" + i);
            }
         }
      }
   }
}
