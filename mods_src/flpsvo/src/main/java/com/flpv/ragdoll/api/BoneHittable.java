package com.flpv.ragdoll.api;

import net.minecraft.world.phys.Vec3;

public interface BoneHittable {
   BoneHit raycastBones(Vec3 var1, Vec3 var2);

   void setPendingBone(BonePart var1);

   default void setPendingHit(BoneHit var1) {
      this.setPendingBone(var1.part());
   }
}
