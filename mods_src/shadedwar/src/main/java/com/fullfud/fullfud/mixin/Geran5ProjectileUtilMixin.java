package com.fullfud.fullfud.mixin;

import com.fullfud.fullfud.common.entity.Geran5CollisionBox;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Geran5HitGeometry;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ProjectileUtil.class})
public abstract class Geran5ProjectileUtilMixin {
   @Redirect(
      method = {"getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;", "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"
      ),
      require = 2
   )
   private static AABB fullfud$meshBox(Entity candidate) {
      return (AABB)(candidate instanceof Geran5Entity geran ? new Geran5CollisionBox(geran) : candidate.getBoundingBox());
   }

   private static void fullfud$finish(Entity shooter, Vec3 start, Vec3 end, CallbackInfoReturnable<EntityHitResult> ci) {
      if (ci.getReturnValue() != null && ((EntityHitResult)ci.getReturnValue()).getEntity() instanceof Geran5Entity geran) {
         Geran5HitGeometry.Hit hit = Geran5HitGeometry.clip(geran, start, end);
         if (hit == null) {
            ci.setReturnValue(null);
            return;
         }

         geran.rememberRayHit(shooter, start, end);
         ci.setReturnValue(new EntityHitResult(geran, hit.position()));
      }
   }

   @Inject(
      method = {"getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 1
   )
   private static void fullfud$preciseProjectile(
      Level level, Entity shooter, Vec3 start, Vec3 end, AABB area, Predicate<Entity> filter, float inflation, CallbackInfoReturnable<EntityHitResult> ci
   ) {
      fullfud$finish(shooter, start, end, ci);
   }

   @Inject(
      method = {"getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 1
   )
   private static void fullfud$preciseHitscan(
      Entity shooter, Vec3 start, Vec3 end, AABB area, Predicate<Entity> filter, double distance, CallbackInfoReturnable<EntityHitResult> ci
   ) {
      fullfud$finish(shooter, start, end, ci);
   }
}
