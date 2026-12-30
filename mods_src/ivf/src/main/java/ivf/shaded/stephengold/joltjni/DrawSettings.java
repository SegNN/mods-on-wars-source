package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.ERenderStrandColor;
import ivf.shaded.stephengold.joltjni.readonly.ConstDrawSettings;

public final class DrawSettings extends JoltPhysicsObject implements ConstDrawSettings {
   public DrawSettings() {
      long settingsVa = createDefault();
      this.setVirtualAddress(settingsVa, () -> free(settingsVa));
   }

   public DrawSettings(ConstDrawSettings original) {
      long originalVa = original.targetVa();
      long copyVa = createCopy(originalVa);
      Runnable freeingAction = () -> free(copyVa);
      this.setVirtualAddress(copyVa, freeingAction);
   }

   public void set(ConstDrawSettings source) {
      long targetVa = this.va();
      long sourceVa = source.targetVa();
      assign(targetVa, sourceVa);
   }

   public DrawSettings setDrawAngularVelocity(boolean enable) {
      long settingsVa = this.va();
      setDrawAngularVelocity(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawGridDensity(boolean enable) {
      long settingsVa = this.va();
      setDrawGridDensity(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawGridVelocity(boolean enable) {
      long settingsVa = this.va();
      setDrawGridVelocity(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawInitialGravity(boolean enable) {
      long settingsVa = this.va();
      setDrawInitialGravity(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawNeutralDensity(boolean enable) {
      long settingsVa = this.va();
      setDrawNeutralDensity(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawOrientations(boolean enable) {
      long settingsVa = this.va();
      setDrawOrientations(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawRenderStrands(boolean enable) {
      long settingsVa = this.va();
      setDrawRenderStrands(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawRods(boolean enable) {
      long settingsVa = this.va();
      setDrawRods(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawSkinPoints(boolean enable) {
      long settingsVa = this.va();
      setDrawSkinPoints(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawUnloadedRods(boolean enable) {
      long settingsVa = this.va();
      setDrawUnloadedRods(settingsVa, enable);
      return this;
   }

   public DrawSettings setDrawVertexVelocity(boolean enable) {
      long settingsVa = this.va();
      setDrawVertexVelocity(settingsVa, enable);
      return this;
   }

   public DrawSettings setRenderStrandColor(ERenderStrandColor color) {
      long settingsVa = this.va();
      int ordinal = color.ordinal();
      setRenderStrandColor(settingsVa, ordinal);
      return this;
   }

   public DrawSettings setSimulationStrandBegin(int strandIndex) {
      long settingsVa = this.va();
      setSimulationStrandBegin(settingsVa, strandIndex);
      return this;
   }

   public DrawSettings setSimulationStrandEnd(int strandIndex) {
      long settingsVa = this.va();
      setSimulationStrandEnd(settingsVa, strandIndex);
      return this;
   }

   @Override
   public boolean getDrawAngularVelocity() {
      long settingsVa = this.va();
      return getDrawAngularVelocity(settingsVa);
   }

   @Override
   public boolean getDrawGridDensity() {
      long settingsVa = this.va();
      return getDrawGridDensity(settingsVa);
   }

   @Override
   public boolean getDrawGridVelocity() {
      long settingsVa = this.va();
      return getDrawGridVelocity(settingsVa);
   }

   @Override
   public boolean getDrawInitialGravity() {
      long settingsVa = this.va();
      return getDrawInitialGravity(settingsVa);
   }

   @Override
   public boolean getDrawNeutralDensity() {
      long settingsVa = this.va();
      return getDrawNeutralDensity(settingsVa);
   }

   @Override
   public boolean getDrawOrientations() {
      long settingsVa = this.va();
      return getDrawOrientations(settingsVa);
   }

   @Override
   public boolean getDrawRenderStrands() {
      long settingsVa = this.va();
      return getDrawRenderStrands(settingsVa);
   }

   @Override
   public boolean getDrawRods() {
      long settingsVa = this.va();
      return getDrawRods(settingsVa);
   }

   @Override
   public boolean getDrawSkinPoints() {
      long settingsVa = this.va();
      return getDrawSkinPoints(settingsVa);
   }

   @Override
   public boolean getDrawUnloadedRods() {
      long settingsVa = this.va();
      return getDrawUnloadedRods(settingsVa);
   }

   @Override
   public boolean getDrawVertexVelocity() {
      long settingsVa = this.va();
      return getDrawVertexVelocity(settingsVa);
   }

   @Override
   public ERenderStrandColor getRenderStrandColor() {
      long settingsVa = this.va();
      int ordinal = getRenderStrandColor(settingsVa);
      return ERenderStrandColor.values()[ordinal];
   }

   @Override
   public int getSimulationStrandBegin() {
      long settingsVa = this.va();
      return getSimulationStrandBegin(settingsVa);
   }

   @Override
   public int getSimulationStrandEnd() {
      long settingsVa = this.va();
      return getSimulationStrandEnd(settingsVa);
   }

   private static native void assign(long var0, long var2);

   private static native long createCopy(long var0);

   private static native long createDefault();

   private static native void free(long var0);

   private static native boolean getDrawAngularVelocity(long var0);

   private static native boolean getDrawGridDensity(long var0);

   private static native boolean getDrawGridVelocity(long var0);

   private static native boolean getDrawInitialGravity(long var0);

   private static native boolean getDrawNeutralDensity(long var0);

   private static native boolean getDrawOrientations(long var0);

   private static native boolean getDrawRenderStrands(long var0);

   private static native boolean getDrawRods(long var0);

   private static native boolean getDrawSkinPoints(long var0);

   private static native boolean getDrawUnloadedRods(long var0);

   private static native boolean getDrawVertexVelocity(long var0);

   private static native int getRenderStrandColor(long var0);

   private static native int getSimulationStrandBegin(long var0);

   private static native int getSimulationStrandEnd(long var0);

   private static native void setDrawAngularVelocity(long var0, boolean var2);

   private static native void setDrawGridDensity(long var0, boolean var2);

   private static native void setDrawGridVelocity(long var0, boolean var2);

   private static native void setDrawInitialGravity(long var0, boolean var2);

   private static native void setDrawNeutralDensity(long var0, boolean var2);

   private static native void setDrawOrientations(long var0, boolean var2);

   private static native void setDrawRenderStrands(long var0, boolean var2);

   private static native void setDrawRods(long var0, boolean var2);

   private static native void setDrawSkinPoints(long var0, boolean var2);

   private static native void setDrawUnloadedRods(long var0, boolean var2);

   private static native void setDrawVertexVelocity(long var0, boolean var2);

   private static native void setRenderStrandColor(long var0, int var2);

   private static native void setSimulationStrandBegin(long var0, int var2);

   private static native void setSimulationStrandEnd(long var0, int var2);
}
