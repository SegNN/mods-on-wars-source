package com.flpv.server;

import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVRoster;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVVanish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.util.FakePlayer;

public final class FLPVTabList {
   private static final int REFRESH_TICKS = 100;
   private static final String ADMIN_BLUE_TEAM = "00_flpva_b";
   private static final String ADMIN_RED_TEAM = "00_flpva_r";
   private static final String ADMIN_ADM_TEAM = "00_flpva_a";
   private static final String ADMIN_NONE_TEAM = "00_flpva_n";
   private static final String ADMIN_PMC_TEAM = "00_flpva_p";
   private static final String BLUE_TEAM = "01_flpv_b";
   private static final String RED_TEAM = "02_flpv_r";
   private static final String NONE_TEAM = "03_flpv_n";
   private static final String PMC_TEAM = "02b_flpv_p";
   private static int tickCounter;
   private static boolean updateRequested;

   private FLPVTabList() {
   }

   public static void requestUpdate() {
      updateRequested = true;
   }

   public static void applyTeam(ServerPlayer var0, FLPVTeam var1) {
      Scoreboard var2 = var0.getScoreboard();
      ensureTeams(var2);
      String var3 = var0.getScoreboardName();
      String var4;
      if (var1 == FLPVTeam.BLUE) {
         var4 = var0.hasPermissions(2) ? "00_flpva_b" : "01_flpv_b";
      } else if (var1 == FLPVTeam.RED) {
         var4 = var0.hasPermissions(2) ? "00_flpva_r" : "02_flpv_r";
      } else if (var1 == FLPVTeam.ADM) {
         var4 = "00_flpva_a";
      } else {
         var4 = var0.hasPermissions(2) ? "00_flpva_n" : "03_flpv_n";
      }

      if (var1 != FLPVTeam.ADM && FLPVPmcFaction.isMember(var0.getUUID())) {
         var4 = var0.hasPermissions(2) ? "00_flpva_p" : "02b_flpv_p";
      }

      PlayerTeam var5 = var2.getPlayerTeam(var4);
      if (var2.getPlayersTeam(var3) != var5) {
         var2.addPlayerToTeam(var3, var5);
         requestUpdate();
      }
   }

   public static void removePlayer(ServerPlayer var0) {
      Scoreboard var1 = var0.getScoreboard();
      PlayerTeam var2 = var1.getPlayersTeam(var0.getScoreboardName());
      if (var2 != null && var2.getName().startsWith("0") && var2.getName().contains("_flpv")) {
         var1.removePlayerFromTeam(var0.getScoreboardName(), var2);
      }

      requestUpdate();
   }

   public static void tick(MinecraftServer var0) {
      if (var0 != null) {
         if (updateRequested || ++tickCounter >= 100) {
            tickCounter = 0;
            updateRequested = false;
            sendToAll(var0);
         }
      }
   }

