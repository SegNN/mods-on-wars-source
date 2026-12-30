package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;

public interface ConstCharacterVirtualSettings extends ConstCharacterBaseSettings {
   EBackFaceMode getBackFaceMode();

   float getCharacterPadding();

   float getCollisionTolerance();

   float getHitReductionCosMaxAngle();

   int getInnerBodyLayer();

   ConstShape getInnerBodyShape();

   float getMass();

   int getMaxCollisionIterations();

   int getMaxConstraintIterations();

   int getMaxNumHits();

   float getMaxStrength();

   float getMinTimeRemaining();

   float getPenetrationRecoverySpeed();

   float getPredictiveContactDistance();

   Vec3 getShapeOffset();
}
