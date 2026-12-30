package com.flpv.compat.parcool;

import com.flpv.FLPV;
import com.flpv.network.FLPVNetwork;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVClingBlacklist {
   static final String DEFAULT_MESSAGE = "§cЗа этот блок нельзя зацепиться";
   private static final List<String> DEFAULTS = List.of(
      "minecraft:oak_log",
      "minecraft:spruce_log",
      "minecraft:birch_log",
      "minecraft:jungle_log",
      "minecraft:acacia_log",
      "minecraft:dark_oak_log",
      "minecraft:mangrove_log",
      "minecraft:cherry_log",
      "minecraft:stripped_oak_log",
      "minecraft:stripped_spruce_log",
      "minecraft:stripped_birch_log",
      "minecraft:stripped_jungle_log",
      "minecraft:stripped_acacia_log",
      "minecraft:stripped_dark_oak_log",
      "minecraft:stripped_mangrove_log",
      "minecraft:stripped_cherry_log",
      "minecraft:oak_wood",
      "minecraft:spruce_wood",
      "minecraft:birch_wood",
      "minecraft:jungle_wood",
      "minecraft:acacia_wood",
      "minecraft:dark_oak_wood",
      "minecraft:mangrove_wood",
      "minecraft:cherry_wood",
      "minecraft:oak_leaves",
      "minecraft:spruce_leaves",
      "minecraft:birch_leaves",
      "minecraft:jungle_leaves",
      "minecraft:acacia_leaves",
      "minecraft:dark_oak_leaves",
      "minecraft:mangrove_leaves",
      "minecraft:cherry_leaves"
   );
   private static volatile Set<String> server = Collections.emptySet();
   private static volatile Set<String> client = Collections.emptySet();
   private static volatile String message = "§cЗа этот блок нельзя зацепиться";
   private static volatile String clientMessage = "§cЗа этот блок нельзя зацепиться";
   private static long loadedStamp = Long.MIN_VALUE;
   private static long checkedAt;
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();

   private FLPVClingBlacklist() {
   }

   static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("parcool_cling_blacklist.txt");
   }

   static Set<String> blocks(Level var0) {
      if (var0.isClientSide) {
         return client;
      } else {
         reloadIfChanged(false);
         return server;
      }
   }

   public static boolean touchesBlocked(Player var0, Vec3 var1) {
      Set var2 = blocks(var0.level());
      if (!var2.isEmpty() && var1 != null) {
         Vec3 var3 = new Vec3(var1.x, 0.0, var1.z);
         if (var3.lengthSqr() < 1.0E-6) {
            return false;
         } else {
            var3 = var3.normalize();
            double[] var4 = new double[]{0.15, 0.85, Math.max(1.0, var0.getEyeHeight() - 0.1)};

            for (byte var5 = 1; var5 >= -1; var5 -= 2) {
               for (double var9 : new double[]{0.35, 0.65, 1.05}) {
                  double var11 = var0.getX() + var3.x * var5 * var9;
                  double var13 = var0.getZ() + var3.z * var5 * var9;

                  for (double var18 : var4) {
                     ResourceLocation var20 = ForgeRegistries.BLOCKS
                        .getKey(var0.level().getBlockState(BlockPos.containing(var11, var0.getY() + var18, var13)).getBlock());
                     if (var20 != null && var2.contains(var20.toString())) {
                        return true;
                     }
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isForbiddenCling(Player var0, Vec3 var1) {
      return var0 != null && touchesBlocked(var0, var1);
   }

   public static void tell(Player var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = TOLD.get(var0.getUUID());
      if (var3 == null || var1 - var3 >= 1000L) {
         TOLD.put(var0.getUUID(), var1);
         var0.displayClientMessage(Component.literal(var0.level().isClientSide ? clientMessage : message), true);
      }
   }

   static void acceptFromServer(List<String> var0, String var1) {
      client = Collections.unmodifiableSet(new TreeSet<>(var0));
      clientMessage = var1 != null && !var1.isBlank() ? var1 : "§cЗа этот блок нельзя зацепиться";
   }

   private static synchronized void reloadIfChanged(boolean var0) {
      long var1 = System.currentTimeMillis();
      if (var0 || var1 - checkedAt >= 1000L) {
         checkedAt = var1;

         try {
            Path var3 = file();
            if (!Files.exists(var3)) {
               write(new TreeSet<>(DEFAULTS), "§cЗа этот блок нельзя зацепиться");
            }

            long var4 = Files.getLastModifiedTime(var3).toMillis();
            if (!var0 && var4 == loadedStamp) {
               return;
            }

            TreeSet var6 = new TreeSet();
            String var7 = "§cЗа этот блок нельзя зацепиться";

            for (String var9 : Files.readAllLines(var3, StandardCharsets.UTF_8)) {
               String var10 = var9.trim();
               if (!var10.isEmpty() && !var10.startsWith("#")) {
                  if (var10.startsWith("message=")) {
                     var7 = var10.substring("message=".length());
                  } else {
                     ResourceLocation var11 = ResourceLocation.tryParse(var10);
                     if (var11 != null) {
                        var6.add(var11.toString());
                     }
                  }
               }
            }

            server = Collections.unmodifiableSet(var6);
            message = var7;
            loadedStamp = var4;
         } catch (Exception var12) {
            FLPV.LOGGER.warn("[FLPV] ParCool cling blacklist could not be read", var12);
         }
      }
   }

   private static synchronized boolean write(Set<String> var0, String var1) {
      try {
         Path var2 = file();
         Files.createDirectories(var2.getParent());
         StringBuilder var3 = new StringBuilder();
         var3.append("# ParCool: blocks nobody may hang on (hang_on). One block id per line, blocks of other mods too (some_mod:rubber_log).\n");
         var3.append("# Edited while the server runs: reread by itself. Commands: /parcoolblacklist add|remove <block>, list, reload\n");
         var3.append("message=").append(var1).append('\n');

         for (String var5 : var0) {
            var3.append(var5).append('\n');
         }

         Files.writeString(var2, var3.toString(), StandardCharsets.UTF_8);
         server = Collections.unmodifiableSet(new TreeSet<>(var0));
         message = var1;
         loadedStamp = Files.getLastModifiedTime(var2).toMillis();
         return true;
      } catch (Exception var6) {
         FLPV.LOGGER.warn("[FLPV] ParCool cling blacklist could not be written", var6);
         return false;
      }
   }

   public static void setForTests(Set<String> var0) {
      write(new TreeSet<>(var0), "§cЗа этот блок нельзя зацепиться");
   }

   public static Set<String> serverList() {
      reloadIfChanged(false);
      return server;
   }

   static void sync(ServerPlayer var0) {
      reloadIfChanged(false);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), FLPVParCoolS2CPacket.blacklist(new ArrayList<>(server), message));
   }

   static void syncAll(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            sync(var2);
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sync(var1);
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "parcoolblacklist"
                           )
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("add")
                              .then(
                                 Commands.argument("block", StringArgumentType.greedyString())
                                    .executes(var0x -> change((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "block"), true))
                              )
                        ))
                     .then(
                        Commands.literal("remove")
                           .then(
                              Commands.argument("block", StringArgumentType.greedyString())
                                 .executes(var0x -> change((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "block"), false))
                           )
                     ))
                  .then(
                     Commands.literal("list")
                        .executes(
                           var0x -> {
                              Set var1 = serverList();
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§7[ParCool] Нельзя цепляться (" + var1.size() + "): §f" + (var1.isEmpty() ? "пусто" : String.join(", ", var1))
                                    ),
                                    false
                                 );
                              return var1.size();
                           }
                        )
                  ))
               .then(Commands.literal("reload").executes(var0x -> {
                  reloadIfChanged(true);
                  syncAll(((CommandSourceStack)var0x.getSource()).getServer());
                  int var1 = server.size();
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§7[ParCool] Список перечитан: " + var1 + " блоков."), true);
                  return var1;
               }))
         );
   }

   private static int change(CommandSourceStack var0, String var1, boolean var2) {
      ResourceLocation var3 = ResourceLocation.tryParse(var1.trim());
      if (var3 != null && (!var2 || ForgeRegistries.BLOCKS.containsKey(var3))) {
         reloadIfChanged(true);
         TreeSet var4 = new TreeSet<>(server);
         boolean var5 = var2 ? var4.add(var3.toString()) : var4.remove(var3.toString());
         if (var5 && !write(var4, message)) {
            var0.sendFailure(Component.literal("[ParCool] Не удалось записать " + file()));
            return 0;
         } else {
            syncAll(var0.getServer());
            var0.sendSuccess(() -> Component.literal("§7[ParCool] " + (var2 ? "Добавлен" : "Убран") + ": §f" + var3 + (var5 ? "" : " §7(без изменений)")), true);
            return 1;
         }
      } else {
         var0.sendFailure(Component.literal("[ParCool] Нет такого блока: " + var1));
         return 0;
      }
   }
}
