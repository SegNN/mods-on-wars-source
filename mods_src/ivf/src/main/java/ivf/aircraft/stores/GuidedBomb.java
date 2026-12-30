package ivf.aircraft.stores;

import ivf.physics.body.BodyHandle;
import ivf.physics.world.PhysicsWorld;

public final class GuidedBomb implements PhysicsWorld.SliceHook, AutoCloseable {
   public static final double MAX_TURN = 0.35;
   public static final double MAX_ACCELERATION = 20.0;
   public static final double GAIN = 1.5;
   private final PhysicsWorld world;
   private final BodyHandle body;
   private final double mass;
   private final double[] motion = new double[16];
   private volatile boolean tracking;
   private volatile double tx;
   private volatile double ty;
   private volatile double tz;
   private boolean closed;

   public GuidedBomb(ReleasedStore store) {
      this.world = store.world();
      this.body = store.body();
      this.mass = store.mass();
      this.world.addSliceHook(this);
   }

   public void target(double x, double y, double z) {
      this.tx = x;
      this.ty = y;
      this.tz = z;
      this.tracking = true;
   }

   public void lose() {
      this.tracking = false;
   }

   public boolean tracking() {
      return this.tracking;
   }

   @Override
   public void beforeUpdate(PhysicsWorld w, double dt) {
      if (!this.closed && this.tracking) {
         w.readMotion(this.body, this.motion);
         double cx = this.motion[7];
         double cy = this.motion[8];
         double cz = this.motion[9];
         double vx = this.motion[10];
         double vy = this.motion[11];
         double vz = this.motion[12];
         double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
         if (!(speed < 5.0)) {
            double lx = this.tx - cx;
            double ly = this.ty - cy;
            double lz = this.tz - cz;
            double range = Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (!(range < 1.0)) {
               double ux = vx / speed;
               double uy = vy / speed;
               double uz = vz / speed;
               lx /= range;
               ly /= range;
               lz /= range;
               double along = ux * lx + uy * ly + uz * lz;
               double px = lx - along * ux;
               double py = ly - along * uy;
               double pz = lz - along * uz;
               double across = Math.sqrt(px * px + py * py + pz * pz);
               if (!(across < 1.0E-6)) {
                  double angle = Math.atan2(across, along);
                  double rate = Math.min(0.35, 1.5 * angle);
                  double accel = Math.min(20.0, rate * speed);
                  double f = this.mass * accel / across;
                  w.forceInSlice(this.body, f * px, f * py, f * pz, cx, cy, cz);
               }
            }
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.world.removeSliceHook(this);
      }
   }
}
