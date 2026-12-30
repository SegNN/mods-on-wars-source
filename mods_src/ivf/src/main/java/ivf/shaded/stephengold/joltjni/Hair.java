package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstDrawSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSystem;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import java.nio.FloatBuffer;

public class Hair extends NonCopyable {
   public Hair(ConstHairSettings settings, RVec3Arg location, QuatArg orientation, int objectLayer) {
      long settingsVa = settings.targetVa();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      long hairVa = create(settingsVa, xx, yy, zz, qx, qy, qz, qw, objectLayer);
      Runnable freeingAction = () -> free(hairVa);
      this.setVirtualAddress(hairVa, freeingAction);
   }

   public void draw(ConstDrawSettings settings, DebugRenderer renderer) {
      long hairVa = this.va();
      long settingsVa = settings.targetVa();
      long rendererVa = renderer.va();
      draw(hairVa, settingsVa, rendererVa);
   }

   public ConstHairSettings getHairSettings() {
      long hairVa = this.va();
      long resultVa = getHairSettings(hairVa);
      ConstHairSettings result = new HairSettings(resultVa);
      return result;
   }

   public FloatBuffer getRenderPositions() {
      long hairVa = this.va();
      long settingsVa = getHairSettings(hairVa);
      int numFloats = 3 * HairSettings.countRenderVertices(settingsVa);
      FloatBuffer result = Jolt.newDirectFloatBuffer(numFloats);
      getRenderPositions(hairVa, result);
      return result;
   }

   public FloatBuffer getScalpVertices() {
      long hairVa = this.va();
      long settingsVa = getHairSettings(hairVa);
      int numFloats = 3 * HairSettings.countScalpVertices(settingsVa);
      FloatBuffer result = Jolt.newDirectFloatBuffer(numFloats);
      getScalpVertices(hairVa, result);
      return result;
   }

   public RMat44 getWorldTransform() {
      long hairVa = this.va();
      long resultVa = getWorldTransform(hairVa);
      return new RMat44(resultVa, true);
   }

   public Hair init(ComputeSystem computeSystem) {
      long hairVa = this.va();
      long systemVa = computeSystem.va();
      init(hairVa, systemVa);
      return this;
   }

   public Hair lockReadBackBuffers() {
      long hairVa = this.va();
      lockReadBackBuffers(hairVa);
      return this;
   }

   public Hair readBackGpuState(ComputeQueue queue) {
      long hairVa = this.va();
      long queueVa = queue.va();
      readBackGpuState(hairVa, queueVa);
      return this;
   }

   public void putRenderPositionsWorld(FloatBuffer storeFloats) {
      long hairVa = this.va();
      getRenderPositionsWorld(hairVa, storeFloats);
   }

   public Hair setPosition(RVec3Arg location) {
      long hairVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      setPosition(hairVa, xx, yy, zz);
      return this;
   }

   public Hair setRotation(QuatArg orientation) {
      long hairVa = this.va();
      float x = orientation.getX();
      float y = orientation.getY();
      float z = orientation.getZ();
      float w = orientation.getW();
      setRotation(hairVa, x, y, z, w);
      return this;
   }

   public Hair unlockReadBackBuffers() {
      long hairVa = this.va();
      unlockReadBackBuffers(hairVa);
      return this;
   }

   public Hair update(
      float deltaTime,
      Mat44Arg jointToHair,
      Mat44Array jointMatrices,
      ConstPhysicsSystem physicsSystem,
      HairShaders shaders,
      ComputeSystem computeSystem,
      ComputeQueue queue
   ) {
      long hairVa = this.va();
      long jointToHairVa = jointToHair.targetVa();
      long jointMatricesVa = jointMatrices == null ? 0L : jointMatrices.va();
      long physicsSystemVa = physicsSystem.targetVa();
      long shadersVa = shaders.va();
      long computeSystemVa = computeSystem.va();
      long queueVa = queue.va();
      update(hairVa, deltaTime, jointToHairVa, jointMatricesVa, physicsSystemVa, shadersVa, computeSystemVa, queueVa);
      return this;
   }

   private static native long create(long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, int var12);

   private static native void draw(long var0, long var2, long var4);

   private static native void free(long var0);

   private static native long getHairSettings(long var0);

   private static native void getRenderPositions(long var0, FloatBuffer var2);

   private static native void getRenderPositionsWorld(long var0, FloatBuffer var2);

   private static native void getScalpVertices(long var0, FloatBuffer var2);

   private static native long getWorldTransform(long var0);

   private static native void init(long var0, long var2);

   private static native void lockReadBackBuffers(long var0);

   private static native void readBackGpuState(long var0, long var2);

   private static native void setPosition(long var0, double var2, double var4, double var6);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void unlockReadBackBuffers(long var0);

   private static native void update(long var0, float var2, long var3, long var5, long var7, long var9, long var11, long var13);
}
