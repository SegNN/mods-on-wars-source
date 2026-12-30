package ivf.aircraft.escape;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.function.DoubleUnaryOperator;

public interface SeatFlight {
   K36Ejection.Phase phase();

   double time();

   Vec3 position();

   Vec3 velocity();

   Quat attitude();

   Vec3 axis();

   double stretch();

   double inflation();

   double reach();

   Vec3 trim();

   double turnRate();

   double load();

   double peakLoad();

   void risers(double var1, double var3, Vec3 var5);

   void step(double var1, DoubleUnaryOperator var3);

   void slide(Vec3 var1, Vec3 var2);

   void land(Vec3 var1);

   boolean collapsed();
}
