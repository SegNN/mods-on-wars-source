package com.flpv.client.sound;

import com.flpv.client.FLPVClientData;
import com.flpv.data.AirstrikeTrack;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class FLPVAirstrikeSoundClientHelper {
   private static final Map<Integer, FLPVAirstrikeMissileSound> ACTIVE_TRACK_SOUNDS = new HashMap<>();

   private FLPVAirstrikeSoundClientHelper() {
   }

   public static void clientTick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null) {
         List<AirstrikeTrack> var1 = FLPVClientData.airstrikes();
         HashMap var2 = new HashMap();

         for (AirstrikeTrack var4 : var1) {
            if (var4.id() >= 0 && !var4.isImpacted() && var4.secondsLeft() > 0.05F) {
               var2.put(var4.id(), var4);
            }
         }

         Iterator var9 = ACTIVE_TRACK_SOUNDS.entrySet().iterator();

         while (var9.hasNext()) {
            Entry var10 = (Entry)var9.next();
            int var5 = (Integer)var10.getKey();
            FLPVAirstrikeMissileSound var6 = (FLPVAirstrikeMissileSound)var10.getValue();
            boolean var7 = var2.containsKey(var5) && !var6.isStopped();
            if (!var7) {
               if (var0.getSoundManager() != null && !var6.isStopped()) {
                  var0.getSoundManager().stop(var6);
               }

               var9.remove();
            }
         }

         for (AirstrikeTrack var12 : var1) {
            if (var12.id() >= 0 && !var12.isImpacted() && !(var12.secondsLeft() <= 0.05F)) {
               FLPVAirstrikeMissileSound var13 = ACTIVE_TRACK_SOUNDS.get(var12.id());
               if (var13 == null || var13.isStopped() || var0.getSoundManager() != null && !var0.getSoundManager().isActive(var13)) {
                  Vec3 var14 = var12.trajectory().positionAt(var12.trajectory().progress(var12.elapsedTicks()));
                  FLPVAirstrikeMissileSound var8 = new FLPVAirstrikeMissileSound(var12.id(), var14);
                  ACTIVE_TRACK_SOUNDS.put(var12.id(), var8);
                  if (var0.getSoundManager() != null) {
                     var0.getSoundManager().play(var8);
                  }
               }
            }
         }
      } else {
         stopAll();
      }
   }

   public static void stopAll() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0 != null && var0.getSoundManager() != null) {
         for (FLPVAirstrikeMissileSound var2 : ACTIVE_TRACK_SOUNDS.values()) {
            var0.getSoundManager().stop(var2);
         }
      }

      ACTIVE_TRACK_SOUNDS.clear();
   }
}
