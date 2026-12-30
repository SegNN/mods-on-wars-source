package com.flpv.server.interaction;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class FLPVRecruiterVoice {
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
   private static final long COOLDOWN_MS = 15000L;

   private FLPVRecruiterVoice() {
   }

   public static void say(ServerPlayer var0, String var1) {
      long var2 = System.currentTimeMillis();
      Long var4 = LAST.get(var0.getUUID());
      if (var4 == null || var2 - var4 >= 15000L) {
         LAST.put(var0.getUUID(), var2);
         if (LAST.size() > 512) {
            LAST.entrySet().removeIf(var2x -> var2 - var2x.getValue() > 15000L);
         }

         var0.playNotifySound(SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "recruiter." + var1)), SoundSource.VOICE, 1.0F, 1.0F);
      }
   }
}
