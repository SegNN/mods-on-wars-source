package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstWheelSettings;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.FloatBuffer;

public abstract class WheelSettings extends SerializableObject implements ConstWheelSettings {
   WheelSettings() {
   }

   static WheelSettings newSettings(long settingsVa) {
      if (settingsVa == 0L) {
         return null;
      } else {
         long rttiVa = SerializableObject.getRtti(settingsVa);
         String typeName = Rtti.getName(rttiVa);
         WheelSettings result;
         switch (typeName) {
            case "WheelSettingsTV":
               result = new WheelSettingsTv(settingsVa);
               break;
            case "WheelSettingsWV":
               result = new WheelSettingsWv(settingsVa);
               break;
            default:
               throw new RuntimeException("typeName = " + typeName);
         }

         assert result instanceof SerializableObject;

         return result;
      }
   }

   public void restoreBinaryState(StreamIn stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      restoreBinaryState(settingsVa, streamVa);
   }

   public WheelSettings setEnableSuspensionForcePoint(boolean enable) {
      long settingsVa = this.va();
      setEnableSuspensionForcePoint(settingsVa, enable);
      return this;
   }

   public WheelSettings setPosition(float x, float y, float z) {
      long settingsVa = this.va();
      setPosition(settingsVa, x, y, z);
      return this;
   }

   public WheelSettings setPosition(Vec3Arg position) {
      long settingsVa = this.va();
      float x = position.getX();
      float y = position.getY();
      float z = position.getZ();
      setPosition(settingsVa, x, y, z);
      return this;
   }

   public WheelSettings setRadius(float radius) {
      long settingsVa = this.va();
      setRadius(settingsVa, radius);
      return this;
   }

   public WheelSettings setSteeringAxis(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setSteeringAxis(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setSteeringAxis(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setSteeringAxis(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setSuspensionDirection(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setSuspensionDirection(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setSuspensionDirection(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setSuspensionDirection(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setSuspensionForcePoint(float x, float y, float z) {
      long settingsVa = this.va();
      setSuspensionForcePoint(settingsVa, x, y, z);
      return this;
   }

   public WheelSettings setSuspensionForcePoint(Vec3Arg location) {
      long settingsVa = this.va();
      float x = location.getX();
      float y = location.getY();
      float z = location.getZ();
      setSuspensionForcePoint(settingsVa, x, y, z);
      return this;
   }

   public WheelSettings setSuspensionMaxLength(float length) {
      long settingsVa = this.va();
      setSuspensionMaxLength(settingsVa, length);
      return this;
   }

   public WheelSettings setSuspensionMinLength(float length) {
      long settingsVa = this.va();
      setSuspensionMinLength(settingsVa, length);
      return this;
   }

   public WheelSettings setSuspensionPreloadLength(float length) {
      long settingsVa = this.va();
      setSuspensionPreloadLength(settingsVa, length);
      return this;
   }

   public WheelSettings setWheelForward(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setWheelForward(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setWheelForward(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setWheelForward(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setWheelUp(float dx, float dy, float dz) {
      long settingsVa = this.va();
      setWheelUp(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setWheelUp(Vec3Arg direction) {
      long settingsVa = this.va();
      float dx = direction.getX();
      float dy = direction.getY();
      float dz = direction.getZ();
      setWheelUp(settingsVa, dx, dy, dz);
      return this;
   }

   public WheelSettings setWidth(float width) {
      long settingsVa = this.va();
      setWidth(settingsVa, width);
      return this;
   }

   @Override
   public boolean getEnableSuspensionForcePoint() {
      long settingsVa = this.va();
      return getEnableSuspensionForcePoint(settingsVa);
   }

   @Override
   public Vec3 getPosition() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getPosition(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getPosition(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getRadius() {
      long settingsVa = this.va();
      return getRadius(settingsVa);
   }

   @Override
   public Vec3 getSteeringAxis() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSteeringAxis(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSteeringAxis(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSteeringAxis(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getSuspensionDirection() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSuspensionDirection(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSuspensionDirection(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSuspensionDirection(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getSuspensionForcePoint() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSuspensionForcePoint(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSuspensionForcePoint(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSuspensionForcePoint(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getSuspensionMaxLength() {
      long settingsVa = this.va();
      return getSuspensionMaxLength(settingsVa);
   }

   @Override
   public float getSuspensionMinLength() {
      long settingsVa = this.va();
      return getSuspensionMinLength(settingsVa);
   }

   @Override
   public float getSuspensionPreloadLength() {
      long settingsVa = this.va();
      return getSuspensionPreloadLength(settingsVa);
   }

   public SpringSettings getSuspensionSpring() {
      long wheelSettingsVa = this.va();
      long springSettingsVa = getSuspensionSpring(wheelSettingsVa);
      return new SpringSettings(this, springSettingsVa);
   }

   @Override
   public Vec3 getWheelForward() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWheelForward(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWheelForward(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWheelForward(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public Vec3 getWheelUp() {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWheelUp(settingsVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getWheelUp(Vec3 storeResult) {
      long settingsVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getWheelUp(settingsVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getWidth() {
      long settingsVa = this.va();
      return getWidth(settingsVa);
   }

   @Override
   public void saveBinaryState(StreamOut stream) {
      long settingsVa = this.va();
      long streamVa = stream.va();
      saveBinaryState(settingsVa, streamVa);
   }

   @Override
   public abstract int getRefCount();

   @Override
   public abstract void setEmbedded();

   @Override
   public abstract Ref toRef();

   static native boolean getEnableSuspensionForcePoint(long var0);

   static native void getPosition(long var0, FloatBuffer var2);

   static native float getRadius(long var0);

   static native void getSteeringAxis(long var0, FloatBuffer var2);

   static native void getSuspensionDirection(long var0, FloatBuffer var2);

   static native void getSuspensionForcePoint(long var0, FloatBuffer var2);

   static native float getSuspensionMaxLength(long var0);

   static native float getSuspensionMinLength(long var0);

   static native float getSuspensionPreloadLength(long var0);

   static native long getSuspensionSpring(long var0);

   static native void getWheelForward(long var0, FloatBuffer var2);

   static native void getWheelUp(long var0, FloatBuffer var2);

   static native float getWidth(long var0);

   private static native void restoreBinaryState(long var0, long var2);

   static native void saveBinaryState(long var0, long var2);

   static native void setEnableSuspensionForcePoint(long var0, boolean var2);

   static native void setPosition(long var0, float var2, float var3, float var4);

   static native void setRadius(long var0, float var2);

   static native void setSteeringAxis(long var0, float var2, float var3, float var4);

   static native void setSuspensionDirection(long var0, float var2, float var3, float var4);

   static native void setSuspensionForcePoint(long var0, float var2, float var3, float var4);

   static native void setSuspensionMaxLength(long var0, float var2);

   static native void setSuspensionMinLength(long var0, float var2);

   static native void setSuspensionPreloadLength(long var0, float var2);

   static native void setWheelForward(long var0, float var2, float var3, float var4);

   static native void setWheelUp(long var0, float var2, float var3, float var4);

   static native void setWidth(long var0, float var2);
}
