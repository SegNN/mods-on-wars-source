package com.fullfud.fullfud.core;

import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class RebJamming {
   public static final double MAX_RANGE = 400.0;
   public static final double JAMMER_POWER = 0.4;
   public static final double MASKED_FACTOR = 0.2;
   public static final double FPV_LINK_POWER = 1.0;
   public static final double SHAHED_LINK_POWER = 25.0;
   public static final double CLEAR_RATIO = 0.25;
   public static final double LOST_RATIO = 1.5;
   private static final double MIN_LINK_DISTANCE = 4.0;
   private static final double MIN_JAMMER_DISTANCE = 1.0;

   private RebJamming() {
   }

   public static double ratio(double linkDistance, double jammerDistance, double linkPower, boolean masked) {
      double link = Math.max(4.0, linkDistance);
      double jammer = Math.max(1.0, jammerDistance);
      double power = 0.4 * (masked ? 0.2 : 1.0) / Math.max(1.0E-6, linkPower);
      return power * (link / jammer) * (link / jammer);
   }

   public static float severity(double ratio) {
      if (!Double.isFinite(ratio)) {
         return ratio > 0.0 ? 1.0F : 0.0F;
      } else {
         float t = (float)Mth.clamp((ratio - 0.25) / 1.25, 0.0, 1.0);
         return t * t * (3.0F - 2.0F * t);
      }
   }

   public static boolean isActive(RebEmitterEntity jammer) {
      return jammer != null && !jammer.isRemoved() && jammer.hasBattery() && jammer.getChargeTicks() > 0 && jammer.hasFinishedStartup();
   }

   public static float severityAt(Level level, Vec3 receiver, double linkDistance, double linkPower) {
      if (level != null && receiver != null && Double.isFinite(linkDistance)) {
         double total = 0.0;

         for (RebEmitterEntity jammer : DroneEntityIndex.rebs(level)) {
            if (isActive(jammer)) {
               Vec3 antenna = jammer.position().add(0.0, jammer.getBbHeight(), 0.0);
               double distance = antenna.distanceTo(receiver);
               if (!(distance > 400.0)) {
                  boolean masked = level.clip(new ClipContext(antenna, receiver, Block.COLLIDER, Fluid.NONE, null)).getType() != Type.MISS;
                  total += ratio(linkDistance, distance, linkPower, masked);
               }
            }
         }

         return severity(total);
      } else {
         return 0.0F;
      }
   }
}
