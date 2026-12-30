package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterContact;
import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterVirtual;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;

public class CharacterContact extends CharacterContactKey implements ConstCharacterContact {
   private final PhysicsSystem system;

   public CharacterContact(long contactVa, boolean owner, PhysicsSystem system) {
      super(false);

      assert system != null;

      this.system = system;
      Runnable freeingAction = owner ? () -> free(contactVa) : null;
      this.setVirtualAddress(contactVa, freeingAction);
   }

   @Override
   public boolean getCanPushCharacter() {
      long contactVa = this.va();
      return getCanPushCharacter(contactVa);
   }

   @Override
   public ConstCharacterVirtual getCharacterB() {
      long contactVa = this.va();
      long characterVa = getCharacterB(contactVa);
      ConstCharacterVirtual result;
      if (characterVa == 0L) {
         result = null;
      } else {
         result = new CharacterVirtual(characterVa, this.system);
      }

      return result;
   }

   @Override
   public Vec3 getContactNormal() {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactNormal(contactVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getContactNormal(Vec3 storeResult) {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getContactNormal(contactVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public float getDistance() {
      long contactVa = this.va();
      return getDistance(contactVa);
   }

   @Override
   public float getFraction() {
      long contactVa = this.va();
      return getFraction(contactVa);
   }

   @Override
   public boolean getHadCollision() {
      long contactVa = this.va();
      return getHadCollision(contactVa);
   }

   @Override
   public boolean getIsBackFacingContact() {
      long contactVa = this.va();
      return getIsBackFacingContact(contactVa);
   }

   @Override
   public boolean getIsSensorB() {
      long contactVa = this.va();
      return getIsSensorB(contactVa);
   }

   @Override
   public Vec3 getLinearVelocity() {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(contactVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getLinearVelocity(Vec3 storeResult) {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getLinearVelocity(contactVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public EMotionType getMotionTypeB() {
      long contactVa = this.va();
      int ordinal = getMotionTypeB(contactVa);
      return EMotionType.values()[ordinal];
   }

   @Override
   public RVec3 getPosition() {
      long contactVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(contactVa, storeDoubles);
      return new RVec3(storeDoubles);
   }

   @Override
   public void getPosition(RVec3 storeResult) {
      long contactVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getPosition(contactVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public Vec3 getSurfaceNormal() {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSurfaceNormal(contactVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public void getSurfaceNormal(Vec3 storeResult) {
      long contactVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getSurfaceNormal(contactVa, storeFloats);
      storeResult.set(storeFloats);
   }

   @Override
   public long getUserData() {
      long contactVa = this.va();
      return getUserData(contactVa);
   }

   @Override
   public boolean getWasDiscarded() {
      long contactVa = this.va();
      return getWasDiscarded(contactVa);
   }

   private static native void free(long var0);

   private static native boolean getCanPushCharacter(long var0);

   private static native long getCharacterB(long var0);

   private static native void getContactNormal(long var0, FloatBuffer var2);

   private static native float getDistance(long var0);

   private static native float getFraction(long var0);

   private static native boolean getHadCollision(long var0);

   private static native boolean getIsBackFacingContact(long var0);

   private static native boolean getIsSensorB(long var0);

   private static native void getLinearVelocity(long var0, FloatBuffer var2);

   private static native int getMotionTypeB(long var0);

   private static native void getPosition(long var0, DoubleBuffer var2);

   private static native void getSurfaceNormal(long var0, FloatBuffer var2);

   private static native long getUserData(long var0);

   private static native boolean getWasDiscarded(long var0);
}
