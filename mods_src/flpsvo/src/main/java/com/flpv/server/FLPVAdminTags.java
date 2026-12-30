package com.flpv.server;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVAdminTags {
   public static final String APP = "atag";
   public static final int OP_TAGS = 1;
   public static final int OP_GLOW = 2;
   public static final int OP_NICKS = 3;
   public static final int OP_VANISH = 4;
   public static final int DONOR = 1;
   public static final int LEADER = 2;
   private static final int EVERY = 10;
   private static final Set<UUID> GLOW = ConcurrentHashMap.newKeySet();
   private static final Set<UUID> NICKS_OFF = ConcurrentHashMap.newKeySet();
   private static volatile boolean nicksLoaded;

   public static void vanish(ServerPlayer var0, boolean var1) {
      FLPVApps.send(var0, "atag", 4, var1x -> var1x.writeBoolean(var1));
   }

   private FLPVAdminTags() {
   }

   public static int flags(ServerPlayer var0) {
      byte var1 = 0;

      try {
         FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
         if (var2 != null && var2.unitFree) {
            var1 |= 1;
         }
      } catch (Throwable var3) {
      }

      FLPVTeam var4 = FLPVTeams.teamOf(var0);
      if (FLPVTeamLeaderManager.isTeamLeader(var0.getUUID()) || var4 != null && var4.isPlayable() && FLPVCommandRoles.isGeneral(var0.getUUID(), var4)) {
         var1 |= 2;
      }

      return var1;
   }

   public static String unitTag(ServerPlayer var0) {
      FLPVRanks.Subdivision var1 = FLPVUnits.getUnit(var0.getUUID());
      if (var1 != null && var1 != FLPVRanks.Subdivision.NONE) {
         return FLPVUnits.commanderUnit(var0.getUUID()) == var1 ? "КМД." + var1.getTag() : var1.getTag();
      } else {
         return "";
      }
   }

   private static int sideId(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      return var1 == FLPVTeam.RED ? 1 : (var1 == FLPVTeam.BLUE ? 2 : (var1 == FLPVTeam.ADM ? 3 : 0));
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && var1.getTickCount() % 10 == 0) {
            List<ServerPlayer> var2 = var1.getPlayerList().getPlayers();
            boolean var3 = false;

            for (ServerPlayer var5 : var2) {
               var3 |= var5.hasPermissions(2);
            }

            if (var3) {
               int var11 = var2.size();
               UUID[] var12 = new UUID[var11];
               int[] var6 = new int[var11];
               int[] var7 = new int[var11];
               String[] var8 = new String[var11];

               for (int var9 = 0; var9 < var11; var9++) {
                  ServerPlayer var10 = (ServerPlayer)var2.get(var9);
                  var12[var9] = var10.getUUID();
                  var6[var9] = flags(var10);
                  var7[var9] = sideId(var10);
                  var8[var9] = unitTag(var10);
               }

               for (ServerPlayer var14 : var2) {
                  if (var14.hasPermissions(2)) {
                     FLPVApps.send(var14, "atag", 1, var5x -> {
                        var5x.writeVarInt(var11);

                        for (int var6x = 0; var6x < var11; var6x++) {
                           var5x.writeUUID(var12[var6x]);
                           var5x.writeByte(var6[var6x]);
                           var5x.writeByte(var7[var6x]);
                        }

                        for (int var7x = 0; var7x < var11; var7x++) {
                           var5x.writeUtf(var8[var7x], 16);
                        }
                     });
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedIn(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && GLOW.contains(var1.getUUID())) {
         if (var1.hasPermissions(2)) {
            FLPVApps.send(var1, "atag", 2, var0x -> var0x.writeBoolean(true));
         } else {
            GLOW.remove(var1.getUUID());
         }
      }

      if (var0.getEntity() instanceof ServerPlayer var3 && var3.hasPermissions(2)) {
         boolean var5 = nicksOff(var3.getUUID());
         FLPVApps.send(var3, "atag", 3, var1x -> var1x.writeBoolean(var5));
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("nickoff").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> nicks((CommandSourceStack)var0x.getSource(), true))
         );
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("nickon").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> nicks((CommandSourceStack)var0x.getSource(), false))
         );
   }

   private static int nicks(CommandSourceStack var0, boolean var1) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         setNicksOff(var2.getUUID(), var1);
         FLPVApps.send(var2, "atag", 3, var1x -> var1x.writeBoolean(var1));
         var0.sendSuccess(
            () -> Component.literal(var1 ? "§7[Ники] Ники игроков скрыты (только у вас). Вернуть: §f/nickon" : "§a[Ники] Ники игроков снова видны."), false
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Только для игрока."));
         return 0;
      }
   }

   private static Path nickFile() {
      return FLPVJson.dir().resolve("nick_off.json");
   }

   private static void loadNicks() {
      if (!nicksLoaded) {
         nicksLoaded = true;
         FLPVAdminTags.NickOff var0 = FLPVJson.read(nickFile(), FLPVAdminTags.NickOff.class);
         if (var0 != null && var0.off != null) {
            for (String var2 : var0.off) {
               try {
                  NICKS_OFF.add(UUID.fromString(var2));
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   public static boolean nicksOff(UUID var0) {
      loadNicks();
      return NICKS_OFF.contains(var0);
   }

   public static void setNicksOff(UUID var0, boolean var1) {
      loadNicks();
      if (var1 ? NICKS_OFF.add(var0) : NICKS_OFF.remove(var0)) {
         FLPVAdminTags.NickOff var2 = new FLPVAdminTags.NickOff();

         for (UUID var4 : NICKS_OFF) {
            var2.off.add(var4.toString());
         }

         FLPVJson.write(nickFile(), var2, true);
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("glow").executes(var0x -> glow((CommandSourceStack)var0x.getSource(), null)))
               .then(Commands.literal("on").executes(var0x -> glow((CommandSourceStack)var0x.getSource(), true))))
            .then(Commands.literal("off").executes(var0x -> glow((CommandSourceStack)var0x.getSource(), false)))
      );
   }

   private static int glow(CommandSourceStack var0, Boolean var1) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         boolean var4 = var1 != null ? var1 : !GLOW.contains(var2.getUUID());
         if (var4) {
            GLOW.add(var2.getUUID());
         } else {
            GLOW.remove(var2.getUUID());
         }

         FLPVApps.send(var2, "atag", 2, var1x -> var1x.writeBoolean(var4));
         var0.sendSuccess(
            () -> Component.literal(
               var4
                  ? "§a[Подсветка] Игроки подсвечены цветом стороны: §cкрасные§a, §9синие§a (видно только вам)."
                  : "§7[Подсветка] Подсветка игроков выключена."
            ),
            false
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Только для игрока."));
         return 0;
      }
   }

   public static boolean glowOn(UUID var0) {
      return GLOW.contains(var0);
   }

   private static final class NickOff {
      List<String> off = new ArrayList<>();
   }
}
