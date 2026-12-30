package com.flpv.inbound.entity;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.guidance.Bearing;
import com.flpv.inbound.guidance.BombDrop;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.strike.FlightScale;
import com.flpv.inbound.strike.VirtualFlights;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Terrain;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BomberEntity extends StrikeProjectile {
   private static final WeaponSpec.Airframe AIR = WeaponSpec.BUNKER.airframe();
   private static final double GAME_RELEASE = WeaponSpec.BUNKER.route().gameFinalLeg();
   private static final double GAME_ALTITUDE = AIR.gameHeight();
   private static final double RELEASE_RATIO = GAME_RELEASE / GAME_ALTITUDE;
   private static final WeaponSpec.Bombing BOMBING = AIR.handling().bombing();
   private boolean released;
   @Nullable
   private BlockPos goal;
   private float breakSide = 1.0F;

   public BomberEntity(EntityType<? extends BomberEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.BUNKER;
   }

   @Override
   public boolean fliesVirtually() {
      return !this.released;
   }

   @Override
   public boolean acceptsRetarget() {
      return !this.released;
   }

   @Nullable
   @Override
   public Vec3 pathEnd() {
      return null;
   }

   public boolean hasReleased() {
      return this.released;
   }

   @Override
   public int etaTicks() {
      if (this.tracker == null) {
         return 0;
      } else {
         Vec3 var1 = this.tracker.point();
         Bearing var2 = this.bearingTo(var1);
         return (int)Math.ceil(Math.max(0.0, var2.horizontal() - releaseLine(this.getY() - var1.y)) / AIR.cruiseSpeed()) + fallTicks();
      }
   }

   public static Vec3 levelVelocity(float var0) {
      return Vec3.directionFromRotation(0.0F, var0).scale(AIR.cruiseSpeed());
   }

   public static double releaseLine(double var0) {
      return var0 * GAME_RELEASE / GAME_ALTITUDE;
   }

   private static double altitude() {
      return AIR.cruiseHeight();
   }

   private static double releaseDistance() {
      return releaseLine(altitude());
   }

   private static int fallTicks() {
      double var0 = FlightScale.x();
      return (int)Math.round(BOMBING.fallTicks() * AIR.cruiseHeight(var0) / GAME_ALTITUDE / AIR.stretch(var0));
   }

   public void launch(Vec3 var1, Vec3 var2, @Nullable BlockPos var3, @Nullable UUID var4) {
      Vec3 var5 = new Vec3(var1.x, var2.y + altitude(), var1.z);
      super.launch(var5, new Target.Point(var2), var2, var4);
      this.goal = var3;
      this.speed = AIR.cruiseSpeed();
      this.breakSide = this.random.nextBoolean() ? 1.0F : -1.0F;
      this.setPhase(FlightPhase.CRUISE);
   }

   @Override
   public void serverTick(ServerLevel var1) {
      Vec3 var2 = this.tracker.point();
      Bearing var3 = this.bearingTo(var2);
      double var4 = 0.0;
      if (!this.released) {
         Vec3 var6 = surfaceUnder(var1, var2);
         var4 = var6.y + altitude();
         if (this.ahead(var6) && BombDrop.releaseNow(this.position(), this.flight.forward().scale(this.speed), var6, RELEASE_RATIO)) {
            this.release(var1, var6);
         }
      }

      if (this.exhausted() && !this.released) {
         Inbound.LOG
            .warn(
               "B-2 {} ran out of endurance without dropping its bomb, removed at {} (aim point {}, off-world {})",
               new Object[]{this.getUUID(), this.blockPosition(), BlockPos.containing(var2), this.isVirtual()}
            );
      }

      if (!this.exhausted() && (!this.released || this.phaseAge() < BOMBING.egressTicks() && !this.isVirtual())) {
         WeaponSpec.Agility var10 = AIR.handling().climb();
         WeaponSpec.Agility var7 = AIR.handling().cruise();
         if (this.released) {
            this.flight.holdPitch(BOMBING.egressPitch(), BOMBING.egressPitchGain(), var10.pitchRate(), var10.pitchAccel());
            if (this.phaseAge() < BOMBING.egressTurnTicks()) {
               this.flight.steerYaw(this.flight.yaw() + BOMBING.egressYawLead() * this.breakSide, BOMBING.egressYawGain(), var10.turnRate(), var10.turnAccel());
            } else {
               this.flight.settleYaw(var10.turnAccel());
            }
         } else {
            this.flight
               .holdPitch(
                  Mth.clamp((this.getY() - var4) * BOMBING.pitchPerBlock(), -BOMBING.levelChangePitch(), BOMBING.levelChangePitch()),
                  BOMBING.cruisePitchGain(),
                  var7.pitchRate(),
                  var7.pitchAccel()
               );
         }

         if (!this.released && var3.horizontal() > releaseDistance() + BOMBING.turnClearance()) {
            if (this.insideTurn(var2, AIR.turnRate())) {
               this.flight.settleYaw(var7.turnAccel());
            } else {
               this.flight.steerYaw(var3.yaw(), BOMBING.cruiseYawGain(), AIR.turnRate(), var7.turnAccel());
            }
         }

         this.throttle(AIR.cruiseSpeed());
         Vec3 var8 = this.flight.forward();
         Vec3 var9 = this.position().add(var8.scale(this.speed));
         if (!this.leavesTickingChunks(var1, var9)) {
            this.moveAlong(var1, var9, var8);
         }
      } else {
         this.discard();
      }
   }

   @Override
   public boolean recall(ServerLevel var1) {
      if (this.released) {
         return false;
      } else {
         this.released = true;
         this.setPhase(FlightPhase.EGRESS);
         Inbound.LOG.info("B-2 {} recalled at {}: leaving without a drop (off-world {})", new Object[]{this.getUUID(), this.blockPosition(), this.isVirtual()});
         return true;
      }
   }

   private void release(ServerLevel var1, Vec3 var2) {
      this.released = true;
      this.setPhase(FlightPhase.EGRESS);
      BunkerBusterEntity var3 = (BunkerBusterEntity)((EntityType)ModEntities.BUNKER_BUSTER.get()).create(var1);
      if (var3 != null) {
         var3.drop(this.position().add(0.0, -4.0, 0.0), this.flight.forward().scale(this.speed), var2, this.goal, this.ownerId());
         var3.setNuclear(this.nuclear);
         this.shareAir(var3);
         Inbound.LOG
            .info(
               "B-2 {} dropped bomb {} at {}, {} blocks from the aim point, {} above it (off-world {})",
               new Object[]{
                  this.getUUID(),
                  var3.getUUID(),
                  this.blockPosition(),
                  Math.round(this.position().subtract(var2).horizontalDistance()),
                  Math.round(this.getY() - var2.y),
                  this.isVirtual()
               }
            );
         if (this.isVirtual()) {
            VirtualFlights.launch(var1, var3);
         } else {
            var1.addFreshEntity(var3);
         }
      }
   }

   private boolean ahead(Vec3 var1) {
      return !BombDrop.passed(this.position(), var1, this.flight.yaw());
   }

   private static Vec3 surfaceUnder(ServerLevel var0, Vec3 var1) {
      Terrain.Surface var2 = Terrain.estimate(
         var0, Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(var1.x), Mth.floor(var1.z), Terrain.Allowed.CHUNK
      );
      return var2.known() ? new Vec3(var1.x, var2.y() - 0.5, var1.z) : var1;
   }

   @Override
   public void impact(ServerLevel var1, Vec3 var2, @Nullable Entity var3) {
      this.discard();
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.released = var1.getBoolean("released");
      this.goal = var1.contains("goal") ? NbtUtils.readBlockPos(var1.getCompound("goal")) : null;
      this.breakSide = var1.contains("break_side") ? var1.getFloat("break_side") : 1.0F;
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putBoolean("released", this.released);
      if (this.goal != null) {
         var1.put("goal", NbtUtils.writeBlockPos(this.goal));
      }

      var1.putFloat("break_side", this.breakSide);
   }
}
