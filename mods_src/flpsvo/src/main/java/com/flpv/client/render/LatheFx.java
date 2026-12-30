package com.flpv.client.render;

import com.flpv.FLPVSoundEvents;
import com.flpv.block.LatheBlock;
import com.flpv.block.entity.LatheBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class LatheFx {
   private static final double SPARKS = 20.0;
   private static final double HEARD = 18.0;
   private static final ItemStack CHIP = new ItemStack(Items.IRON_NUGGET);

   private LatheFx() {
   }

   public static void tick(LatheBlockEntity var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var0.getLevel() != null) {
         BlockPos var2 = var0.getBlockPos();
         double var3 = var1.player.distanceToSqr(var2.getX() + 0.5, var2.getY() + 1.0, var2.getZ() + 0.5);
         if (var3 < 324.0) {
            var0.hum = play(var1, var0, var0.hum, false);
            var0.cut = play(var1, var0, var0.cut, true);
         }

         if (var3 < 400.0 && var0.cutting() && var1.options.particles().get() != ParticleStatus.MINIMAL) {
            sparks(var1, var0, var2);
         }
      }
   }

   private static Object play(Minecraft var0, LatheBlockEntity var1, Object var2, boolean var3) {
      if (!(var2 instanceof LatheFx.Loop var4 && !var4.isStopped() && (var4.fresh() || var0.getSoundManager().isActive(var4)))) {
         LatheFx.Loop var5 = new LatheFx.Loop(var1, var3);
         var0.getSoundManager().play(var5);
         return var5;
      } else {
         return var2;
      }
   }

   private static void sparks(Minecraft var0, LatheBlockEntity var1, BlockPos var2) {
      RandomSource var3 = var1.getLevel().random;
      Direction var4 = (Direction)var1.getBlockState().getValue(LatheBlock.FACING);
      Direction var5 = var4.getClockWise();
      double var6 = (-2.25 - var1.feed(1.0F)) / 16.0;
      double var8 = 0.02;
      double var10 = var2.getX() + 0.5 + var5.getStepX() * var6 + var4.getStepX() * var8;
      double var12 = var2.getY() + 1.09;
      double var14 = var2.getZ() + 0.5 + var5.getStepZ() * var6 + var4.getStepZ() * var8;

      for (int var16 = var3.nextInt(3); var16 > 0; var16--) {
         double var17 = 0.1 + 0.22 * var3.nextDouble();
         double var19 = (var3.nextDouble() - 0.5) * 0.22;
         double var21 = 0.1 - 0.26 * var3.nextDouble();
         Particle var23 = var0.particleEngine
            .createParticle(
               ParticleTypes.ELECTRIC_SPARK,
               var10,
               var12,
               var14,
               var4.getStepX() * var17 + var5.getStepX() * var19,
               var21,
               var4.getStepZ() * var17 + var5.getStepZ() * var19
            );
         if (var23 != null) {
            var23.setColor(1.0F, 0.62F + 0.28F * var3.nextFloat(), 0.22F + 0.2F * var3.nextFloat());
            var23.scale(0.45F);
            var23.setLifetime(4 + var3.nextInt(5));
         }
      }

      if (var3.nextInt(5) == 0) {
         Particle var24 = var0.particleEngine
            .createParticle(new ItemParticleOption(ParticleTypes.ITEM, CHIP), var10, var12, var14, var4.getStepX() * 0.03, 0.05, var4.getStepZ() * 0.03);
         if (var24 != null) {
            var24.scale(0.32F);
         }
      }
   }

   private static final class Loop extends AbstractTickableSoundInstance {
      private final LatheBlockEntity be;
      private final boolean cut;
      private int age;

      Loop(LatheBlockEntity var1, boolean var2) {
         super(event(var2), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
         this.be = var1;
         this.cut = var2;
         this.looping = true;
         this.delay = 0;
         this.volume = 0.001F;
         this.x = var1.getBlockPos().getX() + 0.5;
         this.y = var1.getBlockPos().getY() + 1.0;
         this.z = var1.getBlockPos().getZ() + 0.5;
      }

      private static SoundEvent event(boolean var0) {
         return (SoundEvent)(var0 ? FLPVSoundEvents.LATHE_CUT : FLPVSoundEvents.LATHE_RUN).get();
      }

      boolean fresh() {
         return this.age < 5;
      }

      public void tick() {
         this.age++;
         if (!this.be.isRemoved() && this.be.getLevel() != null && (Integer)this.be.getBlockState().getValue(LatheBlock.WORK) != 0) {
            float var1 = this.be.speed();
            float var2 = this.cut ? (this.be.cutting() ? 0.34F : 0.0F) : 0.42F * Math.min(1.0F, var1 * 2.0F);
            this.volume = Mth.clamp(this.volume + (var2 - this.volume) * 0.35F, 0.001F, 1.0F);
            this.pitch = this.cut ? 1.0F : 0.55F + 0.45F * var1;
         } else {
            this.stop();
         }
      }

      public boolean canStartSilent() {
         return true;
      }
   }
}
