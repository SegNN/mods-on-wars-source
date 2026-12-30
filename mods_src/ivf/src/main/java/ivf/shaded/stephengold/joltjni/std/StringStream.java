package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public class StringStream extends JoltPhysicsObject {
   public StringStream() {
      long streamVa = createDefault();
      this.setVirtualAddress(streamVa, () -> free(streamVa));
   }

   public StringStream(String string) {
      long streamVa = createFromString(string);
      this.setVirtualAddress(streamVa, () -> free(streamVa));
   }

   public String str() {
      long streamVa = this.va();
      return str(streamVa);
   }

   public int tellg() {
      long streamVa = this.va();
      return tellg(streamVa);
   }

   public int tellp() {
      long streamVa = this.va();
      return tellp(streamVa);
   }

   private static native long createDefault();

   private static native long createFromString(String var0);

   private static native void free(long var0);

   private static native String str(long var0);

   private static native int tellg(long var0);

   private static native int tellp(long var0);
}
