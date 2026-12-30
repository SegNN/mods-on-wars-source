package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstGradient;

public class Gradient extends JoltPhysicsObject implements ConstGradient {
   public Gradient() {
      long gradientVa = createDefault();
      Runnable freeingAction = () -> free(gradientVa);
      this.setVirtualAddress(gradientVa, freeingAction);
   }

   public Gradient(ConstGradient original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   Gradient(JoltPhysicsObject container, long gradientVa) {
      super(container, gradientVa);
   }

   public Gradient(float min, float max) {
      this(min, max, 0.0F);
   }

   public Gradient(float min, float max, float minFraction) {
      this(min, max, minFraction, 1.0F);
   }

   public Gradient(float min, float max, float minFraction, float maxFraction) {
      long gradientVa = create(min, max, minFraction, maxFraction);
      Runnable freeingAction = () -> free(gradientVa);
      this.setVirtualAddress(gradientVa, freeingAction);
   }

   public void restoreBinaryState(StreamIn stream) {
      long gradientVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(gradientVa, streamVa);
   }

   public void set(ConstGradient source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public Gradient setMax(float max) {
      long gradientVa = this.va();
      setMax(gradientVa, max);
      return this;
   }

   public Gradient setMaxFraction(float fraction) {
      long gradientVa = this.va();
      setMaxFraction(gradientVa, fraction);
      return this;
   }

   public Gradient setMin(float min) {
      long gradientVa = this.va();
      setMin(gradientVa, min);
      return this;
   }

   public Gradient setMinFraction(float fraction) {
      long gradientVa = this.va();
      setMinFraction(gradientVa, fraction);
      return this;
   }

   @Override
   public float getMax() {
      long gradientVa = this.va();
      return getMax(gradientVa);
   }

   @Override
   public float getMaxFraction() {
      long gradientVa = this.va();
      return getMaxFraction(gradientVa);
   }

   @Override
   public float getMin() {
      long gradientVa = this.va();
      return getMin(gradientVa);
   }

   @Override
   public float getMinFraction() {
      long gradientVa = this.va();
      return getMinFraction(gradientVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long gradientVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(gradientVa, streamVa);
   }

   private static native void assign(long var0, long var2);

   private static native long create(float var0, float var1, float var2, float var3);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getMax(long var0);

   private static native float getMaxFraction(long var0);

   private static native float getMin(long var0);

   private static native float getMinFraction(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void setMax(long var0, float var2);

   private static native void setMaxFraction(long var0, float var2);

   private static native void setMin(long var0, float var2);

   private static native void setMinFraction(long var0, float var2);
}
