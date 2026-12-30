package com.flpv.inbound.entity;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.guidance.BombDrop;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.guidance.Mission;
import com.flpv.inbound.nuclear.NuclearWarhead;
import com.flpv.inbound.nuclear.world.ColumnScar;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.registry.ModDataMaps;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Nbt;
import com.flpv.inbound.util.Terrain;
import com.flpv.inbound.warhead.MaterialPath;
import com.flpv.inbound.warhead.Penetration;
import com.flpv.inbound.warhead.Warheads;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class BunkerBusterEntity extends StrikeProjectile {
   private static final EntityDataAccessor<Vector3f> DATA_ENTRY = SynchedEntityData.defineId(BunkerBusterEntity.class, EntityDataSerializers.VECTOR3);
   public static final double SENSOR_SOLID = 4.0;
   static final double SENSOR_SOFT = 20.0;
   static final double MAX_PATH = 400.0;
   static final double GRAZE = 1.0E-6;
   @Nullable
   private BlockPos goal;
   private BunkerBusterEntity.Path path = BunkerBusterEntity.Path.EMPTY;
   private Vec3 origin = Vec3.ZERO;
   private double drillSeconds;
   private int carved;
   private double armed;
   private Vec3 windDrift = Vec3.ZERO;

   public BunkerBusterEntity(EntityType<? extends BunkerBusterEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.BUNKER;
   }

   @Override
   public boolean recallable() {
      return false;
   }

   @Override
   public WeaponSpec.Airframe airframe() {
      return WeaponSpec.BUNKER.payload();
   }

   @Override
   public boolean climbs() {
      return false;
   }

   @Override
   public boolean acceptsRetarget() {
      return false;
   }

   public Vec3 entry() {
      Vector3f var1 = (Vector3f)this.entityData.get(DATA_ENTRY);
      return new Vec3(var1.x, var1.y, var1.z);
   }

   public boolean isDrilling() {
      return this.flightPhase() == FlightPhase.DRILL;
   }

   public void drop(Vec3 var1, Vec3 var2, Vec3 var3, @Nullable BlockPos var4, @Nullable UUID var5) {
      super.launch(var1, new Target.Point(var3), var3, var5);
      float[] var6 = FlightController.anglesTo(Vec3.ZERO, var2);
      this.flight.set(var6[0], var6[1]);
      this.moveTo(var1.x, var1.y, var1.z, var6[0], var6[1]);
      this.goal = var4;
      this.speed = var2.length();
      this.setMission(Mission.of(Math.max(this.airframe().range(), var1.distanceTo(var3) * 1.5)));
      this.setPhase(FlightPhase.TERMINAL);
   }

   @Override
   public void serverTick(ServerLevel var1) {
      if (this.flightPhase() == FlightPhase.DRILL) {
         this.drillTick(var1);
      } else {
         Vec3 var2 = this.tracker.point();
         this.speed = BombDrop.steer(this.flight, this.position(), this.speed, this.goal != null ? Vec3.atCenterOf(this.goal) : var2);
         Air var3 = this.air();
         double var4 = this.getY();
         this.windDrift = BombDrop.drift(this.windDrift, new Vec3(var3.windX(var4) / 20.0, 0.0, var3.windZ(var4) / 20.0), this.speed);
         this.advance(var1, var2, this.airframe().reachPad());
      }
   }

   @Override
   public Vec3 drift() {
      return this.flightPhase() == FlightPhase.DRILL ? Vec3.ZERO : this.windDrift;
   }

   @Override
   public void holdTargetArea(ServerLevel var1) {
      if (this.flightPhase() != FlightPhase.DRILL) {
         super.holdTargetArea(var1);
      }
   }

   @Override
   public void impact(ServerLevel var1, Vec3 var2, @Nullable Entity var3) {
      if (this.flightPhase() != FlightPhase.DRILL) {
         if (this.nuclear != null) {
            this.discard();
            NuclearWarhead.detonate(var1, var2, this.nuclear.yieldKt(), false, this.ownerId());
         } else {
            Vec3 var4 = this.flight.forward().scale(this.speed).add(this.windDrift);
            double var5 = var4.length() * 20.0;
            float[] var7 = FlightController.anglesTo(Vec3.ZERO, var4);
            this.flight.set(var7[0], var7[1]);
            this.speed = var4.length();
            this.setPhase(FlightPhase.DRILL);
            this.entityData.set(DATA_ENTRY, new Vector3f((float)var2.x, (float)var2.y + 1.0F, (float)var2.z));
            this.moveAlong(var1, var2, this.flight.forward());
            this.path = plan(var1, var2, this.flight.forward(), var5, 0.0);
            Inbound.LOG
               .info(
                  "Bunker buster entered the ground at {} {} {}: {} m/s, {}° below the horizon, path {} m ({})",
                  new Object[]{
                     Mth.floor(var2.x),
                     Mth.floor(var2.y),
                     Mth.floor(var2.z),
                     Math.round(var5),
                     Math.round(this.flight.pitch()),
                     String.format(Locale.ROOT, "%.1f", this.path.length()),
                     this.path.end().name().toLowerCase(Locale.ROOT)
                  }
               );
            this.origin = var2;
            this.drillSeconds = 0.0;
            this.carved = 0;
            Warheads.bunkerEntry(var1, var2, var5, this, this.ownerId());
         }
      }
   }

   public static Penetration.Body body() {
      return Penetration.body(WeaponSpec.BUNKER.payload().article());
   }

   public static double voidDepth() {
      return WeaponSpec.BUNKER.payload().article().length();
   }

   public static BunkerBusterEntity.Path plan(ServerLevel var0, Vec3 var1, Vec3 var2, double var3, double var5) {
      Penetration.Run var7 = new Penetration.Run(body(), var3);
      ArrayList var8 = new ArrayList();
      double var9 = 0.0;
      double var11 = 0.0;
      double var13 = var5;
      double var15 = 0.0;
      double var17 = voidDepth();
      BunkerBusterEntity.Path.End var19 = BunkerBusterEntity.Path.End.LIMIT;

      while (var9 < 400.0) {
         Vec3 var22 = var1.add(var2.scale(var9));
         BlockPos var20 = BlockPos.containing(var22.add(var2.scale(1.0E-4)));
         if (!var0.isInWorldBounds(var20) || !Terrain.ready(var0, var20)) {
            var19 = BunkerBusterEntity.Path.End.EDGE;
            break;
         }

         double var23 = Math.max(1.0E-4, exit(var22, var2, var20));
         BlockState var25 = var0.getBlockState(var20);
         FluidState var26 = var25.getFluidState();
         ModDataMaps.Penetrability var27 = ModDataMaps.Penetrability.find(var25);
         VoxelShape var28 = var25.getCollisionShape(var0, var20);
         double var29 = var27 != null && var28.isEmpty() ? var23 : MaterialPath.inside(var28, var20, var22, var2, var23);
         ModDataMaps.Penetrability var21 = var29 > 0.0 ? (var27 != null ? var27 : ModDataMaps.Penetrability.OTHER) : null;
         ModDataMaps.Penetrability var31 = var26.isEmpty() ? null : ModDataMaps.Penetrability.find(var26.createLegacyBlock());
         if (var31 == null && !var26.isEmpty()) {
            var31 = ModDataMaps.Penetrability.WATER;
         }

         double var32 = var7.speed();
         if (var32 <= 0.0) {
            var19 = BunkerBusterEntity.Path.End.REST;
            break;
         }

         if (var21 != null) {
            var15 = 0.0;
            double var34 = var7.through(var21.kind(), var21.s(), var29 * var21.thickness());
            double var36 = var34 / var21.thickness();
            double var38 = var7.speed();
            var9 += var36;
            var11 += var36 > 0.0 ? 2.0 * var36 / (var32 + var38) : 0.0;
            if (arms(var21)) {
               var13 += var34;
            }

            var32 = var38;
            if (var7.stopped()) {
               var8.add(new BunkerBusterEntity.Step(var20, var9, var11, carves(var21), var13));
               var19 = BunkerBusterEntity.Path.End.REST;
               break;
            }
         }

         double var40 = var23 - var29;
         if (var40 < 1.0E-6) {
            var40 = 0.0;
         }

         if (var40 > 0.0 && var31 != null) {
            var15 = 0.0;
            double var42 = var7.through(var31.kind(), var31.s(), var40);
            double var43 = var7.speed();
            var9 += var42;
            var11 += var42 > 0.0 ? 2.0 * var42 / (var32 + var43) : 0.0;
            if (var7.stopped()) {
               var8.add(new BunkerBusterEntity.Step(var20, var9, var11, var21 != null && carves(var21), var13));
               var19 = BunkerBusterEntity.Path.End.REST;
               break;
            }
         } else if (var40 > 0.0) {
            var7.gap();
            if (var13 >= 4.0 && var15 + var40 >= var17) {
               double var41 = var17 - var15;
               var9 += var41;
               var11 += var41 / var32;
               var8.add(new BunkerBusterEntity.Step(var20, var9, var11, var21 != null && carves(var21), var13));
               var19 = BunkerBusterEntity.Path.End.VOID;
               break;
            }

            var15 += var40;
            var9 += var40;
            var11 += var40 / var32;
         }

         var8.add(new BunkerBusterEntity.Step(var20, var9, var11, var21 != null && carves(var21), var13));
      }

      return new BunkerBusterEntity.Path(List.copyOf(var8), var9, var11, var19);
   }

   static boolean carves(ModDataMaps.Penetrability var0) {
      return var0.kind() != Penetration.Kind.FLUID && var0.kind() != Penetration.Kind.STOP;
   }

   static boolean arms(ModDataMaps.Penetrability var0) {
      return var0.kind() != Penetration.Kind.FLUID && var0.kind() != Penetration.Kind.STOP && var0.s() < 20.0;
   }

   private static double exit(Vec3 var0, Vec3 var1, BlockPos var2) {
      double var3 = Double.POSITIVE_INFINITY;
      var3 = Math.min(var3, axis(var0.x, var1.x, var2.getX()));
      var3 = Math.min(var3, axis(var0.y, var1.y, var2.getY()));
      return Math.min(var3, axis(var0.z, var1.z, var2.getZ()));
   }

   private static double axis(double var0, double var2, int var4) {
      return Math.abs(var2) < 1.0E-9 ? Double.POSITIVE_INFINITY : ((var2 > 0.0 ? var4 + 1 : var4) - var0) / var2;
   }

   private void drillTick(ServerLevel var1) {
      if (this.path == BunkerBusterEntity.Path.EMPTY) {
         this.path = plan(var1, this.position(), this.flight.forward(), this.speed * 20.0, this.armed);
         this.origin = this.position();
         this.drillSeconds = 0.0;
         this.carved = 0;
      }

      Vec3 var2 = this.position();
      this.drillSeconds += 0.05;
      double var3 = Math.min(this.path.length(), this.along(this.drillSeconds));

      while (this.carved < this.path.steps().size() && this.path.steps().get(this.carved).s() <= var3 + 1.0E-6) {
         BunkerBusterEntity.Step var5 = this.path.steps().get(this.carved++);
         this.armed = var5.armed();
         if (var5.solid()) {
            carve(var1, var5.pos());
         }
      }

      Vec3 var6 = this.origin.add(this.flight.forward().scale(var3));
      this.strike(var1, var2, var6);
      this.speed = Math.max(0.0, this.speedAt(this.drillSeconds) / 20.0);
      this.moveAlong(var1, var6, this.flight.forward());
      if (this.drillSeconds >= this.path.seconds()) {
         this.detonate(var1);
      }
   }

   private double along(double var1) {
      double var3 = 0.0;
      double var5 = 0.0;

      for (BunkerBusterEntity.Step var8 : this.path.steps()) {
         if (var8.t() >= var1) {
            return var3 + (var8.s() - var3) * (var1 - var5) / Math.max(1.0E-9, var8.t() - var5);
         }

         var3 = var8.s();
         var5 = var8.t();
      }

      return this.path.length();
   }

   private double speedAt(double var1) {
      double var3 = 0.0;
      double var5 = 0.0;

      for (BunkerBusterEntity.Step var8 : this.path.steps()) {
         if (var8.t() >= var1) {
            return (var8.s() - var3) / Math.max(1.0E-9, var8.t() - var5);
         }

         var3 = var8.s();
         var5 = var8.t();
      }

      return 0.0;
   }

   private static void carve(ServerLevel var0, BlockPos var1) {
      if ((Boolean)InboundConfig.SERVER.blockDamage.get() && Terrain.neighbourhoodReady(var0, var1.getX() >> 4, var1.getZ() >> 4)) {
         BlockState var2 = var0.getBlockState(var1);
         if (!var2.isAir()) {
            ColumnScar.replace(var0, var1, var2, Blocks.AIR.defaultBlockState(), 3);
         }
      }
   }

   private void strike(ServerLevel var1, Vec3 var2, Vec3 var3) {
      double var4 = body().diameter() / 2.0;
      AABB var6 = new AABB(var2, var3).inflate(var4 + 0.5);

      for (LivingEntity var8 : var1.getEntitiesOfClass(LivingEntity.class, var6, LivingEntity::isAlive)) {
         if (var8.getBoundingBox().inflate(var4).clip(var2, var3).isPresent() || var8.getBoundingBox().inflate(var4).contains(var2)) {
            var8.hurt(ModDamageTypes.source(var1, ModDamageTypes.KINETIC, this, this.ownerPlayer()), Float.MAX_VALUE);
         }
      }
   }

   private void detonate(ServerLevel var1) {
      Vec3 var2 = this.position();
      Vec3 var3 = this.entry();
      this.discard();
      Warheads.bunker(var1, var2, var3, this, this.ownerId());
   }

   @Override
   public void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(DATA_ENTRY, new Vector3f());
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      Vec3 var2 = Nbt.getVec(var1, "wind_drift");
      this.windDrift = var2 != null ? var2 : Vec3.ZERO;
      this.goal = var1.contains("goal") ? NbtUtils.readBlockPos(var1.getCompound("goal")) : null;
      this.armed = var1.getDouble("armed");
      this.entityData.set(DATA_ENTRY, new Vector3f(var1.getFloat("entry_x"), var1.getFloat("entry_y"), var1.getFloat("entry_z")));
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      Nbt.putVec(var1, "wind_drift", this.windDrift);
      if (this.goal != null) {
         var1.put("goal", NbtUtils.writeBlockPos(this.goal));
      }

      var1.putDouble("armed", this.armed);
      Vec3 var2 = this.entry();
      var1.putFloat("entry_x", (float)var2.x);
      var1.putFloat("entry_y", (float)var2.y);
      var1.putFloat("entry_z", (float)var2.z);
   }

   public record Path(List<BunkerBusterEntity.Step> steps, double length, double seconds, BunkerBusterEntity.Path.End end) {
      static final BunkerBusterEntity.Path EMPTY = new BunkerBusterEntity.Path(List.of(), 0.0, 0.0, BunkerBusterEntity.Path.End.LIMIT);

      public static enum End {
         REST,
         VOID,
         EDGE,
         LIMIT;
      }
   }

   public record Step(BlockPos pos, double s, double t, boolean solid, double armed) {
   }
}
