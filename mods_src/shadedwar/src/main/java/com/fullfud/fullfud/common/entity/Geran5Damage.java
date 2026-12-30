package com.fullfud.fullfud.common.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Geran5Damage {
   public static final int DETONATION_HITS = 3;
   private int leftHits;
   private int rightHits;
   private int bodyHits;

   public void hit(boolean left) {
      if (left) {
         this.leftHits++;
      } else {
         this.rightHits++;
      }
   }

   public void hit(Geran5HitGeometry.Part part) {
      if (part == Geran5HitGeometry.Part.BODY) {
         this.bodyHits++;
      } else {
         this.hit(part == Geran5HitGeometry.Part.LEFT_WING);
      }
   }

   public float bankSide() {
      return this.leftHits == this.rightHits ? 0.0F : (this.leftHits > this.rightHits ? -1.0F : 1.0F);
   }

   public int variant() {
      if (this.leftHits + this.rightHits + this.bodyHits == 0) {
         return 0;
      } else if (this.leftHits > 0 && this.rightHits > 0) {
         return 4;
      } else if (this.leftHits >= 2) {
         return 2;
      } else {
         return this.rightHits >= 2 ? 3 : 1;
      }
   }

   public void save(CompoundTag tag) {
      tag.putInt("GeranLeftWingHits", this.leftHits);
      tag.putInt("GeranRightWingHits", this.rightHits);
      tag.putInt("GeranBodyHits", this.bodyHits);
   }

   public void load(CompoundTag tag, int hits) {
      int count = Mth.clamp(hits, 0, 3);
      this.leftHits = Mth.clamp(tag.getInt("GeranLeftWingHits"), 0, count);
      this.rightHits = Mth.clamp(tag.getInt("GeranRightWingHits"), 0, count);
      this.bodyHits = Mth.clamp(tag.getInt("GeranBodyHits"), 0, count);
      if (this.leftHits + this.rightHits + this.bodyHits != count) {
         this.leftHits = this.rightHits = 0;
         this.bodyHits = count;
      }
   }

   public static Vec3 step(Vec3 velocity, int variant) {
      double lift = variant == 1 ? 0.35 : (variant == 4 ? 0.02 : 0.1);
      double drag = variant == 1 ? 0.999 : (variant == 4 ? 0.996 : 0.998);
      return new Vec3(
         velocity.x * drag, velocity.y / (1.0 + Math.abs(velocity.y) * 0.0012) - 0.024525 * (1.0 - lift), velocity.z * drag
      );
   }

   public static float roll(int variant, int ticks, float impactSide) {
      float bank = variant == 2 ? -22.0F : (variant == 3 ? 22.0F : impactSide * (variant == 4 ? 8.0F : 12.0F));
      return bank + (float)Math.sin(ticks * 0.06) * (variant == 1 ? 3.0F : 5.0F);
   }
}
