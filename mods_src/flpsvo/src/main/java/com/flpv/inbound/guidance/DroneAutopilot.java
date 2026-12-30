package com.flpv.inbound.guidance;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.WeaponSpec;
import net.minecraft.world.phys.Vec3;

public final class DroneAutopilot {
   private static final double ABOVE_TARGET = 30.0;
   private static final double ABOVE_RELIEF = 18.0;
   private static final double DIVE_PITCH = 18.0;
   private static final double PATH_AHEAD = 90.0;
   private final WeaponSpec.Airframe air;
   private final Autopilot.Turn climbTurn;
   private final Autopilot.Turn cruiseTurn;
   private final Autopilot.ReliefSensor relief = new Autopilot.ReliefSensor();
   private double cruiseAlt;
   private final Autopilot.Sightline sight = new Autopilot.Sightline();
   private int pathWait;
   private double obstacleTop = Double.NEGATIVE_INFINITY;

   public DroneAutopilot(WeaponSpec.Airframe var1) {
      this.air = var1;
      this.climbTurn = Autopilot.Turn.of(0.08, var1.handling().climb());
      this.cruiseTurn = Autopilot.Turn.of(0.15, var1.handling().cruise());
   }

   public double cruiseAlt() {
      return this.cruiseAlt;
   }

   public void setCruiseAlt(double var1) {
      this.cruiseAlt = var1;
   }

   public double airborneAltitude(Vec3 var1, Vec3 var2, double var3) {
      double var5 = Math.max(var1.y, var2.y + 30.0);
      var5 = Math.max(var5, var3 + 20.0);
      this.cruiseAlt = var5;
      return var5;
   }

   public void fromLauncher(Vec3 var1, Vec3 var2) {
      this.cruiseAlt = Math.max(var1.y, var2.y) + this.air.cruiseHeight();
   }

   public void fly(Craft var1, Vec3 var2, Vec3 var3, boolean var4) {
      this.fly(var1, var2, var3, var4, 0);
   }

   public void fly(Craft var1, Vec3 var2, Vec3 var3, boolean var4, int var5) {
      Bearing var6 = Bearing.of(var1.position(), var2);
      Bearing var7 = Bearing.of(var1.position(), var3);
      FlightPhase var8 = var1.phase();
      Autopilot.Turn var9 = var8 == FlightPhase.CLIMB ? this.climbTurn : this.cruiseTurn;
      if (var8 == FlightPhase.CLIMB) {
         var1.throttle(this.air, this.air.cruiseSpeed());
         double var10 = this.relief.reliefAhead(var1, var3, var9, this.air);
         var1.holdAltitude(Math.max(this.cruiseAlt, var10 + 18.0), 0.1, this.air.handling(), this.air.handling().climb());
         if (var1.phaseAge() > 60 && Math.abs(this.cruiseAlt - var1.position().y) < 6.0) {
            var1.setPhase(FlightPhase.CRUISE);
         }
      }

      boolean var17 = Autopilot.outOfTurn(var1, var3, var7, this.air.attack().reattackMin(), var9.rate());
      if (var17 && var1.phase() == FlightPhase.TERMINAL) {
         var1.setPhase(FlightPhase.CRUISE);
      }

      boolean var11 = (var1.phase() == FlightPhase.CRUISE || var1.phase() == FlightPhase.CLIMB)
         && var4
         && (var5 == 0 || var6.horizontal() <= 280.0)
         && var6.pitch() >= 18.0
         && !var17;
      boolean var12 = var11
         && this.sight.masked(var1, var2, var6, this.air.reachPad(), this.air.handling().dive().pitchRate(), this.air.handling().dive().pitchAccel());
      if (!var11) {
         this.sight.forget();
         this.pathWait = 0;
         this.obstacleTop = Double.NEGATIVE_INFINITY;
      } else if (var12) {
         this.watchPath(var1);
      } else {
         var1.setPhase(FlightPhase.TERMINAL);
      }

      if (var1.phase() == FlightPhase.CRUISE) {
         var1.throttle(this.air, this.air.cruiseSpeed());
         double var13 = this.relief.reliefAhead(var1, var3, var9, this.air);
         double var15 = Math.max(Math.max(Math.max(var13, this.obstacleTop) + 18.0, this.cruiseAlt), var2.y + 30.0);
         var1.holdAltitude(Autopilot.cruiseAltitude(var15, var13, var5, var6.horizontal(), var4), 0.12, this.air.handling(), this.air.handling().cruise());
      } else if (var1.phase() == FlightPhase.TERMINAL) {
         WeaponSpec.Agility var18 = this.air.handling().dive();
         var1.flight().arcPitch(var6.pitch(), var1.speed(), var6.distance(), var18.pitchRate(), var18.pitchAccel());
         var1.throttle(this.air, this.air.diveSpeed());
      }

      Autopilot.steer(var1, var17, var7, var9);
   }

   private void watchPath(Craft var1) {
      if (this.pathWait > 0) {
         this.pathWait--;
      } else {
         this.pathWait = 3;
         Vec3 var2 = var1.flight().forward();
         Vec3 var3 = new Vec3(var2.x, 0.0, var2.z).normalize();
         double var4 = var1.clearAlong(var1.position().add(var3.scale(90.0)), 0.0);
         if (var4 != Double.POSITIVE_INFINITY) {
            Vec3 var6 = var1.position();
            Vec3 var7 = var6.add(var3.scale(var4 + 1.0));
            this.obstacleTop = Math.max(
               this.obstacleTop, Autopilot.reliefAlong(new double[]{var6.x, var6.z, var7.x, var7.z}, var1::relief)
            );
         }
      }
   }
}
