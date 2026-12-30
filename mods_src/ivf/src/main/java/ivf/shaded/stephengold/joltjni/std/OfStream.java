package ivf.shaded.stephengold.joltjni.std;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;

public class OfStream extends JoltPhysicsObject {
   public OfStream() {
      long streamVa = createDefault();
      this.setVirtualAddress(streamVa, () -> free(streamVa));
   }

   public OfStream(String fileName, int streamMode) {
      long streamVa = create(fileName, streamMode);
      this.setVirtualAddress(streamVa, () -> free(streamVa));
   }

   public void closeStream() {
      long streamVa = this.va();
      closeStream(streamVa);
   }

   public void open(String fileName, int streamMode) {
      long streamVa = this.va();
      open(streamVa, fileName, streamMode);
   }

   public int tellp() {
      long streamVa = this.va();
      return tellp(streamVa);
   }

   private static native void closeStream(long var0);

   private static native long create(String var0, int var1);

   private static native long createDefault();

   private static native void free(long var0);

   private static native void open(long var0, String var2, int var3);

   private static native int tellp(long var0);
}
