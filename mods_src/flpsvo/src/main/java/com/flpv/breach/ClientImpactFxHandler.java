package com.flpv.breach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class ClientImpactFxHandler {
   private static final double MAX_VISIBLE_DISTANCE_SQR = 4096.0;
   private static long limiterSecond = -1L;
   private static int particlesThisSecond;
   private static long ricochetLimiterSecond = -1L;
   private static int ricochetSoundsThisSecond;

   private ClientImpactFxHandler() {
   }

   public static void handle(ImpactFxPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      ClientLevel var2 = var1.level;
      LocalPlayer var3 = var1.player;
      if (var2 != null && var3 != null) {
         Vec3 var4 = new Vec3(var0.x(), var0.y(), var0.z());
         if (!(var3.distanceToSqr(var4) > 4096.0)) {
            if (!var0.penetrationExit() || (Boolean)BallisticBlockConfig.ENABLE_PENETRATION_PARTICLES.get()) {
               ClientScreenDustHandler.trigger(var0, var4, var3);
               ImpactMaterial var5 = BallisticBlockConfig.MATERIAL_SPECIFIC_IMPACTS.get() ? ImpactMaterial.byId(var0.materialId()) : ImpactMaterial.GENERIC;
               ClientDynamicImpactSoundHandler.playBlockImpact(var0, var5);
               RandomSource var6 = var2.random;
               if (var5 == ImpactMaterial.METAL || var5 == ImpactMaterial.STONE) {
                  playRicochet(var2, var6, var3, var4, var0, var5);
               }

               if (var5 == ImpactMaterial.WOOD) {
                  playWoodImpact(var2, var6, var4, var0);
               }
            }
         }
      }
   }

   private static int getMaterialParticleRequest(ImpactMaterial var0, ImpactFxPacket var1) {
      if (var0 == ImpactMaterial.METAL && (Boolean)BallisticBlockConfig.ENABLE_METAL_SPARKS.get()) {
         return (Integer)BallisticBlockConfig.METAL_SPARK_AMOUNT.get();
      } else if (var0 == ImpactMaterial.WOOD && (Boolean)BallisticBlockConfig.ENABLE_WOOD_SPLINTERS.get()) {
         int var2 = (Integer)BallisticBlockConfig.WOOD_SPLINTER_AMOUNT.get();
         if (var1.shotgunImpact()) {
            var2 = (int)Math.ceil(var2 * 1.6);
         }

         if (var1.highCaliberImpact()) {
            var2 = (int)Math.ceil(var2 * 1.35);
         }

         if (var1.finalBreak()) {
            var2 = (int)Math.ceil(var2 * 2.2);
         }

         return Math.min(var2, 96);
      } else {
         return var0 == ImpactMaterial.GLASS ? 5 : 4;
      }
   }

   private static int reserveParticleBudget(int var0) {
      int var1 = (Integer)BallisticBlockConfig.MAX_IMPACT_PARTICLES_PER_SECOND.get();
      if (var1 > 0 && var0 > 0) {
         long var2 = System.currentTimeMillis() / 1000L;
         if (var2 != limiterSecond) {
            limiterSecond = var2;
            particlesThisSecond = 0;
         }

         int var4 = Math.max(0, var1 - particlesThisSecond);
         int var5 = Math.min(var0, var4);
         particlesThisSecond += var5;
         return var5;
      } else {
         return 0;
      }
   }

   private static void spawnSmoke(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4) {
      float var5 = ((Double)BallisticBlockConfig.IMPACT_SMOKE_SIZE.get()).floatValue();
      int var6 = (Integer)BallisticBlockConfig.IMPACT_SMOKE_LIFETIME_TICKS.get();

      for (int var7 = 0; var7 < var4; var7++) {
         Vec3 var8 = randomSpread(var1, 0.045).add(var3.scale(0.035));
         Vec3 var9 = randomSpread(var1, 0.018).add(var3.scale(0.012 + var1.nextDouble() * 0.018));
         double var10002 = var2.x + var8.x;
         double var10003 = var2.y + var8.y;
         double var10004 = var2.z + var8.z;
         Particle var10 = Minecraft.getInstance()
            .particleEngine
            .createParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, var10002, var10003, var10004, var9.x, var9.y, var9.z);
         if (var10 != null) {
            float var11 = 0.42F + var1.nextFloat() * 0.16F;
            var10.setColor(var11, var11, var11);
            var10.scale(var5 * (0.75F + var1.nextFloat() * 0.35F));
            var10.setLifetime(Math.max(2, var6 + var1.nextInt(5) - 2));
         }
      }
   }

   private static void spawnMaterialParticles(ClientLevel var0, RandomSource var1, ImpactMaterial var2, Vec3 var3, Vec3 var4, int var5, ImpactFxPacket var6) {
      switch (var2) {
         case WOOD:
            spawnWoodSplinters(var0, var1, var3, var4, var5, var6);
            break;
         case GLASS:
            spawnItemBurst(var0, var1, var3, var4, var5, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHITE_STAINED_GLASS_PANE)), 0.032);
            break;
         case METAL:
            int var7 = BallisticBlockConfig.ENABLE_METAL_SPARKS.get() ? Math.min((Integer)BallisticBlockConfig.METAL_SPARK_AMOUNT.get(), var5) : 0;
            spawnMetalSparks(var0, var1, var3, var4, var7);
            if (var5 > var7) {
               spawnDust(var0, var1, var3, var4, var5 - var7, new Vector3f(0.36F, 0.36F, 0.34F), 0.55F);
            }
            break;
         case STONE:
            spawnDust(var0, var1, var3, var4, var5, new Vector3f(0.42F, 0.42F, 0.4F), 0.68F);
            break;
         case DIRT:
            spawnDust(var0, var1, var3, var4, var5, new Vector3f(0.46F, 0.36F, 0.24F), 0.72F);
            break;
         default:
            spawnDust(var0, var1, var3, var4, var5, new Vector3f(0.38F, 0.36F, 0.33F), 0.5F);
      }
   }

   private static void spawnWoodSplinters(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, ImpactFxPacket var5) {
      if (!(Boolean)BallisticBlockConfig.ENABLE_WOOD_SPLINTERS.get()) {
         spawnDust(var0, var1, var2, var3, var4, new Vector3f(0.55F, 0.36F, 0.18F), 0.7F);
      } else {
         int var6 = (Integer)BallisticBlockConfig.WOOD_SPLINTER_LIFETIME_TICKS.get();
         double var7 = 1.0;
         if (var5.shotgunImpact()) {
            var7 += 0.25;
         }

         if (var5.highCaliberImpact()) {
            var7 += 0.22;
         }

         if (var5.finalBreak()) {
            var7 += 0.45;
         }

         int var9 = Math.max(2, var4 / 4);
         spawnDust(var0, var1, var2, var3, var9, new Vector3f(0.58F, 0.39F, 0.2F), 0.72F);
         ItemParticleOption var10 = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.OAK_PLANKS));

         for (int var11 = 0; var11 < var4; var11++) {
            Vec3 var12 = randomSpread(var1, 0.045).add(var3.scale(0.035));
            Vec3 var13 = randomSpread(var1, 0.06 * var7).add(var3.scale((0.055 + var1.nextDouble() * 0.115) * var7));
            double var10002 = var2.x + var12.x;
            double var10003 = var2.y + var12.y;
            double var10004 = var2.z + var12.z;
            Particle var14 = Minecraft.getInstance().particleEngine.createParticle(var10, var10002, var10003, var10004, var13.x, var13.y, var13.z);
            if (var14 != null) {
               var14.scale(0.55F + var1.nextFloat() * 0.5F);
               var14.setLifetime(Math.max(2, var6 + var1.nextInt(7) - 3));
            }
         }
      }
   }

   private static void spawnMetalSparks(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4) {
      int var5 = (Integer)BallisticBlockConfig.METAL_SPARK_LIFETIME_TICKS.get();

      for (int var6 = 0; var6 < var4; var6++) {
         Vector3f var7 = var1.nextBoolean() ? new Vector3f(1.0F, 0.66F, 0.08F) : new Vector3f(1.0F, 0.9F, 0.24F);
         DustParticleOptions var8 = new DustParticleOptions(var7, 0.55F + var1.nextFloat() * 0.35F);
         Vec3 var9 = randomSpread(var1, 0.025).add(var3.scale(0.035));
         Vec3 var10 = randomSpread(var1, 0.065).add(var3.scale(0.09 + var1.nextDouble() * 0.12));
         double var10002 = var2.x + var9.x;
         double var10003 = var2.y + var9.y;
         double var10004 = var2.z + var9.z;
         Particle var11 = Minecraft.getInstance().particleEngine.createParticle(var8, var10002, var10003, var10004, var10.x, var10.y, var10.z);
         if (var11 != null) {
            var11.setLifetime(Math.max(1, var5 + var1.nextInt(3) - 1));
         }
      }
   }

   private static void playRicochet(ClientLevel var0, RandomSource var1, Player var2, Vec3 var3, ImpactFxPacket var4, ImpactMaterial var5) {
      if (!ClientDynamicImpactSoundHandler.enabled()) {
         if ((Boolean)BallisticBlockConfig.ENABLE_RICOCHET_SOUNDS.get()) {
            if (var5 != ImpactMaterial.METAL || (Boolean)BallisticBlockConfig.ENABLE_METAL_RICOCHET_SOUND.get()) {
               if (var5 == ImpactMaterial.METAL || var5 == ImpactMaterial.STONE) {
                  double var6 = (Double)BallisticBlockConfig.RICOCHET_MAX_DISTANCE.get();
                  if (!(var2.distanceToSqr(var3) > var6 * var6)) {
                     double var8 = var5 == ImpactMaterial.METAL
                        ? (Double)BallisticBlockConfig.RICOCHET_SOUND_CHANCE_METAL.get()
                        : (Double)BallisticBlockConfig.RICOCHET_SOUND_CHANCE_HARD_BLOCK.get();
                     if (!(var8 <= 0.0) && !(var1.nextDouble() > var8)) {
                        if (reserveRicochetSound()) {
                           SoundEvent var10 = chooseRicochetSound(var1, var5);
                           float var11 = getRicochetPitch(var1, var4, var5);
                           float var12 = ((Double)BallisticBlockConfig.RICOCHET_VOLUME.get()).floatValue() * (0.82F + var1.nextFloat() * 0.32F);
                           if (var4.highCaliberImpact()) {
                              var12 *= 1.25F;
                           }

                           if (var5 == ImpactMaterial.STONE) {
                              var12 *= 0.72F;
                           }

                           var0.playLocalSound(var3.x, var3.y, var3.z, var10, SoundSource.BLOCKS, Math.min(var12, 4.0F), var11, false);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean reserveRicochetSound() {
      int var0 = (Integer)BallisticBlockConfig.RICOCHET_MAX_SOUNDS_PER_SECOND.get();
      if (var0 <= 0) {
         return false;
      } else {
         long var1 = System.currentTimeMillis() / 1000L;
         if (var1 != ricochetLimiterSecond) {
            ricochetLimiterSecond = var1;
            ricochetSoundsThisSecond = 0;
         }

         if (ricochetSoundsThisSecond >= var0) {
            return false;
         } else {
            ricochetSoundsThisSecond++;
            return true;
         }
      }
   }

   private static SoundEvent chooseRicochetSound(RandomSource var0, ImpactMaterial var1) {
      if (var1 == ImpactMaterial.METAL) {
         int var2 = var0.nextInt(3);
         if (var2 == 0) {
            return SoundEvents.CHAIN_HIT;
         } else {
            return var2 == 1 ? SoundEvents.ANVIL_LAND : SoundType.METAL.getHitSound();
         }
      } else {
         return var0.nextBoolean() ? SoundType.STONE.getHitSound() : SoundType.DEEPSLATE.getHitSound();
      }
   }

   private static float getRicochetPitch(RandomSource var0, ImpactFxPacket var1, ImpactMaterial var2) {
      float var3 = 0.85F + var0.nextFloat() * 0.4F;
      if (var1.highCaliberImpact()) {
         var3 -= 0.12F + var0.nextFloat() * 0.1F;
      } else {
         var3 += 0.08F + var0.nextFloat() * 0.08F;
      }

      if (var2 == ImpactMaterial.STONE) {
         var3 -= 0.05F;
      }

      return Math.max(0.85F, Math.min(1.25F, var3));
   }

   private static void playWoodImpact(ClientLevel var0, RandomSource var1, Vec3 var2, ImpactFxPacket var3) {
      if (!ClientDynamicImpactSoundHandler.enabled()) {
         if ((Boolean)BallisticBlockConfig.ENABLE_WOOD_IMPACT_SOUND.get()) {
            float var4 = var3.finalBreak() ? 0.75F : 0.38F;
            if (var3.shotgunImpact()) {
               var4 += 0.12F;
            }

            if (var3.highCaliberImpact()) {
               var4 += 0.1F;
            }

            float var5 = 0.9F + var1.nextFloat() * 0.28F;
            var0.playLocalSound(var2.x, var2.y, var2.z, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, Math.min(var4, 1.0F), var5, false);
         }
      }
   }

   private static void spawnDust(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, Vector3f var5, float var6) {
      DustParticleOptions var7 = new DustParticleOptions(var5, var6);
      spawnSimple(var0, var1, var2, var3, var4, var7, 0.042);
   }

   private static void spawnItemBurst(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, ParticleOptions var5, double var6) {
      spawnSimple(var0, var1, var2, var3, var4, var5, var6);
   }

   private static void spawnSimple(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, int var4, ParticleOptions var5, double var6) {
      for (int var8 = 0; var8 < var4; var8++) {
         Vec3 var9 = randomSpread(var1, 0.035).add(var3.scale(0.025));
         Vec3 var10 = randomSpread(var1, var6).add(var3.scale(var6 * (0.45 + var1.nextDouble() * 0.65)));
         var0.addParticle(
            var5, var2.x + var9.x, var2.y + var9.y, var2.z + var9.z, var10.x, var10.y, var10.z
         );
      }
   }

   private static Vec3 randomSpread(RandomSource var0, double var1) {
      return new Vec3((var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1);
   }
}
