package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.ConstIndexedTriangle;
import ivf.shaded.stephengold.joltjni.readonly.ConstPlane;
import ivf.shaded.stephengold.joltjni.readonly.ConstTriangle;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertexList;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import java.nio.FloatBuffer;

public final class AaBox extends JoltPhysicsObject implements ConstAaBox {
   public AaBox() {
      long boxVa = createDefault();
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public AaBox(ConstAaBox original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public AaBox(float cx, float cy, float cz, float halfExtent) {
      long boxVa = createCubic(cx, cy, cz, halfExtent);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public AaBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      long boxVa = create(minX, minY, minZ, maxX, maxY, maxZ);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   AaBox(JoltPhysicsObject container, long boxVa) {
      super(container, boxVa);
   }

   AaBox(long boxVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(boxVa) : null;
      this.setVirtualAddress(boxVa, freeingAction);
   }

   public AaBox(RVec3Arg minimum, RVec3Arg maximum) {
      float minX = minimum.x();
      float minY = minimum.y();
      float minZ = minimum.z();
      float maxX = maximum.x();
      float maxY = maximum.y();
      float maxZ = maximum.z();
      long boxVa = create(minX, minY, minZ, maxX, maxY, maxZ);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public AaBox(Vec3Arg center, float halfExtent) {
      float cx = center.getX();
      float cy = center.getY();
      float cz = center.getZ();
      long boxVa = createCubic(cx, cy, cz, halfExtent);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public AaBox(Vec3Arg minimum, Vec3Arg maximum) {
      float minX = minimum.getX();
      float minY = minimum.getY();
      float minZ = minimum.getZ();
      float maxX = maximum.getX();
      float maxY = maximum.getY();
      float maxZ = maximum.getZ();
      long boxVa = create(minX, minY, minZ, maxX, maxY, maxZ);
      this.setVirtualAddress(boxVa, () -> free(boxVa));
   }

   public void encapsulate(ConstAaBox includeBox) {
      long boxVa = this.va();
      long includeBoxVa = includeBox.targetVa();
      encapsulateBox(boxVa, includeBoxVa);
   }

   public void encapsulate(ConstTriangle triangle) {
      long boxVa = this.va();
      long triangleVa = triangle.targetVa();
      encapsulateTriangle(boxVa, triangleVa);
   }

   public void encapsulate(Vec3Arg location) {
      long boxVa = this.va();
      float locX = location.getX();
      float locY = location.getY();
      float locZ = location.getZ();
      encapsulate(boxVa, locX, locY, locZ);
   }

   public void encapsulate(ConstVertexList vertices, ConstIndexedTriangle triangle) {
      long boxVa = this.va();
      long triangleVa = triangle.targetVa();
      int numVertices = vertices.size();
      FloatBuffer directBuffer = vertices.toDirectBuffer();
      encapsulatedTriangleFromVertices(boxVa, numVertices, directBuffer, triangleVa);
   }

   public void ensureMinimalEdgeLength(float minEdgeLength) {
      long boxVa = this.va();
      ensureMinimalEdgeLength(boxVa, minEdgeLength);
   }

   public void expandBy(Vec3Arg deltas) {
      long boxVa = this.va();
      float dx = deltas.getX();
      float dy = deltas.getY();
      float dz = deltas.getZ();
      expandBy(boxVa, dx, dy, dz);
   }

   public static AaBox sBiggest() {
      long boxVa = createBiggest();
      return new AaBox(boxVa, true);
   }

   public void set(ConstAaBox source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setEmpty() {
      long boxVa = this.va();
      setEmpty(boxVa);
   }

   public void setMax(Vec3Arg max) {
      long boxVa = this.va();
      float x = max.getX();
      float y = max.getY();
      float z = max.getZ();
      setMax(boxVa, x, y, z);
   }

   public void setMin(Vec3Arg min) {
      long boxVa = this.va();
      float x = min.getX();
      float y = min.getY();
      float z = min.getZ();
      setMin(boxVa, x, y, z);
   }

   public void translate(Vec3Arg offset) {
      long boxVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      translate(boxVa, x, y, z);
   }

   @Override
   public boolean contains(ConstAaBox other) {
      long boxVa = this.va();
      long otherBoxVa = other.targetVa();
      return containsAaBox(boxVa, otherBoxVa);
   }

   @Override
   public boolean contains(float x, float y, float z) {
      long boxVa = this.va();
      return contains(boxVa, x, y, z);
   }

   @Override
   public boolean contains(Vec3Arg point) {
      long boxVa = this.va();
      float x = point.getX();
      float y = point.getY();
      float z = point.getZ();
      return contains(boxVa, x, y, z);
   }

   @Override
   public Vec3 getCenter() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getCenter(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Vec3 getClosestPoint(float x, float y, float z) {
      Vec3 result = new Vec3();
      this.getClosestPoint(x, y, z, result);
      return result;
   }

   @Override
   public void getClosestPoint(float x, float y, float z, Vec3 storeResult) {
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      floatBuffer.put(0, x);
      floatBuffer.put(1, y);
      floatBuffer.put(2, z);
      long boxVa = this.va();
      getClosestPoint(boxVa, floatBuffer);
      storeResult.set(floatBuffer);
   }

   @Override
   public Vec3 getClosestPoint(Vec3Arg location) {
      long boxVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      location.copyTo(floatBuffer);
      getClosestPoint(boxVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public Vec3 getExtent() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getExtent(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getExtent(Vec3 storeResult) {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getExtent(boxVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getMax() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getMax(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getMax(Vec3 storeResult) {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getMax(boxVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getMin() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getMin(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getMin(Vec3 storeResult) {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getMin(boxVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getSize() {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSize(boxVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSize(Vec3 storeResult) {
      long boxVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSize(boxVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getSqDistanceTo(float x, float y, float z) {
      long boxVa = this.va();
      return getSqDistanceTo(boxVa, x, y, z);
   }

   @Override
   public float getSqDistanceTo(Vec3Arg point) {
      long boxVa = this.va();
      float px = point.getX();
      float py = point.getY();
      float pz = point.getZ();
      return getSqDistanceTo(boxVa, px, py, pz);
   }

   @Override
   public Vec3 getSupport(float x, float y, float z) {
      Vec3 result = new Vec3();
      this.getSupport(x, y, z, result);
      return result;
   }

   @Override
   public void getSupport(float x, float y, float z, Vec3 storeResult) {
      FloatBuffer tmpFloats = Temporaries.floatBuffer1.get();
      tmpFloats.put(0, x);
      tmpFloats.put(1, y);
      tmpFloats.put(2, z);
      long boxVa = this.va();
      getSupport(boxVa, tmpFloats);
      storeResult.set(tmpFloats);
   }

   @Override
   public Vec3 getSupport(Vec3Arg direction) {
      long boxVa = this.va();
      FloatBuffer tmpFloats = Temporaries.floatBuffer1.get();
      direction.copyTo(tmpFloats);
      getSupport(boxVa, tmpFloats);
      return new Vec3(tmpFloats);
   }

   @Override
   public void getSupport(Vec3Arg direction, Vec3 storeResult) {
      this.getSupport(direction.getX(), direction.getY(), direction.getZ(), storeResult);
   }

   @Override
   public float getSurfaceArea() {
      long boxVa = this.va();
      return getSurfaceArea(boxVa);
   }

   @Override
   public float getVolume() {
      long boxVa = this.va();
      return getVolume(boxVa);
   }

   @Override
   public boolean isEqual(ConstAaBox other) {
      long thisVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(thisVa, otherVa);
   }

   @Override
   public boolean isValid() {
      long boxVa = this.va();
      return isValid(boxVa);
   }

   @Override
   public boolean overlaps(ConstAaBox other) {
      long boxVa = this.va();
      long otherVa = other.targetVa();
      return overlapsAaBox(boxVa, otherVa);
   }

   @Override
   public boolean overlaps(ConstPlane plane) {
      long boxVa = this.va();
      float pc = plane.getConstant();
      float pnx = plane.getNormalX();
      float pny = plane.getNormalY();
      float pnz = plane.getNormalZ();
      return overlaps(boxVa, pc, pnx, pny, pnz);
   }

   @Override
   public boolean overlaps(float constant, float normalX, float normalY, float normalZ) {
      long boxVa = this.va();
      return overlaps(boxVa, constant, normalX, normalY, normalZ);
   }

   @Override
   public AaBox scaled(float x, float y, float z) {
      long boxVa = this.va();
      long resultVa = scaled(boxVa, x, y, z);
      return new AaBox(resultVa, true);
   }

   @Override
   public AaBox scaled(Vec3Arg factors) {
      long boxVa = this.va();
      float sx = factors.getX();
      float sy = factors.getY();
      float sz = factors.getZ();
      long resultVa = scaled(boxVa, sx, sy, sz);
      return new AaBox(resultVa, true);
   }

   @Override
   public AaBox transformed(Mat44Arg matrix) {
      long boxVa = this.va();
      long matrixVa = matrix.targetVa();
      long resultVa = transformed(boxVa, matrixVa);
      return new AaBox(resultVa, true);
   }

   private static native void assign(long var0, long var2);

   private static native boolean contains(long var0, float var2, float var3, float var4);

   private static native boolean containsAaBox(long var0, long var2);

   private static native long create(float var0, float var1, float var2, float var3, float var4, float var5);

   private static native long createBiggest();

   private static native long createCubic(float var0, float var1, float var2, float var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void encapsulate(long var0, float var2, float var3, float var4);

   private static native void encapsulateBox(long var0, long var2);

   private static native void encapsulateTriangle(long var0, long var2);

   private static native void encapsulatedTriangleFromVertices(long var0, int var2, FloatBuffer var3, long var4);

   private static native void ensureMinimalEdgeLength(long var0, float var2);

   private static native void expandBy(long var0, float var2, float var3, float var4);

   private static native void free(long var0);

   private static native void getCenter(long var0, FloatBuffer var2);

   private static native void getClosestPoint(long var0, FloatBuffer var2);

   private static native void getExtent(long var0, FloatBuffer var2);

   private static native void getMax(long var0, FloatBuffer var2);

   private static native void getMin(long var0, FloatBuffer var2);

   private static native void getSize(long var0, FloatBuffer var2);

   private static native float getSqDistanceTo(long var0, float var2, float var3, float var4);

   private static native float getSurfaceArea(long var0);

   private static native void getSupport(long var0, FloatBuffer var2);

   private static native float getVolume(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native boolean isValid(long var0);

   private static native boolean overlaps(long var0, float var2, float var3, float var4, float var5);

   private static native boolean overlapsAaBox(long var0, long var2);

   private static native long scaled(long var0, float var2, float var3, float var4);

   private static native void setEmpty(long var0);

   private static native void setMax(long var0, float var2, float var3, float var4);

   private static native void setMin(long var0, float var2, float var3, float var4);

   private static native long transformed(long var0, long var2);

   private static native void translate(long var0, float var2, float var3, float var4);
}
