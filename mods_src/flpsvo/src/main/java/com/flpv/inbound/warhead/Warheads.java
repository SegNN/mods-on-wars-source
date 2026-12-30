package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.BurntCompat;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.model.CraterModel;
import com.flpv.inbound.nuclear.model.FuelFireball;
import com.flpv.inbound.nuclear.model.GroundShock;
import com.flpv.inbound.nuclear.model.HearingModel;
import com.flpv.inbound.nuclear.world.ColumnScar;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.strike.Timeline;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.UnitQueue;
import com.flpv.server.FLPVExplosions;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import org.jetbrains.annotations.Nullable;

public final class Warheads {
   public static final double FRONT_SPEED = 17.15;
   public static final int DEFERRED_GIVE_UP_TICKS = 6000;
   static final int EDGE = 2;
   static final int EDGE_FLAGS = 18;

   public static boolean inboundExplosion(Explosion var0) {
      return StagedExplosion.isInbound(var0);
   }

   private Warheads() {
   }

   public static void detonate(ServerLevel var0, WeaponType var1, Vec3 var2, @Nullable Entity var3, @Nullable UUID var4) {
      if (!FLPVExplosions.off()) {
         long var5 = System.nanoTime();
         StrikeWorld var7 = StrikeWorld.get(var0);
         var7.add(new Warheads.SurfaceBlast(var0, var1, var2, var3, var4));
         var7.impactCost().step(System.nanoTime() - var5);
      }
   }

   public static void testDetonate(ServerLevel var0, WeaponType var1, Vec3 var2, @Nullable Entity var3, long var4) {
      StrikeWorld.get(var0).add(new Warheads.SurfaceBlast(var0, var1, var2, var3, (UUID)null, var4));
   }

   public static void bunkerEntry(ServerLevel var0, Vec3 var1, double var2, @Nullable Entity var4, @Nullable UUID var5) {
      long var6 = System.nanoTime();
      GroundMaterial var8 = GroundMaterial.sample(var0, BlockPos.containing(var1));
      double var9 = BunkerImpact.equivalentTnt(WeaponSpec.BUNKER.payload().article().dryMass(), var2);
      double var11 = Math.max(
         (double)((Integer)InboundConfig.SERVER.farRange.get()).intValue(), Math.min(32000.0, HearingModel.audibleRangeM(BunkerImpact.airTnt(var9)))
      );
      InboundNetwork.sendToPlayersNear(
         var0, (ServerPlayer)null, var1.x, var1.y, var1.z, var11, new S2C.BunkerImpact(var1, var8.ordinal(), (float)var2)
      );
      quake(var0, new S2C.Quake(var1, var9, 0.0, var8.ordinal(), var0.getGameTime()));
      StrikeWorld.get(var0).impactCost().step(System.nanoTime() - var6);
   }

   static void quake(ServerLevel var0, S2C.Quake var1) {
      S2C.Quake.Ground var2 = var1.source().orElseThrow();
      double var3 = GroundShock.feltRangeM(var2.model());
      if (var3 > 0.0) {
         for (ServerPlayer var6 : var0.players()) {
            if (var6.position().distanceTo(var2.pos()) <= var3) {
               InboundNetwork.sendToPlayer(var6, var1);
            }
         }
      }
   }

   public static void bunker(ServerLevel var0, Vec3 var1, Vec3 var2, @Nullable Entity var3, @Nullable UUID var4) {
      if (!FLPVExplosions.off()) {
         long var5 = System.nanoTime();
         StrikeWorld var7 = StrikeWorld.get(var0);
         var7.add(new Warheads.BunkerBlast(var0, var1, var2, var3, var4));
         var7.impactCost().step(System.nanoTime() - var5);
      }
   }

   public static double reach(float var0) {
      return var0 * 2.0F + 1.0F;
   }

   public static void whenReady(ServerLevel var0, Vec3 var1, double var2, Consumer<ServerLevel> var4) {
      if (Terrain.readyAround(var0, var1, var2)) {
         var4.accept(var0);
      } else {
         StrikeWorld.get(var0).add(new Warheads.Deferred(BlastArea.hold(var0, var1, var2), var4));
      }
   }

   static StagedExplosion explode(
      ServerLevel var0,
      @Nullable BlastArea var1,
      List<StagedExplosion> var2,
      Vec3 var3,
      float var4,
      boolean var5,
      @Nullable Entity var6,
      @Nullable Entity var7,
      @Nullable ExplosionDamageCalculator var8
   ) {
      boolean var9 = (Boolean)InboundConfig.SERVER.blockDamage.get();
      boolean var10 = var5 && (Boolean)InboundConfig.SERVER.fire.get();
      BlastArea var11 = var1 != null ? var1.retain() : BlastArea.hold(var0, var3, reach(var4));
      StagedExplosion var12 = new StagedExplosion(var11, var2, var3, var4, var10, var9, var6, var7, var8);
      var11.queued(var12, var0.getGameTime());
      StrikeWorld.get(var0).impacts().add(var0, var12);
      return var12;
   }

