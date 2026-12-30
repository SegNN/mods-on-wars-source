package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.std.OfStream;
import ivf.shaded.stephengold.joltjni.std.StringStream;

public class StreamOutWrapper extends StreamOut {
   private final JoltPhysicsObject stream;

   public StreamOutWrapper(OfStream data) {
      this.stream = data;
      long dataVa = data.va();
      long streamVa = createFromOfStream(dataVa);
      this.setVirtualAddressAsOwner(streamVa);
   }

   public StreamOutWrapper(StringStream data) {
      this.stream = data;
      long dataVa = data.va();
      long streamVa = createFromStringStream(dataVa);
      this.setVirtualAddressAsOwner(streamVa);
   }

   public static native int app();

   public static native int ate();

   public static native int binary();

   public static native int in();

   public static native int out();

   public static native int trunc();

   private static native long createFromOfStream(long var0);

   private static native long createFromStringStream(long var0);
}
