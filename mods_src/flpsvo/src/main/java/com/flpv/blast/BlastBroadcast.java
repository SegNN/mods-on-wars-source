package com.flpv.blast;

import com.flpv.inbound.warhead.Warheads;
import com.flpv.network.FLPVNetwork;
import java.lang.reflect.Field;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.network.PacketDistributor;

public final class BlastBroadcast {
   public static final int KIND_GENERIC = 0;
   public static final int KIND_VEHICLE = 1;
   public static int vehicleDepth;
   private static int sentThisTick;
   private static Field radius;

   private BlastBroadcast() {
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.START) {
         sentThisTick = 0;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDetonate(Detonate var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && sentThisTick < 12) {
         Explosion var12 = var0.getExplosion();

         try {
            if (Warheads.inboundExplosion(var12)) {
               return;
            }
         } catch (Throwable var11) {
         }

         float var3 = radiusOf(var12);
         if (var3 >= 1.0F || (vehicleDepth > 0 && var3 > 0.0F)) {
            sentThisTick++;
            Vec3 var4 = var12.getPosition();
            int var5 = vehicleDepth > 0 ? 1 : 0;
            double var6 = Math.min(1200.0, 220.0 + var3 * 120.0);
            BlastFxS2CPacket var8 = new BlastFxS2CPacket((float)var4.x, (float)var4.y, (float)var4.z, var3, var5);

            for (ServerPlayer var10 : var1.players()) {
               if (var10.distanceToSqr(var4) <= var6 * var6) {
                  FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var10), var8);
               }
            }
         }
      }
   }

   private static float radiusOf(Explosion var0) {
      try {
         if (radius == null) {
            radius = ObfuscationReflectionHelper.findField(Explosion.class, "f_46017_");
         }

         return radius.getFloat(var0);
      } catch (Throwable var2) {
         return 4.0F;
      }
   }
}