   public static void sendToAll(MinecraftServer var0) {
      ensureTeams(var0.getScoreboard());
      Component var1 = createHeader();
      Component var2 = createFooter(var0);
      ClientboundTabListPacket var3 = new ClientboundTabListPacket(var1, var2);

      for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
         if (!(var5 instanceof FakePlayer) && var5.connection != null) {
            applyTeam(var5, FLPVTeams.teamOf(var5));
            var5.connection.send(var3);
         }
      }
   }

   public static void sendTo(ServerPlayer var0) {
      if (!(var0 instanceof FakePlayer) && var0.connection != null) {
         applyTeam(var0, FLPVTeams.teamOf(var0));
         var0.connection.send(new ClientboundTabListPacket(createHeader(), createFooter(var0.server)));
      }
   }

   public static void resetTeams(MinecraftServer var0) {
      if (var0 != null) {
         for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
            applyTeam(var2, FLPVTeam.NONE);
         }

         requestUpdate();
      }
   }

   private static void ensureTeams(Scoreboard var0) {
      ensureTeam(var0, "00_flpva_b", adminPrefix().append(teamPrefix("Синие", ChatFormatting.AQUA)), ChatFormatting.WHITE);
      ensureTeam(var0, "00_flpva_r", adminPrefix().append(teamPrefix("Красные", ChatFormatting.RED)), ChatFormatting.WHITE);
      ensureTeam(var0, "00_flpva_a", adminPrefix().append(teamPrefix("АДМ", ChatFormatting.LIGHT_PURPLE)), ChatFormatting.WHITE);
      ensureTeam(var0, "00_flpva_n", adminPrefix(), ChatFormatting.WHITE);
      ensureTeam(var0, "00_flpva_p", adminPrefix().append(teamPrefix("ЧВК", ChatFormatting.GOLD)), ChatFormatting.GRAY);
      ensureTeam(var0, "01_flpv_b", teamPrefix("Синие", ChatFormatting.AQUA), ChatFormatting.WHITE);
      ensureTeam(var0, "02_flpv_r", teamPrefix("Красные", ChatFormatting.RED), ChatFormatting.WHITE);
      ensureTeam(var0, "03_flpv_n", Component.empty(), ChatFormatting.GRAY);
      ensureTeam(var0, "02b_flpv_p", teamPrefix("ЧВК", ChatFormatting.GOLD), ChatFormatting.GRAY);
   }

   private static void ensureTeam(Scoreboard var0, String var1, Component var2, ChatFormatting var3) {
      PlayerTeam var4 = var0.getPlayerTeam(var1);
      if (var4 == null) {
         var4 = var0.addPlayerTeam(var1);
      }

      if (!var2.equals(var4.getPlayerPrefix())) {
         var4.setPlayerPrefix(var2);
      }

      if (var4.getColor() != var3) {
         var4.setColor(var3);
      }
   }

   private static MutableComponent teamPrefix(String var0, ChatFormatting var1) {
      return Component.literal("[")
         .withStyle(ChatFormatting.DARK_GRAY)
         .append(Component.literal(var0).withStyle(new ChatFormatting[]{var1, ChatFormatting.BOLD}))
         .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
   }

   private static MutableComponent adminPrefix() {
      return Component.literal("[")
         .withStyle(ChatFormatting.DARK_GRAY)
         .append(Component.literal("Admin").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}))
         .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
   }

   private static Component createHeader() {
      return Component.literal("\n")
         .append(line())
         .append(Component.literal("\n"))
         .append(Component.literal("Frontline").withStyle(new ChatFormatting[]{ChatFormatting.WHITE, ChatFormatting.BOLD}))
         .append(Component.literal("MC").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD}))
         .append(Component.literal("\n"))
         .append(line());
   }

   private static Component createFooter(MinecraftServer var0) {
      int var1 = FLPVVanish.visibleCount(var0);
      int var2 = var0.getPlayerList().getMaxPlayers();
      return Component.literal("\n")
         .append(line())
         .append(Component.literal("\nОнлайн: ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(String.valueOf(var1)).withStyle(ChatFormatting.WHITE))
         .append(Component.literal("/").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(String.valueOf(var2)).withStyle(ChatFormatting.WHITE))
         .append(sideLine(var0))
         .append(Component.literal("\nСпасибо за игру!").withStyle(ChatFormatting.DARK_RED))
         .append(Component.literal("\n"))
         .append(line());
   }

   private static Component sideLine(MinecraftServer var0) {
      int var1 = 0;
      int var2 = 0;

      for (ServerPlayer var4 : var0.getPlayerList().getPlayers()) {
         if (!FLPVVanish.isVanished(var4.getUUID())) {
            FLPVTeam var5 = FLPVTeams.scoreSide(var4);
            if (var5 == FLPVTeam.RED) {
               var1++;
            } else if (var5 == FLPVTeam.BLUE) {
               var2++;
            }
         }
      }

      FLPVTeam var6 = FLPVTeam.RED;
      FLPVTeam var7 = FLPVTeam.BLUE;
      return Component.literal("\n")
         .append(Component.literal(var7.label() + " ").withStyle(ChatFormatting.BLUE))
         .append(Component.literal(var2 + "").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" / " + FLPVRoster.count(var7)).withStyle(ChatFormatting.GRAY))
         .append(Component.literal("   ·   ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(var6.label() + " ").withStyle(ChatFormatting.RED))
         .append(Component.literal(var1 + "").withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" / " + FLPVRoster.count(var6)).withStyle(ChatFormatting.GRAY));
   }

   private static MutableComponent line() {
      return Component.literal("━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_GRAY);
   }
}
