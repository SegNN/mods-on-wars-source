package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterContactKey;

public class CharacterContactKey extends JoltPhysicsObject implements ConstCharacterContactKey {
   public CharacterContactKey() {
      long keyVa = createDefault();
      Runnable freeingAction = () -> free(keyVa);
      this.setVirtualAddress(keyVa, freeingAction);
   }

   CharacterContactKey(boolean dummy) {
   }

   public CharacterContactKey(char idType, int bodyOrCharacterId, int subShapeId) {
      long keyVa = createKey(idType, bodyOrCharacterId, subShapeId);
      Runnable freeingAction = () -> free(keyVa);
      this.setVirtualAddress(keyVa, freeingAction);
   }

   public CharacterContactKey(ConstCharacterContactKey original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   CharacterContactKey(long keyVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(keyVa) : null;
      this.setVirtualAddress(keyVa, freeingAction);
   }

   public void restoreState(StateRecorder recorder) {
      long keyVa = this.va();
      long recorderVa = recorder.va();
      restoreState(keyVa, recorderVa);
   }

   public void set(ConstCharacterContactKey source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   @Override
   public int getBodyB() {
      long keyVa = this.va();
      return getBodyB(keyVa);
   }

   @Override
   public int getCharacterIdB() {
      long keyVa = this.va();
      return getCharacterIdB(keyVa);
   }

   @Override
   public int getSubShapeIdB() {
      long contactVa = this.va();
      return getSubShapeIdB(contactVa);
   }

   @Override
   public boolean isEqual(ConstCharacterContactKey other) {
      long keyVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(keyVa, otherVa);
   }

   @Override
   public boolean isNotEqual(ConstCharacterContactKey other) {
      return !this.isEqual(other);
   }

   @Override
   public void saveState(StateRecorder recorder) {
      long keyVa = this.va();
      long recorderVa = recorder.va();
      saveState(keyVa, recorderVa);
   }

   @Override
   public String toString() {
      return String.format("CharacterContactKey(body=%08x character=%08x subShape=%08x", this.getBodyB(), this.getCharacterIdB(), this.getSubShapeIdB());
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long createKey(char var0, int var1, int var2);

   private static native void free(long var0);

   private static native int getBodyB(long var0);

   private static native int getCharacterIdB(long var0);

   private static native int getSubShapeIdB(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native void restoreState(long var0, long var2);

   private static native void saveState(long var0, long var2);
}
