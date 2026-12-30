package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCollisionGroup;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodySharedSettings;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RVec3Arg;
import ivf.shaded.stephengold.joltjni.streamutils.GroupFilterToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToGroupFilterMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToMaterialMap;
import ivf.shaded.stephengold.joltjni.streamutils.IdToSharedSettingsMap;
import ivf.shaded.stephengold.joltjni.streamutils.MaterialToIdMap;
import ivf.shaded.stephengold.joltjni.streamutils.SharedSettingsToIdMap;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class SoftBodyCreationSettings extends JoltPhysicsObject implements ConstSoftBodyCreationSettings {
   public SoftBodyCreationSettings() {
      long bodySettingsVa = createDefault();
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   public SoftBodyCreationSettings(ConstSoftBodyCreationSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public SoftBodyCreationSettings(ConstSoftBodySharedSettings settings, RVec3Arg location, QuatArg orientation, int objectLayer) {
      long sharedSettingsVa = settings.targetVa();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      long bodySettingsVa = createFromSharedSettings(sharedSettingsVa, xx, yy, zz, qx, qy, qz, qw, objectLayer);
      this.setVirtualAddress(bodySettingsVa, () -> free(bodySettingsVa));
   }

   SoftBodyCreationSettings(JoltPhysicsObject container, long bodySettingsVa) {
      super(container, bodySettingsVa);
   }

   SoftBodyCreationSettings(long bodySettingsVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(bodySettingsVa) : null;
      this.setVirtualAddress(bodySettingsVa, freeingAction);
   }

   public void restoreBinaryState(StreamIn stream) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(bodySettingsVa, streamVa);
   }

   public SoftBodyCreationSettings set(ConstSoftBodyCreationSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
      return this;
   }

   public SoftBodyCreationSettings setAllowSleeping(boolean allow) {
      long bodySettingsVa = this.va();
      setAllowSleeping(bodySettingsVa, allow);
      return this;
   }

   public SoftBodyCreationSettings setCollisionGroup(ConstCollisionGroup group) {
      long bodySettingsVa = this.va();
      long groupVa = group.targetVa();
      setCollisionGroup(bodySettingsVa, groupVa);
      return this;
   }

   public SoftBodyCreationSettings setFacesDoubleSided(boolean enable) {
      long bodySettingsVa = this.va();
      setFacesDoubleSided(bodySettingsVa, enable);
      return this;
   }

   public SoftBodyCreationSettings setFriction(float friction) {
      long bodySettingsVa = this.va();
      setFriction(bodySettingsVa, friction);
      return this;
   }

   public SoftBodyCreationSettings setGravityFactor(float factor) {
      long bodySettingsVa = this.va();
      setGravityFactor(bodySettingsVa, factor);
      return this;
   }

   public SoftBodyCreationSettings setLinearDamping(float damping) {
      long bodySettingsVa = this.va();
      setLinearDamping(bodySettingsVa, damping);
      return this;
   }

   public SoftBodyCreationSettings setMakeRotationIdentity(boolean enable) {
      long bodySettingsVa = this.va();
      setMakeRotationIdentity(bodySettingsVa, enable);
      return this;
   }

   public SoftBodyCreationSettings setMaxLinearVelocity(float maxSpeed) {
      long bodySettingsVa = this.va();
      setMaxLinearVelocity(bodySettingsVa, maxSpeed);
      return this;
   }

   public SoftBodyCreationSettings setNumIterations(int numIterations) {
      long bodySettingsVa = this.va();
      setNumIterations(bodySettingsVa, numIterations);
      return this;
   }

   public SoftBodyCreationSettings setObjectLayer(int objLayer) {
      assert objLayer >= 0 && objLayer < 65536 : "objLayer = " + objLayer;

      long bodySettingsVa = this.va();
      setObjectLayer(bodySettingsVa, objLayer);
      return this;
   }

   public SoftBodyCreationSettings setPosition(double xx, double yy, double zz) {
      long bodySettingsVa = this.va();
      setPosition(bodySettingsVa, xx, yy, zz);
      return this;
   }

   public SoftBodyCreationSettings setPosition(RVec3Arg location) {
      long bodySettingsVa = this.va();
      double xx = location.xx();
      double yy = location.yy();
      double zz = location.zz();
      setPosition(bodySettingsVa, xx, yy, zz);
      return this;
   }

   public SoftBodyCreationSettings setPressure(float pressure) {
      long bodySettingsVa = this.va();
      setPressure(bodySettingsVa, pressure);
      return this;
   }

   public SoftBodyCreationSettings setRestitution(float restitution) {
      long bodySettingsVa = this.va();
      setRestitution(bodySettingsVa, restitution);
      return this;
   }

   public SoftBodyCreationSettings setRotation(QuatArg orientation) {
      long bodySettingsVa = this.va();
      float qw = orientation.getW();
      float qx = orientation.getX();
      float qy = orientation.getY();
      float qz = orientation.getZ();
      setRotation(bodySettingsVa, qx, qy, qz, qw);
      return this;
   }

   public SoftBodyCreationSettings setSettings(ConstSoftBodySharedSettings sharedSettings) {
      long bodySettingsVa = this.va();
      long sharedSettingsVa = sharedSettings.targetVa();
      setSettings(bodySettingsVa, sharedSettingsVa);
      return this;
   }

   public SoftBodyCreationSettings setUpdatePosition(boolean enable) {
      long bodySettingsVa = this.va();
      setUpdatePosition(bodySettingsVa, enable);
      return this;
   }

   public SoftBodyCreationSettings setUserData(long value) {
      long bodySettingsVa = this.va();
      setUserData(bodySettingsVa, value);
      return this;
   }

   public SoftBodyCreationSettings setVertexRadius(float radius) {
      long settingsVa = this.va();
      setVertexRadius(settingsVa, radius);
      return this;
   }

   public static SbcsResult sRestoreWithChildren(StreamIn stream, IdToSharedSettingsMap settingsMap, IdToMaterialMap materialMap, IdToGroupFilterMap filterMap) {
      long streamVa = stream.va();
      long settingsMapVa = settingsMap.va();
      long materialMapVa = materialMap.va();
      long filterMapVa = filterMap.va();
      long resultVa = sRestoreWithChildren(streamVa, settingsMapVa, materialMapVa, filterMapVa);
      return new SbcsResult(resultVa, true);
   }

   @Override
   public boolean getAllowSleeping() {
      long bodySettingsVa = this.va();
      return getAllowSleeping(bodySettingsVa);
   }

   public CollisionGroup getCollisionGroup() {
      long bodySettingsVa = this.va();
      long resultVa = getCollisionGroup(bodySettingsVa);
      return new CollisionGroup(this, resultVa);
   }

   @Override
   public boolean getFacesDoubleSided() {
      long bodySettingsVa = this.va();
      return getFacesDoubleSided(bodySettingsVa);
   }

   @Override
   public float getFriction() {
      long bodySettingsVa = this.va();
      return getFriction(bodySettingsVa);
   }

   @Override
   public float getGravityFactor() {
      long bodySettingsVa = this.va();
      return getGravityFactor(bodySettingsVa);
   }

   @Override
   public float getLinearDamping() {
      long bodySettingsVa = this.va();
      return getLinearDamping(bodySettingsVa);
   }

   @Override
   public boolean getMakeRotationIdentity() {
      long bodySettingsVa = this.va();
      return getMakeRotationIdentity(bodySettingsVa);
   }

   @Override
   public float getMaxLinearVelocity() {
      long bodySettingsVa = this.va();
      return getMaxLinearVelocity(bodySettingsVa);
   }

   @Override
   public int getNumIterations() {
      long bodySettingsVa = this.va();
      return getNumIterations(bodySettingsVa);
   }

   @Override
   public int getObjectLayer() {
      long bodySettingsVa = this.va();
      return getObjectLayer(bodySettingsVa);
   }

   @Override
   public RVec3 getPosition() {
      long bodySettingsVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(bodySettingsVa, storeDoubles);
      RVec3 result = new RVec3(storeDoubles);

      assert result.isFinite() : "result = " + result;

      return result;
   }

   @Override
   public float getPressure() {
      long bodySettingsVa = this.va();
      return getPressure(bodySettingsVa);
   }

   @Override
   public float getRestitution() {
      long bodySettingsVa = this.va();
      return getRestitution(bodySettingsVa);
   }

   @Override
   public Quat getRotation() {
      long bodySettingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getRotation(bodySettingsVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public ConstSoftBodySharedSettings getSettings() {
      long bodySettingsVa = this.va();
      long sharedSettingsVa = getSettings(bodySettingsVa);
      ConstSoftBodySharedSettings result;
      if (sharedSettingsVa == 0L) {
         result = null;
      } else {
         result = new SoftBodySharedSettings(sharedSettingsVa);
      }

      return result;
   }

   @Override
   public boolean getUpdatePosition() {
      long bodySettingsVa = this.va();
      return getUpdatePosition(bodySettingsVa);
   }

   @Override
   public long getUserData() {
      long bodySettingsVa = this.va();
      return getUserData(bodySettingsVa);
   }

   @Override
   public float getVertexRadius() {
      long bodySettingsVa = this.va();
      return getVertexRadius(bodySettingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(bodySettingsVa, streamVa);
   }

   @Override
   public void saveWithChildren(StreamOut stream, SharedSettingsToIdMap sbssMap, MaterialToIdMap materialMap, GroupFilterToIdMap filterMap) {
      long bodySettingsVa = this.va();
      long streamVa = stream.va();
      long sbssMapVa = sbssMap == null ? 0L : sbssMap.va();
      long materialMapVa = materialMap == null ? 0L : materialMap.va();
      long filterMapVa = filterMap == null ? 0L : filterMap.va();
      saveWithChildren(bodySettingsVa, streamVa, sbssMapVa, materialMapVa, filterMapVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createFromSharedSettings(
      long var0, double var2, double var4, double var6, float var8, float var9, float var10, float var11, int var12
   );

   private static native void free(long var0);

   private static native boolean getAllowSleeping(long var0);

   private static native long getCollisionGroup(long var0);

   private static native boolean getFacesDoubleSided(long var0);

   private static native float getFriction(long var0);

   private static native float getGravityFactor(long var0);

   private static native float getLinearDamping(long var0);

   private static native boolean getMakeRotationIdentity(long var0);

   private static native float getMaxLinearVelocity(long var0);

   private static native int getNumIterations(long var0);

   private static native int getObjectLayer(long var0);

   private static native void getPosition(long var0, DoubleBuffer var2);

   private static native float getPressure(long var0);

   private static native float getRestitution(long var0);

   private static native void getRotation(long var0, FloatBuffer var2);

   private static native long getSettings(long var0);

   private static native boolean getUpdatePosition(long var0);

   private static native long getUserData(long var0);

   static native float getVertexRadius(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   private static native void saveBinaryState(long var0, long var2);

   private static native void saveWithChildren(long var0, long var2, long var4, long var6, long var8);

   private static native void setAllowSleeping(long var0, boolean var2);

   private static native void setCollisionGroup(long var0, long var2);

   private static native void setFacesDoubleSided(long var0, boolean var2);

   private static native void setFriction(long var0, float var2);

   private static native void setGravityFactor(long var0, float var2);

   private static native void setLinearDamping(long var0, float var2);

   private static native void setMakeRotationIdentity(long var0, boolean var2);

   private static native void setMaxLinearVelocity(long var0, float var2);

   private static native void setNumIterations(long var0, int var2);

   private static native void setObjectLayer(long var0, int var2);

   private static native void setPosition(long var0, double var2, double var4, double var6);

   private static native void setPressure(long var0, float var2);

   private static native void setRestitution(long var0, float var2);

   private static native void setRotation(long var0, float var2, float var3, float var4, float var5);

   private static native void setSettings(long var0, long var2);

   private static native void setUpdatePosition(long var0, boolean var2);

   private static native void setUserData(long var0, long var2);

   static native void setVertexRadius(long var0, float var2);

   private static native long sRestoreWithChildren(long var0, long var2, long var4, long var6);
}
