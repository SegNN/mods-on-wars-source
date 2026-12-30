package com.flpv.ragdoll.client;

import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.entity.RagdollEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

public class RagdollModel extends PlayerModel<RagdollEntity> {
   public RagdollModel(ModelPart var1) {
      super(var1, false);
   }

   public RagdollModel(ModelPart var1, boolean var2) {
      super(var1, var2);
   }

   public ModelPart getPart(BonePart var1) {
      if (var1 == BonePart.HEAD) {
         return this.head;
      } else if (var1 == BonePart.TORSO) {
         return this.body;
      } else if (var1 == BonePart.ARM_LEFT) {
         return this.leftArm;
      } else if (var1 == BonePart.ARM_RIGHT) {
         return this.rightArm;
      } else if (var1 == BonePart.LEG_LEFT) {
         return this.leftLeg;
      } else {
         return var1 == BonePart.LEG_RIGHT ? this.rightLeg : null;
      }
   }

   public ModelPart getOuterPart(BonePart var1) {
      if (var1 == BonePart.HEAD) {
         return this.hat;
      } else if (var1 == BonePart.TORSO) {
         return this.jacket;
      } else if (var1 == BonePart.ARM_LEFT) {
         return this.leftSleeve;
      } else if (var1 == BonePart.ARM_RIGHT) {
         return this.rightSleeve;
      } else if (var1 == BonePart.LEG_LEFT) {
         return this.leftPants;
      } else {
         return var1 == BonePart.LEG_RIGHT ? this.rightPants : null;
      }
   }

   public void setupAnim(RagdollEntity var1, float var2, float var3, float var4, float var5, float var6) {
   }
}