   public static Warheads.Probe testRays(ServerLevel var0, Vec3 var1, float var2, @Nullable ExplosionDamageCalculator var3, long var4, boolean var6, int var7) {
      StagedExplosion var8 = new StagedExplosion(BlastArea.hold(var0, var1, reach(var2)), List.of(), var1, var2, false, false, (Entity)null, (Entity)null, var3);
      var8.seed = var4;
      var8.forceVanilla = var6;
      var8.raysPerUnit = var7;
      StrikeWorld.get(var0).impacts().add(var0, var8);
      return new Warheads.Probe(var8);
   }

   public static Warheads.Probe testBlast(ServerLevel var0, Vec3 var1, float var2, boolean var3, boolean var4, LongSupplier var5, long var6) {
      StagedExplosion var8 = new StagedExplosion(
         BlastArea.hold(var0, var1, reach(var2)), List.of(), var1, var2, false, var3, (Entity)null, (Entity)null, (ExplosionDamageCalculator)null
      );
      var8.forceVanilla = var4;
      var8.clock = var5;
      var8.portionNanos = var6;
      StrikeWorld.get(var0).impacts().add(var0, var8);
      return new Warheads.Probe(var8);
   }

   public static void onDetonate(Detonate var0) {
      StagedExplosion.onDetonate(var0);
   }

   static boolean pending(List<StagedExplosion> var0) {
      for (StagedExplosion var2 : var0) {
         if (!var2.done()) {
            return true;
         }
      }

      return false;
   }

   static void unit(ServerLevel var0, BlastArea var1, List<StagedExplosion> var2, ImpactCost.Kind var3, String var4, ToIntFunction<ServerLevel> var5) {
      StrikeWorld.get(var0).impacts().add(var0, new Warheads.Unit(var1.retain(), var2, var3, var4, var5));
   }

   public static int shatter(ServerLevel var0, Vec3 var1, int var2, int var3, int var4, TagKey<Block> var5) {
      return Shatter.now(var0, var1, Shatter.Box.around(var1, var2, var3, var4, var5));
   }

   public static int shatterGlass(ServerLevel var0, Vec3 var1, double var2) {
      return Shatter.now(var0, var1, Shatter.Wave.of(var1, var2));
   }

   public static double glassReach(double var0) {
      return Shatter.Wave.of(Vec3.ZERO, var0).radius();
   }

   public static void igniteGround(ServerLevel var0, double var1, double var3) {
      if ((Boolean)InboundConfig.SERVER.fire.get() && Terrain.readyAround(var0, new Vec3(var1, 0.0, var3), 2.0)) {
         BlockPos var5 = var0.getHeightmapPos(Types.MOTION_BLOCKING, BlockPos.containing(var1, 0.0, var3));
         igniteAt(var0, var5);
      }
   }

   static boolean igniteAt(ServerLevel var0, BlockPos var1) {
      return InboundConfig.SERVER.fire.get() && Terrain.neighbourhoodReady(var0, var1.getX() >> 4, var1.getZ() >> 4)
         ? var0.getBlockState(var1).isAir() && igniteIn(var0, var1)
         : false;
   }

   static boolean igniteIn(ServerLevel var0, BlockPos var1) {
      if ((Boolean)InboundConfig.SERVER.fire.get() && Terrain.neighbourhoodReady(var0, var1.getX() >> 4, var1.getZ() >> 4)) {
         BlockState var2 = BaseFireBlock.getState(var0, var1);
         if (!BurntCompat.canIgnite(var0, var1, var2)) {
            return false;
         } else if (!var2.canSurvive(var0, var1)) {
            return false;
         } else if (FLPVHousing.blastKeeps(var0, var1)) {
            return false;
         } else {
            var0.setBlock(var1, var2, 11);
            return true;
         }
      } else {
         return false;
      }
   }

   public static void heavyImpact(ServerLevel var0, Vec3 var1, int var2, @Nullable UUID var3) {
      if (!FLPVExplosions.off()) {
         BlastArea var4 = BlastArea.hold(var0, var1, chargeReach(var2, 0.0));
         Entity var5 = var3 == null ? null : var0.getEntity(var3);

         try {
            charge(var0, var4, var1, var2, SlabBreach.Placement.SURFACE, S2C.Blast.DOWN, (Entity)null, var5);
            GroundMaterial var6 = GroundMaterial.sample(var0, BlockPos.containing(var1));
            double var7 = Math.max((double)((Integer)InboundConfig.SERVER.farRange.get()).intValue(), HearingModel.audibleRangeM(var2));
            InboundNetwork.sendToPlayersNear(
               var0,
               (ServerPlayer)null,
               var1.x,
               var1.y,
               var1.z,
               Math.min(32000.0, var7),
               new S2C.Blast(
                  1, var1, var6.ordinal(), (float)var1.y, var0.random.nextLong(), Optional.empty(), -1, S2C.Blast.DOWN, true, Optional.empty(), var2
               )
            );
         } finally {
            var4.release(var0);
         }
      }
   }

