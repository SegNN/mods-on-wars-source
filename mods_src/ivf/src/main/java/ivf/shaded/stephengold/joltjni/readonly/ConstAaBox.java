package ivf.shaded.stephengold.joltjni.readonly;

import ivf.shaded.stephengold.joltjni.AaBox;
import ivf.shaded.stephengold.joltjni.Vec3;

public interface ConstAaBox extends ConstJoltPhysicsObject {
   boolean contains(ConstAaBox var1);

   boolean contains(float var1, float var2, float var3);

   boolean contains(Vec3Arg var1);

   Vec3 getCenter();

   Vec3 getClosestPoint(float var1, float var2, float var3);

   void getClosestPoint(float var1, float var2, float var3, Vec3 var4);

   Vec3 getClosestPoint(Vec3Arg var1);

   Vec3 getExtent();

   void getExtent(Vec3 var1);

   Vec3 getMax();

   void getMax(Vec3 var1);

   Vec3 getMin();

   void getMin(Vec3 var1);

   Vec3 getSize();

   void getSize(Vec3 var1);

   float getSqDistanceTo(float var1, float var2, float var3);

   float getSqDistanceTo(Vec3Arg var1);

   Vec3 getSupport(float var1, float var2, float var3);

   void getSupport(float var1, float var2, float var3, Vec3 var4);

   Vec3 getSupport(Vec3Arg var1);

   void getSupport(Vec3Arg var1, Vec3 var2);

   float getSurfaceArea();

   float getVolume();

   boolean isEqual(ConstAaBox var1);

   boolean isValid();

   boolean overlaps(ConstAaBox var1);

   boolean overlaps(ConstPlane var1);

   boolean overlaps(float var1, float var2, float var3, float var4);

   AaBox scaled(float var1, float var2, float var3);

   AaBox scaled(Vec3Arg var1);

   AaBox transformed(Mat44Arg var1);
}
