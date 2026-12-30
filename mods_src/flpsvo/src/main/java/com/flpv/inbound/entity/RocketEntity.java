package com.flpv.inbound.entity;

import com.flpv.inbound.guidance.Ballistics;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.guidance.Mission;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.strike.WeaponType;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Nbt;
import com.flpv.inbound.util.Terrain;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RocketEntity extends StrikeProjectile {
   private static final WeaponSpec.Ballistic FLIGHT = WeaponSpec.ROCKET.airframe().ballistic();
   private static final WeaponSpec.RocketFlight ROCKET = FLIGHT.rocket();
   @Nullable
   private Vec3 impactAt;
   private Vec3 correction = Vec3.ZERO;
   @Nullable
   private Ballistics.Path path;
   @Nullable
   private Vec3 landing;
   @Nullable
   private Vec3 start;
   private Vec3 v0 = Vec3.ZERO;
   private int flightTicks;
   private double t;
   private double rate = 1.0;
   private double stretched;
   private double holdAt;
   private Vec3 spread = Vec3.ZERO;
   private boolean groundWindOnly;
   private float elevation = LauncherEntity.elevation(WeaponType.ROCKET);

   private static Ballistics.Drag drag() {
      return WeaponSpec.ROCKET.airframe().drag();
   }

   public RocketEntity(EntityType<? extends RocketEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public WeaponType weapon() {
      return WeaponType.ROCKET;
   }

   @Override
   public boolean recallable() {
      return false;
   }

   @Override
   public boolean climbs() {
      return false;
   }

   @Override
   public boolean acceptsRetarget() {
      return false;
   }

   public void fireData(RandomSource var1) {
      this.fireData(new Vec3(var1.nextGaussian(), var1.nextGaussian(), var1.nextGaussian()), true);
   }

   public void fireData(Vec3 var1, boolean var2) {
      this.spread = var1;
      this.groundWindOnly = var2;
   }

   public void placeInTube(Vec3 var1, float var2, float var3, int var4, int var5, Target var6, Vec3 var7, @Nullable UUID var8) {
      this.placeOnLauncher(var1, var2, var3, var4, var5, var6, var7, var8);
      this.elevation = var3;
      this.impactAt = var7;
   }

   public void launchFrom(Vec3 var1, Target var2, Vec3 var3, @Nullable UUID var4) {
      this.launch(var1, var2, var3, var4);
      this.impactAt = var3;
      this.elevation = LauncherEntity.elevation(WeaponType.ROCKET);
      this.solve(var1, var3);
      this.setPhase(FlightPhase.CRUISE);
      this.face(this.v0);
   }

   @Override
   public int launchTicksLeft() {
      return switch (this.flightPhase()) {
         case READY -> Math.max(0, this.readyTicks() - this.phaseAge()) + ROCKET.ignitionTicks();
         case IGNITION -> Math.max(0, ROCKET.ignitionTicks() - this.phaseAge());
         default -> 0;
      };
   }

   @Override
   public int etaTicks() {
      if (this.start == null) {
         Vec3 var1 = this.impactAt != null ? this.impactAt : this.aimPoint();
         return this.launchTicksLeft() + Ballistics.ticksFor(this.position(), var1, this.elevation, ROCKET.minFlight());
      } else {
         return (int)Math.ceil(Math.max(0.0, this.flightTicks - this.t));
      }
   }

   @Override
   public void serverTick(ServerLevel var1) {
      if (this.impactAt == null) {
         this.impactAt = this.tracker.point();
      }

      this.settleImpact(var1);
      FlightPhase var2 = this.flightPhase();
      if (var2 == FlightPhase.READY) {
         this.speed = 0.0;
         if (this.phaseAge() >= this.readyTicks()) {
            this.setPhase(FlightPhase.IGNITION);
         }
      } else if (var2 == FlightPhase.IGNITION) {
         this.speed = 0.0;
         if (this.phaseAge() >= ROCKET.ignitionTicks()) {
            this.solve(this.position(), this.impactAt);
            this.setPhase(FlightPhase.BOOST);
         }
      } else if (this.isGrounded()) {
         this.advance(var1, this.landing(), this.airframe().reachPad());
      } else {
         if (this.start == null) {
            this.solve(this.position(), this.impactAt);
         }

         if (this.position().distanceToSqr(this.at(this.t)) > 0.25) {
            this.resolve(this.position(), this.impactAt);
         }

         if (var2 == FlightPhase.BOOST && this.phaseAge() >= ROCKET.burnTicks()) {
            this.setPhase(FlightPhase.CRUISE);
         }

         double var3 = this.isVirtual() ? this.stretch(var1) : (this.rate = 1.0);
         if (!this.isRemoved()) {
            Vec3 var5 = this.at(this.t + var3).subtract(this.at(this.t));
            if (this.flightPhase() == FlightPhase.CRUISE && var5.y < 0.0) {
               this.setPhase(FlightPhase.TERMINAL);
            }

            if (!(var5.lengthSqr() < 1.0E-12)) {
               this.face(var5);
               this.speed = var5.length();
               Vec3 var6 = this.position();
               this.correction = this.at(this.t + var3).subtract(var6.add(this.flight.forward().scale(this.speed)));
               boolean var7 = this.advance(var1, this.landing(), this.airframe().reachPad());
               this.correction = Vec3.ZERO;
               if (var7 && this.position().distanceToSqr(var6) > 1.0E-6) {
                  this.t += var3;
               }
            }
         }
      }
   }

   private void settleImpact(ServerLevel var1) {
      if (this.tracker.target() instanceof Target.Ground && Terrain.ready(var1, BlockPos.containing(this.impactAt))) {
         Vec3 var2 = new Target.Ground(this.impactAt).surface(var1);
         boolean var3 = !var2.equals(this.impactAt);
         this.impactAt = var2;
         this.settleAim(this.impactAt);
         if (var3 && this.start != null) {
            this.resolve(this.position(), this.impactAt);
         }
      }
   }

   public double timeRate() {
      return this.rate;
   }

   private double stretch(ServerLevel var1) {
      double var2 = this.aimAreaReady(var1, this.landing()) ? 1.0 : Math.min(1.0, Math.max(0.0, this.holdAt - this.t) / ROCKET.stretchTicks());
      this.rate = this.rate + Math.max(-ROCKET.rateSlew(), Math.min(ROCKET.rateSlew(), var2 - this.rate));
      this.stretched = this.stretched + (1.0 - this.rate);

      while (this.stretched >= 1.0 && !this.isRemoved()) {
         this.stretched--;
         this.waitForAimArea(this.impactAt);
      }

      return this.rate;
   }

   @Override
   public double preloadDistance() {
      return Double.MAX_VALUE;
   }

   @Nullable
   @Override
   public Vec3 pathEnd() {
      return this.landing != null ? this.landing : (this.impactAt != null ? this.impactAt : super.pathEnd());
   }

   private Vec3 landing() {
      return this.landing != null ? this.landing : (this.impactAt != null ? this.impactAt : this.tracker.point());
   }

   @Override
   public Vec3 drift() {
      return this.correction;
   }

   @Override
   public Vec3 areaCenter() {
      return this.landing();
   }

   private void face(Vec3 var1) {
      float[] var2 = FlightController.anglesTo(Vec3.ZERO, var1);
      this.flight.set(var2[0], var2[1]);
   }

   private Vec3 at(double var1) {
      return this.path().at(var1);
   }

   private Ballistics.Path path() {
      if (this.path == null) {
         this.fly(this.impactAt != null ? this.impactAt : this.start);
      }

      return this.path;
   }

   private double holdPoint(Vec3 var1) {
      for (int var2 = this.flightTicks; var2 > 0; var2--) {
         if (this.at(var2).distanceTo(var1) > ROCKET.holdOff()) {
            return var2;
         }
      }

      return 0.0;
   }

   private void solve(Vec3 var1, Vec3 var2) {
      float var3 = Ballistics.elevationFor(var1, var2, this.elevation, ROCKET.minFlight());
      this.restart(var1, var2, this.scatter(Ballistics.aim(var1, var2, var3, drag(), this.known())));
   }

   private void resolve(Vec3 var1, Vec3 var2) {
      Vec3 var3 = this.at(this.t + 1.0).subtract(this.at(this.t));
      float var4 = (float)Math.toDegrees(Math.atan2(var3.y, Math.max(1.0E-6, var3.horizontalDistance())));
      Vec3 var5 = Ballistics.aim(var1, var2, Math.max(-80.0F, Math.min(80.0F, var4)), drag(), this.known());
      if (!Ballistics.hits(var1, var5, var2, drag(), this.known(), 1.0) || var5.length() > 2.0 * var3.length() + 1.0) {
         int var6 = Math.max(8, (int)Math.ceil(this.flightTicks - this.t));
         var5 = var2.subtract(var1).scale(1.0 / var6).add(0.0, 0.0245 * var6 / 2.0, 0.0);
      }

      this.restart(var1, var2, var5);
   }

   private Ballistics.Wind known() {
      Air var1 = this.air();
      return this.groundWindOnly ? Ballistics.Wind.ground(var1) : Ballistics.Wind.of(var1);
   }

   private Vec3 scatter(Vec3 var1) {
      double var2 = var1.length();
      if (var2 < 1.0E-9) {
         return var1;
      } else {
         Vec3 var4 = var1.scale(1.0 / var2);
         Vec3 var5 = new Vec3(-var4.z, 0.0, var4.x);
         var5 = var5.lengthSqr() < 1.0E-9 ? new Vec3(1.0, 0.0, 0.0) : var5.normalize();
         Vec3 var6 = var5.cross(var4);
         double var7 = Math.toRadians(FLIGHT.spreadAngle());
         Vec3 var9 = var4.add(var5.scale(this.spread.x * var7)).add(var6.scale(this.spread.y * var7)).normalize();
         return var9.scale(var2 * (1.0 + this.spread.z * FLIGHT.spreadSpeed()));
      }
   }

   private double arcFrom(double var1) {
      int var3 = (int)Math.ceil(var1);
      double var4 = var3 < this.flightTicks ? this.at(var3).subtract(this.at(var1)).length() : 0.0;

      for (int var6 = var3; var6 < this.flightTicks; var6++) {
         var4 += this.at(var6 + 1).subtract(this.at(var6)).length();
      }

      return var4;
   }

   private Mission missionLeft() {
      return Mission.of(this.arcFrom(this.t) + ROCKET.overshootTicks() * this.cruiseSpeed());
   }

   private void restart(Vec3 var1, Vec3 var2, Vec3 var3) {
      this.start = var1;
      this.v0 = var3;
      this.t = 0.0;
      this.fly(var2);
      this.setMission(this.missionLeft());
      this.holdAt = this.holdPoint(this.landing);
   }

   private void fly(Vec3 var1) {
      double var2 = Math.max(0.05, this.v0.horizontalDistance());
      double var4 = Math.sqrt(var1.subtract(this.start).horizontalDistanceSqr());
      int var6 = (int)Math.min(6000.0, 3.0 * var4 / var2 + 400.0) + ROCKET.overshootTicks();
      this.path = Ballistics.fly(this.start, this.v0, drag(), Ballistics.Wind.of(this.air()), var1.y - ROCKET.belowImpact(), var6);
      double var7 = this.path.arrival(this.start, var1);
      this.flightTicks = Double.isNaN(var7) ? Math.max(1, this.path.ticks()) : Math.max(1, (int)Math.ceil(var7));
      this.landing = Double.isNaN(var7) ? var1 : this.path.at(var7);
   }

   @Override
   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.elevation = var1.contains("elevation") ? var1.getFloat("elevation") : LauncherEntity.elevation(WeaponType.ROCKET);
      Vec3 var2 = Nbt.getVec(var1, "spread");
      this.spread = var2 != null ? var2 : Vec3.ZERO;
      this.groundWindOnly = var1.getBoolean("ground_wind");
      Vec3 var3 = Nbt.getVec(var1, "impact");
      if (var3 != null) {
         this.impactAt = var3;
      }

      if (var1.contains("start_x")) {
         this.start = Nbt.getVec(var1, "start");
         this.v0 = Nbt.getVec(var1, "v0");
         this.flightTicks = var1.getInt("flight_ticks");
         this.t = var1.contains("t") ? var1.getDouble("t") : var1.getInt("n");
         this.path = null;
         this.landing = null;
         if (this.impactAt != null) {
            this.fly(this.impactAt);
            this.holdAt = this.holdPoint(this.landing);
            if (!var1.contains("ground_wind") && this.t > 0.0) {
               this.resolve(this.position(), this.impactAt);
            }
         }

         if (!var1.contains("mission")) {
            this.setMission(this.missionLeft());
         }
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putFloat("elevation", this.elevation);
      Nbt.putVec(var1, "spread", this.spread);
      var1.putBoolean("ground_wind", this.groundWindOnly);
      if (this.impactAt != null) {
         Nbt.putVec(var1, "impact", this.impactAt);
      }

      if (this.start != null) {
         Nbt.putVec(var1, "start", this.start);
         Nbt.putVec(var1, "v0", this.v0);
         var1.putInt("flight_ticks", this.flightTicks);
         var1.putDouble("t", this.t);
      }
   }
}
