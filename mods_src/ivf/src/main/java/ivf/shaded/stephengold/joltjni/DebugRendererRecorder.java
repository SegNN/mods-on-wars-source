package ivf.shaded.stephengold.joltjni;

public class DebugRendererRecorder extends DebugRenderer {
   private final StreamOut stream;

   public DebugRendererRecorder(StreamOut stream) {
      assert Jolt.implementsDebugRendering();

      this.stream = stream;
      long streamVa = stream.va();
      long recorderVa = createDebugRendererRecorder(streamVa);
      this.setVirtualAddressAsOwner(recorderVa);
   }

   public void endFrame() {
      long recorderVa = this.va();
      endFrame(recorderVa);
   }

   private static native long createDebugRendererRecorder(long var0);

   private static native void endFrame(long var0);
}
