package com.flpv.inbound.warhead;

import com.flpv.housing.FLPVHousing;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.VehicleCombat;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.nuclear.model.BlastDamage;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.world.BlastBody;
import com.flpv.inbound.nuclear.world.BlockResponse;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.strike.ImpactCost;
import com.flpv.inbound.util.PoiRecords;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.work.UnitQueue;
import com.flpv.inbound.work.WorkScheduler;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import org.jetbrains.annotations.Nullable;

final class StagedExplosion implements UnitQueue.Job {
   static final long PORTION_NANOS = 5000000L;
   static final long SLOW_BLOCK_NANOS = 10000000L;
   static final int BATCH = 16;
   static final int RAYS_PER_UNIT = 128;
   static final int ENTITIES_PER_UNIT = 8;
   private static final double[] RAY_X;
   private static final double[] RAY_Y;
   private static final double[] RAY_Z;
   boolean forceVanilla;
   int raysPerUnit = 128;
   @Nullable
   Long seed;
   @Nullable
   LongSupplier clock;
   long portionNanos = 5000000L;
   int portions;
   int largestPortion;
   private final BlastArea area;
   private final double charge;
   private Vec3 centre;
   private final double breakReach;
   private final double hitReach;
   private long waveId;
   @Nullable
   private StagedExplosion.Room room;
   @Nullable
   private BlastBody.Wave wave;
   private SlabBreach.Placement placement = SlabBreach.Placement.NONE;
   @Nullable
   private Vec3 axis;
   @Nullable
   private SlabBreach.Origin breach;
   private boolean breachLocated;
   int breached;
   private final LongArrayList breachPath = new LongArrayList();
   private final List<StagedExplosion> after;
   private final Vec3 at;
   private final float power;
   private final boolean fire;
   private final boolean blocks;
   @Nullable
   private final Entity direct;
   @Nullable
   private final Entity owner;
   @Nullable
   private final ExplosionDamageCalculator calculator;
   private StagedExplosion.Phase phase = StagedExplosion.Phase.START;
   @Nullable
   private Explosion explosion;
   private ExplosionDamageCalculator damage = new ExplosionDamageCalculator();
   @Nullable
   private DamageSource source;
   private float[] strength = new float[0];
   private int nextRay;
   private final Set<BlockPos> chosen = new HashSet<>();
   private List<Entity> entities = List.of();
   private int nextEntity;
   private List<Double> bodyRanges = List.of();
   private long beganAt;
   private long frontDueTick;
   private LongSupplier frontTime = () -> Long.MAX_VALUE;
   private final Map<Entity, BlastBody.Before> bodyBefore = new IdentityHashMap<>();
   private final Set<ServerPlayer> told = new HashSet<>();
   private List<BlockPos> toBlow = List.of();
   private List<Block> blocksAtRays = List.of();
   private int next;
   private final IntArrayList batch = new IntArrayList();
   private List<BlockPos> picked = List.of();
   private List<BlockPos> crafts = List.of();
   private List<Block> craftBlocks = List.of();
   private final Long2ObjectOpenHashMap<UUID> craftOwners = new Long2ObjectOpenHashMap();
   private boolean partitioned;
   private boolean vanilla;
   private boolean vanillaDamage;
   @Nullable
   private static Explosion driving;
   @Nullable
   private static List<Entity> handed;
   private final List<Pair<ItemStack, BlockPos>> drops = new ArrayList<>();
   private boolean done;
   private final long[] stages = new long[ExplosionStage.values().length];
   private final StagedExplosion.RayCounts counts = new StagedExplosion.RayCounts();
   static final int ROOM_CELLS = 4000;
   private static final float BLAST_PROOF = 1200.0F;
   private static final double STEP = 0.3;
   private final List<StagedExplosion.CraftFront> craftFront = new ArrayList<>();
   private int nextCraft;
   private List<SubLevelAccess> craftScan;
   private int scanCraft;
   private Iterator<BlockPos> craftCells;
   private double nearestCraft = Double.POSITIVE_INFINITY;
   private float frontCraftPower;
   private BlastArea frontArea;
   private double lightReach = -1.0;
   private static final double LIGHT_PSI = 4.0;
   private static final float BREAKS_ANYTHING = 1000.0F;
   private static double craftCharge;
   private static final Map<Explosion, Double> CHARGES;
   private boolean started;
   private boolean cancelled;
   private int blown;

   static boolean isInbound(Explosion var0) {
      return var0 != null && (var0 == driving || craftCharge > 0.0 || CHARGES.containsKey(var0));
   }

   static int rays() {
      return RAY_X.length;
   }

   StagedExplosion(
      BlastArea var1,
      List<StagedExplosion> var2,
      Vec3 var3,
      float var4,
      boolean var5,
      boolean var6,
      @Nullable Entity var7,
      @Nullable Entity var8,
      @Nullable ExplosionDamageCalculator var9
   ) {
      this(var1, var2, var3, var4, 0.0, var5, var6, var7, var8, var9);
   }

   StagedExplosion(
      BlastArea var1,
      List<StagedExplosion> var2,
      Vec3 var3,
      double var4,
      SlabBreach.Placement var6,
      @Nullable Vec3 var7,
      boolean var8,
      @Nullable Entity var9,
      @Nullable Entity var10
   ) {
      this(var1, var2, var3, (float)breakReach(var4), var4, false, var8, var9, var10, (ExplosionDamageCalculator)null);
      this.placement = var6;
      this.axis = var7;
   }

   private StagedExplosion(
      BlastArea var1,
      List<StagedExplosion> var2,
      Vec3 var3,
      float var4,
      double var5,
      boolean var7,
      boolean var8,
      @Nullable Entity var9,
      @Nullable Entity var10,
      @Nullable ExplosionDamageCalculator var11
   ) {
      this.area = var1;
      this.after = var2;
      this.at = var3;
      this.centre = var3;
      this.charge = var5;
      this.breakReach = var5 > 0.0 ? breakReach(var5) : 0.0;
      this.hitReach = var5 > 0.0 ? hitReach(var5) : 0.0;
      this.power = var4;
      this.fire = var7;
      this.blocks = var8;
      this.direct = var9;
      this.owner = var10;
      this.calculator = var11;
   }

   boolean done() {
      return this.done;
   }

   @Override
   public boolean ready(ServerLevel var1) {
      return (this.phase != StagedExplosion.Phase.FRONT || var1.getGameTime() >= this.frontDueTick)
         && this.area.ready(var1)
         && (this.frontArea == null || this.frontArea.ready(var1));
   }

   boolean vanilla() {
      return this.vanilla;
   }

   boolean handedDamage() {
      return this.vanilla && !this.vanillaDamage;
   }

   boolean picking() {
      if (!this.done) {
         if (this.charge > 0.0) {
            if (this.phase.ordinal() <= StagedExplosion.Phase.REMEMBER.ordinal()) {
               return true;
            }
         } else if (this.phase.ordinal() < StagedExplosion.Phase.BLOCKS.ordinal()) {
            return true;
         }
      }

      return false;
   }

