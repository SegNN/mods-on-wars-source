package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVTeams;
import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.AttachmentModel;
import com.flpv.vehicledmg.model.AttachmentSpec;
import com.flpv.vehicledmg.model.BlastModel;
import com.flpv.vehicledmg.model.ClassProfile;
import com.flpv.vehicledmg.model.HealthStage;
import com.flpv.vehicledmg.model.HitOutcome;
import com.flpv.vehicledmg.model.HitResolver;
import com.flpv.vehicledmg.model.PenetrationModel;
import com.flpv.vehicledmg.model.VehicleDamageConfig;
import com.flpv.vehicledmg.model.ZoneType;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import mcinterface1201.InterfaceInterface;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartEngine;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import minecrafttransportsimulator.entities.instances.PartGun;
import minecrafttransportsimulator.jsondefs.AJSONInteractableEntity;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONPart;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import minecrafttransportsimulator.systems.LanguageSystem;
import minecrafttransportsimulator.systems.LanguageSystem.LanguageEntry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class VehicleDamageService {
   private VehicleDamageService() {
   }

   public static long tick(EntityVehicleF_Physics var0) {
      try {
         Entity var1 = VehicleState.of(var0).builder();
         if (var1 != null && var1.level().getServer() != null) {
            return var1.level().getServer().getTickCount();
         }
      } catch (Throwable var2) {
      }

      return var0.ticksExisted;
   }

   public static EntityVehicleF_Physics rootVehicle(AEntityE_Interactable<?> var0) {
      if (var0 instanceof EntityVehicleF_Physics) {
         return (EntityVehicleF_Physics)var0;
      } else {
         return var0 instanceof APart ? ((APart)var0).vehicleOn : null;
      }
   }

   private static ServerLevel levelOf(EntityVehicleF_Physics var0) {
      Entity var1 = VehicleState.of(var0).builder();
      return var1 != null && var1.level() instanceof ServerLevel var2 ? var2 : null;
   }

   private static Entity entityOf(IWrapperEntity var0) {
      try {
         return var0 instanceof WrapperEntity ? InterfaceInterface.toExternal((WrapperEntity)var0) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   public static boolean isProtected(EntityVehicleF_Physics var0, IWrapperEntity var1) {
      try {
         return !FLPVServerEvents.isInsideAnyBase(var0.position.x, var0.position.z) ? false : var1 == null || !FLPVServerEvents.isOperatorId(var1.getID());
      } catch (Throwable var3) {
         return false;
      }
   }

   private static LanguageEntry languageFor(IWrapperEntity var0, boolean var1) {
      if (var1) {
         try {
            return (LanguageEntry)LanguageSystem.class.getField("DEATH_EXPLOSION_NULL").get(null);
         } catch (Throwable var3) {
         }
      }

      return var0 != null ? LanguageSystem.DEATH_BULLET_PLAYER : LanguageSystem.DEATH_BULLET_NULL;
   }

   private static HitReport newReport(EntityVehicleF_Physics var0, AmmoInfo var1, String var2, Point3D var3) {
      HitReport var4 = new HitReport();
      var4.source = var2;
      var4.vehicle = VehicleProfiles.modelId(var0);
      var4.vehicleClass = VehicleProfiles.classOf(var0).name();
      var4.ammo = var1 != null ? var1.label + "/" + var1.ammoClass : "-";
      var4.ammoClass = var1 != null && var1.ammoClass != null ? var1.ammoClass : AmmoClass.UNKNOWN;
      var4.baseDamage = var1 != null ? var1.baseDamage : 0.0;
      if (var3 != null) {
         var4.x = var3.x;
         var4.y = var3.y;
         var4.z = var3.z;
      } else {
         var4.x = var0.position.x;
         var4.y = var0.position.y + 1.0;
         var4.z = var0.position.z;
      }

      return var4;
   }

   private static void finish(EntityVehicleF_Physics var0, HitReport var1) {
      var1.healthLeftPercent = VehicleLifecycle.healthLeft(var0) * 100.0;
      var1.stage = VehicleLifecycle.stageOf(var0).name();
      VehicleState.of(var0).lastHitSummary = var1.headline();
      ServerLevel var2 = levelOf(var0);
      VehicleDiagnostics.emit(var1, var2);

      try {
         HitEffects.play(var2, var1);
      } catch (Throwable var4) {
      }
   }

   public static double applyHull(EntityVehicleF_Physics var0, double var1, IWrapperEntity var3, boolean var4) {
      if (!(var1 <= 0.001) && var0.isValid) {
         double var5 = var0.damageVar.currentValue;

         try (VehicleDamageGuard.Scope var7 = VehicleDamageGuard.enter()) {
            Damage var8 = new Damage(var1, null, null, var3, languageFor(var3, var4)).ignoreCooldown();
            var0.attack(var8);
         } catch (Throwable var12) {
            FLPV.LOGGER.warn("[VehicleDamage] applying hull damage failed", var12);
         }

         return Math.max(0.0, var0.damageVar.currentValue - var5);
      } else {
         return 0.0;
      }
   }

   private static void recordStats(Entity var0, double var1) {
      if (var1 > 0.0 && var0 instanceof ServerPlayer var3) {
         try {
            FLPVTeam var4 = FLPVTeams.teamOf(var3);
            FLPVStats.recordDamage(var3.getUUID(), var3.getGameProfile().getName(), var4, (float)var1);
         } catch (Throwable var5) {
         }
      }
   }

   public static VehicleDamageService.RayResult applyRay(
      EntityVehicleF_Physics var0, AmmoInfo var1, Collection<BoundingBoxHitResult> var2, Point3D var3, IWrapperEntity var4, Entity var5, String var6
   ) {
      Point3D var7 = null;
      if (var2 != null && !var2.isEmpty()) {
         var7 = ((BoundingBoxHitResult)var2.iterator().next()).position;
      }

      HitReport var8 = newReport(var0, var1, var6, var7);
      VehicleState var9 = VehicleState.of(var0);
      var9.rebind();
      ClassProfile var10 = VehicleProfiles.profile(var0);
      if (var9.isDestroyed()) {
         var8.result = HitReport.Result.IGNORED;
         var8.reason = "обгоревший остов: повторные попадания не вызывают повторного взрыва и урона";
         finish(var0, var8);
         return new VehicleDamageService.RayResult(var8, null);
      } else if (isProtected(var0, var4)) {
         var8.result = HitReport.Result.IGNORED;
         var8.reason = "техника на территории базы: урон запрещён";
         finish(var0, var8);
         return new VehicleDamageService.RayResult(var8, null);
      } else if (VehicleTeamGuard.refuses(var0, var4, var5)) {
         var8.result = HitReport.Result.IGNORED;
         var8.reason = "в технике союзник стрелявшего: урон по своим запрещён";
         finish(var0, var8);
         return new VehicleDamageService.RayResult(var8, null);
      } else {
         List<ZoneResolver.Resolved> var11 = ZoneResolver.resolve(var0, var2, var3, var9);
         ArrayList var12 = new ArrayList(var11.size());

         for (ZoneResolver.Resolved var14 : var11) {
            var12.add(var14.surface);
         }

         double var20 = VehicleProfiles.maxHealth(var0);
         HitOutcome var15 = HitResolver.resolve(var1.ammoClass, var1.spec, var1.baseDamage, var1.penetrationMm, var20, var10, var12);
         var8.lines.addAll(List.of(var15.describe().split("\n")));

         for (HitOutcome.Step var17 : var15.steps) {
            int var18 = var17.surface.index;
            if (var17.integrityDamage > 0.0 && var18 >= 0 && var18 < var11.size()) {
               String var19 = ((ZoneResolver.Resolved)var11.get(var18)).groupKey();
               if (var19 != null) {
                  var9.addGroup(var19, var17.integrityDamage);
               }
            }
         }

         for (HitOutcome.ComponentHit var23 : var15.components) {
            ZoneResolver.Resolved var24 = var23.index >= 0 && var23.index < var11.size() ? (ZoneResolver.Resolved)var11.get(var23.index) : null;
            ComponentEffects.apply(var0, var9, var10, var24, var23, var8);
         }

         double var22 = applyHull(var0, var15.hullDamage, var4, false);
         var8.hullDamage = var22;
         recordStats(var5, var22);
         if (!var15.steps.isEmpty()) {
            HitOutcome.Step var25 = var15.steps.get(0);
            var8.zone = var25.surface.zone.russian();
            var8.zoneType = var25.surface.zone;
            var8.result = mapResult(var15, var25.outcome.kind);
         }

         if (!var15.noDamageReason.isEmpty()) {
            var8.reason = var15.noDamageReason;
         }

         VehicleLifecycle.afterDamage(var0, var5);
         finish(var0, var8);
         return new VehicleDamageService.RayResult(var8, var15);
      }
   }

   private static HitReport.Result mapResult(HitOutcome var0, PenetrationModel.Kind var1) {
      if (var0.penetratedAnything) {
         return HitReport.Result.PENETRATED;
      } else {
         switch (var1) {
            case PARTIAL:
               return HitReport.Result.PARTIAL;
            case RICOCHET:
               return HitReport.Result.RICOCHET;
            case PASSED:
               return HitReport.Result.PASSED;
            default:
               return HitReport.Result.BLOCKED;
         }
      }
   }

   public static boolean onTaczHit(Pre var0, Projectile var1, EntityVehicleF_Physics var2, Collection<BoundingBoxHitResult> var3, Vec3 var4, Vec3 var5) {
      VehicleDamageConfig var6 = VehicleDamageSettings.get();
      long var7 = tick(var2);
      Object var9 = var0.getAttacker() != null ? var0.getAttacker() : var1.getOwner();
      WrapperEntity var10 = null;

      try {
         if (var9 != null) {
            var10 = WrapperEntity.getWrapperFor((Entity)var9);
         }
      } catch (Throwable var20) {
      }

      boolean var11 = TaczBulletAccess.isExplosive(var1);
      String var12 = TaczBulletAccess.ammoId(var1);
      String var13 = var0.getGunId() != null ? var0.getGunId().toString() : "";
      double var14 = TaczBulletAccess.explosionRadius(var1);
      AmmoClass var16 = var6.classifyTacz(var12, var13, var0.getBaseAmount(), var11, var14);
      AmmoInfo var17 = new AmmoInfo(
         var16,
         var6.ammo(var16),
         var0.getBaseAmount(),
         var6.ammo(var16).penetrationMm,
         var12.isEmpty() ? var13 : var12,
         var11,
         var14,
         TaczBulletAccess.explosionDamage(var1)
      );
      if (var6.tuning.dedupeBullets && !VehicleDamageGuard.firstHit(var1.getUUID(), var2.uniqueUUID, var7)) {
         var0.setCanceled(true);
         HitReport var21 = newReport(var2, var17, "TACZ", var3.isEmpty() ? null : ((BoundingBoxHitResult)var3.iterator().next()).position);
         var21.result = HitReport.Result.DUPLICATE;
         var21.reason = "тот же снаряд уже был применён к этой технике: повторное событие отброшено";
         finish(var2, var21);
         return true;
      } else {
         Point3D var18 = new Point3D(var5.x - var4.x, var5.y - var4.y, var5.z - var4.z);
         if (var3 == null || var3.isEmpty()) {
            var0.setCanceled(true);
            HitReport var23 = newReport(var2, var17, "TACZ", null);
            var23.result = HitReport.Result.IGNORED;
            var23.reason = "в траектории нет ни одного хитбокса техники (попадание по оболочке без коллизии)";
            finish(var2, var23);
            TaczBulletAccess.stop(var1);
            return true;
         } else if (var11 && var16.isAreaEffect()) {
            VehicleDamageGuard.swallowHurtsOf(var2.uniqueUUID, var7);
            HitReport var22 = newReport(var2, var17, "TACZ", ((BoundingBoxHitResult)var3.iterator().next()).position);
            var22.result = HitReport.Result.BLAST;
            var22.reason = "взрывной боеприпас: урон нанесёт взрыв, прямой удар не считается отдельно";
            finish(var2, var22);
            return true;
         } else {
            VehicleDamageService.RayResult var19 = applyRay(var2, var17, var3, var18, var10, (Entity)var9, "TACZ");
            if (var11) {
               VehicleDamageGuard.swallowHurtsOf(var2.uniqueUUID, var7);
               VehicleDamageGuard.markBlastResolved(var2.uniqueUUID, var7);
               TaczBulletAccess.stop(var1);
            } else {
               var0.setCanceled(true);
               if (var19.outcome == null || !var19.outcome.exited) {
                  TaczBulletAccess.stop(var1);
               }
            }

            return true;
         }
      }
   }

   private static double distanceToHull(EntityVehicleF_Physics var0, Point3D var1) {
      double var2 = Double.MAX_VALUE;

      try {
         for (BoundingBox var5 : var0.collisionBoxes) {
            double var6 = Math.max(Math.abs(var1.x - var5.globalCenter.x) - var5.widthRadius, 0.0);
            double var8 = Math.max(Math.abs(var1.y - var5.globalCenter.y) - var5.heightRadius, 0.0);
            double var10 = Math.max(Math.abs(var1.z - var5.globalCenter.z) - var5.depthRadius, 0.0);
            var2 = Math.min(var2, var6 * var6 + var8 * var8 + var10 * var10);
         }
      } catch (Throwable var12) {
      }

      if (var2 == Double.MAX_VALUE) {
         double var13 = var1.x - var0.position.x;
         double var14 = var1.y - var0.position.y;
         double var15 = var1.z - var0.position.z;
         return Math.sqrt(var13 * var13 + var14 * var14 + var15 * var15);
      } else {
         return Math.sqrt(var2);
      }
   }

   public static HitReport applyBlast(
      EntityVehicleF_Physics var0,
      Point3D var1,
      double var2,
      double var4,
      AmmoInfo var6,
      IWrapperEntity var7,
      Entity var8,
      VehicleLifecycle.WreckBlast var9,
      String var10
   ) {
      VehicleState var11 = VehicleState.of(var0);
      var11.rebind();
      HitReport var12 = newReport(var0, var6, var10, var1);
      ClassProfile var13 = VehicleProfiles.profile(var0);
      long var14 = tick(var0);
      if (var11.isDestroyed()) {
         var12.result = HitReport.Result.IGNORED;
         var12.reason = "обгоревший остов: взрыв не повреждает и не взрывается повторно";
         finish(var0, var12);
         return var12;
      } else if (var9 != null && var9.vehicle == var0) {
         var12.result = HitReport.Result.IGNORED;
         var12.reason = "взрыв самой техники не бьёт по ней же";
         finish(var0, var12);
         return var12;
      } else if (VehicleDamageGuard.isBlastResolved(var0.uniqueUUID, var14)) {
         var12.result = HitReport.Result.DUPLICATE;
         var12.reason = "прямое попадание этого снаряда уже посчитано, взрыв не учитывается повторно";
         finish(var0, var12);
         return var12;
      } else if (isProtected(var0, var7)) {
         var12.result = HitReport.Result.IGNORED;
         var12.reason = "техника на территории базы: урон запрещён";
         finish(var0, var12);
         return var12;
      } else if (VehicleTeamGuard.refuses(var0, var7, var8)) {
         var12.result = HitReport.Result.IGNORED;
         var12.reason = "в технике союзник: взрыв по своим не наносит урона";
         finish(var0, var12);
         return var12;
      } else {
         double var16 = distanceToHull(var0, var1);
         double var18 = VehicleProfiles.maxHealth(var0);
         BlastModel.Result var20 = BlastModel.evaluate(var13, var6.spec, var2, var4, var16, var18);
         var12.lines
            .add(
               String.format(Locale.ROOT, "взрыв радиус %.1f, расстояние до корпуса %.1f, ослабление %.2f, корпус %.1f", var2, var16, var20.falloff, var20.hull)
            );
         if (var20.falloff <= 0.0) {
            var12.result = HitReport.Result.IGNORED;
            var12.reason = "вне радиуса поражения";
            finish(var0, var12);
            return var12;
         } else {
            double var21 = var20.hull;
            if (var9 != null) {
               double var23 = var21;
               var21 = BlastModel.chainLimited(var21, var0.damageVar.currentValue, var18, var9.spec);
               var12.lines
                  .add(
                     String.format(
                        Locale.ROOT,
                        "цепная реакция ограничена: %.1f -> %.1f (не более %.0f%% здоровья, без уничтожения)",
                        var23,
                        var21,
                        var9.spec.chainDamageCap * 100.0
                     )
                  );
            }

            VehicleDamageConfig var38 = VehicleDamageSettings.get();
            if (var38.tuning.dedupeBlasts) {
               if (var11.blastTick == var14) {
                  double var24 = var21 - var11.blastApplied;
                  if (var24 <= 0.001) {
                     var12.result = HitReport.Result.DUPLICATE;
                     var12.reason = "в этот тик по этой технике уже применён не меньший взрыв";
                     finish(var0, var12);
                     return var12;
                  }

                  var11.blastApplied = var21;
                  var21 = var24;
               } else {
                  var11.blastTick = var14;
                  var11.blastApplied = var21;
               }
            }

            ru.front.field.MtsFleet.blast(var0, var1, var2, var20.falloff);
            if (var9 == null) {
               double var39 = var4 > 0.0 ? var4 : 16.0 * var2;
               HashSet var26 = new HashSet();

               for (APart var28 : new ArrayList<>(var0.allParts)) {
                  if (var28 != null && var28.isValid) {
                     double var29 = var28.position.x - var1.x;
                     double var31 = var28.position.y - var1.y;
                     double var33 = var28.position.z - var1.z;
                     double var35 = BlastModel.falloff(var2, Math.max(0.0, Math.sqrt(var29 * var29 + var31 * var31 + var33 * var33) - 0.4));
                     if (!(var35 < 0.05)) {
                        if (var28 instanceof PartGroundDevice) {
                           PartGroundDevice var37 = ZoneResolver.realDevice((PartGroundDevice)var28);
                           if (var26.add(var37)) {
                              ComponentEffects.wheel(
                                 var0,
                                 var11,
                                 var13,
                                 var37,
                                 BlastModel.component(var39, var6.spec.tireEffect, var35),
                                 BlastModel.component(var39, var6.spec.mountEffect, var35),
                                 var12
                              );
                           }
                        } else if (var28 instanceof PartGun) {
                           ComponentEffects.weapon(var11, var13, var28, BlastModel.component(var39, var6.spec.weaponEffect, var35), var12);
                        } else if (var28 instanceof PartEngine) {
                           ComponentEffects.engine(var13, var28, BlastModel.component(var39, var6.spec.engineEffect, var35), var12);
                        }
                     }
                  }
               }
            }

            double var40 = applyHull(var0, var21, var7, true);
            var12.hullDamage = var40;
            var12.result = HitReport.Result.BLAST;
            recordStats(var8, var40);
            VehicleLifecycle.afterDamage(var0, var8);
            finish(var0, var12);
            return var12;
         }
      }
   }

   public static boolean legacyAttack(AEntityE_Interactable<?> var0, Damage var1) {
      if (var1 != null && !(var1.amount <= 0.0) && !var1.isWater && !var1.isHand) {
         EntityVehicleF_Physics var2 = rootVehicle(var0);
         if (var2 != null && var2.world != null && !var2.world.isClient() && var2.isValid) {
            long var3 = tick(var2);
            if (VehicleDamageGuard.isSwallowed(var2.uniqueUUID, var3)) {
               return true;
            } else {
               VehicleState var5 = VehicleState.of(var2);
               if (var5.isDestroyed()) {
                  return true;
               } else if (var0 instanceof EntityVehicleF_Physics) {
                  if (var1.box != null) {
                     APart var13 = var2.getPartWithBox(var1.box);
                     if (var13 != null && var13.isValid) {
                        return false;
                     }
                  }

                  return legacyHull(var2, var1, 1.0);
               } else {
                  APart var6 = (APart)var0;
                  HitReport var7 = newReport(var2, AmmoInfo.ofLegacy(var1), "IV", var1.box != null ? var1.box.globalCenter : null);
                  ClassProfile var8 = VehicleProfiles.profile(var2);
                  AmmoInfo var9 = ammoOf(var1);
                  Object var10 = var6 instanceof PartGroundDevice ? ZoneResolver.realDevice((PartGroundDevice)var6) : var6;
                  boolean var11 = false;
                  if (var10 instanceof PartGroundDevice) {
                     ComponentEffects.wheel(var2, var5, var8, (APart)var10, var1.amount * var9.spec.tireEffect, var1.amount * var9.spec.mountEffect, var7);
                     var11 = true;
                  } else if (var10 instanceof PartEngine) {
                     ComponentEffects.engine(var8, (APart)var10, var1.amount * var9.spec.engineEffect, var7);
                     var11 = true;
                  } else if (var10 instanceof PartGun) {
                     ComponentEffects.weapon(var5, var8, (APart)var10, var1.amount * var9.spec.weaponEffect, var7);
                     var11 = true;
                  }

                  if (!var11) {
                     return false;
                  } else {
                     var7.result = HitReport.Result.LEGACY;
                     var7.reason = "урон по узлу из " + var9.ammoClass.russian() + " (путь Immersive Vehicles) пересчитан по модели узла";
                     float var12 = ((APart)var10).definition != null && ((JSONPart)((APart)var10).definition).generic != null
                        ? ((JSONPart)((APart)var10).definition).generic.forwardsDamageMultiplier
                        : 0.0F;
                     if (var12 > 0.0F) {
                        legacyHull(var2, var1, var12);
                     }

                     VehicleLifecycle.afterDamage(var2, entityOf(var1.entityResponsible));
                     finish(var2, var7);
                     return true;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static AmmoInfo ammoOf(Damage var0) {
      if (var0.damgeSource instanceof PartGun) {
         AmmoInfo var1 = AmmoInfo.ofIvGun((PartGun)var0.damgeSource, var0.amount);
         if (var1 != null) {
            return var1;
         }
      }

      return AmmoInfo.ofLegacy(var0);
   }

   private static boolean legacyHull(EntityVehicleF_Physics var0, Damage var1, double var2) {
      VehicleDamageConfig var4 = VehicleDamageSettings.get();
      ClassProfile var5 = VehicleProfiles.profile(var0);
      VehicleState var6 = VehicleState.of(var0);
      AmmoInfo var7 = ammoOf(var1);
      double var8 = var1.amount * var2;
      String var10 = "";
      switch (var7.ammoClass) {
         case BLAST:
         case GRENADE:
            var8 *= var5.blastFactor;
            if (var4.tuning.dedupeBlasts) {
               long var20 = tick(var0);
               if (var6.blastTick == var20) {
                  double var13 = var8 - var6.blastApplied;
                  if (var13 <= 0.001) {
                     return true;
                  }

                  var6.blastApplied = var8;
                  var8 = var13;
               } else {
                  var6.blastTick = var20;
                  var6.blastApplied = var8;
               }
            }

            var10 = "взрыв";
            break;
         case COLLISION:
            var8 *= var4.tuning.crashScale;
            var10 = "столкновение";
            break;
         case FIRE:
            var8 *= var4.tuning.fireScale;
            var10 = "огонь";
            break;
         default:
            if (var1.damgeSource instanceof PartGun var11
               && var11.lastLoadedBullet != null
               && var11.lastLoadedBullet.definition != null
               && ((JSONBullet)var11.lastLoadedBullet.definition).bullet != null) {
               double var12 = Math.max(1.0, (double)((JSONBullet)var11.lastLoadedBullet.definition).bullet.damage)
                  * var4.tuning.ivBulletMaxMultiplier
                  * Math.max(1.0, var2);
               if (var8 > var12) {
                  var10 = String.format(Locale.ROOT, "урон снаряда IV ограничен сервером: %.1f -> %.1f", var8, var12);
                  var8 = var12;
               }
            }
      }

      if (var8 <= 0.001) {
         return true;
      } else {
         Entity var21 = entityOf(var1.entityResponsible);
         HitReport var22 = newReport(var0, var7, "IV", var1.box != null ? var1.box.globalCenter : null);
         if (isProtected(var0, var1.entityResponsible)) {
            return true;
         } else {
            double var23;
            try (VehicleDamageGuard.Scope var15 = VehicleDamageGuard.enter()) {
               double var16 = var0.damageVar.currentValue;
               var0.attack(new Damage(var1, var8 / var1.amount, var1.box));
               var23 = Math.max(0.0, var0.damageVar.currentValue - var16);
            }

            var22.hullDamage = var23;
            var22.result = HitReport.Result.LEGACY;
            if (!var10.isEmpty()) {
               var22.lines.add(var10);
            }

            recordStats(var21, var23);
            VehicleLifecycle.afterDamage(var0, var21);
            finish(var0, var22);
            return true;
         }
      }
   }

   public static boolean legacyGroupDamage(AEntityE_Interactable<?> var0, BoundingBox var1, double var2) {
      if (var1 != null && var1.groupDef != null && var1.groupDef.health > 0 && !(var2 <= 0.0)) {
         EntityVehicleF_Physics var4 = rootVehicle(var0);
         if (var4 != null && var4.world != null && !var4.world.isClient() && var4.isValid) {
            VehicleState var5 = VehicleState.of(var4);
            if (var5.isDestroyed()) {
               return true;
            } else {
               int var6;
               try {
                  var6 = ((AJSONInteractableEntity)var0.definition).collisionGroups.indexOf(var1.groupDef) + 1;
               } catch (Throwable var16) {
                  return false;
               }

               if (var6 <= 0) {
                  return false;
               } else {
                  ClassProfile var7 = VehicleProfiles.profile(var4);
                  AttachmentSpec var8 = var7.door.copy();
                  var8.health = var1.groupDef.health;
                  double var9 = var0.getOrCreateVariable("collision_" + var6 + "_damage").currentValue;
                  AttachmentModel.Result var11 = AttachmentModel.apply(var8, var9, var2);
                  if (var11.applied > 0.0) {
                     try (VehicleDamageGuard.Scope var12 = VehicleDamageGuard.enter()) {
                        var0.damageCollisionBox(var1, var11.applied);
                     }
                  }

                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void fragmentOnWheel(EntityVehicleF_Physics var0, BoundingBoxHitResult var1, double var2, IWrapperEntity var4, Entity var5) {
      VehicleState var6 = VehicleState.of(var0);
      if (!var6.isDestroyed() && !isProtected(var0, var4)) {
         APart var7 = var0.getPartWithBox(var1.box);
         if (var7 instanceof PartGroundDevice) {
            AmmoInfo var8 = AmmoInfo.of(AmmoClass.SHRAPNEL, var2, "shrapnel");
            HitReport var9 = newReport(var0, var8, "SHRAPNEL", var1.position);
            ComponentEffects.wheel(var0, var6, VehicleProfiles.profile(var0), var7, var2 * var8.spec.tireEffect, var2 * var8.spec.mountEffect, var9);
            var9.result = HitReport.Result.LEGACY;
            finish(var0, var9);
         }
      }
   }

   public static ZoneType zoneAt(EntityVehicleF_Physics var0, BoundingBoxHitResult var1, Point3D var2) {
      List var3 = ZoneResolver.resolve(var0, List.of(var1), var2, VehicleState.of(var0));
      return var3.isEmpty() ? ZoneType.HULL : ((ZoneResolver.Resolved)var3.get(0)).zone;
   }

   public static boolean isStageAtLeast(EntityVehicleF_Physics var0, HealthStage var1) {
      return VehicleLifecycle.stageOf(var0).atLeast(var1);
   }

   public static final class RayResult {
      public final HitReport report;
      public final HitOutcome outcome;

      RayResult(HitReport var1, HitOutcome var2) {
         this.report = var1;
         this.outcome = var2;
      }
   }
}
