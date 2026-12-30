package com.flpv.inbound.guidance;

import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.strike.WeaponSpec;
import com.flpv.inbound.util.Relief;
import net.minecraft.world.phys.Vec3;

public interface Craft {
   Vec3 position();

   FlightController flight();

   AltitudeHold altitude();

   double speed();

   void setSpeed(double var1);

   FlightPhase phase();

   int phaseAge();

   void setPhase(FlightPhase var1);

   double relief(int var1, int var2);

   default Relief reliefSurvey() {
      return this::relief;
   }

   double clearAlong(Vec3 var1, double var2);

   default void holdAltitude(double var1, double var3, WeaponSpec.Handling var5, WeaponSpec.Agility var6) {
      this.altitude().hold(this.flight(), this.position().y, var1, var3, var5, var6);
   }

   default void throttle(WeaponSpec.Airframe var1, double var2) {
      this.setSpeed(var1.airspeed(this.speed(), var2, this.flight().forward().y));
   }
}