   boolean waiting() {
      return Warheads.pending(this.after);
   }

   @Override
   public boolean blocked() {
      return this.waiting()
         || this.phase == StagedExplosion.Phase.FRONT && this.frontTime.getAsLong() < this.frontDueTick
         || (this.phase == StagedExplosion.Phase.BLOCKS || this.phase == StagedExplosion.Phase.FRONT) && this.area.peersPicking(this);
   }

   @Override
   public int unitKind() {
      return this.kind().ordinal();
   }

   private ImpactCost.Kind kind() {
      return switch (this.phase) {
         case START, RAYS, GAS -> ImpactCost.Kind.RAYS;
         case DETONATE, REMEMBER, DAMAGE -> ImpactCost.Kind.HITS;
         case SPLIT, FRONT, BLOCKS -> ImpactCost.Kind.BLOCKS;
      };
   }

   @Override
   public boolean step(ServerLevel var1) {
      long var2 = System.nanoTime();
      ImpactCost.Kind var4 = this.kind();
      long[] var5 = (long[])this.stages.clone();
      int var6 = 0;
      boolean var7;
      switch (this.phase) {
         case START:
            var6 = 1;
            var7 = this.charge > 0.0 ? this.startCharge(var1) : this.start(var1);
            break;
         case RAYS:
            var7 = this.charge > 0.0 ? this.chargeRays(var1) : this.rays(var1);
            break;
         case GAS:
            var7 = this.gas(var1);
            break;
         case DETONATE:
            var7 = this.detonate(var1);
            break;
         case REMEMBER:
            var7 = this.remember(var1);
            break;
         case DAMAGE:
            var7 = this.damage(var1);
            break;
         case SPLIT:
            var7 = this.split(var1);
            break;
         case FRONT:
            var7 = this.front(var1);
            var6 = this.blown;
            break;
         default:
            var7 = this.portion(var1);
            var6 = this.blown;
      }

      this.area.record(var1, var4, System.nanoTime() - var2, var6);

      for (int var8 = 0; var8 < var5.length; var8++) {
         var5[var8] = this.stages[var8] - var5[var8];
      }

      this.area.recordStages(var1, var5);
      if (!var7) {
         this.popDrops(var1);
      }

      return var7;
   }

   private void time(ExplosionStage var1, long var2) {
      long[] var4 = this.stages;
      int var5 = var1.ordinal();
      var4[var5] += System.nanoTime() - var2;
   }

   private boolean start(ServerLevel var1) {
      long var2 = System.nanoTime();
      ExplosionInteraction var4 = this.blocks ? ExplosionInteraction.BLOCK : ExplosionInteraction.NONE;
      if (SubLevels.inPlotGrid(var1, new ChunkPos(BlockPos.containing(this.at)))) {
         this.counts.vanilla++;
         this.explosion = var1.explode(
            this.direct,
            ModDamageTypes.source(var1, ModDamageTypes.STRIKE, this.direct, this.owner),
            this.calculator,
            this.at.x,
            this.at.y,
            this.at.z,
            this.power,
            this.fire,
            var4
         );
         return false;
      } else {
         BlockInteraction var5 = this.blocks ? BlockInteraction.DESTROY_WITH_DECAY : BlockInteraction.KEEP;
         this.source = ModDamageTypes.source(var1, ModDamageTypes.STRIKE, this.direct, this.owner);
         Explosion var6 = new Explosion(
            var1, this.direct, this.source, this.calculator, this.at.x, this.at.y, this.at.z, this.power, this.fire, var5
         );
         this.explosion = var6;
         if (this.calculator != null) {
            this.damage = this.calculator;
         }

         boolean var7 = ForgeEventFactory.onExplosionStart(var1, var6);
         this.time(ExplosionStage.START, var2);
         if (var7) {
            return false;
         } else {
            double var8 = Warheads.reach(this.power);
            this.counts.craftQueries++;
            if (this.seed != null) {
               var1.random.setSeed(this.seed);
            }

            if (!this.forceVanilla && !SubLevels.mayHaveCraftNear(var1, this.at, var8)) {
               var2 = System.nanoTime();
               var1.gameEvent((Entity)null, GameEvent.EXPLODE, this.at);
               this.time(ExplosionStage.GAME_EVENT, var2);
               this.strength = new float[rays()];

               for (int var10 = 0; var10 < this.strength.length; var10++) {
                  this.strength[var10] = this.power * (0.7F + var1.random.nextFloat() * 0.6F);
               }

               this.phase = StagedExplosion.Phase.RAYS;
               return true;
            } else {
               return this.vanilla(var1, var6);
            }
         }
      }
   }

   private boolean vanilla(ServerLevel var1, Explosion var2) {
      this.counts.vanilla++;
      this.vanilla = true;
      long var3 = System.nanoTime();
      Explosion var5 = driving;
      List var6 = handed;
      driving = var2;
      handed = null;

      List var7;
      try {
         var2.explode();
      } finally {
         var7 = handed;
         handed = var6;
         driving = var5;
      }

      this.time(ExplosionStage.VANILLA, var3);
      if (var7 != null) {
         this.entities = (List<Entity>)var7;
      } else {
         this.vanillaDamage = true;

         for (ServerPlayer var9 : var1.players()) {
            if (var9.distanceToSqr(this.at.x, this.at.y, this.at.z) < 4096.0) {
               this.tell(var9, (Vec3)var2.getHitPlayers().get(var9));
            }
         }
      }

      this.partition(var1);
      if (this.vanillaDamage) {
         this.blowCrafts(var1);
      }

      this.phase = StagedExplosion.Phase.SPLIT;
      return true;
   }

   private boolean rays(ServerLevel var1) {
      long var2 = System.nanoTime();
      Explosion var4 = this.explosion;
      int var5 = Math.min(rays(), this.nextRay + this.raysPerUnit);

      for (int var6 = this.nextRay; var6 < var5; var6++) {
         float var7 = this.strength[var6];
         double var8 = this.at.x;
         double var10 = this.at.y;
         double var12 = this.at.z;
         double var14 = RAY_X[var6];
         double var16 = RAY_Y[var6];
         double var18 = RAY_Z[var6];
         BlockPos var20 = null;
         BlockState var21 = null;

         for (Optional<Float> var22 = Optional.empty(); var7 > 0.0F; var7 -= 0.22500001F) {
            BlockPos var23 = BlockPos.containing(var8, var10, var12);
            if (var23.equals(var20)) {
               this.counts.cached++;
            } else {
               if (!var1.isInWorldBounds(var23)) {
                  break;
               }

               var21 = var1.getBlockState(var23);
               FluidState var24 = var1.getFluidState(var23);
               var22 = this.damage.getBlockExplosionResistance(var4, var1, var23, var21, var24);
               var20 = var23;
            }

            this.counts.steps++;
            if (var21.isAir()) {
               this.counts.airSteps++;
            }

            if (var22.isPresent()) {
               var7 -= (var22.get() + 0.3F) * 0.3F;
            }

            if (var7 > 0.0F && this.damage.shouldBlockExplode(var4, var1, var23, var21, var7)) {
               this.chosen.add(var23);
            }

            var8 += var14 * 0.3F;
            var10 += var16 * 0.3F;
            var12 += var18 * 0.3F;
         }
      }

      this.nextRay = var5;
      this.time(ExplosionStage.RAYS, var2);
      if (this.nextRay >= rays()) {
         this.phase = StagedExplosion.Phase.DETONATE;
      }

      return true;
   }

