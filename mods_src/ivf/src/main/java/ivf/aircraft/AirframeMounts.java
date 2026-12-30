package ivf.aircraft;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.List;

public interface AirframeMounts {
   PhysicsWorld world();

   BodyHandle carrier(Vec3 var1);

   Vec3 toWorld(Vec3 var1);

   List<BodyHandle> bodies();
}
