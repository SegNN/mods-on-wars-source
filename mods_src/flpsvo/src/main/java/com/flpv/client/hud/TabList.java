package com.flpv.client.hud;

import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.kpk.KpkCapture;
import com.flpv.client.org.OrgFlags;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.FLPVSmoothHud;
import com.flpv.client.ui.MineText;
import com.flpv.data.FLPVRanks;
import com.flpv.server.FLPVLevels;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.scores.PlayerTeam;

public final class TabList {
   private static final ResourceLocation NATO = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_nato.png");
   private static final ResourceLocation RF = new ResourceLocation("flpv", "textures/gui/team/scene/emblem_rf.png");
   private static final int BACK = -334426355;
   private static final int HEAD = -266462957;
   private static final int LINE = 587202559;
   private static final int MUTED = -6647420;
   private static final int OWN = 1088211368;
   private static final int GENERAL = -865972;
   private static final int COMMANDER = -8402070;
   private static final int GOLD = -998837;
   private static final int BAD = -2070182;
   private static final int PMC = -3562934;
   private static final int ADMIN = -2070182;
   private static final int ADM_RED = -1006694;
   private static final int ADM_BLUE = -6503182;
   private static final int ROW = 11;
   private static List<TabList.Man> men = List.of();
   private static long builtAt;
   private static final int PLATES = 44;
   private static TabList.Plan plan;
   private static List<TabList.Man> planned;
   private static int plannedFor;
   private static int unit = 1;
   private static final float HEADS = 12.0F;
   private static final float NAME = 9.0F;
   private static final Map<UUID, float[]> PING = new HashMap<>();

   private TabList() {
   }

   private static List<TabList.Man> build(Minecraft var0, Collection<PlayerInfo> var1) {
      long var2 = System.currentTimeMillis();
      if (var2 - builtAt < 1000L && men.size() == var1.size()) {
         return men;
      } else {
         builtAt = var2;
         UUID var4 = var0.player == null ? null : var0.player.getUUID();
         ArrayList var5 = new ArrayList(var1.size());

         for (PlayerInfo var7 : var1) {
            UUID var8 = var7.getProfile().getId();
            String var9 = var7.getProfile().getName();
            PlayerTeam var10 = var0.level.getScoreboard().getPlayersTeam(var9);
            String var11 = var10 == null ? "" : var10.getName();
            boolean var12 = var11.startsWith("00_flpva_");
            boolean var13 = FLPVClientData.isGeneral(var8);
            boolean var14 = FLPVClientData.isDeputyGeneral(var8);
            OrgTags.Tag var15 = OrgTags.of(var8);
            boolean var16 = var15 != null && var15.pmc();
            int var17 = var16
               ? 3
               : (!var11.equals("02_flpv_r") && !var11.equals("00_flpva_r") ? (!var11.equals("01_flpv_b") && !var11.equals("00_flpva_b") ? 2 : 1) : 0);
            boolean var18 = FLPVClientData.isUnitCommander(var8) || FLPVClientData.isTeamLeader(var8) || FLPVClientData.isTeamLeaderByName(var9);
            FLPVRanks.Subdivision var19 = FLPVClientData.getPlayerUnit(var8);
            String var20 = var14 ? "Зам." : (var13 ? "Ген." : (var19 != null && var19 != FLPVRanks.Subdivision.NONE ? var19.getTag() : ""));
            int var21 = !var13 && !var14 ? (var18 ? -8402070 : -1) : -865972;
            int var22 = var16 ? -1 : FLPVClientData.knownPlayerRankLevel(var8);
            int var23 = (var13 ? 4000 : (var14 ? 3000 : (var18 ? 2000 : 0))) + Math.max(0, var22);
            var5.add(
               new TabList.Man(var7, var9, var17, var22, var20, var21, var15, var23, var8.equals(var4), var12, CoupleClient.taken(var8), PassMark.of(var8))
            );
         }

         var5.sort(Comparator.comparingInt(TabList.Man::weight).reversed().thenComparing(TabList.Man::nick, String.CASE_INSENSITIVE_ORDER));
         men = var5;
         return var5;
      }
   }

