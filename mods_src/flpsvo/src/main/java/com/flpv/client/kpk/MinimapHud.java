package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.gui.economy.FLPVEconomyClient;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.ConvoyMarksClient;
import com.flpv.client.hud.FLPVScoreboardRenderer;
import com.flpv.client.hud.FLPVTab;
import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.hud.HudState;
import com.flpv.client.hud.PathMark;
import com.flpv.client.kpk.app.OrgState;
import com.flpv.client.kpk.app.SupplierState;
import com.flpv.client.kpk.app.VehiclesApp;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.org.OrgTags;
import com.flpv.client.pvd.PvdClient;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.map.AllyPositionsS2CPacket;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.IntStream.Builder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class MinimapHud {
   public static final KeyMapping TOGGLE = new KeyMapping("key.flpv.minimap_toggle", KeyConflictContext.IN_GAME, Type.KEYSYM, 78, "key.categories.flpv");
   private static final int MAX = 148;
   private static final int MIN = 60;
   private static final int PAD = 8;
   private static final int GAP = 5;
   private static final int PLATE_H = 13;
   private static final int INSET = 13;
   private static final int TURN_H = 13;
   private static final int SAMPLES = 4;
   private static final double[] ZOOMS = new double[]{120.0, 240.0, 400.0};
   private static int zoom = 1;
   private static double VIEW = ZOOMS[zoom];
   private static final int INK = -351335157;
   private static final int RIM = -3094857;
   private static final int BACK = -14538449;
   private static final int ROUTE = -5082896;
   private static final int ROUTE_EDGE = -535688676;
   private static final int SIDE_BLUE = -11233568;
   private static final int SIDE_RED = -1947074;
   private static final int NOBODY = -4274998;
   private static boolean enabled = true;
   private static final boolean PROF = Boolean.getBoolean("fpsvo.minimap.prof");
   private static long profSince;
   private static long profFrames;
   private static long profFrameNs;
   private static long profFrameMax;
   private static long profRedraws;
   private static long profRedrawNs;
   private static long profRedrawMax;
   private static long profCalls;
   private static long drawCalls;
   private static TextureTarget ground;
   private static TextureTarget picture;
   private static final Matrix4f ORTHO = new Matrix4f();
   private static final Matrix4f TURN = new Matrix4f();
   private static final int[] OLD_VIEWPORT = new int[4];
   private static long lastDrawNs;
   private static int lastCapture;
   private static double lastPx;
   private static double lastPz;
   private static double lastView;
   private static float lastYaw;
   private static int size = 148;
   private static int unit = 3;
   private static double scale;
   private static double px;
   private static double pz;
   private static float cos;
   private static float sin;
   private static float heading;
   private static float spotX;
   private static float spotY;
   private static final String[][] SIGNS = new String[][]{
      {"....#....", "...###...", "..#####..", ".#######.", "...###...", "...###...", "...###...", "...###...", "...###..."},
      {"...######", "....#####", ".....####", "....#####", "...###.##", "..###...#", "..##.....", "..##.....", "..##....."},
      {".....#...", ".....##..", "..######.", "..#######", "..######.", "..##.##..", "..##.#...", "..##.....", "..##....."},
      {".####....", "######...", "##..##..#", "##...##.#", "##....###", "##...####", "##..#####", "##.......", "##......."},
      {".#####...", "#######..", "##...##..", "##...##..", "##.######", "##..####.", "##...##..", "##.......", "##......."},
      {"..#####..", ".#######.", ".##...##.", ".##...##.", ".#######.", "..#####..", "...###...", "....#....", "........."}
   };
   private static final String[] WINDS = new String[]{"С", "В", "Ю", "З"};
   private static final List<MinimapHud.Letter> letters = new ArrayList<>();
   private static BufferBuilder sheet;
   private static Matrix4f sheetPose;
   private static final double FRIEND_FAR = 400.0;
   private static final float DASH = 5.0F;
   private static final float DASH_GAP = 3.0F;

   private MinimapHud() {
   }

   public static boolean enabled() {
      return enabled;
   }

   public static void setEnabled(boolean var0) {
      enabled = var0;
   }

   public static double view() {
      return VIEW;
   }

   public static void step(int var0) {
      int var1 = Math.floorMod((enabled ? zoom : ZOOMS.length) + var0, ZOOMS.length + 1);
      enabled = var1 != ZOOMS.length;
      if (enabled) {
         zoom = var1;
         VIEW = ZOOMS[zoom];
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();

         while (TOGGLE.consumeClick()) {
            step(var1.options.keyShift.isDown() ? -1 : 1);
         }

         if (enabled && var1.player != null && var1.level != null && var1.player.tickCount % 40 == 20) {
            VehiclesApp.poll();
         }

         if (var1.player != null && var1.level != null && var1.player.tickCount % 5 == 0) {
            String var2 = Navigation.checkArrival(var1.player.getX(), var1.player.getY(), var1.player.getZ());
            if (!var2.isEmpty()) {
               var1.player.displayClientMessage(Component.literal("§a[Метка] Вы на месте: " + var2), true);
            }
         }
      }
   }

   private static boolean shown(Minecraft var0) {
      if (!enabled || var0.player == null || var0.level == null || var0.options.hideGui || FLPVTab.open()) {
         return false;
      } else if (var0.screen != null && !(var0.screen instanceof ChatScreen)) {
         return false;
      } else {
         return FLPVNpcDialogueClient.isActive() ? false : !FLPVKpzClient.selfCuffed();
      }
   }

   private static int side(Minecraft var0) {
      return Mth.clamp((int)(FLPVScoreboardRenderer.mapWidth(var0) / BattleHud.unit() + 0.01F) - 16, 60, 148) & -2;
   }

   private static int plateHeight() {
      return NavGuide.word() != null ? 26 : 13;
   }

   public static float under() {
      return 14 * BattleHud.unit();
   }

   public static float bottom(Minecraft var0) {
      return shown(var0) ? (8 + side(var0) + 5 + plateHeight() + 4) * BattleHud.unit() : 0.0F;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void render(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (shown(var1)) {
         try {
            long var2 = PROF ? System.nanoTime() : 0L;
            draw(var0.getGuiGraphics(), var1, var0.getPartialTick());
            if (PROF) {
               profFrame(System.nanoTime() - var2);
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.error("Minimap render failed", var4);
            enabled = false;
         }
      }
   }

   private static void profFrame(long var0) {
      profFrames++;
      profFrameNs += var0;
      profFrameMax = Math.max(profFrameMax, var0);
      long var2 = System.nanoTime();
      if (profSince == 0L) {
         profSince = var2;
      }

      if (var2 - profSince >= 5000000000L) {
         FLPV.LOGGER
            .info(
               "[minimap prof] {} frames: avg {} us max {} us; {} redraws: avg {} us max {} us, {} draw calls per redraw",
               new Object[]{
                  profFrames,
                  profFrameNs / 1000L / Math.max(1L, profFrames),
                  profFrameMax / 1000L,
                  profRedraws,
                  profRedrawNs / 1000L / Math.max(1L, profRedraws),
                  profRedrawMax / 1000L,
                  profCalls / Math.max(1L, profRedraws)
               }
            );
         profSince = var2;
         profCalls = 0L;
         profRedrawMax = 0L;
         profRedrawNs = 0L;
         profRedraws = 0L;
         profFrameMax = 0L;
         profFrameNs = 0L;
         profFrames = 0L;
      }
   }

   private static void draw(GuiGraphics var0, Minecraft var1, float var2) {
      double var3 = var1.getWindow().getGuiScale();
      unit = BattleHud.unit();
      int var5 = side(var1);
      MapStore.tick();
      MapSettings var6 = MapStore.settings();
      LocalPlayer var7 = var1.player;
      double var8 = Mth.lerp(var2, var7.xo, var7.getX());
      double var10 = Mth.lerp(var2, var7.zo, var7.getZ());
      float var12 = Mth.rotLerp(var2, var7.yRotO, var7.getYRot());
      int var13 = (var5 + 16) * unit;
      int var14 = (8 + var5 + 5 + plateHeight() + 1) * unit;
      boolean var15 = picture == null || picture.width != var13 || picture.height != var14 || ground.width != var5 * 4 || lastView != VIEW;
      float var16 = Math.abs(Mth.wrapDegrees(var12 - lastYaw));
      long var17 = var16 >= 0.3F ? 16000000L : (Math.abs(var8 - lastPx) + Math.abs(var10 - lastPz) >= 0.05 ? 33000000L : 66000000L);
      long var19 = System.nanoTime();
      if (var15 || lastCapture != KpkCapture.version() || var19 - lastDrawNs >= var17) {
         long var21 = drawCalls;
         lastDrawNs = var19;
         lastCapture = KpkCapture.version();
         px = var8;
         lastPx = var8;
         pz = var10;
         lastPz = var10;
         lastYaw = var12;
         lastView = VIEW;
         size = var5;
         scale = var5 / VIEW;
         heading = var12 + 180.0F;
         cos = Mth.cos(-heading * (float) (Math.PI / 180.0));
         sin = Mth.sin(-heading * (float) (Math.PI / 180.0));
         redraw(var0, var1, var2, var6, var13, var14, var3);
         if (PROF) {
            long var23 = System.nanoTime() - var19;
            profRedraws++;
            profRedrawNs += var23;
            profRedrawMax = Math.max(profRedrawMax, var23);
            profCalls = profCalls + (drawCalls - var21);
         }
      }

      int var26 = Math.max(0, Math.round(FLPVScoreboardRenderer.mapWidth(var1)) - var13) / 2;
      float var22 = (float)((var1.getWindow().getWidth() - var26) / var3);
      float var27 = (float)(var22 - var13 / var3);
      float var24 = (float)(var14 / var3);
      HudState.clean();
      RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, picture.getColorTextureId());
      BufferBuilder var25 = Tesselator.getInstance().getBuilder();
      var25.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      quad(var25, var0.pose().last().pose(), var27, 0.0F, var22, var24, 0.0F, 1.0F, 1.0F, 0.0F);
      end(var25);
      RenderSystem.defaultBlendFunc();
   }

   private static TextureTarget target(TextureTarget var0, int var1, int var2) {
      if (var0 != null && var0.width == var1 && var0.height == var2) {
         return var0;
      } else {
         if (var0 != null) {
            var0.destroyBuffers();
         }

         TextureTarget var3 = new TextureTarget(var1, var2, false, Minecraft.ON_OSX);
         var3.setFilterMode(9729);
         return var3;
      }
   }

   private static void redraw(GuiGraphics var0, Minecraft var1, float var2, MapSettings var3, int var4, int var5, double var6) {
      var0.flush();
      ground = target(ground, size * 4, size * 4);
      picture = target(picture, var4, var5);
      Matrix4f var8 = RenderSystem.getProjectionMatrix();
      VertexSorting var9 = RenderSystem.getVertexSorting();
      int var10 = GL11.glGetInteger(36006);
      GL11.glGetIntegerv(2978, OLD_VIEWPORT);
      PoseStack var11 = RenderSystem.getModelViewStack();
      var11.pushPose();
      var11.setIdentity();
      RenderSystem.applyModelViewMatrix();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

      try {
         boolean var12 = MapStore.state() == MapStore.State.READY && var3 != null;
         MinimapHud.Route var13 = var12 ? route() : null;
         ground.setClearColor(0.13333334F, 0.16078432F, 0.18431373F, 1.0F);
         ground.clear(Minecraft.ON_OSX);
         if (var12) {
            ground.bindWrite(true);
            RenderSystem.setProjectionMatrix(ORTHO.setOrtho(0.0F, size, size, 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            TURN.identity().translate(size / 2.0F, size / 2.0F, 0.0F).rotateZ(-heading * (float) (Math.PI / 180.0));
            RenderSystem.colorMask(true, true, true, false);
            ground(var3, var13);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.bindTexture(ground.getColorTextureId());
            GL30.glGenerateMipmap(3553);
            GL11.glTexParameteri(3553, 10241, 9984);
            GL11.glTexParameterf(3553, 33082, 2.0F);
            GL11.glTexParameterf(3553, 33083, 2.0F);
         }

         picture.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         picture.clear(Minecraft.ON_OSX);
         picture.bindWrite(true);
         RenderSystem.setProjectionMatrix(ORTHO.setOrtho(0.0F, (float)(var4 / var6), (float)(var5 / var6), 0.0F, -1000.0F, 1000.0F), VertexSorting.ORTHOGRAPHIC_Z);
         GuiGraphics var14 = new GuiGraphics(var1, var1.renderBuffers().bufferSource());
         var14.pose().scale((float)(unit / var6), (float)(unit / var6), 1.0F);
         picture(var14, var1, var2, var3, var12, var13);
      } finally {
         RenderSystem.colorMask(true, true, true, true);
         RenderSystem.defaultBlendFunc();
         RenderSystem.enableCull();
         var11.popPose();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.setProjectionMatrix(var8, var9);
         if (var10 == var1.getMainRenderTarget().frameBufferId) {
            var1.getMainRenderTarget().bindWrite(true);
         } else {
            GlStateManager._glBindFramebuffer(36160, var10);
            RenderSystem.viewport(OLD_VIEWPORT[0], OLD_VIEWPORT[1], OLD_VIEWPORT[2], OLD_VIEWPORT[3]);
         }
      }
   }

   private static float gx(double var0) {
      return (float)((var0 - px) * scale);
   }

   private static float gz(double var0) {
      return (float)((var0 - pz) * scale);
   }

   private static void ground(MapSettings var0, MinimapHud.Route var1) {
      float var2 = size / 2.0F;
      double var3 = VIEW / 2.0;
      double var5 = Math.max(px - var3, var0.minX());
      double var7 = Math.min(px + var3, var0.maxX());
      double var9 = Math.max(pz - var3, var0.minZ());
      double var11 = Math.min(pz + var3, var0.maxZ());
      if (var7 > var5 && var11 > var9) {
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, MapStore.texture());
         BufferBuilder var13 = Tesselator.getInstance().getBuilder();
         var13.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         quad(
            var13,
            TURN,
            gx(var5),
            gz(var9),
            gx(var7),
            gz(var11),
            (float)((var5 - var0.minX()) / var0.width()),
            (float)((var9 - var0.minZ()) / var0.height()),
            (float)((var7 - var0.minX()) / var0.width()),
            (float)((var11 - var0.minZ()) / var0.height())
         );
         end(var13);
      }

      BufferBuilder var21 = colours();
      squares(var21, var0, var2);
      areas(var21, var2);
      capture(var21, var2);
      float var14 = heading * (float) (Math.PI / 180.0);
      float var15 = var2 * 0.66F;

      for (int var16 = -6; var16 < 6; var16++) {
         float var17 = var14 + var16 * 0.1F;
         float var18 = var17 + 0.1F;
         vertex(var21, TURN, 0.0F, 0.0F, 1493172223);
         vertex(var21, TURN, Mth.sin(var17) * var15, -Mth.cos(var17) * var15, 117440511);
         vertex(var21, TURN, Mth.sin(var18) * var15, -Mth.cos(var18) * var15, 117440511);
      }

      NavNet.Way var22 = NavGuide.way();
      if (var1 != null && var22 != null) {
         way(var21, var22, var2);
      } else if (var1 != null) {
         float var23 = gx(var1.x());
         float var24 = gz(var1.z());
         float var19 = (float)Math.sqrt(var23 * var23 + var24 * var24);
         float var20 = Math.min(1.0F, (var2 - 13.0F) / Math.max(0.001F, var19));
         line(var21, 0.0F, 0.0F, var23 * var20, var24 * var20, 3.0F, -535688676);
         line(var21, 0.0F, 0.0F, var23 * var20, var24 * var20, 1.4F, -5082896);
      }

      end(var21);
   }

   private static void squares(BufferBuilder var0, MapSettings var1, float var2) {
      KpkCapture.Grid var3 = KpkCapture.grid();
      boolean var4 = var3.columns() == var1.columns() && var3.rows() == var1.rows();
      double var5 = VIEW / 2.0;
      int var7 = var1.columnAt(px + var5);
      int var8 = var1.rowAt(pz + var5);

      for (int var9 = var1.rowAt(pz - var5); var9 <= var8; var9++) {
         for (int var10 = var1.columnAt(px - var5); var10 <= var7; var10++) {
            float var11 = gx(var1.cellMinX(var10));
            float var12 = gx(var1.cellMaxX(var10));
            float var13 = gz(var1.cellMinZ(var9));
            float var14 = gz(var1.cellMaxZ(var9));
            int var15 = var4 ? var3.owner(var10, var9) : 0;
            if (var15 != 0) {
               rect(var0, TURN, var11, var13, var12, var14, tint(side(var15), 40));
            }

            rect(var0, TURN, var11 - 0.25F, var13, var11 + 0.25F, var14, 1090519039);
            rect(var0, TURN, var11, var13 - 0.25F, var12, var13 + 0.25F, 1090519039);
         }
      }
   }

   private static void area(BufferBuilder var0, float var1, double var2, double var4, double var6, double var8, int var10, int var11) {
      float var12 = Math.max(gx(var2), -var1 - 3.0F);
      float var13 = Math.min(gx(var6), var1 + 3.0F);
      float var14 = Math.max(gz(var4), -var1 - 3.0F);
      float var15 = Math.min(gz(var8), var1 + 3.0F);
      if (!(var13 <= var12) && !(var15 <= var14)) {
         rect(var0, TURN, var12, var14, var13, var15, tint(var10, var11));
         frame(var0, TURN, var12, var14, var13, var15, 1.0F, tint(var10, 230));
      }
   }

   private static void areas(BufferBuilder var0, float var1) {
      for (MapBase var3 : FLPVClientData.visibleBases()) {
         area(var0, var1, var3.minX(), var3.minZ(), var3.maxX(), var3.maxZ(), var3.team() == MapBase.Team.RED ? -1947074 : -11233568, 46);
      }

      String var5 = dimension();

      for (OrgState.PmcZone var4 : OrgState.zones()) {
         if (var4.dim().isEmpty() || var4.dim().equals(var5)) {
            area(var0, var1, var4.minX(), var4.minZ(), var4.maxX(), var4.maxZ(), var4.kind() == 6 ? -670639 : -4274998, var4.kind() == 6 ? 55 : 40);
         }
      }

      for (KpkMapZones.Entry var8 : KpkMapZones.entries()) {
         if (var8.kind() == 4 && (var8.dim().isEmpty() || var8.dim().equals(var5))) {
            area(var0, var1, var8.minX(), var8.minZ(), var8.maxX(), var8.maxZ(), -1, 34);
         }
      }
   }

   private static void capture(BufferBuilder var0, float var1) {
      KpkCapture.State var2 = KpkCapture.state();
      if (var2.active()) {
         KpkCapture.Sectors var3 = KpkCapture.sectors();
         if (var3 != null) {
            double var4 = Math.max(1, var3.size());
            double var6 = VIEW / 2.0 + 1.0;
            int var8 = Math.max(0, (int)Math.floor((px - var6 - var3.ox()) / var4));
            int var9 = Math.min(var3.w() - 1, (int)Math.floor((px + var6 - var3.ox()) / var4));
            int var10 = Math.max(0, (int)Math.floor((pz - var6 - var3.oz()) / var4));
            int var11 = Math.min(var3.h() - 1, (int)Math.floor((pz + var6 - var3.oz()) / var4));

            for (int var12 = var10; var12 <= var11; var12++) {
               for (int var13 = var8; var13 <= var9; var13++) {
                  int var14 = var3.owner(var12 * var3.w() + var13);
                  float var15 = gx(var3.edgeX(var13));
                  float var16 = gx(var3.edgeX(var13 + 1));
                  float var17 = gz(var3.edgeZ(var12));
                  float var18 = gz(var3.edgeZ(var12 + 1));
                  if (var14 != 0) {
                     rect(var0, TURN, var15, var17, var16, var18, tint(side(var14), 80));
                  }

                  rect(var0, TURN, var15 - 0.25F, var17, var15 + 0.25F, var18, 889192447);
                  rect(var0, TURN, var15, var17 - 0.25F, var16, var17 + 0.25F, 889192447);
               }
            }

            int var29 = var3.mine();
            if (var29 >= 0 && var29 < var3.w() * var3.h()) {
               int var31 = var29 % var3.w();
               int var33 = var29 / var3.w();
               frame(var0, TURN, gx(var3.edgeX(var31)), gz(var3.edgeZ(var33)), gx(var3.edgeX(var31 + 1)), gz(var3.edgeZ(var33 + 1)), 1.0F, -251658241);
            }
         }

         int var23 = !var2.fighting() ? -670639 : (var2.scoreBlue() > var2.scoreRed() ? -11233568 : (var2.scoreRed() > var2.scoreBlue() ? -1947074 : -4274998));
         frame(var0, TURN, gx(var2.minX()), gz(var2.minZ()), gx(var2.maxX()), gz(var2.maxZ()), 1.4F, var23);

         for (KpkCapture.Spot var24 : var2.spots()) {
            float var7 = gx(var24.minX());
            float var25 = gx(var24.maxX());
            float var26 = gz(var24.minZ());
            float var27 = gz(var24.maxZ());
            float var28 = (var7 + var25) / 2.0F;
            float var30 = (var26 + var27) / 2.0F;
            float var32 = (var25 - var7) / 2.0F;
            if (!(var32 < 7.0F) && !(var28 * var28 + var30 * var30 > (var1 + var32) * (var1 + var32))) {
               int var34 = side(var24.owner());
               if (!var24.circle()) {
                  rect(var0, TURN, var7, var26, var25, var27, tint(var34, 60));
                  frame(var0, TURN, var7, var26, var25, var27, 1.0F, var34);
               } else {
                  byte var35 = 40;

                  for (int var36 = 0; var36 < var35; var36++) {
                     float var37 = (float) (Math.PI * 2) * var36 / var35;
                     float var38 = (float) (Math.PI * 2) * (var36 + 1) / var35;
                     float var19 = Mth.cos(var37);
                     float var20 = Mth.sin(var37);
                     float var21 = Mth.cos(var38);
                     float var22 = Mth.sin(var38);
                     vertex(var0, TURN, var28, var30, tint(var34, 60));
                     vertex(var0, TURN, var28 + var19 * var32, var30 + var20 * var32, tint(var34, 60));
                     vertex(var0, TURN, var28 + var21 * var32, var30 + var22 * var32, tint(var34, 60));
                     line(var0, var28 + var19 * var32, var30 + var20 * var32, var28 + var21 * var32, var30 + var22 * var32, 1.0F, var34);
                  }
               }
            }
         }
      }
   }

   private static boolean at(double var0, double var2, int var4) {
      float var5 = gx(var0);
      float var6 = gz(var2);
      float var7 = size / 2.0F - var4;
      float var8 = var5 * cos - var6 * sin;
      float var9 = var5 * sin + var6 * cos;
      float var10 = (float)Math.sqrt(var8 * var8 + var9 * var9);
      boolean var11 = var10 > var7;
      if (var11) {
         var8 *= var7 / var10;
         var9 *= var7 / var10;
      }

      spotX = 8.0F + size / 2.0F + var8;
      spotY = 8.0F + size / 2.0F + var9;
      return var11;
   }

   private static void picture(GuiGraphics var0, Minecraft var1, float var2, MapSettings var3, boolean var4, MinimapHud.Route var5) {
      Matrix4f var6 = var0.pose().last().pose();
      MinimapHud.Rim var7 = MinimapHud.Rim.of(size);
      float var8 = 8.0F + size / 2.0F;
      RenderSystem.disableBlend();
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, ground.getColorTextureId());
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      float var10 = size;

      for (byte var11 = 0; var11 < var7.disc.length; var11 += 3) {
         int var12 = var7.disc[var11];
         int var13 = var7.disc[var11 + 1];
         int var14 = var7.disc[var11 + 2];
         quad(var9, var6, 8 + var13, 8 + var12, 8 + var14, 8 + var12 + 1, var13 / var10, 1.0F - var12 / var10, var14 / var10, 1.0F - (var12 + 1) / var10);
      }

      end(var9);
      RenderSystem.enableBlend();
      letters.clear();
      if (var4) {
         sheet = icons();
         sheetPose = var6;
         icons(var1, var2, var5);
         MapIcons.put(sheet, var6, MapIcons.arrow(0.0F, true), var8, var8, 1.0F, unit, -1);
         end(sheet);
         sheet = null;
      }

      var9 = colours();

      for (MinimapHud.Letter var25 : letters) {
         if (!(var25.held <= 0.0F)) {
            rect(var9, var6, var25.x - 7.0F, var25.y + 8.0F, var25.x + 7.0F, var25.y + 11.0F, -351335157);
            rect(var9, var6, var25.x - 6.0F, var25.y + 9.0F, var25.x - 6.0F + 12.0F * var25.held, var25.y + 10.0F, var25.color);
         }
      }

      for (byte var21 = 0; var21 < var7.light.length; var21 += 3) {
         rect(var9, var6, 8 + var7.light[var21 + 1], 8 + var7.light[var21], 8 + var7.light[var21 + 2], 8 + var7.light[var21] + 1, -3094857);
      }

      for (byte var22 = 0; var22 < var7.dark.length; var22 += 3) {
         rect(var9, var6, 8 + var7.dark[var22 + 1], 8 + var7.dark[var22], 8 + var7.dark[var22 + 2], 8 + var7.dark[var22] + 1, -351335157);
      }

      for (int var23 = 0; var23 < 4; var23++) {
         float var26 = BattleHud.width(WINDS[var23]) / 2.0F + 2.0F;
         float var28 = windX(var23, var8);
         float var30 = windY(var23, var8);
         rect(var9, var6, var28 - var26, var30 - 5.5F, var28 + var26, var30 + 5.5F, -15790837);
      }

      String[] var24 = plate(var4, var5, size);
      NavGuide.Word var27 = var24 != null && var5 != null ? NavGuide.word() : null;
      float var29 = 8 + size + 5;
      float var31 = plateWidth(size) / 2.0F;
      float var15 = var27 == null ? 13.0F : 26.0F;
      float var16 = var29 + var15 - 13.0F;
      if (var24 != null) {
         rect(var9, var6, var8 - var31 + 1.0F, var29, var8 + var31 - 1.0F, var29 + var15, -1274082037);
         rect(var9, var6, var8 - var31, var29 + 1.0F, var8 - var31 + 1.0F, var29 + var15 - 1.0F, -1274082037);
         rect(var9, var6, var8 + var31 - 1.0F, var29 + 1.0F, var8 + var31, var29 + var15 - 1.0F, -1274082037);
         if (var27 != null) {
            sign(var9, var6, var27.sign(), Math.round(var8 - var31) + 5, var29 + 2.0F, -1);
         }
      }

      end(var9);

      for (MinimapHud.Letter var18 : letters) {
         BattleHud.centered(var0, var18.text, var18.x, var18.y - 3.5F, -1, false);
      }

      for (int var32 = 0; var32 < 4; var32++) {
         BattleHud.centered(var0, WINDS[var32], windX(var32, var8), windY(var32, var8) - 3.5F, var32 == 0 ? -46532 : -1, false);
      }

      if (var24 != null) {
         BattleHud.text(var0, var24[0], var24[1].isEmpty() ? var8 - BattleHud.width(var24[0]) / 2.0F : var8 - var31 + 5.0F, var16 + 3.0F, -1, true);
         BattleHud.text(var0, var24[1], var8 + var31 - 5.0F - BattleHud.width(var24[1]), var16 + 3.0F, -670639, true);
         if (var27 != null) {
            String var33 = var27.in() < 0.0 ? "" : distance(var27.in());
            float var34 = Math.round(var8 - var31) + 18;
            BattleHud.text(var0, var33, var34, var29 + 3.0F, -670639, true);
            if (!var33.isEmpty()) {
               var34 += BattleHud.width(var33) + 4;
            }

            BattleHud.text(var0, BattleHud.fit(var27.text(), Math.round(var8 + var31 - 5.0F - var34)), var34, var29 + 3.0F, -1, true);
         }
      }

      RenderSystem.enableBlend();
   }

   private static void sign(BufferBuilder var0, Matrix4f var1, int var2, float var3, float var4, int var5) {
      boolean var6 = var2 > 4 && var2 < 8;
      String[] var7 = SIGNS[var2 == 8 ? 5 : (var6 ? 8 - var2 : var2)];

      for (int var8 = 0; var8 < 2; var8++) {
         for (int var9 = 0; var9 < 9; var9++) {
            for (int var10 = 0; var10 < 9; var10++) {
               if (var7[var9].charAt(var6 ? 8 - var10 : var10) == '#') {
                  float var11 = var8 == 0 ? 1.0F : 0.0F;
                  rect(
                     var0,
                     var1,
                     var3 + var10 + var11,
                     var4 + var9 + var11,
                     var3 + var10 + 1.0F + var11,
                     var4 + var9 + 1.0F + var11,
                     var8 == 0 ? -1073741824 : var5
                  );
               }
            }
         }
      }
   }

   private static float windX(int var0, float var1) {
      return snap(var1 + Mth.sin((var0 * 90 - heading) * (float) (Math.PI / 180.0)) * (size / 2.0F - 1.0F));
   }

   private static float windY(int var0, float var1) {
      return snap(var1 - Mth.cos((var0 * 90 - heading) * (float) (Math.PI / 180.0)) * (size / 2.0F - 1.0F));
   }

   private static float snap(float var0) {
      return (float)Math.round(var0 * unit) / unit;
   }

   private static int plateWidth(int var0) {
      return var0 + 16;
   }

   private static String[] plate(boolean var0, MinimapHud.Route var1, int var2) {
      if (!var0) {
         return new String[]{MapStore.state() == MapStore.State.FAILED ? "Нет карты" : "Карта...", ""};
      } else {
         String var3;
         String var4;
         if (var1 != null) {
            var3 = var1.label().isEmpty() ? "Метка" : BattleHud.sentence(var1.label());
            var4 = distance(var1.dist());
         } else {
            KpkCapture.State var5 = KpkCapture.state();
            if (!var5.active() || var5.contains(px, pz)) {
               return null;
            }

            var3 = "Бой " + var5.cell();
            var4 = distance(Math.hypot(Mth.clamp(px, var5.minX(), var5.maxX()) - px, Mth.clamp(pz, var5.minZ(), var5.maxZ()) - pz));
         }

         return new String[]{BattleHud.fit(var3, plateWidth(var2) - 14 - BattleHud.width(var4)), var4};
      }
   }

   private static String distance(double var0) {
      long var2 = var0 < 100.0 ? Math.round(var0 / 5.0) * 5L : Math.round(var0 / 10.0) * 10L;
      return var2 >= 1000L ? String.format(Locale.ROOT, "%.1f км", var2 / 1000.0) : var2 + " м";
   }

   private static void icon(int var0, int var1) {
      MapIcons.put(sheet, sheetPose, var0, spotX, spotY, 1.0F, unit, var1);
   }

   private static void icons(Minecraft var0, float var1, MinimapHud.Route var2) {
      long var3 = System.currentTimeMillis();
      String var5 = dimension();

      for (MapBase var7 : FLPVClientData.visibleBases()) {
         if (!at((var7.minX() + var7.maxX()) / 2.0, (var7.minZ() + var7.maxZ()) / 2.0, 8)) {
            icon(24, var7.team() == MapBase.Team.RED ? -1947074 : -11233568);
         }
      }

      for (KpkMapZones.Entry var13 : KpkMapZones.entries()) {
         if ((var13.dim().isEmpty() || var13.dim().equals(var5)) && !at((var13.minX() + var13.maxX()) / 2.0, (var13.minZ() + var13.maxZ()) / 2.0, 8)) {
            int var8 = NavPlaces.mine(var13);
            icon(MapIcons.zone(var13.kind()), var8 > 0 ? -9391366 : (var8 < 0 ? -1715551030 : -1));
         }
      }

      KpkCapture.State var12 = KpkCapture.state();
      if (var12.active()) {
         boolean var14 = var12.contains(px, pz);

         for (KpkCapture.Spot var9 : var12.spots()) {
            if (!at((var9.minX() + var9.maxX()) / 2.0, (var9.minZ() + var9.maxZ()) / 2.0, 10) || var14) {
               icon(28, side(var9.owner()));
               float var10 = Math.abs(var9.ctl()) / 100.0F;
               letters.add(new MinimapHud.Letter(snap(spotX), snap(spotY), var9.badge(), var10 < 1.0F ? var10 : 0.0F, side(var9.ctl() > 0 ? 2 : 1)));
            }
         }

         if (!var14 && at(Mth.clamp(px, var12.minX(), var12.maxX()), Mth.clamp(pz, var12.minZ(), var12.maxZ()), 13)) {
            icon(27, MapIcons.blink(-670639, var3, 1200));
         }
      }

      for (SupplierState.Mark var27 : SupplierState.marks()) {
         if (!at(var27.x(), var27.z(), 8)) {
            icon(7, var27.kind() == 1 ? MapIcons.blink(-1947074, var3, 800) : (var27.kind() == 2 ? -4274998 : -11233568));
         }
      }

      for (VehiclesApp.Row var28 : VehiclesApp.rows()) {
         if (var28.status() == 1 && var28.located() && var28.occ() != 2 && var5.equals(var28.dim())) {
            at(var28.x(), var28.z(), 13);
            icon(MapIcons.vehicle(var28.registry()), var28.occ() == 1 ? -11233568 : -1);
         }
      }

      for (FLPVUgonkaClient.Mark var29 : FLPVUgonkaClient.marks()) {
         at(var29.x(), var29.z(), 13);
         icon(2, MapIcons.blink(var29.kind() == 1 ? -1947074 : -1007568, var3, 500));
      }

      for (ConvoyMarksClient.Mark var30 : ConvoyMarksClient.marks()) {
         at(var30.x(), var30.z(), 13);
         icon(3, MapIcons.blink(var30.side() == 0 ? -11233568 : -1947074, var3, 1000));
      }

      for (MapMarker var31 : FLPVClientData.markers()) {
         if (var31.type() != MapMarkerType.LABEL && !at(var31.x(), var31.z(), 7)) {
            int var37 = MapIcons.colorOf(var31.type());
            icon(
               MapIcons.of(var31.type()),
               BattleHud.fade(var31.type() == MapMarkerType.CRATE_HACK ? MapIcons.blink(var37, var3, 400) : var37, var31.getAlpha(var3))
            );
         }
      }

      for (MapMarkers.Marker var32 : MapMarkers.all()) {
         if ((var2 == null || !(Math.abs(var2.x() - var32.x()) + Math.abs(var2.z() - var32.z()) < 1.0)) && !at(var32.x(), var32.z(), 7)) {
            switch (var32.type()) {
               case VEHICLE:
                  icon(MapIcons.vehicle(var32.label()), BattleHud.fade(-670639, var32.alpha(var3)));
                  break;
               case DANGER:
                  icon(9, BattleHud.fade(-1007568, var32.alpha(var3)));
                  break;
               default:
                  pin(BattleHud.fade(-670639, var32.alpha(var3)));
            }
         }
      }

      for (PvdClient.Contact var33 : PvdClient.contacts()) {
         if (!at(var33.x(), var33.z(), 7)) {
            icon(var33.flies() ? 9 : MapIcons.vehicle(var33.what()), BattleHud.fade(-1947074, var33.alpha(var3)));
         }
      }

      for (FLPVClientData.Ping var34 : FLPVClientData.getActivePings()) {
         at(var34.x, var34.z, 13);
         icon(31, BattleHud.fade(MapIcons.blink(-670639, var3, 500), (float)(var34.expiresAt - var3) / 2000.0F));
      }

      for (FLPVFactoryOrdersSyncS2CPacket.View var35 : FLPVEconomyClient.own()) {
         if (FLPVEconomyClient.ownLine(var35) != null) {
            at(var35.x(), var35.z(), 13);
            icon(WorldMarks.own(var35), -670639);
         }
      }

      for (KpkWeedRoute.Point var36 : KpkWeedRoute.points()) {
         if (!at(var36.x(), var36.z(), 7)) {
            pin(var36.done() ? -4274998 : -8468384);
         }
      }

      PathMark.Place var25 = PathMark.place();
      if (var25 != null
         && (var2 == null || Math.abs(var2.x() - var25.x()) + Math.abs(var2.z() - var25.z()) >= 1.0)
         && Math.hypot(var25.x() - px, var25.z() - pz) > 3.0) {
         at(var25.x(), var25.z(), 13);
         pin(-670639);
      }

      if (var2 != null) {
         at(var2.x(), var2.z(), 13);
         if (var2.vehicle()) {
            icon(MapIcons.vehicle(var2.label()), -670639);
         } else {
            pin(-670639);
         }
      }

      allies(var0, var1);
   }

   private static void pin(int var0) {
      spotY -= 5.0F;
      icon(10, var0);
   }

   private static void allies(Minecraft var0, float var1) {
      boolean var2 = var0.player.hasPermissions(2) || FLPVClientData.isOperatorId(var0.player.getUUID());

      for (AbstractClientPlayer var4 : var0.level.players()) {
         if (var4 != var0.player
            && !var4.isSpectator()
            && var4.isAlive()
            && (var2 || !var4.isInvisibleTo(var0.player))
            && !at(Mth.lerp(var1, var4.xo, var4.getX()), Mth.lerp(var1, var4.zo, var4.getZ()), 5)) {
            int var6 = UnitColors.close(var4.getUUID());
            int var5;
            if (var2) {
               FLPVTeam var7 = FLPVClientData.teamOfPlayer(var4);
               var5 = OrgTags.isPmc(var4.getUUID()) ? -3880754 : (var7 == FLPVTeam.RED ? -1947074 : (var7 == FLPVTeam.BLUE ? -11233568 : -4274998));
               if (var6 != 0 && FLPVClientData.relationOf(var4) == 1) {
                  var5 = var6;
               }
            } else {
               if (FLPVClientData.relationOf(var4) != 1) {
                  continue;
               }

               var5 = UnitColors.ofPlayer(var4.getUUID(), -9391366);
            }

            if (ClientDownedState.isDowned(var4.getId())) {
               icon(11, -43446);
            } else {
               icon(MapIcons.arrow(Mth.rotLerp(var1, var4.yRotO, var4.getYRot()) + 180.0F - heading, false), var5);
            }
         }
      }

      far(var0, var1);
   }

   private static void far(Minecraft var0, float var1) {
      int var2 = var0.level.dimension().location().hashCode();

      for (AllyPositionsS2CPacket.Entry var4 : AllyMap.entries()) {
         int var5 = var4.dim() == var2 ? UnitColors.close(var4.id()) : 0;
         if (var5 != 0) {
            Player var6 = var0.level.getPlayerByUUID(var4.id());
            double var7 = var6 == null ? var4.x() + 0.5 : Mth.lerp(var1, var6.xo, var6.getX());
            double var9 = var6 == null ? var4.z() + 0.5 : Mth.lerp(var1, var6.zo, var6.getZ());
            boolean var11 = at(var7, var9, 5);
            if ((var11 || var6 == null) && (var5 != -13638029 || !(Math.hypot(var7 - px, var9 - pz) > 400.0))) {
               if (var11) {
                  at(var7, var9, 13);
               }

               icon(
                  MapIcons.arrow((var6 == null ? var4.yaw() : Mth.rotLerp(var1, var6.yRotO, var6.getYRot())) + 180.0F - heading, false),
                  BattleHud.fade(var5, var11 ? 0.75F : 1.0F)
               );
            }
         }
      }
   }

   private static MinimapHud.Route route() {
      NavGuide.Goal var0 = NavGuide.goal();
      return var0 == null ? null : new MinimapHud.Route(var0.label(), var0.x(), var0.z(), var0.vehicle(), NavGuide.left(px, pz));
   }

   private static void way(BufferBuilder var0, NavNet.Way var1, float var2) {
      double var3 = NavGuide.along();
      int var5 = 1;
      int var6 = var1.corners();

      while (var5 < var6 - 1 && var1.along[var5] <= var3) {
         var5++;
      }

      for (int var7 = 0; var7 < 2; var7++) {
         float var8 = var7 == 0 ? 3.4F : 1.8F;
         float var9 = 0.0F;
         float var10 = 0.0F;
         int var11 = var7 == 0 ? -535688676 : -5082896;
         double var12 = var3;

         for (int var14 = var5; var14 < var6; var14++) {
            float var15 = var9;
            float var16 = var10;
            float var17 = gx(var1.at[var14 * 2]);
            float var18 = gz(var1.at[var14 * 2 + 1]);
            double var19 = var12;
            var9 = var17;
            var10 = var18;
            var12 = var1.along[var14];
            if (!(Math.min(var15, var17) > var2) && !(Math.max(var15, var17) < -var2) && !(Math.min(var16, var18) > var2) && !(Math.max(var16, var18) < -var2)) {
               byte var21 = var1.ground[var14 - 1];
               if (var21 != 1 && var21 != 2 && var21 != 3) {
                  dashes(var0, var15, var16, var17, var18, (float)(var19 * scale), var8, var11, var7, var2);
               } else {
                  float var22 = Math.max(0.001F, Mth.sqrt((var17 - var15) * (var17 - var15) + (var18 - var16) * (var18 - var16)));
                  float var23 = var8 * 0.3F / var22;
                  line(
                     var0,
                     var15 - (var17 - var15) * var23,
                     var16 - (var18 - var16) * var23,
                     var17 + (var17 - var15) * var23,
                     var18 + (var18 - var16) * var23,
                     var8,
                     var11
                  );
               }
            }
         }
      }
   }

   private static void dashes(BufferBuilder var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, float var9) {
      float var10 = Mth.sqrt((var3 - var1) * (var3 - var1) + (var4 - var2) * (var4 - var2));
      float var11 = 8.0F;
      float var12 = var8 == 0 ? 0.8F : 0.0F;
      if (!(var10 < 0.001F)) {
         float var13 = (var3 - var1) / var10;
         float var14 = (var4 - var2) / var10;

         for (float var15 = -(var5 % var11); var15 < var10; var15 += var11) {
            float var16 = Math.max(0.0F, var15) - var12;
            float var17 = Math.min(var10, var15 + 5.0F) + var12;
            float var18 = var1 + var13 * var16;
            float var19 = var2 + var14 * var16;
            if (!(var17 <= 0.0F) && !(var15 + 5.0F <= 0.0F) && !(var18 * var18 + var19 * var19 > (var9 + 8.0F) * (var9 + 8.0F))) {
               line(var0, var18, var19, var1 + var13 * var17, var2 + var14 * var17, var6, var7);
            }
         }
      }
   }

   private static String dimension() {
      ClientLevel var0 = Minecraft.getInstance().level;
      return var0 == null ? "" : var0.dimension().location().toString();
   }

   private static int side(int var0) {
      return var0 == 1 ? -11233568 : (var0 == 2 ? -1947074 : -4274998);
   }

   private static int tint(int var0, int var1) {
      return var1 << 24 | var0 & 16777215;
   }

   private static void blend() {
      RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
   }

   private static BufferBuilder colours() {
      blend();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var0 = Tesselator.getInstance().getBuilder();
      var0.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      return var0;
   }

   private static BufferBuilder icons() {
      blend();
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, MapIcons.SHEET);
      BufferBuilder var0 = Tesselator.getInstance().getBuilder();
      var0.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      return var0;
   }

   private static void end(BufferBuilder var0) {
      drawCalls++;
      BufferUploader.drawWithShader(var0.end());
   }

   private static void quad(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      var0.vertex(var1, var2, var5, 0.0F).uv(var6, var9).endVertex();
      var0.vertex(var1, var4, var5, 0.0F).uv(var8, var9).endVertex();
      var0.vertex(var1, var4, var3, 0.0F).uv(var8, var7).endVertex();
      var0.vertex(var1, var2, var3, 0.0F).uv(var6, var7).endVertex();
   }

   private static void vertex(BufferBuilder var0, Matrix4f var1, float var2, float var3, int var4) {
      var0.vertex(var1, var2, var3, 0.0F).color(var4 >> 16 & 0xFF, var4 >> 8 & 0xFF, var4 & 0xFF, var4 >>> 24).endVertex();
   }

   private static void rect(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var4 <= var2) && !(var5 <= var3)) {
         vertex(var0, var1, var2, var5, var6);
         vertex(var0, var1, var4, var5, var6);
         vertex(var0, var1, var4, var3, var6);
         vertex(var0, var1, var2, var5, var6);
         vertex(var0, var1, var4, var3, var6);
         vertex(var0, var1, var2, var3, var6);
      }
   }

   private static void frame(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      rect(var0, var1, var2, var3, var4, var3 + var6, var7);
      rect(var0, var1, var2, var5 - var6, var4, var5, var7);
      rect(var0, var1, var2, var3 + var6, var2 + var6, var5 - var6, var7);
      rect(var0, var1, var4 - var6, var3 + var6, var4, var5 - var6, var7);
   }

   private static void line(BufferBuilder var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
      if (!(var9 < 1.0E-4F)) {
         float var10 = -var8 / var9 * var5 / 2.0F;
         float var11 = var7 / var9 * var5 / 2.0F;
         vertex(var0, TURN, var1 + var10, var2 + var11, var6);
         vertex(var0, TURN, var3 + var10, var4 + var11, var6);
         vertex(var0, TURN, var3 - var10, var4 - var11, var6);
         vertex(var0, TURN, var1 + var10, var2 + var11, var6);
         vertex(var0, TURN, var3 - var10, var4 - var11, var6);
         vertex(var0, TURN, var1 - var10, var2 - var11, var6);
      }
   }

   private record Letter(float x, float y, String text, float held, int color) {
   }

   private record Rim(int n, int[] disc, int[] light, int[] dark) {
      private static MinimapHud.Rim last;

      static MinimapHud.Rim of(int var0) {
         if (last == null || last.n != var0) {
            last = new MinimapHud.Rim(
               var0,
               runs(var0, 0.0F, var0 / 2.0F - 2.0F),
               runs(var0, var0 / 2.0F - 2.0F, var0 / 2.0F - 1.0F),
               runs(var0, var0 / 2.0F - 1.0F, var0 / 2.0F + 1.0F)
            );
         }

         return last;
      }

      private static int[] runs(int var0, float var1, float var2) {
         Builder var3 = IntStream.builder();

         for (int var4 = -2; var4 < var0 + 2; var4++) {
            int var5 = Integer.MIN_VALUE;

            for (int var6 = -2; var6 <= var0 + 2; var6++) {
               double var7 = Math.hypot(var6 + 0.5 - var0 / 2.0, var4 + 0.5 - var0 / 2.0);
               boolean var9 = var6 < var0 + 2 && var7 <= var2 && (var1 <= 0.0F || var7 > var1);
               if (var9 && var5 == Integer.MIN_VALUE) {
                  var5 = var6;
               }

               if (!var9 && var5 != Integer.MIN_VALUE) {
                  var3.add(var4).add(var5).add(var6);
                  var5 = Integer.MIN_VALUE;
               }
            }
         }

         return var3.build().toArray();
      }
   }

   private record Route(String label, double x, double z, boolean vehicle, double dist) {
   }
}
