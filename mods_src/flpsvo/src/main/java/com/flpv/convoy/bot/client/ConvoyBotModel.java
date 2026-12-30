package com.flpv.convoy.bot.client;

import com.flpv.convoy.bot.ConvoyBotEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public final class ConvoyBotModel extends PlayerModel<ConvoyBotEntity> {
   private static final String[] BONES = new String[]{"head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"};
   private static final String[] HOLD = clips("hold");
   private static final String[] WALK = clips("walk");
   private static final String[] RUN = clips("run");
   private final ModelPart[] taczParts = new ModelPart[]{this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg};

   private static String[] clips(String var0) {
      String[] var1 = new String[BONES.length];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = var0 + (var2 < 4 ? "_upper" : "_lower");
      }

      return var1;
   }

   public ConvoyBotModel(ModelPart var1) {
      super(var1, false);
   }

   public void setupAnim(ConvoyBotEntity var1, float var2, float var3, float var4, float var5, float var6) {
      this.crouching = !var1.isPassenger() && var1.isCrouching();
      boolean var7 = !var1.isPassenger() && var1.hasGun() && TaczBotAnim.ready();
      if (var7) {
         for (ModelPart var11 : this.taczParts) {
            var11.resetPose();
         }
      }

      super.setupAnim(var1, var2, var3, var4, var5, var6);
      float var12 = var6 * (float) (Math.PI / 180.0);
      float var13 = var5 * (float) (Math.PI / 180.0);
      if (var1.isPassenger()) {
         if (var1.isDriver()) {
            this.rightArm.xRot = -1.12F;
            this.leftArm.xRot = -1.12F;
            this.rightArm.yRot = -0.22F;
            this.leftArm.yRot = 0.22F;
            this.rightArm.zRot = 0.0F;
            this.leftArm.zRot = 0.0F;
         }
      } else if (var7) {
         this.tacz(var1, var2, var3, var4, var13, var12);
      } else if (var1.hasGun()) {
         if (var1.isAggressive()) {
            this.rightArm.xRot = -1.5F + var12;
            this.rightArm.yRot = -0.14F + var13;
            this.leftArm.xRot = -1.42F + var12;
            this.leftArm.yRot = 0.62F + var13;
         } else {
            this.rightArm.xRot = -0.85F;
            this.rightArm.yRot = -0.1F;
            this.leftArm.xRot = -0.95F;
            this.leftArm.yRot = 0.5F;
         }

         this.rightArm.zRot = 0.0F;
         this.leftArm.zRot = 0.0F;
      }

      this.leftSleeve.copyFrom(this.leftArm);
      this.rightSleeve.copyFrom(this.rightArm);
      if (var7) {
         this.hat.copyFrom(this.head);
         this.jacket.copyFrom(this.body);
         this.leftPants.copyFrom(this.leftLeg);
         this.rightPants.copyFrom(this.rightLeg);
      }
   }

   private void tacz(ConvoyBotEntity var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = var4 / 20.0F;
      float var8 = var2 / 9.43F;
      float var9 = var4 - var1.animShotAt;
      float var10 = !var1.isAggressive() && (!(var9 >= 0.0F) || !(var9 < 20.0F)) ? 0.0F : 1.0F;
      float var11 = Mth.clamp(var4 - var1.animAge, 0.0F, 5.0F) * 0.25F;
      var1.animAge = var4;
      var1.animAim = var1.animAim < var10 ? Math.min(var10, var1.animAim + var11) : Math.max(var10, var1.animAim - var11);
      float var12 = var1.animAim;
      float var13 = Mth.clamp(var3 * 4.0F, 0.0F, 1.0F);
      float var14 = var1.isSprinting() ? var13 * (1.0F - var12) : 0.0F;
      float var15 = var9 >= 0.0F && var9 < 3.0F ? 1.0F - var9 / 3.0F : 0.0F;
      float var16 = this.swimAmount * this.swimAmount * (3.0F - 2.0F * this.swimAmount);
      String var17 = var3 > 0.08F ? "lie_move" : "lie_aim";

      for (int var18 = 0; var18 < this.taczParts.length; var18++) {
         ModelPart var19 = this.taczParts[var18];
         String var20 = BONES[var18];
         var19.resetPose();
         TaczBotAnim.mix(var19, HOLD[var18], var20, var7, 1.0F);
         TaczBotAnim.mix(var19, WALK[var18], var20, var8 * 0.7F, var13);
         TaczBotAnim.mix(var19, RUN[var18], var20, var8 * 0.6F, var14);
         if (var18 < 4) {
            TaczBotAnim.mix(var19, "aim_upper", var20, var7, var12);
         }

         if (var18 == 0) {
            var19.yRot += var5;
            var19.xRot += var6;
         } else if (var18 == 2 || var18 == 3) {
            var19.xRot += var6 * var12;
         }

         TaczBotAnim.mix(var19, var17, var20, var7, var16);
      }

      if (this.crouching) {
         this.body.xRot += 0.5F;
         this.head.y += 4.2F;
         this.body.y += 3.2F;
         this.rightArm.y += 3.2F;
         this.leftArm.y += 3.2F;
         this.rightLeg.y += 0.2F;
         this.leftLeg.y += 0.2F;
         this.rightLeg.z += 4.0F;
         this.leftLeg.z += 4.0F;
      }

      this.rightArm.xRot -= 0.18F * var15;
      this.leftArm.xRot -= 0.14F * var15;
      this.head.xRot -= 0.05F * var15;
   }
}