   private static TabList.Plan plan(
      int var0, int var1, int var2, List<TabList.Man> var3, List<TabList.Man> var4, List<TabList.Man> var5, List<TabList.Man> var6, List<TabList.Man> var7
   ) {
      int var8 = Math.max(var3.size(), var4.size());
      int var9 = 44 * var2;
      TabList.Plan var10 = null;

      for (int var11 = var2; var11 >= 1; var11--) {
         unit = var11;
         int var12 = var0 / var11 - 16;
         int var13 = (var1 - var9) / var11;
         float var14 = 60.0F;

         for (TabList.Man var16 : var3) {
            var14 = Math.max(var14, nick(var16));
         }

         for (TabList.Man var27 : var4) {
            var14 = Math.max(var14, nick(var27));
         }

         var14 += 46.0F;

         for (int var18 : new int[]{2, 3, 4, 1}) {
            int var19 = Math.min(var12, var18 <= 2 ? Math.max(600, (int)Math.ceil(var14 * 2.0F * var18)) : (int)Math.ceil(var14 * 2.0F * var18));
            if (var18 <= 1 || !(var19 / 2 / var18 < Math.floor(var14))) {
               int var20 = (var5.isEmpty() ? 0 : grid(var5, "Администрация", false, var19).height())
                  + (var6.isEmpty() ? 0 : grid(var6, "ЧВК", true, var19).height())
                  + (var7.isEmpty() ? 0 : grid(var7, "Без стороны", false, var19).height());
               int var21 = Math.max(6, (var8 + var18 - 1) / var18);
               int var22 = 44 + var20 + 16;
               int var23 = var22 + var21 * 11;
               if (var23 + 12 <= var13) {
                  return new TabList.Plan(var11, var19, var18, var21, Math.max(8, Math.min(26, (var13 - var23) / 2)), var23);
               }

               if (var11 <= 1) {
                  var21 = Math.max(4, Math.min(var21, (var1 - 12 - var22) / 11));
                  if (var10 == null || var21 * var18 > var10.rows * var10.cols) {
                     var10 = new TabList.Plan(var11, var19, var18, var21, 6, var22 + var21 * 11);
                  }
               }
            }
         }
      }

      return var10;
   }

