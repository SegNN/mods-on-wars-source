package com.flpv.alerts;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVReports;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVSuspicion;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.HoverEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVAlerts {
   private static final FLPVAlerts.Out CHAT = (var0, var1, var2) -> {
      var0.sendSystemMessage(var1);
      if (var2) {
         var0.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 0.6F, 1.0F);
      }
   };
   private static final AlertSync.Transport SITE = new AlertSync.Transport() {
      @Override
      public FLPVBackendClient.Reply pending(long var1, int var3) {
         return FLPVBackendClient.alertsPending(var1, var3);
      }

      @Override
      public FLPVBackendClient.Reply ack(String var1) {
         return FLPVBackendClient.alertsAck(var1);
      }
   };
   private static final AlertSync SYNC = new AlertSync(SITE);
   private static FLPVAlerts.Out out = CHAT;
   private static LongSupplier clock = System::currentTimeMillis;
   private static Predicate<ServerPlayer> operatorTest = FLPVReports::isAdmin;
   private static Path configFile;
   private static long configStamp = Long.MIN_VALUE;
   private static final Map<UUID, long[]> WINDOW = new HashMap<>();
   private static int tick;

   private FLPVAlerts() {
   }

   public static AlertSync sync() {
      return SYNC;
   }

   public static void testHooks(FLPVAlerts.Out var0, Path var1, LongSupplier var2) {
      operatorTest = FLPVReports::isAdmin;
      out = var0 == null ? CHAT : var0;
      configFile = var1;
      configStamp = Long.MIN_VALUE;
      clock = var2 == null ? System::currentTimeMillis : var2;
   }

   public static void testOperators(Predicate<ServerPlayer> var0) {
      operatorTest = var0 == null ? FLPVReports::isAdmin : var0;
   }

   private static Path file() {
      return configFile != null ? configFile : FLPVJson.dir().resolve("alerts.json");
   }

   public static void reloadConfig() {
      Path var0 = file();

      try {
         long var1 = Files.exists(var0) ? Files.getLastModifiedTime(var0).toMillis() * 31L + Files.size(var0) : -1L;
         if (var1 == configStamp && configStamp != Long.MIN_VALUE) {
            return;
         }

         configStamp = var1;
         AlertConfig var3 = FLPVJson.read(var0, AlertConfig.class);
         boolean var4 = false;
         if (var3 == null) {
            var3 = new AlertConfig();
            var4 = var1 < 0L;
         } else if (var3.version < 1) {
            var4 = true;
         }

         var3.normalized();
         if (var4) {
            FLPVJson.write(var0, var3, true);
            FLPVJson.flushForTests();
         }

         boolean var5 = SYNC.enabled();
         SYNC.setConfig(var3);
         if (var5 != var3.enabled) {
            FLPV.LOGGER.info("[Alerts] the alerts of the anti-cheat are now {}", var3.enabled ? "ON" : "OFF");
         }

         applyEnabled();
      } catch (Exception var6) {
         FLPV.LOGGER.warn("[Alerts] cannot read alerts.json: {}", var6.toString());
      }
   }

   private static void applyEnabled() {
      if (SYNC.enabled()) {
         if (!SYNC.running()) {
            SYNC.reset();
            SYNC.start();
         }
      } else if (SYNC.running()) {
         SYNC.stop();
         SYNC.reset();
      }
   }

   static List<ServerPlayer> operators(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (operatorTest.test(var3)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static void deliver(MinecraftServer var0) {
      if (SYNC.enabled()) {
         List var1 = SYNC.fresh();
         if (!var1.isEmpty()) {
            List var2 = operators(var0);
            if (!var2.isEmpty()) {
               long var3 = clock.getAsLong();
               int var5 = SYNC.config().maxShowPerSecond;
               HashMap var6 = new HashMap();

               for (ServerPlayer var8 : var0.getPlayerList().getPlayers()) {
                  var6.put(var8.getGameProfile().getName().toLowerCase(Locale.ROOT), var8.getGameProfile().getName());
               }

               for (ServerPlayer var15 : (List<ServerPlayer>)var2) {
                  long[] var9 = WINDOW.computeIfAbsent(var15.getUUID(), var0x -> new long[2]);
                  if (var3 - var9[0] >= 1000L || var3 < var9[0]) {
                     var9[0] = var3;
                     var9[1] = 0L;
                  }

                  int var10 = (int)Math.max(0L, Math.min((long)var1.size(), var5 - var9[1]));

                  for (int var11 = 0; var11 < var10; var11++) {
                     out.send(var15, message((AlertSync.Alert)var1.get(var11), var6), var11 == 0);
                  }

                  var9[1] += var10;
                  if (var10 < var1.size()) {
                     out.send(var15, summary(var1.size() - var10), var10 == 0);
                  }
               }

               String var14 = ((ServerPlayer)var2.get(0)).getGameProfile().getName();
               SYNC.consumed(var1, var14);

               for (AlertSync.Alert var17 : (List<AlertSync.Alert>)var1) {
                  String var18 = var17.nick() == null ? "?" : var17.nick();
                  FLPV.LOGGER.warn("[Alerts] ANTI-CHEAT {} · {} · {} (shown to {} operator(s))", new Object[]{var18, var17.type(), var17.note(), var2.size()});

                  try {
                     FLPVSuspicion.report(var18, "античит", var17.type(), var17.note());
                  } catch (RuntimeException var12) {
                     FLPV.LOGGER.warn("[Alerts] the suspicion journal did not take an alert: {}", var12.toString());
                  }
               }

               if (WINDOW.size() > 200) {
                  WINDOW.keySet().removeIf(var1x -> var0.getPlayerList().getPlayer(var1x) == null);
               }
            }
         }
      }
   }

   static Component message(AlertSync.Alert var0, Map<String, String> var1) {
      String var2 = var0.nick() == null ? "?" : var0.nick();
      String var3 = AlertFormat.describe(var0.type());
      String var4 = AlertFormat.time(var0.atMs());
      MutableComponent var5 = Component.literal("§c[АНТИЧИТ] §e" + var2 + " §f" + var0.type())
         .withStyle(
            var3x -> var3x.withHoverEvent(
               new HoverEvent(Action.SHOW_TEXT, Component.literal("§c" + var0.type() + (var3 == null ? "" : "\n§7" + var3) + "\n§8" + var4))
            )
         );
      var5.append(Component.literal(" §8· §7" + var4));
      if (!var0.note().isEmpty()) {
         var5.append(Component.literal("\n§7↳ §f" + var0.note()));
      }

      String var6 = var0.nick() == null ? null : (String)var1.get(var0.nick().toLowerCase(Locale.ROOT));
      if (var6 != null && !AlertFormat.validNick(var6)) {
         var6 = null;
      }

      MutableComponent var7 = Component.literal("");
      if (var6 != null) {
         var7.append(button("§a[К ИГРОКУ]", net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/tp " + var6, "Телепорт к " + var6));
         var7.append(Component.literal(" "));
         var7.append(
            button(
               "§b[НАБЛЮДАТЬ]", net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/fp watch " + var6, "Наблюдать за " + var6 + " (режим наблюдателя)"
            )
         );
         var7.append(Component.literal(" "));
      } else if (var0.nick() != null) {
         var7.append(Component.literal("§8(не в сети) "));
      }

      if (var0.nick() != null) {
         var7.append(button("§6[БАН]", net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/ban " + var0.nick() + " ", "Подставить команду бана"));
         var7.append(Component.literal(" "));
      }

      var7.append(button("§7[ПАНЕЛЬ]", net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/adminpanel", "Открыть панель администратора"));
      var5.append(Component.literal("\n"));
      var5.append(var7);
      return var5;
   }

   static Component summary(int var0) {
      return Component.literal("§c[АНТИЧИТ] §fещё " + var0 + " " + plural(var0) + " §7— журнал подозрений в панели ")
         .append(button("§7[ПАНЕЛЬ]", net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/adminpanel", "Открыть панель администратора"));
   }

   private static String plural(int var0) {
      int var1 = var0 % 100;
      int var2 = var0 % 10;
      if (var1 >= 11 && var1 <= 14) {
         return "тревог";
      } else {
         return var2 == 1 ? "тревога" : (var2 >= 2 && var2 <= 4 ? "тревоги" : "тревог");
      }
   }

   private static MutableComponent button(String var0, net.minecraft.network.chat.ClickEvent.Action var1, String var2, String var3) {
      return Component.literal(var0)
         .withStyle(var3x -> var3x.withClickEvent(new ClickEvent(var1, var2)).withHoverEvent(new HoverEvent(Action.SHOW_TEXT, Component.literal(var3))));
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = Commands.literal("fp");
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("watch").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("player", EntityArgument.player())
                  .executes(var0x -> watch(((CommandSourceStack)var0x.getSource()).getPlayerOrException(), EntityArgument.getPlayer(var0x, "player")))
            )
      );
      var0.getDispatcher().register(var1);
   }

   static int watch(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == var1) {
         var0.sendSystemMessage(Component.literal("§cНельзя наблюдать за самим собой."));
         return 0;
      } else {
         var0.setGameMode(GameType.SPECTATOR);
         var0.teleportTo(var1.serverLevel(), var1.getX(), var1.getY(), var1.getZ(), var1.getYRot(), var1.getXRot());
         var0.setCamera(var1);
         String var2 = var1.getGameProfile().getName();
         FLPVActionLog.log(var0.getGameProfile().getName(), var2, "наблюдение", "по тревоге античита");
         var0.sendSystemMessage(Component.literal("§eСлежка за " + var2 + ". Смените режим игры, чтобы выйти."));
         return 1;
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      reloadConfig();
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      SYNC.stop();
      SYNC.reset();
      WINDOW.clear();
   }

   @SubscribeEvent
   public static void onLoggedOut(PlayerLoggedOutEvent var0) {
      WINDOW.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         int var1 = ++tick;
         if (var1 % 100 == 0) {
            reloadConfig();
         }

         if (var1 % 10 == 0 && SYNC.enabled()) {
            deliver(var0.getServer());
         }
      }
   }

   public static void testReset() {
      SYNC.stop();
      SYNC.reset();
      SYNC.setConfig(new AlertConfig());
      SYNC.setTransport(SITE);
      WINDOW.clear();
      out = CHAT;
      clock = System::currentTimeMillis;
      operatorTest = FLPVReports::isAdmin;
      configFile = null;
      configStamp = Long.MIN_VALUE;
   }

   public interface Out {
      void send(ServerPlayer var1, Component var2, boolean var3);
   }
}
