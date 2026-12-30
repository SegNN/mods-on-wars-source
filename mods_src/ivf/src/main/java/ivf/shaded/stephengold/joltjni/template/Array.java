package ivf.shaded.stephengold.joltjni.template;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;
import java.util.ArrayList;
import java.util.List;

public abstract class Array<T extends JoltPhysicsObject> extends JoltPhysicsObject {
   protected Array() {
   }

   protected Array(JoltPhysicsObject container, long virtualAddress) {
      super(container, virtualAddress);
   }

   public abstract int capacity();

   public void clear() {
      this.resize(0);
   }

   public boolean empty() {
      return this.size() == 0;
   }

   public void erase(int elementIndex) {
      this.erase(elementIndex, elementIndex + 1);
   }

   public abstract void erase(int var1, int var2);

   public abstract T get(int var1);

   public abstract void resize(int var1);

   public void pushBack(T object) {
      int numElements = this.size();
      this.resize(numElements + 1);
      this.set(numElements, object);
   }

   public abstract void set(int var1, T var2);

   public abstract int size();

   public List<T> toList() {
      int numElements = this.size();
      List<T> result = new ArrayList<>(numElements);

      for (int i = 0; i < numElements; i++) {
         T element = this.get(i);
         result.add(element);
      }

      return result;
   }
}
