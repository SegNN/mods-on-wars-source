package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstFloat3;
import ivf.shaded.stephengold.joltjni.readonly.Mat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.QuatArg;
import ivf.shaded.stephengold.joltjni.readonly.RMat44Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec3Arg;
import ivf.shaded.stephengold.joltjni.readonly.Vec4Arg;
import java.nio.FloatBuffer;

public final class Mat44 extends JoltPhysicsObject implements Mat44Arg {
   public Mat44() {
      long matrixVa = createUninitialized();
      this.setVirtualAddress(matrixVa, () -> free(matrixVa));
   }

   public Mat44(float... elementArray) {
      long matrixVa = createFromColumnMajor(elementArray);
      this.setVirtualAddress(matrixVa, () -> free(matrixVa));
   }

   Mat44(JoltPhysicsObject container, long matrixVa) {
      super(container, matrixVa);
   }

   Mat44(long matrixVa, boolean owner) {
      Runnable freeingAction = owner ? () -> free(matrixVa) : null;
      this.setVirtualAddress(matrixVa, freeingAction);
   }

   public Mat44(Mat44Arg original) {
      long originalVa = original.targetVa();
      long matrixVa = createCopy(originalVa);
      this.setVirtualAddress(matrixVa, () -> free(matrixVa));
   }

   public Mat44(RMat44Arg rMatrix) {
      long rMatrixVa = rMatrix.targetVa();
      long matrixVa = createFromRMatrix(rMatrixVa);
      this.setVirtualAddress(matrixVa, () -> free(matrixVa));
   }

   public Mat44(Vec4Arg c1, Vec4Arg c2, Vec4Arg c3, Vec4Arg c4) {
      this(
         c1.getX(),
         c1.getY(),
         c1.getZ(),
         c1.getW(),
         c2.getX(),
         c2.getY(),
         c2.getZ(),
         c2.getW(),
         c3.getX(),
         c3.getY(),
         c3.getZ(),
         c3.getW(),
         c4.getX(),
         c4.getY(),
         c4.getZ(),
         c4.getW()
      );
   }

   public void leftMultiplyInPlace(Mat44Arg leftFactor) {
      long currentVa = this.va();
      long leftVa = leftFactor.targetVa();
      leftMultiplyInPlace(currentVa, leftVa);
   }

   public void loadIdentity() {
      long matrixVa = this.va();
      loadIdentity(matrixVa);
   }

   public static Mat44 product(Mat44Arg... mArray) {
      int length = mArray.length;
      long resultVa;
      if (length == 0) {
         resultVa = createIdentity();
      } else {
         long factorVa = mArray[0].targetVa();
         resultVa = createCopy(factorVa);

         for (int i = 1; i < length; i++) {
            factorVa = mArray[i].targetVa();
            rightMultiplyInPlace(resultVa, factorVa);
         }
      }

      return new Mat44(resultVa, true);
   }

   public void rightMultiplyInPlace(Mat44Arg rightFactor) {
      long currentVa = this.va();
      long rightVa = rightFactor.targetVa();
      rightMultiplyInPlace(currentVa, rightVa);
   }

