package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.BodyFilter;
import ivf.shaded.stephengold.joltjni.BroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.ObjectLayerFilter;

public interface ConstVehicleCollisionTester extends ConstJoltPhysicsObject {
   BodyFilter getBodyFilter();

   BroadPhaseLayerFilter getBroadPhaseLayerFilter();

   int getObjectLayer();

   ObjectLayerFilter getObjectLayerFilter();
}
