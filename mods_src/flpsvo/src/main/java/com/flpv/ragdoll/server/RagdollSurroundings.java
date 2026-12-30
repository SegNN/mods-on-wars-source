package com.flpv.ragdoll.server;

import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.api.HumanoidSkeleton;
import com.flpv.ragdoll.core.PhysicsWorld;
import com.flpv.ragdoll.entity.RagdollEntity;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RagdollSurroundings {
   public static final double THROW_SPEED = 2.0;
   private static final Map<RagdollEntity, RagdollSurroundings.State> STATES = new WeakHashMap<>();
   private static final Map<Entity, Vec3> LAST_POS = new WeakHashMap<>();
   private static final Map<Entity, Long> LAST_TICK = new WeakHashMap<>();

   private RagdollSurroundings() {
   }

   public static void tick(RagdollEntity var0) {
      PhysicsWorld var1 = var0.physicsWorld();
      long[] var2 = var0.boneHandles();
      if (var1 != null && var2.length != 0) {
         RagdollSurroundings.State var3 = STATES.computeIfAbsent(var0, var0x -> new RagdollSurroundings.State());
         if (var0.still() <= 40 || var3.near || var3.sampledAt == null || (var0.tickCount + var0.getId()) % 5 == 0) {
            Vec3 var4 = var0.pose().bonePos(BonePart.TORSO);
            if (var4 != null) {
               if (!raise(var0, var3, var4)) {
                  AABB var5 = new AABB(var4, var4).inflate(6.0);
                  List<Entity> var6 = var0.level().getEntities(var0, var5, TerrainSampler::solidEntity);
                  var3.near = !var6.isEmpty();
                  var3.sinceSample++;
                  if (var3.throwCooldown > 0) {
                     var3.throwCooldown--;
                  }

                  int var7 = var6.isEmpty() ? 20 : 2;
                  if (TerrainSampler.needsRebuild(var3.sampledAt, var4) || var3.sinceSample >= var7) {
                     var1.setTerrain(var0.shellId(), var2, TerrainSampler.sample(var0.level(), var4, var1.origin(), var0));
                     var3.sampledAt = var4;
                     var3.sinceSample = 0;
                  }

                  long var8 = var0.level().getGameTime();

                  for (Entity var11 : var6) {
                     Vec3 var12 = var11.position();
                     Vec3 var13 = LAST_POS.put(var11, var12);
                     Long var14 = LAST_TICK.put(var11, var8);
                     if (var13 != null && var14 != null && var8 - var14 > 0L && var8 - var14 <= 3L) {
                        Vec3 var15 = var12.subtract(var13).scale(20.0 / (var8 - var14));
                        double var16 = var15.length();
                        if (!(var16 < 2.0) && var3.throwCooldown <= 0) {
                           AABB var18 = var11.getBoundingBox().inflate(0.35);
                           if (hits(var0, var18)) {
                              double var19 = Math.min(14.0, var16 * 1.1);
                              Vec3 var21 = var15.normalize();
                              Vec3 var22 = new Vec3(var21.x * var19, Math.min(5.0, 1.0 + var16 * 0.25), var21.z * var19);

                              for (int var23 = 0; var23 < var2.length; var23++) {
                                 BonePart var24 = BonePart.byIndex(var23);
                                 Vec3 var25 = var0.pose().bonePos(var24);
                                 if (var25 != null) {
                                    var1.queueImpulse(var2[var23], var22.scale(HumanoidSkeleton.massOf(var24)), var25);
                                 }
                              }

                              var3.throwCooldown = 10;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean raise(RagdollEntity var0, RagdollSurroundings.State var1, Vec3 var2) {
      Level var3 = var0.level();
      BlockPos var4 = BlockPos.containing(var2);
      if (!var3.isLoaded(var4) && !var3.isOutsideBuildHeight(var4)) {
         return false;
      } else if (!var3.isOutsideBuildHeight(var4) && !full(var3, var4)) {
         var1.buried = 0;
         var1.above = var2;
         return false;
      } else if (++var1.buried < 4) {
         return false;
      } else {
         var1.buried = 0;
         Vec3 var5 = var1.above != null && var1.above.distanceToSqr(var2) < 576.0 ? var1.above : var2;
         MutableBlockPos var6 = BlockPos.containing(var5).mutable();
         if (var6.getY() < var3.getMinBuildHeight()) {
            var6.setY(var3.getMinBuildHeight());
         }

         for (int var7 = 0; var7 < 48 && full(var3, var6); var7++) {
            var6.move(0, 1, 0);
         }

         if (full(var3, var6)) {
            return false;
         } else {
            for (int var9 = 0; var9 < 48 && var3.getBlockState(var6).getCollisionShape(var3, var6).isEmpty() && var6.getY() > var3.getMinBuildHeight(); var9++) {
               var6.move(0, -1, 0);
            }

            double var10 = var3.getBlockState(var6).getCollisionShape(var3, var6).max(Axis.Y);
            var0.lieAt(new Vec3(var5.x, var6.getY() + (Double.isFinite(var10) ? var10 : 0.0), var5.z), ++var1.raised >= 3);
            var1.sampledAt = null;
            return true;
         }
      }
   }

   private static boolean full(Level var0, BlockPos var1) {
      return var0.getBlockState(var1).isCollisionShapeFullBlock(var0, var1);
   }

   private static boolean hits(RagdollEntity var0, AABB var1) {
      for (BonePart var5 : BonePart.values()) {
         Vec3 var6 = var0.pose().bonePos(var5);
         if (var6 != null && var1.contains(var6)) {
            return true;
         }
      }

      return false;
   }

   private static final class State {
      Vec3 sampledAt;
      int sinceSample;
      int throwCooldown;
      boolean near;
      int buried;
      int raised;
      Vec3 above;
   }
}
