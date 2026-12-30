package com.flpv.server;

import com.flpv.FLPV;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.timeout.ReadTimeoutHandler;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class FLPVPatience {
   public static final int SECONDS = Math.max(30, Integer.getInteger("flpv.patienceSeconds", 120));
   private static final float DEAD = 5.0F;
   private static final MethodHandle PENDING = pending();

   private FLPVPatience() {
   }

   public static FLPVPatience.Clock longer(Connection var0) {
      Channel var1 = var0 == null ? null : var0.channel();
      if (SECONDS > 30 && var1 != null) {
         try {
            ChannelHandler var2 = var1.pipeline().get("timeout");
            if (var2 instanceof FLPVPatience.Clock var5) {
               return var5;
            } else if (!(var2 instanceof ReadTimeoutHandler)) {
               return null;
            } else {
               FLPVPatience.Clock var3 = new FLPVPatience.Clock();
               var1.pipeline().replace("timeout", "timeout", var3);
               return var3;
            }
         } catch (RuntimeException var4) {
            return null;
         }
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.connection != null) {
         longer(var1.connection.connection);
      }
   }

   public static void back(PlayerList var0, GameProfile var1) {
      ServerPlayer var2 = var0.getPlayer(UUIDUtil.getOrCreatePlayerUUID(var1));
      if (var2 != null && var2.connection != null) {
         Connection var3 = var2.connection.connection;
         Channel var4 = var3.channel();
         if (var4 != null && var4.pipeline().get("timeout") instanceof FLPVPatience.Clock var5 && !(var5.silent() < 5.0F)) {
            FLPV.LOGGER.info("[FLPV] {} is back, his old connection was silent for {} s and is closed", var1.getName(), Math.round(var5.silent()));
            var4.close();
         }
      }
   }

   public static long keepAlive(ServerGamePacketListenerImpl var0, long var1) {
      if (SECONDS > 30 && PENDING != null) {
         try {
            return (boolean)PENDING.invokeExact((ServerGamePacketListenerImpl)var0) ? Math.max(var1, SECONDS * 1000L) : var1;
         } catch (Throwable var4) {
            return var1;
         }
      } else {
         return var1;
      }
   }

   private static MethodHandle pending() {
      try {
         return MethodHandles.lookup().unreflectGetter(ObfuscationReflectionHelper.findField(ServerGamePacketListenerImpl.class, "f_9748_"));
      } catch (Throwable var1) {
         FLPV.LOGGER.warn("[FLPV] the keep-alive stays the game's own: {}", var1.toString());
         return null;
      }
   }

   public static final class Clock extends ReadTimeoutHandler {
      private volatile long heard = System.nanoTime();

      Clock() {
         super(FLPVPatience.SECONDS);
      }

      public void channelRead(ChannelHandlerContext var1, Object var2) throws Exception {
         this.heard = System.nanoTime();
         super.channelRead(var1, var2);
      }

      public float silent() {
         return (float)(System.nanoTime() - this.heard) / 1.0E9F;
      }
   }
}
