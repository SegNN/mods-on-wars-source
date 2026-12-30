package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFace;

public class Face extends JoltPhysicsObject implements ConstFace {
   public Face() {
      long faceVa = createDefault();
      this.setVirtualAddress(faceVa, () -> free(faceVa));
   }

   public Face(ConstFace original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   Face(JoltPhysicsObject container, long faceVa) {
      super(container, faceVa);
   }

   public void set(ConstFace source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setMaterialIndex(int material) {
      long faceVa = this.va();
      setMaterialIndex(faceVa, material);
   }

   public void setVertex(int indexInFace, int indexInMesh) {
      assert indexInFace >= 0 && indexInFace < 3 : "indexInFace = " + indexInFace;

      long faceVa = this.va();
      setVertex(faceVa, indexInFace, indexInMesh);
   }

   @Override
   public int getMaterialIndex() {
      long faceVa = this.va();
      return getMaterialIndex(faceVa);
   }

   @Override
   public int getVertex(int indexInFace) {
      assert indexInFace >= 0 && indexInFace < 3 : "indexInFace = " + indexInFace;

      long faceVa = this.va();
      return getVertex(faceVa, indexInFace);
   }

   @Override
   public boolean isDegenerate() {
      long faceVa = this.va();
      return isDegenerate(faceVa);
   }

   @Override
   public String toString() {
      int v0 = this.getVertex(0);
      int v1 = this.getVertex(1);
      int v2 = this.getVertex(2);
      int mi = this.getMaterialIndex();
      return "Face{(" + v0 + " " + v1 + " " + v2 + ") " + mi + "}";
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native int getMaterialIndex(long var0);

   private static native int getVertex(long var0, int var2);

   private static native boolean isDegenerate(long var0);

   private static native void setMaterialIndex(long var0, int var2);

   private static native void setVertex(long var0, int var2, int var3);
}
