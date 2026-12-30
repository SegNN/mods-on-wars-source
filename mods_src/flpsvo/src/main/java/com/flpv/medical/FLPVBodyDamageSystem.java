package com.flpv.medical;

import com.flpv.compat.firstaid.FLPVFirstAidCompat;
import com.flpv.config.FLPVCombatConfig;
import com.flpv.network.FLPVBodyHealthSyncPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.combat.FLPVCombatDamagePipeline;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVBodyDamageSystem {
   public static final int HEAD = 0;
   public static final int BODY = 1;
   public static final int RIGHT_ARM = 2;
   public static final int LEFT_ARM = 3;
   public static final int RIGHT_LEG = 4;
   public static final int LEFT_LEG = 5;
   public static final int RIGHT_FOOT = 6;
   public static final int LEFT_FOOT = 7;
   public static final float[] MAX_HEALTHS = new float[]{
      FLPVCombatConfig.HEAD_MAX_HP,
      FLPVCombatConfig.BODY_MAX_HP,
      FLPVCombatConfig.ARM_MAX_HP,
      FLPVCombatConfig.ARM_MAX_HP,
      FLPVCombatConfig.LEG_MAX_HP,
      FLPVCombatConfig.LEG_MAX_HP,
      FLPVCombatConfig.FOOT_MAX_HP,
      FLPVCombatConfig.FOOT_MAX_HP
   };
   private static final Map<UUID, float[]> SERVER_HEALTHS = new ConcurrentHashMap<>();
   public static final float[] CLIENT_HEALTHS = new float[]{
      FLPVCombatConfig.HEAD_MAX_HP,
      FLPVCombatConfig.BODY_MAX_HP,
      FLPVCombatConfig.ARM_MAX_HP,
      FLPVCombatConfig.ARM_MAX_HP,
      FLPVCombatConfig.LEG_MAX_HP,
      FLPVCombatConfig.LEG_MAX_HP,
      FLPVCombatConfig.FOOT_MAX_HP,
      FLPVCombatConfig.FOOT_MAX_HP
   };

   private FLPVBodyDamageSystem() {
   }

   public static float getMaxHealth(int var0) {
      return var0 >= 0 && var0 < MAX_HEALTHS.length ? MAX_HEALTHS[var0] : 4.0F;
   }

   public static float getClientPartHealth(int var0) {
      return var0 >= 0 && var0 < CLIENT_HEALTHS.length ? CLIENT_HEALTHS[var0] : 4.0F;
   }

   public static void setClientHealths(float[] var0) {
      if (var0 != null) {
         for (int var1 = 0; var1 < Math.min(CLIENT_HEALTHS.length, var0.length); var1++) {
            CLIENT_HEALTHS[var1] = var0[var1];
         }
      }
   }

   public static float[] getServerHealths(UUID var0) {
      return SERVER_HEALTHS.computeIfAbsent(var0, var0x -> {
         float[] var1 = new float[8];
         System.arraycopy(MAX_HEALTHS, 0, var1, 0, 8);
         return var1;
      });
   }

   public static boolean hasBrokenLegs(ServerPlayer var0) {
      if (ru.front.field.Medicine.ownsLegMotion(var0)) return false;
      if (var0 != null && var0.isAlive()) {
         if (FLPVFirstAidCompat.isLoaded()) {
            try {
               if (FLPVFirstAidCompat.hasBrokenLegs(var0)) {
                  return true;
               }
            } catch (Throwable var2) {
            }
         }

         float[] var1 = getServerHealths(var0.getUUID());
         return var1 != null && var1.length >= 8 ? var1[4] <= 0.05F || var1[5] <= 0.05F || var1[6] <= 0.05F || var1[7] <= 0.05F : false;
      } else {
         return false;
      }
   }

   public static void resetPlayer(ServerPlayer var0) {
      if (var0 != null) {
         float[] var1 = getServerHealths(var0.getUUID());
         System.arraycopy(MAX_HEALTHS, 0, var1, 0, 8);
         if (FLPVFirstAidCompat.isLoaded()) {
            try {
               FLPVFirstAidCompat.resetPlayer(var0);
            } catch (Throwable var3) {
            }
         }

         syncToClient(var0);
      }
   }

   public static void healPart(ServerPlayer var0, int var1, float var2, boolean var3) {
      if (var0 != null && var0.isAlive()) {
         float[] var4 = getServerHealths(var0.getUUID());
         if (var1 >= 0 && var1 < var4.length) {
            float var5 = MAX_HEALTHS[var1];
            if (var3) {
               var4[var1] = var5;
               var0.setHealth(var0.getMaxHealth());
            } else {
               var4[var1] = Math.min(var5, var4[var1] + var2);
               var0.setHealth(Math.min(var0.getMaxHealth(), var0.getHealth() + var2));
            }

            if (FLPVFirstAidCompat.isLoaded()) {
               try {
                  FLPVFirstAidCompat.healPart(var0, FLPVBodyPart.fromOrdinal(var1), var2, var3);
               } catch (Throwable var7) {
               }
            }

            syncToClient(var0);
         }
      }
   }

   public static void applyDamage(ServerPlayer var0, int var1, float var2, int var3, int var4, DamageSource var5) {
      if (var0 != null && var0.isAlive() && !var0.isCreative() && !var0.isSpectator() && !(var2 <= 0.001F)) {
         float[] var6 = getServerHealths(var0.getUUID());
         float var7 = var6[var1];
         if (var7 >= var2) {
            var6[var1] = var7 - var2;
         } else {
            float var8 = var2 - var7;
            var6[var1] = 0.0F;
            if (var3 >= 0 && var3 < var6.length) {
               float var9 = var6[var3];
               float var10 = var8 * 0.35F;
               if (var9 >= var10) {
                  var6[var3] = var9 - var10;
               } else {
                  float var11 = (var10 - var9) * 0.35F;
                  var6[var3] = 0.0F;
                  if (var4 >= 0 && var4 < var6.length) {
                     var6[var4] = Math.max(0.0F, var6[var4] - var11);
                  }
               }
            } else if (var4 >= 0 && var4 < var6.length) {
               var6[var4] = Math.max(0.0F, var6[var4] - var8 * 0.35F);
            }
         }

         syncToClient(var0);
         if (var6[0] <= 0.0F || var6[1] <= 0.0F) {
            var0.die(var5 != null ? var5 : var0.damageSources().generic());
         }
      }
   }

   public static boolean handleLivingHurt(ServerPlayer var0, LivingHurtEvent var1) {
      return FLPVCombatDamagePipeline.handleLivingHurt(var0, var1);
   }

   public static void handleGunHit(ServerPlayer var0, Pre var1) {
      FLPVCombatDamagePipeline.handleGunHit(var0, var1);
   }

   public static void syncToClient(ServerPlayer var0) {
      if (var0 != null) {
         float[] var1 = getServerHealths(var0.getUUID());
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVBodyHealthSyncPacket(ru.front.field.Medicine.displayBody(var0, var1)));
      }
   }
}
