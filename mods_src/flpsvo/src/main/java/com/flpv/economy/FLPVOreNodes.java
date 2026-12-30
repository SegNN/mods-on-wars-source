package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.contracts.FLPVJobUnits;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVOreMineStartS2CPacket;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.util.FLPVPressClock;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVOreNodes {
   public static final int MINING_MIN_MS = 20000;
   public static final int MINING_MAX_MS = 30000;
   public static final int STRIKES_PER_MS = 25000;
   public static final int MINING_STRIKES = 8;
   public static final int ORE_PER_SLOWNESS = 10;
   public static final int MAX_ORE_SLOWNESS = 3;
   public static final float MINING_ZONE_W = 0.0975F;
   public static final int MINING_MISS_LOCK_MS = 450;
   public static final int MINING_MIN_STRIKE_GAP_MS = 60;
   public static final int MINING_MAX_STRIKES = 160;
   public static final int MINE_BEGIN = 0;
   public static final int MINE_STRIKE = 1;
   public static final int MINE_CANCEL = 2;
   public static final int MINE_TIMEOUT = 3;
   public static final int MINE_CLICK = 4;
   public static final int MINE_NOTE = 5;
   public static final int MINE_PASS = 6;
   public static final int MINE_TRACE = 7;
   public static final int S_MINE_STATE = 2;
   public static final int MINE_PLAYING = 0;
   public static final int MINE_WON = 1;
   public static final int MINE_LOST = 2;
   public static final int MINE_VOID = 3;
   public static final int S_GAME_STATE = 3;
   public static final int MINING_MAX_EVENTS = 600;
   public static final Map<String, FLPVOreNodes.OreType> TYPES = new LinkedHashMap<>();
   private static final Map<UUID, Double> ORE_CARRY = new ConcurrentHashMap<>();
   public static final double MATERIAL_PER_ORE = 0.1;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<String, FLPVOreNodes.Node> NODES = new LinkedHashMap<>();
   private static final Map<UUID, FLPVOreNodes.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_START = new ConcurrentHashMap<>();
   private static final Random RANDOM = new Random();
   private static int nextSessionId = 1;
   private static boolean loaded = false;
   private static Path file;
   private static final double MAX_DIST_SQR = 42.25;
   private static final int MIN_RESPAWN_SECONDS = 600;
   private static volatile boolean syncDirty = true;

   static int oreTenths(UUID var0, int var1) {
      double var2 = ORE_CARRY.merge(var0, var1 * 0.1 * FLPVJobIncome.earnMats(), Double::sum);
      int var4 = (int)Math.floor(var2 + 1.0E-9);
      ORE_CARRY.put(var0, Math.max(0.0, var2 - var4));
      return var4;
   }

   private static void add(FLPVOreNodes.OreType var0) {
      TYPES.put(var0.id(), var0);
   }

   public static boolean miningActive(UUID var0) {
      return var0 != null && SESSIONS.containsKey(var0);
   }

   private FLPVOreNodes() {
   }

   private static String key(String var0, int var1, int var2, int var3) {
      return var0 + "|" + var1 + "," + var2 + "," + var3;
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = FMLPaths.CONFIGDIR.get().resolve("flpv");
            Files.createDirectories(var0);
            file = var0.resolve("ore_nodes.json");
            if (Files.exists(file)) {
               try (BufferedReader var1 = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  List<FLPVOreNodes.Node> var2 = GSON.fromJson(var1, (new TypeToken<List<FLPVOreNodes.Node>>() {}).getType());
                  if (var2 != null) {
                     for (FLPVOreNodes.Node var4 : var2) {
                        if (var4 != null && var4.dim != null && var4.type != null && TYPES.containsKey(var4.type)) {
                           NODES.put(key(var4.dim, var4.x, var4.y, var4.z), var4);
                        }
                     }
                  }
               }
            }
         } catch (Exception var7) {
            FLPV.LOGGER.error("Failed to load ore nodes", var7);
         }
      }
   }

   private static synchronized void save() {
      syncDirty = true;
      if (file != null) {
         try {
            FLPVJson.writeText(file, GSON.toJson(new ArrayList<>(NODES.values())));
         } catch (Exception var1) {
            FLPV.LOGGER.error("Failed to save ore nodes", var1);
         }
      }
   }

   public static synchronized boolean addNode(ServerLevel var0, BlockPos var1, String var2, int var3) {
      ensureLoaded();
      if (!TYPES.containsKey(var2)) {
         return false;
      } else {
         FLPVOreNodes.OreType var4 = TYPES.get(var2);
         Block var5 = (Block)BuiltInRegistries.BLOCK.get(new ResourceLocation(var4.blockId()));
         var0.setBlock(var1, var5.defaultBlockState(), 3);
         FLPVOreNodes.Node var6 = new FLPVOreNodes.Node();
         var6.dim = var0.dimension().location().toString();
         var6.x = var1.getX();
         var6.y = var1.getY();
         var6.z = var1.getZ();
         var6.type = var2;
         var6.blockId = var4.blockId();
         var6.respawnSeconds = Math.max(10, Math.min(3600, var3));
         NODES.put(key(var6.dim, var6.x, var6.y, var6.z), var6);
         save();
         return true;
      }
   }

   public static synchronized boolean removeNode(ServerLevel var0, BlockPos var1) {
      ensureLoaded();
      FLPVOreNodes.Node var2 = NODES.remove(key(var0.dimension().location().toString(), var1.getX(), var1.getY(), var1.getZ()));
      if (var2 == null) {
         return false;
      } else {
         if (var2.depletedUntil > 0L) {
            restore(var0, var2);
         }

         save();
         return true;
      }
   }

   public static synchronized List<FLPVOreNodes.Node> list() {
      ensureLoaded();
      return new ArrayList<>(NODES.values());
   }

   private static synchronized FLPVOreNodes.Node nodeAt(Level var0, BlockPos var1) {
      ensureLoaded();
      return NODES.isEmpty() ? null : NODES.get(key(var0.dimension().location().toString(), var1.getX(), var1.getY(), var1.getZ()));
   }

   private static void deplete(ServerLevel var0, FLPVOreNodes.Node var1) {
      var1.depletedUntil = System.currentTimeMillis() + Math.max(var1.respawnSeconds, 600) * 1000L;
      var0.setBlock(new BlockPos(var1.x, var1.y, var1.z), Blocks.COBBLESTONE.defaultBlockState(), 3);
      save();
   }

   private static void restore(ServerLevel var0, FLPVOreNodes.Node var1) {
      Block var2 = (Block)BuiltInRegistries.BLOCK.get(new ResourceLocation(var1.blockId));
      var0.setBlock(new BlockPos(var1.x, var1.y, var1.z), var2.defaultBlockState(), 3);
      var1.depletedUntil = 0L;
   }

   private static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   private static void tickMiningVisuals(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      int var3 = var0.getTickCount();

      for (Entry var5 : SESSIONS.entrySet()) {
         FLPVOreNodes.Session var6 = (FLPVOreNodes.Session)var5.getValue();
         if (var1 - var6.startMs <= var6.durationMs + 2000L) {
            ServerPlayer var7 = var0.getPlayerList().getPlayer((UUID)var5.getKey());
            FLPVOreNodes.Node var8;
            synchronized (FLPVOreNodes.class) {
               var8 = NODES.get(var6.nodeKey);
            }

            if (var7 != null && var7.isAlive() && var8 != null) {
               ServerLevel var26 = levelOf(var0, var8.dim);
               if (var26 != null && var7.level() == var26) {
                  int var10 = Math.floorMod(var3 + var6.id * 3, 40);
                  if (var10 == 0 || var10 == 11 || var10 == 20 || var10 == 30) {
                     var7.swing(InteractionHand.MAIN_HAND, true);
                     BlockPos var11 = new BlockPos(var8.x, var8.y, var8.z);
                     BlockState var12 = var26.getBlockState(var11);
                     double var13 = var7.getX() - (var11.getX() + 0.5);
                     double var15 = var7.getZ() - (var11.getZ() + 0.5);
                     double var17 = Math.max(0.001, Math.sqrt(var13 * var13 + var15 * var15));
                     double var19 = var11.getX() + 0.5 + var13 / var17 * 0.55;
                     double var21 = var11.getZ() + 0.5 + var15 / var17 * 0.55;
                     double var23 = var11.getY() + 0.55;
                     if (!var12.isAir()) {
                        var26.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, var12), var19, var23, var21, 7, 0.18, 0.2, 0.18, 0.08);
                        var26.playSound(null, var11, var12.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.9F, 0.85F + 0.3F * RANDOM.nextFloat());
                     }

                     if (var10 == 0) {
                        var26.sendParticles(ParticleTypes.CRIT, var19, var23, var21, 3, 0.1, 0.1, 0.1, 0.2);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !SESSIONS.isEmpty()) {
         tickMiningVisuals(var0.getServer());
      }

      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 20 == 0) {
         ensureLoaded();
         tickOreWeight(var0.getServer());
         if (syncDirty) {
            syncDirty = false;

            for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
               sendNodes(var2);
            }
         }

         long var10 = System.currentTimeMillis();
         boolean var3 = false;
         synchronized (FLPVOreNodes.class) {
            for (FLPVOreNodes.Node var6 : NODES.values()) {
               if (var6.depletedUntil > 0L && var6.depletedUntil <= var10) {
                  ServerLevel var7 = levelOf(var0.getServer(), var6.dim);
                  if (var7 != null && var7.hasChunkAt(new BlockPos(var6.x, var6.y, var6.z))) {
                     restore(var7, var6);
                     var3 = true;
                  }
               }
            }
         }

         if (var3) {
            save();
         }

         SESSIONS.values().removeIf(var2x -> var10 - var2x.startMs > var2x.durationMs + 15000L);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRightClick(RightClickBlock var0) {
      if (!var0.getLevel().isClientSide() && var0.getHand() == InteractionHand.MAIN_HAND) {
         if (var0.getEntity() instanceof ServerPlayer var1) {
            FLPVOreNodes.Node var8 = nodeAt(var0.getLevel(), var0.getPos());
            if (var8 != null) {
               var0.setCanceled(true);
               var0.setCancellationResult(InteractionResult.SUCCESS);
               if (FLPVAuthStorage.isAuthenticated(var1.getUUID())) {
                  if (!isPickaxe(var1.getMainHandItem())) {
                     var1.displayClientMessage(Component.literal("§e[Жила] Для добычи нужна кирка в руке, её продаёт шахтёр."), true);
                  } else {
                     long var3 = System.currentTimeMillis();
                     if (var8.depletedUntil > var3) {
                        long var9 = (var8.depletedUntil - var3) / 1000L + 1L;
                        var1.displayClientMessage(Component.literal("§7[Жила] Истощена. Восстановится через " + var9 + " с."), true);
                     } else if (!(var1.distanceToSqr(var0.getPos().getX() + 0.5, var0.getPos().getY() + 0.5, var0.getPos().getZ() + 0.5) > 42.25)) {
                        FLPVOreNodes.OreType var5 = TYPES.get(var8.type);
                        Long var6 = LAST_START.get(var1.getUUID());
                        if (var6 == null || var3 - var6 >= 1500L) {
                           LAST_START.put(var1.getUUID(), var3);
                           if (FLPVWorkGuard.allow(var1, "Жила", var3)) {
                              FLPVOreNodes.OreType var7 = TYPES.get(var8.type);
                              if (var7 != null) {
                                 beginSession(var1, var8, var7, var3, FLPVMiningGames.pick(var1.getUUID(), RANDOM));
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static FLPVOreNodes.Session beginSession(ServerPlayer var0, FLPVOreNodes.Node var1, FLPVOreNodes.OreType var2, long var3, int var5) {
      int var6 = duration(RANDOM);
      int var7;
      synchronized (FLPVOreNodes.class) {
         var7 = nextSessionId++;
      }

      FLPVOreNodes.Session var11 = new FLPVOreNodes.Session(var7, key(var1.dim, var1.x, var1.y, var1.z), var3, var6, var2, strikesFor(var2, var6), var5);
      SESSIONS.put(var0.getUUID(), var11);
      float[] var9 = var11.play == null ? new float[0] : var11.play.startData();
      FLPVNetwork.CHANNEL
         .send(
            PacketDistributor.PLAYER.with(() -> var0),
            new FLPVOreMineStartS2CPacket(var7, var2.title(), var2.blockId(), var6, var11.zone, var11.strikes, var5, FLPVMiningConfig.oreFor(0), var9)
         );
      return var11;
   }

   public static int startForTests(ServerPlayer var0, BlockPos var1) {
      return startForTests(var0, var1, 0);
   }

   public static int startForTests(ServerPlayer var0, BlockPos var1, int var2) {
      FLPVOreNodes.Node var3 = nodeAt(var0.level(), var1);
      FLPVOreNodes.OreType var4 = var3 == null ? null : TYPES.get(var3.type);
      return var4 == null ? -1 : beginSession(var0, var3, var4, System.currentTimeMillis(), var2).id;
   }

   public static long[] sessionForTests(UUID var0) {
      FLPVOreNodes.Session var1 = SESSIONS.get(var0);
      return var1 == null ? null : new long[]{var1.id, var1.startMs, var1.durationMs, var1.strikes, var1.goodCount()};
   }

   public static int missesForTests(UUID var0) {
      FLPVOreNodes.Session var1 = SESSIONS.get(var0);
      return var1 == null ? -1 : var1.missCount();
   }

   public static FLPVMiningGames.Play playForTests(UUID var0) {
      FLPVOreNodes.Session var1 = SESSIONS.get(var0);
      return var1 == null ? null : var1.play;
   }

   public static FLPVMiningWatch.Trace traceForTests(UUID var0) {
      FLPVOreNodes.Session var1 = SESSIONS.get(var0);
      return var1 == null ? null : var1.trace;
   }

   public static float zoneForTests(UUID var0) {
      FLPVOreNodes.Session var1 = SESSIONS.get(var0);
      return var1 == null ? Float.NaN : var1.zone;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onBreak(BreakEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide()) {
         FLPVOreNodes.Node var3 = nodeAt(var1, var0.getPos());
         if (var3 != null) {
            var0.setCanceled(true);
            if (var0.getPlayer() != null) {
               var0.getPlayer().displayClientMessage(Component.literal("§e[Жила] Ломать нельзя: ударьте киркой с ПКМ."), true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onExplosion(Detonate var0) {
      if (!var0.getLevel().isClientSide()) {
         var0.getAffectedBlocks().removeIf(var1 -> nodeAt(var0.getLevel(), var1) != null);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      SESSIONS.remove(var0.getEntity().getUUID());
      LAST_START.remove(var0.getEntity().getUUID());
      FLPVMiningGames.forget(var0.getEntity().getUUID());
   }

   public static int duration(Random var0) {
      return 20000 + var0.nextInt(10001);
   }

   public static int strikesFor(FLPVOreNodes.OreType var0, int var1) {
      return 8;
   }

   public static int slownessFor(int var0) {
      return Math.min(3, Math.max(0, var0) / 10);
   }

   public static int oreCarried(Player var0) {
      int var1 = 0;
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         if (!var4.isEmpty() && isOre(var4)) {
            var1 += var4.getCount();
         }
      }

      return var1;
   }

   public static boolean isOre(ItemStack var0) {
      ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
      if (var1 == null) {
         return false;
      } else {
         String var2 = var1.toString();

         for (FLPVOreNodes.OreType var4 : TYPES.values()) {
            if (var4.blockId().equals(var2)) {
               return true;
            }
         }

         return false;
      }
   }

   private static void tickOreWeight(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         if (!var2.isSpectator() && !var2.isCreative()) {
            int var3 = slownessFor(oreCarried(var2));
            if (var3 > 0) {
               MobEffectInstance var4 = var2.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
               if (var4 == null || var4.getAmplifier() <= var3 - 1 && (var4.getAmplifier() != var3 - 1 || var4.getDuration() <= 30)) {
                  var2.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, var3 - 1, true, false, true));
               }
            }
         }
      }
   }

   public static void sendNodes(ServerPlayer var0) {
      String var1 = var0.level().dimension().location().toString();
      long var2 = System.currentTimeMillis();
      ArrayList<FLPVOreNodes.Node> var4 = new ArrayList<>();
      synchronized (FLPVOreNodes.class) {
         ensureLoaded();

         for (FLPVOreNodes.Node var7 : NODES.values()) {
            if (var1.equals(var7.dim) && var4.size() < 512) {
               var4.add(var7);
            }
         }
      }

      FLPVApps.send(var0, "ore", 1, var3 -> {
         var3.writeVarInt(var4.size());

         for (FLPVOreNodes.Node var5 : var4) {
            var3.writeInt(var5.x);
            var3.writeInt(var5.y);
            var3.writeInt(var5.z);
            var3.writeVarInt(var5.depletedUntil > var2 ? (int)Math.min(2147483647L, (var5.depletedUntil - var2 + 999L) / 1000L) : 0);
         }
      });
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendNodes(var1);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendNodes(var1);
      }
   }

   private static boolean isPickaxe(ItemStack var0) {
      return !var0.isEmpty() && var0.hasTag() && var0.getTag().contains("flpv_apt_pick")
         ? false
         : !var0.isEmpty() && (var0.getItem() instanceof PickaxeItem || var0.is(ItemTags.PICKAXES));
   }

   public static double miningPeriodMs(int var0) {
      return Math.max(0.75, 1.35 - 0.075 * var0) * 1000.0;
   }

   public static float miningNeedle(int var0, double var1) {
      double var3 = miningPeriodMs(var0);
      double var5 = Math.max(0.0, var1) % var3 / var3;
      return (float)(var5 < 0.5 ? var5 * 2.0 : 2.0 - var5 * 2.0);
   }

   public static boolean miningHit(int var0, double var1, float var3) {
      return Math.abs(miningNeedle(var0, var1) - var3) <= 0.05275F;
   }

   public static float nextMiningZone(Random var0) {
      return 0.14F + var0.nextFloat() * 0.72F;
   }

   public static void input(ServerPlayer var0, int var1, int var2, int var3) {
      input(var0, var1, var2, var3, System.currentTimeMillis());
   }

   public static void input(ServerPlayer var0, int var1, int var2, int var3, long var4) {
      inputEx(var0, var1, var2, var3, 0, 0, 0, null, var4);
   }

   public static void inputEx(ServerPlayer var0, int var1, int var2, int var3, int var4, int var5, int var6, int[] var7) {
      inputEx(var0, var1, var2, var3, var4, var5, var6, var7, System.currentTimeMillis());
   }

   public static void inputEx(ServerPlayer var0, int var1, int var2, int var3, int var4, int var5, int var6, int[] var7, long var8) {
      FLPVOreNodes.Session var10 = SESSIONS.get(var0.getUUID());
      if (var10 != null && var10.id == var1) {
         switch (var2) {
            case 0:
               if (!var10.clock.begin(var8) || !var10.traceClock.begin(var8)) {
                  refuse(var0, var10);
               }
               break;
            case 1:
               if (var10.play != null) {
                  refuse(var0, var10);
               } else {
                  strike(var0, var10, var3, var8);
               }
               break;
            case 2:
               SESSIONS.remove(var0.getUUID());
               break;
            case 3:
               lose(var0, var10);
               break;
            case 4:
            case 5:
            case 6:
            case 7:
               playInput(var0, var10, var2, var3, var4, var5, var6, var7, var8);
         }
      }
   }

   private static void lose(ServerPlayer var0, FLPVOreNodes.Session var1) {
      SESSIONS.remove(var0.getUUID());
      var0.displayClientMessage(Component.literal("§c[Жила] Неудачно: не успели за " + var1.durationMs / 1000 + " с."), true);
      watchEnd(var0, var1);
      sendState(var0, var1, 2);
   }

   private static void refuse(ServerPlayer var0, FLPVOreNodes.Session var1) {
      SESSIONS.remove(var0.getUUID());
      var0.displayClientMessage(Component.literal("§c[Жила] Добыча не засчитана: удары пришли не вовремя."), true);
      FLPVWorkGuard.noteVoid(var0, "Жила", var1.game, System.currentTimeMillis());
      sendState(var0, var1, 3);
   }

   private static void strike(ServerPlayer var0, FLPVOreNodes.Session var1, int var2, long var3) {
      if (var2 > var1.durationMs) {
         lose(var0, var1);
      } else {
         FLPVPressClock.Verdict var5 = var1.clock.press(var3, var2, 60, FLPVPressClock.toleranceFor(var0));
         if (var5 != FLPVPressClock.Verdict.OK) {
            refuse(var0, var1);
         } else if (var2 < var1.lockUntilMs) {
            sendState(var0, var1, 0);
         } else {
            if (miningHit(var1.good, var2, var1.zone)) {
               var1.trace.hit(var2, Math.abs(miningNeedle(var1.good, var2) - var1.zone) / 0.04875F, gaugeTimeError(var1.good, var2, var1.zone));
               var1.good++;
               if (var1.good >= var1.strikes) {
                  SESSIONS.remove(var0.getUUID());
                  boolean var6 = finishWon(var0, var1, var3);
                  sendState(var0, var1, var6 ? 1 : 2);
                  return;
               }

               var1.zone = nextMiningZone(var1.zones);
            } else {
               var1.miss++;
               var1.trace.misses++;
               var1.lockUntilMs = var2 + 450;
            }

            sendState(var0, var1, 0);
         }
      }
   }

   public static double gaugeTimeError(int var0, double var1, float var3) {
      double var4 = miningPeriodMs(var0);
      double var6 = Math.max(0.0, var1) % var4 / var4;
      double var8 = var6 < 0.5 ? 1.0 : -1.0;
      return (miningNeedle(var0, var1) - var3) * var8 * var4 / 2.0;
   }

   private static void playInput(ServerPlayer var0, FLPVOreNodes.Session var1, int var2, int var3, int var4, int var5, int var6, int[] var7, long var8) {
      if (var1.play == null) {
         refuse(var0, var1);
      } else if (var3 > var1.durationMs) {
         lose(var0, var1);
      } else {
         boolean var10 = var2 == 7;
         FLPVPressClock var11 = var10 ? var1.traceClock : var1.clock;
         FLPVPressClock.Verdict var12 = var11.press(var8, var3, var10 ? 0 : 60, FLPVPressClock.toleranceFor(var0));
         if (var12 != FLPVPressClock.Verdict.OK) {
            refuse(var0, var1);
         } else {
            switch (var1.play.input(var2, var3, var4, var5, var6, var7)) {
               case BAD:
                  refuse(var0, var1);
               case SILENT:
               default:
                  break;
               case REPLY:
                  sendState(var0, var1, 0);
                  break;
               case WON:
                  SESSIONS.remove(var0.getUUID());
                  boolean var13 = finishWon(var0, var1, var8);
                  sendState(var0, var1, var13 ? 1 : 2);
            }
         }
      }
   }

   private static void sendState(ServerPlayer var0, FLPVOreNodes.Session var1, int var2) {
      if (var1.play != null) {
         sendGameState(var0, var1, var2);
      } else {
         if (var2 != 0) {
            FLPVWorkGuard.ready(var0, System.currentTimeMillis());
         }

         if (var2 == 1) {
            FLPVWorkGuard.paid(var0);
         }

         FLPVApps.send(var0, "ore", 2, var2x -> {
            var2x.writeVarInt(var1.id);
            var2x.writeByte(var2);
            var2x.writeVarInt(var1.clock.presses());
            var2x.writeVarInt(var1.good);
            var2x.writeVarInt(var1.miss);
            var2x.writeFloat(var1.zone);
            var2x.writeVarInt(Math.max(0, var1.lockUntilMs));
            var2x.writeVarInt(var1.rewarded);
         });
      }
   }

   private static void sendGameState(ServerPlayer var0, FLPVOreNodes.Session var1, int var2) {
      if (var2 != 0) {
         FLPVWorkGuard.ready(var0, System.currentTimeMillis());
      }

      if (var2 == 1) {
         FLPVWorkGuard.paid(var0);
      }

      float[] var3 = var2 == 0 ? var1.play.stateData() : new float[0];
      int var4 = var1.play.eventsAreSamples() ? var1.traceClock.presses() : var1.clock.presses();
      FLPVApps.send(var0, "ore", 3, var4x -> {
         var4x.writeVarInt(var1.id);
         var4x.writeByte(var2);
         var4x.writeVarInt(var4);
         var4x.writeVarInt(var1.play.good);
         var4x.writeVarInt(var1.play.miss);
         var4x.writeVarInt(Math.max(0, var1.play.lockUntilMs));
         var4x.writeVarInt(var1.rewarded);
         var4x.writeVarInt(var3.length);

         for (float var8 : var3) {
            var4x.writeFloat(var8);
         }
      });
   }

   private static boolean finishWon(ServerPlayer var0, FLPVOreNodes.Session var1, long var2) {
      FLPVMiningConfig.AntiBot var4 = FLPVMiningConfig.get().antibot;
      FLPVMiningWatch.Result var5 = var4.enabled ? FLPVMiningWatch.analyze(var1.trace, var4) : null;
      boolean var6 = var5 != null && var5.count() >= var4.flagSignals;
      boolean var7 = reward(var0, var1, var2, !var6);
      if (var7) {
         FLPVRecruitPath.onMined(var0);
      }

      if (var7) {
         FLPVJobUnits.done(var0, FLPVJobUnits.Job.VEIN, Math.max(1, var1.rewarded));
      }

      if (var5 != null) {
         FLPVWorkGuard.noteGame(var0, "Жила", var1.game, var5, var7 && FLPVMiningConfig.flawless(var1.missCount()), var2);
      }

      return var7;
   }

   private static void watchEnd(ServerPlayer var0, FLPVOreNodes.Session var1) {
      FLPVMiningConfig.AntiBot var2 = FLPVMiningConfig.get().antibot;
      if (var2.enabled && (var1.trace.hits() >= var2.minHits || var1.trace.grips() >= var2.minSamples)) {
         FLPVWorkGuard.noteGame(var0, "Жила", var1.game, FLPVMiningWatch.analyze(var1.trace, var2), false, System.currentTimeMillis());
      }
   }

   private static boolean reward(ServerPlayer var0, FLPVOreNodes.Session var1, long var2, boolean var4) {
      long var5 = var2 - var1.startMs;
      if (var5 > var1.durationMs + 8000L) {
         var0.displayClientMessage(Component.literal("§c[Жила] Неудачно."), true);
         return false;
      } else if (var5 < var1.minElapsedMs()) {
         var0.displayClientMessage(Component.literal("§c[Жила] Слишком быстро — добыча не засчитана."), true);
         return false;
      } else {
         FLPVOreNodes.Node var7;
         synchronized (FLPVOreNodes.class) {
            var7 = NODES.get(var1.nodeKey);
         }

         if (var7 != null && var7.depletedUntil <= System.currentTimeMillis()) {
            ServerLevel var19 = levelOf(var0.server, var7.dim);
            if (var19 != null && var0.level() == var19 && !(var0.distanceToSqr(var7.x + 0.5, var7.y + 0.5, var7.z + 0.5) > 67.60000000000001)) {
               ItemStack var9 = isPickaxe(var0.getMainHandItem()) ? var0.getMainHandItem() : (isPickaxe(var0.getOffhandItem()) ? var0.getOffhandItem() : ItemStack.EMPTY);
               if (var9.isEmpty()) {
                  var0.displayClientMessage(Component.literal("§c[Жила] Кирка пропала из рук."), true);
                  return false;
               } else {
                  int var10 = var4 ? FLPVMiningConfig.oreFor(var1.missCount()) : 1;
                  Item var11 = (Item)BuiltInRegistries.ITEM.get(new ResourceLocation(var1.type.blockId()));
                  ItemStack var12 = new ItemStack(var11, var10);
                  if (!var0.getInventory().add(var12)) {
                     var0.drop(var12, false);
                  }

                  var1.rewarded = var10;
                  int var13 = FLPVMaterials.add(var0, (int)FLPVJobIncome.scale(var0.getUUID(), "ore-mat", var1.type.materials()));
                  var13 += FLPVMaterials.add(var0, oreTenths(var0.getUUID(), var10));
                  FLPVSkills.add(var0, FLPVSkills.Skill.MINE, FLPVMiningConfig.get().bonus.skillCountsBonus ? var10 : 1);
                  FLPV.LOGGER
                     .info(
                        "[Ore] {} mined {} at {} {} {} (+{} {} block, +{} materials, game {}, {} misses)",
                        new Object[]{
                           var0.getGameProfile().getName(),
                           var1.type.id(),
                           var7.x,
                           var7.y,
                           var7.z,
                           var10,
                           var1.type.blockId(),
                           var13,
                           FLPVMiningGames.IDS[var1.game],
                           var1.missCount()
                        }
                     );
                  InteractionHand var14 = var9 == var0.getMainHandItem() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                  var9.hurtAndBreak(4, var0, var1x -> var1x.broadcastBreakEvent(var14));
                  synchronized (FLPVOreNodes.class) {
                     deplete(var19, var7);
                  }

                  var0.sendSystemMessage(
                     Component.literal(
                        "§a[Жила] Успешно! "
                           + (var10 > 1 ? "§6БЕЗ ПРОМАХОВ: ×" + var10 + " §a" : "")
                           + "Получено: §e"
                           + var10
                           + " × "
                           + var1.type.title()
                           + (var13 > 0 ? " §7и §e+" + var13 + " троф." : "")
                     )
                  );
                  return true;
               }
            } else {
               var0.displayClientMessage(Component.literal("§c[Жила] Вы слишком далеко от жилы."), true);
               return false;
            }
         } else {
            var0.displayClientMessage(Component.literal("§7[Жила] Её уже выработали."), true);
            return false;
         }
      }
   }

   static {
      add(new FLPVOreNodes.OreType("coal", "Угольная руда", "minecraft:coal_ore", 0, 10));
      add(new FLPVOreNodes.OreType("iron", "Железная руда", "minecraft:iron_ore", 0, 12));
      add(new FLPVOreNodes.OreType("gold", "Золотая руда", "minecraft:gold_ore", 0, 14));
      add(new FLPVOreNodes.OreType("diamond", "Алмазная руда", "minecraft:diamond_ore", 0, 16));
   }

   public static final class Node {
      public String dim;
      public int x;
      public int y;
      public int z;
      public String type;
      public String blockId;
      public int respawnSeconds = 900;
      public long depletedUntil = 0L;
   }

   public record OreType(String id, String title, String blockId, int materials, int strikes) {
   }

   private static final class Session {
      final int id;
      final String nodeKey;
      final long startMs;
      final int durationMs;
      final FLPVOreNodes.OreType type;
      final int strikes;
      final FLPVPressClock clock;
      final Random zones;
      float zone;
      int good;
      int miss;
      int lockUntilMs;
      final FLPVPressClock traceClock;
      final int game;
      final FLPVMiningGames.Play play;
      final FLPVMiningWatch.Trace trace;
      int rewarded;

      Session(int var1, String var2, long var3, int var5, FLPVOreNodes.OreType var6, int var7) {
         this(var1, var2, var3, var5, var6, var7, 0);
      }

      Session(int var1, String var2, long var3, int var5, FLPVOreNodes.OreType var6, int var7, int var8) {
         this.id = var1;
         this.nodeKey = var2;
         this.startMs = var3;
         this.durationMs = var5;
         this.type = var6;
         this.game = var8;
         this.trace = new FLPVMiningWatch.Trace(var8);
         this.play = FLPVMiningGames.create(var8, new Random(FLPVOreNodes.RANDOM.nextLong()), this.trace);
         this.strikes = this.play != null ? this.play.strikes : var7;
         this.clock = new FLPVPressClock(var3, this.play != null ? 600 : 160);
         this.traceClock = new FLPVPressClock(var3, 600);
         this.zones = new Random(FLPVOreNodes.RANDOM.nextLong());
         this.zone = FLPVOreNodes.nextMiningZone(this.zones);
      }

      int goodCount() {
         return this.play != null ? this.play.good : this.good;
      }

      int missCount() {
         return this.play != null ? this.play.miss : this.miss;
      }

      int minElapsedMs() {
         return this.play != null ? this.play.minElapsedMs() : 600 + 120 * this.strikes;
      }
   }
}
