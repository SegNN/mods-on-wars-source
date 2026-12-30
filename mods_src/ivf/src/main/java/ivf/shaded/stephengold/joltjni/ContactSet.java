package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstCharacterContactKey;
import java.util.ArrayList;
import java.util.List;

public class ContactSet extends JoltPhysicsObject {
   public ContactSet() {
      long setVa = createDefault();
      this.setVirtualAddress(setVa, () -> free(setVa));
   }

   public ContactSet(ContactSet original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public int capacity() {
      long setVa = this.va();
      return capacity(setVa);
   }

   public boolean empty() {
      return this.size() == 0;
   }

   public void erase(int elementIndex) {
      this.erase(elementIndex, elementIndex + 1);
   }

   public void erase(int startIndex, int stopIndex) {
      long setVa = this.va();
      erase(setVa, startIndex, stopIndex);
   }

   public int find(ConstCharacterContactKey key) {
      long setVa = this.va();
      long keyVa = key.targetVa();
      return find(setVa, keyVa);
   }

   public CharacterContactKey get(int elementIndex) {
      long setVa = this.va();
      long keyVa = getElement(setVa, elementIndex);
      return new CharacterContactKey(keyVa, true);
   }

   public void pushBack(ConstCharacterContactKey key) {
      int numKeys = this.size();
      this.resize(numKeys + 1);
      this.set(numKeys, key);
   }

   public void resize(int numKeys) {
      long setVa = this.va();
      resize(setVa, numKeys);
   }

   public void set(int elementIndex, ConstCharacterContactKey key) {
      long setVa = this.va();
      long keyVa = key.targetVa();
      setElement(setVa, elementIndex, keyVa);
   }

   public int size() {
      long setVa = this.va();
      return size(setVa);
   }

   public List<CharacterContactKey> toList() {
      int numKeys = this.size();
      List<CharacterContactKey> result = new ArrayList<>(numKeys);

      for (int i = 0; i < numKeys; i++) {
         CharacterContactKey key = this.get(i);
         result.add(key);
      }

      return result;
   }

   private static native int capacity(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void erase(long var0, int var2, int var3);

   private static native int find(long var0, long var2);

   private static native void free(long var0);

   private static native long getElement(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setElement(long var0, int var2, long var3);

   private static native int size(long var0);
}