   public void set(Mat44Arg source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public void setAxisX(Vec3Arg vec) {
      long matrixVa = this.va();
      float x = vec.getX();
      float y = vec.getY();
      float z = vec.getZ();
      setAxisX(matrixVa, x, y, z);
   }

   public void setAxisY(Vec3Arg vec) {
      long matrixVa = this.va();
      float x = vec.getX();
      float y = vec.getY();
      float z = vec.getZ();
      setAxisY(matrixVa, x, y, z);
   }

   public void setAxisZ(Vec3Arg vec) {
      long matrixVa = this.va();
      float x = vec.getX();
      float y = vec.getY();
      float z = vec.getZ();
      setAxisZ(matrixVa, x, y, z);
   }

   public void setDiagonal3(Vec3Arg vec) {
      long matrixVa = this.va();
      float x = vec.getX();
      float y = vec.getY();
      float z = vec.getZ();
      setDiagonal3(matrixVa, x, y, z);
   }

   public void setElement(int row, int column, float value) {
      assert column >= 0 && column < 4 : "column = " + column;

      assert row >= 0 && row < 4 : "row = " + row;

      long matrixVa = this.va();
      setElement(matrixVa, row, column, value);
   }

   public void setTranslation(Vec3Arg offset) {
      long matrixVa = this.va();
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      setTranslation(matrixVa, x, y, z);
   }

   public static Mat44 sIdentity() {
      long matrixVa = createIdentity();
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotation(QuatArg rotation) {
      float rw = rotation.getW();
      float rx = rotation.getX();
      float ry = rotation.getY();
      float rz = rotation.getZ();
      long matrixVa = createRotation(rx, ry, rz, rw);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotation(Vec3Arg axis, float angle) {
      float ax = axis.getX();
      float ay = axis.getY();
      float az = axis.getZ();
      long matrixVa = createRotationAxisAngle(ax, ay, az, angle);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotationTranslation(QuatArg rotation, Vec3Arg offset) {
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      rotation.copyTo(floatBuffer);
      offset.copyTo(floatBuffer, 4);
      long matrixVa = createRotationTranslation(floatBuffer);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotationX(float angle) {
      long matrixVa = createRotationX(angle);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotationY(float angle) {
      long matrixVa = createRotationY(angle);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sRotationZ(float angle) {
      long matrixVa = createRotationZ(angle);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sScale(float factor) {
      long matrixVa = createScale(factor, factor, factor);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sScale(ConstFloat3 factors) {
      float sx = factors.x();
      float sy = factors.y();
      float sz = factors.z();
      long matrixVa = createScale(sx, sy, sz);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sScale(Vec3Arg factors) {
      float sx = factors.getX();
      float sy = factors.getY();
      float sz = factors.getZ();
      long matrixVa = createScale(sx, sy, sz);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sTranslation(Vec3Arg offset) {
      float x = offset.getX();
      float y = offset.getY();
      float z = offset.getZ();
      long matrixVa = createTranslation(x, y, z);
      return new Mat44(matrixVa, true);
   }

   public static Mat44 sZero() {
      long matrixVa = createZero();
      return new Mat44(matrixVa, true);
   }

   @Override
   public Vec3 getAxisX() {
      long matrixVa = this.va();
      float x = getElement(matrixVa, 0, 0);
      float y = getElement(matrixVa, 1, 0);
      float z = getElement(matrixVa, 2, 0);
      return new Vec3(x, y, z);
   }

   @Override
   public Vec3 getAxisY() {
      long matrixVa = this.va();
      float x = getElement(matrixVa, 0, 1);
      float y = getElement(matrixVa, 1, 1);
      float z = getElement(matrixVa, 2, 1);
      return new Vec3(x, y, z);
   }

   @Override
   public Vec3 getAxisZ() {
      long matrixVa = this.va();
      float x = getElement(matrixVa, 0, 2);
      float y = getElement(matrixVa, 1, 2);
      float z = getElement(matrixVa, 2, 2);
      return new Vec3(x, y, z);
   }

   @Override
   public Vec3 getDiagonal3() {
      long matrixVa = this.va();
      float x = getElement(matrixVa, 0, 0);
      float y = getElement(matrixVa, 1, 1);
      float z = getElement(matrixVa, 2, 2);
      return new Vec3(x, y, z);
   }

   @Override
   public float getElement(int row, int column) {
      assert column >= 0 && column < 4 : "column = " + column;

      assert row >= 0 && row < 4 : "row = " + row;

      long matrixVa = this.va();
      return getElement(matrixVa, row, column);
   }

   @Override
   public Quat getQuaternion() {
      long matrixVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getQuaternion(matrixVa, storeFloats);
      return new Quat(storeFloats);
   }

   @Override
   public Vec3 getTranslation() {
      long matrixVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getTranslation(matrixVa, storeFloats);
      return new Vec3(storeFloats);
   }

   @Override
   public Mat44 inversed() {
      long currentVa = this.va();
      long resultVa = inversed(currentVa);
      return new Mat44(resultVa, true);
   }

   @Override
   public Mat44 inversed3x3() {
      long currentVa = this.va();
      long resultVa = inversed3x3(currentVa);
      return new Mat44(resultVa, true);
   }

   @Override
   public Mat44 inversedRotationTranslation() {
      long currentVa = this.va();
      long resultVa = inversedRotationTranslation(currentVa);
      return new Mat44(resultVa, true);
   }

   @Override
   public boolean isEqual(Mat44Arg other) {
      long currentVa = this.va();
      long otherVa = other.targetVa();
      return isEqual(currentVa, otherVa);
   }

   @Override
   public boolean isIdentity() {
      long matrixVa = this.va();
      return isIdentity(matrixVa);
   }

   @Override
   public Mat44 multiply(Mat44Arg right) {
      long leftVa = this.va();
      long rightVa = right.targetVa();
      long resultVa = multiply(leftVa, rightVa);
      return new Mat44(resultVa, true);
   }

   @Override
   public Mat44 multiply3x3(Mat44Arg right) {
      long leftVa = this.va();
      long rightVa = right.targetVa();
      long resultVa = multiply3x3(leftVa, rightVa);
      return new Mat44(resultVa, true);
   }

   @Override
   public Vec3 multiply3x3(Vec3Arg vec3Arg) {
      long matrixVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      vec3Arg.copyTo(floatBuffer);
      multiply3x3(matrixVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public Vec3 multiply3x3Transposed(Vec3Arg rightVector) {
      long matrixVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      rightVector.copyTo(floatBuffer);
      multiply3x3Transposed(matrixVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public Vec3 multiply3x4(ConstFloat3 rightVector) {
      long matrixVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      rightVector.copyTo(floatBuffer);
      multiply3x4(matrixVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public Vec3 multiply3x4(Vec3Arg vec3) {
      long matrixVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      vec3.copyTo(floatBuffer);
      multiply3x4(matrixVa, floatBuffer);
      return new Vec3(floatBuffer);
   }

   @Override
   public void multiply3x4InPlace(Vec3 storeVec) {
      long matrixVa = this.va();
      FloatBuffer floatBuffer = Temporaries.floatBuffer1.get();
      storeVec.copyTo(floatBuffer);
      multiply3x4(matrixVa, floatBuffer);
      storeVec.set(floatBuffer);
   }

   @Override
   public Mat44 postTranslated(Vec3Arg leftVector) {
      long matrixVa = this.va();
      float x = leftVector.getX();
      float y = leftVector.getY();
      float z = leftVector.getZ();
      long resultVa = postTranslated(matrixVa, x, y, z);
      return new Mat44(resultVa, true);
   }

   @Override
   public void putColumnMajor(FloatBuffer storeFloats) {
      int position = storeFloats.position();
      long matrixVa = this.va();
      putColumnMajor(matrixVa, position, storeFloats);
      storeFloats.position(position + 16);
   }

   @Override
   public String toString() {
      StringBuilder result = new StringBuilder("Mat44[");

      for (int rowIndex = 0; rowIndex < 4; rowIndex++) {
         result.append("\n ");
         result.append(this.getElement(rowIndex, 0));
         result.append("  ");
         result.append(this.getElement(rowIndex, 1));
         result.append("  ");
         result.append(this.getElement(rowIndex, 2));
         result.append("  ");
         result.append(this.getElement(rowIndex, 3));
      }

      result.append("\n]");
      return result.toString();
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createFromColumnMajor(float[] var0);

   private static native long createFromRMatrix(long var0);

   private static native long createIdentity();

   private static native long createRotation(float var0, float var1, float var2, float var3);

   private static native long createRotationAxisAngle(float var0, float var1, float var2, float var3);

   private static native long createRotationTranslation(FloatBuffer var0);

   private static native long createRotationX(float var0);

   private static native long createRotationY(float var0);

   private static native long createRotationZ(float var0);

   private static native long createScale(float var0, float var1, float var2);

   private static native long createTranslation(float var0, float var1, float var2);

   private static native long createUninitialized();

   private static native long createZero();

   private static native void free(long var0);

   private static native float getElement(long var0, int var2, int var3);

   private static native void getQuaternion(long var0, FloatBuffer var2);

   private static native void getTranslation(long var0, FloatBuffer var2);

   private static native long inversed(long var0);

   private static native long inversed3x3(long var0);

   private static native long inversedRotationTranslation(long var0);

   private static native boolean isEqual(long var0, long var2);

   private static native boolean isIdentity(long var0);

   private static native void leftMultiplyInPlace(long var0, long var2);

   private static native void loadIdentity(long var0);

   private static native long multiply(long var0, long var2);

   private static native long multiply3x3(long var0, long var2);

   private static native void multiply3x3(long var0, FloatBuffer var2);

   private static native void multiply3x3Transposed(long var0, FloatBuffer var2);

   private static native void multiply3x4(long var0, FloatBuffer var2);

   private static native long postTranslated(long var0, float var2, float var3, float var4);

   private static native void putColumnMajor(long var0, int var2, FloatBuffer var3);

   private static native void rightMultiplyInPlace(long var0, long var2);

   private static native void setAxisX(long var0, float var2, float var3, float var4);

   private static native void setAxisY(long var0, float var2, float var3, float var4);

   private static native void setAxisZ(long var0, float var2, float var3, float var4);

   private static native void setDiagonal3(long var0, float var2, float var3, float var4);

   private static native void setElement(long var0, int var2, int var3, float var4);

   private static native void setTranslation(long var0, float var2, float var3, float var4);
}
