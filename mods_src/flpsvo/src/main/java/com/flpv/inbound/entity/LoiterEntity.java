package com.flpv.inbound.entity;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.guidance.Autopilot;
import com.flpv.inbound.guidance.Bearing;
import com.flpv.inbound.guidance.Dive;
import com.flpv.inbound.guidance.Orbit;
import com.flpv.inbound.strike.FlightScale;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class LoiterEntity extends StrikeProjectile {
   private static final WeaponSpec.Airframe AIR = WeaponSpec.LOITER.airframe();
   private static final WeaponSpec.Handling HANDLING = AIR.handling();
   private static final WeaponSpec.Loiter LOITER = HANDLING.loiter();
   private double cruiseAlt;
   private int loiterTicks;
   private int orbitSide = 1;
   private double orbitRadius = LOITER.radius();
   private boolean strikeNow;
   private double closest = Double.MAX_VALUE;

   public LoiterEntity(EntityType<? extends LoiterEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.LOITER;
   }

   @Nullable
   @Override
   public Vec3 pathEnd() {
      return this.flightPhase() == FlightPhase.TERMINAL ? super.pathEnd() : null;
   }

   private void pickOrbit() {
      int var1 = (Integer)InboundConfig.SERVER.loiterTime.get();
      this.loiterTicks = (int)(var1 * 20 * (LOITER.variationMin() + LOITER.variationSpread() * this.random.nextDouble()));
      this.orbitSide = this.random.nextBoolean() ? 1 : -1;
      this.orbitRadius = LOITER.radius() * (LOITER.variationMin() + LOITER.variationSpread() * this.random.nextDouble());
   }

   @Override
   public void launch(Vec3 var1, Target var2, Vec3 var3, @Nullable UUID var4) {
      super.launch(var1, var2, var3, var4);
      this.pickOrbit();
      this.cruiseAlt = Math.max(var1.y, var3.y + AIR.cruiseHeight());
      this.altitude.reset(var1.y);
      this.speed = AIR.cruiseSpeed();
      this.setPhase(FlightPhase.CRUISE);
   }

   @Override
   public void placeOnLauncher(Vec3 var1, float var2, float var3, int var4, int var5, Target var6, Vec3 var7, @Nullable UUID var8) {
      super.placeOnLauncher(var1, var2, var3, var4, var5, var6, var7, var8);
      this.cruiseAlt = Math.max(var1.y + LOITER.launchClearance(), var7.y + AIR.cruiseHeight());
   }

   static int diveTicks() {
      double var0 = FlightScale.x();
      if (var0 == 0.0) {
         return LOITER.diveTicks();
      } else {
         double var2 = Math.hypot(AIR.cruiseHeight(var0), LOITER.radius()) / Math.hypot(AIR.gameHeight(), LOITER.radius());
         return (int)Math.ceil(LOITER.diveTicks() * var2 * AIR.gameDive() / AIR.diveSpeed(var0));
      }
   }

   @Override
   public double extraRange() {
      return this.loiterTicks * AIR.cruiseSpeed() + diveTicks() * AIR.diveSpeed();
   }

   @Override
   public void separate(ServerLevel var1) {
   }

   @Override
   public int targetArea() {
      return 6;
   }

   @Override
   public boolean targetAreaTicks() {
      return true;
   }

   @Override
   public boolean launchTick(ServerLevel var1) {
      if (this.flightPhase() == FlightPhase.IGNITION && this.phaseAge() == 0) {
         Vec3 var2 = this.flight.forward().scale(-1.0);
         var1.sendParticles(
            ParticleTypes.CLOUD,
            this.getX() + var2.x * 2.0,
            this.getY() + var2.y * 2.0,
            this.getZ() + var2.z * 2.0,
            14,
            0.5,
            0.3,
            0.5,
            0.05
         );
      }

      return super.launchTick(var1);
   }

   @Override
   public int etaTicks() {
      if (this.tracker == null) {
         return 0;
      } else {
         Vec3 var1 = this.tracker.point();

         return switch (this.flightPhase()) {
            case TERMINAL -> (int)Math.ceil(this.position().distanceTo(var1) / Math.max(this.speed, AIR.cruiseSpeed()));
            case LOITER -> this.strikeNow ? diveTicks() : Math.max(0, this.loiterTicks - this.phaseAge()) + diveTicks();
            default -> {
               double var3 = Math.max(0.0, this.horizontalPathTo(var1) - this.orbitRadius);
               yield (int)Math.ceil(var3 / AIR.cruiseSpeed()) + this.launchTicksLeft() + (this.strikeNow ? diveTicks() : this.loiterTicks + diveTicks());
            }
         };
      }
   }

   @Override
   public double plannedPathLeft() {
      double var1 = diveTicks() * AIR.diveSpeed();

      return switch (this.flightPhase()) {
         case TERMINAL -> super.plannedPathLeft();
         case LOITER -> (this.strikeNow ? 0.0 : Math.max(0, this.loiterTicks - this.phaseAge()) * AIR.cruiseSpeed()) + var1;
         default -> {
            double var5 = Math.max(0.0, this.horizontalPathTo(this.tracker.point()) - this.orbitRadius);
            yield var5 + (this.strikeNow ? 0.0 : this.loiterTicks * AIR.cruiseSpeed()) + var1;
         }
      };
   }

   @Override
   public void onRetarget() {
      Bearing var1 = this.bearingTo(this.tracker.point());
      this.strikeNow = var1.horizontal() < LOITER.strikeNow();
      if (!this.strikeNow && this.flightPhase() == FlightPhase.LOITER) {
         this.setPhase(FlightPhase.CRUISE);
      }

      this.cruiseAlt = Math.max(this.cruiseAlt, this.tracker.point().y + AIR.cruiseHeight());
   }

   @Override
   public void serverTick(ServerLevel var1) {
      Vec3 var2 = this.updateTarget(var1);
      if (!this.launchTick(var1)) {
         Bearing var3 = this.bearingTo(var2);
         FlightPhase var4 = this.flightPhase();
         double var5 = this.reliefStraightAhead(var1, AIR.reliefLookahead());
         double var7 = var5 + LOITER.terrainClearance();
         if (var4 == FlightPhase.CLIMB) {
            this.throttle(AIR.cruiseSpeed());
            this.holdAltitude(Math.max(this.cruiseAlt, var7), LOITER.altitudeGain(), HANDLING.climb());
            this.flight.steerYaw(this.bearingTo(this.navPoint(var2)).yaw(), LOITER.climbYawGain(), HANDLING.climb().turnRate(), HANDLING.climb().turnAccel());
            if (this.phaseAge() > LOITER.climbTicks()) {
               this.setPhase(FlightPhase.CRUISE);
            }
         } else if (var4 == FlightPhase.CRUISE) {
            this.throttle(AIR.cruiseSpeed());
            this.holdAltitude(
               Autopilot.cruiseAltitude(Math.max(this.cruiseAlt, var7), var5, this.flightClearance, var3.horizontal(), this.onFinalLeg()),
               LOITER.altitudeGain(),
               HANDLING.cruise()
            );
            Vec3 var10 = this.navPoint(var2);
            if (!this.onFinalLeg()) {
               this.flight.steerYaw(this.bearingTo(var10).yaw(), LOITER.cruiseYawGain(), HANDLING.cruise().turnRate(), HANDLING.cruise().turnAccel());
            } else if (this.strikeNow) {
               this.flight.steerYaw(var3.yaw(), LOITER.cruiseYawGain(), HANDLING.cruise().turnRate(), HANDLING.cruise().turnAccel());
               if (var3.pitch() >= LOITER.immediateDivePitch() || var3.horizontal() <= this.orbitRadius + LOITER.immediateDivePad()) {
                  this.setPhase(FlightPhase.TERMINAL);
               }
            } else {
               this.orbit().steer(this.flight, this.position(), var2, this.tracker.velocity(), this.speed);
               if (this.orbit().captured(this.position(), var2, this.tracker.velocity(), this.speed, this.flight.yaw())) {
                  this.setPhase(FlightPhase.LOITER);
               }
            }
         } else if (var4 != FlightPhase.LOITER) {
            if (var4 == FlightPhase.TERMINAL) {
               this.closest = Math.min(this.closest, var3.distance());
               if (var3.distance() > this.closest + LOITER.missedBy()) {
                  this.strikeNow = true;
                  this.setPhase(FlightPhase.LOITER);
               } else {
                  Dive.steer(this.flight, this.position(), this.speed, var2, this.tracker.velocity(), HANDLING.dive());
                  this.throttle(AIR.diveSpeed());
               }
            }
         } else {
            this.throttle(AIR.cruiseSpeed());
            this.holdAltitude(Math.max(var2.y + AIR.cruiseHeight(), var7), LOITER.altitudeGain(), HANDLING.cruise());
            this.orbit().steer(this.flight, this.position(), var2, this.tracker.velocity(), this.speed);
            boolean var9 = this.strikeNow || this.phaseAge() >= this.loiterTicks;
            if (var9 && var3.pitch() >= LOITER.divePitch()) {
               this.setPhase(FlightPhase.TERMINAL);
            }
         }

         this.advance(var1, var2, AIR.reachPad());
      }
   }

   @Override
   public void setPhase(FlightPhase var1) {
      super.setPhase(var1);
      if (var1 == FlightPhase.TERMINAL) {
         this.closest = Double.MAX_VALUE;
      }
   }

   private Orbit orbit() {
      return new Orbit(this.orbitRadius, this.orbitSide);
   }

   public double orbitRadius() {
      return this.orbitRadius;
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.cruiseAlt = var1.getDouble("cruise_alt");
      this.loiterTicks = var1.getInt("loiter_ticks");
      this.orbitSide = var1.getInt("orbit_side") < 0 ? -1 : 1;
      this.orbitRadius = var1.contains("orbit_radius") ? var1.getDouble("orbit_radius") : LOITER.radius();
      this.strikeNow = var1.getBoolean("strike_now");
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putDouble("cruise_alt", this.cruiseAlt);
      var1.putInt("loiter_ticks", this.loiterTicks);
      var1.putInt("orbit_side", this.orbitSide);
      var1.putDouble("orbit_radius", this.orbitRadius);
      var1.putBoolean("strike_now", this.strikeNow);
   }
}
