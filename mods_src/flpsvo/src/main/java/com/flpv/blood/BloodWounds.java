package com.flpv.blood;

import com.flpv.network.FLPVNetwork;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Post;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class BloodWounds {
   static final double SEND_RADIUS = 64.0;
   private static final int MAX_PER_TICK = 24;
   private static final int MAX_PER_BODY_TICK = 2;
   private static final float[][] HUMANOID = new float[][]{
      {-4.0F, 24.0F, -4.0F, 4.0F, 32.0F, 4.0F},
      {-4.0F, 12.0F, -2.0F, 4.0F, 24.0F, 2.0F},
      {-8.0F, 12.0F, -2.0F, -4.0F, 24.0F, 2.0F},
      {4.0F, 12.0F, -2.0F, 8.0F, 24.0F, 2.0F},
      {-4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F}
   };
   private static final float CLOTHES_PX = 0.6F;
   private static long budgetTick = Long.MIN_VALUE;
   private static int budgetLeft;
   private static final int[] SLOT_ID = new int[128];
   private static final long[] SLOT_TICK = new long[128];
   private static final int[] SLOT_COUNT = new int[128];
   private static final double[] HIT = new double[9];

   private BloodWounds() {
   }

   @SubscribeEvent
   public static void onGunHurt(Post var0) {
      if (var0.getLogicalSide() == LogicalSide.SERVER) {
         Entity var1 = var0.getHurtEntity();
         Entity var2 = var0.getBullet();
         if (var1 instanceof LivingEntity var3 && var2 != null) {
            hit(var3, var2, var0.getAmount(), var0.isHeadShot());
         }
      }
   }

   public static void hit(LivingEntity var0, Entity var1, float var2, boolean var3) {
      // Информация о попадании нужна и для невидимых игроков, и при исчерпанном бюджете эффектов.
      if (var0 instanceof net.minecraft.server.level.ServerPlayer player && var2 > 0) {
         ru.front.field.Medicine.gun(player, var1, var2, var3);
      }
      if (var0.level() instanceof ServerLevel var4) {
         if (!(var0 instanceof ArmorStand) && (var0 instanceof Player || var0 instanceof Mob) && !var0.isSpectator() && !var0.isInvisible()) {
            if (!(var2 <= 0.0F)) {
               long var39 = var4.getGameTime();
               if (budgetTick != var39) {
                  budgetTick = var39;
                  budgetLeft = 24;
               }

               if (budgetLeft > 0) {
                  int var7 = var0.getId() & SLOT_ID.length - 1;
                  if (SLOT_TICK[var7] == var39 && SLOT_ID[var7] == var0.getId()) {
                     if (SLOT_COUNT[var7] >= 2) {
                        return;
                     }

                     SLOT_COUNT[var7]++;
                  } else {
                     SLOT_ID[var7] = var0.getId();
                     SLOT_TICK[var7] = var39;
                     SLOT_COUNT[var7] = 1;
                  }

                  Vec3 var8 = var1.getDeltaMovement();
                  double var9 = var8.length();
                  if (var9 < 1.0E-4) {
                     var8 = var0.getBoundingBox().getCenter().subtract(var1.position());
                     var9 = var8.length();
                     if (var9 < 1.0E-4) {
                        return;
                     }
                  }

                  double var11 = var0.yBodyRot * (float) (Math.PI / 180.0);
                  double var13 = Math.cos(var11);
                  double var15 = Math.sin(var11);
                  double var17 = var1.getX() - var0.getX();
                  double var19 = var1.getY() - var0.getY();
                  double var21 = var1.getZ() - var0.getZ();
                  double var23 = var8.x / var9;
                  double var25 = var8.y / var9;
                  double var27 = var8.z / var9;
                  double var29 = var17 * var13 + var21 * var15;
                  double var31 = -var17 * var15 + var21 * var13;
                  double var33 = var23 * var13 + var27 * var15;
                  double var35 = -var23 * var15 + var27 * var13;
                  if (cast(var0, var29, var19, var31, var33, var25, var35, var9 + 2.0)) {
                     BodyHoles.onHit(var0, var1, var2, HIT, var0.getBbHeight());
                     if (HIT[4] < 0.0) {
                        BodyShots.downed(var0, var1, var2);
                     }

                     float var37 = Mth.clamp(0.45F + var2 / 12.0F, 0.45F, 1.0F);
                     if (var3) {
                        var37 = 1.0F;
                     }

                     budgetLeft--;
                     BloodWoundS2CPacket var38 = new BloodWoundS2CPacket(
                        var0.getId(), (float)HIT[0], (float)HIT[1], (float)HIT[2], (byte)HIT[3], (byte)Math.round(var37 * 255.0F), var3
                     );
                     FLPVNetwork.CHANNEL
                        .send(PacketDistributor.NEAR.with(TargetPoint.p(var0.getX(), var0.getY(), var0.getZ(), 64.0, var4.dimension())), var38);
                  }
               }
            }
         }
      }
   }

   public static boolean testShot(LivingEntity var0, Vec3 var1, Vec3 var2, int var3) {
      double var4 = var0.yBodyRot * (float) (Math.PI / 180.0);
      double var6 = Math.cos(var4);
      double var8 = Math.sin(var4);
      Vec3 var10 = var2.normalize();
      double var11 = var1.x - var0.getX();
      double var13 = var1.y - var0.getY();
      double var15 = var1.z - var0.getZ();
      double var17 = var11 * var6 + var15 * var8;
      double var19 = -var11 * var8 + var15 * var6;
      double var21 = var10.x * var6 + var10.z * var8;
      double var23 = -var10.x * var8 + var10.z * var6;
      if (!cast(var0, var17, var13, var19, var21, var10.y, var23, 0.0)) {
         return false;
      } else {
         BodyHoles.testCalibre = var3;

         try {
            BodyHoles.onHit(var0, null, 20.0F, HIT, var0.getBbHeight());
         } finally {
            BodyHoles.testCalibre = -1;
         }

         return HIT[4] >= 0.0;
      }
   }

   private static boolean cast(LivingEntity var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      float var15 = var0.getBbHeight();
      float var16 = var0.getBbWidth();
      boolean var17 = var15 >= 1.3F && var15 <= 2.3F && var16 >= 0.4F && var16 <= 0.9F;
      double var18 = var1 - var7 * var13;
      double var20 = var3 - var9 * var13;
      double var22 = var5 - var11 * var13;
      double var24 = Double.MAX_VALUE;
      HIT[4] = -1.0;
      if (var17) {
         double var26 = var15 / 32.0;

         for (int var28 = 0; var28 < HUMANOID.length; var28++) {
            float[] var29 = HUMANOID[var28];
            var24 = slab(
               var18,
               var20,
               var22,
               var7,
               var9,
               var11,
               (var29[0] - 0.6F) * var26,
               (var29[1] - (var29[1] > 0.0F ? 0.6F : 0.0F)) * var26,
               (var29[2] - 0.6F) * var26,
               (var29[3] + 0.6F) * var26,
               (var29[4] + 0.6F) * var26,
               (var29[5] + 0.6F) * var26,
               var24,
               var28
            );
         }
      }

      if (var24 == Double.MAX_VALUE) {
         double var30 = var16 * 0.5;
         var24 = slab(var18, var20, var22, var7, var9, var11, -var30, 0.0, -var30, var30, var15, var30, var24, -1);
      }

      if (var24 == Double.MAX_VALUE) {
         double var31 = var16 * 0.25;
         HIT[0] = Mth.clamp(var1, -var31, var31);
         HIT[1] = Mth.clamp(var3, var15 * 0.4, var15 * 0.75);
         HIT[2] = var11 > 0.0 ? -var31 * 0.5 : var31 * 0.5;
         HIT[3] = var11 > 0.0 ? 4.0 : 5.0;
         HIT[4] = -1.0;
      }

      return true;
   }

   private static double slab(
      double var0,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22,
      double var24,
      int var26
   ) {
      double var27 = -Double.MAX_VALUE;
      double var29 = Double.MAX_VALUE;
      int var31 = -1;
      int var32 = -1;

      for (int var33 = 0; var33 < 3; var33++) {
         double var34 = var33 == 0 ? var0 : (var33 == 1 ? var2 : var4);
         double var36 = var33 == 0 ? var6 : (var33 == 1 ? var8 : var10);
         double var38 = var33 == 0 ? var12 : (var33 == 1 ? var14 : var16);
         double var40 = var33 == 0 ? var18 : (var33 == 1 ? var20 : var22);
         if (Math.abs(var36) < 1.0E-9) {
            if (var34 < var38 || var34 > var40) {
               return var24;
            }
         } else {
            double var42 = (var38 - var34) / var36;
            double var44 = (var40 - var34) / var36;
            int var46 = var36 > 0.0 ? var33 * 2 : var33 * 2 + 1;
            if (var42 > var44) {
               double var47 = var42;
               var42 = var44;
               var44 = var47;
            }

            if (var42 > var27) {
               var27 = var42;
               var31 = var46;
            }

            if (var44 < var29) {
               var29 = var44;
               var32 = var36 > 0.0 ? var33 * 2 + 1 : var33 * 2;
            }

            if (var27 > var29) {
               return var24;
            }
         }
      }

      if (var31 >= 0 && !(var27 < 0.0) && !(var27 >= var24)) {
         HIT[0] = var0 + var6 * var27;
         HIT[1] = var2 + var8 * var27;
         HIT[2] = var4 + var10 * var27;
         HIT[3] = var31;
         HIT[4] = var26;
         HIT[5] = var0 + var6 * var29;
         HIT[6] = var2 + var8 * var29;
         HIT[7] = var4 + var10 * var29;
         HIT[8] = var32;
         return var27;
      } else {
         return var24;
      }
   }
}
