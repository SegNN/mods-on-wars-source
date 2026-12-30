package com.flpv.breach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class ClientArmorHitFxHandler {
   private static final double MAX_VISIBLE_DISTANCE_SQR = 4096.0;
   private static final int MAX_PARTICLES_PER_SECOND = 160;
   private static final int MAX_SOUNDS_PER_SECOND = 14;
   private static long particleLimiterSecond = -1L;
   private static int particlesThisSecond;
   private static long soundLimiterSecond = -1L;
   private static int soundsThisSecond;

   private ClientArmorHitFxHandler() {
   }

   public static void handle(ArmorHitFxPacket var0) {
      if ((Boolean)BallisticBlockConfig.ENABLE_ARMOR_HIT_EFFECTS.get()) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         LocalPlayer var3 = var1.player;
         if (var2 != null && var3 != null) {
            Vec3 var4 = new Vec3(var0.x(), var0.y(), var0.z());
            if (!(var3.distanceToSqr(var4) > 4096.0)) {
               RandomSource var5 = var2.random;
               Vec3 var6 = new Vec3(var0.normalX(), var0.normalY(), var0.normalZ());
               var6 = var6.lengthSqr() < 0.001 ? new Vec3(0.0, 1.0, 0.0) : var6.normalize();
               spawnParticles(var2, var5, var4, var6, var0);
               if (ClientDynamicImpactSoundHandler.enabled()) {
                  ClientDynamicImpactSoundHandler.playArmorImpact(var0);
               } else {
                  playSounds(var2, var5, var4, var0);
               }

               if (var0.deflected() || var0.highCaliber() || var0.vehicleHit()) {
                  ClientCameraShakeHandler.closeImpact(var4, var0.highCaliber() || var0.vehicleHit());
               }

               visuallyStaggerTarget(var2, var0);
            }
         }
      }
   }

   private static void spawnParticles(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, ArmorHitFxPacket var4) {
      int var5 = BallisticBlockConfig.ENABLE_ARMOR_SPARKS.get() ? (Integer)BallisticBlockConfig.ARMOR_SPARK_AMOUNT.get() : 0;
      if (var4.vehicleHit()) {
         var5 = (int)Math.ceil(var5 * 1.65);
      }

      if (var4.highCaliber()) {
         var5 = (int)Math.ceil(var5 * 1.35);
      }

      if (var4.armorPiercing()) {
         var5 = Math.max(2, (int)Math.floor(var5 * 0.72));
      }

      int var6 = !var4.vehicleHit() && !var4.highCaliber() ? 2 : 4;
      int var7 = var4.deflected() ? 4 : 2;
      int var8 = var4.deflected() && BallisticBlockConfig.ENABLE_ARMOR_RICOCHET.get() ? 1 : 0;
      int var9 = reserveParticles(var5 + var6 + var7 + var8);
      if (var9 > 0) {
         int var10 = Math.min(var5, var9);
         spawnSparks(var0, var1, var2, var3, var10, var4);
         var9 -= var10;
         int var11 = Math.min(var6, var9);
         spawnSmoke(var0, var1, var2, var3, var11, var4);
         var9 -= var11;
         int var12 = Math.min(var7, var9);
         spawnMetalDebris(var0, var1, var2, var3, var12);
         var9 -= var12;
         if (var9 > 0 && var8 > 0) {
            spawnRicochetStreak(var0, var1, var2, var3);
         }
      }
   }

   private static void spawnSparks(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, ArmorHitFxPacket var5) {
      for (int var6 = 0; var6 < var4; var6++) {
         Vector3f var7 = var1.nextBoolean() ? new Vector3f(1.0F, 0.68F, 0.08F) : new Vector3f(1.0F, 0.92F, 0.25F);
         DustParticleOptions var8 = new DustParticleOptions(var7, 0.52F + var1.nextFloat() * 0.38F);
         double var9 = var5.deflected() ? 0.18 : 0.11;
         if (var5.vehicleHit()) {
            var9 *= 1.25;
         }

         Vec3 var11 = randomSpread(var1, 0.09);
         Vec3 var12 = var3.scale(var9 + var1.nextDouble() * var9).add(var11);
         Vec3 var13 = var3.scale(0.05).add(randomSpread(var1, 0.035));
         double var10002 = var2.x + var13.x;
         double var10003 = var2.y + var13.y;
         double var10004 = var2.z + var13.z;
         Particle var14 = Minecraft.getInstance().particleEngine.createParticle(var8, var10002, var10003, var10004, var12.x, var12.y, var12.z);
         if (var14 != null) {
            var14.setLifetime(3 + var1.nextInt(var5.deflected() ? 6 : 4));
         }
      }
   }

   private static void spawnSmoke(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, ArmorHitFxPacket var5) {
      for (int var6 = 0; var6 < var4; var6++) {
         Vec3 var7 = var3.scale(0.012 + var1.nextDouble() * 0.018).add(randomSpread(var1, 0.012)).add(0.0, 0.006, 0.0);
         Particle var8 = Minecraft.getInstance()
            .particleEngine
            .createParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, var2.x, var2.y, var2.z, var7.x, var7.y, var7.z);
         if (var8 != null) {
            float var9 = 0.42F + var1.nextFloat() * 0.18F;
            var8.setColor(var9, var9, var9);
            var8.scale((var5.vehicleHit() ? 0.62F : 0.45F) + var1.nextFloat() * 0.22F);
            var8.setLifetime(8 + var1.nextInt(8));
         }
      }
   }

   private static void spawnMetalDebris(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4) {
      DustParticleOptions var5 = new DustParticleOptions(new Vector3f(0.42F, 0.4F, 0.36F), 0.44F);

      for (int var6 = 0; var6 < var4; var6++) {
         Vec3 var7 = var3.scale(0.035 + var1.nextDouble() * 0.04).add(randomSpread(var1, 0.035));
         var0.addParticle(var5, var2.x, var2.y, var2.z, var7.x, var7.y, var7.z);
      }
   }

   private static void spawnRicochetStreak(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3) {
      DustParticleOptions var4 = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.28F), 0.85F);
      Vec3 var5 = var3.add(randomSpread(var1, 0.36)).normalize();

      for (int var6 = 0; var6 < 4; var6++) {
         Vec3 var7 = var2.add(var5.scale(0.08 * var6));
         var0.addParticle(var4, var7.x, var7.y, var7.z, var5.x * 0.16, var5.y * 0.16, var5.z * 0.16);
      }
   }

   private static void playSounds(ClientLevel var0, RandomSource var1, Vec3 var2, ArmorHitFxPacket var3) {
      if (reserveSound()) {
         float var4 = ((Double)BallisticBlockConfig.ARMOR_HIT_VOLUME.get()).floatValue();
         float var5 = var4 * (0.72F + var1.nextFloat() * 0.35F);
         float var6 = 0.86F + var1.nextFloat() * 0.28F;
         if (var3.vehicleHit()) {
            var5 *= 1.35F;
            var6 -= 0.14F;
         }

         if (var3.highCaliber()) {
            var5 *= 1.22F;
            var6 -= 0.08F;
         }

         if (var3.helmetHit()) {
            var5 *= 1.12F;
            var6 += 0.22F;
         }

         SoundEvent var7 = var3.vehicleHit() ? SoundEvents.ANVIL_LAND : SoundEvents.ARMOR_EQUIP_IRON;
         var0.playLocalSound(var2.x, var2.y, var2.z, var7, SoundSource.PLAYERS, Math.min(var5, 4.0F), Mth.clamp(var6, 0.65F, 1.55F), false);
         if (var3.deflected() || var1.nextFloat() < (var3.weakCaliber() ? 0.42F : 0.18F)) {
            float var8 = var3.helmetHit() ? 1.45F + var1.nextFloat() * 0.25F : 0.95F + var1.nextFloat() * 0.35F;
            var0.playLocalSound(var2.x, var2.y, var2.z, choosePing(var1, var3), SoundSource.PLAYERS, Math.min(var5 * 0.72F, 3.0F), var8, false);
         }
      }
   }

   private static SoundEvent choosePing(RandomSource var0, ArmorHitFxPacket var1) {
      if (var1.vehicleHit()) {
         return var0.nextBoolean() ? SoundEvents.CHAIN_HIT : SoundEvents.ANVIL_LAND;
      } else if (var1.helmetHit()) {
         return var0.nextBoolean() ? SoundEvents.SHIELD_BLOCK : SoundEvents.CHAIN_HIT;
      } else {
         return var0.nextBoolean() ? SoundEvents.CHAIN_HIT : SoundEvents.TRIDENT_HIT;
      }
   }

   private static void visuallyStaggerTarget(ClientLevel var0, ArmorHitFxPacket var1) {
      Entity var2 = var0.getEntity(var1.targetId());
      if (var2 != null && (var1.highCaliber() || var1.vehicleHit() || var1.deflected())) {
         var2.hurtMarked = true;
      }
   }

   private static int reserveParticles(int var0) {
      if (var0 <= 0) {
         return 0;
      } else {
         long var1 = System.currentTimeMillis() / 1000L;
         if (var1 != particleLimiterSecond) {
            particleLimiterSecond = var1;
            particlesThisSecond = 0;
         }

         int var3 = Math.max(0, 160 - particlesThisSecond);
         int var4 = Math.min(var0, var3);
         particlesThisSecond += var4;
         return var4;
      }
   }

   private static boolean reserveSound() {
      long var0 = System.currentTimeMillis() / 1000L;
      if (var0 != soundLimiterSecond) {
         soundLimiterSecond = var0;
         soundsThisSecond = 0;
      }

      if (soundsThisSecond >= 14) {
         return false;
      } else {
         soundsThisSecond++;
         return true;
      }
   }

   private static Vec3 randomSpread(RandomSource var0, double var1) {
      return new Vec3((var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1);
   }
}