   public static void render(Minecraft var0, GuiGraphics var1, Collection<PlayerInfo> var2) {
      List<TabList.Man> var3 = build(var0, var2);
      List var4 = of(var3, 0);
      List var5 = of(var3, 1);
      List var6 = of(var3, 2);
      List var7 = of(var3, 3);
      ArrayList var8 = new ArrayList();

      for (TabList.Man var10 : var3) {
         if (var10.admin) {
            var8.add(var10);
         }
      }

      int var28 = var0.getWindow().getWidth();
      int var29 = var0.getWindow().getHeight();
      int var11 = BattleHud.unit();
      int var12 = (var28 * 31 + var29) * 31 + var11;
      if (plan == null || planned != var3 || plannedFor != var12) {
         plan = plan(var28, var29, var11, var4, var5, var8, var7, var6);
         planned = var3;
         plannedFor = var12;
      }

      TabList.Plan var13 = plan;
      unit = var13.k;
      float var14 = (float)(var13.k / var0.getWindow().getGuiScale());
      var1.pose().pushPose();
      var1.pose().scale(var14, var14, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();

      try {
         int var15 = var28 / var13.k;
         int var16 = var29 / var13.k;
         int var17 = var13.w;
         int var18 = (var15 - var17) / 2;
         int var19 = var17 / 2;
         int var20 = var13.y;
         int var21 = var13.h;
         var1.fill(0, 0, var15 + 1, var16 + 1, 1342177280);
         var1.fill(var18, var20, var18 + var17, var20 + var21, -334426355);
         var1.fill(var18 + 6, var20, var18 + var17 - 6, var20 + 1, -385875969);
         header(var1, var18, var20, var17, var3.size());
         var20 += 18;
         if (!var8.isEmpty()) {
            var20 = line(var1, var18, var20, var17, "Администрация", var8, -2070182, false);
         }

         KpkCapture.State var22 = KpkCapture.state();
         boolean var23 = var22.fighting() && var22.scoreBlue() + var22.scoreRed() > 0;
         int var24 = Math.round(var22.blueShare() * 100.0F);
         side(var1, var18, var20, var19, var13, var4, "Россия", RF, -1947074, count(var3, 0), var23 ? 100 - var24 + "%" : "");
         side(var1, var18 + var19, var20, var17 - var19, var13, var5, "НАТО", NATO, -11233568, count(var3, 1), var23 ? var24 + "%" : "");
         var20 += 24 + var13.rows * 11 + 2;
         if (!var7.isEmpty()) {
            var20 = line(var1, var18, var20, var17, "ЧВК", var7, -3562934, true);
         }

         if (!var6.isEmpty()) {
            var20 = line(var1, var18, var20, var17, "Без стороны", var6, -6647420, false);
         }

         footer(var0, var1, var18, var20, var17);
      } finally {
         var1.pose().popPose();
      }
   }

   private static List<TabList.Man> of(List<TabList.Man> var0, int var1) {
      ArrayList var2 = new ArrayList();

      for (TabList.Man var4 : var0) {
         if (var4.side == var1 && !var4.admin) {
            var2.add(var4);
         }
      }

      return var2;
   }

   private static int count(List<TabList.Man> var0, int var1) {
      int var2 = 0;

      for (TabList.Man var4 : var0) {
         if (var4.side == var1) {
            var2++;
         }
      }

      return var2;
   }

   private static void header(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      text(var0, "FrontPole, Зимний рубеж", var1 + 8, var2 + 5.5F, 10.0F, -1);
      String var5 = "в сети " + var4;
      text(var0, var5, var1 + var3 - 8 - wide(var5, 9.0F), var2 + 6, 9.0F, -3094857);
      String var6 = "";
      if (FLPVWipeBarHud.isActive()) {
         long var7 = FLPVWipeBarHud.serverNow();
         long var9 = FLPVWipeBarHud.startMs();
         long var11 = FLPVWipeBarHud.days();
         if (var7 >= var9) {
            var6 = "день " + Math.min(var11, (var7 - var9) / 86400000L + 1L) + " из " + var11;
         }
      }

      KpkCapture.State var13 = KpkCapture.state();
      String var8 = !var13.active()
         ? ""
         : (var13.fighting() ? "сектор " + var13.cell() + ", осталось " + FLPVCaptureHud.clock(var13.millisLeft()) : "бой в " + KpkCapture.untilClock(var13));
      String var14 = !var6.isEmpty() && !var8.isEmpty() ? var6 + "    " + var8 : var6 + var8;
      float var10 = var1 + 14 + wide("FrontPole, Зимний рубеж", 10.0F);
      float var15 = var1 + var3 - 14 - wide(var5, 9.0F);
      float var12 = wide(var14, 9.0F) > var15 - var10 ? 7.0F : 9.0F;
      text(var0, var14, Math.max(var10, Math.min(var15 - wide(var14, var12), var1 + (var3 - wide(var14, var12)) / 2.0F)), var2 + 6, var12, -3094857);
   }

   private static void side(
      GuiGraphics var0,
      int var1,
      int var2,
      int var3,
      TabList.Plan var4,
      List<TabList.Man> var5,
      String var6,
      ResourceLocation var7,
      int var8,
      int var9,
      String var10
   ) {
      var0.fill(var1, var2, var1 + var3, var2 + 24, -266462957);
      var0.fill(var1, var2, var1 + var3, var2 + 2, var8);
      picture(var0, var7, var1 + 6, var2 + 4, 18);
      text(var0, var6, var1 + 30, var2 + 9, 12.0F, -1);
      text(var0, String.valueOf(var9), var1 + 36 + wide(var6, 12.0F), var2 + 11, 9.0F, -6647420);
      text(var0, var10, var1 + var3 - 8 - wide(var10, 12.0F), var2 + 9, 12.0F, -1);
      int var11 = var4.rows;
      int var12 = var3 / var4.cols;
      int var13 = var11 * var4.cols;

      for (int var14 = 0; var14 < var13; var14++) {
         int var15 = var1 + var14 / var11 * var12;
         int var16 = var2 + 24 + var14 % var11 * 11 + 1;
         if (var14 % var11 > 0) {
            var0.fill(var15, var16 - 1, var15 + var12, var16, 285212671);
         }

         if (var14 == var13 - 1 && var5.size() > var13) {
            text(var0, "и ещё " + (var5.size() - var13 + 1), var15 + 17, var16 + 2, 9.0F, -6647420);
         } else if (var14 < var5.size()) {
            man(var0, (TabList.Man)var5.get(var14), var15, var16, var12);
         }
      }

      for (int var17 = 1; var17 < var4.cols; var17++) {
         var0.fill(var1 + var17 * var12, var2 + 24, var1 + var17 * var12 + 1, var2 + 24 + var11 * 11 + 1, 587202559);
      }

      if (var8 == -11233568) {
         var0.fill(var1, var2 + 2, var1 + 1, var2 + 24 + var11 * 11 + 1, 587202559);
      }
   }

   private static void man(GuiGraphics var0, TabList.Man var1, int var2, int var3, int var4) {
      if (var1.own) {
         var0.fill(var2 + 1, var3, var2 + var4, var3 + 11 - 1, 1088211368);
      }

      if (var1.rank >= 0) {
         picture(var0, FLPVPlayerCardHud.insignia(var1.rank), var2 + 5, var3 + 1, 8);
      }

      int var5 = ping(var1.info.getProfile().getId(), var1.info.getLatency());
      String var6 = var5 <= 0 ? "-" : String.valueOf(Math.min(999, var5));
      text(var0, var6, var2 + var4 - 5 - wide(var6, 9.0F), var3 + 2, 9.0F, var5 <= 0 ? -6647420 : (var5 < 80 ? -8402070 : (var5 < 200 ? -998837 : -2070182)));
      int var7 = var2 + var4 - 26;
      if (!var1.unit.isEmpty() && var2 + 17 + nick(var1) + 3.0F <= var7 - 20) {
         var7 -= 20;
         text(var0, var1.unit, var7, var3 + (tag() == 9.0F ? 2.0F : 2.6F), tag(), var1.color == -1 ? -6647420 : var1.color);
      }

      String var8 = MineText.fit(var1.nick, 9.0F, unit, var7 - 3 - (var2 + 17) - marks(var1));
      text(var0, var8, var2 + 17, var3 + 2, 9.0F, var1.color);
      int var9 = Math.round(var2 + 17 + wide(var8, 9.0F) + 2.0F);
      if (var1.pass > 0) {
         PassMark.draw(var0, var1.pass, var9, var3 + 1);
         var9 += 13;
      }

      if (var1.pair != null) {
         CoupleClient.mark(var0, var1.pair.kind(), var9, var3 + 1, 1.0F, 1.0F);
         var9 += 14;
         if (var9 + wide(var1.pair.nick(), 7.0F) <= var7 - 3) {
            text(var0, var1.pair.nick(), var9, var3 + 2.6F, 7.0F, -6647420);
         }
      }
   }

   private static TabList.Grid grid(List<TabList.Man> var0, String var1, boolean var2, int var3) {
      float var4 = 25.0F + wide(var1, 9.0F) + wide(String.valueOf(var0.size()), 9.0F);
      float var5 = var3 - 8 - var4;
      float var6 = 0.0F;
      float var7 = 0.0F;

      for (TabList.Man var9 : var0) {
         float var10 = nick(var9) + (var2 ? 15 : 0) + 10.0F;
         var6 += var10;
         var7 = Math.max(var7, var10);
      }

      if (var6 - 10.0F <= var5) {
         return new TabList.Grid(var4, 0.0F, var0.size(), 1);
      } else {
         int var11 = Math.max(1, (int)((var5 + 10.0F) / var7));
         return new TabList.Grid(var4, (var5 + 10.0F) / var11, var11, (var0.size() + var11 - 1) / var11);
      }
   }

   private static int line(GuiGraphics var0, int var1, int var2, int var3, String var4, List<TabList.Man> var5, int var6, boolean var7) {
      TabList.Grid var8 = grid(var5, var4, var7, var3);
      var0.fill(var1, var2, var1 + var3, var2 + 1, var6);
      text(var0, var4, var1 + 8, var2 + 4.5F, 9.0F, -1);
      text(var0, String.valueOf(var5.size()), var1 + 13 + wide(var4, 9.0F), var2 + 4.5F, 9.0F, -6647420);
      float var9 = var1 + var8.start;

      for (int var10 = 0; var10 < var5.size(); var10++) {
         TabList.Man var11 = (TabList.Man)var5.get(var10);
         int var12 = var2;
         if (var8.cell > 0.0F) {
            var9 = var1 + var8.start + var10 % var8.per * var8.cell;
            var12 = var2 + var10 / var8.per * 11;
         }

         float var13 = nick(var11) + (var7 ? 15 : 0);
         if (var7) {
            OrgFlags.draw(var0, var11.org.flag(), var11.org.flagData(), Math.round(var9), var12 + 4, 11, 7);
            RenderSystem.enableBlend();
         }

         text(
            var0,
            var11.nick,
            var9 + (var7 ? 15 : 0),
            var12 + 4.5F,
            9.0F,
            var11.own ? -2307672 : (!var11.admin ? -1 : (var11.side == 0 ? -1006694 : (var11.side == 1 ? -6503182 : -1)))
         );
         if (var11.pass > 0) {
            PassMark.draw(var0, var11.pass, Math.round(var9 + (var7 ? 15 : 0) + wide(var11.nick, 9.0F) + 2.0F), var12 + 3);
         }

         if (var11.pair != null) {
            CoupleClient.mark(var0, var11.pair.kind(), Math.round(var9 + var13 - 12.0F), var12 + 3, 1.0F, 1.0F);
         }

         var9 += var13 + 10.0F;
      }

      return var2 + var8.height();
   }

   private static void footer(Minecraft var0, GuiGraphics var1, int var2, int var3, int var4) {
      var1.fill(var2, var3, var2 + var4, var3 + 1, 587202559);
      if (var0.player != null) {
         UUID var5 = var0.player.getUUID();
         OrgTags.Tag var6 = OrgTags.ownPmc();
         FLPVRanks.Subdivision var7 = FLPVClientData.getPlayerUnit(var5);
         StringBuilder var8 = new StringBuilder(var0.player.getGameProfile().getName());
         if (var6 != null) {
            var8.append(", ").append(var6.name());
         } else {
            var8.append(", ").append(FLPVRanks.Rank.byLevel(FLPVLevels.getRankIndex(FLPVClientData.clientRankXp)).getDisplayName().toLowerCase(Locale.ROOT));
         }

         if (var7 != null && var7 != FLPVRanks.Subdivision.NONE) {
            var8.append(", ").append(var7.getTag());
         }

         double var9 = FLPVClientData.getTps();
         String[] var11 = new String[]{
            var8.toString(),
            "убито " + FLPVClientData.clientKills,
            "погиб " + FLPVClientData.clientDeaths,
            String.format(Locale.ROOT, "%,d", FLPVClientData.dollars).replace(',', ' ') + " $ / " + FLPVClientData.coins + " FP",
            String.format(Locale.ROOT, "TPS %.1f", var9 <= 0.0 ? 20.0 : var9)
         };
         int[] var12 = new int[]{-2307672, -3094857, -3094857, -998837, !(var9 <= 0.0) && !(var9 >= 18.0) ? -2070182 : -6647420};
         float var13 = 0.0F;

         for (String var17 : var11) {
            var13 += wide(var17, 9.0F);
         }

         float var18 = Math.max(6.0F, (var4 - 16 - var13) / (var11.length - 1));
         float var19 = var2 + 8;

         for (int var20 = 0; var20 < var11.length; var20++) {
            text(var1, var11[var20], var19, var3 + 5.5F, 9.0F, var12[var20]);
            var19 += wide(var11[var20], 9.0F) + var18;
         }
      }
   }

   private static float tag() {
      return MineText.cell(7.0F, unit) > 1 ? 7.0F : 9.0F;
   }

   private static float nick(TabList.Man var0) {
      return wide(var0.nick, 9.0F) + marks(var0);
   }

   private static int marks(TabList.Man var0) {
      return (var0.pass > 0 ? 13 : 0) + (var0.pair == null ? 0 : 14);
   }

   private static float wide(String var0, float var1) {
      return MineText.width(var0, var1, unit);
   }

   private static void text(GuiGraphics var0, String var1, float var2, float var3, float var4, int var5) {
      MineText.draw(var0, var1, var2, var3, var4, unit, var5, true);
   }

   private static void picture(GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      FLPVSmoothHud.mipmaps(var1);
      var0.blit(var1, var2, var3, var4, var4, 0.0F, 0.0F, 1, 1, 1, 1);
   }

   private static int ping(UUID var0, int var1) {
      if (var0 != null && var1 > 0) {
         if (PING.size() > 256) {
            PING.clear();
         }

         float[] var2 = PING.computeIfAbsent(var0, var1x -> new float[]{var1, var1});
         if (var2[0] != var1) {
            var2[1] = var2[1] * 0.5F + var1 * 0.5F;
            var2[0] = var1;
         }

         return Math.round(var2[1]);
      } else {
         return 0;
      }
   }

   private record Grid(float start, float cell, int per, int lines) {
      int height() {
         return 15 + (this.lines - 1) * 11;
      }
   }

   private record Man(
      PlayerInfo info,
      String nick,
      int side,
      int rank,
      String unit,
      int color,
      OrgTags.Tag org,
      int weight,
      boolean own,
      boolean admin,
      CoupleClient.Info pair,
      int pass
   ) {
   }

   private record Plan(int k, int w, int cols, int rows, int y, int h) {
   }
}
