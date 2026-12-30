package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.warhead.FragmentModel;
import com.flpv.inbound.warhead.FragmentTrace;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class FragmentHits {
   static final int SHOWN = 256;
   static final double RANGE = 96.0;
   static final double SEEN = 200.0;
   static final int TICK_BUDGET = 1024;
   private static long budgetTick = Long.MIN_VALUE;
   private static int budgetLeft;
   static final double SPARK_SPEED = 300.0;

   private FragmentHits() {
   }

   static List<FragmentHits.Hit> of(ClientLevel var0, @Nullable WeaponType var1, final Vec3 var2, Vec3 var3, long var4) {
      final ArrayList<FragmentHits.Hit> var6 = new ArrayList<>();
      FragmentModel var7 = var1 == null ? null : FragmentModel.of(var1.spec());
      if (var7 == null) {
         return var6;
      } else {
         Camera var8 = Minecraft.getInstance().gameRenderer.getMainCamera();
         double var9 = var8.getPosition().distanceTo(var2);
         if (var9 > 200.0) {
            return var6;
         } else {
            long var11 = var0.getGameTime();
            if (var11 != budgetTick) {
               budgetTick = var11;
               budgetLeft = 1024;
            }

            int var13 = Math.min(Math.min(var7.traced(), budgetLeft), (int)(Fx.count(256, var2) * Math.min(1.0, 96.0 / Math.max(var9, 1.0))));
            budgetLeft -= var13;

            for (int var14 = 0; var14 < var13; var14++) {
               final FragmentModel.Fragment var15 = var7.fragment(var4, var14, var3);
               double var16 = Math.min(96.0, var15.range());
               if (!(var16 <= 0.0)) {
                  FragmentTrace.trace(var0, var2, var15.dir(), var16, new FragmentTrace.Visitor() {
                     @Override
                     public void glass(BlockPos var1, BlockState var2x, double var3x) {
                        if (var15.energyAt(var3x) >= 3.0) {
                           var6.add(FragmentHits.hit(var15, var3x, var2.add(var15.dir().scale(var3x)), var1, var2x, (Direction)null));
                        }
                     }

                     @Override
                     public void stop(BlockPos var1, BlockState var2x, double var3x, Vec3 var5, Direction var6x) {
                        var6.add(FragmentHits.hit(var15, var3x, var5, var1, var2x, var6x));
                     }
                  });
               }
            }

            var6.sort((var0x, var1x) -> Integer.compare(var0x.tick, var1x.tick));
            return var6;
         }
      }
   }

   private static FragmentHits.Hit hit(FragmentModel.Fragment var0, double var1, Vec3 var3, BlockPos var4, BlockState var5, @Nullable Direction var6) {
      int var7 = (int)Math.floor(20.0 * FragmentModel.timeTo(var0.speed(), var0.mass(), var1));
      double var8 = var0.speedAt(var1);
      return new FragmentHits.Hit(var7, var3, var4, var5, var6, var8, FragmentModel.energy(var0.mass(), var8));
   }

   static void show(ClientLevel var0, FragmentHits.Hit var1, RandomSource var2) {
      Vec3 var3 = var1.face == null ? Vec3.ZERO : Vec3.atLowerCornerOf(var1.face.getNormal());
      Vec3 var4 = var1.point.add(var3.scale(0.05));
      BlockParticleOption var5 = new BlockParticleOption(ParticleTypes.BLOCK, var1.state);
      int var6 = Mth.clamp((int)(var1.joules / 200.0), 1, 6);

      for (int var7 = 0; var7 < var6; var7++) {
         Vec3 var8 = var3.scale(0.05 + 0.1 * var2.nextDouble()).add(var2.nextGaussian() * 0.04, 0.03 + 0.06 * var2.nextDouble(), var2.nextGaussian() * 0.04);
         var0.addParticle(var5, var4.x, var4.y, var4.z, var8.x, var8.y, var8.z);
      }

      if (var1.face != null && var1.speed >= 300.0 && hard(var0, var1)) {
         int var10 = 2 + var2.nextInt(3);

         for (int var11 = 0; var11 < var10; var11++) {
            Vec3 var9 = var3.scale(0.15 + 0.25 * var2.nextDouble()).add(var2.nextGaussian() * 0.2, var2.nextGaussian() * 0.2, var2.nextGaussian() * 0.2);
            Fx.spark()
               .vel(var9)
               .size(0.05F, 0.025F)
               .life(4 + var2.nextInt(6))
               .gravity(0.04F)
               .drag(0.9F)
               .streak(1.0F)
               .color(16770720, 16742944)
               .spawn(var0, var4);
         }
      }
   }

   static boolean hard(ClientLevel var0, FragmentHits.Hit var1) {
      SoundType var2 = var1.state.getSoundType(var0, var1.pos, (Entity)null);
      return var2 == SoundType.STONE
         || var2 == SoundType.DEEPSLATE
         || var2 == SoundType.DEEPSLATE_BRICKS
         || var2 == SoundType.DEEPSLATE_TILES
         || var2 == SoundType.POLISHED_DEEPSLATE
         || var2 == SoundType.METAL
         || var2 == SoundType.NETHER_BRICKS
         || var2 == SoundType.TUFF
         || var2 == SoundType.TUFF
         || var2 == SoundType.CALCITE
         || var2 == SoundType.BASALT
         || var2 == SoundType.COPPER
         || var2 == SoundType.ANVIL
         || var2 == SoundType.CHAIN
         || var2 == SoundType.LANTERN
         || var2 == SoundType.NETHERRACK;
   }

   record Hit(int tick, Vec3 point, BlockPos pos, BlockState state, @Nullable Direction face, double speed, double joules) {
   }
}
