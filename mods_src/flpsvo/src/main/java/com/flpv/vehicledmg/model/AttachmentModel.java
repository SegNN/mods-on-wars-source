package com.flpv.vehicledmg.model;

public final class AttachmentModel {
   private AttachmentModel() {
   }

   public static AttachmentModel.Result apply(AttachmentSpec var0, double var1, double var3) {
      if (var0 == null || var3 <= 0.0 || var0.health <= 0.0) {
         return new AttachmentModel.Result(AttachmentModel.Event.NONE, var1, 0.0);
      } else if (var1 >= var0.detachFraction * var0.health) {
         return new AttachmentModel.Result(AttachmentModel.Event.NONE, var1, 0.0);
      } else {
         double var5 = var3 * var0.scale;
         boolean var7 = var5 < var0.minDamage;
         double var8 = var7 ? var5 * var0.microFactor : var5;
         if (var0.maxHitFraction > 0.0) {
            var8 = Math.min(var8, var0.maxHitFraction * var0.health);
         }

         double var12 = var1 + var8;
         double var14 = var0.functionLossFraction * var0.health;
         double var16 = var0.detachFraction * var0.health;
         AttachmentModel.Event var18;
         if (var12 >= var16) {
            var18 = AttachmentModel.Event.DETACHED;
         } else if (var1 < var14 && var12 >= var14) {
            var18 = AttachmentModel.Event.FUNCTION_LOST;
         } else if (var7) {
            var18 = AttachmentModel.Event.SCRATCH;
         } else {
            var18 = AttachmentModel.Event.DAMAGED;
         }

         return new AttachmentModel.Result(var18, var12, var8);
      }
   }

   public static boolean functional(AttachmentSpec var0, double var1) {
      return var0 == null || var1 < var0.functionLossFraction * var0.health;
   }

   public static enum Event {
      SCRATCH,
      DAMAGED,
      FUNCTION_LOST,
      DETACHED,
      NONE;
   }

   public static final class Result {
      public final AttachmentModel.Event event;
      public final double accumulated;
      public final double applied;

      Result(AttachmentModel.Event var1, double var2, double var4) {
         this.event = var1;
         this.accumulated = var2;
         this.applied = var4;
      }

      public boolean detached() {
         return this.event == AttachmentModel.Event.DETACHED;
      }
   }
}
