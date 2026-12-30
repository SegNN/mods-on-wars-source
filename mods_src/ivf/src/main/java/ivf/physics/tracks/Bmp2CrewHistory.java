package ivf.physics.tracks;

import ivf.physics.math.Vec3;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class Bmp2CrewHistory {
   private final Deque<Bmp2CrewHistory.Sample> samples = new ArrayDeque<>();
   private final TrackedSpec spec;

   public Bmp2CrewHistory() {
      this(TrackedSpec.BMP2);
   }

   public Bmp2CrewHistory(TrackedSpec spec) {
      this.spec = spec;
   }

   public void accept(double time, List<Float> phases) {
      if (!Double.isFinite(time)
         || phases.size() != this.spec.hatches().size()
         || phases.stream().anyMatch(v -> v == null || !Float.isFinite(v) || v < 0.0F || v > 120.0F)) {
         throw new IllegalArgumentException("Crew timeline");
      } else if (this.samples.isEmpty() || !(time <= this.samples.getLast().time())) {
         this.samples.addLast(new Bmp2CrewHistory.Sample(time, List.copyOf(phases)));

         while (this.samples.size() > 32) {
            this.samples.removeFirst();
         }
      }
   }

   public double phase(int hatch, double time) {
      if (this.samples.isEmpty()) {
         return 0.0;
      } else {
         Bmp2CrewHistory.Sample a = this.samples.getFirst();
         if (time <= a.time()) {
            return a.phases().get(hatch).floatValue();
         } else {
            for (Bmp2CrewHistory.Sample b : this.samples) {
               if (b.time() >= time) {
                  double alpha = (time - a.time()) / (b.time() - a.time());
                  return a.phases().get(hatch).floatValue() + (b.phases().get(hatch) - a.phases().get(hatch)) * alpha;
               }

               a = b;
            }

            return a.phases().get(hatch).floatValue();
         }
      }
   }

   public Vec3 seat(int seat, double time) {
      return Bmp2Crew.seatAtPhase(this.spec, seat, this.phase(this.spec.seat(seat).hatch(), time));
   }

   public double lift(int seat, double time) {
      return Bmp2Crew.liftAtPhase(this.spec, seat, this.phase(this.spec.seat(seat).hatch(), time));
   }

   private record Sample(double time, List<Float> phases) {
   }
}
