package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstVolume;

public class Volume extends JoltPhysicsObject implements ConstVolume {
   public Volume() {
      long volumeVa = createDefault();
      this.setVirtualAddress(volumeVa, () -> free(volumeVa));
   }

   public Volume(ConstVolume original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public void set(ConstVolume source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setCompliance(float compliance) {
      long volumeVa = this.va();
      setCompliance(volumeVa, compliance);
   }

   public void setSixRestVolume(float sixVolume) {
      long volumeVa = this.va();
      setSixRestVolume(volumeVa, sixVolume);
   }

   public void setVertex(int indexInVolume, int indexInMesh) {
      assert indexInVolume >= 0 && indexInVolume < 4 : "indexInVolume = " + indexInVolume;

      long volumeVa = this.va();
      setVertex(volumeVa, indexInVolume, indexInMesh);
   }

   @Override
   public float getCompliance() {
      long volumeVa = this.va();
      return getCompliance(volumeVa);
   }

   @Override
   public float getSixRestVolume() {
      long volumeVa = this.va();
      return getSixRestVolume(volumeVa);
   }

   @Override
   public int getVertex(int indexInVolume) {
      assert indexInVolume >= 0 && indexInVolume < 4 : "indexInVolume = " + indexInVolume;

      long volumeVa = this.va();
      return getVertex(volumeVa, indexInVolume);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getCompliance(long var0);

   private static native float getSixRestVolume(long var0);

   private static native int getVertex(long var0, int var2);

   private static native void setCompliance(long var0, float var2);

   private static native void setSixRestVolume(long var0, float var2);

   private static native void setVertex(long var0, int var2, int var3);
}
