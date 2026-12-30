package ivf.humvee;

import ivf.humvee.acoustics.Directivity;
import ivf.physics.math.Vec3;

public interface AircraftVoiceLayer {
   String sound();

   boolean cockpit();

   boolean packed();

   double gain(double var1, double var3, double var5);

   default double gain(double value, double distance, double cabin, Vec3 velocity) {
      return this.gain(value, distance, cabin);
   }

   default double gain(double value, double distance, double cabin, Vec3 velocity, double aux) {
      return this.gain(value, distance, cabin, velocity);
   }

   float pitch(double var1);

   default float pitch(double value, double aux) {
      return this.pitch(value);
   }

   default Directivity.Pattern pattern() {
      return Directivity.Pattern.OMNI;
   }
}
