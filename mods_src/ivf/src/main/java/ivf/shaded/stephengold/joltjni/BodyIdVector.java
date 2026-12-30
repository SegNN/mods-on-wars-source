package ivf.shaded.stephengold.joltjni;

import java.util.ArrayList;
import java.util.List;

public class BodyIdVector extends JoltPhysicsObject {
   public BodyIdVector() {
      long vectorVa = createDefault();
      this.setVirtualAddress(vectorVa, () -> free(vectorVa));
   }

   public BodyIdVector(BodyIdVector original) {
      long originalVa = original.va();
      long copyVa = createCopy(originalVa);
      this.setVirtualAddress(copyVa, () -> free(copyVa));
   }

   public int capacity() {
      long vectorVa = this.va();
      return capacity(vectorVa);
   }

   public BodyIdArray data() {
      long vectorVa = this.va();
      int length = size(vectorVa);
      long resultVa = data(vectorVa);
      return new BodyIdArray(this, resultVa, length);
   }

   public boolean empty() {
      return this.size() == 0;
   }

   public void erase(int elementIndex) {
      this.erase(elementIndex, elementIndex + 1);
   }

   public void erase(int startIndex, int stopIndex) {
      long vectorVa = this.va();
      erase(vectorVa, startIndex, stopIndex);
   }

   public int find(int id) {
      long vectorVa = this.va();
      int numIds = size(vectorVa);

      for (int i = 0; i < numIds; i++) {
         int id2 = getId(vectorVa, i);
         if (id == id2) {
            return i;
         }
      }

      return -1;
   }

   public int get(int elementIndex) {
      long vectorVa = this.va();
      return getId(vectorVa, elementIndex);
   }

   public boolean isEqual(BodyIdVector other) {
      long thisVa = this.va();
      long otherVa = other.va();
      return isEqual(thisVa, otherVa);
   }

   public void pushBack(int bodyId) {
      int numElements = this.size();
      this.resize(numElements + 1);
      this.set(numElements, bodyId);
   }

   public void reserve(int numIds) {
      long vectorVa = this.va();
      reserve(vectorVa, numIds);
   }

   public void resize(int numIds) {
      long vectorVa = this.va();
      resize(vectorVa, numIds);
   }

   public void set(int elementIndex, int bodyId) {
      long vectorVa = this.va();
      setId(vectorVa, elementIndex, bodyId);
   }

   public int size() {
      long vectorVa = this.va();
      return size(vectorVa);
   }

   public void sort() {
      long vectorVa = this.va();
      sort(vectorVa);
   }

   public List<Integer> toList() {
      int numElements = this.size();
      List<Integer> result = new ArrayList<>(numElements);

      for (int i = 0; i < numElements; i++) {
         int element = this.get(i);
         result.add(element);
      }

      return result;
   }

   private static native int capacity(long var0);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native long data(long var0);

   private static native void erase(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native int getId(long var0, int var2);

   private static native boolean isEqual(long var0, long var2);

   private static native void reserve(long var0, int var2);

   private static native void resize(long var0, int var2);

   private static native void setId(long var0, int var2, int var3);

   private static native int size(long var0);

   private static native void sort(long var0);
}
