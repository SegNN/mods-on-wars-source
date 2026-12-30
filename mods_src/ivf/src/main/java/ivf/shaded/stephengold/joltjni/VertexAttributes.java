package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.ELraType;
import ivf.shaded.stephengold.joltjni.readonly.ConstVertexAttributes;

public class VertexAttributes extends JoltPhysicsObject implements ConstVertexAttributes {
   public VertexAttributes() {
      long attributesVa = createDefault();
      this.setVirtualAddress(attributesVa, () -> free(attributesVa));
   }

   public VertexAttributes(ConstVertexAttributes original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public VertexAttributes(float compliance, float shearCompliance, float bendCompliance) {
      this(compliance, shearCompliance, bendCompliance, ELraType.None);
   }

   public VertexAttributes(float compliance, float shearCompliance, float bendCompliance, ELraType lraType) {
      this(compliance, shearCompliance, bendCompliance, lraType, 1.0F);
   }

   public VertexAttributes(float compliance, float shearCompliance, float bendCompliance, ELraType lraType, float lraMultiplier) {
      int ordinal = lraType.ordinal();
      long attributesVa = createAttributes(compliance, shearCompliance, bendCompliance, ordinal, lraMultiplier);
      this.setVirtualAddress(attributesVa, () -> free(attributesVa));
   }

   public void set(ConstVertexAttributes source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public float setBendCompliance(float compliance) {
      long attributesVa = this.va();
      setBendCompliance(attributesVa, compliance);
      return compliance;
   }

   public float setCompliance(float compliance) {
      long attributesVa = this.va();
      setCompliance(attributesVa, compliance);
      return compliance;
   }

   public float setLraMaxDistanceMultiplier(float multiplier) {
      long attributesVa = this.va();
      setLraMaxDistanceMultiplier(attributesVa, multiplier);
      return multiplier;
   }

   public void setLraType(ELraType type) {
      long attributesVa = this.va();
      int ordinal = type.ordinal();
      setLraType(attributesVa, ordinal);
   }

   public float setShearCompliance(float compliance) {
      long attributesVa = this.va();
      setShearCompliance(attributesVa, compliance);
      return compliance;
   }

   @Override
   public float getBendCompliance() {
      long attributesVa = this.va();
      return getBendCompliance(attributesVa);
   }

   @Override
   public float getCompliance() {
      long attributesVa = this.va();
      return getCompliance(attributesVa);
   }

   @Override
   public float getLraMaxDistanceMultiplier() {
      long attributesVa = this.va();
      return getLraMaxDistanceMultiplier(attributesVa);
   }

   @Override
   public ELraType getLraType() {
      long attributesVa = this.va();
      int ordinal = getLraType(attributesVa);
      return ELraType.values()[ordinal];
   }

   @Override
   public float getShearCompliance() {
      long attributesVa = this.va();
      return getShearCompliance(attributesVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createAttributes(float var0, float var1, float var2, int var3, float var4);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getBendCompliance(long var0);

   private static native float getCompliance(long var0);

   private static native float getLraMaxDistanceMultiplier(long var0);

   private static native int getLraType(long var0);

   private static native float getShearCompliance(long var0);

   private static native void setBendCompliance(long var0, float var2);

   private static native void setCompliance(long var0, float var2);

   private static native void setLraMaxDistanceMultiplier(long var0, float var2);

   private static native void setLraType(long var0, int var2);

   private static native void setShearCompliance(long var0, float var2);
}
