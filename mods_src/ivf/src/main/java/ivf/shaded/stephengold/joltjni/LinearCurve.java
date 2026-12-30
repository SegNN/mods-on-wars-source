package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstLinearCurve;

public class LinearCurve extends JoltPhysicsObject implements ConstLinearCurve {
   public LinearCurve() {
      long curveVa = createDefault();
      Runnable freeingAction = () -> free(curveVa);
      this.setVirtualAddress(curveVa, freeingAction);
   }

   public LinearCurve(ConstLinearCurve original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   LinearCurve(JoltPhysicsObject container, long curveVa) {
      super(container, curveVa);
   }

   public void addPoint(float x, float y) {
      long curveVa = this.va();
      addPoint(curveVa, x, y);
   }

   public void clear() {
      long curveVa = this.va();
      clear(curveVa);
   }

   public void restoreBinaryState(StreamIn stream) {
      long curveVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(curveVa, streamVa);
   }

   public void set(ConstLinearCurve source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void sort() {
      long curveVa = this.va();
      sort(curveVa);
   }

   @Override
   public int countPoints() {
      long curveVa = this.va();
      return countPoints(curveVa);
   }

   @Override
   public float getMaxX() {
      long curveVa = this.va();
      return getMaxX(curveVa);
   }

   @Override
   public float getMinX() {
      long curveVa = this.va();
      return getMinX(curveVa);
   }

   @Override
   public float getPointX(int pointIndex) {
      long curveVa = this.va();
      return getPointX(curveVa, pointIndex);
   }

   @Override
   public float getPointY(int pointIndex) {
      long curveVa = this.va();
      return getPointY(curveVa, pointIndex);
   }

   @Override
   public float getValue(float x) {
      long curveVa = this.va();
      return getValue(curveVa, x);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long curveVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(curveVa, streamVa);
   }

   private static native void addPoint(long var0, float var2, float var3);

   private static native void assign(long var0, long var2);

   private static native void clear(long var0);

   private static native int countPoints(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getMaxX(long var0);

   private static native float getMinX(long var0);

   private static native float getPointX(long var0, int var2);

   private static native float getPointY(long var0, int var2);

   private static native float getValue(long var0, float var2);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void sort(long var0);
}
