package com.flpv.look;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.network.FLPVAppS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVDrawnPatch {
   public static final int SIZE = 16;
   public static final int PIXELS = 256;
   public static final int C_SAVE = 2;
   public static final int C_SPOT = 3;
   public static final int S_STATE = 4;
   public static final int S_RESULT = 5;
   public static final int OFF = 0;
   public static final int CHEST_LEFT = 1;
   public static final int CHEST_RIGHT = 2;
   public static final int SHOULDER_LEFT = 3;
   public static final int SHOULDER_RIGHT = 4;
   public static final int BACK = 5;
   public static final int SPOTS = 6;
   public static final long SAVE_COOLDOWN_MS = 10000L;
   public static final long SPOT_COOLDOWN_MS = 1000L;
   private static final long DAY_MS = 86400000L;
   private static final Map<UUID, FLPVDrawnPatch.Entry> PATCHES = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_SAVE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_SPOT = new ConcurrentHashMap<>();
   private static final Map<UUID, Set<Long>> KNOWN = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<UUID, Long>> TOLD = new ConcurrentHashMap<>();
   private static boolean loaded;
   private static boolean dirty;
   private static int ticks;

   private FLPVDrawnPatch() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("drawn_patches.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         PATCHES.clear();
         FLPVDrawnPatch.Store var0 = FLPVJson.read(file(), FLPVDrawnPatch.Store.class);
         if (var0 != null && var0.patches != null) {
            for (Map.Entry var2 : var0.patches.entrySet()) {
               try {
                  FLPVDrawnPatch.Entry var3 = (FLPVDrawnPatch.Entry)var2.getValue();
                  if (var3 != null) {
                     var3.spot = clampSpot(var3.spot);
                     var3.pixels = decode(var3.px);
                     if (var3.pixels == null) {
                        var3.px = null;
                     }

                     var3.hash = var3.pixels == null ? 0L : hash(var3.pixels);
                     PATCHES.put(UUID.fromString((String)var2.getKey()), var3);
                  }
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   public static synchronized void flush() {
      if (dirty) {
         dirty = false;
         FLPVDrawnPatch.Store var0 = new FLPVDrawnPatch.Store();

         for (Map.Entry var2 : PATCHES.entrySet()) {
            var0.patches.put(((UUID)var2.getKey()).toString(), (FLPVDrawnPatch.Entry)var2.getValue());
         }

         FLPVJson.write(file(), var0, false);
      }
   }

   public static int clean(int var0) {
      return var0 >>> 24 >= 128 ? 0xFF000000 | var0 & 16777215 : 0;
   }

   public static long hash(int[] var0) {
      long var1 = -3750763034362895579L;

      for (int var6 : var0) {
         var1 ^= var6;
         var1 *= 1099511628211L;
      }

      return var1 == 0L ? 1L : var1;
   }

   static boolean blank(int[] var0) {
      if (var0 == null) {
         return true;
      } else {
         for (int var4 : var0) {
            if (var4 != 0) {
               return false;
            }
         }

         return true;
      }
   }

   private static String encode(int[] var0) {
      byte[] var1 = new byte[1024];

      for (int var2 = 0; var2 < 256; var2++) {
         var1[var2 * 4] = (byte)(var0[var2] >>> 24);
         var1[var2 * 4 + 1] = (byte)(var0[var2] >>> 16);
         var1[var2 * 4 + 2] = (byte)(var0[var2] >>> 8);
         var1[var2 * 4 + 3] = (byte)var0[var2];
      }

      return Base64.getEncoder().encodeToString(var1);
   }

   private static int[] decode(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            byte[] var1 = Base64.getDecoder().decode(var0);
            if (var1.length != 1024) {
               return null;
            } else {
               int[] var2 = new int[256];

               for (int var3 = 0; var3 < 256; var3++) {
                  var2[var3] = clean(
                     (var1[var3 * 4] & 255) << 24 | (var1[var3 * 4 + 1] & 255) << 16 | (var1[var3 * 4 + 2] & 255) << 8 | var1[var3 * 4 + 3] & 255
                  );
               }

               return blank(var2) ? null : var2;
            }
         } catch (IllegalArgumentException var4) {
            return null;
         }
      } else {
         return null;
      }
   }

   static int clampSpot(int var0) {
      return var0 >= 0 && var0 < 6 ? var0 : 0;
   }

   public static boolean active(UUID var0, long var1) {
      ensureLoaded();
      FLPVDrawnPatch.Entry var3 = PATCHES.get(var0);
      return var3 != null && var3.until > var1;
   }

   public static int daysLeft(UUID var0, long var1) {
      ensureLoaded();
      FLPVDrawnPatch.Entry var3 = PATCHES.get(var0);
      return var3 != null && var3.until > var1 ? (int)Math.max(1L, (var3.until - var1 + 86400000L - 1L) / 86400000L) : -1;
   }

   public static void extend(ServerPlayer var0, int var1) {
      ensureLoaded();
      long var2 = System.currentTimeMillis();
      FLPVDrawnPatch.Entry var4 = PATCHES.computeIfAbsent(var0.getUUID(), var0x -> new FLPVDrawnPatch.Entry());
      var4.until = Math.max(var2, var4.until) + Math.max(1, var1) * 86400000L;
      var4.ended = false;
      dirty = true;
      broadcast(var0);
   }

   static int shownSpot(FLPVDrawnPatch.Entry var0, long var1) {
      return var0 != null && var0.until > var1 && var0.pixels != null ? var0.spot : 0;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2) {
         String var3 = save(var0, var2);
         result(var0, var3 == null, var3 == null ? "Патч сохранён. Место выбирается в шкафчике." : var3);
      } else if (var1 == 3) {
         BlockPos var6 = BlockPos.of(var2.readLong());
         byte var4 = var2.readByte();
         String var5 = setSpot(var0, var6, var4);
         if (var5 != null) {
            result(var0, false, var5);
         }
      }
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "look", 5, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 120);
      });
   }

   private static String save(ServerPlayer var0, FriendlyByteBuf var1) {
      int var2 = var1.readVarInt();
      if (var2 == 256 && var1.readableBytes() >= 1024) {
         int[] var3 = new int[256];

         for (int var4 = 0; var4 < 256; var4++) {
            var3[var4] = clean(var1.readInt());
         }

         long var12 = System.currentTimeMillis();
         ensureLoaded();
         FLPVDrawnPatch.Entry var6 = PATCHES.get(var0.getUUID());
         if (var6 != null && var6.until > var12) {
            Long var7 = LAST_SAVE.get(var0.getUUID());
            if (var7 != null && var12 - var7 < 10000L) {
               return "Сохранять можно раз в 10 с.";
            } else {
               LAST_SAVE.put(var0.getUUID(), var12);
               boolean var8 = blank(var3);
               long var9 = var8 ? 0L : hash(var3);
               if (var9 == var6.hash) {
                  return null;
               } else {
                  boolean var11 = var6.hash == 0L;
                  var6.pixels = var8 ? null : var3;
                  var6.px = var8 ? null : encode(var3);
                  var6.hash = var9;
                  if (!var8 && var11 && var6.spot == 0) {
                     var6.spot = 1;
                  }

                  dirty = true;
                  FLPVActionLog.log(var0.getGameProfile().getName(), "Донат", "патч нарисован", var8 ? "рисунок стёрт" : "хэш " + Long.toHexString(var9));
                  broadcast(var0);
                  return null;
               }
            }
         } else {
            return "Патч не куплен или срок вышел: купите «ПАТЧ» в «Маркете».";
         }
      } else {
         return "Неверный размер рисунка.";
      }
   }

   private static String setSpot(ServerPlayer var0, BlockPos var1, int var2) {
      if (var2 >= 0 && var2 < 6) {
         long var3 = System.currentTimeMillis();
         ensureLoaded();
         FLPVDrawnPatch.Entry var5 = PATCHES.get(var0.getUUID());
         if (var5 != null && var5.until > var3) {
            Long var6 = LAST_SPOT.get(var0.getUUID());
            if (var6 != null && var3 - var6 < 1000L) {
               return "Слишком часто: подождите секунду.";
            } else {
               LAST_SPOT.put(var0.getUUID(), var3);
               if (var5.spot == var2) {
                  return null;
               } else {
                  var5.spot = var2;
                  dirty = true;
                  broadcast(var0);
                  return null;
               }
            }
         } else {
            return "Патч не куплен или срок вышел.";
         }
      } else {
         return "Неверное место патча.";
      }
   }

   public static void writeOpen(ServerPlayer var0, FriendlyByteBuf var1) {
      ensureLoaded();
      long var2 = System.currentTimeMillis();
      FLPVDrawnPatch.Entry var4 = PATCHES.get(var0.getUUID());
      var1.writeBoolean(var4 != null && var4.until > var2);
      var1.writeInt(daysLeft(var0.getUUID(), var2));
      var1.writeByte(var4 == null ? 0 : var4.spot);
   }

   public static boolean clear(MinecraftServer var0, UUID var1) {
      ensureLoaded();
      FLPVDrawnPatch.Entry var2 = PATCHES.get(var1);
      if (var2 != null && var2.pixels != null) {
         var2.pixels = null;
         var2.px = null;
         var2.hash = 0L;
         dirty = true;
         ServerPlayer var3 = var0.getPlayerList().getPlayer(var1);
         if (var3 != null) {
            broadcast(var3);
            var3.sendSystemMessage(Component.literal("§6[Патч] §cМодератор удалил рисунок вашего патча. §fНарисуйте новый в «Маркете» или в шкафчике."));
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.literal("patch")
                     .then(
                        Commands.literal("clear")
                           .then(
                              Commands.argument("player", StringArgumentType.word())
                                 .executes(var0x -> clearCommand((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "player")))
                           )
                     )
               )
         );
   }

   private static int clearCommand(CommandSourceStack var0, String var1) {
      MinecraftServer var2 = var0.getServer();
      UUID var3 = null;
      ServerPlayer var4 = var2.getPlayerList().getPlayerByName(var1);
      if (var4 != null) {
         var3 = var4.getUUID();
      } else if (var2.getProfileCache() != null) {
         var3 = var2.getProfileCache().get(var1).<UUID>map(GameProfile::getId).orElse(null);
      }

      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[Патч] Игрок «" + var1 + "» не найден."));
         return 0;
      } else if (!clear(var2, var3)) {
         var0.sendFailure(Component.literal("§c[Патч] У «" + var1 + "» нет нарисованного патча."));
         return 0;
      } else {
         FLPVActionLog.log(var0.getTextName(), var1, "патч удалён модератором", "/fp patch clear");
         var0.sendSuccess(() -> Component.literal("§a[Патч] Рисунок патча «" + var1 + "» удалён (срок оставлен)."), true);
         return 1;
      }
   }

   static void broadcast(ServerPlayer var0) {
      ArrayList<ServerPlayer> var1 = new ArrayList<>();
      var1.add(var0);
      if (var0.level() instanceof ServerLevel var2) {
         for (ServerPlayer var4 : var2.getChunkSource().chunkMap.getPlayers(new ChunkPos(var0.blockPosition()), false)) {
            if (var4 != var0) {
               var1.add(var4);
            }
         }
      }

      for (ServerPlayer var7 : var1) {
         sendTo(var7, var0.getUUID(), true);
      }
   }

   private static void sendTo(ServerPlayer var0, UUID var1, boolean var2) {
      if (var0.connection != null) {
         FLPVDrawnPatch.Entry var3 = PATCHES.get(var1);
         long var4 = System.currentTimeMillis();
         int var6 = shownSpot(var3, var4);
         boolean var7 = var0.getUUID().equals(var1) && var3 != null && var3.until > var4 && var3.pixels != null;
         long var8 = var6 == 0 && !var7 ? 0L : var3.hash;
         long var10 = var8 == 0L ? 0L : var8 * 8L + var6 + 1L;
         Map var12 = TOLD.computeIfAbsent(var0.getUUID(), var0x -> new ConcurrentHashMap<>());
         Long var13 = (Long)var12.get(var1);
         if (var2 || var10 != (var13 == null ? 0L : var13)) {
            if (var10 == 0L) {
               var12.remove(var1);
            } else {
               var12.put(var1, var10);
            }

            Set var14 = KNOWN.computeIfAbsent(var0.getUUID(), var0x -> ConcurrentHashMap.newKeySet());
            boolean var15 = var8 != 0L && var14.add(var8);
            int[] var16 = var15 ? var3.pixels : null;
            FriendlyByteBuf var17 = new FriendlyByteBuf(Unpooled.buffer(var16 == null ? 32 : 1056));

            try {
               var17.writeUUID(var1);
               var17.writeByte(var6);
               var17.writeLong(var8);
               var17.writeBoolean(var16 != null);
               if (var16 != null) {
                  for (int var21 : var16) {
                     var17.writeInt(var21);
                  }
               }

               byte[] var25 = new byte[var17.readableBytes()];
               var17.readBytes(var25);
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAppS2CPacket("look", 4, var25));
            } finally {
               var17.release();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      synchronized (FLPVDrawnPatch.class) {
         loaded = false;
         dirty = false;
      }

      LAST_SAVE.clear();
      LAST_SPOT.clear();
      KNOWN.clear();
      TOLD.clear();
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         KNOWN.remove(var1.getUUID());
         TOLD.remove(var1.getUUID());
         ensureLoaded();
         FLPVDrawnPatch.Entry var3 = PATCHES.get(var1.getUUID());
         if (var3 != null && var3.until > 0L && var3.until <= System.currentTimeMillis() && !var3.ended) {
            var3.ended = true;
            if (var3.pixels != null && var3.spot != 0) {
               var1.sendSystemMessage(Component.literal("§6[Маркет] §cСрок патча «ПАТЧ» закончился. §fПродлите в «Маркете»: рисунок сохранён."));
            }
         }

         sendTo(var1, var1.getUUID(), false);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         KNOWN.remove(var1.getUUID());
         TOLD.remove(var1.getUUID());
         LAST_SPOT.remove(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getTarget() instanceof ServerPlayer var2) {
         ensureLoaded();
         sendTo(var1, var2.getUUID(), false);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         ticks++;
         if (ticks % 1200 == 0) {
            expire(var0.getServer());
         }

         if (ticks % 600 == 0) {
            flush();
         }
      }
   }

   private static void expire(MinecraftServer var0) {
      if (!PATCHES.isEmpty()) {
         long var1 = System.currentTimeMillis();

         for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
            FLPVDrawnPatch.Entry var5 = PATCHES.get(var4.getUUID());
            if (var5 != null && !var5.ended && var5.until > 0L && var5.until <= var1) {
               var5.ended = true;
               broadcast(var4);
               if (var5.pixels != null && var5.spot != 0) {
                  var4.sendSystemMessage(Component.literal("§6[Маркет] §cСрок патча «ПАТЧ» закончился. §fПродлите в «Маркете»: рисунок сохранён."));
               }

               FLPVActionLog.log(var4.getGameProfile().getName(), "Донат", "срок вышел", "ПАТЧ");
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      flush();
   }

   public static void testReset() {
      ensureLoaded();
      PATCHES.clear();
      LAST_SAVE.clear();
      LAST_SPOT.clear();
      KNOWN.clear();
      TOLD.clear();
      dirty = true;
   }

   static final class Entry {
      long until;
      int spot = 1;
      String px;
      transient int[] pixels;
      transient long hash;
      transient boolean ended;
   }

   private static final class Store {
      int version = 1;
      Map<String, FLPVDrawnPatch.Entry> patches = new HashMap<>();
   }
}
