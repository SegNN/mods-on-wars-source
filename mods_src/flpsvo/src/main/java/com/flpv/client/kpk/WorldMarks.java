package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.flpv.client.DeathVeil;
import com.flpv.client.FLPVClientData;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.gui.economy.FLPVEconomyClient;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.FLPVAdminTagsClient;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.flpv.optics.client.OpticClient;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class WorldMarks {
   static final long MARK_MS = 60000L;
   private static final long FADE_MS = 2500L;
   private static final long COME_MS = 220L;
   private static final long REFRESH_MS = 100L;
   private static final double SIGHT = 200.0;
   private static final double SIGHT_FADE = 12.0;
   private static final int EDGE = -267120630;
   private static final long GOAL = 2305843009213693951L;
   private static final Map<UUID, Long> SEEN = new HashMap<>();
   private static List<WorldMarks.Mark> marks = List.of();
   private static long refreshed;
   private static long goalFrom;
   private static double goalX;
   private static double goalZ;

   private static float built(WorldMarks.Mark var0) {
      for (FLPVFactoryOrdersSyncS2CPacket.View var2 : FLPVEconomyClient.own()) {
         if (var2.kind() < 2 && var2.x() == var0.x && var2.z() == var0.z) {
            return var2.totalMs() <= 0 ? 1.0F : Mth.clamp(1.0F - (float)FLPVEconomyClient.remainingMs(var2) / var2.totalMs(), 0.0F, 1.0F);
         }
      }

      return 1.0F;
   }

   private WorldMarks() {
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      render(var0, false);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onRenderLens(Pre var0) {
      if (var0.isCanceled() && OpticClient.kind() != null && OpticClient.raise() > 0.9F) {
         render(var0, true);
      }
   }

   private static void render(RenderGuiEvent var0, boolean var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null && var2.level != null) {
         long var3 = System.currentTimeMillis();

         try {
            if (Math.abs(var3 - refreshed) >= 100L) {
               refreshed = var3;
               collect(var2, var3);
            }

            if (marks.isEmpty() || hidden(var2)) {
               return;
            }

            draw(var0.getGuiGraphics(), var2, var3, var0.getPartialTick(), var1);
         } catch (Throwable var6) {
            FLPV.LOGGER.error("The marks in the world failed", var6);
            marks = List.of();
            refreshed = var3 + 5000L;
         }
      }
   }

   public static void sign(GuiGraphics var0, boolean var1, String var2, float var3, float var4, int var5) {
      var0.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, MapIcons.SHEET);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      BufferBuilder var6 = Tesselator.getInstance().getBuilder();
      var6.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      MapIcons.put(var6, var0.pose().last().pose(), var1 ? MapIcons.vehicle(var2) : 7, var3, var4, 1.0F, BattleHud.unit(), var5);
      BufferUploader.drawWithShader(var6.end());
   }

   static int own(FLPVFactoryOrdersSyncS2CPacket.View var0) {
      return var0.kind() == 3 ? 2 : (var0.kind() == 0 ? MapIcons.vehicle(var0.title()) : 7);
   }

   public static boolean hidden(Minecraft var0) {
      return var0.options.hideGui
         || FLPVTab.open()
         || var0.screen != null && !(var0.screen instanceof ChatScreen)
         || DeathVeil.active()
         || FLPVKpzClient.jailed()
         || FLPVKpzClient.selfCuffed()
         || ExamClient.active()
         || FLPVNpcDialogueClient.isActive();
   }

   private static boolean byHand(MapMarker var0) {
      if (var0.owner().isEmpty()) {
         return false;
      } else if (var0.type().isDanger()) {
         return true;
      } else {
         switch (var0.type()) {
            case POINT:
            case SQUAD_RHOMBUS:
            case PING_EYE:
            case MOVE:
            case OBJECTIVE_ATTACK:
            case OBJECTIVE_DEFEND:
               return true;
            default:
               return false;
         }
      }
   }

   private static void collect(Minecraft var0, long var1) {
      ArrayList var3 = new ArrayList();
      boolean var4 = FLPVAdminTagsClient.admin();

      for (FLPVClientData.Ping var6 : FLPVClientData.getActivePings()) {
         var3.add(
            new WorldMarks.Mark(
               31,
               -670639,
               var6.x,
               Double.isNaN(var6.y) ? ground(var0, var6.x, var6.z) : var6.y,
               var6.z,
               var4 ? var6.senderName : "",
               var6.from,
               var6.expiresAt - var6.from,
               true
            )
         );
      }

      NavGuide.Goal var12 = NavGuide.goal();
      if (var12 != null && var12.asked()) {
         if (var12.x() != goalX || var12.z() != goalZ) {
            goalFrom = var1;
         }

         goalX = var12.x();
         goalZ = var12.z();
         var3.add(
            new WorldMarks.Mark(
               var12.vehicle() ? MapIcons.vehicle(var12.label()) : 10,
               -670639,
               var12.x(),
               var12.y() == var12.y() ? var12.y() + 1.6 : ground(var0, var12.x(), var12.z()),
               var12.z(),
               BattleHud.sentence(var12.label()),
               goalFrom,
               2305843009213693951L,
               false
            )
         );
      }

      for (MapMarkers.Marker var7 : MapMarkers.all()) {
         if (var7.own() && var1 - var7.createdAt() < 60000L) {
            boolean var8 = var7.type() == MapMarkers.Type.DANGER;
            var3.add(
               new WorldMarks.Mark(
                  var8 ? 9 : 10, var8 ? -1007568 : -670639, var7.x(), ground(var0, var7.x(), var7.z()), var7.z(), "", var7.createdAt(), 60000L, false
               )
            );
         }
      }

      for (FLPVFactoryOrdersSyncS2CPacket.View var16 : FLPVEconomyClient.own()) {
         String var18 = FLPVEconomyClient.ownLine(var16);
         if (var18 != null) {
            long var9 = var16.totalMs() - Math.max(0L, FLPVEconomyClient.remainingMs(var16));
            boolean var11 = var16.kind() < 2;
            var3.add(
               new WorldMarks.Mark(
                  own(var16),
                  -670639,
                  var16.x(),
                  var16.y() + (var16.kind() != 2 && var16.kind() != 1 ? 2.0 : 0.7),
                  var16.z(),
                  var18,
                  var1 - var9,
                  var11 ? 1152921504606846975L : var16.totalMs(),
                  false,
                  var11
               )
            );
         }
      }

      HashSet var15 = new HashSet();

      for (MapMarker var19 : FLPVClientData.markers()) {
         if (byHand(var19)) {
            var15.add(var19.id());
            Long var20 = SEEN.get(var19.id());
            if (var20 == null) {
               SEEN.put(var19.id(), var20 = var0.player.tickCount < 100 ? Math.min(var1, var19.createdAtMillis()) : var1);
            }

            if (var1 - var20 < 60000L) {
               boolean var10 = var19.type().isObjective() || var19.type() == MapMarkerType.MOVE;
               var3.add(
                  new WorldMarks.Mark(
                     MapIcons.of(var19.type()),
                     MapIcons.colorOf(var19.type()),
                     var19.x(),
                     ground(var0, var19.x(), var19.z()),
                     var19.z(),
                     var10 && !var19.name().isEmpty() ? BattleHud.sentence(var19.name()) : (var4 ? var19.owner() : ""),
                     var20,
                     60000L,
                     false
                  )
               );
            }
         }
      }

      SEEN.keySet().retainAll(var15);
      marks = var3;
   }

   private static double ground(Minecraft var0, double var1, double var3) {
      int var5 = Mth.floor(var1);
      int var6 = Mth.floor(var3);
      return var0.level.getChunkSource().hasChunk(var5 >> 4, var6 >> 4) ? var0.level.getHeight(Types.MOTION_BLOCKING, var5, var6) : var0.player.getY();
   }

   private static void draw(GuiGraphics var0, Minecraft var1, long var2, float var4, boolean var5) {
      Vec3 var6 = var1.player.getPosition(var4);
      Vec3 var7 = var1.gameRenderer.getMainCamera().getPosition();
      BattleHud.push(var0);

      try {
         int var8 = BattleHud.width();
         int var9 = BattleHud.height();
         ArrayList var10 = new ArrayList(marks.size());

         for (WorldMarks.Mark var12 : marks) {
            long var13 = var2 - var12.from;
            long var15 = var12.life - var13;
            if (var15 > 0L) {
               float var17 = Math.min(1.0F, (float)var15 / 2500.0F);
               if (!var5) {
                  double var18 = Math.min(
                     Math.hypot(var12.x - var6.x, var12.z - var6.z), Math.hypot(var12.x - var7.x, var12.z - var7.z)
                  );
                  if (var18 >= 200.0) {
                     continue;
                  }

                  var17 *= (float)Math.min(1.0, (200.0 - var18) / 12.0);
                  if (var12.grows) {
                     double var20 = 18.0;
                     var17 *= (float)Mth.clamp((var6.distanceTo(new Vec3(var12.x, var12.y - 0.7, var12.z)) - var20 + 4.0) / 4.0, 0.0, 1.0);
                     if (var17 <= 0.0F) {
                        continue;
                     }
                  }
               }

               Vec3 var34 = FLPVWorldProjection.project(new Vec3(var12.x, var12.y + (!var12.call ? 0.8 : (var5 ? 0.0 : 0.35)), var12.z), var8, var9);
               if (!var5 || var34 != null && !(Math.hypot(var34.x - var8 / 2.0, var34.y - var9 / 2.0) > var9 * 0.44)) {
                  if (var34 != null && var34.x > 12.0 && var34.x < var8 - 12 && var34.y > 34.0 && var34.y < var9 - 40) {
                     float var37 = Mth.clamp((float)var13 / 220.0F, 0.0F, 1.0F);
                     float var41 = (1.0F - var37) * (1.0F - var37) * 16.0F;
                     float var44 = (float)Math.hypot(var34.x - var8 / 2.0, var34.y - 9.0 - var9 / 2.0);
                     if (var13 > 1500L) {
                        var17 *= 0.4F + 0.6F * Mth.clamp((var44 - 12.0F) / 20.0F, 0.0F, 1.0F);
                     }

                     var10.add(new WorldMarks.Spot(var12, (float)var34.x, (float)var34.y - var41, var17 * var37, true, 0.0F, 0.0F));
                  } else if (var12.call || var12.goal()) {
                     float var19;
                     float var39;
                     if (var34 != null) {
                        var19 = (float)var34.x - var8 / 2.0F;
                        var39 = (float)var34.y - var9 / 2.0F;
                     } else {
                        double var21 = Math.toRadians(
                           Mth.wrapDegrees(Math.toDegrees(Math.atan2(var12.z - var6.z, var12.x - var6.x)) - 90.0 - var1.player.getViewYRot(var4))
                        );
                        var19 = (float)Math.sin(var21);
                        var39 = (float)Math.abs(Math.cos(var21)) * 0.35F;
                     }

                     float var43 = Math.max(0.001F, Mth.sqrt(var19 * var19 + var39 * var39));
                     var19 /= var43;
                     var39 /= var43;
                     var10.add(new WorldMarks.Spot(var12, var8 / 2.0F + var19 * var8 * 0.29F, var9 / 2.0F + var39 * var9 * 0.27F, var17, false, var19, var39));
                  }
               }
            }
         }

         if (var10.isEmpty()) {
            return;
         }

         var0.flush();
         RenderSystem.disableDepthTest();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, MapIcons.SHEET);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         BufferBuilder var27 = Tesselator.getInstance().getBuilder();
         var27.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         Matrix4f var28 = var0.pose().last().pose();
         int var29 = BattleHud.unit();

         for (WorldMarks.Spot var31 : (List<WorldMarks.Spot>)var10) {
            int var16 = BattleHud.fade(var31.mark.call ? MapIcons.blink(var31.mark.color, var2 - var31.mark.from, 500) : var31.mark.color, var31.alpha);
            if (!var31.seen) {
               MapIcons.put(
                  var27,
                  var28,
                  MapIcons.arrow((float)Math.toDegrees(Math.atan2(var31.dx, -var31.dy)), false),
                  var31.x + var31.dx * 13.0F,
                  var31.y + var31.dy * 13.0F,
                  1.0F,
                  var29,
                  var16
               );
            }

            MapIcons.put(var27, var28, var31.mark.icon, var31.x, var31.seen ? var31.y - 8.0F : var31.y, 1.0F, var29, var16);
         }

         BufferUploader.drawWithShader(var27.end());

         for (WorldMarks.Spot var32 : (List<WorldMarks.Spot>)var10) {
            double var33 = Math.sqrt(
               (var32.mark.x - var6.x) * (var32.mark.x - var6.x)
                  + (var32.mark.y - var6.y) * (var32.mark.y - var6.y)
                  + (var32.mark.z - var6.z) * (var32.mark.z - var6.z)
            );
            String var35 = var33 >= 1000.0 ? String.format(Locale.ROOT, "%.1f км", var33 / 1000.0) : Math.round(var33) + " м";
            int var38 = Math.round(var32.x);
            int var42 = Math.round(var32.y);
            int var45 = BattleHud.fade(var32.mark.color, var32.alpha);
            if (!var32.seen) {
               BattleHud.small(var0, var35, var38 - BattleHud.smallWidth(var35) / 2.0F, var32.dy > 0.3F ? var42 - 16.0F : var42 + 9.0F, var45, true);
            } else if (var32.mark.goal()) {
               BattleHud.small(var0, var35, var38 - BattleHud.smallWidth(var35) / 2.0F, var42 - 23.0F, var45, true);
               BattleHud.small(
                  var0, var32.mark.name, var38 - BattleHud.smallWidth(var32.mark.name) / 2.0F, var42 - 32.0F, BattleHud.fade(-1, var32.alpha), true
               );
            } else {
               byte var22 = 15;
               int var23 = Math.max(
                  1,
                  Math.round(
                     var22 * (var32.mark.grows ? built(var32.mark) : Mth.clamp(1.0F - (float)(var2 - var32.mark.from) / (float)var32.mark.life, 0.0F, 1.0F))
                  )
               );
               var0.fill(var38 - 8, var42 - 19, var38 + 9, var42 - 16, BattleHud.fade(-267120630, var32.alpha));
               var0.fill(var38 - 7, var42 - 18, var38 - 7 + var23, var42 - 17, var45);
               BattleHud.small(var0, var35, var38 - BattleHud.smallWidth(var35) / 2.0F, var42 - 27.0F, var45, true);
               if (!var32.mark.name.isEmpty()) {
                  BattleHud.small(var0, var32.mark.name, var38 - BattleHud.smallWidth(var32.mark.name) / 2.0F, var42 - 36.0F, var45, true);
               }
            }
         }
      } finally {
         RenderSystem.enableDepthTest();
         BattleHud.pop(var0);
      }
   }

   static int[] shown() {
      long var0 = System.currentTimeMillis();
      int var2 = 0;
      int var3 = 0;

      for (WorldMarks.Mark var5 : marks) {
         if (var0 - var5.from < var5.life) {
            if (var5.call) {
               var2++;
            } else {
               var3++;
            }
         }
      }

      return new int[]{var2, var3};
   }

   private record Mark(int icon, int color, double x, double y, double z, String name, long from, long life, boolean call, boolean grows) {
      Mark(int var1, int var2, double var3, double var5, double var7, String var9, long var10, long var12, boolean var14) {
         this(var1, var2, var3, var5, var7, var9, var10, var12, var14, false);
      }

      boolean goal() {
         return this.life == 2305843009213693951L;
      }
   }

   private record Spot(WorldMarks.Mark mark, float x, float y, float alpha, boolean seen, float dx, float dy) {
   }
}
