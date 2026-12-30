package com.flpv.blocklog;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Close;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Open;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityMultiPlaceEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;

public final class BlockLog {
   private static final int MAX_PENDING = 200000;
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(BlockLogStore.MSK);
   private static BlockLog.Config config = new BlockLog.Config();
   private static BlockLogStore store;
   private static final Object LOCK = new Object();
   private static ArrayList<BlockLogStore.Rec> pending = new ArrayList<>();
   private static long dropped;
   private static int tickCounter;
   private static long pruneAt;
   private static final Set<UUID> INSPECTING = new HashSet<>();
   private static final Map<UUID, BlockLog.Session> SESSIONS = new HashMap<>();
   private static final Map<UUID, BlockLog.Click> CLICKS = new HashMap<>();
   private static final Map<Object, String> IDS = new IdentityHashMap<>();
   private static final Map<ResourceKey<Level>, String> DIMS = new IdentityHashMap<>();

   private BlockLog() {
   }

   private static BlockLogStore store() {
      if (store == null) {
         store = new BlockLogStore(FLPVJson.dir().resolve("blocklog"));
      }

      return store;
   }

   private static void loadConfig() {
      Path var0 = FLPVJson.dir().resolve("blocklog.json");
      BlockLog.Config var1 = FLPVJson.read(var0, BlockLog.Config.class);
      if (var1 == null) {
         var1 = new BlockLog.Config();
         FLPVJson.write(var0, var1, true);
      }

      config = var1;
      store().limits(var1.keepDays, var1.maxTotalMb);
   }

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent var0) {
      loadConfig();
      store().prune();
      pruneAt = System.currentTimeMillis() + 3600000L;
   }

   @SubscribeEvent
   public static void onStopping(ServerStoppingEvent var0) {
      for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
         closeSession(var2, var2.containerMenu);
      }

      flush();
      store().await(15L);
      INSPECTING.clear();
      SESSIONS.clear();
      CLICKS.clear();
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (++tickCounter >= Math.max(1, config.flushSeconds) * 20) {
            tickCounter = 0;
            flush();
            long var1 = System.currentTimeMillis();
            if (var1 >= pruneAt) {
               pruneAt = var1 + 3600000L;
               store().prune();
            }
         }
      }
   }

   public static void flush() {
      ArrayList var0;
      synchronized (LOCK) {
         if (pending.isEmpty()) {
            return;
         }

         var0 = pending;
         pending = new ArrayList<>(Math.max(64, var0.size()));
      }

      store().append(var0);
   }

   private static String id(Block var0) {
      return IDS.computeIfAbsent(var0, var1 -> String.valueOf(BuiltInRegistries.BLOCK.getKey(var0)));
   }

   private static String id(Item var0) {
      return IDS.computeIfAbsent(var0, var1 -> String.valueOf(BuiltInRegistries.ITEM.getKey(var0)));
   }

   private static String dim(ResourceKey<Level> var0) {
      return DIMS.computeIfAbsent(var0, var0x -> var0x.location().toString().replace(':', '_').replace('/', '_'));
   }

   private static void add(byte var0, ResourceKey<Level> var1, BlockPos var2, String var3, String var4, String var5, int var6) {
      if (config.enabled) {
         BlockLogStore.Rec var7 = new BlockLogStore.Rec(
            System.currentTimeMillis(), var0, dim(var1), var2.getX(), var2.getY(), var2.getZ(), var3, var4, var5, var6
         );
         synchronized (LOCK) {
            if (pending.size() >= 200000) {
               if (dropped++ % 10000L == 0L) {
                  FLPV.LOGGER.warn("Block log: the writer is behind, {} lines dropped", dropped);
               }
            } else {
               pending.add(var7);
            }
         }
      }
   }

   public static void logBlock(byte var0, Level var1, BlockPos var2, BlockState var3, Player var4) {
      add(var0, var1.dimension(), var2, var4.getGameProfile().getName(), var4.getUUID().toString(), id(var3.getBlock()), 1);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onBreakInspect(BreakEvent var0) {
      if (var0.getPlayer() != null && INSPECTING.contains(var0.getPlayer().getUUID())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBreak(BreakEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide && var0.getPlayer() != null) {
         if (!var0.getState().isAir()) {
            logBlock((byte)0, var1, var0.getPos(), var0.getState(), var0.getPlayer());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onPlace(EntityPlaceEvent var0) {
      if (var0.getLevel() instanceof Level var1 && !var1.isClientSide && var0.getEntity() instanceof Player var2) {
         if (var0 instanceof EntityMultiPlaceEvent var7) {
            for (BlockSnapshot var5 : var7.getReplacedBlockSnapshots()) {
               logBlock((byte)1, var1, var5.getPos(), var1.getBlockState(var5.getPos()), var2);
            }
         } else {
            logBlock((byte)1, var1, var0.getPos(), var0.getPlacedBlock(), var2);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onExplosion(Detonate var0) {
      if (config.logExplosions && var0.getLevel() instanceof ServerLevel var1) {
         List var12 = var0.getAffectedBlocks();
         if (!var12.isEmpty()) {
            LivingEntity var3 = var0.getExplosion().getIndirectSourceEntity();
            Entity var4 = var0.getExplosion().getExploder();
            String var5 = var3 instanceof Player var6
               ? var6.getGameProfile().getName()
               : (
                  var3 != null
                     ? "#" + BuiltInRegistries.ENTITY_TYPE.getKey(var3.getType()).getPath()
                     : (var4 != null ? "#" + BuiltInRegistries.ENTITY_TYPE.getKey(var4.getType()).getPath() : "#взрыв")
               );
            String var13 = var3 instanceof Player var7 ? var7.getUUID().toString() : "-";
            int var14 = 0;

            for (BlockPos var9 : (List<BlockPos>)var12) {
               if (var14 >= config.maxExplosionBlocks) {
                  break;
               }

               LevelChunk var10 = var1.getChunkSource().getChunkNow(var9.getX() >> 4, var9.getZ() >> 4);
               if (var10 != null) {
                  BlockState var11 = var10.getBlockState(var9);
                  if (!var11.isAir()) {
                     add((byte)4, var1.dimension(), var9, var5, var13, id(var11.getBlock()), 1);
                     var14++;
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onRightClickTrack(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         BlockLog.Click var3 = CLICKS.computeIfAbsent(var1.getUUID(), var0x -> new BlockLog.Click());
         var3.dim = var1.level().dimension();
         var3.pos = var0.getPos();
         var3.tick = var1.level().getGameTime();
      }
   }

   public static void openSession(ServerPlayer var0, AbstractContainerMenu var1, BlockPos var2) {
      ServerLevel var3 = var0.serverLevel();
      BlockEntity var4 = blockEntity(var3, var2);
      if (var4 != null && count(var4) != null) {
         BlockLog.Session var5 = new BlockLog.Session();
         var5.menu = var1;
         var5.dim = var3.dimension();
         var5.pos[0] = var2.immutable();
         var5.before.add(count(var4));
         BlockPos var6 = chestPartner(var3, var2);
         BlockEntity var7 = var6 == null ? null : blockEntity(var3, var6);
         Object2IntOpenHashMap var8 = var7 == null ? null : count(var7);
         if (var8 != null) {
            var5.pos[1] = var6;
            var5.before.add(var8);
         }

         SESSIONS.put(var0.getUUID(), var5);
      }
   }

   @SubscribeEvent
   public static void onOpen(Open var0) {
      if (config.enabled && var0.getEntity() instanceof ServerPlayer var1) {
         BlockLog.Click var3 = CLICKS.get(var1.getUUID());
         if (var3 != null && var3.dim == var1.level().dimension() && var1.level().getGameTime() - var3.tick <= 5L) {
            openSession(var1, var0.getContainer(), var3.pos);
         }
      }
   }

   @SubscribeEvent
   public static void onClose(Close var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         closeSession(var1, var0.getContainer());
      }
   }

   public static void closeSession(ServerPlayer var0, AbstractContainerMenu var1) {
      BlockLog.Session var2 = SESSIONS.get(var0.getUUID());
      if (var2 != null && var2.menu == var1) {
         SESSIONS.remove(var0.getUUID());
         ServerLevel var3 = var0.server.getLevel(var2.dim);
         if (var3 != null) {
            String var4 = var0.getGameProfile().getName();
            String var5 = var0.getUUID().toString();

            for (int var6 = 0; var6 < var2.before.size(); var6++) {
               BlockEntity var7 = blockEntity(var3, var2.pos[var6]);
               Object2IntOpenHashMap var8 = var7 == null ? null : count(var7);
               if (var8 != null) {
                  Object2IntOpenHashMap var9 = var2.before.get(var6);
                  ObjectIterator var10 = var9.object2IntEntrySet().iterator();

                  while (var10.hasNext()) {
                     Entry var11 = (Entry)var10.next();
                     int var12 = var11.getIntValue() - var8.getInt(var11.getKey());
                     if (var12 > 0) {
                        add((byte)2, var2.dim, var2.pos[var6], var4, var5, id((Item)var11.getKey()), var12);
                     }
                  }

                  var10 = var8.object2IntEntrySet().iterator();

                  while (var10.hasNext()) {
                     Entry var14 = (Entry)var10.next();
                     int var15 = var14.getIntValue() - var9.getInt(var14.getKey());
                     if (var15 > 0) {
                        add((byte)3, var2.dim, var2.pos[var6], var4, var5, id((Item)var14.getKey()), var15);
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockEntity blockEntity(ServerLevel var0, BlockPos var1) {
      LevelChunk var2 = var0.getChunkSource().getChunkNow(var1.getX() >> 4, var1.getZ() >> 4);
      return var2 == null ? null : var2.getBlockEntity(var1);
   }

   private static Object2IntOpenHashMap<Item> count(BlockEntity var0) {
      Object2IntOpenHashMap var1 = new Object2IntOpenHashMap();
      if (var0 instanceof Container var6) {
         int var7 = 0;

         for (int var8 = var6.getContainerSize(); var7 < var8; var7++) {
            ItemStack var9 = var6.getItem(var7);
            if (!var9.isEmpty()) {
               var1.addTo(var9.getItem(), var9.getCount());
            }
         }

         return var1;
      } else {
         IItemHandler var2 = (IItemHandler)var0.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
         if (var2 == null) {
            return null;
         } else {
            int var3 = 0;

            for (int var4 = var2.getSlots(); var3 < var4; var3++) {
               ItemStack var5 = var2.getStackInSlot(var3);
               if (!var5.isEmpty()) {
                  var1.addTo(var5.getItem(), var5.getCount());
               }
            }

            return var1;
         }
      }
   }

   private static BlockPos chestPartner(Level var0, BlockPos var1) {
      BlockState var2 = var0.getBlockState(var1);
      return var2.getBlock() instanceof ChestBlock && var2.hasProperty(ChestBlock.TYPE) && var2.getValue(ChestBlock.TYPE) != ChestType.SINGLE
         ? var1.relative(ChestBlock.getConnectedDirection(var2)).immutable()
         : null;
   }

   private static boolean isContainer(ServerLevel var0, BlockPos var1) {
      BlockEntity var2 = blockEntity(var0, var1);
      return var2 instanceof Container || var2 != null && var2.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent();
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         closeSession(var1, var1.containerMenu);
         SESSIONS.remove(var1.getUUID());
         INSPECTING.remove(var1.getUUID());
         CLICKS.remove(var1.getUUID());
      }
   }

   public static boolean inspecting(Player var0) {
      return INSPECTING.contains(var0.getUUID());
   }

   public static void setInspecting(ServerPlayer var0, boolean var1) {
      if (var1) {
         INSPECTING.add(var0.getUUID());
      } else {
         INSPECTING.remove(var0.getUUID());
      }

      var0.sendSystemMessage(
         Component.literal(var1 ? "§6[CO] Режим проверки включён §7(ЛКМ: история блока, ПКМ: сундук или соседний блок)" : "§6[CO] Режим проверки выключен")
      );
   }

   private static boolean shouldShow(ServerPlayer var0, BlockPos var1) {
      BlockLog.Click var2 = CLICKS.computeIfAbsent(var0.getUUID(), var0x -> new BlockLog.Click());
      long var3 = var0.level().getGameTime();
      if (var2.shown.equals(var1) && var3 - var2.shownTick < 6L) {
         return false;
      } else {
         var2.shown = var1.immutable();
         var2.shownTick = var3;
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onLeftClick(LeftClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && INSPECTING.contains(var1.getUUID())) {
         var0.setCanceled(true);
         if (var0.getAction() == Action.START && shouldShow(var1, var0.getPos())) {
            show(var1, var0.getPos(), var0.getPos(), 19, "Блок");
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onRightClick(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && INSPECTING.contains(var1.getUUID())) {
         var0.setCanceled(true);
         var0.setCancellationResult(InteractionResult.SUCCESS);
         if (var0.getHand() == InteractionHand.MAIN_HAND) {
            ServerLevel var6 = var1.serverLevel();
            BlockPos var3 = var0.getPos();
            if (isContainer(var6, var3)) {
               if (!shouldShow(var1, var3)) {
                  return;
               }

               BlockPos var4 = chestPartner(var6, var3);
               show(var1, var3, var4 == null ? var3 : var4, 12, "Контейнер");
            } else {
               Direction var7 = var0.getFace() == null ? Direction.UP : var0.getFace();
               BlockPos var5 = var3.relative(var7);
               if (!shouldShow(var1, var5)) {
                  return;
               }

               show(var1, var5, var5, 19, "Блок");
            }
         }
      }
   }

   private static void show(ServerPlayer var0, BlockPos var1, BlockPos var2, int var3, String var4) {
      flush();
      BlockLogStore.Query var5 = new BlockLogStore.Query(
         dim(var0.level().dimension()),
         Math.min(var1.getX(), var2.getX()),
         Math.min(var1.getY(), var2.getY()),
         Math.min(var1.getZ(), var2.getZ()),
         Math.max(var1.getX(), var2.getX()),
         Math.max(var1.getY(), var2.getY()),
         Math.max(var1.getZ(), var2.getZ()),
         var3,
         0L,
         Math.max(1, config.inspectLines)
      );
      String var6 = "§6[CO] §7" + var4 + " " + var1.getX() + " " + var1.getY() + " " + var1.getZ() + ":";
      reply(var0, store().lookup(var5), var6, false);
   }

   private static void reply(ServerPlayer var0, Future<List<BlockLogStore.Rec>> var1, String var2, boolean var3) {
      MinecraftServer var4 = var0.server;
      UUID var5 = var0.getUUID();
      CompletableFuture.runAsync(() -> {
         List var5x;
         try {
            var5x = (List)var1.get(20L, TimeUnit.SECONDS);
         } catch (Exception var7) {
            var5x = null;
         }

         List<BlockLogStore.Rec> var6 = var5x;
         var4.execute(() -> {
            ServerPlayer var5xx = var4.getPlayerList().getPlayer(var5);
            if (var5xx != null) {
               var5xx.sendSystemMessage(Component.literal(var2));
               if (var6 == null) {
                  var5xx.sendSystemMessage(Component.literal("§c  Журнал не ответил, попробуйте ещё раз"));
               } else if (var6.isEmpty()) {
                  var5xx.sendSystemMessage(Component.literal("§7  Нет записей"));
               } else {
                  for (BlockLogStore.Rec var7x : var6) {
                     var5xx.sendSystemMessage(Component.literal("  " + format(var7x, var3)));
                  }
               }
            }
         });
      });
   }

   public static String format(BlockLogStore.Rec var0, boolean var1) {
      String var2 = switch (var0.action) {
         case 0 -> "§cсломал";
         case 1 -> "§aпоставил";
         case 2 -> "§cвзял";
         case 3 -> "§aположил";
         default -> "§6взорвал";
      };
      String var3 = var0.action != 2 && var0.action != 3 ? var0.id : var0.count + "× " + var0.id;
      return "§7"
         + TIME.format(Instant.ofEpochMilli(var0.time))
         + " §f"
         + var0.name
         + " "
         + var2
         + " §f"
         + var3
         + (var1 ? " §8(" + var0.x + " " + var0.y + " " + var0.z + ")" : "");
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("co").requires(var0x -> var0x.hasPermission(2)))
         .executes(var0x -> help((CommandSourceStack)var0x.getSource()));

      for (String var5 : new String[]{"i", "inspect"}) {
         var1.then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var5).executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), null)))
                  .then(Commands.literal("on").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), true))))
               .then(Commands.literal("off").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), false)))
         );
      }

      var1.then(
         Commands.literal("lookup")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("radius", IntegerArgumentType.integer(1, 32))
                     .executes(var0x -> lookup((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius"), 24)))
                  .then(
                     Commands.argument("hours", IntegerArgumentType.integer(1, 336))
                        .executes(
                           var0x -> lookup(
                              (CommandSourceStack)var0x.getSource(),
                              IntegerArgumentType.getInteger(var0x, "radius"),
                              IntegerArgumentType.getInteger(var0x, "hours")
                           )
                        )
                  )
            )
      );
      var0.getDispatcher().register(var1);
   }

   private static int help(CommandSourceStack var0) {
      var0.sendSuccess(
         () -> Component.literal("§6[CO] §f/co i §7— режим проверки (вкл/выкл), §f/co i off §7— выключить, §f/co lookup <радиус> [часы] §7— изменения рядом"),
         false
      );
      return 1;
   }

   private static int toggle(CommandSourceStack var0, Boolean var1) {
      ServerPlayer var2 = var0.getPlayer();
      if (var2 == null) {
         var0.sendFailure(Component.literal("§c[CO] Только для игрока"));
         return 0;
      } else {
         boolean var3 = var1 != null ? var1 : !INSPECTING.contains(var2.getUUID());
         setInspecting(var2, var3);
         return 1;
      }
   }

   private static int lookup(CommandSourceStack var0, int var1, int var2) {
      ServerPlayer var3 = var0.getPlayer();
      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[CO] Только для игрока"));
         return 0;
      } else {
         flush();
         BlockPos var4 = var3.blockPosition();
         BlockLogStore.Query var5 = new BlockLogStore.Query(
            dim(var3.level().dimension()),
            var4.getX() - var1,
            var4.getY() - var1,
            var4.getZ() - var1,
            var4.getX() + var1,
            var4.getY() + var1,
            var4.getZ() + var1,
            31,
            System.currentTimeMillis() - var2 * 3600000L,
            15
         );
         reply(var3, store().lookup(var5), "§6[CO] §7Изменения в радиусе " + var1 + " за " + var2 + " ч (новые сверху):", true);
         return 1;
      }
   }

   public static List<BlockLogStore.Rec> lookupForTests(Level var0, BlockPos var1, BlockPos var2, int var3, int var4) {
      flush();
      BlockLogStore.Query var5 = new BlockLogStore.Query(
         dim(var0.dimension()),
         Math.min(var1.getX(), var2.getX()),
         Math.min(var1.getY(), var2.getY()),
         Math.min(var1.getZ(), var2.getZ()),
         Math.max(var1.getX(), var2.getX()),
         Math.max(var1.getY(), var2.getY()),
         Math.max(var1.getZ(), var2.getZ()),
         var3,
         0L,
         var4
      );

      try {
         return store().lookup(var5).get(20L, TimeUnit.SECONDS);
      } catch (Exception var7) {
         throw new IllegalStateException("block log lookup failed", var7);
      }
   }

   public static boolean hasSessionForTests(Player var0) {
      return SESSIONS.containsKey(var0.getUUID());
   }

   private static final class Click {
      ResourceKey<Level> dim;
      BlockPos pos = BlockPos.ZERO;
      long tick = Long.MIN_VALUE;
      BlockPos shown = BlockPos.ZERO;
      long shownTick = Long.MIN_VALUE;
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int keepDays = 14;
      public int maxTotalMb = 2048;
      public int flushSeconds = 5;
      public boolean logExplosions = true;
      public int maxExplosionBlocks = 2000;
      public int inspectLines = 10;
   }

   private static final class Session {
      AbstractContainerMenu menu;
      ResourceKey<Level> dim;
      final BlockPos[] pos = new BlockPos[2];
      final List<Object2IntOpenHashMap<Item>> before = new ArrayList<>(2);
   }
}
