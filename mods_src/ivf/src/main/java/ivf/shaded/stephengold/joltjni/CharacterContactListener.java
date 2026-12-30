package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.readonly.ConstJoltPhysicsObject;

public interface CharacterContactListener extends ConstJoltPhysicsObject {
   void onAdjustBodyVelocity(long var1, long var3, float[] var5);

   void onCharacterContactAdded(long var1, long var3, long var5);

   void onCharacterContactPersisted(long var1, long var3, long var5);

   void onCharacterContactRemoved(long var1, int var3, int var4);

   void onCharacterContactSolve(
      long var1,
      long var3,
      int var5,
      double var6,
      double var8,
      double var10,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17,
      long var18,
      float var20,
      float var21,
      float var22,
      float[] var23
   );

   boolean onCharacterContactValidate(long var1, long var3);

   void onContactAdded(long var1, long var3, long var5);

   void onContactPersisted(long var1, long var3, long var5);

   void onContactRemoved(long var1, int var3, int var4);

   void onContactSolve(
      long var1,
      int var3,
      int var4,
      double var5,
      double var7,
      double var9,
      float var11,
      float var12,
      float var13,
      float var14,
      float var15,
      float var16,
      long var17,
      float var19,
      float var20,
      float var21,
      float[] var22
   );

   boolean onContactValidate(long var1, long var3);
}
