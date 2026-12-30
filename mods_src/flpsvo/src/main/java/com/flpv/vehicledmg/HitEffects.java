package com.flpv.vehicledmg;

import com.flpv.vehicledmg.model.AmmoClass;
import com.flpv.vehicledmg.model.HitSoundPlan;
import com.flpv.vehicledmg.model.ZoneType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;

final class HitEffects {
   private static long lastRefillTick = Long.MIN_VALUE;
   private static double tokens = 60.0;
   static final double PARTICLE_DIV = 3.0;

   private HitEffects() {
   }

   private static void burst(
      ServerLevel var0, ParticleOptions var1, double var2, double var4, double var6, int var8, double var9, double var11, double var13, double var15
   ) {
      double var17 = var8 / 3.0;
      int var19 = (int)var17;
      if (var0.random.nextDouble() < var17 - var19) {
         var19++;
      }

      if (var19 > 0) {
         var0.sendParticles(var1, var2, var4, var6, var19, var9, var11, var13, var15);
      }
   }

   static void play(ServerLevel var0, HitReport var1) {
      if (var0 != null && var1 != null) {
         double var2 = Math.max(0, VehicleDamageSettings.get().effects.hitParticlesPerSecond);
         long var4 = var0.getGameTime();
         if (lastRefillTick == Long.MIN_VALUE) {
            lastRefillTick = var4;
         }

         if (var4 > lastRefillTick) {
            tokens = Math.min(var2 * 2.0, tokens + (var4 - lastRefillTick) * var2 / 20.0);
            lastRefillTick = var4;
         }

         if (!(tokens < 4.0)) {
            double var6 = var1.x;
            double var8 = var1.y;
            double var10 = var1.z;
            ZoneType var12 = var1.zoneType;
            switch (var1.result) {
               case BLOCKED:
               case RICOCHET:
                  tokens -= 5.0;
                  burst(var0, ParticleTypes.ELECTRIC_SPARK, var6, var8, var10, 4, 0.04, 0.04, 0.04, 0.35);
                  burst(var0, ParticleTypes.CRIT, var6, var8, var10, 2, 0.03, 0.03, 0.03, 0.2);
                  sound(
                     var0, var6, var8, var10, var1.result == HitReport.Result.RICOCHET ? HitSoundPlan.Kind.RICOCHET : HitSoundPlan.Kind.BLOCKED, var1.ammoClass
                  );
                  break;
               case PENETRATED:
               case PARTIAL:
                  if (var12 == ZoneType.GLASS) {
                     tokens -= 8.0;
                     burst(var0, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), var6, var8, var10, 8, 0.08, 0.08, 0.08, 0.1);
                     sound(var0, var6, var8, var10, HitSoundPlan.Kind.GLASS, var1.ammoClass);
                  } else {
                     tokens -= 4.0;
                     burst(var0, ParticleTypes.CRIT, var6, var8, var10, 2, 0.03, 0.03, 0.03, 0.15);
                     sound(var0, var6, var8, var10, HitSoundPlan.Kind.PENETRATED, var1.ammoClass);
                  }
            }
         }
      }
   }

   private static void sound(ServerLevel var0, double var1, double var3, double var5, HitSoundPlan.Kind var7, AmmoClass var8) {
      if (VehicleDamageSettings.get().sound.hitSounds) {
         for (HitSoundPlan.Sound var10 : HitSoundPlan.plan(var7, var8, var0.random.nextDouble())) {
            SoundEvent var11 = (SoundEvent)BuiltInRegistries.SOUND_EVENT.get(new ResourceLocation("minecraft", var10.event));
            if (var11 != null) {
               var0.playSound(null, var1, var3, var5, var11, SoundSource.BLOCKS, var10.volume, var10.pitch);
            }
         }
      }
   }
}