   static double breakReach(double var0) {
      return reachFor(0.8F, var0) + 1.0;
   }

   static double hitReach(double var0) {
      return BlastModel.rangeForSurfaceOverpressure(BlastModel.kpa(0.8F), var0);
   }

   static double reachFor(double var0, double var2) {
      double var4 = BlastModel.kpa(var0);
      double var6 = 0.05;
      double var8 = 10000.0;
      if (!breaksOpen(var6, var2, var4)) {
         return 0.0;
      } else {
         for (int var10 = 0; var10 < 60; var10++) {
            double var11 = Math.sqrt(var6 * var8);
            if (breaksOpen(var11, var2, var4)) {
               var6 = var11;
            } else {
               var8 = var11;
            }
         }

         return var6;
      }
   }

   private static boolean breaksOpen(double var0, double var2, double var4) {
      double var6 = 0.85F;
      return BlastDamage.breaks(BlastModel.surfaceOverpressureKpa(var0, var2) / var6, BlastModel.chemicalImpulse(var0, var2, true) / var6, var4);
   }

   private boolean startCharge(ServerLevel var1) {
      long var2 = System.nanoTime();
      if (SubLevels.inPlotGrid(var1, new ChunkPos(BlockPos.containing(this.at)))) {
         this.centre = SubLevels.toWorld(var1, this.at);
      }

      BlockInteraction var4 = this.blocks ? BlockInteraction.DESTROY_WITH_DECAY : BlockInteraction.KEEP;
      this.source = ModDamageTypes.source(var1, ModDamageTypes.STRIKE, this.direct, this.owner);
      Explosion var5 = new Explosion(
         var1,
         this.direct,
         this.source,
         (ExplosionDamageCalculator)null,
         this.centre.x,
         this.centre.y,
         this.centre.z,
         this.power,
         false,
         var4
      );
      this.explosion = var5;
      CHARGES.put(var5, this.charge);
      this.cancelled = ForgeEventFactory.onExplosionStart(var1, var5);
      this.started = true;
      this.time(ExplosionStage.START, var2);
      if (this.cancelled) {
         return false;
      } else {
         this.waveId = var1.random.nextLong();
         this.beganAt = var1.getGameTime();
         this.frontTime = var1::getGameTime;
         var2 = System.nanoTime();
         var1.gameEvent((Entity)null, GameEvent.EXPLODE, this.centre);
         this.time(ExplosionStage.GAME_EVENT, var2);
         this.phase = StagedExplosion.Phase.RAYS;
         return true;
      }
   }

   private boolean chargeRays(ServerLevel var1) {
      long var2 = System.nanoTime();
      Explosion var4 = this.explosion;
      int var5 = Math.min(rays(), this.nextRay + this.raysPerUnit);
      if (!this.breachLocated) {
         this.breachLocated = true;
         this.breach = SlabBreach.locate(var1, this.centre, this.charge, this.placement, this.axis, var4, this.damage);
         if (this.breach != null && this.placement == SlabBreach.Placement.SURFACE) {
            this.centre = this.breach.at();
         }
      }

      boolean[] var6 = new boolean[1];

      for (int var7 = this.nextRay; var7 < var5; var7++) {
         double var8 = RAY_X[var7];
         double var10 = RAY_Y[var7];
         double var12 = RAY_Z[var7];
         if (this.placement != SlabBreach.Placement.SURFACE || this.breach == null || !this.breach.inward(var8, var10, var12)) {
            this.wave(var1, var4, this.centre, var8, var10, var12, 0.0, 1.0, Long.MIN_VALUE);
         }

         if (this.breach != null && this.breach.inward(var8, var10, var12)) {
            var6[0] = false;
            double var14 = SlabBreach.march(var1, this.breach, var8, var10, var12, var4, this.damage, this.breachPath, var6);
            if (!(var14 < 0.0)) {
               for (int var16 = 0; var16 < this.breachPath.size(); var16++) {
                  if (this.chosen.add(BlockPos.of(this.breachPath.getLong(var16)))) {
                     this.breached++;
                  }
               }

               if (!var6[0]) {
                  this.wave(var1, var4, this.breach.at(), var8, var10, var12, var14, 1.0, this.breachPath.getLong(this.breachPath.size() - 1));
               }
            }
         }
      }

      this.nextRay = var5;
      this.time(ExplosionStage.RAYS, var2);
      if (this.nextRay >= rays()) {
         this.phase = StagedExplosion.Phase.GAS;
      }

      return true;
   }

   private void wave(ServerLevel var1, Explosion var2, Vec3 var3, double var4, double var6, double var8, double var10, double var12, long var14) {
      for (double var16 = var10; var16 <= this.breakReach; var16 += 0.3) {
         double var18 = var3.x + var4 * var16;
         double var20 = var3.y + var6 * var16;
         double var22 = var3.z + var8 * var16;
         BlockPos var24 = BlockPos.containing(var18, var20, var22);
         long var25 = var24.asLong();
         this.counts.steps++;
         if (var25 == var14) {
            this.counts.cached++;
         } else {
            var14 = var25;
            if (!var1.isInWorldBounds(var24) || !Terrain.ready(var1, var24)) {
               break;
            }

            BlockState var27 = var1.getBlockState(var24);
            if (var27.isAir()) {
               this.counts.airSteps++;
            } else {
               if (var27.getBlock() instanceof LiquidBlock || var27.getExplosionResistance(var1, var24, var2) >= 1200.0F) {
                  break;
               }

               BlockResponse var28 = BlockResponse.of(var27);
               if (var28.kind() == BlockResponse.Kind.NONE || var28.kind() == BlockResponse.Kind.GROUND) {
                  break;
               }

               double var29 = Math.max(
                  0.25,
                  var3 == this.centre
                     ? var16
                     : Math.sqrt(
                        (var18 - this.centre.x) * (var18 - this.centre.x)
                           + (var20 - this.centre.y) * (var20 - this.centre.y)
                           + (var22 - this.centre.z) * (var22 - this.centre.z)
                     )
               );
               double var31 = BlastModel.psi(BlastModel.surfaceOverpressureKpa(var29, this.charge)) * var12;
               double var33 = BlastModel.chemicalImpulse(var29, this.charge, true) * var12;
               int var35 = Mth.murmurHash3Mixer(Long.hashCode(var25));
               boolean var36 = this.damage.shouldBlockExplode(var2, var1, var24, var27, 1.0F) && var28.breaksAt(var31, var33, var35);
               boolean var37 = var27.getCollisionShape(var1, var24).isEmpty();
               Direction var38 = SlabBreach.exitFace(var24, new Vec3(var18, var20, var22), new Vec3(-var4, -var6, -var8));
               if (!var37 && (var38 == null || SurfaceBlocks.backed(var1, var24, var38))) {
                  break;
               }

               if (var36) {
                  this.chosen.add(var24);
               }

               if (!var37) {
                  if (!var36) {
                     break;
                  }

                  var12 *= var28.passes(var31, var33, var35);
                  if (var12 < 0.001) {
                     break;
                  }
               }
            }
         }
      }
   }

