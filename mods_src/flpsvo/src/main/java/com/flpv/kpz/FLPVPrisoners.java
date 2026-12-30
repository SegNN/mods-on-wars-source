package com.flpv.kpz;

import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.knock.FLPVKnockState;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPrisoners {
   public static final int S_PRISONERS = 5;
   public static final long REVIVE_ALLOW_MS = 60000L;
   private static final Map<UUID, FLPVPrisoners.Captive> PRISONERS = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVPrisoners.Allow> REVIVES = new ConcurrentHashMap<>();
   private static final Map<UUID, int[]> LIFT_SECONDS_DONE = new ConcurrentHashMap<>();
   public static final int LIFT_SECONDS = 10;
   private static final double LIFT_REACH_SQR = 9.0;

   private FLPVPrisoners() {
   }

   public static boolean isPrisoner(UUID var0) {
      return var0 != null && PRISONERS.containsKey(var0);
   }

   public static FLPVTeam captorsOf(UUID var0) {
      FLPVPrisoners.Captive var1 = var0 == null ? null : PRISONERS.get(var0);
      return var1 == null ? null : var1.captors();
   }

   public static boolean protectedNow(UUID var0) {
      return isPrisoner(var0) && FLPVKpz.isCuffed(var0);
   }

   public static String take(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == null || var1 == null || var0 == var1) {
         return "Цель не найдена.";
      } else if (!FLPVKpz.isCuffed(var1.getUUID())) {
         return "Сначала наденьте на него наручники.";
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         boolean var4 = var0.hasPermissions(2);
         if (var4 || var2.isPlayable() && var3.isPlayable() && var2 != var3) {
            FLPVTeam var5 = FLPVKpz.cuffSide(var1.getUUID());
            if (!var4 && var5 != null && var5 != var2) {
               return "Наручники на нём надела не ваша сторона.";
            } else if (isPrisoner(var1.getUUID())) {
               return var1.getGameProfile().getName() + " уже пленный.";
            } else {
               PRISONERS.put(var1.getUUID(), new FLPVPrisoners.Captive(var5 != null ? var5 : var2, var0.getGameProfile().getName(), System.currentTimeMillis()));
               var1.sendSystemMessage(
                  Component.literal(
                     "§6[Плен] §fВы взяты в плен ("
                        + var0.getGameProfile().getName()
                        + "). Пока на вас наручники, вас нельзя убить. Когда их снимут, у вас будет §e30 с§f, чтобы уйти из чужой зоны, иначе смерть."
                  )
               );
               var0.sendSystemMessage(Component.literal("§6[Плен] §f" + var1.getGameProfile().getName() + " — пленный: пока он в наручниках, его нельзя убить."));
               FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "взял в плен");
               sync(var0.server);
               return null;
            }
         } else {
            return "Пленным можно сделать только игрока другой стороны.";
         }
      }
   }

   public static String allowRevive(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == null || var1 == null || var0 == var1) {
         return "Цель не найдена.";
      } else if (!FLPVKnockState.isKnocked(var1.getUUID())) {
         return "Игрок не лежит в нокауте.";
      } else {
         FLPVTeam var2 = FLPVTeams.teamOf(var0);
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         if (var0.hasPermissions(2) || var2.isPlayable() && var3.isPlayable() && var2 != var3) {
            REVIVES.put(var1.getUUID(), new FLPVPrisoners.Allow(var0.getUUID(), System.currentTimeMillis() + 60000L));
            LIFT_SECONDS_DONE.put(var1.getUUID(), new int[]{0});
            var0.sendSystemMessage(
               Component.literal(
                  "§6[Плен] §fСтойте рядом с §e" + var1.getGameProfile().getName() + "§f 10 с (или зажмите §eПКМ§f на теле), чтобы поднять его. На это минута."
               )
            );
            FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "поднимает врага из нокаута");
            return null;
         } else {
            return "Своих поднимают как обычно: зажмите ПКМ на теле.";
         }
      }
   }

   public static boolean reviveAllowed(UUID var0, UUID var1) {
      FLPVPrisoners.Allow var2 = var0 == null ? null : REVIVES.get(var0);
      if (var2 == null) {
         return false;
      } else if (System.currentTimeMillis() > var2.until()) {
         REVIVES.remove(var0, var2);
         return false;
      } else {
         return var2.reviver().equals(var1);
      }
   }

   private static void tickLifts(MinecraftServer var0) {
      LIFT_SECONDS_DONE.keySet().retainAll(REVIVES.keySet());

      for (Entry var2 : LIFT_SECONDS_DONE.entrySet()) {
         UUID var3 = (UUID)var2.getKey();
         FLPVPrisoners.Allow var4 = REVIVES.get(var3);
         ServerPlayer var5 = var0.getPlayerList().getPlayer(var3);
         ServerPlayer var6 = var4 == null ? null : var0.getPlayerList().getPlayer(var4.reviver());
         if (var4 == null || var5 == null || !FLPVKnockState.isKnocked(var3)) {
            LIFT_SECONDS_DONE.remove(var3);
         } else if (var6 != null
            && var6.isAlive()
            && !var6.isSpectator()
            && !FLPVKnockState.isKnocked(var6.getUUID())
            && var6.level() == var5.level()
            && !(var6.distanceToSqr(var5) > 9.0)) {
            int var7 = ++((int[])var2.getValue())[0];
            String var8 = var5.getGameProfile().getName();
            if (var7 < 10) {
               var6.displayClientMessage(Component.literal("§6Поднимаете §e" + var8 + "§6: " + var7 + " / 10 с · не отходите"), true);
            } else {
               LIFT_SECONDS_DONE.remove(var3);
               REVIVES.remove(var3, var4);
               if (FLPVKnockState.revive(var5)) {
                  var6.sendSystemMessage(Component.literal("§6[Плен] §fВы подняли §e" + var8 + "§f."));
                  var5.sendSystemMessage(Component.literal("§6[Плен] §fВас поднял §e" + var6.getGameProfile().getName() + "§f."));
                  FLPVActionLog.log(var6.getGameProfile().getName(), var8, "поднял врага из нокаута");
               } else {
                  var6.displayClientMessage(Component.literal("§cНе удалось поднять " + var8 + "."), true);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onAttack(LivingAttackEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && protectedNow(var1.getUUID()) && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && (!PRISONERS.isEmpty() || !REVIVES.isEmpty())) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && var1.getTickCount() % 20 == 11) {
            tick(var1);
         }
      }
   }

   public static void tick(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();
      REVIVES.values().removeIf(var2 -> var1 > var2.until());
      tickLifts(var0);
      boolean var3 = false;

      for (UUID var5 : new ArrayList<>(PRISONERS.keySet())) {
         if (!FLPVKpz.isCuffed(var5)) {
            PRISONERS.remove(var5);
            var3 = true;
            ServerPlayer var6 = var0.getPlayerList().getPlayer(var5);
            if (var6 != null && !FLPVKpz.isJailed(var5)) {
               var6.sendSystemMessage(Component.literal("§6[Плен] §fНаручники сняты: вы больше не пленный. Из чужой зоны уйдите за §e30 с§f, иначе смерть."));
            }
         }
      }

      if (var3) {
         sync(var0);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         sendTo(var1, new ArrayList<>(PRISONERS.keySet()));
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && PRISONERS.remove(var1.getUUID()) != null) {
         sync(var1.server);
      }
   }

   public static void sync(MinecraftServer var0) {
      if (var0 != null) {
         ArrayList var1 = new ArrayList<>(PRISONERS.keySet());

         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            sendTo(var3, var1);
         }
      }
   }

   private static void sendTo(ServerPlayer var0, List<UUID> var1) {
      FLPVApps.send(var0, "kpz", 5, var1x -> {
         var1x.writeVarInt(var1.size());

         for (UUID var3 : var1) {
            var1x.writeUUID(var3);
         }
      });
   }

   public static void resetForTests() {
      PRISONERS.clear();
      REVIVES.clear();
   }

   record Allow(UUID reviver, long until) {
   }

   record Captive(FLPVTeam captors, String by, long since) {
   }
}
