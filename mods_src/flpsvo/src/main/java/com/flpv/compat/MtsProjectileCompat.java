package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.hangar.FLPVHangarIv;
import com.flpv.server.FLPVBases;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeams;
import com.flpv.server.combat.MtsCombatSnapshotService;
import com.flpv.vehicledmg.VehicleDamageGuard;
import com.flpv.vehicledmg.VehicleDamageService;
import com.flpv.vehicledmg.VehicleDamageSettings;
import com.flpv.vehicledmg.VehicleLifecycle;
import com.flpv.vehicledmg.VehicleTeamGuard;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.entity.EntityKineticBullet.EntityResult;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Map.Entry;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.EntityInteractResult;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGroundDeviceFake;
import minecrafttransportsimulator.jsondefs.AJSONPartProvider;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup.CollisionType;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import minecrafttransportsimulator.systems.LanguageSystem;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class MtsProjectileCompat {
   private static final double MINE_VEHICLE_SEARCH_RADIUS = 2.75;
   private static Field taczBulletExplosionField;
   private static Field taczBulletPierceField;
   private static Field fakeGroundDeviceMasterField;
   private static boolean taczBulletFieldsResolved;
   private static boolean fakeGroundDeviceFieldResolved;

   public static boolean isPosInBase(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return true;
         }
      }

      return false;
   }

   private MtsProjectileCompat() {
   }

   public static boolean shouldAbsorbExplosionDamage(Entity var0, DamageSource var1) {
      return ModList.get().isLoaded("mts") && var0 != null && var1 != null && var1.is(DamageTypeTags.IS_EXPLOSION) ? isRidingLiveMtsVehicle(var0) : false;
   }

   public static boolean isExplosionShieldedByVehicle(Vec3 var0, Entity var1) {
      if (ModList.get().isLoaded("mts") && var1 != null && var0 != null) {
         try {
            WrapperEntity var2 = WrapperEntity.getWrapperFor(var1);
            AEntityB_Existing var3 = var2.getEntityRiding();
            EntityVehicleF_Physics var4 = null;
            if (var3 instanceof APart var5) {
               var4 = var5.vehicleOn != null
                  ? var5.vehicleOn
                  : (var5.masterEntity instanceof EntityVehicleF_Physics ? (EntityVehicleF_Physics)var5.masterEntity : null);
            } else if (var3 instanceof EntityVehicleF_Physics) {
               var4 = (EntityVehicleF_Physics)var3;
            }

            if (var4 == null || var4.outOfHealth) {
               return false;
            }

            Point3D var11 = new Point3D(var0.x, var0.y, var0.z);
            Vec3 var6 = var1.getEyePosition();
            Point3D var7 = new Point3D(var6.x, var6.y, var6.z);

            for (BoundingBox var9 : var4.allCollisionBoxes) {
               if (var9.groupDef != null
                  && (var9.groupDef.armorThickness > 0.0F || var9.groupDef.heatArmorThickness > 0.0F)
                  && var9.getIntersection(var11, var7) != null) {
                  return true;
               }
            }
         } catch (Throwable var10) {
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isRidingLiveMtsVehicle(Entity var0) {
      if (ModList.get().isLoaded("mts") && var0 != null) {
         try {
            return isRidingLiveMtsVehicle(WrapperEntity.getWrapperFor(var0));
         } catch (Throwable var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isRidingLiveMtsVehicle(IWrapperEntity var0) {
      if (ModList.get().isLoaded("mts") && var0 != null) {
         try {
            AEntityB_Existing var1 = var0.getEntityRiding();
            EntityVehicleF_Physics var2 = null;
            if (var1 instanceof APart var3) {
               var2 = var3.vehicleOn != null
                  ? var3.vehicleOn
                  : (var3.masterEntity instanceof EntityVehicleF_Physics ? (EntityVehicleF_Physics)var3.masterEntity : null);
            } else if (var1 instanceof EntityVehicleF_Physics) {
               var2 = (EntityVehicleF_Physics)var1;
            }

            return var2 != null && !var2.outOfHealth;
         } catch (Throwable var4) {
            return false;
         }
      } else {
         return false;
      }
   }

   /** MTS 24 exposes the two-argument interaction ray only. The original code
    * called the 25.x overload and swallowed the linkage error for every mine.
    * Keep ATTACK/BULLET filtering, ignored parent and the nearest part. */
   private static EntityInteractResult trace24(WrapperWorld world, Point3D a, Point3D b,
                                               AEntityF_Multipart<?> ignore, CollisionType[] allowed) {
      BoundingBox bounds=new BoundingBox(a,b);
      EntityInteractResult best=null;
      for(int kind=0;kind<2;kind++){
         Iterable<? extends AEntityF_Multipart<?>> entries;
         if(kind==0) entries=world.getEntitiesOfType(EntityVehicleF_Physics.class);
         else entries=world.getEntitiesOfType(minecrafttransportsimulator.entities.instances.EntityPlacedPart.class);
         for(AEntityF_Multipart<?> target:entries){
            if(target==ignore||!target.isValid||target.encompassingBox==null||!target.encompassingBox.intersects(bounds))continue;
            for(BoundingBox box:target.allCollisionBoxes){
               if(box.collisionTypes==null||!box.intersects(bounds))continue;
               boolean eligible=false;
               for(CollisionType type:allowed)if(box.collisionTypes.contains(type)){eligible=true;break;}
               if(!eligible)continue;
               var hit=box.getIntersection(a,b);
               if(hit==null||best!=null&&!a.isFirstCloserThanSecond(hit.position,best.position))continue;
               APart part=target.getPartWithBox(box);
               if(part!=null&&(part==ignore||!part.isValid))continue;
               best=new EntityInteractResult(part==null?target:part,box,hit.position);
            }
         }
      }
      return best;
   }

   public static EntityResult findMultipartHit(Projectile var0, Vec3 var1, Vec3 var2) {
      if (!ModList.get().isLoaded("mts")) {
         return null;
      } else {
         try {
            MtsCombatSnapshotService.SnapshotHit var3 = MtsCombatSnapshotService.findTaczHit(var0, var1, var2);
            if (var3 != null) {
               return new EntityResult(var3.externalEntity(), var3.hitPosition(), false);
            } else {
               WrapperWorld var4 = WrapperWorld.getWrapperFor(var0.level());
               if (var4 == null) {
                  return null;
               } else {
                  AEntityF_Multipart var5 = getIgnoredMultipart(var0.getOwner());
                  Point3D var6 = new Point3D(var1.x, var1.y, var1.z);
                  Point3D var7 = new Point3D(var2.x, var2.y, var2.z);
                  EntityInteractResult var8 = trace24(var4,
                     var6, var7, var5, new CollisionType[]{CollisionType.ATTACK, CollisionType.BULLET}
                  );
                  if (var8 == null) {
                     return null;
                  } else {
                     AEntityF_Multipart var9 = var8.entity instanceof APart ? ((APart)var8.entity).masterEntity : (AEntityF_Multipart)var8.entity;
                     BuilderEntityExisting var10 = InterfaceInterface.toExternal(var9);
                     if (var10 != null && var10.isAlive()) {
                        Vec3 var11 = new Vec3(var8.position.x, var8.position.y, var8.position.z);
                        return new EntityResult(var10, var11, false);
                     } else {
                        return null;
                     }
                  }
               }
            }
         } catch (Throwable var12) {
            return null;
         }
      }
   }

   public static boolean handleTaczGunHit(Pre var0) {
      if (ModList.get().isLoaded("mts") && !var0.getLogicalSide().isClient() && var0.getBullet() instanceof Projectile) {
         Projectile var1 = (Projectile)var0.getBullet();
         boolean var2 = VehicleDamageSettings.enabled();
         if (!var2 && isExplosiveTaczBullet(var1)) {
            return false;
         } else {
            Entity var3 = var0.getHurtEntity();
            if (var3 instanceof BuilderEntityExisting && isMtsVehicleBuilderEntity(var3)) {
               try {
                  AEntityB_Existing var4 = InterfaceInterface.toInternal((BuilderEntityExisting)var3);
                  if (!(var4 instanceof AEntityF_Multipart)) {
                     return false;
                  } else {
                     AEntityF_Multipart var5 = var4 instanceof APart ? ((APart)var4).masterEntity : (AEntityF_Multipart)var4;
                     if (VehicleTeamGuard.refuses(var5, (Entity)(var0.getAttacker() != null ? var0.getAttacker() : var1.getOwner()))) {
                        forceTaczBulletToStop(var1);
                        var0.setCanceled(true);
                        return true;
                     } else {
                        Vec3 var6 = var1.position();
                        Vec3 var7 = var6.add(var1.getDeltaMovement());
                        Point3D var8 = new Point3D(var6.x, var6.y, var6.z);
                        Point3D var9 = new Point3D(var7.x, var7.y, var7.z);
                        if (var2 && var5 instanceof EntityVehicleF_Physics) {
                           Collection var18 = MtsCombatSnapshotService.consumeTaczHitChain(var1, var5);
                           if (var18 == null) {
                              var18 = var5.getHitBoxes(var8, var9, new BoundingBox(var8, var9), true);
                           }

                           try {
                              return VehicleDamageService.onTaczHit(
                                 var0,
                                 var1,
                                 (EntityVehicleF_Physics)var5,
                                 (Collection<BoundingBoxHitResult>)(var18 == null ? Collections.emptyList() : var18),
                                 var6,
                                 var7
                              );
                           } catch (Throwable var16) {
                              FLPV.LOGGER
                                 .error("[VehicleDamage] the TACZ hit could not be processed; it is dropped (no damage) instead of being applied twice", var16);
                              if (!isExplosiveTaczBullet(var1)) {
                                 var0.setCanceled(true);
                              }

                              return true;
                           }
                        } else if (var2 && isExplosiveTaczBullet(var1)) {
                           return false;
                        } else {
                           Collection var10 = MtsCombatSnapshotService.consumeTaczHit(var1, var5);
                           if (var10 == null) {
                              var10 = var5.getHitBoxes(var8, var9, new BoundingBox(var8, var9), true);
                           }

                           if (var10 != null && !var10.isEmpty()) {
                              WrapperEntity var11 = var0.getAttacker() != null
                                 ? WrapperEntity.getWrapperFor(var0.getAttacker())
                                 : (var1.getOwner() != null ? WrapperEntity.getWrapperFor(var1.getOwner()) : null);
                              if (handleGroundDeviceHit(var5, (BoundingBoxHitResult)var10.iterator().next(), var0.getBaseAmount())) {
                                 forceTaczBulletToStop(var1);
                                 var0.setCanceled(true);
                                 return true;
                              } else {
                                 Damage var12 = new Damage(
                                       var0.getBaseAmount(),
                                       null,
                                       null,
                                       var11,
                                       var11 != null ? LanguageSystem.DEATH_BULLET_PLAYER : LanguageSystem.DEATH_BULLET_NULL
                                    )
                                    .ignoreCooldown();
                                 boolean var13 = var5 instanceof EntityVehicleF_Physics && ((EntityVehicleF_Physics)var5).outOfHealth;
                                 var5.attackProjectile(var12, null, var10);
                                 if (var5 instanceof EntityVehicleF_Physics) {
                                    checkVehicleDestruction((EntityVehicleF_Physics)var5, var0.getAttacker(), var13);
                                 }

                                 if (var0.getAttacker() instanceof ServerPlayer) {
                                    ServerPlayer var14 = (ServerPlayer)var0.getAttacker();
                                    FLPVTeam var15 = FLPVTeams.teamOf(var14);
                                    FLPVStats.recordDamage(var14.getUUID(), var14.getGameProfile().getName(), var15, var0.getBaseAmount());
                                 }

                                 forceTaczBulletToStop(var1);
                                 var0.setCanceled(true);
                                 return true;
                              }
                           } else {
                              return false;
                           }
                        }
                     }
                  }
               } catch (Throwable var17) {
                  return false;
               }
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean handleGroundDeviceHit(AEntityF_Multipart<?> var0, BoundingBoxHitResult var1, float var2) {
      APart var3 = var0.getPartWithBox(var1.box);
      if (!(var3 instanceof PartGroundDevice)) {
         return false;
      } else {
         PartGroundDevice var4 = getRealGroundDevice((PartGroundDevice)var3);
         double var5 = var2;
         if (var1.box.groupDef != null && var1.box.groupDef.damageMultiplier != 0.0F) {
            var5 *= var1.box.groupDef.damageMultiplier;
         }

         if (var1.box.groupDef != null && var1.box.groupDef.health != 0) {
            double var7 = var4.getOrCreateVariable("collision_" + (((JSONPart)var4.definition).collisionGroups.indexOf(var1.box.groupDef) + 1) + "_damage").currentValue;
            var4.damageCollisionBox(var1.box, var5);
            if (var7 + var5 >= var1.box.groupDef.health) {
               var4.setFlatState(true);
            }
         } else {
            damagePartOnly(var4, var5);
         }

         return true;
      }
   }

   private static void damagePartOnly(APart var0, double var1) {
      int var3 = ((JSONPart)var0.definition).general.health;
      if (var3 > 0 && !var0.outOfHealth) {
         double var4 = Math.min((double)var3, var0.damageVar.currentValue + var1);
         var0.damageVar.setTo(var4, true);
         if (var4 >= var3 && var0 instanceof PartGroundDevice) {
            ((PartGroundDevice)var0).setFlatState(true);
         }
      } else {
         if (var0 instanceof PartGroundDevice) {
            ((PartGroundDevice)var0).setFlatState(true);
         }
      }
   }

   private static PartGroundDevice getRealGroundDevice(PartGroundDevice var0) {
      if (!(var0 instanceof PartGroundDeviceFake)) {
         return var0;
      } else {
         resolveFakeGroundDeviceField();
         if (fakeGroundDeviceMasterField == null) {
            return var0;
         } else {
            try {
               Object var1 = fakeGroundDeviceMasterField.get(var0);
               return var1 instanceof PartGroundDevice ? (PartGroundDevice)var1 : var0;
            } catch (IllegalArgumentException | ReflectiveOperationException var2) {
               return var0;
            }
         }
      }
   }

   public static boolean attackMultipartShrapnel(Projectile var0, Vec3 var1, Vec3 var2, float var3) {
      return attackMultipartProjectile(var0, var0.getOwner(), var1, var2, var3, false, true, true);
   }

   private static VehicleDamageGuard.Scope scriptedScope() {
      return VehicleDamageSettings.enabled() && VehicleDamageSettings.get().tuning.scriptedBlastsBypassModel ? VehicleDamageGuard.enter() : null;
   }

   public static boolean attackMultipartAirstrikeBlast(Level var0, Vec3 var1, double var2, float var4, Entity var5) {
      boolean var7;
      try (VehicleDamageGuard.Scope var6 = scriptedScope()) {
         var7 = attackMultipartAirstrikeBlastImpl(var0, var1, var2, var4, var5);
      }

      return var7;
   }

   private static boolean attackMultipartAirstrikeBlastImpl(Level var0, Vec3 var1, double var2, float var4, Entity var5) {
      if (ModList.get().isLoaded("mts") && var0 != null && var1 != null) {
         try {
            WrapperWorld var6 = WrapperWorld.getWrapperFor(var0);
            if (var6 == null) {
               return false;
            } else {
               Point3D var7 = new Point3D(var1.x, var1.y, var1.z);
               BoundingBox var8 = new BoundingBox(var7, var2, var2, var2);
               WrapperEntity var9 = var5 != null ? WrapperEntity.getWrapperFor(var5) : null;
               boolean var10 = false;

               for (EntityVehicleF_Physics var12 : new ArrayList<>(var6.getEntitiesOfType(EntityVehicleF_Physics.class))) {
                  if (var12 != null
                     && var12.position != null
                     && !var12.outOfHealth
                     && var12.isValid
                     && (var5 == null || !VehicleTeamGuard.refuses(var12, var5))) {
                     try {
                        double var13 = var12.position.distanceTo(var7);
                        if (!(var13 > var2) || var12.encompassingBox.intersects(var8)) {
                           float var15 = (float)Math.max(0.2, 1.0 - var13 / var2);
                           double var16 = var4 * var15;
                           if (var12.allParts != null) {
                              for (APart var19 : new ArrayList<>(var12.allParts)) {
                                 if (var19 instanceof PartGroundDevice) {
                                    flattenGroundDevice(var19);
                                 }
                              }
                           }

                           int var31 = ((JSONVehicle)var12.definition).general.health;
                           if (var13 <= 18.0) {
                              totalVehicle(var12, var9);
                              checkVehicleDestruction(var12, var5, false);
                              var10 = true;
                           } else {
                              double var32 = var12.damageVar.currentValue;
                              double var21 = var31 - 20.0 - var32;
                              if (var21 > 0.0) {
                                 double var23 = Math.min(var16, var21);
                                 Damage var25 = new Damage(var23, null, null, var9, deathExplosion()).ignoreCooldown();
                                 markExplosive(var25);
                                 boolean var26 = var12.outOfHealth;
                                 var12.attack(var25);
                                 checkVehicleDestruction(var12, var5, var26);
                                 if (var5 instanceof ServerPlayer var27) {
                                    FLPVTeam var28 = FLPVTeams.teamOf(var27);
                                    FLPVStats.recordDamage(var27.getUUID(), var27.getGameProfile().getName(), var28, var23);
                                 }

                                 var10 = true;
                              }
                           }
                        }
                     } catch (Throwable var29) {
                     }
                  }
               }

               return var10;
            }
         } catch (Throwable var30) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean attackMultipartGrenadeBlast(Entity var0, Entity var1, Vec3 var2, double var3, float var5) {
      boolean var7;
      try (VehicleDamageGuard.Scope var6 = scriptedScope()) {
         var7 = attackMultipartGrenadeBlastImpl(var0, var1, var2, var3, var5);
      }

      return var7;
   }

   private static boolean attackMultipartGrenadeBlastImpl(Entity var0, Entity var1, Vec3 var2, double var3, float var5) {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            WrapperWorld var6 = WrapperWorld.getWrapperFor(var0.level());
            if (var6 == null) {
               return false;
            } else {
               Point3D var7 = new Point3D(var2.x, var2.y, var2.z);
               BoundingBox var8 = new BoundingBox(var7, var3, var3, var3);
               WrapperEntity var9 = var1 != null ? WrapperEntity.getWrapperFor(var1) : null;
               boolean var10 = false;

               for (EntityVehicleF_Physics var12 : new ArrayList<>(var6.getEntitiesOfType(EntityVehicleF_Physics.class))) {
                  if (var12 != null
                     && var12.position != null
                     && var12.isValid
                     && var12.encompassingBox.intersects(var8)
                     && (var1 == null || !VehicleTeamGuard.refuses(var12, var1))) {
                     boolean var13 = false;

                     for (BoundingBox var15 : var12.allCollisionBoxes) {
                        if (var15.intersects(var8)) {
                           var13 = true;
                           break;
                        }
                     }

                     if (var13) {
                        boolean var25 = false;
                        if (var12.allParts != null) {
                           for (APart var16 : var12.allParts) {
                              if (var16.position.isDistanceToCloserThan(var7, var3) && flattenGroundDevice(var16)) {
                                 var25 = true;
                              }
                           }
                        }

                        int var27 = ((JSONVehicle)var12.definition).general.health;
                        double var28 = Math.max(0.0, var27 - 30.0 - var12.damageVar.currentValue);
                        if (var28 > 0.0) {
                           double var18 = Math.min((double)var5, var28);
                           Damage var20 = new Damage(var18, null, null, var9, deathExplosion()).ignoreCooldown();
                           markExplosive(var20);
                           boolean var21 = var12.outOfHealth;
                           var12.attack(var20);
                           checkVehicleDestruction(var12, var1, var21);
                           if (var1 instanceof ServerPlayer var22) {
                              FLPVTeam var23 = FLPVTeams.teamOf(var22);
                              FLPVStats.recordDamage(var22.getUUID(), var22.getGameProfile().getName(), var23, var18);
                           }

                           var10 = true;
                        } else if (var25) {
                           var10 = true;
                        }
                     }
                  }
               }

               return var10;
            }
         } catch (Throwable var24) {
            return false;
         }
      }
   }

   public static boolean attackMultipartMineBlast(Entity var0, Entity var1, Vec3 var2, Vec3[] var3, float var4) {
      return attackMultipartMineBlast(var0, var1, var2, var3, var4, false, true);
   }

   public static boolean attackMultipartGroundDeviceMineBlast(Entity var0, Entity var1, Vec3 var2, Vec3[] var3, float var4) {
      return attackMultipartMineBlast(var0, var1, var2, var3, var4, true, false);
   }

   private static boolean attackMultipartMineBlast(Entity var0, Entity var1, Vec3 var2, Vec3[] var3, float var4, boolean var5, boolean var6) {
      boolean var8;
      try (VehicleDamageGuard.Scope var7 = scriptedScope()) {
         var8 = attackMultipartMineBlastImpl(var0, var1, var2, var3, var4, var5, var6);
      }

      return var8;
   }

   private static boolean attackMultipartMineBlastImpl(Entity var0, Entity var1, Vec3 var2, Vec3[] var3, float var4, boolean var5, boolean var6) {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            WrapperWorld var7 = WrapperWorld.getWrapperFor(var0.level());
            if (var7 == null) {
               return false;
            } else {
               Point3D var8 = new Point3D(var2.x, var2.y, var2.z);
               IdentityHashMap<AEntityF_Multipart<?>, Map<BoundingBox, BoundingBoxHitResult>> var9 = new IdentityHashMap<>();

               for (Vec3 var13 : var3) {
                  Point3D var14 = new Point3D(var13.x, var13.y, var13.z);
                  EntityInteractResult var15 = trace24(var7,
                     var8, var14, null, new CollisionType[]{CollisionType.ATTACK, CollisionType.BULLET}
                  );
                  if (var15 != null) {
                     AEntityF_Multipart<?> var16 = var15.entity instanceof APart ? ((APart)var15.entity).masterEntity : (AEntityF_Multipart<?>)var15.entity;
                     BoundingBoxHitResult var17 = var15.box.getIntersection(var8, var14);
                     if (var17 != null && (!var5 || isGroundDeviceBox(var16, var17.box))) {
                        var9.computeIfAbsent(var16, var0x -> new IdentityHashMap<>()).putIfAbsent(var17.box, var17);
                     }
                  }
               }

               if (var6) {
                  addNearbyMineVehicles(var9, var7, var8, 2.75);
               }

               if (var9.isEmpty()) {
                  if (var5) {
                     double var27 = 1.5;
                     BoundingBox var30 = new BoundingBox(var8, var27, var27, var27);

                     for (EntityVehicleF_Physics var34 : new ArrayList<>(var7.getEntitiesOfType(EntityVehicleF_Physics.class))) {
                        if (var34 != null && var34.isValid && var34.encompassingBox != null && var34.encompassingBox.intersects(var30)) {
                           for (APart var40 : var34.allParts) {
                              if (var40 instanceof PartGroundDevice && var40.position.isDistanceToCloserThan(var8, var27)) {
                                 BoundingBoxHitResult var44 = new BoundingBoxHitResult(var40.boundingBox, var8, null);
                                 var9.computeIfAbsent(var34, var0x -> new IdentityHashMap<>()).putIfAbsent(var40.boundingBox, var44);
                              }
                           }
                        }
                     }
                  } else if (var6) {
                     addNearbyMineVehicles(var9, var7, var8, 2.75);
                  }
               }

               if (var9.isEmpty()) {
                  return false;
               } else {
                  if (!var0.level().isClientSide) {
                     WrapperEntity var28 = var1 != null ? WrapperEntity.getWrapperFor(var1) : null;

                     for (Entry<AEntityF_Multipart<?>, Map<BoundingBox, BoundingBoxHitResult>> var31 : ((Map<AEntityF_Multipart<?>, Map<BoundingBox, BoundingBoxHitResult>>)var9).entrySet()) {
                        AEntityF_Multipart<?> var33 = var31.getKey();
                        if (var1 == null || !VehicleTeamGuard.refuses(var33, var1)) {
                           if (var33 instanceof EntityVehicleF_Physics vehicle &&
                               !com.flpv.vehicledmg.VehicleDamageService.isProtected(vehicle,var28) && var6) {
                              ru.front.field.MtsFleet.blast(vehicle,var8,7.5,1.0);
                           }
                           int var35 = ((AJSONPartProvider)var33.definition).general.health;
                           if (!var6) {
                              for (BoundingBoxHitResult var41 : var31.getValue().values()) {
                                 APart var45 = var33.getPartWithBox(var41.box);
                                 if (var45 instanceof PartGroundDevice) {
                                    flattenGroundDevice(var45);
                                 } else {
                                    Damage var18 = new Damage(var4, null, null, var28, deathExplosion()).ignoreCooldown();
                                    boolean var19 = var33 instanceof EntityVehicleF_Physics && ((EntityVehicleF_Physics)var33).outOfHealth;
                                    var33.attackProjectile(var18, null, Collections.singletonList(var41));
                                    if (var33 instanceof EntityVehicleF_Physics) {
                                       checkVehicleDestruction((EntityVehicleF_Physics)var33, var1, var19);
                                    }
                                 }
                              }
                           } else if (isLightMineTarget(var33)) {
                              totalVehicle(var33, var28);
                           } else {
                              for (BoundingBoxHitResult var42 : var31.getValue().values()) {
                                 APart var46 = var33.getPartWithBox(var42.box);
                                 if (var46 != null) {
                                    if (var46 instanceof PartGroundDevice) {
                                       flattenGroundDevice(var46);
                                    } else {
                                       Damage var48 = new Damage(var4, null, null, var28, deathExplosion()).ignoreCooldown();
                                       markExplosive(var48);
                                       var46.attack(var48);
                                    }
                                 } else {
                                    double var47 = var33.damageVar.currentValue;
                                    double var20 = var35 - 40.0 - var47;
                                    if (var20 > 0.0) {
                                       double var22 = Math.min((double)var4, var20);
                                       Damage var24 = new Damage(var22, null, null, var28, deathExplosion()).ignoreCooldown();
                                       markExplosive(var24);
                                       boolean var25 = var33 instanceof EntityVehicleF_Physics && ((EntityVehicleF_Physics)var33).outOfHealth;
                                       var33.attack(var24);
                                       if (var33 instanceof EntityVehicleF_Physics) {
                                          checkVehicleDestruction((EntityVehicleF_Physics)var33, var1, var25);
                                       }
                                    }
                                 }
                              }

                              if (var33.allParts != null) {
                                 for (APart var43 : var33.allParts) {
                                    if (var43.position.isDistanceToCloserThan(var8, 4.5)) {
                                       flattenGroundDevice(var43);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  return true;
               }
            }
         } catch (Throwable var26) {
            return false;
         }
      }
   }

   private static void addNearbyMineVehicles(
      Map<AEntityF_Multipart<?>, Map<BoundingBox, BoundingBoxHitResult>> var0, WrapperWorld var1, Point3D var2, double var3
   ) {
      BoundingBox var5 = new BoundingBox(var2, var3, var3, var3);

      for (EntityVehicleF_Physics var7 : new ArrayList<>(var1.getEntitiesOfType(EntityVehicleF_Physics.class))) {
         if (var7 != null && var7.isValid && var7.encompassingBox != null && var7.encompassingBox.intersects(var5)) {
            boolean var8 = false;

            for (BoundingBox var10 : var7.allCollisionBoxes) {
               if (var10.intersects(var5)) {
                  BoundingBoxHitResult var11 = new BoundingBoxHitResult(var10, var2, null);
                  var0.computeIfAbsent(var7, var0x -> new IdentityHashMap<>()).putIfAbsent(var10, var11);
                  var8 = true;
                  break;
               }
            }

            if (!var8 && isLightMineTarget(var7)) {
               BoundingBoxHitResult var12 = new BoundingBoxHitResult(var7.encompassingBox, var2, null);
               var0.computeIfAbsent(var7, var0x -> new IdentityHashMap<>()).putIfAbsent(var7.encompassingBox, var12);
            }
         }
      }
   }

   private static boolean isLightMineTarget(AEntityF_Multipart<?> var0) {
      int var1 = ((AJSONPartProvider)var0.definition).general.health;
      String var2 = ((AJSONPartProvider)var0.definition).systemName != null ? ((AJSONPartProvider)var0.definition).systemName.toLowerCase() : "";
      return var1 > 0 && (var1 < 310 || var2.contains("tigr") || var2.contains("tiger"));
   }

   private static void totalVehicle(AEntityF_Multipart<?> var0, WrapperEntity var1) {
      int var2 = ((AJSONPartProvider)var0.definition).general.health;
      if (var2 > 0) {
         Damage var3 = new Damage(Math.max(10000.0, var2 + 100.0), null, null, var1, deathExplosion()).ignoreCooldown();
         markExplosive(var3);
         var0.attack(var3);
         if (var0.damageVar.currentValue != var2) {
            var0.damageVar.setTo(var2, true);
         }
      }
   }

   public static boolean hasMtsVehicleInBox(Entity var0, AABB var1) {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            WrapperWorld var2 = WrapperWorld.getWrapperFor(var0.level());
            if (var2 == null) {
               return false;
            }

            Point3D var3 = new Point3D((var1.minX + var1.maxX) / 2.0, (var1.minY + var1.maxY) / 2.0, (var1.minZ + var1.maxZ) / 2.0);
            double var4 = (var1.maxX - var1.minX) / 2.0;
            double var6 = (var1.maxY - var1.minY) / 2.0;
            double var8 = (var1.maxZ - var1.minZ) / 2.0;
            BoundingBox var10 = new BoundingBox(var3, var4, var6, var8);

            for (EntityVehicleF_Physics var12 : new ArrayList<>(var2.getEntitiesOfType(EntityVehicleF_Physics.class))) {
               if (var12 != null && var12.isValid && var12.encompassingBox != null && var12.encompassingBox.intersects(var10)) {
                  for (BoundingBox var14 : var12.allCollisionBoxes) {
                     if (var14.intersects(var10)) {
                        return true;
                     }
                  }
               }
            }
         } catch (Throwable var15) {
         }

         return false;
      }
   }

   public static boolean hasMtsGroundDeviceInBox(Entity var0, AABB var1) {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            WrapperWorld var2 = WrapperWorld.getWrapperFor(var0.level());
            if (var2 == null) {
               return false;
            }

            Point3D var3 = new Point3D((var1.minX + var1.maxX) / 2.0, (var1.minY + var1.maxY) / 2.0, (var1.minZ + var1.maxZ) / 2.0);
            double var4 = (var1.maxX - var1.minX) / 2.0;
            double var6 = (var1.maxY - var1.minY) / 2.0;
            double var8 = (var1.maxZ - var1.minZ) / 2.0;
            BoundingBox var10 = new BoundingBox(var3, var4, var6, var8);

            for (EntityVehicleF_Physics var12 : new ArrayList<>(var2.getEntitiesOfType(EntityVehicleF_Physics.class))) {
               if (var12 != null && var12.isValid && var12.encompassingBox != null && var12.encompassingBox.intersects(var10)) {
                  for (BoundingBox var14 : var12.allCollisionBoxes) {
                     if (var14.intersects(var10) && isGroundDeviceBox(var12, var14)) {
                        return true;
                     }
                  }
               }
            }
         } catch (Throwable var15) {
         }

         return false;
      }
   }

   public static boolean hasMtsGroundDeviceHit(Entity var0, Vec3 var1, Vec3[] var2) {
      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            WrapperWorld var3 = WrapperWorld.getWrapperFor(var0.level());
            if (var3 == null) {
               return false;
            }

            Point3D var4 = new Point3D(var1.x, var1.y, var1.z);

            for (Vec3 var8 : var2) {
               Point3D var9 = new Point3D(var8.x, var8.y, var8.z);
               EntityInteractResult var10 = trace24(var3, var4, var9, null, new CollisionType[]{CollisionType.ATTACK, CollisionType.BULLET});
               if (var10 != null) {
                  AEntityF_Multipart var11 = var10.entity instanceof APart ? ((APart)var10.entity).masterEntity : (AEntityF_Multipart)var10.entity;
                  if (isGroundDeviceBox(var11, var10.box)) {
                     return true;
                  }
               }
            }
         } catch (Throwable var12) {
         }

         return false;
      }
   }

   public static boolean isDamageModelVehicle(Entity var0) {
      if (var0 != null && VehicleDamageSettings.enabled() && isMtsVehicleBuilderEntity(var0)) {
         try {
            return FLPVHangarIv.vehicleOf(var0) != null;
         } catch (Throwable var2) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isMtsBuilderEntity(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         ResourceLocation var1 = ForgeRegistries.ENTITY_TYPES.getKey(var0.getType());
         return var1 != null && var1.getNamespace().equals("mts") && var1.getPath().startsWith("builder_");
      }
   }

   private static boolean attackMultipartProjectile(Entity var0, Entity var1, Vec3 var2, Vec3 var3, float var4, boolean var5, boolean var6) {
      return attackMultipartProjectile(var0, var1, var2, var3, var4, var5, var6, false);
   }

   private static boolean attackMultipartProjectile(Entity var0, Entity var1, Vec3 var2, Vec3 var3, float var4, boolean var5, boolean var6, boolean var7) {
      if (var2 != null) {
         for (MapBase var9 : FLPVBases.all()) {
            if (var2.x >= var9.minX() && var2.x <= var9.maxX() && var2.z >= var9.minZ() && var2.z <= var9.maxZ()) {
               return false;
            }
         }
      }

      if (!ModList.get().isLoaded("mts")) {
         return false;
      } else {
         try {
            Level var21 = var0.level();
            WrapperWorld var22 = WrapperWorld.getWrapperFor(var21);
            if (var22 == null) {
               return false;
            } else {
               Point3D var10 = new Point3D(var2.x, var2.y, var2.z);
               Point3D var11 = new Point3D(var3.x, var3.y, var3.z);
               AEntityF_Multipart var12 = getIgnoredMultipart(var1);
               EntityInteractResult var13 = trace24(var22,
                  var10, var11, var12, new CollisionType[]{CollisionType.ATTACK, CollisionType.BULLET}
               );
               if (var13 == null) {
                  return false;
               } else {
                  AEntityF_Multipart var14 = var13.entity instanceof APart ? ((APart)var13.entity).masterEntity : (AEntityF_Multipart)var13.entity;
                  Collection<BoundingBoxHitResult> var15 = var14.getHitBoxes(var10, var11, new BoundingBox(var10, var11), true);
                  if (var15 == null || var15.isEmpty()) {
                     return false;
                  } else if (var1 != null && VehicleTeamGuard.refuses(var14, var1)) {
                     return true;
                  } else {
                     ArrayList<BoundingBoxHitResult> var16 = new ArrayList<>();

                     for (BoundingBoxHitResult var18 : var15) {
                        if (!var7 || isGroundDeviceBox(var14, var18.box)) {
                           if (var6 && isArmoredBox(var18.box)) {
                              break;
                           }

                           var16.add(var18);
                        }
                     }

                     if (var16.isEmpty()) {
                        return false;
                     } else if (var7) {
                        if (!var21.isClientSide) {
                           for (BoundingBoxHitResult var26 : var16) {
                              if (VehicleDamageSettings.enabled() && var6 && !var5 && var14 instanceof EntityVehicleF_Physics) {
                                 VehicleDamageService.fragmentOnWheel(
                                    (EntityVehicleF_Physics)var14, var26, var4, var1 != null ? WrapperEntity.getWrapperFor(var1) : null, var1
                                 );
                              } else {
                                 flattenGroundDevice(var14.getPartWithBox(var26.box));
                              }
                           }
                        }

                        return true;
                     } else {
                        if (!var21.isClientSide) {
                           WrapperEntity var23 = var1 != null ? WrapperEntity.getWrapperFor(var1) : null;
                           Damage var25 = new Damage(var4, null, null, var23, deathExplosion()).ignoreCooldown();
                           if (var5) {
                              markExplosive(var25);
                           }

                           boolean var19 = var14 instanceof EntityVehicleF_Physics && ((EntityVehicleF_Physics)var14).outOfHealth;
                           var14.attackProjectile(var25, null, var16);
                           if (var14 instanceof EntityVehicleF_Physics) {
                              checkVehicleDestruction((EntityVehicleF_Physics)var14, var1, var19);
                           }
                        }

                        return true;
                     }
                  }
               }
            }
         } catch (Throwable var20) {
            return false;
         }
      }
   }

   private static AEntityF_Multipart<?> getIgnoredMultipart(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         AEntityB_Existing var1 = WrapperEntity.getWrapperFor(var0).getEntityRiding();
         if (var1 instanceof APart) {
            return ((APart)var1).masterEntity;
         } else {
            return var1 instanceof AEntityF_Multipart ? (AEntityF_Multipart)var1 : null;
         }
      }
   }

   private static boolean isArmoredBox(BoundingBox var0) {
      return var0.groupDef != null && (var0.groupDef.armorThickness > 0.0F || var0.groupDef.heatArmorThickness > 0.0F);
   }

   private static boolean isGroundDeviceBox(AEntityF_Multipart<?> var0, BoundingBox var1) {
      return var0.getPartWithBox(var1) instanceof PartGroundDevice;
   }

   private static boolean flattenGroundDevice(APart var0) {
      if (var0 instanceof PartGroundDevice) {
         ((PartGroundDevice)var0).setFlatState(true);
         return true;
      } else {
         return false;
      }
   }

   private static boolean isMtsVehicleBuilderEntity(Entity var0) {
      if (var0 == null) {
         return false;
      } else {
         ResourceLocation var1 = ForgeRegistries.ENTITY_TYPES.getKey(var0.getType());
         return var1 != null && var1.getNamespace().equals("mts") && var1.getPath().equals("builder_existing");
      }
   }

   private static boolean isExplosiveTaczBullet(Entity var0) {
      if (!(var0 instanceof EntityKineticBullet)) {
         return false;
      } else {
         resolveTaczBulletFields();
         if (taczBulletExplosionField == null) {
            return false;
         } else {
            try {
               return taczBulletExplosionField.getBoolean(var0);
            } catch (IllegalArgumentException | ReflectiveOperationException var2) {
               return false;
            }
         }
      }
   }

   private static void forceTaczBulletToStop(Entity var0) {
      if (var0 instanceof EntityKineticBullet) {
         resolveTaczBulletFields();
         if (taczBulletPierceField != null) {
            try {
               taczBulletPierceField.setInt(var0, 1);
            } catch (IllegalArgumentException | ReflectiveOperationException var2) {
            }
         }
      }
   }

   private static void resolveTaczBulletFields() {
      if (!taczBulletFieldsResolved) {
         taczBulletFieldsResolved = true;

         try {
            taczBulletExplosionField = EntityKineticBullet.class.getDeclaredField("explosion");
            taczBulletExplosionField.setAccessible(true);
         } catch (NoSuchFieldException var2) {
            taczBulletExplosionField = null;
         }

         try {
            taczBulletPierceField = EntityKineticBullet.class.getDeclaredField("pierce");
            taczBulletPierceField.setAccessible(true);
         } catch (NoSuchFieldException var1) {
            taczBulletPierceField = null;
         }
      }
   }

   private static void resolveFakeGroundDeviceField() {
      if (!fakeGroundDeviceFieldResolved) {
         fakeGroundDeviceFieldResolved = true;

         try {
            fakeGroundDeviceMasterField = PartGroundDeviceFake.class.getDeclaredField("masterPart");
            fakeGroundDeviceMasterField.setAccessible(true);
         } catch (NoSuchFieldException var1) {
            fakeGroundDeviceMasterField = null;
         }
      }
   }

   private static void checkVehicleDestruction(EntityVehicleF_Physics var0, Entity var1, boolean var2) {
      if (VehicleDamageSettings.enabled()) {
         VehicleLifecycle.afterDamage(var0, var1);
      } else {
         if (var0 != null && var0.outOfHealth && !var2 && var1 instanceof ServerPlayer var3) {
            FLPVTeam var4 = FLPVTeams.teamOf(var3);
            FLPVStats.recordVehicleKill(var3.getUUID(), var3.getGameProfile().getName(), var4);
            int var5 = FLPVLevels.getXpVehicleDestroy();
            FLPVLevels.addLevel(var1.getUUID(), var5, "Уничтожение Техники");
         }
      }
   }

   private static LanguageEntry deathExplosion() {
      try {
         return (LanguageEntry)LanguageSystem.class.getField("DEATH_EXPLOSION_NULL").get(null);
      } catch (Throwable var1) {
         return LanguageSystem.DEATH_BULLET_NULL;
      }
   }

   private static void markExplosive(Damage var0) {
      var0.setExplosive();

      try {
         Damage.class.getMethod("bypassIgnoredExplosiveDamage").invoke(var0);
      } catch (Throwable var2) {
      }
   }
}
