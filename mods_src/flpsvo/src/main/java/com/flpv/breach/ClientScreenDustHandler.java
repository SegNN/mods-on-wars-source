package com.flpv.breach;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class ClientScreenDustHandler {
   private static long limiterSecond = -1L;
   private static int triggersThisSecond;

   private ClientScreenDustHandler() {
   }

   public static void trigger(ImpactFxPacket var0, Vec3 var1, Player var2) {
      if ((Boolean)BallisticBlockConfig.ENABLE_SCREEN_DUST.get()) {
         Minecraft var3 = Minecraft.getInstance();
         ClientLevel var4 = var3.level;
         if (var4 != null && var2 != null) {
            double var5 = (Double)BallisticBlockConfig.SCREEN_DUST_RADIUS.get();
            double var7 = var2.getEyePosition().distanceTo(var1);
            if (!(var7 > var5) && reserveTrigger()) {
               RandomSource var9 = var4.random;
               ImpactMaterial var10 = ImpactMaterial.byId(var0.materialId());
               double var11 = 1.0 - Mth.clamp(var7 / var5, 0.0, 1.0);
               double var13 = (Double)BallisticBlockConfig.SCREEN_DUST_INTENSITY.get() * (0.35 + var11 * 0.85);
               if (var0.highCaliberImpact() || var0.finalBreak()) {
                  var13 *= 1.45;
               }

               if (isIndoor(var4, var2)) {
                  var13 *= BallisticBlockConfig.SCREEN_DUST_INDOOR_MULTIPLIER.get();
               }

               if (isReducedGraphics(var3)) {
                  var13 *= 0.55;
               }

               Vec3 var15 = screenSide(var2, var1);
               spawnCameraDebris(var4, var9, var2, var10, var0, var11, var15, var13);
               if ((var0.highCaliberImpact() || var0.finalBreak()) && var7 < var5 * 0.45) {
                  ClientCameraShakeHandler.closeImpact(var1, var0.highCaliberImpact() || var0.finalBreak());
               }
            }
         }
      }
   }

   public static void tick() {
   }

   public static void clear() {
      limiterSecond = -1L;
      triggersThisSecond = 0;
   }

   private static boolean reserveTrigger() {
      int var0 = (Integer)BallisticBlockConfig.SCREEN_DUST_MAX_TRIGGERS_PER_SECOND.get();
      if (var0 <= 0) {
         return false;
      } else {
         long var1 = System.currentTimeMillis() / 1000L;
         if (var1 != limiterSecond) {
            limiterSecond = var1;
            triggersThisSecond = 0;
         }

         if (triggersThisSecond >= var0) {
            return false;
         } else {
            triggersThisSecond++;
            return true;
         }
      }
   }

   private static void spawnCameraDebris(
      ClientLevel var0, RandomSource var1, Player var2, ImpactMaterial var3, ImpactFxPacket var4, double var5, Vec3 var7, double var8
   ) {
      int var10 = Math.max(1, (int)Math.ceil((2.0 + var5 * 5.0) * var8 * (!var4.highCaliberImpact() && !var4.finalBreak() ? 1.0 : 1.25)));
      var10 = Math.min(var10, 10);
      if (var3 == ImpactMaterial.METAL) {
         var10 = Math.max(1, var10 / 3);
      }

      if (var3 == ImpactMaterial.GLASS) {
         var10 = Math.max(1, var10 / 2);
      }

      Vec3 var11 = var2.getLookAngle().normalize();
      Vec3 var12 = var11.cross(new Vec3(0.0, 1.0, 0.0));
      if (var12.lengthSqr() < 0.001) {
         var12 = new Vec3(1.0, 0.0, 0.0);
      } else {
         var12 = var12.normalize();
      }

      Vec3 var13 = var12.cross(var11).normalize();
      Vec3 var14 = normalizeScreenSide(var7, var1);
      Vec3 var15 = var2.getEyePosition()
         .add(var11.scale(0.34 + var1.nextDouble() * 0.1))
         .add(var12.scale(var14.x * 0.34))
         .add(var13.scale(var14.y * 0.22));

      for (int var16 = 0; var16 < var10; var16++) {
         Vec3 var17 = var15.add(var12.scale((var1.nextDouble() - 0.5) * 0.18)).add(var13.scale((var1.nextDouble() - 0.5) * 0.14));
         Vec3 var18 = var11.scale(-0.018 - var1.nextDouble() * 0.02)
            .add(var12.scale(-var14.x * (0.012 + var1.nextDouble() * 0.02)))
            .add(var13.scale(-var14.y * (0.008 + var1.nextDouble() * 0.016)))
            .add(randomSpread(var1, 0.01));
         Particle var19 = Minecraft.getInstance()
            .particleEngine
            .createParticle(particleFor(var3), var17.x, var17.y, var17.z, var18.x, var18.y, var18.z);
         if (var19 != null) {
            var19.scale(particleScale(var3, var1));
            var19.setLifetime(particleLifetime(var3, var1));
            tintParticle(var19, var3, var1);
         }
      }
   }

   private static ParticleOptions particleFor(ImpactMaterial var0) {
      return (ParticleOptions)(switch (var0) {
         case GLASS -> new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.GLASS_PANE));
         case METAL -> new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.18F), 0.42F);
         case WOOD -> new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.OAK_PLANKS));
         case STONE -> new DustParticleOptions(new Vector3f(0.43F, 0.42F, 0.39F), 0.62F);
         default -> new DustParticleOptions(new Vector3f(0.38F, 0.36F, 0.32F), 0.52F);
      });
   }

   private static void tintParticle(Particle var0, ImpactMaterial var1, RandomSource var2) {
      switch (var1) {
         case GLASS:
            var0.setColor(0.78F, 0.92F, 1.0F);
            break;
         case METAL:
            var0.setColor(1.0F, 0.72F + var2.nextFloat() * 0.18F, 0.18F);
            break;
         case WOOD:
            var0.setColor(0.55F + var2.nextFloat() * 0.16F, 0.36F + var2.nextFloat() * 0.12F, 0.18F);
            break;
         case STONE:
            float var3 = 0.38F + var2.nextFloat() * 0.16F;
            var0.setColor(var3, var3, var3);
      }
   }

   private static Vec3 screenSide(Player var0, Vec3 var1) {
      Vec3 var2 = var0.getLookAngle().normalize();
      Vec3 var3 = var2.cross(new Vec3(0.0, 1.0, 0.0));
      if (var3.lengthSqr() < 0.001) {
         var3 = new Vec3(1.0, 0.0, 0.0);
      } else {
         var3 = var3.normalize();
      }

      Vec3 var4 = var3.cross(var2).normalize();
      Vec3 var5 = var1.subtract(var0.getEyePosition()).normalize();
      return new Vec3(Mth.clamp(var5.dot(var3), -1.0, 1.0), Mth.clamp(var5.dot(var4), -1.0, 1.0), 0.0);
   }

   private static Vec3 normalizeScreenSide(Vec3 var0, RandomSource var1) {
      double var2 = var0.x;
      double var4 = var0.y;
      if (Math.abs(var2) + Math.abs(var4) < 0.18) {
         var2 = var1.nextBoolean() ? 1.0 : -1.0;
         var4 = (var1.nextDouble() - 0.5) * 0.65;
      }

      Vec3 var6 = new Vec3(var2, var4, 0.0);
      return var6.lengthSqr() < 0.001 ? new Vec3(1.0, 0.0, 0.0) : var6.normalize();
   }

   private static Vec3 randomSpread(RandomSource var0, double var1) {
      return new Vec3((var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1);
   }

   private static float particleScale(ImpactMaterial var0, RandomSource var1) {
      return switch (var0) {
         case GLASS -> 0.32F + var1.nextFloat() * 0.28F;
         case METAL -> 0.26F + var1.nextFloat() * 0.22F;
         case WOOD -> 0.42F + var1.nextFloat() * 0.42F;
         case STONE -> 0.38F + var1.nextFloat() * 0.36F;
         default -> 0.34F + var1.nextFloat() * 0.32F;
      };
   }

   private static int particleLifetime(ImpactMaterial var0, RandomSource var1) {
      return switch (var0) {
         case GLASS -> 5 + var1.nextInt(6);
         case METAL -> 3 + var1.nextInt(4);
         default -> 7 + var1.nextInt(8);
      };
   }

   private static boolean isIndoor(ClientLevel var0, Player var1) {
      BlockPos var2 = var1.blockPosition();
      return !var0.canSeeSky(var2) && var0.getMaxLocalRawBrightness(var2) < 12;
   }

   private static boolean isReducedGraphics(Minecraft var0) {
      String var1 = String.valueOf(var0.options.particles().get()).toLowerCase(Locale.ROOT);
      String var2 = String.valueOf(var0.options.graphicsMode().get()).toLowerCase(Locale.ROOT);
      return var1.contains("minimal") || var1.contains("decreased") || var2.contains("fast");
   }
}
