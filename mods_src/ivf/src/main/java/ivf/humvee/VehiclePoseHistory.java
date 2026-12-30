package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.world.WorldSnapshot;
import java.util.List;
import java.util.Map;

public final class VehiclePoseHistory {
   private VehiclePoseHistory() {
   }

   public static boolean detailed(List<WorldSnapshot> history, Map<String, BodyState> endpoint, String rootId) {
      BodyState previous = null;

      for (WorldSnapshot frame : history) {
         BodyState root = frame.bodies().get(rootId);
         if (rapid(root) || changed(previous, root)) {
            return true;
         }

         previous = root;
      }

      BodyState root = endpoint.get(rootId);
      return rapid(root) || changed(previous, root);
   }

   private static boolean rapid(BodyState root) {
      return root != null && (Math.abs(root.linearVelocity().y()) > 1.0 || root.angularVelocity().length() > 0.8);
   }

   private static boolean changed(BodyState a, BodyState b) {
      return a != null
         && b != null
         && (a.linearVelocity().subtract(b.linearVelocity()).length() > 0.5 || a.angularVelocity().subtract(b.angularVelocity()).length() > 0.5);
   }
}
