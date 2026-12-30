package com.flpv.inbound.compat;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.Event;

public final class Forge120TickBridge {
   public static void level(LevelTickEvent var0) {
      MinecraftForge.EVENT_BUS
         .post(
            (Event)(var0.phase == Phase.START
               ? new com.flpv.inbound.compat.mc120.LevelTickEvent.Pre(var0.level)
               : new com.flpv.inbound.compat.mc120.LevelTickEvent.Post(var0.level))
         );
   }

   public static void server(ServerTickEvent var0) {
      if (var0.phase == Phase.START) {
         Forge120ChunkSendRetry.tick();
      }

      MinecraftForge.EVENT_BUS
         .post(
            (Event)(var0.phase == Phase.START
               ? new com.flpv.inbound.compat.mc120.ServerTickEvent.Pre(var0.getServer(), var0.haveTime())
               : new com.flpv.inbound.compat.mc120.ServerTickEvent.Post(var0.getServer(), var0.haveTime()))
         );
   }

   public static void player(PlayerTickEvent var0) {
      MinecraftForge.EVENT_BUS
         .post(
            (Event)(var0.phase == Phase.START
               ? new com.flpv.inbound.compat.mc120.PlayerTickEvent.Pre(var0.player)
               : new com.flpv.inbound.compat.mc120.PlayerTickEvent.Post(var0.player))
         );
   }

   public static void client(ClientTickEvent var0) {
      MinecraftForge.EVENT_BUS
         .post(
            (Event)(var0.phase == Phase.START
               ? new com.flpv.inbound.compat.mc120.ClientTickEvent.Pre()
               : new com.flpv.inbound.compat.mc120.ClientTickEvent.Post())
         );
   }

   private Forge120TickBridge() {
   }
}
