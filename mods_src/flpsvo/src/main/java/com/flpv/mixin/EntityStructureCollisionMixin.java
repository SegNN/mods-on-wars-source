package com.flpv.mixin;

import com.flpv.data.StructureCollisionWorld;
import java.util.List;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({Entity.class})
public abstract class EntityStructureCollisionMixin {
   @ModifyVariable(
      method = {"m_6478_"},
      at = @At("STORE"),
      index = 3,
      remap = false
   )
   private Vec3 flpv$collideWithStructures(Vec3 var1, MoverType var2, Vec3 var3) {
      Entity var4 = (Entity)(Object)this;
      if (var1 != null
         && !(var1.lengthSqr() < 1.0E-14)
         && !var4.isSpectator()
         && !var4.getClass().getName().startsWith("mcinterface")
         && !var4.getClass().getName().startsWith("minecrafttransportsimulator")
         && !var4.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")) {
         AABB var5 = var4.getBoundingBox();
         List<VoxelShape> var6 = StructureCollisionWorld.movementShapes(var4.level(), var5.expandTowards(var1).inflate(1.0E-7));
         if (var6.isEmpty()) {
            return var1;
         } else {
            Vec3 var7 = flpv$resolve(var1, var5, var6);
            double var8 = var4.getStepHeight();
            boolean var10 = Math.abs(var7.x - var1.x) > 1.0E-7 || Math.abs(var7.z - var1.z) > 1.0E-7;
            if (var10 && !(var8 <= 0.0) && (var4.onGround() || var1.y < 0.0 && var7.y != var1.y)) {
               var6 = StructureCollisionWorld.movementShapes(var4.level(), var5.expandTowards(var1.x, var8, var1.z).inflate(1.0E-7));
               double var11 = Shapes.collide(Axis.Y, var5, var6, var8);
               AABB var13 = var5.move(0.0, var11, 0.0);
               Vec3 var14 = flpv$resolve(new Vec3(var1.x, 0.0, var1.z), var13, var6);
               if (var14.horizontalDistanceSqr() <= var7.horizontalDistanceSqr() + 1.0E-9) {
                  return var7;
               } else {
                  var13 = var13.move(var14.x, 0.0, var14.z);
                  double var15 = Shapes.collide(Axis.Y, var13, var6, -var11);
                  return var4.level().noCollision(var4, var13.move(0.0, var15, 0.0).deflate(1.0E-6))
                     ? new Vec3(var14.x, var11 + var15, var14.z)
                     : var7;
               }
            } else {
               return var7;
            }
         }
      } else {
         return var1;
      }
   }

   private static Vec3 flpv$resolve(Vec3 var0, AABB var1, List<VoxelShape> var2) {
      double var3 = var0.x;
      double var5 = var0.y;
      double var7 = var0.z;
      if (var5 != 0.0) {
         var5 = Shapes.collide(Axis.Y, var1, var2, var5);
         if (var5 != 0.0) {
            var1 = var1.move(0.0, var5, 0.0);
         }
      }

      boolean var9 = Math.abs(var3) < Math.abs(var7);
      if (var9 && var7 != 0.0) {
         var7 = Shapes.collide(Axis.Z, var1, var2, var7);
         if (var7 != 0.0) {
            var1 = var1.move(0.0, 0.0, var7);
         }
      }

      if (var3 != 0.0) {
         var3 = Shapes.collide(Axis.X, var1, var2, var3);
         if (!var9 && var3 != 0.0) {
            var1 = var1.move(var3, 0.0, 0.0);
         }
      }

      if (!var9 && var7 != 0.0) {
         var7 = Shapes.collide(Axis.Z, var1, var2, var7);
      }

      return new Vec3(var3, var5, var7);
   }
}
