package com.flpv.inbound.client.render;

import com.flpv.inbound.entity.LauncherEntity;
import net.minecraft.world.level.block.Blocks;

public final class LaunchModels {
   public static final PartModel TRAILER = trailer();
   public static final PartModel PAD = pad();
   public static final PartModel DRONE_RACK = droneRack();
   public static final PartModel MISSILE_RACK = missileRack();
   public static final PartModel LOITER_RACK = loiterRack();

   private LaunchModels() {
   }

   private static PartModel trailer() {
      PartModel.Builder var0 = PartModel.builder()
         .block(Blocks.GREEN_TERRACOTTA, -1.25F, 0.8F, -3.8F, 2.5F, 0.3F, 7.6F)
         .block(Blocks.GRAY_CONCRETE, -0.95F, 0.55F, -3.7F, 0.22F, 0.25F, 7.4F)
         .block(Blocks.GRAY_CONCRETE, 0.73F, 0.55F, -3.7F, 0.22F, 0.25F, 7.4F)
         .block(Blocks.GRAY_CONCRETE, -0.08F, 0.6F, 3.8F, 0.16F, 0.14F, 1.6F)
         .block(Blocks.BLACK_CONCRETE, -0.2F, 0.52F, 5.3F, 0.4F, 0.22F, 0.25F)
         .block(Blocks.GRAY_CONCRETE, -1.15F, 1.1F, -2.55F, 0.25F, 0.55F, 0.7F)
         .block(Blocks.GRAY_CONCRETE, 0.9F, 1.1F, -2.55F, 0.25F, 0.55F, 0.7F)
         .block(Blocks.IRON_BLOCK, -0.12F, 1.1F, -0.9F, 0.24F, 0.24F, 1.6F);

      for (float var4 : new float[]{-2.75F, -1.65F, 1.65F, 2.75F}) {
         var0.block(Blocks.BLACK_CONCRETE, 0.95F, 0.0F, var4 - 0.5F, 0.35F, 1.0F, 1.0F);
         var0.block(Blocks.BLACK_CONCRETE, -1.3F, 0.0F, var4 - 0.5F, 0.35F, 1.0F, 1.0F);
         var0.block(Blocks.GRAY_CONCRETE, 1.02F, 0.35F, var4 - 0.15F, 0.2F, 0.3F, 0.3F);
         var0.block(Blocks.GRAY_CONCRETE, -1.22F, 0.35F, var4 - 0.15F, 0.2F, 0.3F, 0.3F);
         var0.block(Blocks.GRAY_CONCRETE, -0.95F, 0.42F, var4 - 0.08F, 1.9F, 0.16F, 0.16F);
      }

      for (float var9 : new float[]{-3.55F, 3.35F}) {
         for (byte var5 = -1; var5 <= 1; var5 += 2) {
            var0.block(Blocks.GRAY_CONCRETE, var5 > 0 ? 1.25F : -1.75F, 0.85F, var9, 0.5F, 0.16F, 0.2F);
            var0.block(Blocks.IRON_BLOCK, var5 > 0 ? 1.6F : -1.72F, 0.1F, var9 + 0.02F, 0.12F, 0.75F, 0.16F);
            var0.block(Blocks.GRAY_CONCRETE, var5 > 0 ? 1.5F : -1.82F, 0.0F, var9 - 0.1F, 0.32F, 0.1F, 0.4F);
         }
      }

      return var0.build();
   }

   private static PartModel pad() {
      return PartModel.builder()
         .block(Blocks.GRAY_CONCRETE, -0.7F, 1.0F, -0.7F, 1.4F, 0.08F, 1.4F)
         .block(Blocks.GREEN_TERRACOTTA, -0.62F, 1.08F, -0.25F, 0.12F, 0.3F, 0.5F)
         .block(Blocks.GREEN_TERRACOTTA, 0.5F, 1.08F, -0.25F, 0.12F, 0.3F, 0.5F)
         .block(Blocks.IRON_BLOCK, -0.66F, 1.2F, -0.06F, 1.32F, 0.1F, 0.12F)
         .build();
   }

