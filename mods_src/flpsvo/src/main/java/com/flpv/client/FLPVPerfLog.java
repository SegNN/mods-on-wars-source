package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVPerfLog {
   private static final long WINDOW_NS = 60000000000L;
   private static final long HITCH_NS = 250000000L;
   private static final long[] frames = new long[36000];
   private static int count;
   private static int hitches;
   private static long last;
   private static long windowStart;
   private static long worst;
   private static long lastHitchLog;

   private FLPVPerfLog() {
   }

   @SubscribeEvent
   public static void onRender(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         Minecraft var1 = Minecraft.getInstance();
         long var2 = System.nanoTime();
         if (var1.level != null && var1.player != null) {
            if (last != 0L) {
               long var4 = var2 - last;
               if (count < frames.length) {
                  frames[count++] = var4;
               }

               if (var4 > worst) {
                  worst = var4;
               }

               if (var4 > 250000000L && !var1.isPaused()) {
                  hitches++;
                  if (var2 - lastHitchLog < 2000000000L) {
                     last = var2;
                     return;
                  }

                  lastHitchLog = var2;
                  FLPV.LOGGER.warn("[FP-PERF] freeze {} ms | {}", var4 / 1000000L, context(var1));
               }
            } else {
               windowStart = var2;
            }

            last = var2;
            if (var2 - windowStart >= 60000000000L && count > 0) {
               long[] var14 = Arrays.copyOf(frames, count);
               Arrays.sort(var14);
               long var5 = 0L;

               for (int var7 = 0; var7 < count; var7++) {
                  var5 += var14[var7];
               }

               double var15 = count * 1.0E9 / Math.max(1L, var5);
               int var9 = Math.max(0, count - Math.max(1, count / 100));
               long var10 = 0L;

               for (int var12 = var9; var12 < count; var12++) {
                  var10 += var14[var12];
               }

               double var16 = (count - var9) * 1.0E9 / Math.max(1L, var10);
               FLPV.LOGGER
                  .info(
                     "[FP-PERF] 60s: fps avg {} | 1% low {} | worst frame {} ms | freezes {} | {}",
                     new Object[]{Math.round(var15), Math.round(var16), worst / 1000000L, hitches, context(var1)}
                  );
               count = 0;
               hitches = 0;
               worst = 0L;
               windowStart = var2;
            }
         } else {
            last = 0L;
            count = 0;
         }
      }
   }

   private static String context(Minecraft var0) {
      StringBuilder var1 = new StringBuilder(220);

      try {
         Runtime var2 = Runtime.getRuntime();
         long var3 = var2.totalMemory() - var2.freeMemory() >> 20;
         long var5 = var2.maxMemory() >> 20;
         var1.append("mem ").append(var3).append('/').append(var5).append(" MB");
         var1.append(" | view ").append(var0.options.getEffectiveRenderDistance());
         var1.append(" | shaders ").append(FLPVShaderPack.running() ? "on" : "off");
         var1.append(" | gui ").append((int)var0.getWindow().getGuiScale());
         var1.append(" | ").append(var0.getWindow().getWidth()).append('x').append(var0.getWindow().getHeight());
         if (var0.level != null) {
            var1.append(" | entities ").append(var0.level.getEntityCount());
         }

         var1.append(" | particles ").append(var0.particleEngine.countParticles());
         ClientPacketListener var7 = var0.getConnection();
         if (var7 != null && var0.player != null) {
            PlayerInfo var8 = var7.getPlayerInfo(var0.player.getUUID());
            if (var8 != null) {
               var1.append(" | ping ").append(var8.getLatency());
            }
         }

         if (var0.player != null) {
            if (var0.player.getVehicle() != null) {
               var1.append(" | in ").append(EntityType.getKey(var0.player.getVehicle().getType()));
            }

            ItemStack var11 = var0.player.getMainHandItem();
            if (!var11.isEmpty()) {
               String var9 = var11.hasTag() ? var11.getTag().getString("GunId") : "";
               var1.append(" | hand ").append(var9.isEmpty() ? ForgeRegistries.ITEMS.getKey(var11.getItem()) : var9);
               if (var11.hasTag() && var11.getTag().contains("FlpvSkin")) {
                  var1.append(" skin ").append(var11.getTag().getString("FlpvSkin"));
               }
            }
         }

         if (var0.screen != null) {
            var1.append(" | screen ").append(var0.screen.getClass().getSimpleName());
         }
      } catch (Throwable var10) {
         var1.append(" | ?").append(var10.getClass().getSimpleName());
      }

      return var1.toString();
   }
}
