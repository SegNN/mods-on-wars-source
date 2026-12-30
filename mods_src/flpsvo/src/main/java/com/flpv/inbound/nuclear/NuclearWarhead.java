package com.flpv.inbound.nuclear;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.nuclear.model.BurnInjury;
import com.flpv.inbound.nuclear.model.FireballModel;
import com.flpv.inbound.nuclear.model.PromptRadiationModel;
import com.flpv.inbound.nuclear.model.ThermalModel;
import com.flpv.inbound.nuclear.model.Yield;
import com.flpv.inbound.nuclear.radiation.FlashBurns;
import com.flpv.inbound.nuclear.radiation.FlashEyes;
import com.flpv.inbound.nuclear.radiation.Shielding;
import com.flpv.inbound.nuclear.world.NukeSeen;
import com.flpv.inbound.nuclear.world.ThermalShadow;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModDamageTypes;
import com.flpv.inbound.util.Terrain;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class NuclearWarhead {
   public static final boolean IGNITES_FIRES = false;
   private static final boolean SCENARIO = System.getProperty("inbound.scenario") != null;
   private static final double NEAR_TERRAIN = 512.0;
   private static final double TERRAIN_STEP = 8.0;
   private static final long SCENARIO_SEED = 1558684944L;
   public static final boolean CUT = true;

   private NuclearWarhead() {
   }

   public static Detonation detonate(ServerLevel var0, Vec3 var1, double var2, boolean var4, @Nullable UUID var5) {
      return detonate(var0, var1, var2, var4, var5, (float)InboundConfig.SERVER.effectsScale());
   }

   public static Detonation detonate(ServerLevel var0, Vec3 var1, double var2, boolean var4, @Nullable UUID var5, float var6) {
      return null;
   }

   public static Detonation geometry(ServerLevel var0, Vec3 var1, double var2, boolean var4, float var5) {
      Terrain.Surface var6 = ground(var0, Mth.floor(var1.x), Mth.floor(var1.z));
      double var7 = var6 != null ? Math.min((double)var6.y(), var1.y) : var1.y;
      if (var7 <= var0.getMinBuildHeight()) {
         var7 = var1.y;
      }

      double var9 = var4 ? Yield.optimalBurstHeight(var2) * var5 : 0.0;
      boolean var11 = var9 / var5 < FireballModel.maxRadius(var2, true);
      float var12 = (float)(var0.isThundering() ? 1000.0 : (var0.isRaining() ? 5000.0 : 20000.0));
      return new Detonation(
         -1,
         new Vec3(var1.x, var7 + var9, var1.z),
         var7,
         var2,
         var11,
         0L,
         0.0F,
         0.0F,
         var12,
         0L,
         var5,
         false,
         (float)InboundConfig.SERVER.waveSpeed()
      );
   }

   public static Vec3 surfaceAt(ServerLevel var0, Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      Terrain.Surface var3 = ground(var0, var2.getX(), var2.getZ());
      return var3 == null ? var1 : new Vec3(var1.x, var3.y(), var1.z);
   }

   @Nullable
   private static Terrain.Surface ground(ServerLevel var0, int var1, int var2) {
      Terrain.Surface var3 = Terrain.estimate(var0, Types.MOTION_BLOCKING_NO_LEAVES, var1, var2, Terrain.Allowed.CHUNK);
      return var3.source() == Terrain.Source.CHUNK ? var3 : null;
   }

   public static double exposureRange(Detonation var0) {
      double var1 = var0.blocks(ThermalModel.rangeForFluence(BurnInjury.lowest(var0.yieldKt()), var0.yieldKt(), var0.surface(), var0.visibility()));
      double var3 = var0.blocks(radiusForDose(var0.yieldKt(), 50.0));
      return Math.max(var1, var3);
   }

   public static boolean expose(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3) {
      return expose(var0, var1, var2, var3, false);
   }

   public static boolean expose(ServerLevel var0, Detonation var1, LivingEntity var2, @Nullable Entity var3, boolean var4) {
      if (!var2.isAlive()) {
         return false;
      } else {
         if (!(var2 instanceof Player)) {
            NukeSeen var5 = ModAttachments.get(var2, ModAttachments.NUKE_SEEN);
            if (var5.pulsed(var1.id())) {
               return false;
            }

            ModAttachments.set(var2, ModAttachments.NUKE_SEEN, var5.withPulse(var1.id()));
         }

         if (!(var2 instanceof Player var10 && (var10.isCreative() || var10.isSpectator()))) {
            Vec3 var11 = var2.getEyePosition();
            if (sees(var0, var1, var2)) {
               if (var2 instanceof ServerPlayer var6) {
                  FlashEyes.flash(var0, var1, var6, var3);
               }

               FlashBurns.burn(var0, var1, var2, var1.fluence(var11), var3, false);
               if (!var4) {
                  MobPanic.flash(var1, var2, var0.getGameTime());
               }
            }

            double var12 = PromptRadiationModel.doseRem(Math.max(1.0, var1.metres(var11.distanceTo(var1.burst()))), var1.yieldKt());
            if (var12 < 1.0) {
               return true;
            } else {
               var12 *= Shielding.prompt(var0, var11, var1.burst());
               if (var12 < 1.0) {
                  return true;
               } else {
                  float var8 = (float)(var12 / 100.0);
                  if (!(var2 instanceof ServerPlayer var9)) {
                     if (var12 >= 1000.0) {
                        var2.hurt(ModDamageTypes.source(var0, ModDamageTypes.RADIATION, (Entity)null, var3), Float.MAX_VALUE);
                     } else if (var12 >= 400.0) {
                        var2.hurt(ModDamageTypes.source(var0, ModDamageTypes.RADIATION, (Entity)null, var3), var2.getMaxHealth() * 0.5F);
                     }
                  }

                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   public static boolean sees(Level var0, Detonation var1, LivingEntity var2) {
      Vec3 var3 = var2.getEyePosition();
      Vec3 var4 = var1.burst().subtract(var3);
      double var5 = var4.length();
      Vec3 var7 = var3.add(var4.scale(Math.min(1.0, 48.0 / Math.max(var5, 0.001))));
      if (Terrain.readyAlong(var0, var3, var7) && var0.clip(new ClipContext(var3, var7, Block.VISUAL, Fluid.NONE, var2)).getType() != Type.MISS) {
         return false;
      } else {
         Vec3 var8 = Terrain.readyUntil(var0, var7, var3.add(var4.scale(Math.min(1.0, 512.0 / Math.max(var5, 0.001)))));
         Vec3 var9 = var8.subtract(var7);
         double var10 = 8.0;

         for (double var12 = var9.length(); var10 < var12; var10 += 8.0) {
            Vec3 var14 = var7.add(var9.scale(var10 / var12));
            if (Terrain.height(var0, Types.MOTION_BLOCKING, Mth.floor(var14.x), Mth.floor(var14.z)) > var14.y + 0.5) {
               return false;
            }
         }

         return ThermalShadow.visible(var0, var1.burst(), var7);
      }
   }

   private static double radiusForDose(double var0, double var2) {
      double var4 = 1.0;
      double var6 = 100000.0;

      for (int var8 = 0; var8 < 60; var8++) {
         double var9 = Math.sqrt(var4 * var6);
         if (PromptRadiationModel.doseRem(var9, var0) > var2) {
            var4 = var9;
         } else {
            var6 = var9;
         }
      }

      return var4;
   }
}
