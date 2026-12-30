package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;

public class PathConstraintPathHermite extends PathConstraintPath {
   public PathConstraintPathHermite() {
      long pathVa = createDefault();
      this.setVirtualAddressAsCoOwner(pathVa);
   }

   PathConstraintPathHermite(long pathVa) {
      this.setVirtualAddressAsCoOwner(pathVa);
   }

   public void addPoint(Vec3Arg location, Vec3Arg tangent, Vec3Arg normal) {
      long pathVa = this.va();
      float locX = location.getX();
      float locY = location.getY();
      float locZ = location.getZ();
      float tanX = tangent.getX();
      float tanY = tangent.getY();
      float tanZ = tangent.getZ();
      float nx = normal.getX();
      float ny = normal.getY();
      float nz = normal.getZ();
      addPoint(pathVa, locX, locY, locZ, tanX, tanY, tanZ, nx, ny, nz);
   }

   static native void addPoint(long var0, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10);

   static native long createDefault();
}
