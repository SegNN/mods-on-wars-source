package com.flpv.server.moderation;

import com.flpv.apps.FLPVJson;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVAfk {
   public static LongSupplier clock = System::currentTimeMillis;
   public static BiConsumer<ServerPlayer, Component> kicker = (var0, var1) -> {
      if (var0.connection != null) {
         var0.connection.disconnect(var1);
      }
   };
   private static FLPVAfk.Config config;
   private static final Map<UUID, FLPVAfk.State> STATES = new ConcurrentHashMap<>();
   private static int tickCounter;

   private FLPVAfk() {
   }

   public static synchronized FLPVAfk.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("afk.json");
         config = FLPVJson.read(var0, FLPVAfk.Config.class);
         if (config == null) {
            config = new FLPVAfk.Config();
         }

         if (config.afkMinutes < 1) {
            config.afkMinutes = 5;
         }

         if (config.kickMinutes <= config.afkMinutes) {
            config.kickMinutes = Math.max(30, config.afkMinutes + 1);
         }

         FLPVJson.write(var0, config, true);
      }

      return config;
   }

   public static boolean isAfk(UUID var0) {
      FLPVAfk.State var1 = STATES.get(var0);
      return var1 != null && var1.afk;
   }

   public static long idleMinutes(UUID var0) {
      FLPVAfk.State var1 = STATES.get(var0);
      return var1 == null ? 0L : Math.max(0L, clock.getAsLong() - var1.lastActive) / 60000L;
   }

   public static void touch(ServerPlayer var0) {
      if (var0 != null) {
         FLPVAfk.State var1 = STATES.get(var0.getUUID());
         if (var1 != null) {
            var1.lastActive = clock.getAsLong();
            if (var1.afk || var1.warned) {
               back(var0, var1);
            }
         }
      }
   }

   private static void back(ServerPlayer var0, FLPVAfk.State var1) {
      boolean var2 = var1.afk;
      var1.afk = false;
      var1.warned = false;
      if (var2) {
         var0.sendSystemMessage(Component.literal("§a[AFK] §fС возвращением! Отметка «AFK» снята."));
         var0.refreshTabListName();
      }
   }

   public static void check(ServerPlayer var0) {
      FLPVAfk.Config var1 = config();
      long var2 = clock.getAsLong();
      FLPVAfk.State var4 = STATES.get(var0.getUUID());
      if (var4 == null) {
         var4 = new FLPVAfk.State();
         var4.lastActive = var2;
         remember(var0, var4);
         STATES.put(var0.getUUID(), var4);
      } else {
         double var5 = var0.getX() - var4.x;
         double var7 = var0.getY() - var4.y;
         double var9 = var0.getZ() - var4.z;
         boolean var11 = var0.getVehicle() == null && var5 * var5 + var9 * var9 > 0.36 && !var0.isInWater();
         boolean var12 = Math.abs(Mth.wrapDegrees(var0.getYRot() - var4.yRot)) > 8.0F || Math.abs(var0.getXRot() - var4.xRot) > 6.0F;
         boolean var13 = var11 || var12 || Math.abs(var7) > 1.2 && var0.getVehicle() == null && !var0.isInWater() || var0.getLastActionTime() != var4.vanillaAction;
         remember(var0, var4);
         if (!var13) {
            if (var1.enabled) {
               long var14 = var2 - var4.lastActive;
               if (!var4.afk && var14 >= var1.afkMinutes * 60000L) {
                  var4.afk = true;
                  boolean var16 = kickable(var0);
                  var0.sendSystemMessage(
                     Component.literal(
                        "§e[AFK] §fВы не двигаетесь §e"
                           + var1.afkMinutes
                           + " мин.§f — вы отмечены как §eAFK§f."
                           + (var16 ? " Через §c" + (var1.kickMinutes - var1.afkMinutes) + " мин.§f без движения вас отключит от сервера." : "")
                     )
                  );
                  var0.refreshTabListName();
               }

               if (kickable(var0)) {
                  if (!var4.warned && var14 >= (var1.kickMinutes - 1) * 60000L) {
                     var4.warned = true;
                     FLPVModeration.title(var0, "§e§lВЫ AFK", "§fЧерез 1 мин. вас отключит от сервера — пошевелитесь!", 10, 80, 20);
                     var0.sendSystemMessage(Component.literal("§e[AFK] §fЧерез §c1 мин.§f вас отключит от сервера за бездействие. Пошевелитесь, чтобы остаться."));
                     FLPVModeration.sound(var0, (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
                  }

                  if (var14 >= var1.kickMinutes * 60000L) {
                     STATES.remove(var0.getUUID());
                     FLPVActionLog.log("Сервер", var0.getGameProfile().getName(), "Кик за AFK", var1.kickMinutes + " мин.");
                     kicker.accept(
                        var0,
                        Component.literal("§e§lВЫ ОТКЛЮЧЕНЫ ЗА AFK\n\n§fВы не двигались §e" + var1.kickMinutes + " минут§f.\n§7Можно сразу зайти снова.")
                     );
                  }
               }
            }
         } else {
            var4.lastActive = var2;
            if (var4.afk || var4.warned) {
               back(var0, var4);
            }
         }
      }
   }

   public static boolean kickable(ServerPlayer var0) {
      if (var0.hasPermissions(2)) {
         return false;
      } else {
         try {
            if (FLPVKpz.isJailed(var0.getUUID())) {
               return false;
            }
         } catch (RuntimeException var2) {
         }

         return true;
      }
   }

   private static void remember(ServerPlayer var0, FLPVAfk.State var1) {
      var1.x = var0.getX();
      var1.y = var0.getY();
      var1.z = var0.getZ();
      var1.yRot = var0.getYRot();
      var1.xRot = var0.getXRot();
      var1.vanillaAction = var0.getLastActionTime();
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter >= 20) {
         tickCounter = 0;
         MinecraftServer var1 = var0.getServer();
         if (var1 != null) {
            for (ServerPlayer var4 : new ArrayList<>(var1.getPlayerList().getPlayers())) {
               if (!(var4 instanceof FakePlayer) && var4.connection != null) {
                  check(var4);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      STATES.remove(var0.getEntity().getUUID());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onChat(ServerChatEvent var0) {
      touch(var0.getPlayer());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onCommand(CommandEvent var0) {
      touch(((CommandSourceStack)var0.getParseResults().getContext().getSource()).getPlayer());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onUseBlock(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         touch(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onUseItem(RightClickItem var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         touch(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onHitBlock(LeftClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         touch(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onInteractEntity(EntityInteract var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         touch(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onAttack(AttackEntityEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         touch(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onTabName(TabListNameFormat var0) {
      if (isAfk(var0.getEntity().getUUID())) {
         Object var1 = var0.getDisplayName() != null ? var0.getDisplayName() : Component.literal(var0.getEntity().getGameProfile().getName());
         MutableComponent var2 = Component.literal("§7[§eAFK§7] §r").append((Component)var1);
         var0.setDisplayName(var2);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  Commands.literal("afk")
                     .executes(
                        var0x -> {
                           FLPVAfk.Config var1 = config();
                           StringBuilder var2 = new StringBuilder(
                              "§e[AFK] §f"
                                 + (var1.enabled ? "включено" : "§cвыключено§f")
                                 + ": отметка через "
                                 + var1.afkMinutes
                                 + " мин., кик через "
                                 + var1.kickMinutes
                                 + " мин. (config/flpv/afk.json). Сейчас AFK:"
                           );
                           int var3 = 0;

                           for (ServerPlayer var5 : ((CommandSourceStack)var0x.getSource()).getServer().getPlayerList().getPlayers()) {
                              if (isAfk(var5.getUUID())) {
                                 var3++;
                                 var2.append("\n§7- §f")
                                    .append(var5.getGameProfile().getName())
                                    .append(" §7")
                                    .append(idleMinutes(var5.getUUID()))
                                    .append(" мин.")
                                    .append(kickable(var5) ? "" : " (не кикается)");
                              }
                           }

                           if (var3 == 0) {
                              var2.append(" §7никого");
                           }

                           ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2.toString()), false);
                           return var3;
                        }
                     )
               )
         );
   }

   public static void resetForTests() {
      STATES.clear();
      config = null;
   }

   public static final class Config {
      public boolean enabled = true;
      public int afkMinutes = 5;
      public int kickMinutes = 30;
   }

   private static final class State {
      long lastActive;
      double x;
      double y;
      double z;
      float yRot;
      float xRot;
      long vanillaAction;
      boolean afk;
      boolean warned;
   }
}
