package com.flpv.raid;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;

class SquareBotEntity$1 extends WaterAvoidingRandomStrollGoal {
   private final SquareBotEntity this$0;

   SquareBotEntity$1(SquareBotEntity var1, PathfinderMob var2, double var3) {
      super(var2, var3);
      this.this$0 = var1;
   }

   public boolean canUse() {
      return this.this$0.getTarget() == null && super.canUse();
   }

   public boolean canContinueToUse() {
      return this.this$0.getTarget() == null && super.canContinueToUse();
   }
}
