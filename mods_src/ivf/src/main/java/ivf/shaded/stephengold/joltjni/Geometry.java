package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstAaBox;
import ivf.shaded.stephengold.joltjni.readonly.ConstLod;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.RefTarget;

public class Geometry extends JoltPhysicsObject implements RefTarget {
   public Geometry(ConstAaBox bounds) {
      long boundsVa = bounds.targetVa();
      long geometryVa = create(boundsVa);
      long refVa = toRef(geometryVa);
      Runnable freeingAction = () -> GeometryRef.free(refVa);
      this.setVirtualAddress(geometryVa, freeingAction);
   }

   public Geometry(Batch batch, ConstAaBox bounds) {
      long batchVa = batch.va();
      long boundsVa = bounds.targetVa();
      long geometryVa = createWithBatch(batchVa, boundsVa);
      long refVa = toRef(geometryVa);
      Runnable freeingAction = () -> GeometryRef.free(refVa);
      this.setVirtualAddress(geometryVa, freeingAction);
   }

   public int countLods() {
      long geometryVa = this.va();
      return countLods(geometryVa);
   }

   public ConstAaBox getBounds() {
      long geometryVa = this.va();
      long resultVa = getBounds(geometryVa);
      return new AaBox(this, resultVa);
   }

   public ConstLod getLod(int index) {
      long geometryVa = this.va();
      long resultVa = getLodFromIndex(geometryVa, index);
      return new Lod(this, resultVa);
   }

   public ConstLod getLod(Vec3Arg cameraPosition, ConstAaBox worldSpaceBounds, float lodScaleSq) {
      long geometryVa = this.va();
      float camX = cameraPosition.getX();
      float camY = cameraPosition.getY();
      float camZ = cameraPosition.getZ();
      long boundsVa = worldSpaceBounds.targetVa();
      long resultVa = getLodForCamera(geometryVa, camX, camY, camZ, boundsVa, lodScaleSq);
      return new Lod(this, resultVa);
   }

   public ConstLod[] getLods() {
      long geometryVa = this.va();
      int numLods = countLods(geometryVa);
      Lod[] result = new Lod[numLods];

      for (int index = 0; index < numLods; index++) {
         long levelVa = getLodFromIndex(geometryVa, index);
         result[index] = new Lod(this, levelVa);
      }

      return result;
   }

   @Override
   public int getRefCount() {
      long geometryVa = this.va();
      return getRefCount(geometryVa);
   }

   @Override
   public void setEmbedded() {
      long geometryVa = this.va();
      setEmbedded(geometryVa);
   }

   public GeometryRef toRef() {
      long geometryVa = this.va();
      long refVa = toRef(geometryVa);
      return new GeometryRef(refVa, this);
   }

   private static native int countLods(long var0);

   private static native long create(long var0);

   private static native long createWithBatch(long var0, long var2);

   private static native long getBounds(long var0);

   private static native long getLodFromIndex(long var0, int var2);

   private static native long getLodForCamera(long var0, float var2, float var3, float var4, long var5, float var7);

   private static native int getRefCount(long var0);

   private static native void setEmbedded(long var0);

   private static native long toRef(long var0);
}