   public static void externalDust(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         Explosion var3 = var0.getExplosion();
         if (!(chargeOf(var3) > 0.0) && !var3.getDamageSource().typeHolder().unwrapKey().map(var0x -> var0x.location().getNamespace().equals("flpv")).orElse(false)) {
            Vec3 var4 = var3.getPosition();
            BlockPos var5 = BlockPos.containing(var4);
            if (Terrain.ready(var2, var5)) {
               int var6 = Terrain.height(var2, Types.MOTION_BLOCKING_NO_LEAVES, var5.getX(), var5.getZ());
               if (!(var4.y - var6 > 5.0) && !(var4.y - var6 < -3.0)) {
                  GroundMaterial var7 = GroundMaterial.sample(var2, var5.atY(var6));
                  if (!var7.isWater()) {
                     int var8 = Math.max(4, Math.min(160, var0.getAffectedBlocks().size() / 3));
                     InboundNetwork.sendToPlayersNear(
                        var2,
                        (ServerPlayer)null,
                        var4.x,
                        var4.y,
                        var4.z,
                        160.0,
                        new S2C.Blast(
                           4,
                           new Vec3(var4.x, var6, var4.z),
                           var7.ordinal(),
                           var6,
                           var2.random.nextLong(),
                           Optional.empty(),
                           -1,
                           S2C.Blast.DOWN,
                           true,
                           Optional.empty(),
                           var8
                        )
                     );
                  }
               }
            }
         }
      }
   }

   static StagedExplosion charge(
      ServerLevel var0, BlastArea var1, Vec3 var2, double var3, SlabBreach.Placement var5, @Nullable Vec3 var6, @Nullable Entity var7, @Nullable Entity var8
   ) {
      boolean var9 = (Boolean)InboundConfig.SERVER.blockDamage.get();
      StagedExplosion var10 = new StagedExplosion(var1.retain(), List.of(), var2, var3, var5, var6, var9, var7, var8);
      var1.queued(var10, var0.getGameTime());
      StrikeWorld.get(var0).impacts().add(var0, var10);
      return var10;
   }

   public static Warheads.Probe testCharge(ServerLevel var0, Vec3 var1, double var2) {
      BlastArea var4 = BlastArea.hold(var0, var1, chargeReach(var2, 0.0));
      Warheads.Probe var5 = new Warheads.Probe(charge(var0, var4, var1, var2, SlabBreach.Placement.NONE, (Vec3)null, (Entity)null, (Entity)null));
      var4.release(var0);
      return var5;
   }

   public static Warheads.Probe testBuriedCharge(ServerLevel var0, Vec3 var1, double var2, double var4) {
      return testPlaced(var0, var1, var2, SlabBreach.Placement.BURIED, var4);
   }

   public static Warheads.Probe testSurfaceCharge(ServerLevel var0, Vec3 var1, double var2, double var4) {
      return testSurfaceCharge(var0, var1, var2, var4, S2C.Blast.DOWN);
   }

   public static Warheads.Probe testSurfaceCharge(ServerLevel var0, Vec3 var1, double var2, double var4, Vec3 var6) {
      return testPlaced(var0, var1, var2, SlabBreach.Placement.SURFACE, var4, var6);
   }

   private static Warheads.Probe testPlaced(ServerLevel var0, Vec3 var1, double var2, SlabBreach.Placement var4, double var5) {
      return testPlaced(var0, var1, var2, var4, var5, S2C.Blast.DOWN);
   }

   private static Warheads.Probe testPlaced(ServerLevel var0, Vec3 var1, double var2, SlabBreach.Placement var4, double var5, Vec3 var7) {
      BlastArea var8 = BlastArea.hold(var0, var1, var5);
      Warheads.Probe var9 = new Warheads.Probe(charge(var0, var8, var1, var2, var4, var7, (Entity)null, (Entity)null));
      var8.release(var0);
      return var9;
   }

   public static Optional<S2C.Blast.Support> support(ServerLevel var0, Vec3 var1, double var2, @Nullable Vec3 var4, @Nullable Entity var5) {
      Explosion var6 = new Explosion(
         var0,
         var5,
         (DamageSource)null,
         (ExplosionDamageCalculator)null,
         var1.x,
         var1.y,
         var1.z,
         (float)StagedExplosion.breakReach(var2),
         false,
         BlockInteraction.KEEP
      );
      return SlabBreach.support(var0, var1, var2, var4, var6, new ExplosionDamageCalculator());
   }

   public static double breakReach(double var0, double var2) {
      return StagedExplosion.reachFor(var0, var2);
   }

   public static double chargeOf(Explosion var0) {
      return StagedExplosion.chargeOf(var0);
   }

   static double chargeReach(double var0, double var2) {
      double var4 = 2.0 * CraterModel.chargeRadius(var0, CraterModel.Soil.WET) + 1.0;
      return Math.max(StagedExplosion.breakReach(var0), Math.max(var4, FuelFireball.diameter(FuelFireball.ballKg(var2)) / 2.0)) + 2.0;
   }

   static Vec3 axis(@Nullable Entity var0) {
      if (var0 == null) {
         return S2C.Blast.DOWN;
      } else {
         Vec3 var1 = var0.getDeltaMovement();
         if (var1.lengthSqr() < 1.0E-8) {
            var1 = var0.getLookAngle();
         }

         return var1.lengthSqr() < 1.0E-8 ? S2C.Blast.DOWN : var1.normalize();
      }
   }

   public static FragmentStrike testFragments(ServerLevel var0, WeaponType var1, Vec3 var2, Vec3 var3, long var4) {
      FragmentModel var6 = Objects.requireNonNull(FragmentModel.of(var1.spec()), "weapon has no fragments");
      return FragmentStrike.queue(
         var0,
         (BlastArea)null,
         List.of(),
         () -> true,
         var6,
         var2,
         var3,
         var4,
         (Entity)null,
         (Entity)null,
         (Boolean)InboundConfig.SERVER.shatterGlass.get(),
         (Boolean)InboundConfig.SERVER.blockDamage.get()
      );
   }

   static final class BunkerBlast implements Timeline {
      static final int CHIMNEY_TICK = 22;
      static final int FRACTURE_SLICES = 1;
      private final Vec3 pos;
      private final Vec3 entry;
      @Nullable
      private final Entity direct;
      @Nullable
      private final Entity owner;
      private final GroundMaterial ventMat;
      private final S2C.Quake groundShock;
      private boolean groundSent;
      private final BuriedBlast law;
      private final int cover;
      private final double hole;
      private final BlastArea area;
      private final List<StagedExplosion> main;
      private int t;

      BunkerBlast(ServerLevel var1, Vec3 var2, Vec3 var3, @Nullable Entity var4, @Nullable UUID var5) {
         this.pos = var2;
         this.entry = var3;
         this.direct = var4;
         this.owner = var5 == null ? null : var1.getPlayerByUUID(var5);
         BlockPos var6 = BlockPos.containing(var2);
         GroundMaterial var7 = GroundMaterial.sample(var1, var6);
         this.ventMat = GroundMaterial.sample(var1, BlockPos.containing(var3));
         this.cover = surfaceAbove(var1, var6);
         WeaponSpec.Airframe var8 = WeaponSpec.BUNKER.payload();
         this.law = new BuriedBlast(WeaponSpec.BUNKER.warheadTnt(), BunkerCover.depth(this.cover, var2.y));
         this.hole = Math.PI * var8.article().diameter() * var8.article().diameter() / 4.0;
         double var9 = this.law.airCharge(this.hole);
         this.groundShock = new S2C.Quake(var2, this.law.tnt(), this.law.depth(), var7.ordinal(), var1.getGameTime());
         Vec3 var11 = new Vec3(var2.x, this.cover, var2.z);
         double var12 = Math.max(this.law.fracture(), Math.max(this.law.chimney(), 2.0 * this.law.craterRadius(CraterModel.Soil.WET) + 1.0)) + 2.0;
         this.area = BlastArea.hold(var1, var2, var12);
         double var14 = Math.max((double)((Integer)InboundConfig.SERVER.farRange.get()).intValue(), Math.min(32000.0, HearingModel.audibleRangeM(var9)));
         InboundNetwork.sendToPlayersNear(
            var1,
            (ServerPlayer)null,
            var2.x,
            var2.y,
            var2.z,
            var14,
            new S2C.Blast(
               2, var2, var7.ordinal(), this.cover, var1.random.nextLong(), Optional.ofNullable(var4).map(Entity::getUUID), WeaponType.BUNKER.id()
            )
         );
         ArrayList var16 = new ArrayList(2);
         double var17 = this.law.breaches() ? this.law.tnt() - var9 : this.law.tnt();
         if (var17 > 0.0) {
            var16.add(Warheads.charge(var1, this.area, var2, var17, SlabBreach.Placement.BURIED, (Vec3)null, var4, this.owner));
         }

         if (this.law.breaches() && var9 > 0.0) {
            var16.add(Warheads.charge(var1, this.area, var11.add(0.0, 0.5, 0.0), var9, SlabBreach.Placement.NONE, (Vec3)null, var4, this.owner));
         }

         this.main = List.copyOf(var16);
      }

      @Override
      public boolean tick(ServerLevel var1) {
         this.t++;
         if (this.t == 1) {
            boolean var2 = (Boolean)InboundConfig.SERVER.blockDamage.get();
            Warheads.unit(var1, this.area, this.main, ImpactCost.Kind.HITS, "Crush zone", var1x -> !this.happened() ? 0 : this.crushBodies(var1x));
            if (var2) {
               if (this.law.breaches()) {
                  Warheads.unit(var1, this.area, this.main, ImpactCost.Kind.GROUND, "Ejection crater", var1x -> this.happened() ? this.crater(var1x) : 0);
               }

               int var3 = Mth.ceil(this.law.crush());

               for (int var4 = -var3; var4 <= var3; var4++) {
                  int var5 = var4;
                  Warheads.unit(var1, this.area, this.main, ImpactCost.Kind.GROUND, "Cavity", var2x -> this.happened() ? this.cavitySlice(var2x, var5) : 0);
               }
            }

            if (this.law.breaches()) {
               if ((Boolean)InboundConfig.SERVER.shatterGlass.get()) {
                  Vec3 var7 = new Vec3(this.pos.x, this.cover, this.pos.z);
                  Shatter.queue(var1, this.area, this.main, var7, Shatter.Wave.of(var7, this.law.airCharge(this.hole)));
               }
            } else {
               Warheads.unit(
                  var1,
                  this.area,
                  this.main,
                  ImpactCost.Kind.DEBRIS,
                  "Vent",
                  var1x -> {
                     if (!this.happened()) {
                        return 0;
                     } else {
                        double var2x = this.law.airCharge(this.hole);
                        InboundNetwork.sendToPlayersNear(
                           var1x,
                           (ServerPlayer)null,
                           this.entry.x,
                           this.entry.y,
                           this.entry.z,
                           Math.max((double)((Integer)InboundConfig.SERVER.farRange.get()).intValue(), Math.min(32000.0, HearingModel.audibleRangeM(var2x))),
                           new S2C.Vent(this.entry, this.ventMat.ordinal(), (float)var2x)
                        );
                        return 1;
                     }
                  }
               );
            }
         }

         if (this.t == 2 && (Boolean)InboundConfig.SERVER.blockDamage.get()) {
            int var6 = Mth.ceil(this.law.fracture());

            for (int var8 = -var6; var8 <= var6; var8++) {
               int var9 = Math.min(var6, var8 + 1 - 1);
               int var10 = var8;
               Warheads.unit(var1, this.area, this.main, ImpactCost.Kind.GROUND, "Fractures", var3x -> {
                  int var4x = 0;

                  for (int var5x = var10; var5x <= var9 && this.happened(); var5x++) {
                     var4x += this.fractureSlice(var3x, var5x);
                  }

                  return var4x;
               });
            }
         }

         if (this.t == 22 && (Boolean)InboundConfig.SERVER.collapse.get() && (Boolean)InboundConfig.SERVER.blockDamage.get() && !this.law.breaches()) {
            Warheads.unit(var1, this.area, this.main, ImpactCost.Kind.GROUND, "Roof collapse", var1x -> this.happened() ? this.chimney(var1x) : 0);
         }

         if (!this.groundSent && this.happened()) {
            Warheads.quake(var1, this.groundShock);
            this.groundSent = true;
         }

         return this.t < 22 || !this.groundSent && Warheads.pending(this.main);
      }

      @Override
      public void end(ServerLevel var1) {
         this.area.release(var1);
      }

      private boolean happened() {
         return !this.main.isEmpty() && this.main.get(0).happened();
      }

      private static int surfaceAbove(ServerLevel var0, BlockPos var1) {
         int[] var2 = new int[BunkerCover.RING.length];

         for (int var3 = 0; var3 < var2.length; var3++) {
            var2[var3] = var0.getHeight(
               Types.MOTION_BLOCKING_NO_LEAVES, var1.getX() + BunkerCover.RING[var3][0], var1.getZ() + BunkerCover.RING[var3][1]
            );
         }

         return BunkerCover.surface(var2);
      }

      private int crushBodies(ServerLevel var1) {
         double var2 = this.law.crush();
         int var4 = 0;

         for (LivingEntity var6 : var1.getEntitiesOfClass(LivingEntity.class, new AABB(this.pos, this.pos).inflate(var2), LivingEntity::isAlive)) {
            if (!(var6.position().distanceTo(this.pos) > var2)) {
               var6.hurt(ModDamageTypes.source(var1, ModDamageTypes.SHOCKWAVE, this.direct, this.owner), Float.MAX_VALUE);
               var4++;
            }
         }

         return var4;
      }

      private int cavitySlice(ServerLevel var1, int var2) {
         BlockPos var3 = BlockPos.containing(this.pos);
         double var4 = this.law.cavity();
         double var6 = this.law.crush();
         int var8 = Mth.ceil(var6);
         int var9 = 0;
         MutableBlockPos var10 = new MutableBlockPos();

         for (int var11 = -var8; var11 <= var8; var11++) {
            for (int var12 = -var8; var12 <= var8; var12++) {
               double var13 = Math.sqrt(var11 * var11 + var2 * var2 + var12 * var12);
               if (!(var13 > var6)) {
                  var10.set(var3.getX() + var11, var3.getY() + var2, var3.getZ() + var12);
                  if (var1.isInWorldBounds(var10) && Terrain.ready(var1, var10)) {
                     var9++;
                     BlockState var15 = var1.getBlockState(var10);
                     if (!var15.isAir()) {
                        ModDataMaps.Penetrability var16 = ModDataMaps.Penetrability.of(var15);
                        if (var16.kind() != Penetration.Kind.STOP && var16.kind() != Penetration.Kind.FLUID) {
                           if (var13 <= var4) {
                              ColumnScar.replace(var1, var10.immutable(), var15, Blocks.AIR.defaultBlockState(), 3);
                           } else {
                              BlockState var17 = rubble(var15, ModDataMaps.Penetrability.find(var15));
                              if (var17 != null && !var15.is(var17.getBlock())) {
                                 ColumnScar.replace(var1, var10.immutable(), var15, var17, 3);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         return var9;
      }

      @Nullable
      private static BlockState rubble(BlockState var0, @Nullable ModDataMaps.Penetrability var1) {
         if (var1 == null) {
            return null;
         } else if (var0.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
         } else if (!var0.is(BlockTags.BASE_STONE_OVERWORLD) && !var0.is(BlockTags.STONE_ORE_REPLACEABLES)) {
            return var1.kind() != Penetration.Kind.ROCK && var1.kind() != Penetration.Kind.CONCRETE ? null : Blocks.GRAVEL.defaultBlockState();
         } else {
            return Blocks.COBBLESTONE.defaultBlockState();
         }
      }

      private int fractureSlice(ServerLevel var1, int var2) {
         BlockPos var3 = BlockPos.containing(this.pos);
         double var4 = this.law.fracture();
         double var6 = this.law.crush();
         int var8 = Mth.ceil(var4);
         int var9 = 0;
         RandomSource var10 = var1.random;
         MutableBlockPos var11 = new MutableBlockPos();
         MutableBlockPos var12 = new MutableBlockPos();

         for (int var13 = -var8; var13 <= var8; var13++) {
            for (int var14 = -var8; var14 <= var8; var14++) {
               double var15 = Math.sqrt(var13 * var13 + var2 * var2 + var14 * var14);
               if (!(var15 > var4) && !(var15 <= var6)) {
                  var11.set(var3.getX() + var13, var3.getY() + var2, var3.getZ() + var14);
                  var12.set(var11.getX(), var11.getY() + 1, var11.getZ());
                  if (var1.isInWorldBounds(var12) && Terrain.ready(var1, var11)) {
                     var9++;
                     if (var1.getBlockState(var11).isAir()) {
                        BlockState var17 = var1.getBlockState(var12);
                        if (var17.is(ModTags.NUKE_GROUND) && !(var10.nextDouble() > 1.0 - var15 / var4)) {
                           ModDataMaps.Penetrability var18 = ModDataMaps.Penetrability.of(var17);
                           if (var18.kind() == Penetration.Kind.ROCK || var18.kind() == Penetration.Kind.SOIL) {
                              ColumnScar.replace(var1, var12.immutable(), var17, Blocks.GRAVEL.defaultBlockState(), 3);
                           }
                        }
                     }
                  }
               }
            }
         }

         return var9;
      }

      private int chimney(ServerLevel var1) {
         BlockPos var2 = BlockPos.containing(this.pos);
         double var3 = this.law.cavity();
         int var5 = Mth.ceil(var3);
         int var6 = Math.min(this.cover, var2.getY() + Mth.ceil(this.law.chimney()));
         int var7 = 0;
         MutableBlockPos var8 = new MutableBlockPos();

         for (int var9 = var2.getY() + 1; var9 <= var6; var9++) {
            for (int var10 = -var5; var10 <= var5; var10++) {
               for (int var11 = -var5; var11 <= var5; var11++) {
                  if (!(var10 * var10 + var11 * var11 > var3 * var3)) {
                     var8.set(var2.getX() + var10, var9, var2.getZ() + var11);
                     if (var1.isInWorldBounds(var8) && Terrain.ready(var1, var8)) {
                        var7++;
                        BlockState var12 = var1.getBlockState(var8);
                        if (!var12.isAir()) {
                           ModDataMaps.Penetrability var13 = ModDataMaps.Penetrability.of(var12);
                           if (var13.kind() != Penetration.Kind.STOP && var13.kind() != Penetration.Kind.FLUID && !var12.is(Blocks.GRAVEL)) {
                              ColumnScar.replace(var1, var8.immutable(), var12, Blocks.GRAVEL.defaultBlockState(), 3);
                           }
                        }
                     }
                  }
               }
            }
         }

         if (this.law.subsides()) {
            Vec3 var14 = new Vec3(this.pos.x, this.cover, this.pos.z);
            double var15 = (Math.PI * 4.0 / 3.0) * Math.pow(var3, 3.0);
            InboundNetwork.sendToPlayersNear(
               var1,
               (ServerPlayer)null,
               var14.x,
               var14.y,
               var14.z,
               ((Integer)InboundConfig.SERVER.farRange.get()).intValue(),
               new S2C.Collapse(var14, this.ventMat.ordinal(), (float)var15)
            );
         }

         return var7;
      }

      private int crater(ServerLevel var1) {
         CraterModel.Soil var2 = this.ventMat.soil();
         return Craters.dig(
            var1, new Vec3(this.pos.x, this.cover, this.pos.z), this.law.craterRadius(var2), this.law.craterDepth(var2), this.ventMat
         );
      }
   }

   private static final class Deferred implements Timeline {
      private final BlastArea area;
      private final Consumer<ServerLevel> action;
      private int waited;

      Deferred(BlastArea var1, Consumer<ServerLevel> var2) {
         this.area = var1;
         this.action = var2;
      }

      @Override
      public boolean tick(ServerLevel var1) {
         if (this.area.ready(var1)) {
            this.action.accept(var1);
            return false;
         } else if (++this.waited < 6000) {
            return true;
         } else {
            Vec3 var2 = this.area.centre();
            Inbound.LOG
               .warn(
                  "Blast at {} {} {} cancelled: area did not load within {} ticks",
                  new Object[]{Mth.floor(var2.x), Mth.floor(var2.y), Mth.floor(var2.z), 6000}
               );
            return false;
         }
      }

      @Override
      public void end(ServerLevel var1) {
         this.area.release(var1);
      }
   }

   public static final class Probe {
      private final StagedExplosion job;

      private Probe(StagedExplosion var1) {
         this.job = var1;
      }

      public boolean done() {
         return this.job.done();
      }

      public boolean vanilla() {
         return this.job.vanilla();
      }

      public boolean picking() {
         return this.job.picking();
      }

      public boolean handedDamage() {
         return this.job.handedDamage();
      }

      public int portions() {
         return this.job.portions;
      }

      public int largestPortion() {
         return this.job.largestPortion;
      }

      public int slowBlocks() {
         return this.job.slowBlocks();
      }

      public int breached() {
         return this.job.breached;
      }
   }

   static final class SurfaceBlast implements Timeline {
      private final WeaponType weapon;
      private final Vec3 pos;
      @Nullable
      private final Entity direct;
      @Nullable
      private final Entity owner;
      private final GroundMaterial mat;
      private final BlastArea area;
      private final List<StagedExplosion> main;
      private final boolean onCraft;
      private final boolean inPlots;
      private final long seed;
      private final double reach;
      private final long born;
      private final Vec3 axis;

      SurfaceBlast(ServerLevel var1, WeaponType var2, Vec3 var3, @Nullable Entity var4, @Nullable UUID var5) {
         this(var1, var2, var3, var4, var5, var1.random.nextLong());
      }

      SurfaceBlast(ServerLevel var1, WeaponType var2, Vec3 var3, @Nullable Entity var4, @Nullable UUID var5, long var6) {
         this.weapon = var2;
         this.pos = var3;
         WeaponSpec var8 = var2.spec();
         double var9 = Warheads.chargeReach(var8.charge(), var8.fuelAtImpact());
         float var11 = StagedExplosion.craftPower(var1, var3, var8.charge());
         if (var11 > 0.0F) {
            var9 = Math.max(var9, StagedExplosion.craftReach(var11));
         }

         this.area = BlastArea.hold(var1, var3, var9);
         this.direct = var4;
         this.owner = var5 == null ? null : var1.getPlayerByUUID(var5);
         this.mat = GroundMaterial.sample(var1, BlockPos.containing(var3));

         byte var12 = switch (var8.blast()) {
            case MISSILE -> 1;
            case ROCKET -> 3;
            case DRONE, NONE -> 0;
         };
         double var14 = Math.max(
            (double)((Integer)InboundConfig.SERVER.farRange.get()).intValue(), Math.min(32000.0, HearingModel.audibleRangeM(var8.charge()))
         );
         this.reach = var14;
         this.born = var1.getGameTime();
         this.seed = var6;
         this.axis = Warheads.axis(var4);
         this.inPlots = SubLevels.inPlotGrid(var1, new ChunkPos(BlockPos.containing(var3)));
         this.onCraft = this.inPlots || !SubLevels.near(var1, var3, 1.0).isEmpty();
         Optional var16 = !this.onCraft && var8.charge() > 0.0 ? Warheads.support(var1, var3, var8.charge(), this.axis, var4) : Optional.empty();
         InboundNetwork.sendToPlayersNear(
            var1,
            (ServerPlayer)null,
            var3.x,
            var3.y,
            var3.z,
            var14,
            new S2C.Blast(
               var12, var3, this.mat.ordinal(), (float)var3.y, var6, Optional.ofNullable(var4).map(Entity::getUUID), var2.id(), this.axis, true, var16
            )
         );
         this.main = var8.charge() > 0.0
            ? List.of(
               Warheads.charge(
                  var1, this.area, var3, var8.charge(), this.onCraft ? SlabBreach.Placement.NONE : SlabBreach.Placement.SURFACE, this.axis, var4, this.owner
               )
            )
            : List.of();
      }

      private boolean happened() {
         return !this.main.isEmpty() && this.main.get(0).happened();
      }

      @Override
      public boolean tick(ServerLevel var1) {
         boolean var2 = this.weapon.spec().blast() == WeaponSpec.Blast.MISSILE;
         if (this.main.isEmpty()) {
            return false;
         } else {
            if ((Boolean)InboundConfig.SERVER.blockDamage.get() && !this.onCraft) {
               Warheads.unit(
                  var1,
                  this.area,
                  this.main,
                  ImpactCost.Kind.GROUND,
                  "Crater",
                  var1x -> this.happened() ? Craters.dig(var1x, this.pos, this.weapon.spec().charge(), this.mat, this.seed) : 0
               );
            }

            if (this.weapon.spec().fuelAtImpact() > 0.0 && !this.onCraft) {
               Craters.ignite(var1, this.area, this.main, this::happened, this.pos, this.weapon.spec().fuelAtImpact());
               Warheads.unit(
                  var1,
                  this.area,
                  this.main,
                  ImpactCost.Kind.GROUND,
                  "Fuel fire",
                  var1x -> this.happened() ? FuelFires.pour(var1x, this.pos, this.weapon, this.born, this.reach) : 0
               );
            }

            Warheads.unit(
               var1,
               this.area,
               this.main,
               ImpactCost.Kind.DEBRIS,
               "Debris",
               var2x -> !this.happened() ? 0 : (var2 ? DebrisSpawner.missile(var2x, this.pos, this.mat) : DebrisSpawner.drone(var2x, this.pos, this.mat))
            );
            FragmentModel var3 = FragmentModel.of(this.weapon.spec());
            if (var3 != null && !this.inPlots) {
               FragmentStrike.queue(
                  var1,
                  this.area,
                  this.main,
                  this::happened,
                  var3,
                  this.pos,
                  this.axis,
                  this.seed,
                  this.direct,
                  this.owner,
                  (Boolean)InboundConfig.SERVER.shatterGlass.get(),
                  (Boolean)InboundConfig.SERVER.blockDamage.get()
               );
            }

            if ((Boolean)InboundConfig.SERVER.shatterGlass.get()) {
               Shatter.queue(var1, this.area, this.main, this.pos, Shatter.Wave.of(this.pos, this.weapon.spec().charge()));
            }

            return false;
         }
      }

      @Override
      public void end(ServerLevel var1) {
         this.area.release(var1);
      }
   }

   private record Unit(BlastArea area, List<StagedExplosion> after, ImpactCost.Kind kind, String what, ToIntFunction<ServerLevel> work)
      implements UnitQueue.Job {
      @Override
      public boolean ready(ServerLevel var1) {
         return this.area.ready(var1);
      }

      @Override
      public boolean blocked() {
         return Warheads.pending(this.after);
      }

      @Override
      public int unitKind() {
         return this.kind.ordinal();
      }

      @Override
      public boolean step(ServerLevel var1) {
         long var2 = System.nanoTime();
         int var4 = this.work.applyAsInt(var1);
         this.area.record(var1, this.kind, System.nanoTime() - var2, var4);
         return false;
      }

      @Override
      public void end(ServerLevel var1) {
         this.area.release(var1);
      }

      @Override
      public String describe() {
         Vec3 var1 = this.area.centre();
         return this.what + " at " + Mth.floor(var1.x) + " " + Mth.floor(var1.y) + " " + Mth.floor(var1.z);
      }
   }
}