   private boolean gas(ServerLevel var1) {
      long var2 = System.nanoTime();
      this.room = StagedExplosion.Room.find(var1, this.centre, this.chosen);
      if (this.room != null) {
         double var4 = BlastDamage.quasiStaticKpa(this.charge, this.room.cells().size());
         double var6 = BlastDamage.ventSeconds(this.room.cells().size(), this.room.vents());
         double var8 = BlastModel.psi(var4);
         double var10 = Double.isInfinite(var6) ? Double.MAX_VALUE : var4 * 1000.0 * var6;
         this.room = new StagedExplosion.Room(this.room.cells(), this.room.walls(), this.room.vents(), var4);
         Explosion var12 = this.explosion;

         for (BlockPos var14 : this.room.walls()) {
            BlockState var15 = var1.getBlockState(var14);
            BlockResponse var16 = BlockResponse.of(var15);
            if (var16.kind() != BlockResponse.Kind.NONE && var16.kind() != BlockResponse.Kind.GROUND) {
               boolean var17 = false;

               for (Direction var21 : Direction.values()) {
                  if (this.room.cells().contains(var14.relative(var21).asLong()) && !SurfaceBlocks.backed(var1, var14, var21)) {
                     var17 = true;
                     break;
                  }
               }

               if (var17
                  && !(var15.getExplosionResistance(var1, var14, var12) >= 1200.0F)
                  && this.damage.shouldBlockExplode(var12, var1, var14, var15, 1.0F)
                  && var16.breaksAt(var8, var10, Mth.murmurHash3Mixer(Long.hashCode(var14.asLong())))) {
                  this.chosen.add(var14);
               }
            }
         }
      }

      this.time(ExplosionStage.RAYS, var2);
      this.phase = StagedExplosion.Phase.DETONATE;
      return true;
   }

   private BlastBody.Wave wave() {
      if (this.wave == null) {
         this.wave = new BlastBody.Wave() {
            @Override
            public Vec3 centre() {
               return StagedExplosion.this.centre;
            }

            @Override
            public double overpressureKpa(Vec3 var1) {
               double var2 = BlastModel.surfaceOverpressureKpa(var1.distanceTo(StagedExplosion.this.centre), StagedExplosion.this.charge);
               return StagedExplosion.this.room != null && StagedExplosion.this.room.contains(BlockPos.containing(var1))
                  ? Math.max(var2, StagedExplosion.this.room.kpa())
                  : var2;
            }

            @Override
            public double dynamicPressureKpa(Vec3 var1) {
               return BlastModel.dynamicPressureKpa(BlastModel.surfaceOverpressureKpa(var1.distanceTo(StagedExplosion.this.centre), StagedExplosion.this.charge));
            }

            @Override
            public double windSpeed(Vec3 var1) {
               return BlastModel.windSpeed(BlastModel.surfaceOverpressureKpa(var1.distanceTo(StagedExplosion.this.centre), StagedExplosion.this.charge));
            }

            @Override
            public double phaseSeconds(Vec3 var1) {
               return BlastModel.chemicalPhaseSeconds(var1.distanceTo(StagedExplosion.this.centre), StagedExplosion.this.charge, true);
            }

            @Override
            public double hitKpa() {
               return BlastModel.kpa(0.8F);
            }

            @Override
            public boolean wind(ServerLevel var1, LivingEntity var2) {
               return Explosion.getSeenPercent(StagedExplosion.this.airOrigin(), var2) > 0.0F;
            }

            @Override
            public boolean reaches(ServerLevel var1, LivingEntity var2) {
               return StagedExplosion.this.room != null
                  && (StagedExplosion.this.room.contains(var2.blockPosition()) || StagedExplosion.this.room.contains(BlockPos.containing(var2.getEyePosition())));
            }

            @Override
            public long id() {
               return StagedExplosion.this.waveId;
            }

            @Override
            public ResourceKey<DamageType> damage() {
               return ModDamageTypes.STRIKE;
            }
         };
      }

      return this.wave;
   }

   private Vec3 airOrigin() {
      return this.breach != null && this.breach.open() != null ? this.centre.add(this.breach.open().scale(1.0E-5)) : this.centre;
   }

   private boolean scanCrafts(ServerLevel var1) {
      if (this.craftScan == null) {
         this.frontCraftPower = craftPower(var1, this.centre, this.charge);
         this.craftScan = this.frontCraftPower > 0.0F ? SubLevels.near(var1, this.centre, breakReach(this.charge)) : List.of();
      }

      for (int var2 = 0; this.scanCraft < this.craftScan.size(); this.nearestCraft = Double.POSITIVE_INFINITY) {
         SubLevelAccess var3 = this.craftScan.get(this.scanCraft);
         if (this.craftCells == null) {
            this.craftCells = SubLevels.plotCells(var3).iterator();
         }

         while (this.craftCells.hasNext()) {
            BlockPos var4 = this.craftCells.next();
            if (Terrain.ready(var1, var4)
               && Objects.equals(var3.getUniqueId(), SubLevels.containingId(var1, new ChunkPos(var4)))
               && !var1.getBlockState(var4).getCollisionShape(var1, var4).isEmpty()) {
               this.nearestCraft = Math.min(this.nearestCraft, SubLevels.blockRangeSqr(var3, var4, this.centre));
            }

            if (++var2 >= 256) {
               return false;
            }
         }

         if (Double.isFinite(this.nearestCraft)) {
            this.craftFront.add(new StagedExplosion.CraftFront(var3.getUniqueId(), this.nearestCraft, this.frontCraftPower));
         }

         this.scanCraft++;
         this.craftCells = null;
      }

      this.craftFront.sort(Comparator.comparingDouble(StagedExplosion.CraftFront::rangeSqr));
      return true;
   }

   void holdFrontArea(ServerLevel var1, float var2) {
      if (this.frontArea != null) {
         this.frontArea.release(var1);
      }

      this.frontArea = BlastArea.hold(var1, this.centre, craftReach(var2));
   }

