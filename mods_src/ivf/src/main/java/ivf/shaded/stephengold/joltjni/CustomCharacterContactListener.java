package ivf.shaded.stephengold.joltjni;

public class CustomCharacterContactListener extends JoltPhysicsObject implements CharacterContactListener {
   public CustomCharacterContactListener() {
      long listenerVa = this.createDefault();
      this.setVirtualAddress(listenerVa, () -> free(listenerVa));
   }

   @Override
   public void onAdjustBodyVelocity(long characterVa, long body2Va, float[] velocities) {
   }

   @Override
   public void onCharacterContactAdded(long characterVa, long contactVa, long settingsVa) {
   }

   @Override
   public void onCharacterContactPersisted(long characterVa, long contactVa, long settingsVa) {
   }

   @Override
   public void onCharacterContactRemoved(long characterVa, int otherCharacterId, int subShapeId2) {
   }

   @Override
   public void onCharacterContactSolve(
      long characterVa,
      long otherCharacterVa,
      int subShapeId2,
      double contactLocationX,
      double contactLocationY,
      double contactLocationZ,
      float contactNormalX,
      float contactNormalY,
      float contactNormalZ,
      float contactVelocityX,
      float contactVelocityY,
      float contactVelocityZ,
      long materialVa,
      float characterVelocityX,
      float characterVelocityY,
      float characterVelocityZ,
      float[] newCharacterVelocity
   ) {
   }

   @Override
   public boolean onCharacterContactValidate(long characterVa, long contactVa) {
      return true;
   }

   @Override
   public void onContactAdded(long characterVa, long contactVa, long settingsVa) {
   }

   @Override
   public void onContactPersisted(long characterVa, long contactVa, long settingsVa) {
   }

   @Override
   public void onContactRemoved(long characterVa, int bodyId2, int subShapeId2) {
   }

   @Override
   public void onContactSolve(
      long characterVa,
      int bodyId2,
      int subShapeId2,
      double contactLocationX,
      double contactLocationY,
      double contactLocationZ,
      float contactNormalX,
      float contactNormalY,
      float contactNormalZ,
      float contactVelocityX,
      float contactVelocityY,
      float contactVelocityZ,
      long materialVa,
      float characterVelocityX,
      float characterVelocityY,
      float characterVelocityZ,
      float[] newCharacterVelocity
   ) {
   }

   @Override
   public boolean onContactValidate(long characterVa, long contactVa) {
      return true;
   }

   private native long createDefault();

   private static native void free(long var0);
}
