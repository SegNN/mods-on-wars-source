package com.fullfud.fullfud.mixin.compat;

import com.fullfud.fullfud.common.entity.Geran5RayTrace;
import com.fullfud.fullfud.common.entity.Geran5ShotContext;
import com.fullfud.fullfud.core.MtsGeranHitBridge;
import com.fullfud.fullfud.core.QmpManpadCompat;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.blocks.components.ABlockBase.Axis;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.Surrogate;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"minecrafttransportsimulator.entities.instances.EntityBullet"},
   remap = false
)
public abstract class MtsBulletMixin {
   @Shadow
   private Point3D targetPosition;
   @Shadow
   private IWrapperEntity externalEntityTargeted;

   @Inject(
      method = {"update"},
      at = {@At("HEAD")},
      require = 1
   )
   private void fullfud$updateShahedGuidance(CallbackInfo ci) {
      MtsGeranHitBridge.begin((EntityBullet)(Object)this);
      this.targetPosition = QmpManpadCompat.guideMissile((EntityBullet)(Object)this, this.targetPosition, this.externalEntityTargeted);
   }

   @Inject(
      method = {"update"},
      at = {@At("RETURN")},
      require = 1
   )
   private void fullfud$endRay(CallbackInfo ci) {
      MtsGeranHitBridge.end();
   }

   @Redirect(
      method = {"update"},
      at = @At(
         value = "INVOKE",
         target = "Lminecrafttransportsimulator/mcinterface/IWrapperEntity;getBounds()Lminecrafttransportsimulator/baseclasses/BoundingBox;",
         ordinal = 2
      ),
      require = 0
   )
   private BoundingBox fullfud$meshEntry(IWrapperEntity entity) {
      return MtsGeranHitBridge.collisionBounds(entity, (EntityBullet)(Object)this);
   }

   @Redirect(
      method = {"update"},
      at = @At(
         value = "INVOKE",
         target = "Lminecrafttransportsimulator/mcinterface/IWrapperEntity;getPosition()Lminecrafttransportsimulator/baseclasses/Point3D;"
      ),
      slice = @Slice(
         from = @At(
            value = "INVOKE",
            target = "Lminecrafttransportsimulator/mcinterface/AWrapperWorld;attackEntities(Lminecrafttransportsimulator/baseclasses/Damage;Lminecrafttransportsimulator/baseclasses/Point3D;Z)Ljava/util/List;"
         )
      ),
      require = 0
   )
   private Point3D fullfud$iv24CollisionPosition(IWrapperEntity entity) {
      return MtsGeranHitBridge.collisionPosition(entity, (EntityBullet)(Object)this);
   }

   @Inject(
      method = {"performGenericHitLogic"},
      at = {@At("HEAD")},
      require = 1
   )
   private static void fullfud$beginExplosion(
      PartGun gun, int bulletNumber, Point3D position, RotationMatrix rotation, Axis side, HitType type, CallbackInfo ci
   ) {
      Geran5ShotContext.begin(Geran5RayTrace.shotId(gun.uniqueUUID, bulletNumber));
   }

   @Inject(
      method = {"performGenericHitLogic"},
      at = {@At("RETURN")},
      require = 1
   )
   private static void fullfud$endExplosion(PartGun gun, int bulletNumber, Point3D position, RotationMatrix rotation, Axis side, HitType type, CallbackInfo ci) {
      Geran5ShotContext.end();
   }

   @Surrogate
   private static void fullfud$beginExplosion(PartGun gun, int bulletNumber, Point3D position, Axis side, HitType type, CallbackInfo ci) {
      Geran5ShotContext.begin(Geran5RayTrace.shotId(gun.uniqueUUID, bulletNumber));
   }

   @Surrogate
   private static void fullfud$endExplosion(PartGun gun, int bulletNumber, Point3D position, Axis side, HitType type, CallbackInfo ci) {
      Geran5ShotContext.end();
   }
}
