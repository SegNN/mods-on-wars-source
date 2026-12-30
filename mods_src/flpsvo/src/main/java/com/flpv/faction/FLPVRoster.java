package com.flpv.faction;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVTeams;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRoster {
   private static final Map<UUID, FLPVRoster.Member> MEMBERS = new HashMap<>();
   private static boolean loaded;
   private static boolean dirty;
   private static long lastFlush;

   private FLPVRoster() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("roster.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVRoster.FileState var0 = FLPVJson.read(file(), FLPVRoster.FileState.class);
         if (var0 != null && var0.members != null) {
            for (Entry var2 : var0.members.entrySet()) {
               try {
                  MEMBERS.put(UUID.fromString((String)var2.getKey()), (FLPVRoster.Member)var2.getValue());
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   public static synchronized void flush() {
      if (dirty) {
         dirty = false;
         FLPVRoster.FileState var0 = new FLPVRoster.FileState();

         for (Entry var2 : MEMBERS.entrySet()) {
            var0.members.put(((UUID)var2.getKey()).toString(), (FLPVRoster.Member)var2.getValue());
         }

         FLPVJson.write(file(), var0, false);
      }
   }

   public static synchronized void resetForTests() {
      loaded = true;
      MEMBERS.clear();
      dirty = true;
      flush();
   }

   public static synchronized void record(UUID var0, String var1, FLPVTeam var2) {
      ensureLoaded();
      if (var2 != null && var2.isPlayable()) {
         FLPVRoster.Member var3 = MEMBERS.get(var0);
         long var4 = System.currentTimeMillis();
         if (var3 == null) {
            var3 = new FLPVRoster.Member();
            var3.joined = var4;
            MEMBERS.put(var0, var3);
         } else if (!var2.configName().equals(var3.team)) {
            var3.joined = var4;
         }

         var3.team = var2.configName();
         if (var1 != null && !var1.isBlank()) {
            var3.name = var1;
         }

         var3.seen = var4;
         dirty = true;
         flush();
      }
   }

   public static synchronized void remove(UUID var0) {
      ensureLoaded();
      if (MEMBERS.remove(var0) != null) {
         dirty = true;
         flush();
      }
   }

   public static synchronized boolean has(UUID var0) {
      ensureLoaded();
      return MEMBERS.containsKey(var0);
   }

   public static synchronized FLPVRoster.Member get(UUID var0) {
      ensureLoaded();
      return MEMBERS.get(var0);
   }

   public static synchronized int count(FLPVTeam var0) {
      ensureLoaded();
      int var1 = 0;

      for (Entry var3 : MEMBERS.entrySet()) {
         if (var0.configName().equals(((FLPVRoster.Member)var3.getValue()).team) && !FLPVPmcFaction.isMember((UUID)var3.getKey())) {
            var1++;
         }
      }

      return var1;
   }

   public static synchronized List<Entry<UUID, FLPVRoster.Member>> members(FLPVTeam var0) {
      ensureLoaded();
      ArrayList<Entry<UUID, FLPVRoster.Member>> var1 = new ArrayList<>();

      for (Entry var3 : MEMBERS.entrySet()) {
         if (var0.configName().equals(((FLPVRoster.Member)var3.getValue()).team)) {
            var1.add(Map.entry((UUID)var3.getKey(), (FLPVRoster.Member)var3.getValue()));
         }
      }

      var1.sort((var0x, var1x) -> Long.compare(((FLPVRoster.Member)var0x.getValue()).joined, ((FLPVRoster.Member)var1x.getValue()).joined));
      return var1;
   }

   public static void syncOnline(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         FLPVTeam var3 = FLPVTeams.teamOf(var2);
         if (var3.isPlayable() && !has(var2.getUUID())) {
            record(var2.getUUID(), var2.getGameProfile().getName(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         synchronized (FLPVRoster.class) {
            ensureLoaded();
            FLPVRoster.Member var3 = MEMBERS.get(var1.getUUID());
            if (var3 != null) {
               var3.seen = System.currentTimeMillis();
               var3.name = var1.getGameProfile().getName();
               dirty = true;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         long var1 = System.currentTimeMillis();
         if (var1 - lastFlush >= 60000L) {
            lastFlush = var1;
            flush();
         }
      }
   }

   private static final class FileState {
      Map<String, FLPVRoster.Member> members = new HashMap<>();
   }

   public static final class Member {
      public String name = "";
      public String team = "";
      public long joined;
      public long seen;
   }
}
