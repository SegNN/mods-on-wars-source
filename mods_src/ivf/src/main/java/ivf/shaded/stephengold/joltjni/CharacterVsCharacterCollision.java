package ivf.shaded.stephengold.joltjni;

public abstract class CharacterVsCharacterCollision extends NonCopyable {
   CharacterVsCharacterCollision() {
   }

   final void setVirtualAddressAsOwner(long collisionVa) {
      Runnable freeingAction = () -> free(collisionVa);
      this.setVirtualAddress(collisionVa, freeingAction);
   }

   private static native void free(long var0);
}
