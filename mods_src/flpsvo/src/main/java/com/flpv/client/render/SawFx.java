package com.flpv.client.render;

import com.flpv.FLPVSoundEvents;
import com.flpv.block.SawBlock;
import com.flpv.block.entity.SawBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

public final class SawFx {
   private static final double DUST = 28.0;
   private static final double HEARD = 30.0;
   private static final BlockParticleOption CHIP = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());

   private SawFx() {
   }

   public static void tick(SawBlockEntity var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var0.getLevel() != null) {
         BlockPos var2 = var0.getBlockPos();
         double var3 = var1.player.distanceToSqr(var2.getX() + 0.5, var2.getY() + 1.0, var2.getZ() + 0.5);
         if (var3 < 900.0) {
            var0.hum = play(var1, var0, var0.hum, false);
            var0.cut = play(var1, var0, var0.cut, true);
         }

         if (var3 < 784.0 && var0.cutting() && var1.options.particles().get() != ParticleStatus.MINIMAL) {
            dust(var1, var0, var2);
         }
      }
   }

   private static Object play(Minecraft var0, SawBlockEntity var1, Object var2, boolean var3) {
      if (!(var2 instanceof SawFx.Loop var4 && !var4.isStopped() && (var4.fresh() || var0.getSoundManager().isActive(var4)))) {
         SawFx.Loop var5 = new SawFx.Loop(var1, var3);
         var0.getSoundManager().play(var5);
         return var5;
      } else {
         return var2;
      }
   }

   private static void dust(Minecraft var0, SawBlockEntity var1, BlockPos var2) {
      RandomSource var3 = var1.getLevel().random;
      Direction var4 = (Direction)var1.getBlockState().getValue(SawBlock.FACING);
      Direction var5 = var4.getClockWise();

      for (int var6 = 1 + var3.nextInt(3); var6 > 0; var6--) {
         boolean var7 = var3.nextInt(4) == 0;
         double var8 = var7 ? -0.98 : 0.5;
         double var10 = var7 ? -0.16 : (var3.nextInt(3) - 1) * 0.175;
         double var12 = var7 ? 0.3 : 0.9 + 0.55 * var3.nextDouble();
         double var14 = var7 ? -0.05 : 0.1 + 0.12 * var3.nextDouble();
         double var16 = var7 ? 0.0 : 0.08 + 0.1 * var3.nextDouble();
         Particle var18 = var0.particleEngine
            .createParticle(
               CHIP,
               var2.getX() + 0.5 + var5.getStepX() * var8 + var4.getStepX() * -var10,
               var2.getY() + var12,
               var2.getZ() + 0.5 + var5.getStepZ() * var8 + var4.getStepZ() * -var10,
               var5.getStepX() * var14,
               var16,
               var5.getStepZ() * var14
            );
         if (var18 != null) {
            var18.scale(0.35F + 0.35F * var3.nextFloat());
            var18.setLifetime(12 + var3.nextInt(14));
         }
      }
   }

   private static final class Loop extends AbstractTickableSoundInstance {
      private final SawBlockEntity be;
      private final boolean cut;
      private int age;

      Loop(SawBlockEntity var1, boolean var2) {
         super((SoundEvent)(var2 ? FLPVSoundEvents.SAW_CUT : FLPVSoundEvents.SAW_RUN).get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
         this.be = var1;
         this.cut = var2;
         this.looping = true;
         this.delay = 0;
         this.volume = 0.001F;
         this.x = var1.getBlockPos().getX() + 0.5;
         this.y = var1.getBlockPos().getY() + 1.0;
         this.z = var1.getBlockPos().getZ() + 0.5;
      }

      boolean fresh() {
         return this.age < 5;
      }

      public void tick() {
         this.age++;
         if (!this.be.isRemoved() && this.be.getLevel() != null && (Integer)this.be.getBlockState().getValue(SawBlock.WORK) != 0) {
            float var1 = this.be.speed();
            float var2 = this.cut ? (this.be.cutting() ? 0.55F : 0.0F) : 0.5F * Math.min(1.0F, var1 * 2.0F);
            this.volume = Mth.clamp(this.volume + (var2 - this.volume) * 0.35F, 0.001F, 1.0F);
            this.pitch = this.cut ? 1.0F : (0.45F + 0.55F * var1) * (this.be.cutting() ? 0.94F : 1.0F);
         } else {
            this.stop();
         }
      }

      public boolean canStartSilent() {
         return true;
      }
   }
}
