package com.flpv.server.admin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVAuthStorage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.ItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangeGameModeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVCreativeLog {
   public static final String APP = "admc";
   public static final int C_LIST = 1;
   public static final int C_LINES = 2;
   public static final int S_LIST = 1;
   public static final int S_LINES = 2;
   public static final String TAKE = "take";
   public static final String DROP = "drop";
   public static final String GONE = "gone";
   private static final int KEEP = 300;
   private static final int MAX_LINES = 600;
   private static final int EVERY = 5;
   private static FLPVCreativeLog.FileState state;
   private static final Map<UUID, FLPVCreativeLog.Session> OPEN = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<String, Integer>> LAST = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<String, Integer>> PICKED = new ConcurrentHashMap<>();
   private static final Map<UUID, List<ItemEntity>> TOSSED = new ConcurrentHashMap<>();
   private static boolean dirty;

   private FLPVCreativeLog() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("creative_log.json");
   }

   private static synchronized FLPVCreativeLog.FileState st() {
      if (state == null) {
         FLPVCreativeLog.FileState var0 = null;

         try {
            var0 = FLPVJson.read(file(), FLPVCreativeLog.FileState.class);
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Creative log could not be read: {}", var3.toString());
         }

         if (var0 == null) {
            var0 = new FLPVCreativeLog.FileState();
         }

         if (var0.sessions == null) {
            var0.sessions = new ArrayList<>();
         }

         for (FLPVCreativeLog.Session var2 : var0.sessions) {
            if (var2.lines == null) {
               var2.lines = new ArrayList<>();
            }

            if (var2.end == 0L) {
               var2.end = var2.lines.isEmpty() ? var2.start : var2.lines.get(var2.lines.size() - 1).time;
            }
         }

         state = var0;
      }

      return state;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), st(), true);
      dirty = false;
   }

   static String key(ItemStack var0) {
      ResourceLocation var1 = ForgeRegistries.ITEMS.getKey(var0.getItem());
      return (var1 == null ? "?" : var1.toString()) + "|" + var0.getHoverName().getString();
   }

   private static Map<String, Integer> snapshot(ServerPlayer var0) {
      HashMap<String, Integer> var1 = new HashMap<>();
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         if (!var4.isEmpty()) {
            var1.merge(key(var4), var4.getCount(), Integer::sum);
         }
      }

      ItemStack var5 = var0.containerMenu == null ? ItemStack.EMPTY : var0.containerMenu.getCarried();
      if (!var5.isEmpty()) {
         var1.merge(key(var5), var5.getCount(), Integer::sum);
      }

      return var1;
   }

   private static synchronized void write(FLPVCreativeLog.Session var0, String var1, String var2, int var3, long var4) {
      if (var3 > 0) {
         int var6 = var2.indexOf(124);
         String var7 = var6 < 0 ? var2 : var2.substring(0, var6);
         String var8 = var6 < 0 ? var2 : var2.substring(var6 + 1);
         FLPVCreativeLog.Line var9 = var0.lines.isEmpty() ? null : var0.lines.get(var0.lines.size() - 1);
         if (var9 != null && var9.kind.equals(var1) && var9.item.equals(var7) && var9.name.equals(var8) && var4 - var9.time < 60000L) {
            var9.count += var3;
            var9.time = var4;
         } else if (var0.lines.size() < 600) {
            FLPVCreativeLog.Line var10 = new FLPVCreativeLog.Line();
            var10.time = var4;
            var10.kind = var1;
            var10.item = var7;
            var10.name = var8;
            var10.count = var3;
            var0.lines.add(var10);
         }

         dirty = true;
      }
   }

   private static synchronized FLPVCreativeLog.Session open(ServerPlayer var0, String var1) {
      FLPVCreativeLog.Session var2 = OPEN.get(var0.getUUID());
      if (var2 != null) {
         return var2;
      } else {
         FLPVCreativeLog.FileState var3 = st();
         var2 = new FLPVCreativeLog.Session();
         var2.id = var3.nextId++;
         var2.uuid = var0.getUUID().toString();
         var2.name = var0.getGameProfile().getName();
         var2.start = System.currentTimeMillis();
         var2.how = var1;
         var3.sessions.add(var2);

         while (var3.sessions.size() > 300) {
            var3.sessions.remove(0);
         }

         OPEN.put(var0.getUUID(), var2);
         LAST.put(var0.getUUID(), snapshot(var0));
         PICKED.remove(var0.getUUID());
         TOSSED.remove(var0.getUUID());
         save();
         FLPVActionLog.log(var2.name, var2.name, "Креатив: вошёл", var1);
         return var2;
      }
   }

   private static synchronized void close(ServerPlayer var0) {
      FLPVCreativeLog.Session var1 = OPEN.remove(var0.getUUID());
      if (var1 != null) {
         look(var0, var1, System.currentTimeMillis());
         var1.end = System.currentTimeMillis();
         LAST.remove(var0.getUUID());
         PICKED.remove(var0.getUUID());
         TOSSED.remove(var0.getUUID());
         save();
         FLPVActionLog.log(var1.name, var1.name, "Креатив: вышел", var1.lines.size() + " записей");
      }
   }

   private static void look(ServerPlayer var0, FLPVCreativeLog.Session var1, long var2) {
      Map<String, Integer> var4 = LAST.getOrDefault(var0.getUUID(), Map.of());
      Map<String, Integer> var5 = snapshot(var0);
      Map<String, Integer> var6 = PICKED.remove(var0.getUUID());
      HashMap<String, Integer> var7 = new HashMap<>();
      List<ItemEntity> var8 = TOSSED.remove(var0.getUUID());
      if (var8 != null) {
         for (ItemEntity var10 : var8) {
            if (var10.getAge() < var10.lifespan - 1) {
               ItemStack var11 = var10.getItem();
               if (!var11.isEmpty()) {
                  String var12 = key(var11);
                  write(var1, "drop", var12, var11.getCount(), var2);
                  var7.merge(var12, var11.getCount(), Integer::sum);
               }
            }
         }
      }

      HashSet<String> var14 = new HashSet<>(var4.keySet());
      var14.addAll(var5.keySet());

      for (String var16 : var14) {
         int var17 = var5.getOrDefault(var16, 0) - var4.getOrDefault(var16, 0);
         if (var17 > 0) {
            int var13 = var6 == null ? 0 : var6.getOrDefault(var16, 0);
            write(var1, "take", var16, var17 - var13, var2);
         } else if (var17 < 0) {
            int var18 = var7.getOrDefault(var16, 0);
            write(var1, "gone", var16, -var17 - var18, var2);
         }
      }

      LAST.put(var0.getUUID(), var5);
   }

   public static synchronized void rebase(ServerPlayer var0) {
      if (OPEN.containsKey(var0.getUUID())) {
         LAST.put(var0.getUUID(), snapshot(var0));
         PICKED.remove(var0.getUUID());
         TOSSED.remove(var0.getUUID());
      }
   }

   private static boolean creative(ServerPlayer var0) {
      return var0.gameMode.getGameModeForPlayer() == GameType.CREATIVE;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void modeChanged(PlayerChangeGameModeEvent var0) {
      if (!var0.isCanceled() && var0.getEntity() instanceof ServerPlayer var1) {
         try {
            if (var0.getNewGameMode() == GameType.CREATIVE && var0.getCurrentGameMode() != GameType.CREATIVE) {
               open(var1, "смена режима: " + var0.getCurrentGameMode().getName() + " → creative");
            } else if (var0.getNewGameMode() != GameType.CREATIVE && var0.getCurrentGameMode() == GameType.CREATIVE) {
               close(var1);
            }
         } catch (Throwable var3) {
            FLPV.LOGGER.warn("Creative log: mode change failed: {}", var3.toString());
         }
      }
   }

   @SubscribeEvent
   public static void loggedIn(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && creative(var1)) {
         open(var1, "вход на сервер в креативе");
      }
   }

   @SubscribeEvent
   public static void loggedOut(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         close(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tossed(ItemTossEvent var0) {
      if (!var0.isCanceled() && var0.getPlayer() instanceof ServerPlayer var1) {
         FLPVCreativeLog.Session var3 = OPEN.get(var1.getUUID());
         if (var3 != null) {
            if (!var0.getEntity().getItem().isEmpty()) {
               TOSSED.computeIfAbsent(var1.getUUID(), var0x -> new ArrayList<>()).add(var0.getEntity());
            }
         }
      }
   }

   @SubscribeEvent
   public static void pickedUp(ItemPickupEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && OPEN.containsKey(var1.getUUID())) {
         ItemStack var3 = var0.getStack();
         if (!var3.isEmpty()) {
            PICKED.computeIfAbsent(var1.getUUID(), var0x -> new HashMap<>()).merge(key(var3), var3.getCount(), Integer::sum);
         }
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && var1.getTickCount() % 5 == 0) {
            long var2 = System.currentTimeMillis();

            for (ServerPlayer var5 : var1.getPlayerList().getPlayers()) {
               try {
                  FLPVCreativeLog.Session var6 = OPEN.get(var5.getUUID());
                  if (var6 == null) {
                     if (creative(var5)) {
                        open(var5, "уже в креативе");
                     }
                  } else if (!creative(var5)) {
                     close(var5);
                  } else {
                     look(var5, var6, var2);
                  }
               } catch (Throwable var7) {
                  FLPV.LOGGER.debug("Creative log: tick failed for {}: {}", var5.getGameProfile().getName(), var7.toString());
               }
            }

            if (dirty && var1.getTickCount() % 200 == 0) {
               save();
            }
         }
      }
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent var0) {
      for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
         close(var2);
      }

      if (dirty) {
         save();
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var0 != null && var0.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         if (var1 == 1) {
            sendList(var0);
         } else if (var1 == 2) {
            sendLines(var0, var2.readVarInt());
         }
      }
   }

   private static synchronized void sendList(ServerPlayer var0) {
      ArrayList<FLPVCreativeLog.Session> var1 = new ArrayList<>(st().sessions);
      Collections.reverse(var1);
      List<FLPVCreativeLog.Session> var2 = var1.size() > 200 ? var1.subList(0, 200) : var1;
      FLPVApps.send(var0, "admc", 1, var1x -> {
         var1x.writeVarInt(var2.size());

         for (FLPVCreativeLog.Session var3 : var2) {
            int var4 = 0;
            int var5 = 0;
            int var6 = 0;

            for (FLPVCreativeLog.Line var8 : var3.lines) {
               if ("take".equals(var8.kind)) {
                  var4 += var8.count;
               } else if ("drop".equals(var8.kind)) {
                  var5 += var8.count;
               } else {
                  var6 += var8.count;
               }
            }

            var1x.writeVarInt(var3.id);
            var1x.writeUtf(var3.name, 40);
            var1x.writeLong(var3.start);
            var1x.writeLong(var3.end);
            var1x.writeBoolean(OPEN.containsValue(var3));
            var1x.writeUtf(var3.how == null ? "" : var3.how, 80);
            var1x.writeVarInt(var4);
            var1x.writeVarInt(var5);
            var1x.writeVarInt(var6);
         }
      });
   }

   private static synchronized void sendLines(ServerPlayer var0, int var1) {
      FLPVCreativeLog.Session var2 = null;

      for (FLPVCreativeLog.Session var4 : st().sessions) {
         if (var4.id == var1) {
            var2 = var4;
         }
      }

      FLPVCreativeLog.Session var5 = var2;
      FLPVApps.send(var0, "admc", 2, var2x -> {
         var2x.writeVarInt(var1);
         List<FLPVCreativeLog.Line> var3 = var5 == null ? List.of() : var5.lines;
         var2x.writeVarInt(var3.size());

         for (FLPVCreativeLog.Line var5x : var3) {
            var2x.writeLong(var5x.time);
            var2x.writeUtf(var5x.kind, 8);
            var2x.writeUtf(var5x.item, 120);
            var2x.writeUtf(var5x.name, 80);
            var2x.writeVarInt(var5x.count);
         }
      });
   }

   public static synchronized List<FLPVCreativeLog.Line> linesOf(UUID var0) {
      FLPVCreativeLog.Session var1 = OPEN.get(var0);
      return (List<FLPVCreativeLog.Line>)(var1 == null ? List.of() : new ArrayList<>(var1.lines));
   }

   public static synchronized List<FLPVCreativeLog.Session> sessionsOf(UUID var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVCreativeLog.Session var3 : st().sessions) {
         if (var3.uuid.equals(var0.toString())) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized void lookNow(ServerPlayer var0) {
      FLPVCreativeLog.Session var1 = OPEN.get(var0.getUUID());
      if (var1 != null) {
         look(var0, var1, System.currentTimeMillis());
      }
   }

   private static final class FileState {
      int nextId = 1;
      List<FLPVCreativeLog.Session> sessions = new ArrayList<>();
   }

   public static final class Line {
      public long time;
      public String kind = "";
      public String item = "";
      public String name = "";
      public int count;
   }

   public static final class Session {
      public int id;
      public String uuid = "";
      public String name = "";
      public long start;
      public long end;
      public String how = "";
      public List<FLPVCreativeLog.Line> lines = new ArrayList<>();
   }
}
