package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;
import ivf.shaded.stephengold.joltjni.template.Ref;

public final class ShapeSettingsRef extends Ref implements ConstShapeSettings {
   public ShapeSettingsRef() {
      long refVa = createDefault();
      this.setVirtualAddress(refVa, () -> free(refVa));
   }

   ShapeSettingsRef(long refVa, ShapeSettings settings) {
      assert settings != null;

      this.ptr = settings;
      Runnable freeingAction = () -> free(refVa);
      this.setVirtualAddress(refVa, freeingAction);
   }

   void updatePtr() {
      long refVa = this.va();
      long targetVa = getPtr(refVa);
      if (targetVa == 0L) {
         this.ptr = null;
      } else {
         this.ptr = ShapeSettings.newShapeSettings(targetVa);
      }
   }

   @Override
   public ShapeResult create() {
      long settingsVa = this.targetVa();
      long resultVa = ShapeSettings.create(settingsVa);
      return new ShapeResult(resultVa, true);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.targetVa();
      return ShapeSettings.getRefCount(settingsVa);
   }

   @Override
   public Rtti getRtti() {
      long jpoVa = this.targetVa();
      long resultVa = SerializableObject.getRtti(jpoVa);
      return new Rtti(resultVa);
   }

   @Override
   public ShapeSettingsRefC toRefC() {
      long refVa = this.va();
      long copyVa = toRefC(refVa);
      ConstShapeSettings target = (ConstShapeSettings)this.ptr;
      return new ShapeSettingsRefC(copyVa, target);
   }

   public ShapeSettings getPtr() {
      return (ShapeSettings)this.ptr;
   }

   @Override
   public long targetVaOrZero() {
      long refVa = this.va();
      long result = getPtr(refVa);

      assert result == (this.ptr == null ? 0L : this.getPtr().va());

      return result;
   }

   public ShapeSettingsRef toRef() {
      ShapeSettingsRef result;
      if (this.ptr == null) {
         result = new ShapeSettingsRef();
      } else {
         long refVa = this.va();
         long copyVa = copy(refVa);
         ShapeSettings settings = (ShapeSettings)this.ptr;
         result = new ShapeSettingsRef(copyVa, settings);
      }

      return result;
   }

   private static native long copy(long var0);

   private static native long createDefault();

   static native void free(long var0);

   private static native long getPtr(long var0);

   private static native long toRefC(long var0);
}
