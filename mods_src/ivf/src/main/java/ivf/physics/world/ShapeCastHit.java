package ivf.physics.world;

import ivf.physics.body.BodyHandle;
import ivf.physics.math.Vec3;

public record ShapeCastHit(BodyHandle body, String elementId, double fraction, Vec3 normal, Vec3 point, double penetrationDepth) {
}
