package com.flpv.compat.c4;

import com.flpv.FLPVSoundEvents;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class FLPVC4Phone {
   public static final int MIN_GAP_TICKS = 6;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
   public static volatile int beeps;
   public static volatile Vec3 lastAt;

   private FLPVC4Phone() {
   }

   public static boolean beep(ServerPlayer var0) {
      long var1 = var0.level().getGameTime();
      Long var3 = LAST.get(var0.getUUID());
      if (var3 != null && var1 - var3 >= 0L && var1 - var3 < 6L) {
         return false;
      } else {
         LAST.put(var0.getUUID(), var1);
         Vec3 var4 = new Vec3(var0.getX(), var0.getEyeY() - 0.4, var0.getZ());
         var0.level()
            .playSound(null, var4.x, var4.y, var4.z, (SoundEvent)FLPVSoundEvents.C4_PHONE_BEEP.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
         beeps++;
         lastAt = var4;
         return true;
      }
   }

   public static void resetForTests() {
      LAST.clear();
      beeps = 0;
      lastAt = null;
   }
}