   private boolean front(ServerLevel var1) {
      long var2 = System.nanoTime();
      LongSupplier var4 = this.clock != null ? this.clock : WorkScheduler.impactClock(var1.getServer()).sampler();
      long var5 = var4.getAsLong();
      int var7 = 0;
      this.blown = 0;

      while (this.next < this.toBlow.size() || this.nextEntity < this.entities.size() || this.nextCraft < this.craftFront.size()) {
         double var8 = this.nextEntity < this.bodyRanges.size() ? this.bodyRanges.get(this.nextEntity) : Double.POSITIVE_INFINITY;
         double var10 = this.next < this.toBlow.size() ? new AABB(this.toBlow.get(this.next)).distanceToSqr(this.centre) : Double.POSITIVE_INFINITY;
         double var12 = this.nextCraft < this.craftFront.size() ? this.craftFront.get(this.nextCraft).rangeSqr() : Double.POSITIVE_INFINITY;
         this.frontDueTick = this.beganAt
            + (long)Math.ceil(20.0 * BlastModel.chemicalArrivalSeconds(Math.sqrt(Math.min(var12, Math.min(var8, var10))), this.charge, true));
         if (var1.getGameTime() < this.frontDueTick) {
            break;
         }

         if (var12 <= Math.min(var10, var8)) {
            StagedExplosion.CraftFront var14 = this.craftFront.get(this.nextCraft);
            this.crafts(var1, var14);
            this.nextCraft++;
         } else if (var10 <= var8 && this.next < this.toBlow.size()) {
            int var21 = this.next++;
            BlockPos var15 = this.toBlow.get(var21);
            if (Terrain.ready(var1, var15)) {
               BlockState var16 = var1.getBlockState(var15);
               if (var16.is(this.blocksAtRays.get(var21)) && this.explosion.interactsWithBlocks()) {
                  PoiRecords.recordWithNeighbours(var1, var15, var16);
                  long var17 = System.nanoTime();
                  var16.getBlock().wasExploded(var1, var15, this.explosion);
                  if (!FLPVHousing.blastKeeps(var1, var15)) {
                     var1.removeBlock(var15, false);
                  }

                  long var19 = System.nanoTime() - var17;
                  if (var19 > 10000000L) {
                     this.area.slowBlock(var1, var16, var15, var19);
                  }

                  this.blown++;
               }
            }
         } else {
            this.hitBody(var1, this.entities.get(this.nextEntity++));
            if (++var7 >= 8) {
               break;
            }
         }

         if (var4.getAsLong() - var5 >= this.portionNanos) {
            break;
         }
      }

      if (this.blown > 0) {
         this.portions++;
         this.largestPortion = Math.max(this.largestPortion, this.blown);
      }

      this.time(ExplosionStage.DAMAGE, var2);
      if (this.next >= this.toBlow.size() && this.nextEntity >= this.entities.size() && this.nextCraft >= this.craftFront.size()) {
         this.entities = List.of();
         this.bodyBefore.clear();
         return false;
      } else {
         return true;
      }
   }

   private void hitBody(ServerLevel var1, Entity var2) {
      if (this.charge > 0.0 && VehicleCombat.isVehicle(var2)) {
         VehicleCombat.wave(var1, var2, this.wave(), this.source);
      } else {
         Explosion var3 = this.explosion;
         if (var2.isAlive() && var2.level() == var1 && var2 != this.direct && !var2.ignoreExplosion() && Terrain.readyAlong(var1, this.centre, var2.position())) {
            if (var2 instanceof LivingEntity var4) {
               BlastBody.Before var5 = this.bodyBefore.remove(var2);
               if (var5 != null) {
                  var5 = var5.drifted(var2.position());
               }

               if (!var4.isSpectator() && !var4.isPassenger()) {
                  BlastBody.hit(var1, this.wave(), var4, this.direct, this.owner, var5);
               }
            } else {
               if (this.lightReach < 0.0) {
                  this.lightReach = reachFor(4.0, this.charge);
               }

               if (var2.distanceToSqr(this.centre) <= this.lightReach * this.lightReach && Explosion.getSeenPercent(this.airOrigin(), var2) > 0.0F) {
                  var2.hurt(this.source, 1000.0F);
               }
            }
         }
      }
   }

   private boolean remember(ServerLevel var1) {
      int var2 = 0;

      while (this.nextEntity < this.entities.size() && var2 < 8) {
         Entity var3 = this.entities.get(this.nextEntity++);
         if (var3 instanceof LivingEntity var4) {
            var2++;
            if (var3.level() == var1 && Terrain.readyAlong(var1, this.centre, var3.position())) {
               this.bodyBefore.put(var3, BlastBody.before(var1, this.wave(), var4));
            }
         }
      }

      if (this.nextEntity == this.entities.size() && this.scanCrafts(var1)) {
         this.nextEntity = 0;
         if (!this.craftFront.isEmpty()) {
            this.holdFrontArea(var1, this.frontCraftPower);
         }

         this.phase = StagedExplosion.Phase.FRONT;
         if (this.frontArea != null && !this.frontArea.ready(var1)) {
            this.frontDueTick = var1.getGameTime() + 1L;
         }
      }

      return true;
   }

   private void crafts(ServerLevel var1, StagedExplosion.CraftFront var2) {
      float var3 = var2.power();
      if (!(var3 <= 0.0F)) {
         Vec3 var4 = this.centre;
         double var5 = this.charge;
         boolean var7 = this.blocks;
         Entity var8 = this.direct;
         Entity var9 = this.owner;
         Warheads.whenReady(
            var1,
            var4,
            craftReach(var3),
            var8x -> {
               double var9x = craftCharge;
               craftCharge = var5;

               try {
                  var8x.explode(
                     var8,
                     ModDamageTypes.source(var8x, ModDamageTypes.STRIKE, var8, var9),
                     new StagedExplosion.CraftCharge(var8x, var4, var5, var2.id()),
                     var4.x,
                     var4.y,
                     var4.z,
                     var3,
                     false,
                     var7 ? ExplosionInteraction.BLOCK : ExplosionInteraction.NONE
                  );
               } finally {
                  craftCharge = var9x;
               }
            }
         );
      }
   }

   static float craftPower(Level var0, Vec3 var1, double var2) {
      double var4 = breakReach(var2);
      double var6 = 0.0;
      if (!SubLevels.mayHaveCraftNear(var0, var1, var4)) {
         return 0.0F;
      } else {
         for (SubLevelAccess var9 : SubLevels.near(var0, var1, var4)) {
            AABB var10 = var9.boundingBox().toMojang();
            double var11 = Math.max(Math.abs(var10.minX - var1.x), Math.abs(var10.maxX - var1.x));
            double var13 = Math.max(Math.abs(var10.minY - var1.y), Math.abs(var10.maxY - var1.y));
            double var15 = Math.max(Math.abs(var10.minZ - var1.z), Math.abs(var10.maxZ - var1.z));
            var6 = Math.max(var6, Math.sqrt(var11 * var11 + var13 * var13 + var15 * var15));
         }

         return var6 <= 0.0 ? 0.0F : (float)Math.min(60.0, Math.max(1.0, Math.min(var4, var6) / 0.9309999999999999));
      }
   }