   private static PartModel droneRack() {
      float var0 = 2.9F;
      float var1 = 4.1F;
      float var2 = 4.0F;
      float var3 = -var0 / 2.0F;
      float var4 = 0.1F;
      PartModel.Builder var5 = PartModel.builder();

      for (float var9 : new float[]{var3 - var4, var3 + var0}) {
         for (float var13 : new float[]{-0.1F, 1.9F, var2 - 0.1F}) {
            var5.block(Blocks.GREEN_TERRACOTTA, var9, -var4, var13, var4, var1 + 2.0F * var4, var4);
         }

         for (float var24 : new float[]{-var4, var1}) {
            var5.block(Blocks.GREEN_TERRACOTTA, var9, var24, -0.1F, var4, var4, var2);
         }

         for (int var21 = 0; var21 < 5; var21++) {
            var5.block(Blocks.GRAY_CONCRETE, var9 + 0.02F, 0.45F + 0.8F * var21 - 0.28F, -0.1F, var4 - 0.04F, 0.05F, var2);
         }
      }

      for (float var19 : new float[]{-0.1F, 1.9F, var2 - 0.1F}) {
         var5.block(Blocks.GREEN_TERRACOTTA, var3, var1, var19, var0, var4, var4);
         var5.block(Blocks.GREEN_TERRACOTTA, var3, -var4, var19, var0, var4, var4);
      }

      var5.block(Blocks.GRAY_CONCRETE, var3, -var4, -0.22F, var0, var1 + 2.0F * var4, 0.12F);

      for (int var15 = 0; var15 < 5; var15++) {
         float var17 = 0.45F + 0.8F * var15 - 0.25F;
         var5.block(Blocks.IRON_BLOCK, -0.19F, var17, 0.0F, 0.05F, 0.05F, 3.8F);
         var5.block(Blocks.IRON_BLOCK, 0.14F, var17, 0.0F, 0.05F, 0.05F, 3.8F);
         var5.block(Blocks.GRAY_CONCRETE, var3, var17 - 0.05F, 0.3F, var0, 0.05F, 0.08F);
         var5.block(Blocks.GRAY_CONCRETE, var3, var17 - 0.05F, 3.3F, var0, 0.05F, 0.08F);
      }

      return var5.build();
   }

   private static PartModel missileRack() {
      PartModel.Builder var0 = PartModel.builder();

      for (float var4 : new float[]{0.62F, -0.62F}) {
         float var5 = var4 - 0.57F;
         float var6 = 1.14F;
         float var7 = 0.07F;
         float var8 = 1.14F;
         float var9 = -0.3F;
         float var10 = 7.0F;
         float var11 = 0.06F;
         var0.block(Blocks.GREEN_TERRACOTTA, var5, var7, var9, var6, var11, var10);
         var0.block(Blocks.GREEN_TERRACOTTA, var5, var7 + var8 - var11, var9, var6, var11, var10);
         var0.block(Blocks.GREEN_TERRACOTTA, var5, var7, var9, var11, var8, var10);
         var0.block(Blocks.GREEN_TERRACOTTA, var5 + var6 - var11, var7, var9, var11, var8, var10);
         var0.block(Blocks.GRAY_CONCRETE, var5, var7, var9 - 0.12F, var6, var8, 0.12F);

         for (float var15 : new float[]{0.9F, 3.3F, 5.7F}) {
            var0.block(Blocks.BLACK_CONCRETE, var5 - 0.03F, var7 - 0.03F, var15, var6 + 0.06F, var8 + 0.06F, 0.18F);
         }
      }

      return var0.build();
   }

   private static PartModel loiterRack() {
      PartModel.Builder var0 = PartModel.builder();

      for (int var1 = 0; var1 < 5; var1++) {
         float var2 = LauncherEntity.loiterLeft(var1);
         float var3 = LauncherEntity.loiterUp(var1);
         float var4 = var3 - 0.17F;
         var0.block(Blocks.GREEN_TERRACOTTA, var2 - 0.09F, var4 - 0.14F, -0.1F, 0.18F, 0.14F, 3.1F);
         var0.block(Blocks.IRON_BLOCK, var2 - 0.1F, var4, -0.1F, 0.04F, 0.04F, 3.1F);
         var0.block(Blocks.IRON_BLOCK, var2 + 0.06F, var4, -0.1F, 0.04F, 0.04F, 3.1F);
         var0.block(Blocks.GRAY_CONCRETE, var2 - 0.12F, var4, 0.15F, 0.24F, 0.08F, 0.35F);
         var0.block(Blocks.BLACK_CONCRETE, var2 - 0.06F, var4 + 0.02F, -0.05F, 0.12F, 0.12F, 0.2F);
      }

      float var7 = LauncherEntity.loiterUp(0) - 0.31F;
      float var8 = LauncherEntity.loiterUp(3) - 0.31F;

      for (float var6 : new float[]{0.1F, 1.4F, 2.7F}) {
         var0.block(Blocks.GRAY_CONCRETE, -1.2F, var7 - 0.08F, var6, 2.4F, 0.08F, 0.14F);
         var0.block(Blocks.GRAY_CONCRETE, -0.8F, var8 - 0.08F, var6, 1.6F, 0.08F, 0.14F);
         var0.block(Blocks.GREEN_TERRACOTTA, -0.8F, var7, var6, 0.1F, var8 - var7 - 0.08F, 0.14F);
         var0.block(Blocks.GREEN_TERRACOTTA, 0.7F, var7, var6, 0.1F, var8 - var7 - 0.08F, 0.14F);
      }

      return var0.build();
   }
}
