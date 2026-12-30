package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.Tags.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangeGameModeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVAdventureMode {
   public static final String COBWEB = "minecraft:cobweb";
   private static final int CHECK_TICKS = 40;
   private static final Set<UUID> ALLOWED = new HashSet<>();
   private static boolean loaded;

   private FLPVAdventureMode() {
   }

   public static boolean exempt(ServerPlayer var0) {
      return var0.hasPermissions(2) || allowed(var0.getUUID()) || FLPVMedia.hasRights(var0);
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("gm_allowed.txt");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            if (Files.exists(file())) {
               for (String var1 : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                  try {
                     if (!var1.isBlank()) {
                        ALLOWED.add(UUID.fromString(var1.trim()));
                     }
                  } catch (IllegalArgumentException var3) {
                  }
               }
            }
         } catch (Exception var4) {
            FLPV.LOGGER.warn("gm_allowed.txt: could not read", var4);
         }
      }
   }

   private static synchronized void save() {
      try {
         Files.createDirectories(file().getParent());
         Files.write(file(), ALLOWED.stream().map(UUID::toString).toList(), StandardCharsets.UTF_8);
      } catch (Exception var1) {
         FLPV.LOGGER.warn("gm_allowed.txt: could not write", var1);
      }
   }

   public static synchronized boolean allowed(UUID var0) {
      ensureLoaded();
      return var0 != null && ALLOWED.contains(var0);
   }

   public static synchronized int give(CommandSourceStack var0, ServerPlayer var1, String var2) {
      ensureLoaded();
      String var4 = var2.toLowerCase(Locale.ROOT);

      GameType var3 = switch (var4) {
         case "0", "s", "survival", "выживание" -> GameType.SURVIVAL;
         case "1", "c", "creative", "креатив" -> GameType.CREATIVE;
         case "2", "a", "adventure", "приключение" -> GameType.ADVENTURE;
         case "3", "sp", "spectator", "наблюдатель" -> GameType.SPECTATOR;
         default -> null;
      };
      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[FLPV] Режим: survival, creative, adventure или spectator (или 0-3)."));
         return 0;
      } else {
         if (var3 == GameType.ADVENTURE) {
            ALLOWED.remove(var1.getUUID());
         } else {
            ALLOWED.add(var1.getUUID());
         }

         save();
         var1.setGameMode(var3);
         String var5 = var1.getGameProfile().getName();
         FLPVActionLog.log(var0.getTextName(), var5, "выдан режим игры", var3.getName());
         var0.sendSuccess(
            () -> Component.literal(
               "§a[FLPV] "
                  + var5
                  + ": режим §e"
                  + var3.getName()
                  + (var3 == GameType.ADVENTURE ? " §7(снова как у всех)" : " §7(сохраняется, вернуть: /fp gm " + var5 + " adventure)")
            ),
            true
         );
         return 1;
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)Commands.literal("fp")
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("gm").requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.argument("player", EntityArgument.player())
                           .then(
                              Commands.argument("mode", StringArgumentType.word())
                                 .suggests(
                                    (var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"survival", "creative", "adventure", "spectator"}, var1)
                                 )
                                 .executes(
                                    var0x -> give(
                                       (CommandSourceStack)var0x.getSource(),
                                       EntityArgument.getPlayer(var0x, "player"),
                                       StringArgumentType.getString(var0x, "mode")
                                    )
                                 )
                           )
                     )
               )
         );
   }

   public static boolean enforce(ServerPlayer var0) {
      if (var0 != null && var0.connection != null && !exempt(var0)) {
         GameType var1 = var0.gameMode.getGameModeForPlayer();
         if (var1 != GameType.SURVIVAL && var1 != GameType.CREATIVE) {
            return false;
         } else {
            var0.setGameMode(GameType.ADVENTURE);
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean isShears(ItemStack var0) {
      return !var0.isEmpty() && (var0.getItem() instanceof ShearsItem || var0.is(Items.SHEARS));
   }

   public static boolean tagShears(ItemStack var0) {
      if (!isShears(var0)) {
         return false;
      } else {
         ListTag var1 = var0.getOrCreateTag().getList("CanDestroy", 8);

         for (int var2 = 0; var2 < var1.size(); var2++) {
            if ("minecraft:cobweb".equals(var1.getString(var2))) {
               return false;
            }
         }

         var1.add(StringTag.valueOf("minecraft:cobweb"));
         var0.getTag().put("CanDestroy", var1);
         return true;
      }
   }

   private static void tagShears(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      boolean var2 = false;

      for (int var3 = 0; var3 < var1.getContainerSize(); var3++) {
         var2 |= tagShears(var1.getItem(var3));
      }

      if (var2) {
         var1.setChanged();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onModeChange(PlayerChangeGameModeEvent var0) {
      if ((var0.getNewGameMode() == GameType.SURVIVAL || var0.getNewGameMode() == GameType.CREATIVE)
         && var0.getEntity() instanceof ServerPlayer var1
         && !exempt(var1)) {
         var0.setNewGameMode(GameType.ADVENTURE);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         enforce(var1);
         tagShears(var1);
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         enforce(var1);
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer().getTickCount() % 40 == 0) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            enforce(var2);
            tagShears(var2);
         }
      }
   }
}