   static double craftReach(float var0) {
      return var0 * 1.73 + 1.0;
   }

   static double chargeOf(Explosion var0) {
      Double var1 = CHARGES.get(var0);
      return var1 != null ? var1 : craftCharge;
   }

   boolean happened() {
      return this.started && !this.cancelled;
   }

   private boolean detonate(ServerLevel var1) {
      Explosion var2 = this.explosion;
      var2.getToBlow().addAll(this.chosen);
      this.chosen.clear();
      this.strength = new float[0];
      long var3 = System.nanoTime();
      float var5 = this.charge > 0.0 ? (float)this.hitReach : this.power * 2.0F;
      Vec3 var6 = this.centre;
      int var7 = Mth.floor(var6.x - var5 - 1.0);
      int var8 = Mth.floor(var6.x + var5 + 1.0);
      int var9 = Mth.floor(var6.y - var5 - 1.0);
      int var10 = Mth.floor(var6.y + var5 + 1.0);
      int var11 = Mth.floor(var6.z - var5 - 1.0);
      int var12 = Mth.floor(var6.z + var5 + 1.0);
      this.entities = new ArrayList<>(var1.getEntities((Entity)null, new AABB(var7, var9, var11, var8, var10, var12)));
      this.time(ExplosionStage.ENTITIES, var3);
      var3 = System.nanoTime();
      ArrayList var13 = new ArrayList();
      if (this.charge > 0.0) {
         this.entities.removeIf(var1x -> {
            if (!VehicleCombat.isVehicle(var1x)) {
               return false;
            } else {
               var13.add(var1x);
               return true;
            }
         });
      }

      ForgeEventFactory.onExplosionDetonate(var1, var2, this.entities, var5);
      this.entities.addAll(var13);
      this.time(ExplosionStage.DETONATE, var3);
      this.phase = StagedExplosion.Phase.SPLIT;
      return true;
   }

   private void partition(ServerLevel var1) {
      long var2 = System.nanoTime();
      Explosion var4 = this.explosion;
      ArrayList var5 = new ArrayList();
      ArrayList var6 = new ArrayList();
      ArrayList var7 = new ArrayList();
      if (var4.interactsWithBlocks() || this.fire) {
         Long2BooleanOpenHashMap var8 = new Long2BooleanOpenHashMap();

         for (BlockPos var10 : var4.getToBlow()) {
            long var11 = ChunkPos.asLong(SectionPos.blockToSectionCoord(var10.getX()), SectionPos.blockToSectionCoord(var10.getZ()));
            boolean var13 = var8.computeIfAbsent(var11, var1x -> SubLevels.inPlotGrid(var1, new ChunkPos(var1x)));
            if (!var13) {
               var7.add(var10);
            } else {
               BlockState var14 = var1.getBlockState(var10);
               if (this.fire || !var14.isAir()) {
                  var5.add(var10);
                  var6.add(var14.getBlock());
                  if (!this.craftOwners.containsKey(var11)) {
                     this.craftOwners.put(var11, SubLevels.containingId(var1, new ChunkPos(var11)));
                  }
               }
            }
         }
      }

      var4.clearToBlow();
      this.picked = var7;
      this.crafts = var5;
      this.craftBlocks = var6;
      this.partitioned = true;
      this.time(ExplosionStage.SPLIT, var2);
   }

   private void blowCrafts(ServerLevel var1) {
      if (!this.crafts.isEmpty()) {
         long var2 = System.nanoTime();
         ArrayList var4 = new ArrayList(this.crafts.size());
         Long2BooleanOpenHashMap var5 = new Long2BooleanOpenHashMap();

         for (int var6 = 0; var6 < this.crafts.size(); var6++) {
            BlockPos var7 = this.crafts.get(var6);
            long var8 = ChunkPos.asLong(SectionPos.blockToSectionCoord(var7.getX()), SectionPos.blockToSectionCoord(var7.getZ()));
            boolean var10 = var5.computeIfAbsent(var8, var2x -> Objects.equals(this.craftOwners.get(var2x), SubLevels.containingId(var1, new ChunkPos(var2x))));
            if (var10 && var1.getBlockState(var7).is(this.craftBlocks.get(var6))) {
               var4.add(var7);
            }
         }

         this.crafts = List.of();
         this.craftBlocks = List.of();
         this.craftOwners.clear();
         this.blow(var1, var4);
         this.time(ExplosionStage.CRAFTS, var2);
      }
   }

   private boolean split(ServerLevel var1) {
      if (!this.partitioned) {
         this.partition(var1);
      }

      long var2 = System.nanoTime();
      ArrayList<StagedExplosion.Target> var4 = new ArrayList<>(this.picked.size());

      for (BlockPos var6 : this.picked) {
         BlockState var7 = var1.getBlockState(var6);
         if (this.fire || !var7.isAir()) {
            var4.add(new StagedExplosion.Target(this.charge > 0.0 ? new AABB(var6).distanceToSqr(this.centre) : var6.distToCenterSqr(this.at), var6, var7.getBlock()));
         }
      }

      this.picked = List.of();
      this.time(ExplosionStage.SPLIT, var2);
      var2 = System.nanoTime();
      var4.sort(Comparator.comparingDouble(StagedExplosion.Target::distSqr));
      ArrayList<BlockPos> var10 = new ArrayList<>(var4.size());
      ArrayList<Block> var11 = new ArrayList<>(var4.size());

      for (StagedExplosion.Target var8 : var4) {
         var10.add(var8.pos());
         var11.add(var8.block());
      }

      this.toBlow = var10;
      this.blocksAtRays = var11;
      this.time(ExplosionStage.SNAPSHOT, var2);
      this.phase = this.vanillaDamage ? StagedExplosion.Phase.BLOCKS : StagedExplosion.Phase.DAMAGE;
      if (this.charge > 0.0) {
         this.entities.sort(Comparator.comparingDouble(var1x -> var1x.getBoundingBox().distanceToSqr(this.centre)));
         this.bodyRanges = this.entities.stream().map(var1x -> var1x.getBoundingBox().distanceToSqr(this.centre)).toList();
         this.phase = StagedExplosion.Phase.REMEMBER;
         return true;
      } else {
         return this.phase == StagedExplosion.Phase.DAMAGE || !this.toBlow.isEmpty();
      }
   }

