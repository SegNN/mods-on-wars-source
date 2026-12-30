package com.flpv.client.face;

import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.view.FpBody;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;

public final class SeatFollow {
   public static final int RIGHT_ARM = 0;
   public static final int LEFT_ARM = 1;
   public static final int BODY = 4;
   public static final int HEAD = 5;
   public static final int RIGHT_WRIST = 6;
   public static final int LEFT_WRIST = 7;
   private static Method follow;
   private static boolean looked;

   private SeatFollow() {
   }

   public static boolean to(Entity var0, PoseStack var1, ModelPart var2, int var3) {
      if (var0 == null) {
         var2.translateAndRotate(var1);
         return true;
      } else if ((var3 != 0 && var3 != 6 || !FpBody.armHidden(true)) && (var3 != 1 && var3 != 7 || !FpBody.armHidden(false))) {
         if (var0.getVehicle() != null || BodyScenes.on(var0) || var3 != 4 && var3 != 5 && Smoking.handUp(var0.getId())) {
            if (!looked) {
               looked = true;

               try {
                  follow = Class.forName("ivf.forge.client.DriverPoseClient").getMethod("follow", Entity.class, PoseStack.class, ModelPart.class, int.class);
               } catch (Throwable var6) {
               }
            }

            if (follow != null) {
               try {
                  int var4 = (Integer)follow.invoke(null, var0, var1, var2, var3);
                  if (var4 != 0) {
                     return var4 == 1;
                  }
               } catch (Throwable var5) {
                  follow = null;
               }
            } else {
               float[] var7 = FaceLayer.ivfNeck(var0);
               if (var7 != null) {
                  if (var7[3] > 0.0F && var3 >= 4) {
                     return false;
                  }

                  var1.translate(var7[0] / 16.0F, var7[1] / 16.0F, var7[2] / 16.0F);
               }
            }
         }

         var2.translateAndRotate(var1);
         return true;
      } else {
         return false;
      }
   }
}
