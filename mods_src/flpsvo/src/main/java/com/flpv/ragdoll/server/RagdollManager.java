package com.flpv.ragdoll.server;

import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.core.PhysicsWorld;
import com.flpv.ragdoll.entity.FLPVRagdollEntities;
import com.flpv.ragdoll.entity.RagdollEntity;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "flpv"
)
public final class RagdollManager {
   public static final double KNOCKDOWN_PUSH_STRENGTH = 3.0;
   public static final double KNOCKDOWN_SPIN_STRENGTH = 6.0;

   private RagdollManager() {
   }

   public static RagdollEntity spawnFor(ServerPlayer var0) {
      return spawnFor(var0, null);
   }

   public static RagdollEntity spawnFor(ServerPlayer var0, @Nullable DamageSource var1) {
      return spawnAt((ServerLevel)var0.level(), var0, var0.position(), var1);
   }

   public static RagdollEntity spawnAt(ServerLevel var0, ServerPlayer var1, Vec3 var2, @Nullable DamageSource var3) {
      RagdollEntity var4 = new RagdollEntity((EntityType<? extends RagdollEntity>)FLPVRagdollEntities.RAGDOLL.get(), var0);
      Vec3 var5 = resolveSpawnFeet(var0, var1, var2);
      var4.setPos(var5.x, var5.y, var5.z);
      PhysicsWorld var6 = PhysicsWorlds.of(var0, var5);
      long[] var7 = var6.spawnHumanoid(var5, spawnRotation(var1), Vec3.ZERO);
      var4.bindPhysics(var6, var7, var4.getId());
      var4.setDespawnTicks(12000);
      var4.setOwnerProfile(var1.getGameProfile());

      for (EquipmentSlot var11 : EquipmentSlot.values()) {
         var4.setItemSlot(var11, var1.getItemBySlot(var11).copy());
      }

      var4.setCurioItems(CuriosSnapshot.capture(var1, 16));
      var4.markAsCorpse();
      var4.populateCorpseInventory(var1);
      var4.applyPoseToEntity();
      var0.addFreshEntity(var4);
      applyDeathImpulse(var4, var3 == null ? null : var3.getSourcePosition());
      return var4;
   }

   private static Quaternionf spawnRotation(ServerPlayer var0) {
      float var1 = var0.isCrouching() ? -22.0F : 0.0F;
      return new Quaternionf().rotateY(-var0.yBodyRot * (float) (Math.PI / 180.0)).rotateX(var1 * (float) (Math.PI / 180.0));
   }

   private static Vec3 resolveSpawnFeet(ServerLevel var0, ServerPlayer var1, Vec3 var2) {
      double var3 = var1.getBbWidth() * 0.5;
      double var5 = var1.getBbHeight();
      double[][] var7 = new double[][]{
         {0.0, 0.0},
         {0.2, 0.0},
         {-0.2, 0.0},
         {0.0, 0.2},
         {0.0, -0.2},
         {0.2, 0.2},
         {0.2, -0.2},
         {-0.2, 0.2},
         {-0.2, -0.2},
         {0.4, 0.0},
         {-0.4, 0.0},
         {0.0, 0.4},
         {0.0, -0.4}
      };

      for (double var8 = 0.0; var8 <= 0.75; var8 += 0.25) {
         for (double[] var13 : var7) {
            Vec3 var14 = var2.add(var13[0], var8, var13[1]);
            AABB var15 = new AABB(
               var14.x - var3, var14.y, var14.z - var3, var14.x + var3, var14.y + var5, var14.z + var3
            );
            if (var0.noCollision(var1, var15)) {
               return var14;
            }
         }
      }

      return var2;
   }

   public static void applyDeathImpulse(RagdollEntity var0, @Nullable Vec3 var1) {
      Vec3 var2 = var0.pose().bonePos(BonePart.TORSO);
      if (var1 == null) {
         var0.launch(new Vec3(0.0, 1.5, 0.0), Vec3.ZERO);
      } else {
         Vec3 var3 = new Vec3(var2.x - var1.x, 0.0, var2.z - var1.z);
         Vec3 var4 = var3.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : var3.normalize();
         Vec3 var5 = var4.scale(3.0).add(0.0, 1.5, 0.0);
         Vec3 var6 = var1.subtract(var2).cross(var4).scale(6.0);
         var0.launch(var5, var6);
      }
   }
}