   private boolean damage(ServerLevel var1) {
      long var2 = System.nanoTime();
      Explosion var4 = this.explosion;
      float var5 = this.power * 2.0F;
      int var6 = Math.min(this.entities.size(), this.nextEntity + 8);

      for (int var7 = this.nextEntity; var7 < var6; var7++) {
         Entity var8 = this.entities.get(var7);
         if (var8.isAlive() && var8.level() == var1 && !var8.ignoreExplosion()) {
            double var9 = Math.sqrt(var8.distanceToSqr(this.at)) / var5;
            if (!(var9 > 1.0)) {
               double var11 = var8.getX() - this.at.x;
               double var13 = (var8 instanceof PrimedTnt ? var8.getY() : var8.getEyeY()) - this.at.y;
               double var15 = var8.getZ() - this.at.z;
               double var17 = Math.sqrt(var11 * var11 + var13 * var13 + var15 * var15);
               if (var17 != 0.0) {
                  var11 /= var17;
                  var13 /= var17;
                  var15 /= var17;
                  double var19 = (1.0 - var9) * Explosion.getSeenPercent(this.at, var8);
                  var8.hurt(this.source, (float)((var19 * var19 + var19) * 3.5 * var5 + 1.0));
                  double var21;
                  if (var8 instanceof LivingEntity var23) {
                     var21 = var19;
                  } else {
                     var21 = var19;
                  }

                  Vec3 var25 = new Vec3(var11 * var21, var13 * var21, var15 * var21);
                  var8.setDeltaMovement(var8.getDeltaMovement().add(var25));
                  if (var8 instanceof Player var26 && !var26.isSpectator() && (!var26.isCreative() || !var26.getAbilities().flying)) {
                     var4.getHitPlayers().put(var26, var25);
                     if (var26 instanceof ServerPlayer var27 && var27.distanceToSqr(this.at.x, this.at.y, this.at.z) < 4096.0) {
                        this.tell(var27, var25);
                     }
                  }
               }
            }
         }
      }

      this.nextEntity = var6;
      this.time(ExplosionStage.DAMAGE, var2);
      if (this.nextEntity < this.entities.size()) {
         return true;
      } else {
         for (ServerPlayer var29 : var1.players()) {
            if (!this.told.contains(var29) && var29.distanceToSqr(this.at.x, this.at.y, this.at.z) < 4096.0) {
               this.tell(var29, (Vec3)null);
            }
         }

         this.entities = List.of();
         this.blowCrafts(var1);
         this.phase = StagedExplosion.Phase.BLOCKS;
         return !this.toBlow.isEmpty();
      }
   }

   static void onDetonate(Detonate var0) {
      if (craftCharge > 0.0 && CHARGES.get(var0.getExplosion()) == null) {
         var0.getAffectedEntities().clear();
      } else if (driving != null && var0.getExplosion() == driving && handed == null) {
         List var1 = var0.getAffectedEntities();
         handed = new ArrayList<>(var1);
         var1.clear();
      }
   }

   private void tell(ServerPlayer var1, @Nullable Vec3 var2) {
      Explosion var3 = this.explosion;
      this.told.add(var1);
      var1.connection.send(new ClientboundExplodePacket(this.at.x, this.at.y, this.at.z, this.power, List.of(), var2));
   }

   private boolean portion(ServerLevel var1) {
      Explosion var2 = this.explosion;
      ArrayList var3 = new ArrayList();
      LongSupplier var4 = this.clock != null ? this.clock : WorkScheduler.impactClock(var1.getServer()).sampler();
      long var5 = var4.getAsLong();
      long var7 = var5;

      while (!this.batch.isEmpty() || this.next < this.toBlow.size()) {
         if (this.batch.isEmpty()) {
            int var9 = Math.min(this.toBlow.size(), this.next + 16);

            for (int var10 = this.next; var10 < var9; var10++) {
               this.batch.add(var10);
            }

            this.next = var9;

            for (int var15 = this.batch.size() - 1; var15 > 0; var15--) {
               int var11 = var1.random.nextInt(var15 + 1);
               int var12 = this.batch.getInt(var15);
               this.batch.set(var15, this.batch.getInt(var11));
               this.batch.set(var11, var12);
            }
         }

         int var14 = this.batch.removeInt(this.batch.size() - 1);
         BlockPos var16 = this.toBlow.get(var14);
         if (Terrain.ready(var1, var16)) {
            BlockState var17 = var1.getBlockState(var16);
            if (var17.is(this.blocksAtRays.get(var14))) {
               if (var2.interactsWithBlocks()) {
                  PoiRecords.recordWithNeighbours(var1, var16, var17);
                  var17.getBlock().wasExploded(var1, var16, var2);
                  if (!FLPVHousing.blastKeeps(var1, var16)) {
                     var1.removeBlock(var16, false);
                  }
               }

               var3.add(var16);
               long var18 = var4.getAsLong();
               if (var18 - var7 > 10000000L) {
                  this.area.slowBlock(var1, var17, var16, var18 - var7);
               }

               var7 = var18;
               if (var18 - var5 >= this.portionNanos) {
                  break;
               }
            }
         }
      }

      this.blown = var3.size();
      this.portions++;
      this.largestPortion = Math.max(this.largestPortion, this.blown);
      if (this.fire) {
         this.burn(var1, var3);
      }

      return !this.batch.isEmpty() || this.next < this.toBlow.size();
   }

   private void blow(ServerLevel var1, List<BlockPos> var2) {
      Explosion var3 = this.explosion;
      if (!var2.isEmpty() && var3 != null) {
         if (var3.interactsWithBlocks()) {
            for (int var4 = var2.size() - 1; var4 > 0; var4--) {
               int var5 = var1.random.nextInt(var4 + 1);
               BlockPos var6 = (BlockPos)var2.get(var4);
               var2.set(var4, (BlockPos)var2.get(var5));
               var2.set(var5, var6);
            }

            for (BlockPos var8 : var2) {
               BlockState var9 = var1.getBlockState(var8);
               PoiRecords.recordWithNeighbours(var1, var8, var9);
               var9.getBlock().wasExploded(var1, var8, var3);
               if (!FLPVHousing.blastKeeps(var1, var8)) {
                  var1.removeBlock(var8, false);
               }
            }
         }

         if (this.fire) {
            this.burn(var1, var2);
         }
      }
   }

   private void burn(ServerLevel var1, List<BlockPos> var2) {
      for (BlockPos var4 : var2) {
         if (var1.random.nextInt(3) == 0
            && !FLPVHousing.blastKeeps(var1, var4)
            && var1.getBlockState(var4).isAir()
            && var1.getBlockState(var4.below()).isSolidRender(var1, var4.below())) {
            var1.setBlockAndUpdate(var4, BaseFireBlock.getState(var1, var4));
         }
      }
   }

   private void addOrAppend(ItemStack var1, BlockPos var2) {
      for (int var3 = 0; var3 < this.drops.size(); var3++) {
         Pair var4 = this.drops.get(var3);
         ItemStack var5 = (ItemStack)var4.getFirst();
         if (ItemEntity.areMergable(var5, var1)) {
            this.drops.set(var3, Pair.of(ItemEntity.merge(var5, var1, 16), (BlockPos)var4.getSecond()));
            if (var1.isEmpty()) {
               return;
            }
         }
      }

      this.drops.add(Pair.of(var1, var2));
   }

