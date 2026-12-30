package com.flpv.raid;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public final class SquareBotGoals {
   private SquareBotGoals() {
   }

   public static final class SidestepGoal extends Goal {
      private final SquareBotEntity bot;
      private int next;
      private int timeout;

      public SidestepGoal(SquareBotEntity var1) {
         this.bot = var1;
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      public boolean canUse() {
         if (this.bot.tickCount >= this.next && !this.bot.isCorpse() && !this.bot.isPassenger()) {
            LivingEntity var1 = this.bot.getTarget();
            if (var1 != null && var1.isAlive()) {
               double var2 = this.bot.shootRange();
               if (this.bot.distanceToSqr(var1) > var2 * var2) {
                  return false;
               } else {
                  this.next = this.bot.tickCount + 50 + this.bot.getRandom().nextInt(50);
                  return this.step(var1);
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.timeout > 0 && !this.bot.getNavigation().isDone() && !this.bot.isCorpse();
      }

      public void start() {
         this.timeout = 40;
      }

      public void tick() {
         this.timeout--;
      }

      public void stop() {
         this.bot.getNavigation().stop();
      }

      private boolean step(LivingEntity var1) {
         double var2 = var1.getX() - this.bot.getX();
         double var4 = var1.getZ() - this.bot.getZ();
         double var6 = Math.sqrt(var2 * var2 + var4 * var4);
         if (var6 < 0.001) {
            return false;
         } else {
            double var8 = -var4 / var6;
            double var10 = var2 / var6;
            double var12 = 3.0 + this.bot.getRandom().nextDouble() * 2.0;
            int var14 = this.bot.getRandom().nextBoolean() ? 1 : -1;

            for (int var15 = 0; var15 < 2; var15++) {
               int var16 = var15 == 0 ? var14 : -var14;
               double var17 = this.bot.getX() + var8 * var12 * var16;
               double var19 = this.bot.getZ() + var10 * var12 * var16;
               if (this.bot.isHolding()) {
                  double var21 = var17 - this.bot.holdX();
                  double var23 = var19 - this.bot.holdZ();
                  double var25 = this.bot.holdRadius();
                  if (var21 * var21 + var23 * var23 > var25 * var25) {
                     continue;
                  }
               }

               if (this.bot.level().getChunkSource().getChunkNow((int)Math.floor(var17) >> 4, (int)Math.floor(var19) >> 4) != null
                  && this.bot.getNavigation().moveTo(var17, this.bot.getY(), var19, 1.15)) {
                  return true;
               }
            }

            return false;
         }
      }
   }
}
