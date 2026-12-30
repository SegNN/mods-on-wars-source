package ivf.physics.vehicle;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public final class SettleWatch {
   public static final double SECONDS = 3.0;
   public static final double TRAVEL = 0.05;
   public static final double TURN = Math.toRadians(1.5);
   private static final double PANEL_RATE = 0.02;
   private final double travel;
   private final double halfTurn;
   private Vec3 place;
   private Quat turn;
   private double seconds;

   public SettleWatch() {
      this(0.05, TURN);
   }

   public SettleWatch(double travel, double turn) {
      this.travel = travel;
      this.halfTurn = Math.cos(turn / 2.0);
   }

   public boolean due(PhysicsWorld world, BodyHandle hull, List<BodyHandle> panels, boolean parked) {
      if (parked && world.config().sleeping() && !world.sleeping(hull) && !world.frozen(hull)) {
         BodyState s = world.state(hull);
         if (this.place != null
            && !(s.position().subtract(this.place).length() > this.travel)
            && !(
               Math.abs(
                     this.turn.w() * s.rotation().w() + this.turn.x() * s.rotation().x() + this.turn.y() * s.rotation().y() + this.turn.z() * s.rotation().z()
                  )
                  < this.halfTurn
            )) {
            this.seconds = this.seconds + world.config().fixedStep();
            if (this.seconds < 3.0) {
               return false;
            } else {
               for (BodyHandle panel : panels) {
                  if (!world.welded(panel) && world.state(panel).angularVelocity().subtract(s.angularVelocity()).length() > 0.02) {
                     return false;
                  }
               }

               this.place = null;
               return true;
            }
         } else {
            this.place = s.position();
            this.turn = s.rotation();
            this.seconds = 0.0;
            return false;
         }
      } else {
         this.place = null;
         return false;
      }
   }
}
