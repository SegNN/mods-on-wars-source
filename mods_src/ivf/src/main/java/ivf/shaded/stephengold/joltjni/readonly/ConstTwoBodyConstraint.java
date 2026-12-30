package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.Body;
import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.RVec3;
import java.nio.DoubleBuffer;

public interface ConstTwoBodyConstraint extends ConstConstraint {
   Body getBody1();

   void getBody1PivotLocation(DoubleBuffer var1);

   void getBody1PivotLocation(RVec3 var1);

   Body getBody2();

   void getBody2PivotLocation(DoubleBuffer var1);

   void getBody2PivotLocation(RVec3 var1);

   Mat44 getConstraintToBody1Matrix();

   Mat44 getConstraintToBody2Matrix();
}
