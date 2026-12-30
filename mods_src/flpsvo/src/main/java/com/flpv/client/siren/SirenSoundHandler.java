package com.flpv.client.siren;

import com.flpv.siren.SirenBlockEntity;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;

public final class SirenSoundHandler {
   static final float STOP_SPEED = 0.03F;
   private static final float START_SPEED = 0.05F;
   private static final Map<SirenBlockEntity, EnumMap<SirenSoundInstance.Layer, SirenSoundInstance>> PLAYING = new WeakHashMap<>();
   private static final Map<SirenBlockEntity, Long> RETRY_AT = new WeakHashMap<>();

   private SirenSoundHandler() {
   }

   public static void ensurePlaying(SirenBlockEntity var0) {
      if (!(var0.getSpeedFraction() <= 0.05F) && var0.getLevel() != null) {
         SoundManager var1 = Minecraft.getInstance().getSoundManager();
         EnumMap var2 = PLAYING.computeIfAbsent(var0, var0x -> new EnumMap<>(SirenSoundInstance.Layer.class));
         boolean var3 = false;

         for (SirenSoundInstance.Layer var7 : SirenSoundInstance.Layer.values()) {
            SirenSoundInstance var8 = (SirenSoundInstance)var2.get(var7);
            if (var8 == null || var8.isStopped() || !var1.isActive(var8)) {
               var3 = true;
            }
         }

         if (var3) {
            long var13 = var0.getLevel().getGameTime();
            Long var14 = RETRY_AT.get(var0);
            if (var14 == null || var13 >= var14) {
               RETRY_AT.put(var0, var13 + 20L);

               for (SirenSoundInstance.Layer var10 : SirenSoundInstance.Layer.values()) {
                  SirenSoundInstance var11 = (SirenSoundInstance)var2.get(var10);
                  if (var11 == null || var11.isStopped() || !var1.isActive(var11)) {
                     if (var11 != null) {
                        var1.stop(var11);
                     }

                     SirenSoundInstance var12 = new SirenSoundInstance(var0, var10);
                     var2.put(var10, var12);
                     var1.play(var12);
                  }
               }
            }
         }
      }
   }
}
