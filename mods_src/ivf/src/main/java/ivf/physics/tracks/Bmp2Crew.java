package ivf.physics.tracks;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class Bmp2Crew {
   public static final List<Bmp2Crew.Hatch> HATCHES = List.of(
      hatch("driverhatch", false, new Vec3(0.60275, 2.25082, 2.91793), new Vec3(0.0, 120.0, 0.0), 10),
      hatch("hatc", true, new Vec3(-0.52089, 0.52325, -0.09239), new Vec3(100.0, 0.0, 0.0), 20),
      hatch("htch", true, new Vec3(0.63871, 0.52325, 0.06163), new Vec3(100.0, 0.0, 0.0), 20),
      hatch("commander_hatch", false, new Vec3(0.93992, 2.25146, 1.97831), new Vec3(90.0, 0.0, 0.0), 10),
      hatch("deshatch_l", false, new Vec3(0.14898, 2.25146, -2.42367), new Vec3(0.0, 0.0, 90.0), 10),
      hatch("deshatch_r", false, new Vec3(-0.14485, 2.25146, -2.42367), new Vec3(0.0, 0.0, -90.0), 10),
      hatch("backddoor_l", false, new Vec3(1.2387, 1.39185, -2.93819), new Vec3(0.0, -90.0, 12.5), 10),
      hatch("backddoor_r", false, new Vec3(-1.23614, 1.39185, -2.93819), new Vec3(0.0, 90.0, -12.5), 10),
      hatch("enginehatch_1", false, new Vec3(-0.39355, 2.19334, 2.91504), new Vec3(100.0, 0.0, 0.0), 10),
      hatch("hood", false, new Vec3(0.03304, 1.91113, 4.38), new Vec3(120.0, 0.0, 0.0), 10)
   );
   public static final double PLAYER_SCALE = 0.8;
   public static final double EYE_ABOVE_SEAT = 0.6960000000000003;
   public static final double SEATED_FEET = -0.6000000000000001;
   public static final int ANIMATION_TICKS = 50;
   public static final int MASK = (1 << HATCHES.size()) - 1;
   public static final int MAX_TICKS = 120;
   public static final int MAX_PHASE_TICKS = 120;
   private final TrackedSpec spec;
   private final int mask;
   private final float[] previous;
   private final float[] time;
   private int opened;

   public static Bmp2Crew.Hatch hatch(String mesh, boolean turret, Vec3 pivot, Vec3 degrees, int ticks) {
      return new Bmp2Crew.Hatch(mesh, turret, pivot, degrees.normalized(), Math.toRadians(degrees.length()), ticks);
   }

   private Bmp2Crew(TrackedSpec spec) {
      this.spec = spec;
      int n = spec.hatches().size();
      this.mask = (1 << n) - 1;
      this.previous = new float[n];
      this.time = new float[n];
   }

   public static Bmp2Crew create() {
      return new Bmp2Crew(TrackedSpec.BMP2);
   }

   public static Bmp2Crew create(TrackedSpec spec) {
      return new Bmp2Crew(spec);
   }

   public TrackedSpec spec() {
      return this.spec;
   }

   public int fullMask() {
      return this.mask;
   }

   public int mask() {
      return this.opened;
   }

   public boolean open(int hatch) {
      return (this.opened & 1 << hatch) != 0;
   }

   public void toggle(int hatch) {
      if (hatch >= 0 && hatch < this.time.length) {
         this.opened ^= 1 << hatch;
      }
   }

   public void tick() {
      this.tick(null);
   }

   public void tick(Collection<Integer> occupied) {
      for (int i = 0; i < this.time.length; i++) {
         this.previous[i] = this.time[i];
         int seat = this.spec.raisedSeat(i);
         boolean raised = seat >= 0 && (occupied == null || occupied.contains(seat));
         int limit = raised ? 50 : this.spec.hatches().get(i).ticks();
         this.time[i] = Math.max(0.0F, Math.min((float)limit, this.time[i]) + (this.open(i) ? 1 : -1));
         this.time[i] = Math.min((float)limit, this.time[i]);
      }
   }

   public List<Float> times() {
      ArrayList<Float> result = new ArrayList<>();

      for (float t : this.time) {
         result.add(t);
      }

      return List.copyOf(result);
   }

   public void restore(int mask, List<Float> values) {
      if ((mask & ~this.mask) == 0
         && values.size() == this.time.length
         && !values.stream().anyMatch(v -> v == null || !Float.isFinite(v) || v < 0.0F || v > 120.0F)) {
         this.opened = mask;

         for (int i = 0; i < this.time.length; i++) {
            this.previous[i] = this.time[i] = values.get(i);
         }
      } else {
         throw new IllegalArgumentException("Tracked hatch animation");
      }
   }

   private double time(int hatch, double alpha) {
      return this.previous[hatch] + (this.time[hatch] - this.previous[hatch]) * Math.max(0.0, Math.min(1.0, alpha));
   }

   private static double ease(double v) {
      v = Math.max(0.0, Math.min(1.0, v));
      return v * v * (3.0 - 2.0 * v);
   }

   public double lid(int hatch, double alpha) {
      return ease(this.time(hatch, alpha) / this.spec.hatches().get(hatch).ticks());
   }

   public double lift(int seat, double alpha) {
      TrackedSpec.Seat s = this.spec.seat(seat);
      return s.raised() ? ease((this.time(s.hatch(), alpha) - 20.0) / 30.0) : 0.0;
   }

   public double liftAt(int seat, double elapsedTicks) {
      TrackedSpec.Seat s = this.spec.seat(seat);
      return s.raised() ? ease((this.time[s.hatch()] + (this.open(s.hatch()) ? elapsedTicks : -elapsedTicks) - 20.0) / 30.0) : 0.0;
   }

   public Vec3 seatAt(int seat, double elapsedTicks) {
      return liftedSeat(this.spec, seat, this.liftAt(seat, elapsedTicks));
   }

   public Vec3 seat(int seat, double alpha) {
      return liftedSeat(this.spec, seat, this.lift(seat, alpha));
   }

   private static Vec3 liftedSeat(TrackedSpec spec, int seat, double lift) {
      TrackedSpec.Seat s = spec.seat(seat);
      return s.position().add(new Vec3(0.0, s.lift() * lift, s.shift() * lift));
   }

   public static double liftAtPhase(int seat, double phase) {
      return liftAtPhase(TrackedSpec.BMP2, seat, phase);
   }

   public static double liftAtPhase(TrackedSpec spec, int seat, double phase) {
      return spec.seat(seat).raised() ? ease((phase - 20.0) / 30.0) : 0.0;
   }

   public static Vec3 seatAtPhase(int seat, double phase) {
      return seatAtPhase(TrackedSpec.BMP2, seat, phase);
   }

   public static Vec3 seatAtPhase(TrackedSpec spec, int seat, double phase) {
      return liftedSeat(spec, seat, liftAtPhase(spec, seat, phase));
   }

   public static int seatHatch(int seat) {
      return TrackedSpec.BMP2.seat(seat).hatch();
   }

   public static double seatYaw(int seat) {
      return TrackedSpec.BMP2.seat(seat).yaw();
   }

   public static int index(String mesh) {
      return TrackedSpec.BMP2.hatchIndex(mesh);
   }

   public static boolean panel(String group, String element) {
      return TrackedSpec.BMP2.panel(group, element);
   }

   public record Hatch(String mesh, boolean turret, Vec3 pivot, Vec3 axis, double angle, int ticks) {
      public Hatch(String mesh, boolean turret, Vec3 pivot, Vec3 axis, double angle, int ticks) {
         if (ticks >= 1 && ticks <= 120) {
            this.mesh = mesh;
            this.turret = turret;
            this.pivot = pivot;
            this.axis = axis;
            this.angle = angle;
            this.ticks = ticks;
         } else {
            throw new IllegalArgumentException("Hatch ticks: " + mesh);
         }
      }
   }
}
