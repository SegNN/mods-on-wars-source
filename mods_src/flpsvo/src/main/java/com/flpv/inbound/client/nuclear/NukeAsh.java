package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.fx.particle.FxBudget;
import com.flpv.inbound.client.fx.particle.FxPool;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class NukeAsh {
   private static final RandomSource RANDOM = RandomSource.create();
   static final double RADIUS = 20.0;
   static final int MAX_PER_TICK = 14;

   private NukeAsh() {
   }

   static void tick(ClientLevel var0, Vec3 var1, double var2, double var4, @Nullable ClientNuclear.Active var6) {
   }

   static void reset() {
   }

   static int alive() {
      return FxPool.INSTANCE.live(FxBudget.ASH);
   }
}