   private void popDrops(ServerLevel var1) {
      for (Pair var3 : this.drops) {
         if (Terrain.ready(var1, (BlockPos)var3.getSecond())) {
            BlockPos var4 = (BlockPos)var3.getSecond();
            ItemStack var5 = (ItemStack)var3.getFirst();
         }
      }

      this.drops.clear();
   }

   @Override
   public void end(ServerLevel var1) {
      this.popDrops(var1);
      this.done = true;
      this.area.recordCounts(this.counts);
      if (this.frontArea != null) {
         this.frontArea.release(var1);
      }

      this.area.release(var1);
   }

   int slowBlocks() {
      return this.area.slowBlocks();
   }

   @Override
   public String describe() {
      return this.charge > 0.0
         ? String.format(
            Locale.ROOT,
            "Blast of %.1f kg TNT at %d %d %d",
            this.charge,
            Mth.floor(this.at.x),
            Mth.floor(this.at.y),
            Mth.floor(this.at.z)
         )
         : String.format(
            Locale.ROOT,
            "Explosion of power %.0f at %d %d %d",
            this.power,
            Mth.floor(this.at.x),
            Mth.floor(this.at.y),
            Mth.floor(this.at.z)
         );
   }

   static {
      ArrayList var0 = new ArrayList(1352);

      for (int var1 = 0; var1 < 16; var1++) {
         for (int var2 = 0; var2 < 16; var2++) {
            for (int var3 = 0; var3 < 16; var3++) {
               if (var1 == 0 || var1 == 15 || var2 == 0 || var2 == 15 || var3 == 0 || var3 == 15) {
                  double var4 = var1 / 15.0F * 2.0F - 1.0F;
                  double var6 = var2 / 15.0F * 2.0F - 1.0F;
                  double var8 = var3 / 15.0F * 2.0F - 1.0F;
                  double var10 = Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
                  var0.add(new double[]{var4 / var10, var6 / var10, var8 / var10});
               }
            }
         }
      }

      RAY_X = new double[var0.size()];
      RAY_Y = new double[var0.size()];
      RAY_Z = new double[var0.size()];

      for (int var12 = 0; var12 < var0.size(); var12++) {
         RAY_X[var12] = ((double[])var0.get(var12))[0];
         RAY_Y[var12] = ((double[])var0.get(var12))[1];
         RAY_Z[var12] = ((double[])var0.get(var12))[2];
      }

      CHARGES = Collections.synchronizedMap(new WeakHashMap<>());
   }

   private static final class CraftCharge extends ExplosionDamageCalculator {
      private final Level level;
      private final Vec3 centre;
      private final double tnt;
      private final UUID craftId;

      CraftCharge(Level var1, Vec3 var2, double var3, UUID var5) {
         this.level = var1;
         this.centre = var2;
         this.tnt = var3;
         this.craftId = var5;
      }

      public Optional<Float> getBlockExplosionResistance(Explosion var1, BlockGetter var2, BlockPos var3, BlockState var4, FluidState var5) {
         return this.shouldBlockExplode(var1, var2, var3, var4, 1.0F) ? Optional.of(0.0F) : super.getBlockExplosionResistance(var1, var2, var3, var4, var5);
      }

      public boolean shouldBlockExplode(Explosion var1, BlockGetter var2, BlockPos var3, BlockState var4, float var5) {
         if (!var4.isAir() && this.craftId.equals(SubLevels.containingId(this.level, new ChunkPos(var3)))) {
            double var6 = Math.max(0.25, SubLevels.toWorld(this.level, var3.getCenter()).distanceTo(this.centre));
            return BlockResponse.of(var4)
               .breaksAt(
                  BlastModel.psi(BlastModel.surfaceOverpressureKpa(var6, this.tnt)),
                  BlastModel.chemicalImpulse(var6, this.tnt, true),
                  Mth.murmurHash3Mixer(Long.hashCode(var3.asLong()))
               );
         } else {
            return false;
         }
      }
   }

   private record CraftFront(UUID id, double rangeSqr, float power) {
   }

   private static enum Phase {
      START,
      RAYS,
      GAS,
      DETONATE,
      SPLIT,
      REMEMBER,
      DAMAGE,
      FRONT,
      BLOCKS;
   }

   static final class RayCounts {
      long steps;
      long airSteps;
      long cached;
      int craftQueries;
      int vanilla;

      void add(StagedExplosion.RayCounts var1) {
         this.steps = this.steps + var1.steps;
         this.airSteps = this.airSteps + var1.airSteps;
         this.cached = this.cached + var1.cached;
         this.craftQueries = this.craftQueries + var1.craftQueries;
         this.vanilla = this.vanilla + var1.vanilla;
      }
   }

   record Room(LongOpenHashSet cells, List<BlockPos> walls, int vents, double kpa) {
      @Nullable
      static StagedExplosion.Room find(ServerLevel var0, Vec3 var1, Set<BlockPos> var2) {
         LongOpenHashSet var3 = new LongOpenHashSet();
         LongOpenHashSet var4 = new LongOpenHashSet();
         LongArrayFIFOQueue var5 = new LongArrayFIFOQueue();
         ArrayList var6 = new ArrayList();
         int var7 = 0;
         BlockPos var8 = BlockPos.containing(var1);
         var3.add(var8.asLong());
         var5.enqueue(var8.asLong());
         MutableBlockPos var9 = new MutableBlockPos();
         boolean var10 = true;

         while (!var5.isEmpty()) {
            var9.set(var5.dequeueLong());
            if (!var0.isInWorldBounds(var9) || !Terrain.ready(var0, var9)) {
               return null;
            }

            BlockState var11 = var0.getBlockState(var9);
            if (!var10 && !passes(var0, var9, var11)) {
               BlockPos var18 = var9.immutable();
               var6.add(var18);
               if (var2.contains(var18) || vent(var11)) {
                  var7++;
               }
            } else {
               var10 = false;
               var4.add(var9.asLong());
               if (var4.size() > 4000) {
                  return null;
               }

               for (Direction var15 : Direction.values()) {
                  long var16 = BlockPos.offset(var9.asLong(), var15);
                  if (var3.add(var16)) {
                     var5.enqueue(var16);
                  }
               }
            }
         }

         return new StagedExplosion.Room(var4, var6, var7, 0.0);
      }

      private static boolean passes(ServerLevel var0, BlockPos var1, BlockState var2) {
         return var2.isAir() || var2.getCollisionShape(var0, var1).isEmpty();
      }

      private static boolean vent(BlockState var0) {
         return var0.is(ModTags.SHATTERS)
            || BlockResponse.of(var0).thresholdPsi() <= 0.8F
            || var0.is(BlockTags.WOODEN_DOORS)
            || var0.is(BlockTags.WOODEN_TRAPDOORS);
      }

      boolean contains(BlockPos var1) {
         return this.cells.contains(var1.asLong());
      }
   }

   private record Target(double distSqr, BlockPos pos, Block block) {
   }
}
