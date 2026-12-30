package ivf.shaded.stephengold.joltjni;

import java.util.ArrayList;
import java.util.List;

public class ContactListenerList extends ContactListener {
   private static final List<ContactListener> sublisteners = new ArrayList<>(8);

   public ContactListenerList() {
      long listVa = createDefault();
      this.setVirtualAddress(listVa, () -> free(listVa));
   }

   public synchronized void clear() {
      int size = this.size();
      sublisteners.clear();
      long listVa = this.va();
      erase(listVa, 0, size);
   }

   public synchronized boolean empty() {
      return sublisteners.isEmpty();
   }

   public synchronized ContactListener get(int index) {
      return sublisteners.get(index);
   }

   public synchronized void pushBack(ContactListener listener) {
      sublisteners.add(listener);
      long listVa = this.va();
      long listenerVa = listener.va();
      pushBack(listVa, listenerVa);
   }

   public synchronized void remove(ContactListener listener) {
      int oldSize = sublisteners.size();
      long listVa = this.va();

      for (int i = oldSize - 1; i >= 0; i--) {
         ContactListener current = sublisteners.get(i);
         if (current.equals(listener)) {
            sublisteners.remove(i);
            erase(listVa, i, i + 1);
         }
      }
   }

   public synchronized int size() {
      return sublisteners.size();
   }

   public synchronized List<ContactListener> toList() {
      int size = sublisteners.size();
      List<ContactListener> result = new ArrayList<>(size);
      result.addAll(sublisteners);
      return result;
   }

   private static native long createDefault();

   private static native void erase(long var0, int var2, int var3);

   private static native void free(long var0);

   private static native void pushBack(long var0, long var2);
}
