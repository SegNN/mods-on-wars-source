package ivf.aircraft.damage;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.world.PhysicsWorld;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WreckRest {
   public static final double EVERY = 3.0;
   public static final double MOVED = 0.06;
   private Map<String, BodyState> before = new HashMap<>();

   public void check(PhysicsWorld world, List<List<BodyHandle>> groups) {
      HashMap<String, BodyState> now = new HashMap<>();

      for (List<BodyHandle> group : groups) {
         boolean awake = false;
         boolean still = true;

         for (BodyHandle b : group) {
            if (world.frozen(b)) {
               still = false;
            } else {
               awake |= !world.sleeping(b);
               BodyState s = world.state(b);
               BodyState old = this.before.get(b.id());
               now.put(b.id(), s);
               if (old == null || s.position().subtract(old.position()).length() > 0.06) {
                  still = false;
               }
            }
         }

         if (awake && still) {
            world.sleep(group);
         }
      }

      this.before = now;
   }
}
