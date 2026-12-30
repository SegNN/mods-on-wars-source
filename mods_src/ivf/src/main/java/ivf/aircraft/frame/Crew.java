package ivf.aircraft.frame;

import ivf.aircraft.crew.CrashTolerance;
import ivf.aircraft.crew.PilotPhysiology;
import ivf.aircraft.crew.SeatLoads;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Objects;

public final class Crew {
   public static final double GZ_MIN = -10.0;
   public static final double GZ_MAX = 15.0;
   private final AircraftDefinition definition;
   private final List<CrewStation> stations;
   private final SeatLoads[] seats;
   private final PilotPhysiology[] men;
   private final Object[] occupants;

   public Crew(AircraftDefinition definition, double fixedStep) {
      this.definition = definition;
      this.stations = definition.crew();
      if (this.stations.size() > 12) {
         throw new IllegalArgumentException(definition.id() + ": " + this.stations.size() + " crew stations, at most 12");
      } else {
         int n = this.stations.size();
         this.seats = new SeatLoads[n];
         this.men = new PilotPhysiology[n];
         this.occupants = new Object[n];

         for (int i = 0; i < n; i++) {
            CrewStation s = this.stations.get(i);
            this.seats[i] = new SeatLoads(s.seat(), s.spine(), s.chest(), fixedStep);
            this.men[i] = new PilotPhysiology(timeScale(definition, s), s.gProtection());
         }
      }
   }

   public static double timeScale(AircraftDefinition definition, CrewStation station) {
      return Double.isNaN(station.timeScale()) ? definition.airspeedScale() : station.timeScale();
   }

   public AircraftDefinition definition() {
      return this.definition;
   }

   public int size() {
      return this.stations.size();
   }

   public CrewStation station(int i) {
      return this.stations.get(i);
   }

   public PilotPhysiology physiology(int i) {
      return this.men[i];
   }

   public void observe(int station, BodyState body, double time, Vec3 gravity) {
      this.seats[station].observe(body, time, gravity);
   }

   public void hold(int station) {
      this.seats[station].reset();
   }

   public Crew.Tick tick(double seconds, Object[] occupants, boolean[] alive) {
      int n = this.size();
      SeatLoads.Sample[] samples = new SeatLoads.Sample[n];
      double[] harm = new double[n];
      boolean destroys = false;
      boolean disintegrates = false;
      int worst = -1;

      for (int i = 0; i < n; i++) {
         SeatLoads.Sample sample = this.seats[i].take();
         samples[i] = sample;
         Object who = occupants[i];
         PilotPhysiology man = this.men[i];
         if (!Objects.equals(who, this.occupants[i])) {
            man.reset();
            this.occupants[i] = who;
         }

         if (who != null && alive[i]) {
            man.update(seconds, Math.max(-10.0, Math.min(15.0, sample.gz())));
         } else {
            man.reset();
         }

         if (sample.valid()) {
            if (who != null && alive[i]) {
               harm[i] = CrashTolerance.harm(sample);
            }

            destroys |= CrashTolerance.destroys(sample);
            disintegrates |= CrashTolerance.disintegrates(sample);
            if (worst < 0 || sample.pulse() > samples[worst].pulse()) {
               worst = i;
            }
         }
      }

      return new Crew.Tick(samples, harm, worst, destroys, disintegrates);
   }

   public record Tick(SeatLoads.Sample[] samples, double[] harm, int worst, boolean destroys, boolean disintegrates) {
      public SeatLoads.Sample sample(int station) {
         return this.samples[station];
      }

      public double harm(int station) {
         return this.harm[station];
      }
   }
}
