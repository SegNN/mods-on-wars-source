package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstBroadPhaseLayerInterface;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsSettings;

public class BodyManager extends NonCopyable {
   private ConstBroadPhaseLayerInterface layerMap;

   public BodyManager() {
      long managerVa = createDefault();
      this.setVirtualAddress(managerVa, () -> free(managerVa));
   }

   public void activateBodies(int... idArray) {
      long managerVa = this.va();
      activateBodies(managerVa, idArray);
   }

   public boolean addBody(Body body) {
      long managerVa = this.va();
      long bodyVa = body.va();
      return addBody(managerVa, bodyVa);
   }

   public Body allocateBody(ConstBodyCreationSettings settings) {
      long managerVa = this.va();
      long settingsVa = settings.targetVa();
      long bodyVa = allocateBody(managerVa, settingsVa);
      return new Body(this, bodyVa);
   }

   public void deactivateBodies(int... idArray) {
      long managerVa = this.va();
      deactivateBodies(managerVa, idArray);
   }

   public void destroyBodies(int... idArray) {
      long managerVa = this.va();
      destroyBodies(managerVa, idArray);
   }

   public void draw(BodyManagerDrawSettings drawSettings, ConstPhysicsSettings physicsSettings, DebugRenderer renderer) {
      long managerVa = this.va();
      long drawSettingsVa = drawSettings.va();
      long physicsSettingsVa = physicsSettings.targetVa();
      long rendererVa = renderer.va();
      draw(managerVa, drawSettingsVa, physicsSettingsVa, rendererVa);
   }

   public BodyVector getBodies() {
      long managerVa = this.va();
      long vectorVa = getBodies(managerVa);
      return new BodyVector(this, vectorVa);
   }

   public Body getBody(int bodyId) {
      long managerVa = this.va();
      long resultVa = getBody(managerVa, bodyId);
      return new Body(this, resultVa);
   }

   public ConstBroadPhaseLayerInterface getBroadPhaseLayerInterface() {
      return this.layerMap;
   }

   public int getMaxBodies() {
      long managerVa = this.va();
      return getMaxBodies(managerVa);
   }

   public void init(int maxBodies, int numBodyMutexes, ConstBroadPhaseLayerInterface map) {
      this.layerMap = map;
      long managerVa = this.va();
      long mapVa = map.targetVa();
      init(managerVa, maxBodies, numBodyMutexes, mapVa);
   }

   private static native void activateBodies(long var0, int[] var2);

   private static native boolean addBody(long var0, long var2);

   private static native long allocateBody(long var0, long var2);

   private static native long createDefault();

   private static native void deactivateBodies(long var0, int[] var2);

   private static native void destroyBodies(long var0, int[] var2);

   private static native void draw(long var0, long var2, long var4, long var6);

   private static native void free(long var0);

   private static native long getBodies(long var0);

   private static native long getBody(long var0, int var2);

   private static native int getMaxBodies(long var0);

   private static native void init(long var0, int var2, int var3, long var4);
}
