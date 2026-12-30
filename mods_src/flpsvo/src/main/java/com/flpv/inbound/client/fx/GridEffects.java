package com.flpv.inbound.client.fx;

import com.flpv.inbound.client.fx.particle.Fx;
import com.flpv.inbound.client.sound.Sources;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class GridEffects {
   private static final double FLASH_RANGE = 240.0;
   private static final int ARC = 14477567;
   private static final int ARC_EDGE = 5930239;
   private static final RandomSource RANDOM = RandomSource.create();

   private GridEffects() {
   }

   public static void failure(S2C.GridFailure var0) {
      final Vec3 var1 = var0.pos();
      final RandomSource var2 = RandomSource.create(var0.seed());
      final int[] var3 = new int[3 + var2.nextInt(2)];

      for (int var4 = 1; var4 < var3.length; var4++) {
         var3[var4] = var3[var4 - 1] + 3 + var2.nextInt(10);
      }

      Sources.play((SoundEvent)ModSounds.GRID_FAIL.get(), var1, Sources.GRID_FAIL, 0.95F + var2.nextFloat() * 0.1F);
      Effects.add(new Effects.Effect() {
         @Override
         public boolean tick(ClientLevel var1x, int var2x) {
            Vec3 var3x = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double var4 = var3x.distanceTo(var1);

            for (int var9 : var3) {
               if (var9 == var2x) {
                  GridEffects.arc(var1x, var1, var2, var4, var9 == 0 ? 1.0F : 0.6F);
               }
            }

            if (var2x < 40 && var2x % 2 == 0) {
               GridEffects.sparks(var1x, var1, var2, var2x < 10 ? 6 : 2);
            }

            if (var2x == 4) {
               FireSmoke.substation(var1x, BlockPos.containing(var1));
            }

            return var2x < 40;
         }
      });
   }

   private static void arc(ClientLevel var0, Vec3 var1, RandomSource var2, double var3, float var5) {
      Vec3 var6 = var1.add(var2.nextGaussian() * 0.4, 1.0 + var2.nextDouble(), var2.nextGaussian() * 0.4);
      Fx.flash().smooth().color(14477567, 5930239).size(10.0F * var5, 16.0F * var5).life(3).spawn(var0, var6);
      Fx.flash().smooth().color(16777215, 14477567).size(3.0F, 5.0F).life(2).spawn(var0, var6);
      LocalPlayer var7 = Minecraft.getInstance().player;
      if (var7 != null && !(var3 > 240.0)) {
         Vec3 var8 = var7.getEyePosition();
         boolean var9 = var0.clip(new ClipContext(var8, var6, Block.VISUAL, Fluid.NONE, var7)).getType() == Type.MISS;
         Flash.trigger((float)(1.0 - var3 / 240.0) * (var9 ? 0.45F : 0.15F) * var5, 0.45F, 14477567);
      }
   }

   private static void sparks(ClientLevel var0, Vec3 var1, RandomSource var2, int var3) {
      for (int var4 = 0; var4 < var3; var4++) {
         Fx.spark()
            .color(16777215, 8429823)
            .vel(var2.nextGaussian() * 0.35, 0.3 + var2.nextDouble() * 0.6, var2.nextGaussian() * 0.35)
            .life(12 + var2.nextInt(16))
            .gravity(0.05F)
            .spawn(var0, var1.add(0.0, 1.0, 0.0));
      }
   }

   public static void substation(BlockPos var0, boolean var1, boolean var2, float var3) {
      ClientLevel var4 = Minecraft.getInstance().level;
      if (var4 != null) {
         Vec3 var5 = new Vec3(var0.getX() + 0.5, var0.getY() + 0.9, var0.getZ() + 0.5);
         if (var1) {
            Sources.play((SoundEvent)ModSounds.GRID_HUM.get(), var5, Sources.GRID_HUM, var3);
         } else {
            FireSmoke.substation(var4, var0);
            if (var2) {
               Sources.play((SoundEvent)ModSounds.GRID_SPARK.get(), var5, Sources.GRID_SPARK, var3);
            }
         }
      }
   }

   public static void district(S2C.GridDistrict var0) {
      Sources.play(
         var0.on() ? (SoundEvent)ModSounds.GRID_POWER_UP.get() : (SoundEvent)ModSounds.GRID_POWER_DOWN.get(),
         var0.pos(),
         var0.on() ? Sources.GRID_POWER_UP : Sources.GRID_POWER_DOWN,
         0.9F + RANDOM.nextFloat() * 0.2F
      );
   }
}
