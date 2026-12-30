package com.flpv.server.combat;

import com.flpv.blood.BloodWounds;
import com.flpv.breach.BloodHitEffectHandler;
import com.flpv.compat.firstaid.FLPVFirstAidCompat;
import com.flpv.config.FLPVCombatConfig;
import com.flpv.knock.FLPVKnockState;
import com.flpv.knock.FLPVVehicleLastStand;
import com.flpv.medical.FLPVBodyDamageSystem;
import com.flpv.medical.FLPVBodyPart;
import com.flpv.network.FLPVHitMarkerPacket;
import com.flpv.network.FLPVNetwork;
import com.google.common.collect.Multimap;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.PacketDistributor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class FLPVCombatDamagePipeline {
   private static final Logger LOGGER = LogManager.getLogger("FLPV-Combat");

   private FLPVCombatDamagePipeline() {
   }

   public static void handleGunHit(ServerPlayer var0, Pre var1) {
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator() && var1 != null && var1.getBullet() != null) {
         Entity var2 = var1.getBullet();
         LivingEntity var3 = var1.getAttacker();
         float var4 = Math.min(var1.getBaseAmount(), 30.0F);
         boolean var5 = var1.isHeadShot();
         FLPVHitZone.Entry var6 = FLPVHitZone.entry(var0, var2);
         FLPVBodyPart var7 = var5
            ? FLPVBodyPart.HEAD
            : (
               var6 != null && FLPVHitZone.upright(var0)
                  ? FLPVHitZone.part(var6, var0.getBbHeight(), var0.yBodyRot, var0.isCrouching())
                  : calculateGunHitPart(var0, var2, var6 == null ? var2.position() : var6.point().add(var0.position().subtract(var6.feet())), false)
            );
         DamageSource var8 = var3 instanceof Player var9 ? var0.damageSources().playerAttack(var9) : var0.damageSources().generic();
         FLPVCombatDamagePipeline.ArmorProtection var19 = getArmorProtection(var0, var7);
         float var10 = var4;
         if (var7 == FLPVBodyPart.BODY) {
            FLPVArmorPlates.Result var11 = var6 == null
               ? FLPVArmorPlates.absorbTorsoHit(var0, var3, var2, var4)
               : FLPVArmorPlates.absorb(var0, FLPVArmorPlates.isFrontHit(var0, var6.dir().reverse()), var4);
            var10 = var11.damage();
            if (var11.plate() != null && FLPVCombatConfig.DEBUG_PROFILER) {
               LOGGER.info(
                  "[FLPV-Combat] {} of '{}': {} -> {} damage, durability {} -> {}",
                  var11.plate(),
                  var0.getName().getString(),
                  var4,
                  var10,
                  var11.durabilityBefore(),
                  var11.durabilityAfter()
               );
            }
         }

         float var20 = calculateArmorAbsorption(var0, var8, var10, var19.armor(), var19.toughness(), false, var7);
         var20 = fpHelmetBoost(var0, var7, var10, var20);
         if (var5) {
            var20 *= 1.5F;
         }

         var20 *= FLPVCombatConfig.limbFactor(var7);
         var20 = Math.max(1.0F, var20);
         if (var3 instanceof ServerPlayer var12) {
            var20 = FLPVFriendlyFire.allyCap(var0, var12.getUUID(), var20);
         }

         double var24 = var10 < var4 ? Math.max(var19.armor(), 2.5) : var19.armor();
         damageEquippedArmor(var0, var7, var4);

         try {
            BloodWounds.hit(var0, var2, var20, var5);
            BloodHitEffectHandler.onPlayerShot(var0, var2, var6 == null ? null : var6.point().add(var0.position().subtract(var6.feet())), var20);
         } catch (RuntimeException var18) {
            LOGGER.warn("[FLPV-Combat] blood: {}", var18.toString());
         }

         float var14 = var0.getHealth();
         boolean var15 = FLPVKnockState.isKnocked(var0.getUUID());
         if (var15) {
            float var25 = var14 - var20;
            sendHitFeedback(var3, var0, var7, var20, var4, var24);
            if (var25 <= 0.001F) {
               FLPVKnockState.markFinalDeath(var0.getUUID());
               boolean var26 = FLPVKnockState.finishDeath(var0);
               if (!var26) {
                  killPlayerCleanly(var0, var8);
               }
            } else {
               var0.setHealth(Math.max(1.0F, var25));
               var0.hurtMarked = true;
               var0.level().broadcastEntityEvent(var0, (byte)2);
            }

            var1.setCanceled(true);
         } else if (!(var14 - var20 <= 0.001F)) {
            var0.setHealth(Math.max(1.0F, var14 - var20));
            var0.hurtMarked = true;
            var0.level().broadcastEntityEvent(var0, (byte)2);
            sendHitFeedback(var3, var0, var7, var20, var4, var24);
            var1.setCanceled(true);
         } else if (FLPVVehicleLastStand.spareRider(var0)) {
            var0.setHealth(1.0F);
            sendHitFeedback(var3, var0, var7, var20, var4, var24);
            var0.hurtMarked = true;
            var0.level().broadcastEntityEvent(var0, (byte)2);
            var1.setCanceled(true);
         } else {
            boolean var16 = FLPVKnockState.tryKnockdown(var0, var8);
            if (var16) {
               var0.setHealth(5.0F);
               sendHitFeedback(var3, var0, var7, var20, var4, var24);
               var0.hurtMarked = true;
               var0.level().broadcastEntityEvent(var0, (byte)2);
               var1.setCanceled(true);
            } else {
               sendHitFeedback(var3, var0, var7, var20, var4, var24);
               FLPVKnockState.markFinalDeath(var0.getUUID());
               boolean var17 = FLPVKnockState.finishDeath(var0);
               if (!var17) {
                  killPlayerCleanly(var0, var8);
               }

               var1.setCanceled(true);
            }
         }
      }
   }

   public static boolean handleLivingHurt(ServerPlayer var0, LivingHurtEvent var1) {
      if (var0 == null || !var0.isAlive() || var0.isCreative() || var0.isSpectator() || var1 == null) {
         return false;
      } else if (FLPVKnockState.isFinalizingDeath(var0.getUUID())) {
         return false;
      } else {
         float var2 = var1.getAmount();
         if (var2 <= 0.001F) {
            return false;
         } else {
            DamageSource var3 = var1.getSource();
            if (!var3.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !var3.is(DamageTypes.GENERIC_KILL) && !var3.is(DamageTypes.FELL_OUT_OF_WORLD)) {
               Entity var4 = var3.getDirectEntity();
               if (var4 != null && var4.getClass().getName().contains("tacz")) {
                  var1.setCanceled(true);
                  return true;
               } else {
                  float var5 = var0.getHealth() + var0.getAbsorptionAmount();
                  boolean var6 = FLPVKnockState.isKnocked(var0.getUUID());
                  if (var6) {
                     float var9 = var5 - var2;
                     if (var9 <= 0.001F) {
                        FLPVKnockState.markFinalDeath(var0.getUUID());
                        boolean var8 = FLPVKnockState.finishDeath(var0);
                        if (!var8) {
                           killPlayerCleanly(var0, var3);
                        }

                        return false;
                     } else {
                        var0.setHealth(Math.max(1.0F, var9));
                        var0.hurtMarked = true;
                        var0.level().broadcastEntityEvent(var0, (byte)2);
                        var1.setCanceled(true);
                        return true;
                     }
                  } else if (!(var2 >= var5)) {
                     return false;
                  } else if (FLPVVehicleLastStand.spareRider(var0)) {
                     var1.setCanceled(true);
                     var0.setHealth(1.0F);
                     var0.hurtMarked = true;
                     var0.level().broadcastEntityEvent(var0, (byte)2);
                     return true;
                  } else {
                     boolean var7 = FLPVKnockState.tryKnockdown(var0, var3);
                     if (var7) {
                        var1.setCanceled(true);
                        var0.setHealth(5.0F);
                        return true;
                     } else {
                        return false;
                     }
                  }
               }
            } else {
               return false;
            }
         }
      }
   }

   private static void handleMeleeDamage(ServerPlayer var0, float var1, DamageSource var2, Entity var3) {
      LivingEntity var4 = var3 instanceof LivingEntity ? (LivingEntity)var3 : null;
      ItemStack var5 = var4 != null ? var4.getMainHandItem() : ItemStack.EMPTY;
      boolean var6 = var5.isEmpty();
      boolean var7 = isKnifeOrDagger(var5);
      FLPVBodyPart var8 = calculateMeleeHitPart(var0, var4);
      float var9;
      if (var6) {
         var9 = var8 == FLPVBodyPart.HEAD ? 4.0F : 2.5F;
      } else if (var7) {
         if (var8 == FLPVBodyPart.HEAD) {
            var9 = Math.max(18.0F, var1 * 1.5F);
         } else if (var8 == FLPVBodyPart.BODY) {
            var9 = Math.max(12.0F, var1 * 1.2F);
         } else {
            var9 = Math.max(8.0F, var1 * 1.0F);
         }
      } else {
         var9 = Math.max(5.0F, var1 * 1.2F);
      }

      FLPVCombatDamagePipeline.ArmorProtection var10 = getArmorProtection(var0, var8);
      float var11 = calculateArmorAbsorption(var0, var2, var9, var10.armor(), var10.toughness(), var6, var8);
      float var12 = Math.max(0.5F, var11);
      if (!var6) {
         damageEquippedArmor(var0, var8, var1 * 0.5F);
      }

      FLPVFirstAidCompat.DamageResult var13 = applyDamageToFirstAidDetailed(var0, var8, var12, var2, true);
      List var14 = applyBleedingAndDebuffs(var0, var8, var13.hpAfter());
      if (var7 && var12 > 2.0F) {
         applyBleedingEffect(var0, 160);
         var14.add("Deep Knife Wound (Bleeding)");
      }

      sendHitFeedback(var4, var0, var8, var12, var1, var10.armor());
      String var15 = var6 ? "Fist" : (var7 ? "Knife (" + var5.getHoverName().getString() + ")" : var5.getHoverName().getString());
      String var16 = var13.isDead() ? "DEAD" : (var0.isAlive() ? "ALIVE" : "DEAD");
      FLPVCombatDamageProfiler.logHit(
         "MELEE",
         var4,
         var0,
         var15,
         var8,
         var1,
         var10.armor(),
         var10.toughness(),
         var11,
         var12,
         var13.hpBefore(),
         var13.hpAfter(),
         var13.overflowDamage(),
         var13.overflowTarget(),
         var14,
         var16
      );
      var0.hurtMarked = true;
   }

   private static void handleFallDamage(ServerPlayer var0, float var1, DamageSource var2) {
      float var3 = var1 * 1.5F;
      float var4 = var1 * 0.8F;
      FLPVFirstAidCompat.DamageResult var5 = applyDamageToFirstAidDetailed(var0, FLPVBodyPart.LEFT_FOOT, var3, var2, false);
      FLPVFirstAidCompat.DamageResult var6 = applyDamageToFirstAidDetailed(var0, FLPVBodyPart.RIGHT_FOOT, var3, var2, false);
      FLPVFirstAidCompat.DamageResult var7 = applyDamageToFirstAidDetailed(var0, FLPVBodyPart.LEFT_LEG, var4, var2, false);
      FLPVFirstAidCompat.DamageResult var8 = applyDamageToFirstAidDetailed(var0, FLPVBodyPart.RIGHT_LEG, var4, var2, false);
      ArrayList var9 = new ArrayList();
      if (var1 >= 6.0F) {
         var0.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int)(var1 * 20.0F), 1, false, false));
         var9.add("Fall Fracture (Slowness II)");
      }

      FLPVCombatDamageProfiler.logHit(
         "FALL",
         null,
         var0,
         "Gravity",
         FLPVBodyPart.LEFT_FOOT,
         var1,
         0.0,
         0.0,
         var1,
         var3 * 2.0F + var4 * 2.0F,
         var5.hpBefore(),
         var5.hpAfter(),
         0.0F,
         null,
         var9,
         var0.isAlive() ? "ALIVE" : "DEAD"
      );
      var0.hurtMarked = true;
   }

   private static void handleExplosionDamage(ServerPlayer var0, float var1, DamageSource var2) {
      float var3 = var1 * 1.2F;
      float var4 = var1 * 0.6F;
      float var5 = var1 * 0.4F;
      float var6 = var1 * 0.5F;
      FLPVFirstAidCompat.DamageResult var7 = applyDamageToFirstAidDetailed(var0, FLPVBodyPart.BODY, var3, var2, true);
      applyDamageToFirstAidDetailed(var0, FLPVBodyPart.LEFT_LEG, var4, var2, true);
      applyDamageToFirstAidDetailed(var0, FLPVBodyPart.RIGHT_LEG, var4, var2, true);
      applyDamageToFirstAidDetailed(var0, FLPVBodyPart.LEFT_ARM, var5, var2, true);
      applyDamageToFirstAidDetailed(var0, FLPVBodyPart.RIGHT_ARM, var5, var2, true);
      applyDamageToFirstAidDetailed(var0, FLPVBodyPart.HEAD, var6, var2, true);
      ArrayList var8 = new ArrayList();
      if (var1 >= 8.0F) {
         var0.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, false));
         var8.add("Blast Concussion (Nausea)");
      }

      FLPVCombatDamageProfiler.logHit(
         "EXPLOSION",
         var2.getEntity() instanceof LivingEntity var9 ? var9 : null,
         var0,
         var2.getMsgId(),
         FLPVBodyPart.BODY,
         var1,
         0.0,
         0.0,
         var1,
         var1,
         var7.hpBefore(),
         var7.hpAfter(),
         var7.overflowDamage(),
         var7.overflowTarget(),
         var8,
         var0.isAlive() ? "ALIVE" : "DEAD"
      );
      var0.hurtMarked = true;
   }

   private static void handleFireDamage(ServerPlayer var0, float var1, DamageSource var2) {
      applyDamageToFirstAid(var0, FLPVBodyPart.BODY, var1 * 1.5F, var2, false);
      applyDamageToFirstAid(var0, FLPVBodyPart.LEFT_LEG, var1 * 0.5F, var2, false);
      applyDamageToFirstAid(var0, FLPVBodyPart.RIGHT_LEG, var1 * 0.5F, var2, false);
      var0.hurtMarked = true;
   }

   public static float fpHelmetBoost(ServerPlayer var0, FLPVBodyPart var1, float var2, float var3) {
      if (var0 != null && var1 == FLPVBodyPart.HEAD && !(var2 <= var3)) {
         ItemStack var4 = var0.getItemBySlot(EquipmentSlot.HEAD);
         if (var4.isEmpty()) {
            return var3;
         } else {
            ResourceLocation var5 = BuiltInRegistries.ITEM.getKey(var4.getItem());
            if (var5 != null && "fracturepoint".equals(var5.getNamespace())) {
               float var6 = Math.min(var2 * FLPVCombatConfig.FP_HELMET_MAX_SHARE, (var2 - var3) * (float)FLPVCombatConfig.FP_HELMET_BULLET_FACTOR);
               return var2 - var6;
            } else {
               return var3;
            }
         }
      } else {
         return var3;
      }
   }

   public static FLPVBodyPart calculateGunHitPart(ServerPlayer var0, Entity var1, Vec3 var2, boolean var3) {
      if (var0 == null) {
         return FLPVBodyPart.BODY;
      } else if (var3) {
         return FLPVBodyPart.HEAD;
      } else {
         Vec3 var4 = var2 != null ? var2 : var0.position().add(0.0, var0.getBbHeight() * 0.5, 0.0);
         if (FLPVProneHitbox.lying(var0) && var1 != null && var1.getDeltaMovement().lengthSqr() > 1.0E-4) {
            Vec3 var5 = var1.getDeltaMovement().normalize();
            FLPVProneHitbox.Hit var6 = FLPVProneHitbox.clip(var0, var0.position(), var4.subtract(var5.scale(4.0)), var4.add(var5.scale(4.0)));
            if (var6 != null) {
               return FLPVProneHitbox.part(var6);
            }
         }

         if (var1 != null) {
            Vec3 var24 = var1.getDeltaMovement();
            if (var24.lengthSqr() > 1.0E-4) {
               Vec3 var26 = var24.normalize();
               Vec3 var7 = var4.subtract(var26.scale(2.0));
               Vec3 var8 = var4.add(var26.scale(2.0));
               AABB var9 = var0.getBoundingBox().inflate(0.1);
               Optional var10 = var9.clip(var7, var8);
               if (var10.isPresent()) {
                  var4 = (Vec3)var10.get();
               }
            }
         }

         double var25 = var0.getY();
         double var27 = Math.max(0.1, (double)var0.getBbHeight());
         double var28 = (var4.y - var25) / var27;
         Vec3 var11 = var4.subtract(var0.position());
         double var12 = Math.toRadians(FLPVProneHitbox.lying(var0) ? FLPVProneHitbox.bodyYaw(var0) : var0.yBodyRot);
         double var14 = Math.cos(var12);
         double var16 = Math.sin(var12);
         double var18 = var11.x * var14 + var11.z * var16;
         double var20 = -var11.x * var16 + var11.z * var14;
         boolean var22 = var18 >= 0.0;
         Pose var23 = var0.getPose();
         if (var23 != Pose.SWIMMING && var23 != Pose.SPIN_ATTACK && !(var27 < 0.8)) {
            if (var23 != Pose.CROUCHING && !var0.isCrouching()) {
               if (var28 < FLPVCombatConfig.STANDING_FEET_MAX_REL_Y) {
                  return var22 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
               } else if (var28 < FLPVCombatConfig.STANDING_LEGS_MAX_REL_Y) {
                  return var22 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
               } else if (var28 < FLPVCombatConfig.STANDING_BODY_MAX_REL_Y) {
                  if (Math.abs(var18) > FLPVCombatConfig.STANDING_ARM_LOCAL_X_THRESHOLD) {
                     return var22 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.RIGHT_ARM;
                  } else {
                     return FLPVBodyPart.BODY;
                  }
               } else {
                  return FLPVBodyPart.HEAD;
               }
            } else if (var28 < FLPVCombatConfig.CROUCHING_FEET_MAX_REL_Y) {
               return var22 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
            } else if (var28 < FLPVCombatConfig.CROUCHING_LEGS_MAX_REL_Y) {
               return var22 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
            } else if (var28 < FLPVCombatConfig.CROUCHING_BODY_MAX_REL_Y) {
               if (Math.abs(var18) > FLPVCombatConfig.STANDING_ARM_LOCAL_X_THRESHOLD) {
                  return var22 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.RIGHT_ARM;
               } else {
                  return FLPVBodyPart.BODY;
               }
            } else {
               return FLPVBodyPart.HEAD;
            }
         } else if (var20 > 0.4) {
            return FLPVBodyPart.HEAD;
         } else if (var20 > -0.15) {
            if (Math.abs(var18) > 0.2) {
               return var22 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.RIGHT_ARM;
            } else {
               return FLPVBodyPart.BODY;
            }
         } else if (var20 > -0.7) {
            return var22 ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
         } else {
            return var22 ? FLPVBodyPart.LEFT_FOOT : FLPVBodyPart.RIGHT_FOOT;
         }
      }
   }

   public static FLPVBodyPart calculateGunHitPart(ServerPlayer var0, Entity var1, Vec3 var2) {
      return calculateGunHitPart(var0, var1, var2, false);
   }

   public static FLPVBodyPart calculateGunHitPart(ServerPlayer var0, Vec3 var1, boolean var2) {
      return calculateGunHitPart(var0, null, var1, var2);
   }

   public static FLPVBodyPart calculateMeleeHitPart(ServerPlayer var0, LivingEntity var1) {
      if (var1 == null) {
         return FLPVBodyPart.BODY;
      } else {
         float var2 = var1.getXRot();
         if (var2 < -20.0F) {
            return FLPVBodyPart.HEAD;
         } else if (var2 > 35.0F) {
            return var0.getRandom().nextBoolean() ? FLPVBodyPart.LEFT_LEG : FLPVBodyPart.RIGHT_LEG;
         } else {
            Vec3 var3 = var1.getLookAngle();
            Vec3 var4 = var0.position().subtract(var1.position()).normalize();
            double var5 = var3.x * var4.z - var3.z * var4.x;
            if (var5 > 0.35) {
               return FLPVBodyPart.RIGHT_ARM;
            } else {
               return var5 < -0.35 ? FLPVBodyPart.LEFT_ARM : FLPVBodyPart.BODY;
            }
         }
      }
   }

   public static FLPVFirstAidCompat.DamageResult applyDamageToFirstAidDetailed(
      ServerPlayer var0, FLPVBodyPart var1, float var2, DamageSource var3, boolean var4
   ) {
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator() && !(var2 <= 1.0E-4F)) {
         if (var1 == null) {
            var1 = FLPVBodyPart.BODY;
         }

         float var5 = var0.getHealth();
         var2 = FLPVFriendlyFire.allyCap(var0, FLPVVehicleTeamFire.attackerId(var3), var2);
         if (var2 <= 0.0F) {
            return new FLPVFirstAidCompat.DamageResult(true, var5, var5, 0.0F, 0.0F, null, false);
         } else {
            boolean var6 = FLPVKnockState.isKnocked(var0.getUUID());
            if (var6) {
               float var13 = Math.max(0.0F, var5 - var2);
               boolean var14 = var13 <= 0.001F;
               if (var14) {
                  FLPVKnockState.markFinalDeath(var0.getUUID());
                  boolean var15 = FLPVKnockState.finishDeath(var0);
                  if (!var15) {
                     killPlayerCleanly(var0, var3);
                  }

                  return new FLPVFirstAidCompat.DamageResult(true, var5, 0.0F, var2, 0.0F, null, true);
               } else {
                  var0.setHealth(var13);
                  var0.hurtMarked = true;
                  var0.level().broadcastEntityEvent(var0, (byte)2);
                  return new FLPVFirstAidCompat.DamageResult(true, var5, var13, var2, 0.0F, null, false);
               }
            } else {
               float var7 = Math.max(0.0F, var5 - var2);
               boolean var8 = var7 <= 0.001F;
               if (!var8) {
                  var0.setHealth(var7);
                  var0.hurtMarked = true;
                  var0.level().broadcastEntityEvent(var0, (byte)2);
                  return new FLPVFirstAidCompat.DamageResult(true, var5, var7, var2, 0.0F, null, false);
               } else if (FLPVVehicleLastStand.spareRider(var0)) {
                  var0.setHealth(1.0F);
                  var0.hurtMarked = true;
                  var0.level().broadcastEntityEvent(var0, (byte)2);
                  return new FLPVFirstAidCompat.DamageResult(true, var5, 1.0F, var2, 0.0F, null, false);
               } else {
                  boolean var9 = FLPVKnockState.tryKnockdown(var0, var3);
                  if (var9) {
                     var0.setHealth(5.0F);
                     return new FLPVFirstAidCompat.DamageResult(true, var5, 5.0F, var2, 0.0F, null, false);
                  } else {
                     FLPVKnockState.markFinalDeath(var0.getUUID());
                     boolean var10 = FLPVKnockState.finishDeath(var0);
                     if (!var10) {
                        killPlayerCleanly(var0, var3);
                     }

                     return new FLPVFirstAidCompat.DamageResult(true, var5, 0.0F, var2, 0.0F, null, true);
                  }
               }
            }
         }
      } else {
         return new FLPVFirstAidCompat.DamageResult(false, 0.0F, 0.0F, 0.0F, 0.0F, null, false);
      }
   }

   public static boolean applyDamageToFirstAid(ServerPlayer var0, FLPVBodyPart var1, float var2, DamageSource var3, boolean var4) {
      return applyDamageToFirstAidDetailed(var0, var1, var2, var3, var4).success();
   }

   public static float getPartHealth(ServerPlayer var0, FLPVBodyPart var1) {
      if (var0 == null || var1 == null) {
         return 0.0F;
      } else {
         if (FLPVFirstAidCompat.isLoaded()) {
            try {
               return FLPVFirstAidCompat.getPartHealth(var0, var1);
            } catch (Throwable var3) {
            }
         }

         float[] var2 = FLPVBodyDamageSystem.getServerHealths(var0.getUUID());
         return var1.ordinalId >= 0 && var1.ordinalId < var2.length ? var2[var1.ordinalId] : 0.0F;
      }
   }

   public static FLPVCombatDamagePipeline.ArmorProtection getArmorProtection(ServerPlayer var0, FLPVBodyPart var1) {
      if (var0 != null && var1 != null) {
         EquipmentSlot var2 = switch (var1) {
            case HEAD -> EquipmentSlot.HEAD;
            case BODY, LEFT_ARM, RIGHT_ARM -> EquipmentSlot.CHEST;
            case LEFT_LEG, RIGHT_LEG -> EquipmentSlot.LEGS;
            case LEFT_FOOT, RIGHT_FOOT -> EquipmentSlot.FEET;
         };
         double var3 = 0.0;
         double var5 = 0.0;
         ItemStack var7 = var0.getItemBySlot(var2);
         if (!var7.isEmpty()) {
            Multimap<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier> var8 = var7.getAttributeModifiers(var2);

            for (AttributeModifier var10 : var8.get(Attributes.ARMOR)) {
               var3 += var10.getAmount();
            }

            for (AttributeModifier var27 : var8.get(Attributes.ARMOR_TOUGHNESS)) {
               var5 += var27.getAmount();
            }
         }

         double var25;
         double var28;
         switch (var2) {
            case HEAD:
               var25 = var3 > 0.0 ? var3 * FLPVCombatConfig.HELMET_ARMOR_MULT + FLPVCombatConfig.HELMET_ARMOR_OFFSET : 0.0;
               var28 = var5 > 0.0 ? var5 * FLPVCombatConfig.HELMET_TOUGH_MULT : 0.0;
               break;
            case CHEST:
               if (var1 != FLPVBodyPart.LEFT_ARM && var1 != FLPVBodyPart.RIGHT_ARM) {
                  var25 = var3 > 0.0 ? var3 * FLPVCombatConfig.CHEST_ARMOR_MULT : 0.0;
                  var28 = var5 > 0.0 ? var5 * FLPVCombatConfig.CHEST_TOUGH_MULT : 0.0;
               } else {
                  var25 = var3 > 0.0 ? var3 * FLPVCombatConfig.CHEST_ARMOR_MULT * FLPVCombatConfig.CHEST_ARM_COVERAGE : 0.0;
                  var28 = var5 > 0.0 ? var5 * FLPVCombatConfig.CHEST_TOUGH_MULT * FLPVCombatConfig.CHEST_ARM_COVERAGE : 0.0;
               }
               break;
            case LEGS:
               var25 = var3 > 0.0 ? var3 * FLPVCombatConfig.LEGS_ARMOR_MULT : 0.0;
               var28 = var5 > 0.0 ? var5 * FLPVCombatConfig.LEGS_TOUGH_MULT : 0.0;
               break;
            case FEET:
               var25 = var3 > 0.0 ? var3 * FLPVCombatConfig.BOOTS_ARMOR_MULT : 0.0;
               var28 = var5 > 0.0 ? var5 * FLPVCombatConfig.BOOTS_TOUGH_MULT : 0.0;
               break;
            default:
               var25 = var3;
               var28 = var5;
         }

         if (ModList.get().isLoaded("curios")) {
            try {
               LazyOptional var12 = CuriosApi.getCuriosInventory(var0);
               if (var12.isPresent()) {
                  ICuriosItemHandler var13 = (ICuriosItemHandler)var12.resolve().get();

                  for (Entry var15 : var13.getCurios().entrySet()) {
                     String var16 = ((String)var15.getKey()).toLowerCase();

                     boolean var32 = switch (var1) {
                        case HEAD -> {
                           if (!var16.contains("head") && !var16.contains("helmet") && !var16.contains("mask") && !var16.contains("face")) {
                              yield false;
                           }

                           yield true;
                        }
                        case BODY -> {
                           if (!var16.contains("body")
                              && !var16.contains("chest")
                              && !var16.contains("vest")
                              && !var16.contains("back")
                              && !var16.contains("plate")) {
                              yield false;
                           }

                           yield true;
                        }
                        case LEFT_ARM, RIGHT_ARM -> {
                           if (!var16.contains("arm") && !var16.contains("hand") && !var16.contains("glove") && !var16.contains("wrist")) {
                              yield false;
                           }

                           yield true;
                        }
                        case LEFT_LEG, RIGHT_LEG -> {
                           if (!var16.contains("belt") && !var16.contains("leg") && !var16.contains("holster")) {
                              yield false;
                           }

                           yield true;
                        }
                        default -> false;
                     };

                     boolean var17 = var32;
                     if (var17) {
                        IDynamicStackHandler var18 = ((ICurioStacksHandler)var15.getValue()).getStacks();

                        for (int var19 = 0; var19 < var18.getSlots(); var19++) {
                           ItemStack var20 = var18.getStackInSlot(var19);
                           if (!var20.isEmpty()) {
                              Multimap<net.minecraft.world.entity.ai.attributes.Attribute, AttributeModifier> var21 = var20.getAttributeModifiers(EquipmentSlot.MAINHAND);

                              for (AttributeModifier var23 : var21.get(Attributes.ARMOR)) {
                                 var25 += var23.getAmount();
                              }

                              for (AttributeModifier var31 : var21.get(Attributes.ARMOR_TOUGHNESS)) {
                                 var28 += var31.getAmount();
                              }

                              String var30 = var20.getItem().toString().toLowerCase();
                              if (var30.contains("plate") || var30.contains("vest") || var30.contains("armor") || var30.contains("body_armor")) {
                                 var25 += 4.0;
                                 var28++;
                              } else if (var30.contains("helmet")) {
                                 var25 += 3.0;
                                 var28++;
                              }
                           }
                        }
                     }
                  }
               }
            } catch (Throwable var24) {
            }
         }

         return new FLPVCombatDamagePipeline.ArmorProtection(var25, var28);
      } else {
         return new FLPVCombatDamagePipeline.ArmorProtection(0.0, 0.0);
      }
   }

   public static float calculateArmorAbsorption(ServerPlayer var0, DamageSource var1, float var2, double var3, double var5, boolean var7, FLPVBodyPart var8) {
      if (var2 <= 0.0F) {
         return 0.0F;
      } else if (var7) {
         return var3 >= 2.0 ? Math.max(0.05F, var2 * 0.1F) : var2;
      } else if (var1 != null && var1.is(DamageTypeTags.BYPASSES_ARMOR)) {
         return var2;
      } else {
         float var9 = var2;
         if (var3 > 0.0 || var5 > 0.0) {
            var9 = CombatRules.getDamageAfterAbsorb(var2, (float)var3, (float)var5);
         }

         if (var0 != null && var0.hasEffect(MobEffects.DAMAGE_RESISTANCE)) {
            int var10 = var0.getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier();
            int var11 = (var10 + 1) * 20;
            var9 = Math.max(0.0F, var9 * (100 - var11) / 100.0F);
         }

         if (var0 != null && var8 != null) {
            EquipmentSlot var13 = switch (var8) {
               case HEAD -> EquipmentSlot.HEAD;
               case BODY, LEFT_ARM, RIGHT_ARM -> EquipmentSlot.CHEST;
               case LEFT_LEG, RIGHT_LEG -> EquipmentSlot.LEGS;
               case LEFT_FOOT, RIGHT_FOOT -> EquipmentSlot.FEET;
            };
            ItemStack var14 = var0.getItemBySlot(var13);
            if (!var14.isEmpty()) {
               int var12 = EnchantmentHelper.getDamageProtection(List.of(var14), var1 != null ? var1 : var0.damageSources().generic());
               if (var12 > 0) {
                  var9 = CombatRules.getDamageAfterMagicAbsorb(var9, var12);
               }
            }
         }

         return var9;
      }
   }

   public static float calculateArmorAbsorption(float var0, double var1, double var3, boolean var5) {
      return calculateArmorAbsorption(null, null, var0, var1, var3, var5, FLPVBodyPart.BODY);
   }

   private static void damageEquippedArmor(ServerPlayer var0, FLPVBodyPart var1, float var2) {
      if (var0 != null && var1 != null && !(var2 <= 0.5F)) {
         EquipmentSlot var3 = switch (var1) {
            case HEAD -> EquipmentSlot.HEAD;
            case BODY, LEFT_ARM, RIGHT_ARM -> EquipmentSlot.CHEST;
            case LEFT_LEG, RIGHT_LEG -> EquipmentSlot.LEGS;
            case LEFT_FOOT, RIGHT_FOOT -> EquipmentSlot.FEET;
         };
         ItemStack var4 = var0.getItemBySlot(var3);
         if (!var4.isEmpty() && var4.isDamageableItem()) {
            int var5 = Math.max(1, (int)(var2 * 0.4F));
            var4.hurtAndBreak(var5, var0, var1x -> var1x.broadcastBreakEvent(var3));
         }
      }
   }

   public static List<String> applyBleedingAndDebuffs(ServerPlayer var0, FLPVBodyPart var1, float var2) {
      ArrayList var3 = new ArrayList();
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator()) {
         if (var1 == FLPVBodyPart.LEFT_LEG || var1 == FLPVBodyPart.RIGHT_LEG || var1 == FLPVBodyPart.LEFT_FOOT || var1 == FLPVBodyPart.RIGHT_FOOT) {
            if (var2 <= 0.05F) {
               var0.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2, false, false));
               var3.add("Severe Limping (Slowness III)");
            } else if (var2 < 12.0F) {
               var0.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1, false, false));
               var3.add("Limping (Slowness II)");
            }
         }

         if (var1 == FLPVBodyPart.LEFT_ARM || var1 == FLPVBodyPart.RIGHT_ARM) {
            if (var2 <= 0.05F) {
               var0.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2, false, false));
               var0.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1, false, false));
               var3.add("Arm Fracture (Weakness II, Mining Fatigue III)");
            } else if (var2 < 10.0F) {
               var0.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 1, false, false));
               var3.add("Arm Strain (Mining Fatigue II)");
            }
         }

         if (var1 == FLPVBodyPart.HEAD) {
            if (var2 <= 0.05F) {
               var0.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 1, false, false));
               var3.add("Severe Concussion (Nausea)");
            } else if (var2 < 10.0F) {
               var0.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0, false, false));
               var3.add("Mild Concussion (Nausea)");
            }
         }

         if (var1 == FLPVBodyPart.BODY && var2 < 25.0F) {
            applyBleedingEffect(var0, 160);
            var3.add("Heavy Bleeding");
         } else if (var2 < 10.0F) {
            applyBleedingEffect(var0, 100);
            var3.add("Bleeding");
         }

         return var3;
      } else {
         return var3;
      }
   }

   public static void applyBleedingEffect(ServerPlayer var0, int var1) {
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator()) {
         var0.addEffect(new MobEffectInstance(MobEffects.HUNGER, var1, 1, false, false));
      }
   }

   public static void sendHitFeedback(LivingEntity var0, LivingEntity var1, FLPVBodyPart var2, float var3, float var4, double var5) {
      if (var0 instanceof ServerPlayer var7) {
         if (var7 != var1) {
            boolean var9 = var1 == null || !var1.isAlive() || var1.isDeadOrDying() || var1.getHealth() <= 0.0F;
            boolean var10 = var1 instanceof ServerPlayer var11 && FLPVKnockState.isKnocked(var11.getUUID());
            byte var8;
            if (var9 || var10) {
               var8 = 3;
            } else if (var2 == FLPVBodyPart.HEAD) {
               var8 = 1;
            } else if (var5 > 2.0 && var3 < var4 * 0.5F) {
               var8 = 2;
            } else {
               var8 = 0;
            }

            int var14 = var2 != null ? var2.ordinal() : FLPVBodyPart.BODY.ordinal();

            try {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var7), new FLPVHitMarkerPacket(var8, var3, var14));
            } catch (Throwable var13) {
               LOGGER.error("Failed to send hitmarker packet", var13);
            }
         }
      }
   }

   public static void killPlayerCleanly(ServerPlayer var0, DamageSource var1) {
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator()) {
         if (FLPVCombatConfig.DEBUG_PROFILER) {
            LOGGER.info("[FLPV-Combat] Player '{}' fatal wound sustained! Clean death -> Ragdollfield", var0.getName().getString());
         }

         DamageSource var2 = var1 != null ? var1 : var0.damageSources().generic();
         var0.setHealth(0.0F);
         var0.die(var2);
      }
   }

   private static boolean isKnifeOrDagger(ItemStack var0) {
      if (var0.isEmpty()) {
         return false;
      } else {
         String var1 = var0.getItem().getClass().getName().toLowerCase();
         String var2 = var0.getItem().toString().toLowerCase();
         return var1.contains("knife")
            || var1.contains("dagger")
            || var1.contains("karambit")
            || var2.contains("knife")
            || var2.contains("dagger")
            || var2.contains("karambit")
            || var0.getHoverName().getString().toLowerCase().contains("нож")
            || var0.getHoverName().getString().toLowerCase().contains("knife");
      }
   }

   public record ArmorProtection(double armor, double toughness) {
   }
}
