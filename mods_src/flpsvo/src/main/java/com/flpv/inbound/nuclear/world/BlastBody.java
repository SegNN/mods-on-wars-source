package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.compat.RagdollCombat;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.MobPanic;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.nuclear.model.BlastInjury;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.util.Terrain;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class BlastBody {
   private static final int AIR_CELLS = 2048;
   static final double GLASS_REACH = 4.0;
   private static final double WALL_DRIFT = 0.5;
   private static final double GLASS_DRIFT = 2.0;
   private static final double MAX_THROW = 6.0;
   private static final double HOP = 0.42;

   private BlastBody() {
   }

   public static BlastBody.Wave of(final Detonation var0) {
      return new BlastBody.Wave() {
         @Override
         public Vec3 centre() {
            return var0.burst();
         }

         @Override
         public double overpressureKpa(Vec3 var1) {
            return var0.overpressureKpa(var1);
         }

         @Override
         public double dynamicPressureKpa(Vec3 var1) {
            return var0.dynamicPressureKpa(var1);
         }

         @Override
         public double windSpeed(Vec3 var1) {
            return var0.blastWind(var1);
         }

         @Override
         public double phaseSeconds(Vec3 var1) {
            return var0.positivePhaseSeconds(var1);
         }

         @Override
         public double hitKpa() {
            return Detonation.HIT_KPA;
         }

         @Override
         public boolean wind(ServerLevel var1, LivingEntity var2) {
            return BlastBody.windAt(var1, var2.getEyePosition()) || NuclearWarhead.sees(var1, var0, var2);
         }

         @Override
         public boolean reaches(ServerLevel var1, LivingEntity var2) {
            return BlastBody.airReaches(var1, var2);
         }

         @Override
         public long id() {
            return var0.id();
         }

         @Override
         public ResourceKey<DamageType> damage() {
            return ModDamageTypes.NUCLEAR_BLAST;
         }

         @Override
         public void blown(ServerLevel var1, LivingEntity var2) {
            MobPanic.wave(var0, var2, var1.getGameTime());
         }
      };
   }

   public static BlastBody.Before before(ServerLevel var0, Detonation var1, LivingEntity var2) {
      return new BlastBody.Before(var2.position(), wallBehind(var0, var1.burst(), var2), windowAhead(var0, var1.burst(), var2), 0.0);
   }

   public static BlastBody.Before before(ServerLevel var0, BlastBody.Wave var1, LivingEntity var2) {
      return new BlastBody.Before(var2.position(), wallBehind(var0, var1.centre(), var2), windowAhead(var0, var1.centre(), var2), 0.0);
   }

   private static boolean wallBehind(ServerLevel var0, Vec3 var1, LivingEntity var2) {
      return march(var0, mid(var2), away(var1, var2), var2.getBbWidth() * 0.5 + 0.5, BlastBody::solid) >= 0.0;
   }

   private static boolean windowAhead(ServerLevel var0, Vec3 var1, LivingEntity var2) {
      Vec3 var3 = var2.getEyePosition();
      return march(var0, var3, var1.subtract(var3).normalize(), 4.0, BlastBody::glass) >= 0.0;
   }

   public static boolean hit(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3, @Nullable BlastBody.Before var4) {
      return lethalFront(var0, var1, var2, var3);
   }

   public static boolean hit(ServerLevel var0, BlastBody.Wave var1, LivingEntity var2, @Nullable Entity var3, @Nullable BlastBody.Before var4) {
      return hit(var0, var1, var2, (Entity)null, var3, var4);
   }

   public static boolean hit(
      ServerLevel var0, BlastBody.Wave var1, LivingEntity var2, @Nullable Entity var3, @Nullable Entity var4, @Nullable BlastBody.Before var5
   ) {
      BlastBody.Wound var6 = wound(var0, var1, var2, var5);
      if (var6 == null) {
         return false;
      } else {
         if (var6.wind()) {
            RagdollCombat.shock(
               var0, var2, var6.away().scale(Math.min(0.3, var6.throwSpeed() / 20.0)).add(0.0, Math.min(0.42, 0.25 * var6.throwSpeed() / 20.0), 0.0)
            );
         }

         harm(var0, var1, var2, var3, var4, var6.death(), var6.injury(), fate(var2, var1.id()));
         double var7 = Math.min(6.0, var6.throwSpeed() / 20.0);
         if (var7 > 0.0) {
            var2.push(var6.away().x * var7, Math.min(0.42, 0.25 * var7), var6.away().z * var7);
            var2.hurtMarked = true;
         }

         if (var6.wind()) {
            var1.blown(var0, var2);
         }

         return var6.wind();
      }
   }

   public static boolean late(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3) {
      return lethalFront(var0, var1, var2, var3);
   }

   private static boolean lethalFront(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3) {
      if (var2.isAlive() && !var2.isSpectator() && var2.level() == var0) {
         if (var2 instanceof Player var4 && var4.isCreative()) {
            return false;
         } else {
            RagdollCombat.shock(var0, var2, away(var1.burst(), var2).scale(Math.min(0.3, 1.4)).add(0.0, 0.35, 0.0));
            var2.hurt(ModDamageTypes.source(var0, ModDamageTypes.NUCLEAR_BLAST, (Entity)null, var3), Float.MAX_VALUE);
            if (var2.isAlive()) {
               var2.kill();
            }

            return !var2.isAlive();
         }
      } else {
         return false;
      }
   }

   @Nullable
   public static BlastBody.Wound wound(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable BlastBody.Before var3) {
      return wound(var0, of(var1), var2, var3);
   }

   @Nullable
   public static BlastBody.Wound wound(ServerLevel var0, BlastBody.Wave var1, LivingEntity var2, @Nullable BlastBody.Before var3) {
      double var4 = var1.overpressureKpa(var2.position());
      if (var4 < var1.hitKpa()) {
         return null;
      } else {
         boolean var6 = var1.wind(var0, var2);
         if (!var6 && !var1.reaches(var0, var2)) {
            return null;
         } else {
            Vec3 var7 = away(var1.centre(), var2);
            Vec3 var16 = mid(var2);
            double var17 = var2.getBbWidth() * 0.5;
            Vec3 var19 = var2.getLookAngle();
            double var20 = Math.hypot(var19.x, var19.z);
            double var22 = var20 < 1.0E-6 ? 0.0 : -(var19.x * var7.x + var19.z * var7.z) / var20;
            boolean var24 = var3 != null && var3.drift() <= 0.5 ? var3.backed() : wallBehind(var0, var1.centre(), var2);
            double var8 = BlastInjury.effectiveKpa(var4, var1.dynamicPressureKpa(var2.position()), var24, var22);
            double var25 = var6 ? 0.005142857142857143 / Math.max(0.1, (double)var2.getBbWidth()) : 0.0;
            BlastInjury.Throw var10 = BlastInjury.thrown(var4, var1.windSpeed(var2.position()), var1.phaseSeconds(var2.position()), var25);
            double var11 = var10.peak() > 0.0 ? march(var0, var16, var7, var17 + var10.stop(), BlastBody::solid) : -1.0;
            double var13 = var11 >= 0.0 ? var10.speedAfter(Math.max(0.0, var11 - var17)) : 0.0;
            boolean var15;
            if (BlastModel.psi(var4) >= 0.8F && (var3 != null && var3.drift() <= 2.0 ? var3.glass() : windowAhead(var0, var1.centre(), var2))) {
               var15 = true;
            } else {
               var15 = false;
            }

            var17 = BlastInjury.any(BlastInjury.lungDeath(var8), var11 >= 0.0 ? BlastInjury.impactDeath(var13) : BlastInjury.tumbleDeath(var10.peak()));
            double var28 = BlastInjury.any(
               BlastInjury.lungInjury(var8),
               var11 >= 0.0 ? BlastInjury.impactInjury(var13) : BlastInjury.tumbleInjury(var10.peak()),
               var15 ? BlastInjury.glassInjury(var4) : 0.0
            );
            return new BlastBody.Wound(var17, var28, var10.peak(), var7, var6);
         }
      }
   }

   public static void bury(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3) {
      if (buried(var0, var2)) {
         harm(var0, of(var1), var2, (Entity)null, var3, 0.2, 0.5, fate(var2, var1.id()));
      }
   }

   public static List<LivingEntity> free(ServerLevel var0, LevelChunk var1) {
      int var2 = var1.getPos().getMinBlockX();
      int var3 = var1.getPos().getMinBlockZ();
      ArrayList var4 = new ArrayList();

      for (LivingEntity var6 : var0.getEntitiesOfClass(LivingEntity.class, new AABB(var2, var0.getMinBuildHeight(), var3, var2 + 16, var0.getMaxBuildHeight(), var3 + 16))) {
         if (var6.isAlive() && !var6.isSpectator() && !var6.isPassenger() && !buried(var0, var6)) {
            var4.add(var6);
         }
      }

      return var4;
   }

   public static boolean buried(ServerLevel var0, LivingEntity var1) {
      AABB var2 = var1.getBoundingBox().deflate(0.001);
      return Terrain.readyAround(var0, var2.getCenter(), Math.max(var2.getXsize(), var2.getZsize()) * 0.5 + 1.5)
         && var0.getBlockCollisions(var1, var2).iterator().hasNext();
   }

   private static void harm(
      ServerLevel var0, BlastBody.Wave var1, LivingEntity var2, @Nullable Entity var3, @Nullable Entity var4, double var5, double var7, double var9
   ) {
      if (!(var2 instanceof Player var11 && var11.getAbilities().invulnerable)) {
         double var14 = BlastInjury.lostShare(var5, var7, var9);
         float var13 = var14 >= 1.0 ? Float.MAX_VALUE : (float)(var14 * var2.getMaxHealth());
         if (var13 >= 0.5F) {
            var2.hurt(ModDamageTypes.source(var0, var1.damage(), var3, var4), var13);
         }
      }
   }

   static double fate(LivingEntity var0, long var1) {
      long var3 = HashCommon.mix(var0.getUUID().getMostSignificantBits() ^ HashCommon.mix(var0.getUUID().getLeastSignificantBits() ^ var1));
      return (var3 >>> 11) * 1.110223E-16F;
   }

   private static Vec3 away(Vec3 var0, LivingEntity var1) {
      Vec3 var2 = new Vec3(var1.getX() - var0.x, 0.0, var1.getZ() - var0.z);
      return var2.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : var2.normalize();
   }

   private static Vec3 mid(LivingEntity var0) {
      return var0.position().add(0.0, var0.getBbHeight() * 0.5, 0.0);
   }

   public static boolean windAt(ServerLevel var0, Vec3 var1) {
      return Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(var1.x), Mth.floor(var1.z)) <= var1.y;
   }

   private static boolean airReaches(ServerLevel var0, LivingEntity var1) {
      LongOpenHashSet var2 = new LongOpenHashSet();
      LongArrayFIFOQueue var3 = new LongArrayFIFOQueue();

      for (BlockPos var7 : new BlockPos[]{var1.blockPosition(), BlockPos.containing(var1.getEyePosition())}) {
         if (var2.add(var7.asLong())) {
            var3.enqueue(var7.asLong());
         }
      }

      MutableBlockPos var10 = new MutableBlockPos();

      while (!var3.isEmpty()) {
         var10.set(var3.dequeueLong());
         if (!Terrain.ready(var0, var10)) {
            return true;
         }

         if (var10.getY() >= Terrain.height(var0, Types.MOTION_BLOCKING_NO_LEAVES, var10.getX(), var10.getZ())) {
            return true;
         }

         for (Direction var8 : Direction.values()) {
            BlockPos var9 = var10.relative(var8);
            if (var9.getY() >= var0.getMinBuildHeight()
               && var9.getY() < var0.getMaxBuildHeight()
               && var2.size() < 2048
               && var2.add(var9.asLong())
               && (!Terrain.ready(var0, var9) || airPasses(var0, var9))) {
               var3.enqueue(var9.asLong());
            }
         }
      }

      return false;
   }

   private static boolean airPasses(ServerLevel var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      VoxelShape var3 = var2.getCollisionShape(var0, var1);
      if (var3.isEmpty() || var2.is(ModTags.SHATTERS) || var2.is(BlockTags.LEAVES)) {
         return true;
      } else {
         return !var2.is(BlockTags.DOORS) && !var2.is(BlockTags.TRAPDOORS) && !var2.is(BlockTags.FENCE_GATES)
            ? !Block.isShapeFullBlock(var3)
            : var2.is(BlockTags.WOODEN_DOORS)
               || var2.is(BlockTags.WOODEN_TRAPDOORS)
               || var2.is(BlockTags.FENCE_GATES)
               || var2.getOptionalValue(BlockStateProperties.OPEN).orElse(false);
      }
   }

   private static boolean solid(BlockState var0) {
      return !var0.is(ModTags.SHATTERS) && !var0.is(BlockTags.LEAVES);
   }

   private static boolean glass(BlockState var0) {
      return var0.is(ModTags.SHATTERS);
   }

   private static double march(ServerLevel var0, Vec3 var1, Vec3 var2, double var3, Predicate<BlockState> var5) {
      int var6 = Mth.floor(var1.x);
      int var7 = Mth.floor(var1.y);
      int var8 = Mth.floor(var1.z);
      int var9 = var2.x > 0.0 ? 1 : -1;
      int var10 = var2.y > 0.0 ? 1 : -1;
      int var11 = var2.z > 0.0 ? 1 : -1;
      double var12 = var2.x == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var2.x);
      double var14 = var2.y == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var2.y);
      double var16 = var2.z == 0.0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / var2.z);
      double var18 = var2.x == 0.0 ? Double.POSITIVE_INFINITY : (var2.x > 0.0 ? var6 + 1 - var1.x : var1.x - var6) * var12;
      double var20 = var2.y == 0.0 ? Double.POSITIVE_INFINITY : (var2.y > 0.0 ? var7 + 1 - var1.y : var1.y - var7) * var14;
      double var22 = var2.z == 0.0 ? Double.POSITIVE_INFINITY : (var2.z > 0.0 ? var8 + 1 - var1.z : var1.z - var8) * var16;
      MutableBlockPos var24 = new MutableBlockPos();
      double var25 = 0.0;

      while (var25 <= var3) {
         var24.set(var6, var7, var8);
         if (!Terrain.ready(var0, var24)) {
            return -1.0;
         }

         double var27 = Math.min(var3, Math.min(var18, Math.min(var20, var22)));
         if (var7 >= var0.getMinBuildHeight() && var7 < var0.getMaxBuildHeight()) {
            BlockState var29 = var0.getBlockState(var24);
            VoxelShape var30 = var5.test(var29) ? var29.getCollisionShape(var0, var24) : null;
            if (var30 != null && !var30.isEmpty()) {
               BlockHitResult var31 = var30.clip(var1.add(var2.scale(var25)), var1.add(var2.scale(var27)), var24);
               if (var31 != null) {
                  return var1.distanceTo(var31.getLocation());
               }
            }
         }

         if (var18 <= var20 && var18 <= var22) {
            var25 = var18;
            var6 += var9;
            var18 += var12;
         } else if (var20 <= var22) {
            var25 = var20;
            var7 += var10;
            var20 += var14;
         } else {
            var25 = var22;
            var8 += var11;
            var22 += var16;
         }
      }

      return -1.0;
   }

   public record Before(Vec3 at, boolean backed, boolean glass, double drift) {
      public BlastBody.Before drifted(Vec3 var1) {
         return new BlastBody.Before(
            this.at, this.backed, this.glass, Math.max(this.drift, Math.hypot(var1.x - this.at.x, var1.z - this.at.z))
         );
      }
   }

   public interface Wave {
      Vec3 centre();

      double overpressureKpa(Vec3 var1);

      double dynamicPressureKpa(Vec3 var1);

      double windSpeed(Vec3 var1);

      double phaseSeconds(Vec3 var1);

      double hitKpa();

      boolean wind(ServerLevel var1, LivingEntity var2);

      boolean reaches(ServerLevel var1, LivingEntity var2);

      long id();

      ResourceKey<DamageType> damage();

      default void blown(ServerLevel var1, LivingEntity var2) {
      }
   }

   public record Wound(double death, double injury, double throwSpeed, Vec3 away, boolean wind) {
   }
}
