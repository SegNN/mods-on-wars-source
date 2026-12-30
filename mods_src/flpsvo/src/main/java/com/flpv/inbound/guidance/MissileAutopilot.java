package com.flpv.inbound.guidance;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.WeaponSpec;
import net.minecraft.world.phys.Vec3;

public final class MissileAutopilot {
   private static final double DIVE_PITCH = 24.0;
   private static final double POP_UP_HEIGHT = 32.0;
   private static final double CLIMB_ABOVE_RELIEF = 25.0;
   private final WeaponSpec.Airframe air;
   private final Autopilot.Turn climbTurn;
   private final Autopilot.Turn cruiseTurn;
   private final Autopilot.ReliefSensor relief = new Autopilot.ReliefSensor();
   private final Autopilot.Sightline sight = new Autopilot.Sightline();
   private boolean popUp = true;

   public MissileAutopilot(WeaponSpec.Airframe var1) {
      this.air = var1;
      this.climbTurn = Autopilot.Turn.of(0.1, var1.handling().climb());
      this.cruiseTurn = Autopilot.Turn.of(0.15, var1.handling().cruise());
   }

   public boolean popUp() {
      return this.popUp;
   }

   public void setPopUp(boolean var1) {
      this.popUp = var1;
   }

   public double airborneAltitude(Vec3 var1, double var2) {
      return Math.max(var1.y + this.air.cruiseHeight(), var2 + this.air.cruiseHeight());
   }

   public void approach(double var1) {
      this.popUp = var1 >= this.air.attack().popUpMinRange();
   }

   public void retarget(Craft var1, Vec3 var2) {
      this.approach(Bearing.of(var1.position(), var2).horizontal());
      this.sight.forget();
      if (var1.phase() == FlightPhase.TERMINAL || var1.phase() == FlightPhase.POP_UP) {
         var1.setPhase(FlightPhase.CRUISE);
      }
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
         double var12 = Math.max(var10 + 25.0, var2.y + this.air.cruiseHeight());
         var1.holdAltitude(Autopilot.cruiseAltitude(var12, var10, var5, var6.horizontal(), var4), 0.25, this.air.handling(), this.air.handling().climb());
         if (var1.speed() >= this.air.cruiseSpeed() * 0.95 && var1.phaseAge() > 40) {
            var1.setPhase(FlightPhase.CRUISE);
         }
      }

      boolean var18 = Autopilot.outOfTurn(var1, var3, var7, this.air.attack().reattackMin(), var9.rate());
      if (var18 && (var1.phase() == FlightPhase.TERMINAL || var1.phase() == FlightPhase.POP_UP)) {
         var1.setPhase(FlightPhase.CRUISE);
      }

      if (var1.phase() == FlightPhase.CRUISE && var4 && var6.horizontal() <= this.air.attack().terminalRange() && !var18) {
         var1.setPhase(this.popUp ? FlightPhase.POP_UP : FlightPhase.TERMINAL);
      }

      boolean var11 = var1.phase() == FlightPhase.POP_UP || var1.phase() == FlightPhase.TERMINAL;
      boolean var19 = var11
         && this.sight.masked(var1, var2, var6, this.air.reachPad(), this.air.handling().dive().pitchRate(), this.air.handling().dive().pitchAccel());
      if (!var11) {
         this.sight.forget();
      }

      if (var19) {
         var1.setPhase(FlightPhase.POP_UP);
      } else if (var1.phase() == FlightPhase.POP_UP
         && (this.sight.forced() || !this.popUp || var6.pitch() >= 24.0 || var1.position().y >= var2.y + 32.0)) {
         var1.setPhase(FlightPhase.TERMINAL);
      }

      switch (var1.phase()) {
         case CRUISE:
            var1.throttle(this.air, this.air.cruiseSpeed());
            double var13 = this.relief.reliefAhead(var1, var3, var9, this.air);
            double var15 = Math.max(var13 + this.air.cruiseHeight(), var2.y + this.air.cruiseHeight());
            var1.holdAltitude(Autopilot.cruiseAltitude(var15, var13, var5, var6.horizontal(), var4), 0.3, this.air.handling(), this.air.handling().cruise());
            break;
         case POP_UP:
            var1.throttle(this.air, this.air.cruiseSpeed());
            var1.flight()
               .holdPitch(-this.air.handling().climbAngle(), 0.3, this.air.handling().cruise().pitchRate(), this.air.handling().cruise().pitchAccel());
            break;
         case TERMINAL:
            WeaponSpec.Agility var17 = this.air.handling().dive();
            var1.flight().arcPitch(var6.pitch(), var1.speed(), var6.distance(), var17.pitchRate(), var17.pitchAccel());
            var1.throttle(this.air, this.air.diveSpeed());
      }

      Autopilot.steer(var1, var18, var7, var9);
   }
}
