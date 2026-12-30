package com.flpv.kpz;

import com.flpv.knock.FLPVKnockState;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class FLPVCuffHold {
   static final double DRIFT = 1.0;
   static final double TELEPORT = 12.0;
   static final int THROWN = 40;
   private static final Map<UUID, Vec3> AT = new HashMap<>();
   private static final Map<UUID, Integer> THROWN_UNTIL = new HashMap<>();

   private FLPVCuffHold() {
   }

   public static boolean ranAway(Vec3 var0, Vec3 var1) {
      double var2 = Math.hypot(var1.x - var0.x, var1.z - var0.z);
      return var2 > 1.0 && var2 < 12.0 && Math.abs(var1.y - var0.y) < 3.0;
   }

   static void tick(ServerPlayer var0, boolean var1, boolean var2) {
      UUID var3 = var0.getUUID();
      int var4 = var0.server.getTickCount();
      if (var0.hurtTime > 0) {
         THROWN_UNTIL.put(var3, var4 + 40);
      }

      if (var2) {
         Integer var5 = THROWN_UNTIL.get(var3);
         boolean var6 = var1
            || !var0.isAlive()
            || var0.isSpectator()
            || var0.isCreative()
            || var0.isPassenger()
            || var0.isInWaterOrBubble()
            || FLPVKnockState.isKnocked(var3)
            || FLPVCuffLadder.climbing(var0)
            || var5 != null && var4 < var5 && var5 - var4 <= 40;
         Vec3 var7 = AT.get(var3);
         Vec3 var8 = var0.position();
         if (!var6 && var7 != null && ranAway(var7, var8)) {
            var0.connection.teleport(var7.x, var7.y, var7.z, var0.getYRot(), var0.getXRot());
            var0.setDeltaMovement(Vec3.ZERO);
         } else {
            AT.put(var3, var8);
         }
      }
   }

   static void keep(Collection<UUID> var0) {
      AT.keySet().retainAll(var0);
      THROWN_UNTIL.keySet().retainAll(var0);
   }
}
