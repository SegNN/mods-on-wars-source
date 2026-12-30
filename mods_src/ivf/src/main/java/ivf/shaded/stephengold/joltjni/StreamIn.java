package ivf.shaded.stephengold.joltjni;

public abstract class StreamIn extends NonCopyable {
   StreamIn() {
   }

   public int readInt() {
      long streamVa = this.va();
      return readInt(streamVa);
   }

   final void setVirtualAddressAsOwner(long streamVa) {
      Runnable freeingAction = () -> free(streamVa);
      this.setVirtualAddress(streamVa, freeingAction);
   }

   private static native void free(long var0);

   private static native int readInt(long var0);
}
