package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVVanish;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPassBadge {
   public static final String APP = "badge";
   public static final int S_ALL = 1;
   public static final int S_ONE = 2;
   public static final int NONE = 0;
   public static final int PASS = 1;
   public static final int GOLD = 2;
   private static final ResourceLocation FONT = new ResourceLocation("flpv", "marks");
   private static FLPVPassBadge.Store store;
   private static boolean dirty;
   private static final Map<UUID, Integer> TOLD = new HashMap<>();
   private static int ticks;

   private FLPVPassBadge() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("pass_badges.json");
   }

   private static FLPVPassBadge.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), FLPVPassBadge.Store.class);
         if (store == null) {
            store = new FLPVPassBadge.Store();
         }

         if (store.players == null) {
            store.players = new HashMap<>();
         }
      }

      return store;
   }

   public static synchronized int of(UUID var0) {
      FLPVPassBadge.Entry var1 = var0 == null ? null : store().players.get(var0.toString());
      return var1 == null ? 0 : var1.tier();
   }

   public static synchronized void fromSite(ServerPlayer var0, Boolean var1, String var2) {
      if (var0 != null && (var1 != null || var2 != null)) {
         String var3 = var2 == null ? "" : var2.trim().toLowerCase(Locale.ROOT);
         int var4 = var3.contains("gold") ? 2 : (!Boolean.TRUE.equals(var1) && (var3.isEmpty() || var3.equals("none") || var3.equals("free")) ? 0 : 1);
         FLPVPassBadge.Entry var5 = store().players.get(var0.getUUID().toString());
         if ((var5 != null || var4 != 0) && (var5 == null || var5.site != var4)) {
            if (var5 == null) {
               store().players.put(var0.getUUID().toString(), var5 = new FLPVPassBadge.Entry());
            }

            var5.name = var0.getGameProfile().getName();
            var5.site = var4;
            dirty = true;
            tell(var0.server);
         }
      }
   }

   public static Component mark(UUID var0) {
      int var1 = of(var0);
      return var1 == 0 ? null : Component.literal(var1 == 2 ? "\ue1a0 " : "\ue1a1 ").withStyle(Style.EMPTY.withFont(FONT).withColor(16777215));
   }

   private static synchronized void tell(MinecraftServer var0) {
      if (var0 != null) {
         List<ServerPlayer> var1 = var0.getPlayerList().getPlayers();

         for (ServerPlayer var3 : var1) {
            if (!FLPVVanish.isVanished(var3.getUUID())) {
               int var4 = of(var3.getUUID());
               Integer var5 = TOLD.put(var3.getUUID(), var4);
               if (var5 == null ? var4 != 0 : var5 != var4) {
                  for (ServerPlayer var7 : var1) {
                     FLPVApps.send(var7, "badge", 2, var2 -> {
                        var2.writeUUID(var3.getUUID());
                        var2.writeByte(var4);
                     });
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.connection != null) {
         synchronized (FLPVPassBadge.class) {
            TOLD.remove(var1.getUUID());
            HashMap<UUID, Integer> var3 = new HashMap<>();

            for (ServerPlayer var5 : var1.server.getPlayerList().getPlayers()) {
               int var6 = FLPVVanish.isVanished(var5.getUUID()) ? 0 : of(var5.getUUID());
               if (var6 != 0) {
                  var3.put(var5.getUUID(), var6);
               }
            }

            FLPVApps.send(var1, "badge", 1, var1x -> {
               var1x.writeVarInt(var3.size());
               var3.forEach((var1xx, var2) -> {
                  var1x.writeUUID(var1xx);
                  var1x.writeByte(var2);
               });
            });
            tell(var1.server);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      synchronized (FLPVPassBadge.class) {
         TOLD.remove(var0.getEntity().getUUID());
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 100 == 0) {
         tell(var0.getServer());
         FLPVPassBadge.Store var1 = null;
         synchronized (FLPVPassBadge.class) {
            if (dirty) {
               var1 = store();
            }

            dirty = false;
            if (var1 != null) {
               FLPVJson.write(file(), var1, true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("badge").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
                     .then(
                        Commands.argument("ник и значок", StringArgumentType.greedyString())
                           .executes(var0x -> set((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "ник и значок")))
                     )
               )
         );
   }

   private static synchronized int list(CommandSourceStack var0) {
      int var1 = 0;
      int var2 = 0;

      for (FLPVPassBadge.Entry var4 : store().players.values()) {
         if (var4.tier() == 2) {
            var1++;
         } else if (var4.tier() == 1) {
            var2++;
         }
      }

      String var5 = "§6[Проходки] §fзолотых: §e" + var1 + "§f, обычных: §e" + var2 + "§f. Поставить: §e/fp badge <ник> gold|pass|off|auto";
      var0.sendSuccess(() -> Component.literal(var5), false);
      return var1 + var2;
   }

   private static int set(CommandSourceStack var0, String var1) {
      String[] var2 = var1.trim().split("\\s+");
      byte var10000;
      if (var2.length != 2) {
         var10000 = -2;
      } else {
         String var4 = var2[1].toLowerCase(Locale.ROOT);
         switch (var4) {
            case "gold":
               var10000 = 2;
               break;
            case "pass":
               var10000 = 1;
               break;
            case "off":
               var10000 = 0;
               break;
            case "auto":
               var10000 = -1;
               break;
            default:
               var10000 = -2;
         }
      }

      byte var3 = var10000;
      if (var3 == -2) {
         var0.sendFailure(Component.literal("§c/fp badge <ник> gold|pass|off|auto"));
         return 0;
      } else {
         synchronized (FLPVPassBadge.class) {
            ServerPlayer var12 = var0.getServer().getPlayerList().getPlayerByName(var2[0]);
            String var6 = var12 != null ? var12.getUUID().toString() : null;
            if (var6 == null) {
               for (Map.Entry var8 : store().players.entrySet()) {
                  if (var2[0].equalsIgnoreCase(((FLPVPassBadge.Entry)var8.getValue()).name)) {
                     var6 = (String)var8.getKey();
                  }
               }
            }

            if (var6 == null) {
               var0.sendFailure(Component.literal("§cИгрок " + var2[0] + " не найден: он должен быть в сети."));
               return 0;
            }

            FLPVPassBadge.Entry var13 = store().players.computeIfAbsent(var6, var0x -> new FLPVPassBadge.Entry());
            if (var12 != null) {
               var13.name = var12.getGameProfile().getName();
            }

            var13.hand = var3;
            dirty = true;
            tell(var0.getServer());
         }

         var0.sendSuccess(
            () -> Component.literal(
               "§6[Проходки] §f" + var2[0] + ": §e" + (var3 == 2 ? "золотая" : (var3 == 1 ? "обычная" : (var3 == 0 ? "без значка" : "как на сайте")))
            ),
            true
         );
         return 1;
      }
   }

   static final class Entry {
      String name = "";
      int site;
      int hand = -1;

      int tier() {
         return this.hand >= 0 ? this.hand : this.site;
      }
   }

   private static final class Store {
      int version = 1;
      Map<String, FLPVPassBadge.Entry> players = new HashMap<>();
   }
}
