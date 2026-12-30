package ivf.shaded.stephengold.joltjni;

public abstract class StreamOut extends NonCopyable {
   StreamOut() {
   }

   public void writeInt(int iValue) {
      long streamVa = this.va();
      writeInt(streamVa, iValue);
   }

   final void setVirtualAddressAsOwner(long streamVa) {
      Runnable freeingAction = () -> free(streamVa);
      this.setVirtualAddress(streamVa, freeingAction);
   }

   private static native void free(long var0);

   private static native void writeInt(long var0, int var2);
}
