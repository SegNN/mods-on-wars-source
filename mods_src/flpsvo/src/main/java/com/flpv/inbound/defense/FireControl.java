package com.flpv.inbound.defense;

import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FireControl {
   private FireControl() {
   }

   @Nullable
   public static Radar.Track pick(List<Radar.Track> var0, DefenseWorld var1) {
      for (Radar.Track var3 : var0) {
         if (var3.engageable() && !var1.engaged(var3.id())) {
            return var3;
         }
      }

      return null;
   }

   public static Interceptor launch(ServerLevel var0, Vec3 var1, Radar.Track var2, @Nullable UUID var3, String var4, InterceptorSpec var5) {
      return DefenseWorld.get(var0).launch(var0, var1, var2, var3, var4, var5);
   }
}
