package ivf.shaded.stephengold.joltjni;

public final class StateRecorderImpl extends StateRecorder {
   public StateRecorderImpl() {
      long recorderVa = createStateRecorderImpl();
      this.setVirtualAddressAsOwner(recorderVa);
   }

   public byte[] getData() {
      long recorderVa = this.va();
      int numBytes = countBytes(recorderVa);
      byte[] result = new byte[numBytes];
      getData(recorderVa, result, numBytes);
      return result;
   }

   public void writeBytes(byte[] data) {
      this.writeBytes(data, data.length);
   }

   public void writeBytes(byte[] data, int numBytes) {
      long recorderVa = this.va();
      writeBytes(recorderVa, data, numBytes);
   }

   private static native int countBytes(long var0);

   private static native long createStateRecorderImpl();

   private static native void getData(long var0, byte[] var2, int var3);

   private static native void writeBytes(long var0, byte[] var2, int var3);
}
