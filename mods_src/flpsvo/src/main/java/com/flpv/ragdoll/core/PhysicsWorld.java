package com.flpv.ragdoll.core;

import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.api.HumanoidSkeleton;
import com.flpv.ragdoll.api.RagdollPose;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PhysicsWorld implements AutoCloseable {
   public static final int SUBSTEPS_PER_TICK = 2;
   private static final long[] NO_HANDLES = new long[0];
   private static final float[] NO_FLOATS = new float[0];
   private final Vec3 origin;
   private long handle = 0L;
   private FloatBuffer poses;
   private final List<Long> impulseHandles = new ArrayList<>();
   private final List<float[]> impulseData = new ArrayList<>();
   private final List<PhysicsWorld.JavaBoneState[]> simulatedBones = new ArrayList<>();
   private float[] terrainData = NO_FLOATS;
   private final Map<Integer, float[]> bodyTerrain = new HashMap<>();
   private static final double BONE_RADIUS = 0.15;

   public PhysicsWorld(Vec3 var1) {
      NativeLoader.load();
      this.origin = var1;
      if (NativeLoader.isLoaded()) {
         try {
            this.handle = PjmRagdollNative.worldCreate();
         } catch (Throwable var3) {
            this.handle = 0L;
         }
      }
   }

   public Vec3 origin() {
      return this.origin;
   }

   public static double impulseFor(double var0, double var2) {
      return var0 * var2;
   }

   public long[] spawnHumanoid(Vec3 var1) {
      return this.spawnHumanoid(var1, new Quaternionf(), Vec3.ZERO);
   }

   public long[] spawnHumanoid(Vec3 var1, Quaternionf var2, Vec3 var3) {
      float[] var4 = HumanoidSkeleton.bones();
      Vec3 var5 = var1.subtract(this.origin);
      if (this.handle != 0L) {
         for (int var6 = 0; var6 < 6; var6++) {
            int var7 = var6 * 11;
            Vector3f var8 = var2.transform(new Vector3f(var4[var7], var4[var7 + 1], var4[var7 + 2]));
            var4[var7] = var8.x + (float)(var5.x + var3.x);
            var4[var7 + 1] = var8.y + (float)(var5.y + var3.y);
            var4[var7 + 2] = var8.z + (float)(var5.z + var3.z);
            var4[var7 + 7] = var2.x;
            var4[var7 + 8] = var2.y;
            var4[var7 + 9] = var2.z;
            var4[var7 + 10] = var2.w;
         }

         long[] var14 = new long[6];
         int var16 = PjmRagdollNative.spawn(this.handle, var4, HumanoidSkeleton.joints(), var14);
         if (var16 == 6) {
            this.refreshPoseBuffer();
            return var14;
         }
      }

      PhysicsWorld.JavaBoneState[] var15 = new PhysicsWorld.JavaBoneState[6];
      double var17 = var5.y;

      for (int var9 = 0; var9 < 6; var9++) {
         int var10 = var9 * 11;
         Vector3f var11 = var2.transform(new Vector3f(var4[var10], var4[var10 + 1], var4[var10 + 2]));
         Vec3 var12 = new Vec3(var11.x + var5.x + var3.x, var11.y + var5.y + var3.y, var11.z + var5.z + var3.z);
         float var13 = HumanoidSkeleton.massOf(BonePart.byIndex(var9));
         var15[var9] = new PhysicsWorld.JavaBoneState(var12, var2, var13, var17);
      }

      int var18 = this.simulatedBones.size();
      this.simulatedBones.add(var15);
      return new long[]{var18 * 6, var18 * 6 + 1, var18 * 6 + 2, var18 * 6 + 3, var18 * 6 + 4, var18 * 6 + 5};
   }

   public void despawn(long[] var1, long var2) {
      if (this.handle != 0L) {
         PjmRagdollNative.despawn(this.handle, var1, var2);
      } else if (var1 != null && var1.length > 0) {
         int var4 = (int)(var1[0] / 6L);
         if (var4 < this.simulatedBones.size()) {
            this.simulatedBones.set(var4, null);
         }

         this.bodyTerrain.remove(var4);
      }
   }

   public void setTerrain(long var1, float[] var3) {
      this.terrainData = var3 == null ? NO_FLOATS : var3;
      if (this.handle != 0L) {
         PjmRagdollNative.setTerrain(this.handle, var1, this.terrainData);
      }
   }

   public void setTerrain(long var1, long[] var3, float[] var4) {
      this.setTerrain(var1, var4);
      if (this.handle == 0L && var3 != null && var3.length > 0) {
         this.bodyTerrain.put((int)(var3[0] / 6L), this.terrainData);
      }
   }

   public long createDragAnchor(long var1, Vec3 var3, Vec3 var4) {
      if (this.handle != 0L) {
         Vec3 var5 = var4.subtract(this.origin);
         return PjmRagdollNative.dragCreate(
            this.handle,
            var1,
            (float)var3.x,
            (float)var3.y,
            (float)var3.z,
            (float)var5.x,
            (float)var5.y,
            (float)var5.z
         );
      } else {
         return 1L;
      }
   }

   public void moveDragAnchor(long var1, Vec3 var3, double var4) {
      if (this.handle != 0L) {
         Vec3 var6 = var3.subtract(this.origin);
         PjmRagdollNative.dragMove(this.handle, var1, (float)var6.x, (float)var6.y, (float)var6.z, (float)var4);
      }
   }

   public void removeDragAnchor(long var1) {
      if (this.handle != 0L) {
         PjmRagdollNative.dragRemove(this.handle, var1);
      }
   }

   public void setDamping(long[] var1, double var2, double var4) {
      if (this.handle != 0L) {
         PjmRagdollNative.setDamping(this.handle, var1, (float)var2, (float)var4);
      }
   }

   public void queueImpulse(long var1, Vec3 var3, Vec3 var4) {
      if (this.handle != 0L) {
         this.impulseHandles.add(var1);
         this.impulseData
            .add(
               new float[]{
                  (float)var3.x,
                  (float)var3.y,
                  (float)var3.z,
                  (float)(var4.x - this.origin.x),
                  (float)(var4.y - this.origin.y),
                  (float)(var4.z - this.origin.z)
               }
            );
      } else {
         int var5 = (int)(var1 / 6L);
         int var6 = (int)(var1 % 6L);
         if (var5 < this.simulatedBones.size()) {
            PhysicsWorld.JavaBoneState var7 = this.simulatedBones.get(var5)[var6];
            var7.vel = var7.vel.add(var3.scale(1.0 / var7.mass));
         }
      }
   }

   public void step() {
      if (this.handle != 0L) {
         long[] var10 = NO_HANDLES;
         float[] var11 = NO_FLOATS;
         if (!this.impulseHandles.isEmpty()) {
            var10 = new long[this.impulseHandles.size()];
            var11 = new float[this.impulseHandles.size() * 6];

            for (int var12 = 0; var12 < this.impulseHandles.size(); var12++) {
               var10[var12] = this.impulseHandles.get(var12);
               System.arraycopy(this.impulseData.get(var12), 0, var11, var12 * 6, 6);
            }

            this.impulseHandles.clear();
            this.impulseData.clear();
         }

         PjmRagdollNative.step(this.handle, var10, var11, 2);
      } else {
         float var1 = 0.025F;

         for (int var2 = 0; var2 < this.simulatedBones.size(); var2++) {
            PhysicsWorld.JavaBoneState[] var3 = this.simulatedBones.get(var2);
            if (var3 != null) {
               float[] var4 = this.bodyTerrain.get(var2);

               for (int var5 = 0; var5 < 2; var5++) {
                  for (int var6 = 0; var6 < var3.length; var6++) {
                     PhysicsWorld.JavaBoneState var7 = var3[var6];
                     var7.vel = var7.vel.add(0.0, -9.81 * var1, 0.0);
                     var7.pos = var7.pos.add(var7.vel.scale(var1));
                     if (var4 != null && var4.length >= 6) {
                        collideBoxes(var7, var4);
                     } else {
                        double var8 = var7.groundY + 0.15;
                        if (var7.pos.y < var8) {
                           var7.pos = new Vec3(var7.pos.x, var8, var7.pos.z);
                           var7.vel = new Vec3(var7.vel.x * 0.6, Math.max(0.0, var7.vel.y), var7.vel.z * 0.6);
                        }
                     }
                  }

                  PhysicsWorld.JavaBoneState var13 = var3[BonePart.TORSO.index()];
                  this.constrainDistance(var13, var3[BonePart.HEAD.index()], 0.55);
                  this.constrainDistance(var13, var3[BonePart.ARM_LEFT.index()], 0.45);
                  this.constrainDistance(var13, var3[BonePart.ARM_RIGHT.index()], 0.45);
                  this.constrainDistance(var13, var3[BonePart.LEG_LEFT.index()], 0.65);
                  this.constrainDistance(var13, var3[BonePart.LEG_RIGHT.index()], 0.65);
               }
            }
         }
      }
   }

   private static void collideBoxes(PhysicsWorld.JavaBoneState var0, float[] var1) {
      for (byte var2 = 0; var2 + 5 < var1.length; var2 += 6) {
         double var3 = var1[var2];
         double var5 = var1[var2 + 1];
         double var7 = var1[var2 + 2];
         double var9 = var1[var2 + 3];
         double var11 = var1[var2 + 4];
         double var13 = var1[var2 + 5];
         double var15 = var0.pos.x;
         double var17 = var0.pos.y;
         double var19 = var0.pos.z;
         double var21 = 0.15;
         if (!(var15 < var3 - var21)
            && !(var15 > var9 + var21)
            && !(var17 < var5 - var21)
            && !(var17 > var11 + var21)
            && !(var19 < var7 - var21)
            && !(var19 > var13 + var21)) {
            double var23 = Math.max(var3, Math.min(var9, var15));
            double var25 = Math.max(var5, Math.min(var11, var17));
            double var27 = Math.max(var7, Math.min(var13, var19));
            double var29 = var15 - var23;
            double var31 = var17 - var25;
            double var33 = var19 - var27;
            double var35 = var29 * var29 + var31 * var31 + var33 * var33;
            double var37;
            double var39;
            double var41;
            double var43;
            if (var35 > 1.0E-12) {
               double var45 = Math.sqrt(var35);
               if (var45 >= var21) {
                  continue;
               }

               var37 = var29 / var45;
               var39 = var31 / var45;
               var41 = var33 / var45;
               var43 = var21 - var45;
            } else {
               double[] var49 = new double[]{var15 - var3, var9 - var15, var17 - var5, var11 - var17, var19 - var7, var13 - var19};
               int var46 = 3;

               for (int var47 = 0; var47 < 6; var47++) {
                  if (var49[var47] < var49[var46] - 0.05) {
                     var46 = var47;
                  }
               }

               var37 = var46 == 0 ? -1.0 : (var46 == 1 ? 1.0 : 0.0);
               var39 = var46 == 2 ? -1.0 : (var46 == 3 ? 1.0 : 0.0);
               var41 = var46 == 4 ? -1.0 : (var46 == 5 ? 1.0 : 0.0);
               var43 = var49[var46] + var21;
            }

            var0.pos = new Vec3(var15 + var37 * var43, var17 + var39 * var43, var19 + var41 * var43);
            double var50 = var0.vel.x * var37 + var0.vel.y * var39 + var0.vel.z * var41;
            if (var50 < 0.0) {
               Vec3 var51 = new Vec3(var37, var39, var41);
               Vec3 var48 = var0.vel.subtract(var51.scale(var50));
               var0.vel = var48.scale(0.6);
            }
         }
      }
   }

   private void constrainDistance(PhysicsWorld.JavaBoneState var1, PhysicsWorld.JavaBoneState var2, double var3) {
      Vec3 var5 = var2.pos.subtract(var1.pos);
      double var6 = var5.length();
      if (var6 > 1.0E-4) {
         double var8 = (var6 - var3) * 0.5;
         Vec3 var10 = var5.normalize().scale(var8);
         var1.pos = var1.pos.add(var10);
         var2.pos = var2.pos.subtract(var10);
      }
   }

   public boolean readPoses(long[] var1, RagdollPose var2) {
      if (this.handle != 0L && this.poses != null && PjmRagdollNative.readPoses(this.handle, var1) == var1.length) {
         float[] var9 = var2.raw();
         this.poses.position(0);
         this.poses.get(var9, 0, Math.min(var9.length, this.poses.remaining()));
         return true;
      } else {
         if (var1.length > 0) {
            int var3 = (int)(var1[0] / 6L);
            if (var3 < this.simulatedBones.size()) {
               PhysicsWorld.JavaBoneState[] var4 = this.simulatedBones.get(var3);
               float[] var5 = var2.raw();

               for (int var6 = 0; var6 < 6; var6++) {
                  PhysicsWorld.JavaBoneState var7 = var4[var6];
                  int var8 = var6 * 10;
                  var5[var8] = (float)var7.pos.x;
                  var5[var8 + 1] = (float)var7.pos.y;
                  var5[var8 + 2] = (float)var7.pos.z;
                  var5[var8 + 3] = var7.rot.x;
                  var5[var8 + 4] = var7.rot.y;
                  var5[var8 + 5] = var7.rot.z;
                  var5[var8 + 6] = var7.rot.w;
                  var5[var8 + 7] = (float)var7.vel.x;
                  var5[var8 + 8] = (float)var7.vel.y;
                  var5[var8 + 9] = (float)var7.vel.z;
               }

               return true;
            }
         }

         return false;
      }
   }

   private void refreshPoseBuffer() {
      if (this.handle != 0L) {
         ByteBuffer var1 = PjmRagdollNative.poseBuffer(this.handle);
         this.poses = var1 != null ? var1.order(ByteOrder.nativeOrder()).asFloatBuffer() : null;
      }
   }

   public boolean isOpen() {
      return this.handle != 0L || !this.simulatedBones.isEmpty();
   }

   @Override
   public void close() {
      if (this.handle != 0L) {
         PjmRagdollNative.worldDestroy(this.handle);
         this.handle = 0L;
         this.poses = null;
      }

      this.simulatedBones.clear();
   }

   private static class JavaBoneState {
      Vec3 pos;
      Quaternionf rot;
      Vec3 vel;
      Vec3 angVel;
      float mass;
      double groundY;

      JavaBoneState(Vec3 var1, Quaternionf var2, float var3, double var4) {
         this.pos = var1;
         this.rot = new Quaternionf(var2);
         this.vel = Vec3.ZERO;
         this.angVel = Vec3.ZERO;
         this.mass = var3;
         this.groundY = var4;
      }
   }
}
