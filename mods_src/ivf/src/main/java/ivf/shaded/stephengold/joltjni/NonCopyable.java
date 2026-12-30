package ivf.shaded.stephengold.joltjni;

public abstract class NonCopyable extends JoltPhysicsObject {
   NonCopyable() {
   }

   NonCopyable(JoltPhysicsObject container, long virtualAddress) {
      super(container, virtualAddress);
   }
}
