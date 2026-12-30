package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstGradient;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairMaterial;
import java.nio.FloatBuffer;

public class HairMaterial extends JoltPhysicsObject implements ConstHairMaterial {
   public HairMaterial() {
      long materialVa = createDefault();
      this.setVirtualAddress(materialVa, () -> free(materialVa));
   }

   public HairMaterial(ConstHairMaterial original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   HairMaterial(JoltPhysicsObject container, long materialVa) {
      super(container, materialVa);
   }

   public void set(ConstHairMaterial source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public HairMaterial setAngularDamping(float damping) {
      long materialVa = this.va();
      setAngularDamping(materialVa, damping);
      return this;
   }

   public HairMaterial setBendCompliance(float compliance) {
      long materialVa = this.va();
      setBendCompliance(materialVa, compliance);
      return this;
   }

   public HairMaterial setBendComplianceMultiplier(Float4 multipliers) {
      long materialVa = this.va();
      float x = multipliers.x;
      float y = multipliers.y;
      float z = multipliers.z;
      float w = multipliers.w;
      setBendComplianceMultiplier(materialVa, x, y, z, w);
      return this;
   }

   public HairMaterial setEnableCollision(boolean setting) {
      long materialVa = this.va();
      setEnableCollision(materialVa, setting);
      return this;
   }

   public HairMaterial setEnableLra(boolean setting) {
      long materialVa = this.va();
      setEnableLra(materialVa, setting);
      return this;
   }

   public HairMaterial setFriction(float friction) {
      long materialVa = this.va();
      setFriction(materialVa, friction);
      return this;
   }

   public HairMaterial setGlobalPose(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setGlobalPose(materialVa, gradientVa);
      return this;
   }

   public HairMaterial setGravityFactor(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setGravityFactor(materialVa, gradientVa);
      return this;
   }

   public HairMaterial setGravityPreloadFactor(float factor) {
      long materialVa = this.va();
      setGravityPreloadFactor(materialVa, factor);
      return this;
   }

   public HairMaterial setGridDensityForceFactor(float factor) {
      long materialVa = this.va();
      setGridDensityForceFactor(materialVa, factor);
      return this;
   }

   public HairMaterial setGridVelocityFactor(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setGridVelocityFactor(materialVa, gradientVa);
      return this;
   }

   public HairMaterial setHairRadius(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setHairRadius(materialVa, gradientVa);
      return this;
   }

   public HairMaterial setInertiaMultiplier(float multiplier) {
      long materialVa = this.va();
      setInertiaMultiplier(materialVa, multiplier);
      return this;
   }

   public HairMaterial setLinearDamping(float damping) {
      long materialVa = this.va();
      setLinearDamping(materialVa, damping);
      return this;
   }

   public HairMaterial setMaxAngularVelocity(float angularRate) {
      long materialVa = this.va();
      setMaxAngularVelocity(materialVa, angularRate);
      return this;
   }

   public HairMaterial setMaxLinearVelocity(float speed) {
      long materialVa = this.va();
      setMaxLinearVelocity(materialVa, speed);
      return this;
   }

   public HairMaterial setSimulationStrandsFraction(float fraction) {
      long materialVa = this.va();
      setSimulationStrandsFraction(materialVa, fraction);
      return this;
   }

   public HairMaterial setSkinGlobalPose(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setSkinGlobalPose(materialVa, gradientVa);
      return this;
   }

   public HairMaterial setStretchCompliance(float compliance) {
      long materialVa = this.va();
      setStretchCompliance(materialVa, compliance);
      return this;
   }

   public HairMaterial setWorldTransformInfluence(ConstGradient gradient) {
      long materialVa = this.va();
      long gradientVa = gradient.targetVa();
      setWorldTransformInfluence(materialVa, gradientVa);
      return this;
   }

   @Override
   public float getAngularDamping() {
      long materialVa = this.va();
      return getAngularDamping(materialVa);
   }

   @Override
   public float getBendCompliance() {
      long materialVa = this.va();
      return getBendCompliance(materialVa);
   }

   @Override
   public Float4 getBendComplianceMultiplier() {
      long materialVa = this.va();
      FloatBuffer storeFloats = Temporaries.floatBuffer1.get();
      getBendComplianceMultiplier(materialVa, storeFloats);
      return new Float4(storeFloats);
   }

   @Override
   public boolean getEnableCollision() {
      long materialVa = this.va();
      return getEnableCollision(materialVa);
   }

   @Override
   public boolean getEnableLra() {
      long materialVa = this.va();
      return getEnableLra(materialVa);
   }

   @Override
   public float getFriction() {
      long materialVa = this.va();
      return getFriction(materialVa);
   }

   public Gradient getGlobalPose() {
      long materialVa = this.va();
      long resultVa = getGlobalPose(materialVa);
      return new Gradient(this, resultVa);
   }

   public Gradient getGravityFactor() {
      long materialVa = this.va();
      long resultVa = getGravityFactor(materialVa);
      return new Gradient(this, resultVa);
   }

   @Override
   public float getGravityPreloadFactor() {
      long materialVa = this.va();
      return getGravityPreloadFactor(materialVa);
   }

   @Override
   public float getGridDensityForceFactor() {
      long materialVa = this.va();
      return getGridDensityForceFactor(materialVa);
   }

   public Gradient getGridVelocityFactor() {
      long materialVa = this.va();
      long resultVa = getGridVelocityFactor(materialVa);
      return new Gradient(this, resultVa);
   }

   public Gradient getHairRadius() {
      long materialVa = this.va();
      long resultVa = getHairRadius(materialVa);
      return new Gradient(this, resultVa);
   }

   @Override
   public float getInertiaMultiplier() {
      long materialVa = this.va();
      return getInertiaMultiplier(materialVa);
   }

   @Override
   public float getLinearDamping() {
      long materialVa = this.va();
      return getLinearDamping(materialVa);
   }

   @Override
   public float getMaxAngularVelocity() {
      long materialVa = this.va();
      return getMaxAngularVelocity(materialVa);
   }

   @Override
   public float getMaxLinearVelocity() {
      long materialVa = this.va();
      return getMaxLinearVelocity(materialVa);
   }

   @Override
   public float getSimulationStrandsFraction() {
      long materialVa = this.va();
      return getSimulationStrandsFraction(materialVa);
   }

   public Gradient getSkinGlobalPose() {
      long materialVa = this.va();
      long resultVa = getSkinGlobalPose(materialVa);
      return new Gradient(this, resultVa);
   }

   @Override
   public float getStretchCompliance() {
      long materialVa = this.va();
      return getStretchCompliance(materialVa);
   }

   public Gradient getWorldTransformInfluence() {
      long materialVa = this.va();
      long resultVa = getWorldTransformInfluence(materialVa);
      return new Gradient(this, resultVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native float getAngularDamping(long var0);

   private static native float getBendCompliance(long var0);

   private static native void getBendComplianceMultiplier(long var0, FloatBuffer var2);

   private static native boolean getEnableCollision(long var0);

   private static native boolean getEnableLra(long var0);

   private static native float getFriction(long var0);

   private static native long getGlobalPose(long var0);

   private static native long getGravityFactor(long var0);

   private static native float getGravityPreloadFactor(long var0);

   private static native float getGridDensityForceFactor(long var0);

   private static native long getGridVelocityFactor(long var0);

   private static native long getHairRadius(long var0);

   private static native float getInertiaMultiplier(long var0);

   private static native float getLinearDamping(long var0);

   private static native float getMaxAngularVelocity(long var0);

   private static native float getMaxLinearVelocity(long var0);

   private static native float getSimulationStrandsFraction(long var0);

   private static native long getSkinGlobalPose(long var0);

   private static native float getStretchCompliance(long var0);

   private static native long getWorldTransformInfluence(long var0);

   private static native void setAngularDamping(long var0, float var2);

   private static native void setBendCompliance(long var0, float var2);

   private static native void setBendComplianceMultiplier(long var0, float var2, float var3, float var4, float var5);

   private static native void setEnableCollision(long var0, boolean var2);

   private static native void setEnableLra(long var0, boolean var2);

   private static native void setFriction(long var0, float var2);

   private static native void setGlobalPose(long var0, long var2);

   private static native void setGravityFactor(long var0, long var2);

   private static native void setGravityPreloadFactor(long var0, float var2);

   private static native void setGridDensityForceFactor(long var0, float var2);

   private static native void setGridVelocityFactor(long var0, long var2);

   private static native void setHairRadius(long var0, long var2);

   private static native void setInertiaMultiplier(long var0, float var2);

   private static native void setLinearDamping(long var0, float var2);

   private static native void setMaxAngularVelocity(long var0, float var2);

   private static native void setMaxLinearVelocity(long var0, float var2);

   private static native void setSimulationStrandsFraction(long var0, float var2);

   private static native void setSkinGlobalPose(long var0, long var2);

   private static native void setStretchCompliance(long var0, float var2);

   private static native void setWorldTransformInfluence(long var0, long var2);
}
