package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVFrameUi;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.util.FLPVPlayerText;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVPlayerCardHud {
   private static final int RED = -1096636;
   private static final int BLUE = -12743681;
   private static final int NEUTRAL = -4280424;
   private static final long SHOW_MS = 5500L;
   private static final long IN_MS = 180L;
   private static final long OUT_MS = 420L;
   private static final long ANSWER_MS = 1500L;
   private static final ResourceLocation RANK_RADOVOY = new ResourceLocation("flpv", "textures/gui/ranks/radovoy.png");
   private static final ResourceLocation RANK_CAPRAL = new ResourceLocation("flpv", "textures/gui/ranks/capral.png");
   private static final ResourceLocation RANK_SERGEANT = new ResourceLocation("flpv", "textures/gui/ranks/sergeant.png");
   private static final ResourceLocation RANK_LEITENANT = new ResourceLocation("flpv", "textures/gui/ranks/leitenant.png");
   private static final ResourceLocation RANK_CAPITAN = new ResourceLocation("flpv", "textures/gui/ranks/capitan.png");
   private static final ResourceLocation RANK_MAYOR = new ResourceLocation("flpv", "textures/gui/ranks/mayor.png");
   private static final Map<UUID, FLPVPlayerCardHud.Info> KNOWN = new ConcurrentHashMap<>();
   private static UUID cardId;
   private static String nick = "";
   private static String name = "";
   private static int rankLevel = -1;
   private static String rankName = "";
   private static String unitTag = "";
   private static String unitFull = "";
   private static boolean commander;
   private static boolean leader;
   private static String orgTag = "";
   private static String orgName = "";
   private static FLPVTeam side = FLPVTeam.NONE;
   private static int accent = -4280424;
   private static boolean waiting;
   private static long shownAt;
   private static long askedAt;

   private FLPVPlayerCardHud() {
   }

   public static boolean showFor(Player var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0 != null && var1.player != null) {
         int var2 = FLPVClientData.relationOf(var0);
         boolean var3 = var1.player.hasPermissions(2) || var1.player.isSpectator();
         if (var2 >= 0 && (var2 != 0 || var3)) {
            UUID var4 = var0.getUUID();
            FLPVTeam var5 = FLPVClientData.teamOfPlayer(var0);
            if (!var5.isPlayable() && var2 > 0) {
               var5 = FLPVClientData.localTeam();
            }

            FLPVRanks.Subdivision var6 = FLPVClientData.getPlayerUnit(var4);
            FLPVPlayerCardHud.Info var7 = KNOWN.get(var4);
            long var8 = System.currentTimeMillis();
            boolean var10 = var4.equals(cardId) && active();
            cardId = var4;
            nick = var0.getGameProfile().getName();
            side = var5;
            accent = sideColor(var5);
            rankLevel = FLPVClientData.knownPlayerRankLevel(var4);
            unitTag = var6 != null && var6 != FLPVRanks.Subdivision.NONE ? var6.getTag() : "";
            unitFull = var6 != null && var6 != FLPVRanks.Subdivision.NONE ? var6.getFullName() : "";
            commander = FLPVClientData.isUnitCommander(var4) && !unitTag.isEmpty();
            leader = false;
            orgTag = "";
            orgName = "";
            name = "";
            if (var7 != null) {
               apply(var7);
            }

            pmcFaction(var4);
            rankName = rankLevel < 0 ? "" : FLPVRanks.Rank.byLevel(rankLevel).getDisplayName();
            if (!var10) {
               shownAt = var8;
            } else {
               shownAt = Math.min(var8, shownAt + Math.max(0L, var8 - shownAt - 180L));
            }

            if (var8 - askedAt > 700L || !var10) {
               askedAt = var8;
               waiting = var7 == null;
               AppsClient.send("pcard", 1, var1x -> var1x.writeUUID(var4));
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void pmcFaction(UUID var0) {
      OrgTags.Tag var1 = OrgTags.of(var0);
      if (var1 != null && var1.pmc()) {
         orgTag = "ЧВК";
         orgName = var1.name();
         side = FLPVTeam.NONE;
         accent = -861814;
      }
   }

   private static void apply(FLPVPlayerCardHud.Info var0) {
      name = var0.fullName();
      rankLevel = var0.rank();
      FLPVRanks.Subdivision var1 = FLPVRanks.Subdivision.byId(var0.unit());
      unitTag = var1 == FLPVRanks.Subdivision.NONE ? "" : var1.getTag();
      unitFull = var1 == FLPVRanks.Subdivision.NONE ? "" : var1.getFullName();
      commander = var0.commander() && !unitTag.isEmpty();
      leader = var0.leader();
      orgTag = var0.orgTag();
      orgName = var0.orgName();
      FLPVTeam var2 = FLPVTeam.byId(var0.side());
      if (var2.isPlayable()) {
         side = var2;
         accent = sideColor(var2);
      }

      rankName = rankLevel < 0 ? "" : FLPVRanks.Rank.byLevel(rankLevel).getDisplayName();
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         UUID var2 = var1.readUUID();
         boolean var3 = var1.readBoolean();
         if (!var3) {
            KNOWN.remove(var2);
            if (var2.equals(cardId)) {
               shownAt = 0L;
            }
         } else {
            FLPVPlayerCardHud.Info var4 = new FLPVPlayerCardHud.Info(
               var1.readUtf(64),
               var1.readUtf(64),
               var1.readVarInt() - 1,
               var1.readVarInt(),
               var1.readBoolean(),
               var1.readVarInt(),
               var1.readUtf(16),
               var1.readUtf(64),
               var1.readBoolean()
            );
            KNOWN.put(var2, var4);
            if (var2.equals(cardId)) {
               apply(var4);
               pmcFaction(var2);
               waiting = false;
            }
         }
      }
   }

   public static void prefetch(UUID var0) {
      if (var0 != null && !KNOWN.containsKey(var0)) {
         AppsClient.send("pcard", 1, var1 -> var1.writeUUID(var0));
      }
   }

   public static String rpNameOr(UUID var0, String var1) {
      FLPVPlayerCardHud.Info var2 = var0 == null ? null : KNOWN.get(var0);
      return var2 != null && !var2.fullName().isEmpty() ? var2.fullName() : var1;
   }

   public static void accept(String var0, String var1, int var2, String var3, String var4, int var5) {
      FLPVRanks.Subdivision var6 = FLPVRanks.Subdivision.NONE;

      for (FLPVRanks.Subdivision var10 : FLPVRanks.Subdivision.values()) {
         if (var10.getTag().equals(var3)) {
            var6 = var10;
         }
      }

      int var12 = -1;

      for (FLPVRanks.Rank var11 : FLPVRanks.Rank.values()) {
         if (var11.getDisplayName().equalsIgnoreCase(var1)) {
            var12 = var11.level();
         }
      }

      FLPVTeam var14 = var5 != -1096636 && var5 != -1096636 ? (var5 == -4280424 ? FLPVTeam.NONE : FLPVTeam.BLUE) : FLPVTeam.RED;
      String[] var16 = (var0 == null ? "" : var0).split(" ", 2);
      acceptTest(
         new FLPVPlayerCardHud.Info(var16[0], var16.length > 1 ? var16[1] : "", var12, var6.getId(), var4 != null && !var4.isEmpty(), var14.id(), "", "", false)
      );
   }

   public static void acceptTest(FLPVPlayerCardHud.Info var0) {
      cardId = new UUID(57L, 57L);
      nick = "";
      side = FLPVTeam.byId(var0.side());
      accent = sideColor(side);
      apply(var0);
      waiting = false;
      shownAt = System.currentTimeMillis();
   }

   public static void hideForTests() {
      shownAt = 0L;
   }

   public static boolean active() {
      return shownAt > 0L && System.currentTimeMillis() - shownAt < 5500L;
   }

   public static String shownName() {
      return displayName();
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3) {
   }

   public static void renderLine(GuiGraphics var0, int var1, int var2) {
   }

   private static int sideColor(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? -1096636 : (var0 == FLPVTeam.BLUE ? -12743681 : -4280424);
   }

   private static String displayName() {
      if (!name.isEmpty()) {
         return name;
      } else {
         return waiting && System.currentTimeMillis() - askedAt < 1500L ? "" : nick;
      }
   }

   public static ResourceLocation insignia(int var0) {
      if (var0 >= 12) {
         return RANK_MAYOR;
      } else if (var0 == 11) {
         return RANK_CAPITAN;
      } else if (var0 >= 9) {
         return RANK_LEITENANT;
      } else if (var0 >= 5) {
         return RANK_SERGEANT;
      } else {
         return var0 == 4 ? RANK_CAPRAL : RANK_RADOVOY;
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (shownAt > 0L && var1.player != null && !var1.options.hideGui && var1.screen == null) {
         long var2 = System.currentTimeMillis() - shownAt;
         if (var2 < 5500L) {
            try {
               draw(var0.getGuiGraphics(), var1, var2);
            } catch (Throwable var5) {
               FLPV.LOGGER.error("Player card render failed", var5);
               shownAt = 0L;
            }
         }
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, long var2) {
      float var4 = Mth.clamp((float)var2 / 180.0F, 0.0F, 1.0F);
      float var5 = Mth.clamp((float)(5500L - var2) / 420.0F, 0.0F, 1.0F);
      float var6 = Math.min(var4, var5);
      if (!(var6 <= 0.01F)) {
         float var7 = 1.0F - (1.0F - var4) * (1.0F - var4) * (1.0F - var4);
         Window var8 = var1.getWindow();
         int var9 = var8.getWidth();
         int var10 = var8.getHeight();
         float var11 = Math.max(2.0F, (float)Math.round(var10 / 440.0F));
         int var12 = Math.round(var11);
         FLPVFont var13 = FLPVFont.getNoAA(Math.round(6.2F * var11));
         FLPVFont var14 = FLPVFont.getNoAA(Math.round(5.0F * var11));
         String var15 = side == FLPVTeam.RED ? "РОССИЯ" : (side == FLPVTeam.BLUE ? "НАТО" : "СТОРОНА НЕ ИЗВЕСТНА");
         if (!orgTag.isEmpty()) {
            var15 = (orgTag.equals("ЧВК") ? "" : var15 + "  ·  ") + orgTag + (orgName.isEmpty() ? "" : " «" + orgName + "»");
         }

         String var16 = displayName();
         boolean var17 = var16.isEmpty();
         String var18 = rankLevel < 0 ? (orgTag.equals("ЧВК") ? "БЕЗ ЗВАНИЯ · ЧВК" : "") : rankName.toUpperCase(Locale.ROOT);
         String var19 = unitTag.isEmpty() ? "БЕЗ ПОДРАЗДЕЛЕНИЯ" : unitFull.toUpperCase(Locale.ROOT);
         int var20 = nameScale(var11);
         float var21 = var17 ? var13.getWidth("ЗАПРОС ДАННЫХ...") / var11 : var1.font.width(nameText(var16)) * var20 / var11;
         float var22 = unitTag.isEmpty() ? 0.0F : FLPVFont.getNoAA(Math.round(5.2F * var11)).getWidth(commander ? "КМД." + unitTag : unitTag) / var11 + 6.0F;
         float var23 = var13.getWidth(var18) / var11 + (leader ? var14.getWidth("ЛИДЕР") / var11 + 10.0F : 0.0F);
         float var24 = var22 + (var22 > 0.0F ? 4.0F : 0.0F) + var14.getWidth(var19) / var11;
         float var25 = var14.getWidth(var15) / var11;
         float var26 = 38.0F;
         CoupleClient.Info var27 = CoupleClient.taken(cardId);
         String var28 = var27 == null ? "" : CoupleClient.caps(cardId);
         float var29 = var27 == null ? 0.0F : 16.0F + var14.getWidth(var28) / var11;
         float var30 = Math.max(132.0F, var26 + Math.max(Math.max(var21, var23), Math.max(Math.max(var24, var29), var25)) + 8.0F);
         float var31 = var27 == null ? 58.0F : 70.0F;
         int var32 = var9 / 2;
         int var33 = var10 / 2;
         int var34 = Math.round(var32 - var30 * var11 / 2.0F);
         int var35 = Math.round(var33 + 26.0F * var11 + (1.0F - var7) * 8.0F * var11);
         FLPVPixelCanvas var36 = FLPVPixelCanvas.anchored(var0, var34, var35, Math.round(var30), Math.round(var31), var11);
         var36.alpha = var6;
         var36.begin();
         FLPVFrameUi.raise(var36);

         try {
            FLPVMilUi.plate(var36, 0.0F, 0.0F, var30, var31, 2, FLPVMilUi.TONE_PANEL);
            var36.rect(2.0F, 3.0F, 2.0F, var31 - 6.0F, accent);
            float var37 = 28.0F;
            float var38 = (var31 - var37) / 2.0F;
            FLPVMilUi.plate(var36, 8.0F, var38, var37, var37, 1, FLPVMilUi.toneOf(accent));
            if (rankLevel >= 0) {
               var36.texture(insignia(rankLevel), 11.0F, var38 + 3.0F, var37 - 6.0F, var37 - 6.0F, -1, false);
            } else {
               FLPVMilUi.icon(var36, FLPVMilUi.ICON_FLAG, 8.0F + (var37 - 18.0F) / 2.0F, var38 + (var37 - 18.0F) / 2.0F, 2.0F, -1052689);
            }

            var36.text(var15, var26, 3.0F, 8.0F, 5.0F, FLPVMilUi.kpkAccent(accent));
            float var39 = 12.0F;
            if (var17) {
               long var40 = System.currentTimeMillis() / 300L % 4L;
               var36.text("ЗАПРОС ДАННЫХ" + ".".repeat((int)var40), var26, var39 + 2.0F, 10.0F, 6.2F, -7634833);
            } else {
               drawName(var36, var1, var16, var26, var39, var20, -1);
            }

            var36.hLine(var26, 30.5F, var30 - var26 - 6.0F, -14146272);
            float var46 = var26;
            if (leader) {
               float var41 = FLPVMilUi.keyCap(var36, var26, 33.0F, 10.0F, "ЛИДЕР", 5.0F, -2307672);
               var46 = var26 + (var41 + 4.0F);
            }

            if (!var18.isEmpty()) {
               var36.text(var18, var46, 33.0F, 10.0F, 6.2F, rankLevel >= 0 ? -2307672 : -7634833);
            }

            float var47 = var26;
            if (!unitTag.isEmpty()) {
               float var42 = FLPVMilUi.keyCap(var36, var26, 45.0F, 10.0F, commander ? "КМД." + unitTag : unitTag, 5.2F, commander ? -2307672 : -3094857);
               var47 = var26 + (var42 + 4.0F);
            }

            var36.text(var19, var47, 45.0F, 10.0F, 5.0F, unitTag.isEmpty() ? -10068912 : -7634833);
            if (var27 != null) {
               var36.texture(CoupleClient.picture(var27.kind()), var26, 57.0F, 16.0F, 16.0F, -1, false);
               var36.text(var28, var26 + 12.0F + 4.0F, 57.0F, 10.0F, 5.0F, -3094857);
            }
         } finally {
            var36.end();
         }
      }
   }

   private static int nameScale(float var0) {
      return Math.max(2, Math.round(1.4F * var0));
   }

   private static Component nameText(String var0) {
      return Component.literal(var0 == null ? "" : var0).withStyle(Style.EMPTY.withFont(FLPVPlayerText.FONT));
   }

   private static void drawName(FLPVPixelCanvas var0, Minecraft var1, String var2, float var3, float var4, int var5, int var6) {
      int var7 = Mth.clamp(Math.round(var0.alpha * 255.0F), 0, 255);
      if (var7 >= 4) {
         float var8 = Math.round(var0.originX + var3 * var0.k);
         float var9 = Math.round(var0.originY + var4 * var0.k);
         Component var10 = nameText(var2);
         PoseStack var11 = var0.pose();
         var11.pushPose();
         var11.translate(var8, var9, 0.0F);
         var11.scale(var5, var5, 1.0F);
         var0.graphics().drawString(var1.font, var10, 1, 1, Math.round(var7 * 0.6F) << 24, false);
         var0.graphics().drawString(var1.font, var10, 0, 0, var7 << 24 | var6 & 16777215, false);
         var11.popPose();
      }
   }

   public record Info(String first, String last, int rank, int unit, boolean commander, int side, String orgTag, String orgName, boolean leader) {
      public String fullName() {
         return (this.first + " " + this.last).trim();
      }
   }
}
