package com.flpv.heads;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.network.FLPVHeadClearS2CPacket;
import com.flpv.network.FLPVHeadS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.FLPVBackendClient;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVHeads {
   private static final FLPVHeads.Sink NETWORK = new FLPVHeads.Sink() {
      @Override
      public void toAll(Object var1) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), var1);
      }

      @Override
      public void toPlayer(ServerPlayer var1, Object var2) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var2);
      }
   };
   private static final HeadSync.Transport SITE = new HeadSync.Transport() {
      @Override
      public FLPVBackendClient.Reply batch(String var1) {
         return FLPVBackendClient.headsBatch(var1);
      }

      @Override
      public FLPVBackendClient.Reply changes(long var1, int var3) {
         return FLPVBackendClient.headsChanges(var1, var3);
      }
   };
   private static final HeadSync SYNC = new HeadSync(SITE);
   private static FLPVHeads.Sink sink = NETWORK;
   private static Path configFile;
   private static long configStamp = Long.MIN_VALUE;
   private static final Map<UUID, String[]> SENT = new HashMap<>();
   private static int tick;
   private static Set<String> blocked;

   private FLPVHeads() {
   }

   public static HeadSync sync() {
      return SYNC;
   }

   public static void testHooks(FLPVHeads.Sink var0, Path var1) {
      sink = var0 == null ? NETWORK : var0;
      configFile = var1;
      configStamp = Long.MIN_VALUE;
   }

   private static Path file() {
      return configFile != null ? configFile : FLPVJson.dir().resolve("heads.json");
   }

   public static void reloadConfig(MinecraftServer var0) {
      Path var1 = file();

      try {
         long var2 = Files.exists(var1) ? Files.getLastModifiedTime(var1).toMillis() * 31L + Files.size(var1) : -1L;
         if (var2 == configStamp && configStamp != Long.MIN_VALUE) {
            return;
         }

         configStamp = var2;
         HeadConfig var4 = FLPVJson.read(var1, HeadConfig.class);
         if (var4 == null) {
            var4 = new HeadConfig();
            if (var2 < 0L) {
               FLPVJson.write(var1, var4, true);
               FLPVJson.flushForTests();
            }
         }

         var4.normalized();
         boolean var5 = SYNC.enabled();
         SYNC.setConfig(var4);
         if (var5 != var4.enabled) {
            FLPV.LOGGER.info("[Heads] player heads are now {}", var4.enabled ? "ON" : "OFF");
         }

         applyEnabled(var0);
      } catch (Exception var6) {
         FLPV.LOGGER.warn("[Heads] cannot read heads.json: {}", var6.toString());
      }
   }

   private static void applyEnabled(MinecraftServer var0) {
      if (SYNC.enabled()) {
         if (!SYNC.running()) {
            SYNC.reset();

            for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
               SYNC.onLogin(var2.getGameProfile().getName());
            }

            SYNC.start();
         }
      } else if (SYNC.running() || !SENT.isEmpty()) {
         SYNC.stop();

         for (UUID var4 : SENT.keySet()) {
            sink.toAll(new FLPVHeadClearS2CPacket(var4, 255));
         }

         SENT.clear();
         SYNC.reset();
      }
   }

   private static synchronized Set<String> blockedSet() {
      if (blocked == null) {
         blocked = new TreeSet<>();

         try {
            FLPVHeads.BlockedFile var0 = FLPVJson.read(FLPVJson.dir().resolve("heads_blocked.json"), FLPVHeads.BlockedFile.class);
            if (var0 != null && var0.nicks != null) {
               for (String var2 : var0.nicks) {
                  if (var2 != null && !var2.isBlank()) {
                     blocked.add(HeadStore.key(var2.trim()));
                  }
               }
            }
         } catch (RuntimeException var3) {
         }
      }

      return blocked;
   }

   public static boolean isBlocked(String var0) {
      return var0 != null && blockedSet().contains(HeadStore.key(var0));
   }

   public static synchronized List<String> blockedNicks() {
      return new ArrayList<>(blockedSet());
   }

   private static synchronized void saveBlocked() {
      FLPVHeads.BlockedFile var0 = new FLPVHeads.BlockedFile();
      var0.nicks = new ArrayList<>(blockedSet());
      FLPVJson.write(FLPVJson.dir().resolve("heads_blocked.json"), var0, true);
   }

   public static synchronized boolean block(MinecraftServer var0, String var1) {
      if (!blockedSet().add(HeadStore.key(var1))) {
         return false;
      } else {
         saveBlocked();

         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            if (var3.getGameProfile().getName().equalsIgnoreCase(var1)) {
               SENT.remove(var3.getUUID());

               for (HeadSide var7 : HeadSide.values()) {
                  sink.toAll(new FLPVHeadClearS2CPacket(var3.getUUID(), var7.id));
               }
            }
         }

         return true;
      }
   }

   public static synchronized boolean unblock(String var0) {
      if (!blockedSet().remove(HeadStore.key(var0))) {
         return false;
      } else {
         saveBlocked();
         SYNC.markDirty(var0);
         return true;
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      RequiredArgumentBuilder var1 = Commands.argument("nick", StringArgumentType.word());
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("head").requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.literal("remove")
                        .then(
                           var1.executes(
                              var0x -> {
                                 String var1x = StringArgumentType.getString(var0x, "nick");
                                 boolean var2 = block(((CommandSourceStack)var0x.getSource()).getServer(), var1x);
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          var2 ? "§a[Головы] Голова с сайта игрока " + var1x + " убрана." : "§e[Головы] У " + var1x + " голова уже убрана."
                                       ),
                                       true
                                    );
                                 return var2 ? 1 : 0;
                              }
                           )
                        )
                  ))
               .then(
                  Commands.literal("restore")
                     .then(
                        Commands.argument("nick", StringArgumentType.word())
                           .executes(
                              var0x -> {
                                 String var1x = StringArgumentType.getString(var0x, "nick");
                                 boolean var2 = unblock(var1x);
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          var2 ? "§a[Головы] Голова игрока " + var1x + " вернётся." : "§e[Головы] У " + var1x + " голова не была убрана."
                                       ),
                                       true
                                    );
                                 return var2 ? 1 : 0;
                              }
                           )
                     )
               ))
            .then(
               Commands.literal("list")
                  .executes(
                     var0x -> {
                        List var1x = blockedNicks();
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(() -> Component.literal("§6[Головы] Убраны у: " + (var1x.isEmpty() ? "никого" : String.join(", ", var1x))), false);
                        return var1x.size();
                     }
                  )
            )
      );
   }

   public static void flush(MinecraftServer var0) {
      if (SYNC.enabled()) {
         Set<String> var1 = SYNC.drainDirty();
         if (!var1.isEmpty()) {
            HashMap<String, ServerPlayer> var2 = new HashMap<>();

            for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
               var2.put(var4.getGameProfile().getName().toLowerCase(Locale.ROOT), var4);
            }

            for (String var15 : var1) {
               ServerPlayer var5 = (ServerPlayer)var2.get(var15);
               if (var5 != null) {
                  HeadStore.Entry var6 = isBlocked(var15) ? null : SYNC.store().get(var15);
                  String[] var7 = SENT.computeIfAbsent(var5.getUUID(), var0x -> new String[3]);

                  for (HeadSide var11 : HeadSide.values()) {
                     HeadStore.Slot var12 = var6 == null ? null : var6.slot(var11);
                     String var13 = var12 == null ? null : var12.hash();
                     if (!Objects.equals(var7[var11.id], var13)) {
                        var7[var11.id] = var13;
                        if (var12 == null) {
                           sink.toAll(new FLPVHeadClearS2CPacket(var5.getUUID(), var11.id));
                        } else {
                           sink.toAll(new FLPVHeadS2CPacket(var5.getUUID(), var11.id, var13, var12.pixels()));
                        }
                     }
                  }

                  if (var7[0] == null && var7[1] == null && var7[2] == null) {
                     SENT.remove(var5.getUUID());
                  }
               }
            }
         }
      }
   }

   static void sendSnapshotTo(MinecraftServer var0, ServerPlayer var1) {
      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (SENT.containsKey(var3.getUUID())) {
            HeadStore.Entry var4 = isBlocked(var3.getGameProfile().getName()) ? null : SYNC.store().get(var3.getGameProfile().getName());
            if (var4 != null) {
               for (HeadSide var8 : HeadSide.values()) {
                  HeadStore.Slot var9 = var4.slot(var8);
                  if (var9 != null) {
                     sink.toPlayer(var1, new FLPVHeadS2CPacket(var3.getUUID(), var8.id, var9.hash(), var9.pixels()));
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      reloadConfig(var0.getServer());
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      SYNC.stop();
      SYNC.reset();
      SENT.clear();
   }

   @SubscribeEvent
   public static void onLoggedIn(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && SYNC.enabled()) {
         String var3 = var1.getGameProfile().getName();
         SYNC.onLogin(var3);
         if (SYNC.store().get(var3) != null) {
            SYNC.markDirty(var3);
         }

         sendSnapshotTo(var1.server, var1);
      }
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && SYNC.enabled()) {
         SYNC.onLogout(var1.getGameProfile().getName());
         if (SENT.remove(var1.getUUID()) != null) {
            sink.toAll(new FLPVHeadClearS2CPacket(var1.getUUID(), 255));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         int var2 = ++tick;
         if (var2 % 100 == 0) {
            reloadConfig(var1);
         }

         if (SYNC.enabled()) {
            if (var2 % 20 == 0) {
               flush(var1);
            }

            if (var2 % 1200 == 0) {
               SYNC.purge();
            }
         }
      }
   }

   public static void testReset() {
      SYNC.stop();
      SYNC.reset();
      SYNC.setConfig(new HeadConfig());
      SYNC.setTransport(SITE);

      for (String var1 : new HashSet<>(SYNC.onlineLower())) {
         SYNC.onLogout(var1);
      }

      SENT.clear();
      sink = NETWORK;
      configFile = null;
      configStamp = Long.MIN_VALUE;
   }

   private static final class BlockedFile {
      List<String> nicks = new ArrayList<>();
   }

   public interface Sink {
      void toAll(Object var1);

      void toPlayer(ServerPlayer var1, Object var2);
   }
}
