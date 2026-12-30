package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.DeathVeil;
import com.flpv.client.FLPVClientData;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.kpk.UnitColors;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.client.ui.MineText;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.raid.SquareBotEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class HeadMarks {
   private static final HeadMarks.Pic FRIEND = HeadMarks.Pic.of("#####", ".###.", "..#..");
   private static final HeadMarks.Pic FRIEND_SMALL = HeadMarks.Pic.of("###", ".#.");
   private static final HeadMarks.Pic LOVE = HeadMarks.Pic.of(".#.#.", "#####", ".###.", "..#..");
   private static final HeadMarks.Pic STAR = HeadMarks.Pic.of("...#...", "...#...", "#######", ".#####.", "..###..", ".##.##.", ".#...#.");
   private static final HeadMarks.Pic LOCK = HeadMarks.Pic.of("..###..", ".#...#.", ".#.....", "#######", "###.###", "###.###", "#######");
   private static final HeadMarks.Pic HEART = HeadMarks.Pic.of(".......", ".##.##.", "#######", "#######", ".#####.", "..###..", "...#...");
   private static final HeadMarks.Pic RINGS = HeadMarks.Pic.of(".........", ".###.###.", "#...#...#", "#...#...#", "#...#...#", ".###.###.", ".........");
   private static final HeadMarks.Pic SPEAKER = HeadMarks.Pic.of("...#....", "..##..#.", "####...#", "####.#.#", "####...#", "..##..#.", "...#....");
   private static final int INK = -435221237;
   private static final int GOLD = -670639;
   private static final int SKY = -10832646;
   private static final int VOICE = -8468384;
   private static final long COLLECT_MS = 100L;
   private static final long SIGHT_MS = 150L;
   private static final double FRIEND_FAR = 200.0;
   private static final double COUPLE_FAR = 10.0;
   private static final double BOT_FAR = 32.0;
   private static final double TAG_FAR = 256.0;
   private static final Map<Integer, HeadMarks.Head> HEADS = new HashMap<>();
   private static final List<HeadMarks.Head> ORDER = new ArrayList<>();
   private static long collected;
   private static long last;
   private static boolean watched;
   private static final StringBuilder STATE = new StringBuilder();

   private HeadMarks() {
   }

   @SubscribeEvent
   public static void onHeadsLeft(LoggingOut var0) {
      HEADS.clear();
      ORDER.clear();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHeadMarks(Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         long var2 = System.currentTimeMillis();

         try {
            if (Math.abs(var2 - collected) >= 100L) {
               collected = var2;
               collect(var1, var2);
            }

            if (HEADS.isEmpty()
               || var1.options.hideGui
               || FLPVTab.open()
               || var1.screen != null && !(var1.screen instanceof ChatScreen)
               || DeathVeil.active()) {
               return;
            }

            draw(var0.getGuiGraphics(), var1, var2, var0.getPartialTick());
         } catch (Throwable var5) {
            FLPV.LOGGER.error("The marks over the heads failed", var5);
            HEADS.clear();
            collected = var2 + 5000L;
         }
      }
   }

   private static void collect(Minecraft var0, long var1) {
      Vec3 var3 = var0.gameRenderer.getMainCamera().getPosition();
      boolean var4 = FLPVAdminTagsClient.admin();
      boolean var5 = CoupleClient.overHead();

      for (AbstractClientPlayer var7 : var0.level.players()) {
         boolean var8 = var7 == var0.player;
         if ((!var8 || !var0.options.getCameraType().isFirstPerson() || var0.getCameraEntity() != var7)
            && var7.isAlive()
            && (var8 || !var7.isInvisibleTo(var0.player) || var7.isSpectator())) {
            FLPVChatBubbles.Bubble var9 = !var7.isSpectator() && !var7.isInvisible() ? FLPVChatBubbles.of(var7.getId(), var1) : null;
            boolean var10 = var4 && !var8;
            double var11 = Math.sqrt(var7.distanceToSqr(var3));
            if (!(var11 > 256.0)) {
               int var13 = !var8 && !var7.isSpectator() && var7.getRootVehicle() != var0.player.getRootVehicle() ? UnitColors.close(var7.getUUID()) : 0;
               if (var13 != 0 && FLPVClientData.relationOf(var7) != 1) {
                  var13 = 0;
               }

               int var14 = var13 != -34106 && !var8 ? couple(var7, var11, var5) : 0;
               if (var11 > 200.0) {
                  var13 = 0;
               }

               if (var9 != null || var10 || var13 != 0 || var14 != 0) {
                  HeadMarks.Head var15 = HEADS.computeIfAbsent(var7.getId(), var1x -> new HeadMarks.Head(var7));
                  if (var15.entity != var7) {
                     HEADS.put(var7.getId(), var15 = new HeadMarks.Head(var7));
                  }

                  var15.asked = var1;
                  var15.close = var13;
                  var15.couple = var14;
                  var15.bubble = var9;
                  var15.tag = var10;
                  if (var10) {
                     tag(var15, var7, var11);
                  }
               }
            }
         }
      }

      for (Entity var18 : var0.level.entitiesForRendering()) {
         if (!(var18 instanceof FLPVDummyEntity var20 ? var20.isServiceNpc() : !(var18 instanceof ConvoyBotEntity) || var18 instanceof SquareBotEntity)
            && var18.isAlive()
            && var18.hasCustomName()
            && !(var18.distanceToSqr(var3) > 1024.0)) {
            HeadMarks.Head var21 = HEADS.computeIfAbsent(var18.getId(), var1x -> new HeadMarks.Head(var18));
            if (var21.entity != var18) {
               HEADS.put(var18.getId(), var21 = new HeadMarks.Head(var18));
            }

            var21.asked = var1;
            if (!var21.bot) {
               bot(var21, var18);
            }
         }
      }

      HEADS.values().removeIf(var2 -> var2.asked != var1 || var2.entity.isRemoved() || var2.empty());

      for (HeadMarks.Head var19 : HEADS.values()) {
         if (var1 - var19.checked >= 150L) {
            var19.checked = var1;
            BlockHitResult var22 = var0.level.clip(new ClipContext(var3, var19.entity.getEyePosition(), Block.VISUAL, Fluid.NONE, var0.player));
            var19.seen = var22.getType() == Type.MISS;
         }
      }
   }

   private static int couple(AbstractClientPlayer var0, double var1, boolean var3) {
      CoupleClient.Info var4 = var3 && var1 < 10.0 ? CoupleClient.taken(var0.getUUID()) : null;
      return var4 != null
            && !var0.isInvisible()
            && !var0.isSpectator()
            && !var0.isDiscrete()
            && var0.getPose() == Pose.STANDING
            && !CarryClient.posing(var0)
            && !FLPVClientData.isKnocked(var0.getUUID())
            && FLPVClientData.relationOf(var0) == 1
         ? var4.kind()
         : 0;
   }

   private static void tag(HeadMarks.Head var0, AbstractClientPlayer var1, double var2) {
      var0.name = var1.getGameProfile().getName();
      var0.unit = FLPVAdminTagsClient.unit(var1.getUUID());
      var0.unitColor = var0.unit.startsWith("КМД.") ? -8468384 : -4936034;
      var0.color = 0xFF000000 | FLPVAdminTagsClient.sideColor(var1.getUUID());
      var0.flags = FLPVAdminTagsClient.flags(var1.getUUID());
      CoupleClient.Info var4 = var2 < 24.0 ? CoupleClient.taken(var1.getUUID()) : null;
      var0.partner = var4 == null ? "" : var4.nick();
      var0.couple = var4 == null ? 0 : var4.kind();
      var0.voice = var2 < 64.0 ? FLPVVoicechatPlugin.getTalkingAlpha(var1.getUUID()) : 0.0F;
   }

   private static void bot(HeadMarks.Head var0, Entity var1) {
      String var2 = ChatFormatting.stripFormatting(var1.getCustomName() == null ? "" : var1.getCustomName().getString());
      String var3 = var2 == null ? "" : var2.trim();
      int var4 = var3.startsWith("[") ? var3.indexOf(93) : -1;
      String var5 = var4 < 0 ? "" : var3.substring(1, var4).trim();
      var0.name = var4 < 0 ? var3 : (var3.substring(var4 + 1).trim() + " " + var5).trim();
      var0.color = !var5.equals("НАТО") && !var5.equals("США") ? (!var5.equals("РФ") && !var5.equals("ИГИЛ") ? -3094857 : -1947074) : -11233568;
      var0.bot = !var0.name.isEmpty();
   }

   private static void draw(GuiGraphics var0, Minecraft var1, long var2, float var4) {
      float var5 = Mth.clamp((float)(var2 - last) / 1000.0F, 0.0F, 0.1F);
      last = var2;
      Vec3 var6 = var1.gameRenderer.getMainCamera().getPosition();
      ORDER.clear();

      for (HeadMarks.Head var8 : HEADS.values()) {
         if (!var8.entity.isRemoved()) {
            var8.away = var8.entity.getPosition(var4).distanceTo(var6);
            ORDER.add(var8);
         }
      }

      ORDER.sort((var0x, var1x) -> Double.compare(var0x.away, var1x.away));
      if (watched) {
         STATE.setLength(0);
      }

      int var14 = BattleHud.width();
      int var15 = BattleHud.height();
      int var9 = BattleHud.unit();
      BattleHud.push(var0);

      try {
         RenderSystem.disableDepthTest();

         for (int var10 = 0; var10 < ORDER.size(); var10++) {
            place(var10, var14, var15, var9, var4, var5);
         }

         for (int var16 = ORDER.size() - 1; var16 >= 0; var16--) {
            if (ORDER.get(var16).on) {
               head(var0, ORDER.get(var16), var9, var2);
            }
         }
      } finally {
         RenderSystem.enableDepthTest();
         BattleHud.pop(var0);
      }
   }

   private static void place(int var0, int var1, int var2, int var3, float var4, float var5) {
      HeadMarks.Head var6 = ORDER.get(var0);
      Vec3 var7 = FLPVWorldProjection.project(var6.entity.getPosition(var4).add(0.0, var6.entity.getBbHeight() + 0.34, 0.0), var1, var2);
      var6.shown = var6.shown + Mth.clamp((var6.seen ? 1.0F : 0.0F) - var6.shown, -var5 * 6.0F, var5 * 6.0F);
      var6.on = var7 != null && var7.x > -40.0 && var7.x < var1 + 40 && var7.y > -10.0 && var7.y < var2 + 60;
      if (var6.on) {
         double var8 = Math.hypot(var7.x - var1 / 2.0, var7.y - var2 / 2.0);
         var6.quiet = var6.quiet + ((var8 < 24.0 ? 0.25F : 1.0F) - var6.quiet) * (1.0F - (float)Math.exp(-var5 * 9.0F));
         var6.x = (float)Math.round((float)var7.x * var3) / var3;
         var6.y = (float)Math.round((float)var7.y * var3) / var3;
         if (var6.tag || var6.bot) {
            measure(var6, var3);
            var6.free = 1.0F;
            float var10 = 8.0F * MineText.cell(size(var3), var3) / var3;

            for (int var11 = 0; var11 < var0 && var6.free == 1.0F; var11++) {
               HeadMarks.Head var12 = ORDER.get(var11);
               if (var12.on && (var12.tag || var12.bot) && Math.abs(var12.x - var6.x) * 2.0F < var12.wide + var6.wide && Math.abs(var12.y - var6.y) < var10) {
                  var6.free = 0.35F;
               }
            }
         }
      }
   }

   private static void measure(HeadMarks.Head var0, int var1) {
      float var2 = size(var1);
      float var3 = (float)MineText.cell(var2, var1) / var1;
      float var4 = 10.0F * var3;
      boolean var5 = var0.away < 90.0;
      HeadMarks.Pic var6 = pair(var0);
      var0.unitW = var5 && !var0.unit.isEmpty() ? MineText.width(var0.unit, var2, var1) + 5.0F * var3 : 0.0F;
      var0.nameW = MineText.width(var0.name, var2, var1);
      var0.wide = var0.unitW
         + var0.nameW
         + ((var0.flags & 2) != 0 ? var4 : 0.0F)
         + ((var0.flags & 1) != 0 && var5 ? var4 : 0.0F)
         + (var6 == null ? 0.0F : (var6.w() + 6) * var3 + MineText.width(var0.partner, var2, var1));
   }

   private static void head(GuiGraphics var0, HeadMarks.Head var1, int var2, long var3) {
      float var5 = var1.x;
      float var6 = var1.y;
      if (var1.close != 0) {
         float var7 = Mth.clamp(((float)var1.away - 2.5F) / 3.0F, 0.0F, 1.0F)
            * Mth.clamp((float)(200.0 - var1.away) / 20.0F, 0.0F, 1.0F)
            * var1.quiet
            * (0.45F + 0.5F * var1.shown);
         HeadMarks.Pic var8 = var1.close == -34106 ? LOVE : (var1.away > 60.0 ? FRIEND_SMALL : FRIEND);
         var6 -= var8.h() + 1;
         art(var0, var8, var5 - var8.w() / 2.0F, var6, 1.0F, var1.close, var7);
         note(var1, var1.close == -34106 ? "partner" : "friend", var5, var6, var7);
         var6 -= 2.0F;
      } else if (var1.couple != 0 && !var1.tag) {
         float var11 = var1.shown * var1.quiet * Mth.clamp((float)(10.0 - var1.away) / 2.5F, 0.0F, 1.0F);
         float var13 = (float)Math.max(1, Math.round(var2 * 0.6F)) / var2;
         var6 -= 9.0F * var13;
         CoupleClient.mark(var0, var1.couple, var5 - 12.0F * var13 / 2.0F, var6, var13, var11);
         RenderSystem.enableBlend();
         note(var1, "couple", var5, var6, var11);
         var6 -= 2.0F;
      }

      if (var1.tag || var1.bot) {
         var6 = name(var0, var1, var5, var6, var2);
      }

      if (var1.bubble != null) {
         float var12 = var1.shown * Mth.clamp((float)(32.0 - var1.away) / 8.0F, 0.0F, 1.0F);
         FLPVChatBubbles.draw(var0, var1.bubble, var5, var6, var12, var3);
         note(var1, var1.bubble.typing() ? "typing" : "said", var5, var6, var12);
      }
   }

   private static HeadMarks.Pic pair(HeadMarks.Head var0) {
      return var0.partner.isEmpty() ? null : (var0.couple == 2 ? RINGS : HEART);
   }

   static float size(int var0) {
      return 10.0F * Math.max(2, MineText.cell(7.0F, var0)) / var0;
   }

   private static float name(GuiGraphics var0, HeadMarks.Head var1, float var2, float var3, int var4) {
      float var5 = size(var4);
      float var6 = (float)MineText.cell(var5, var4) / var4;
      var3 -= 7.0F * var6 + 1.0F;
      float var7 = (float)Math.round((var2 - var1.wide / 2.0F) * var4) / var4;
      float var8 = var1.free * (var1.bot ? var1.shown * Mth.clamp((float)(32.0 - var1.away) / 6.0F, 0.0F, 1.0F) : 0.72F + 0.28F * var1.shown);
      if (var8 <= 0.03F) {
         return var3 - 2.0F;
      } else {
         if (var1.unitW > 0.0F) {
            MineText.draw(var0, var1.unit, var7, var3, var5, var4, BattleHud.fade(var1.unitColor, var8), true);
         }

         var7 += var1.unitW;
         MineText.draw(var0, var1.name, var7, var3, var5, var4, BattleHud.fade(var1.color, var8), true);
         var7 += var1.nameW + 3.0F * var6;
         if ((var1.flags & 2) != 0) {
            art(var0, STAR, var7, var3, var6, -670639, var8);
            var7 += 10.0F * var6;
         }

         if ((var1.flags & 1) != 0 && var1.away < 90.0) {
            art(var0, LOCK, var7, var3, var6, -10832646, var8);
            var7 += 10.0F * var6;
         }

         HeadMarks.Pic var9 = pair(var1);
         if (var9 != null) {
            art(var0, var9, var7, var3, var6, var1.couple == 2 ? -2307672 : -34106, var8);
            var7 += (var9.w() + 3) * var6;
            MineText.draw(var0, var1.partner, var7, var3, var5, var4, BattleHud.fade(-3094857, var8), true);
            var7 += MineText.width(var1.partner, var5, var4) + 3.0F * var6;
         }

         if (var1.voice > 0.05F) {
            art(var0, SPEAKER, var7, var3, var6, -8468384, var8 * var1.voice);
         }

         note(var1, "name", var2, var3, var8);
         return var3 - 2.0F;
      }
   }

   static void art(GuiGraphics var0, HeadMarks.Pic var1, float var2, float var3, float var4, int var5, float var6) {
      if (!(var6 <= 0.03F)) {
         int var7 = BattleHud.unit();
         int var8 = Math.max(1, Math.round(var4 * var7));
         int var9 = Math.round(var2 * var7);
         int var10 = Math.round(var3 * var7);
         BufferBuilder var11 = begin(var0);
         cells(var11, var0, var1.edge, var9 - var8, var10 - var8, var8, var7, BattleHud.fade(-435221237, var6));
         cells(var11, var0, var1.rows, var9, var10, var8, var7, BattleHud.fade(var5, var6));
         BufferUploader.drawWithShader(var11.end());
      }
   }

   static void bits(GuiGraphics var0, String[] var1, float var2, float var3, float var4, int var5) {
      int var6 = BattleHud.unit();
      BufferBuilder var7 = begin(var0);
      cells(var7, var0, var1, Math.round(var2 * var6), Math.round(var3 * var6), Math.max(1, Math.round(var4 * var6)), var6, var5);
      BufferUploader.drawWithShader(var7.end());
   }

   private static BufferBuilder begin(GuiGraphics var0) {
      var0.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var1 = Tesselator.getInstance().getBuilder();
      var1.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      return var1;
   }

   private static void cells(BufferBuilder var0, GuiGraphics var1, String[] var2, int var3, int var4, int var5, float var6, int var7) {
      Matrix4f var8 = var1.pose().last().pose();

      for (int var9 = 0; var9 < var2.length; var9++) {
         String var10 = var2[var9];

         for (int var11 = 0; var11 < var10.length(); var11++) {
            if (var10.charAt(var11) == '#') {
               int var12 = var11;

               while (var12 < var10.length() && var10.charAt(var12) == '#') {
                  var12++;
               }

               float var13 = (var3 + var11 * var5) / var6;
               float var14 = (var3 + var12 * var5) / var6;
               float var15 = (var4 + var9 * var5) / var6;
               float var16 = (var4 + (var9 + 1) * var5) / var6;
               var0.vertex(var8, var13, var15, 0.0F).color(var7).endVertex();
               var0.vertex(var8, var13, var16, 0.0F).color(var7).endVertex();
               var0.vertex(var8, var14, var16, 0.0F).color(var7).endVertex();
               var0.vertex(var8, var14, var15, 0.0F).color(var7).endVertex();
               var11 = var12;
            }
         }
      }
   }

   private static void note(HeadMarks.Head var0, String var1, float var2, float var3, float var4) {
      if (watched) {
         STATE.append(var0.entity.getName().getString())
            .append('|')
            .append(var1)
            .append('|')
            .append(Math.round(var2))
            .append(',')
            .append(Math.round(var3))
            .append('|')
            .append(Math.round(var4 * 100.0F))
            .append("; ");
      }
   }

   public static String testState() {
      watched = true;
      return STATE.toString();
   }

   private static final class Head {
      final Entity entity;
      long asked;
      long checked;
      boolean seen;
      float shown;
      float quiet = 1.0F;
      float voice;
      int close;
      int couple;
      FLPVChatBubbles.Bubble bubble;
      String name = "";
      String unit = "";
      String partner = "";
      int color;
      int unitColor;
      int flags;
      boolean tag;
      boolean bot;
      double away;
      boolean on;
      float x;
      float y;
      float unitW;
      float nameW;
      float wide;
      float free = 1.0F;

      Head(Entity var1) {
         this.entity = var1;
      }

      boolean empty() {
         return this.close == 0 && this.couple == 0 && this.bubble == null && !this.tag && !this.bot;
      }
   }

   record Pic(String[] rows, String[] edge) {
      static HeadMarks.Pic of(String... var0) {
         int var1 = var0[0].length();
         int var2 = var0.length;
         String[] var3 = new String[var2 + 2];

         for (int var4 = -1; var4 <= var2; var4++) {
            StringBuilder var5 = new StringBuilder();

            for (int var6 = -1; var6 <= var1; var6++) {
               boolean var7 = false;

               for (int var8 = 0; var8 < 9 && !var7; var8++) {
                  var7 = on(var0, var6 + var8 % 3 - 1, var4 + var8 / 3 - 1);
               }

               var5.append((char)(var7 && !on(var0, var6, var4) ? '#' : '.'));
            }

            var3[var4 + 1] = var5.toString();
         }

         return new HeadMarks.Pic(var0, var3);
      }

      boolean on(int var1, int var2) {
         return on(this.rows, var1, var2);
      }

      private static boolean on(String[] var0, int var1, int var2) {
         return var2 >= 0 && var2 < var0.length && var1 >= 0 && var1 < var0[var2].length() && var0[var2].charAt(var1) == '#';
      }

      int w() {
         return this.rows[0].length();
      }

      int h() {
         return this.rows.length;
      }
   }
}
