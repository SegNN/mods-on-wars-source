package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ConstraintSettingsRef extends Ref {
   public ConstraintSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ConstraintSettingsRef(long refVa) {
      assert getPtr(refVa) == 0L;

      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   ConstraintSettingsRef(long refVa, ConstraintSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      this.ptr = ConstraintSettings.newConstraintSettings(targetVa);
   }

   public ConstraintSettings getPtr() {
      return (ConstraintSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ConstraintSettingsRef toRef() {
      ConstraintSettingsRef result;
      if (this.ptr == null) {
         result = new ConstraintSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         ConstraintSettings settings = (ConstraintSettings)this.ptr;
         result = new ConstraintSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   static native long getPtr(long var0);
}
