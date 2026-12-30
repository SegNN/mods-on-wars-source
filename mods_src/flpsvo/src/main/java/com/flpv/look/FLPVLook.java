package com.flpv.look;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.block.WardrobeBlock;
import com.flpv.diag.FLPVDiag;
import com.flpv.kit.KitLockerBlock;
import com.flpv.network.FLPVAppS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVLook {
   public static final String APP = "look";
   public static final int C_SAVE = 1;
   public static final int S_OPEN = 1;
   public static final int S_LOOK = 2;
   public static final int S_RESULT = 3;
   public static final double REACH = 6.0;
   public static final long SAVE_COOLDOWN_MS = 5000L;
   private static final long OPEN_COOLDOWN_MS = 500L;
   private static final Map<UUID, LookData> LOOKS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_SAVE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_OPEN = new ConcurrentHashMap<>();
   private static final Set<UUID> REFRESH_SERVER = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> REFRESH_CLIENT = ConcurrentHashMap.newKeySet();
   private static boolean loaded;
   private static boolean dirty;
   private static int ticks;

   private FLPVLook() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("looks.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         LOOKS.clear();
         FLPVLook.Store var0 = FLPVJson.read(file(), FLPVLook.Store.class);
         if (var0 != null && var0.looks != null) {
            for (Entry var2 : var0.looks.entrySet()) {
               try {
                  if (var2.getValue() != null) {
                     LOOKS.put(UUID.fromString((String)var2.getKey()), ((LookData)var2.getValue()).sanitized(true));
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
         FLPVLook.Store var0 = new FLPVLook.Store();

         for (Entry var2 : LOOKS.entrySet()) {
            var0.looks.put(((UUID)var2.getKey()).toString(), (LookData)var2.getValue());
         }

         FLPVJson.write(file(), var0, false);
      }
   }

   public static LookData lookOf(UUID var0) {
      ensureLoaded();
      return LOOKS.get(var0);
   }

   public static LookData lookOf(ServerPlayer var0) {
      ensureLoaded();
      LookData var1 = LOOKS.get(var0.getUUID());
      return var1 == null ? new LookData() : var1.forSex(female(var0));
   }

   public static boolean female(ServerPlayer var0) {
      try {
         FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         return var1 != null && "ЖЕНСКИЙ".equalsIgnoreCase(var1.gender);
      } catch (Throwable var2) {
         return false;
      }
   }

   public static boolean open(ServerPlayer var0, BlockPos var1) {
      if (var0 != null && var1 != null && !var0.isSpectator() && var0.isAlive()) {
         long var2 = System.currentTimeMillis();
         Long var4 = LAST_OPEN.get(var0.getUUID());
         if (var4 != null && var2 - var4 < 500L) {
            return false;
         } else {
            LAST_OPEN.put(var0.getUUID(), var2);
            if (!nearWardrobe(var0, var1)) {
               return false;
            } else {
               FLPVDiag.act(var0, "гардероб: открыл");
               LookData var5 = lookOf(var0);
               boolean var6 = female(var0);
               FLPVMaskShop.sendState(var0);
               FLPVApps.send(var0, "look", 1, var4x -> {
                  var4x.writeLong(var1.asLong());
                  var4x.writeBoolean(var6);
                  var5.write(var4x);
                  FLPVDrawnPatch.writeOpen(var0, var4x);
                  var5.writeHair(var4x);
               });
               return true;
            }
         }
      } else {
         return false;
      }
   }

   static boolean nearWardrobe(ServerPlayer var0, BlockPos var1) {
      if (!var0.level().isLoaded(var1)) {
         return false;
      } else {
         return !(var0.level().getBlockState(var1).getBlock() instanceof WardrobeBlock) && !(var0.level().getBlockState(var1).getBlock() instanceof KitLockerBlock)
            ? false
            : var0.distanceToSqr(var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5) <= 36.0;
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2 || var1 == 3) {
         FLPVDrawnPatch.handle(var0, var1, var2);
      } else if (var1 == 1) {
         BlockPos var3 = BlockPos.of(var2.readLong());
         LookData var4 = LookData.read(var2).readHair(var2);
         String var5 = save(var0, var3, var4, System.currentTimeMillis());
         FLPVApps.send(var0, "look", 3, var1x -> {
            var1x.writeBoolean(var5 == null);
            var1x.writeUtf(var5 == null ? "flpv.look.saved" : var5, 128);
         });
      }
   }

   public static String save(ServerPlayer var0, BlockPos var1, LookData var2, long var3) {
      if (var0 == null || var2 == null) {
         return "flpv.look.err.bad";
      } else if (var0.isSpectator() || !var0.isAlive()) {
         return "flpv.look.err.bad";
      } else if (!nearWardrobe(var0, var1)) {
         return "flpv.look.err.far";
      } else {
         Long var5 = LAST_SAVE.get(var0.getUUID());
         if (var5 != null && var3 - var5 < 5000L) {
            return "flpv.look.err.often";
         } else {
            ensureLoaded();
            LookData var6 = FLPVMaskShop.filterLook(var0, var2.forSex(female(var0)));
            LAST_SAVE.put(var0.getUUID(), var3);
            FLPVRecruitPath.onLookSaved(var0);
            LookData var7 = LOOKS.get(var0.getUUID());
            if (var7 != null && var7.equals(var6)) {
               return null;
            } else {
               if (var6.isDefault()) {
                  LOOKS.remove(var0.getUUID());
               } else {
                  LOOKS.put(var0.getUUID(), var6);
               }

               dirty = true;
               apply(var0, var6);
               broadcast(var0, var6);
               return null;
            }
         }
      }
   }

   public static void setForTests(ServerPlayer var0, LookData var1) {
      ensureLoaded();
      LOOKS.put(var0.getUUID(), var1);
      apply(var0, var1);
      broadcast(var0, var1);
   }

   public static void dropUnownedMasks(ServerPlayer var0) {
      LookData var1 = lookOf(var0);
      if (var1 != null) {
         var1 = FLPVMaskShop.filterLook(var0, var1);
         LOOKS.put(var0.getUUID(), var1);
         dirty = true;
         apply(var0, var1);
         broadcast(var0, var1);
      }
   }

   private static void apply(ServerPlayer var0, LookData var1) {
      LookScale.set(false, var0.getUUID(), var1.scale());
      var0.refreshDimensions();
   }

   static void broadcast(ServerPlayer var0, LookData var1) {
      FLPVAppS2CPacket var2 = lookPacket(var0.getUUID(), var1);
      FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), var2);
   }

   private static FLPVAppS2CPacket lookPacket(UUID var0, LookData var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());

      FLPVAppS2CPacket var4;
      try {
         var2.writeUUID(var0);
         var1.write(var2);
         var1.writeHair(var2);
         byte[] var3 = new byte[var2.readableBytes()];
         var2.readBytes(var3);
         var4 = new FLPVAppS2CPacket("look", 2, var3);
      } finally {
         var2.release();
      }

      return var4;
   }

   private static void sendTo(ServerPlayer var0, UUID var1, LookData var2) {
      if (var0.connection != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), lookPacket(var1, var2));
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      synchronized (FLPVLook.class) {
         loaded = false;
         dirty = false;
      }

      LookScale.clear(false);
      LAST_SAVE.clear();
      LAST_OPEN.clear();
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         LookData var3 = lookOf(var1);
         apply(var1, var3);
         if (!var3.isDefault()) {
            sendTo(var1, var1.getUUID(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         var1.refreshDimensions();
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var0.getTarget() instanceof ServerPlayer var2) {
         ensureLoaded();
         LookData var5 = LOOKS.get(var2.getUUID());
         if (var5 != null) {
            sendTo(var1, var2.getUUID(), var5.forSex(female(var2)));
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         LookScale.set(false, var1.getUUID(), 1.0F);
         LAST_OPEN.remove(var1.getUUID());
         REFRESH_SERVER.remove(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onMount(EntityMountEvent var0) {
      if (var0.getEntityMounting() instanceof Player var1) {
         (var1.level().isClientSide ? REFRESH_CLIENT : REFRESH_SERVER).add(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END) {
         Set var1 = var0.player.level().isClientSide ? REFRESH_CLIENT : REFRESH_SERVER;
         if (!var1.isEmpty() && var1.remove(var0.player.getUUID())) {
            var0.player.refreshDimensions();
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 600 == 0) {
         flush();
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      flush();
   }

   public static void testReset() {
      ensureLoaded();
      LOOKS.clear();
      LAST_SAVE.clear();
      LAST_OPEN.clear();
      LookScale.clear(false);
      dirty = true;
   }

   public static void testReload() {
      synchronized (FLPVLook.class) {
         loaded = false;
      }

      ensureLoaded();
   }

   public static void testClearCooldown(UUID var0) {
      LAST_SAVE.remove(var0);
   }

   private static final class Store {
      int version = 1;
      Map<String, LookData> looks = new HashMap<>();
   }
}
