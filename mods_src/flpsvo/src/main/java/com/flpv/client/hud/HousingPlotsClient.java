package com.flpv.client.hud;

import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.FLPVWorldProjection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class HousingPlotsClient {
   private static final double RANGE = 40.0;
   private static final int MAX_NEAR = 12;
   private static final float SIZE = 4.6F;
   private static final int YELLOW = -998837;
   private static final int GREEN = -11870106;
   private static final int TEXT = -856342;
   private static final int MUTED = -4673366;
   private static final int RED = -1096636;
   private static volatile List<HousingPlotsClient.Area> areas = List.of();
   private static volatile List<HousingPlotsClient.Plot> plots = List.of();
   private static volatile Map<String, Map<Long, HousingPlotsClient.Plot>> byDim = Map.of();
   private static volatile int dayPrice;
   private static final HousingPlotsClient.Plot[] NEAR = new HousingPlotsClient.Plot[12];
   private static int nearCount;
   private static long nearAt;

   private HousingPlotsClient() {
   }

   public static List<HousingPlotsClient.Area> areas() {
      return areas;
   }

   public static List<HousingPlotsClient.Plot> plots() {
      return plots;
   }

   public static Map<Long, HousingPlotsClient.Plot> of(String var0) {
      return byDim.getOrDefault(var0, Map.of());
   }

   public static void receive(FriendlyByteBuf var0) {
      ArrayList var1 = new ArrayList();
      ArrayList var2 = new ArrayList();
      HashMap var3 = new HashMap();
      int var4 = var0.readVarInt();

      for (int var5 = 0; var5 < var4; var5++) {
         String var6 = var0.readUtf(96);
         String var7 = var0.readUtf(48);
         byte var8 = var0.readByte();
         int var9 = var0.readVarInt();
         int var10 = var0.readVarInt();
         int var11 = var0.readVarInt();
         int var12 = var0.readVarInt();
         var1.add(new HousingPlotsClient.Area(var6, var7, var8, var9, var10, var11, var12));
         Map<Long, HousingPlotsClient.Plot> var13 = ((Map<String, Map<Long, HousingPlotsClient.Plot>>)var3).computeIfAbsent(var6, var0x -> new HashMap<>());
         int var14 = var0.readVarInt();
         if (var14 > 0) {
            for (int var28 = 0; var28 < var14; var28++) {
               add(var13, var2, new HousingPlotsClient.Plot(var6, var0.readVarInt(), var0.readVarInt(), var28 + 1, var8));
            }
         } else {
            int var15 = var11 - var9 + 1;
            int var16 = 0;

            for (int var17 = var10; var17 <= var12 && var16 < 4096; var17++) {
               for (int var18 = var9; var18 <= var11 && var16 < 4096; var16++) {
                  add(var13, var2, new HousingPlotsClient.Plot(var6, var18, var17, (var17 - var10) * var15 + (var18 - var9) + 1, var8));
                  var18++;
               }
            }
         }
      }

      int var19 = var0.readVarInt();
      long var20 = System.currentTimeMillis();

      for (int var21 = 0; var21 < var19; var21++) {
         String var22 = var0.readUtf(96);
         int var23 = var0.readVarInt();
         int var24 = var0.readVarInt();
         String var25 = var0.readUtf(32);
         UUID var26 = var0.readUUID();
         long var27 = var0.readVarLong();
         Map<Long, HousingPlotsClient.Plot> var29 = ((Map<String, Map<Long, HousingPlotsClient.Plot>>)var3).computeIfAbsent(var22, var0x -> new HashMap<>());
         HousingPlotsClient.Plot var30 = (HousingPlotsClient.Plot)var29.get(ChunkPos.asLong(var23, var24));
         if (var30 == null) {
            var30 = new HousingPlotsClient.Plot(var22, var23, var24, 0, 0);
            add(var29, var2, var30);
         }

         var30.owner = var25;
         var30.ownerId = var26;
         var30.until = var20 + var27 * 1000L;
      }

      dayPrice = var0.isReadable() ? var0.readVarInt() : 0;
      areas = List.copyOf(var1);
      plots = List.copyOf(var2);
      byDim = var3;
      nearAt = 0L;
   }

   private static void add(Map<Long, HousingPlotsClient.Plot> var0, List<HousingPlotsClient.Plot> var1, HousingPlotsClient.Plot var2) {
      if (var0.putIfAbsent(ChunkPos.asLong(var2.cx, var2.cz), var2) == null) {
         var1.add(var2);
      }
   }

   public static String left(long var0) {
      long var2 = Math.max(0L, var0) / 60000L;
      if (var2 >= 1440L) {
         return var2 / 1440L + " дн. " + var2 / 60L % 24L + " ч";
      } else {
         return var2 >= 60L ? var2 / 60L + " ч " + var2 % 60L + " мин" : Math.max(1L, var2) + " мин";
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      areas = List.of();
      plots = List.of();
      byDim = Map.of();
      nearCount = 0;
   }

   @SubscribeEvent
   public static void onHud(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && !var1.options.hideGui && var1.screen == null && !plots.isEmpty() && !FLPVTab.open()) {
         long var2 = System.currentTimeMillis();
         if (var2 - nearAt > 250L) {
            nearAt = var2;
            refreshNear(var1, var2);
         }

         if (nearCount != 0) {
            GuiGraphics var4 = var0.getGuiGraphics();
            int var5 = var1.getWindow().getGuiScaledWidth();
            int var6 = var1.getWindow().getGuiScaledHeight();
            double var7 = var1.getWindow().getGuiScale();
            float var9 = Math.max(2.0F, (float)Math.round(var1.getWindow().getHeight() / 440.0F));

            for (int var10 = nearCount - 1; var10 >= 0; var10--) {
               HousingPlotsClient.Plot var11 = NEAR[var10];
               Vec3 var12 = FLPVWorldProjection.project(new Vec3(var11.cx * 16 + 8.0, var11.y, var11.cz * 16 + 8.0), var5, var6);
               if (var12 != null) {
                  float var13 = (float)Math.max(0.35, Math.min(1.0, (40.0 - var11.dist) / 12.0));
                  plate(var4, var7, var9, var12.x, var12.y, var11, var13);
               }
            }
         }
      }
   }

   private static void refreshNear(Minecraft var0, long var1) {
      nearCount = 0;
      Map var3 = byDim.get(var0.level.dimension().location().toString());
      if (var3 != null && !var3.isEmpty()) {
         Vec3 var4 = var0.player.getEyePosition();
         int var5 = var0.player.chunkPosition().x;
         int var6 = var0.player.chunkPosition().z;
         int var7 = (int)Math.ceil(2.5);

         for (int var8 = -var7; var8 <= var7; var8++) {
            for (int var9 = -var7; var9 <= var7; var9++) {
               HousingPlotsClient.Plot var10 = (HousingPlotsClient.Plot)var3.get(ChunkPos.asLong(var5 + var8, var6 + var9));
               if (var10 != null) {
                  double var11 = var10.cx * 16 + 8.0 - var4.x;
                  double var13 = var10.cz * 16 + 8.0 - var4.z;
                  double var15 = Math.sqrt(var11 * var11 + var13 * var13);
                  if (!(var15 > 40.0)) {
                     var10.dist = var15;
                     if (nearCount < 12) {
                        NEAR[nearCount++] = var10;
                     } else {
                        if (!(var15 < NEAR[11].dist)) {
                           continue;
                        }

                        NEAR[11] = var10;
                     }

                     for (int var17 = nearCount - 1; var17 > 0 && NEAR[var17 - 1].dist > NEAR[var17].dist; var17--) {
                        HousingPlotsClient.Plot var18 = NEAR[var17 - 1];
                        NEAR[var17 - 1] = NEAR[var17];
                        NEAR[var17] = var18;
                     }
                  }
               }
            }
         }

         int var19 = var0.level.getMinBuildHeight();

         for (int var20 = 0; var20 < nearCount; var20++) {
            HousingPlotsClient.Plot var21 = NEAR[var20];
            int var22 = var0.level.getHeight(Types.MOTION_BLOCKING, var21.cx * 16 + 8, var21.cz * 16 + 8);
            var21.y = var22 <= var19 ? var4.y + 3.0 : Math.min(var22 + 2.0, var4.y + 6.0);
            if (var1 - var21.builtAt > 5000L || var21.l1 == null) {
               build(var21, var1);
            }
         }
      }
   }

   private static void build(HousingPlotsClient.Plot var0, long var1) {
      var0.builtAt = var1;
      boolean var3 = var0.mine();
      long var4 = var0.until - var1;
      var0.l3 = null;
      if (var3) {
         var0.l1 = "ВАШ УЧАСТОК " + var0.numText;
         var0.c1 = -998837;
         var0.l2 = var4 > 0L ? "осталось " + left(var4) : "срок истёк — продлите у управляющего";
         var0.c2 = var4 > 0L ? -856342 : -1096636;
      } else if (var0.rented()) {
         var0.l1 = "УЧАСТОК " + var0.numText;
         var0.c1 = -856342;
         var0.l2 = var0.owner;
         var0.c2 = -4673366;
         var0.l3 = var4 > 0L ? "осталось " + left(var4) : "срок аренды истёк";
         var0.c3 = var4 > 0L ? -4673366 : -1096636;
      } else {
         var0.l1 = "УЧАСТОК " + var0.numText;
         var0.c1 = -856342;
         var0.l2 = "СВОБОДНЫЙ";
         var0.c2 = -11870106;
         if (dayPrice > 0) {
            var0.l3 = "аренда " + dayPrice + " $ в день";
            var0.c3 = -4673366;
         }
      }

      var0.l1 = var0.l1.trim();
   }

   private static void plate(GuiGraphics var0, double var1, float var3, double var4, double var6, HousingPlotsClient.Plot var8, float var9) {
      FLPVPixelCanvas var10 = FLPVPixelCanvas.anchored(var0, 0, 0, 1, 1, var3);
      float var11 = Math.max(var10.textWidth(var8.l1, 4.6F), Math.max(var10.textWidth(var8.l2, 4.0F), var8.l3 == null ? 0.0F : var10.textWidth(var8.l3, 4.0F)))
         + 8.0F;
      float var12 = 6.1F;
      float var13 = var12 * (var8.l3 == null ? 2 : 3) + 3.0F;
      int var14 = Math.round(var11 * var3);
      int var15 = Math.round(var13 * var3);
      FLPVPixelCanvas var16 = FLPVPixelCanvas.anchored(
         var0, Math.round((float)(var4 * var1) - var14 / 2.0F), Math.round((float)(var6 * var1) - var15), Math.round(var11), Math.round(var13), var3
      );
      var16.alpha = var9;
      var16.begin();

      try {
         var16.rect(0.0F, 0.0F, var11, var13 - 0.5F, -1609626100);
         var16.rect(0.0F, var13 - 0.5F, var11, 0.5F, var8.c1);
         var16.text(var8.l1, 0.0F, 1.0F, var11, var12, FLPVPixelCanvas.Align.CENTER, 4.6F, var8.c1);
         var16.text(var8.l2, 0.0F, 1.0F + var12, var11, var12, FLPVPixelCanvas.Align.CENTER, 4.0F, var8.c2);
         if (var8.l3 != null) {
            var16.text(var8.l3, 0.0F, 1.0F + var12 * 2.0F, var11, var12, FLPVPixelCanvas.Align.CENTER, 4.0F, var8.c3);
         }
      } finally {
         var16.end();
      }
   }

   public record Area(String dim, String name, int side, int minCx, int minCz, int maxCx, int maxCz) {
   }

   public static final class Plot {
      public final String dim;
      public final int cx;
      public final int cz;
      public final int number;
      public final int side;
      public final String numText;
      public String owner = "";
      public UUID ownerId;
      public long until;
      String l1;
      String l2;
      String l3;
      int c1;
      int c2;
      int c3;
      long builtAt;
      double y;
      double dist;

      Plot(String var1, int var2, int var3, int var4, int var5) {
         this.dim = var1;
         this.cx = var2;
         this.cz = var3;
         this.number = var4;
         this.side = var5;
         this.numText = var4 > 0 ? "#" + var4 : "";
      }

      public boolean rented() {
         return this.ownerId != null;
      }

      public boolean mine() {
         LocalPlayer var1 = Minecraft.getInstance().player;
         return this.ownerId != null && var1 != null && this.ownerId.equals(var1.getUUID());
      }
   }
}
