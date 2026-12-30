package com.flpv.server;

import com.flpv.FLPV;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.ArrayDeque;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class AutosaveSpread {
   private static final long BUDGET = 2000000L;
   private static final int EVERY = 20 * Math.max(30, Integer.getInteger("flpv.autosaveSeconds", 120));
   private static final MethodHandle SAVE = find();
   private static final MethodHandle SAVE_PLAYER = findPlayer();
   private static final ArrayDeque<UUID> PLAYERS = new ArrayDeque<>();
   private static int interval = 6000;
   private static boolean now;
   private static long datAt;
   private final long[] chunks;
   private int next;

   public AutosaveSpread(ChunkMap var1) {
      LongArrayList var2 = new LongArrayList();

      for (ChunkHolder var4 : var1.getChunks()) {
         if (var4.wasAccessibleSinceLastSave()) {
            var2.add(var4.getPos().toLong());
         }
      }

      this.chunks = var2.toLongArray();
   }

   public static boolean isAutosave() {
      MinecraftServer var0 = ServerLifecycleHooks.getCurrentServer();
      return SAVE != null && var0 != null && var0.isRunning() && (now || var0.getTickCount() % interval == 0);
   }

   public static int every() {
      return interval = EVERY;
   }

   public static boolean skipsLevelDat() {
      long var0 = System.nanoTime();
      if (!now && datAt != 0L && var0 - datAt < 290000000000L && isAutosave()) {
         return true;
      } else {
         datAt = var0;
         return false;
      }
   }

   public static void now(MinecraftServer var0) {
      if (var0.isRunning()) {
         now = true;

         try {
            var0.saveEverything(true, false, false);
         } finally {
            now = false;
         }
      }
   }

   public static boolean players(PlayerList var0) {
      if (SAVE_PLAYER != null && isAutosave()) {
         for (ServerPlayer var2 : var0.getPlayers()) {
            if (!PLAYERS.contains(var2.getUUID())) {
               PLAYERS.add(var2.getUUID());
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static void step(MinecraftServer var0) {
      if (!PLAYERS.isEmpty()) {
         PlayerList var1 = var0.getPlayerList();

         UUID var2;
         try {
            while ((var2 = PLAYERS.poll()) != null) {
               ServerPlayer var3 = var1.getPlayer(var2);
               if (var3 != null) {
                  SAVE_PLAYER.invokeExact((PlayerList)var1, (ServerPlayer)var3);
                  return;
               }
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.error("[FLPV] autosave of a player failed", var4);
         }
      }
   }

   public boolean tick(ChunkMap var1) {
      long var2 = System.nanoTime();

      try {
         while (this.next < this.chunks.length && System.nanoTime() - var2 < 2000000L) {
            ChunkHolder var4 = var1.getVisibleChunkIfPresent(this.chunks[this.next++]);
            if (var4 != null) {
               boolean var5 = (boolean)SAVE.invokeExact((ChunkMap)var1, (ChunkHolder)var4);
            }
         }
      } catch (Throwable var6) {
         FLPV.LOGGER.error("[FLPV] autosave of a chunk failed", var6);
      }

      return this.next >= this.chunks.length;
   }

   private static MethodHandle findPlayer() {
      try {
         return MethodHandles.lookup().unreflect(ObfuscationReflectionHelper.findMethod(PlayerList.class, "m_6765_", new Class[]{ServerPlayer.class}));
      } catch (Throwable var1) {
         FLPV.LOGGER.warn("[FLPV] the autosave of the players stays the game's own: {}", var1.toString());
         return null;
      }
   }

   private static MethodHandle find() {
      try {
         return MethodHandles.lookup().unreflect(ObfuscationReflectionHelper.findMethod(ChunkMap.class, "m_198874_", new Class[]{ChunkHolder.class}));
      } catch (Throwable var1) {
         FLPV.LOGGER.warn("[FLPV] the autosave stays the game's own: {}", var1.toString());
         return null;
      }
   }
}
