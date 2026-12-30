package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstTwoBodyConstraint;
import java.nio.DoubleBuffer;

public abstract class TwoBodyConstraint extends Constraint implements ConstTwoBodyConstraint {
   TwoBodyConstraint() {
   }

   public TwoBodyConstraintRef toRef() {
      long constraintVa = this.va();
      long refVa = toRef(constraintVa);
      return new TwoBodyConstraintRef(refVa, this);
   }

   @Override
   public Body getBody1() {
      long constraintVa = this.va();
      long bodyVa = getBody1(constraintVa);
      return new Body(bodyVa);
   }

   @Override
   public void getBody1PivotLocation(DoubleBuffer storeResult) {
      long constraintVa = this.va();
      getBody1PivotLocation(constraintVa, storeResult);
   }

   @Override
   public void getBody1PivotLocation(RVec3 storeResult) {
      long constraintVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBody1PivotLocation(constraintVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public Body getBody2() {
      long constraintVa = this.va();
      long bodyVa = getBody2(constraintVa);
      return new Body(bodyVa);
   }

   @Override
   public void getBody2PivotLocation(DoubleBuffer storeResult) {
      long constraintVa = this.va();
      getBody2PivotLocation(constraintVa, storeResult);
   }

   @Override
   public void getBody2PivotLocation(RVec3 storeResult) {
      long constraintVa = this.va();
      DoubleBuffer storeDoubles = Temporaries.doubleBuffer1.get();
      getBody2PivotLocation(constraintVa, storeDoubles);
      storeResult.set(storeDoubles);
   }

   @Override
   public Mat44 getConstraintToBody1Matrix() {
      long constraintVa = this.va();
      long matrixVa = getConstraintToBody1Matrix(constraintVa);
      return new Mat44(matrixVa, true);
   }

   @Override
   public Mat44 getConstraintToBody2Matrix() {
      long constraintVa = this.va();
      long matrixVa = getConstraintToBody2Matrix(constraintVa);
      return new Mat44(matrixVa, true);
   }

   static native long getBody1(long var0);

   static native void getBody1PivotLocation(long var0, DoubleBuffer var2);

   static native long getBody2(long var0);

   static native void getBody2PivotLocation(long var0, DoubleBuffer var2);

   static native long getConstraintToBody1Matrix(long var0);

   static native long getConstraintToBody2Matrix(long var0);

   private static native long toRef(long var0);
}
