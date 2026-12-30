package com.flpv.client.pvd;

import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.CockpitHud;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.render.BuildStructureRenderer;
import com.flpv.client.render.BuildStructureWireframeRenderer;
import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionGeometry;
import com.flpv.pvd.PvdBase;
import com.flpv.pvd.PvdGround;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class PvdPlacing {
   private static final String[][] KEYS = new String[][]{{"ЛКМ", "Поставить"}, {"R", "Повернуть"}, {"ПКМ", "Убрать схему"}};
   private static PvdBase.Kind kind;
   private static double px;
   private static double pz;
   private static double x;
   private static double y;
   private static double z;
   private static float range;
   private static int quarter;
   private static boolean seen;
   private static String why;

   private PvdPlacing() {
   }

   public static void start(PvdBase.Kind var0, double var1, double var3, float var5) {
      Minecraft var6 = Minecraft.getInstance();
      if (var6.player != null) {
         kind = var0;
         px = var1;
         pz = var3;
         range = var5;
         quarter = Math.floorMod(-Math.round(var6.player.getYRot() / 90.0F), 4);
         seen = false;
         why = null;
      }
   }

   public static boolean active() {
      return kind != null;
   }

   public static void stop() {
      kind = null;
   }

   @SubscribeEvent
   public static void onPlacingTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && kind != null) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null
            && var1.level != null
            && var1.player.isAlive()
            && !var1.player.isPassenger()
            && !FLPVClientData.isKnocked(var1.player.getUUID())
            && !(Math.hypot(var1.player.getX() - px, var1.player.getZ() - pz) > range + 30.0)) {
            Vec3 var2 = var1.player.getEyePosition();
            BlockHitResult var3 = var1.level
               .clip(new ClipContext(var2, var2.add(var1.player.getViewVector(1.0F).scale(18.0)), Block.COLLIDER, Fluid.NONE, var1.player));
            seen = var3.getType() == Type.BLOCK;
            if (seen) {
               x = var3.getBlockPos().getX() + 0.5;
               y = PvdGround.floor(var1.level, var3.getBlockPos());
               z = var3.getBlockPos().getZ() + 0.5;
               why = Math.hypot(x - px, z - pz) > range
                  ? "Дальше " + (int)range + " м от точки ПВД"
                  : (taken() ? "Мешает другая постройка" : (!PvdGround.free(var1.level, kind.structure, x, y, z, quarter) ? "Неровно или занято" : null));
            }
         } else {
            stop();
         }
      }
   }

   private static boolean taken() {
      AABB var0 = StructureCollisionGeometry.worldBoundsFor(kind.structure, x, y, z, quarter * 90.0F);
      FLPVStructures[] var1 = FLPVStructures.values();

      for (FLPVClientData.PlacedStructure var3 : FLPVClientData.placedStructures()) {
         if (var3.structureOrdinal() >= 0 && var3.structureOrdinal() < var1.length && var1[var3.structureOrdinal()].hasGeoModel()) {
            AABB var4 = StructureCollisionGeometry.worldBoundsFor(var1[var3.structureOrdinal()], var3.x(), var3.y(), var3.z(), var3.rotation());
            if (var0.maxX > var4.minX && var0.minX < var4.maxX && var0.maxZ > var4.minZ && var0.minZ < var4.maxZ) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean free() {
      return kind != null && Minecraft.getInstance().screen == null;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlacingWheel(MouseScrollingEvent var0) {
      if (free() && var0.getScrollDelta() != 0.0) {
         quarter = Math.floorMod(quarter + (var0.getScrollDelta() > 0.0 ? 1 : -1), 4);
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onPlacingKey(Key var0) {
      if (free() && var0.getKey() == 82 && var0.getAction() == 1) {
         quarter = quarter + 1 & 3;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onPlacingClick(Pre var0) {
      if (free() && var0.getButton() <= 1) {
         var0.setCanceled(true);
         if (var0.getAction() == 1) {
            if (var0.getButton() == 1) {
               stop();
            } else if (seen && why == null) {
               int var1 = kind.ordinal();
               AppsClient.send("pvd", 2, var1x -> {
                  var1x.writeByte(var1);
                  var1x.writeDouble(x);
                  var1x.writeDouble(y);
                  var1x.writeDouble(z);
                  var1x.writeByte(quarter);
               });
               stop();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlacingRender(RenderLevelStageEvent var0) {
      if (kind != null && seen && var0.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft var1 = Minecraft.getInstance();
         BufferSource var2 = var1.renderBuffers().bufferSource();
         Vec3 var3 = var0.getCamera().getPosition();
         PoseStack var4 = var0.getPoseStack();
         var4.pushPose();
         var4.translate(x - var3.x, y - var3.y, z - var3.z);
         var4.mulPose(Axis.YP.rotationDegrees(quarter * 90.0F));
         BuildStructureRenderer.renderWorld(kind.structure, var4, var2, var1.level, x, y, z, quarter * 90.0F, 0.6F);
         var2.endBatch();
         BuildStructureWireframeRenderer.render(kind.structure, var4, var2, why == null ? 0.35F : 0.95F, why == null ? 0.95F : 0.25F, 0.25F, 0.95F);
         var4.popPose();
      }
   }

   @SubscribeEvent
   public static void onPlacingHud(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (kind != null && var1.screen == null && !var1.options.hideGui) {
         GuiGraphics var2 = var0.getGuiGraphics();
         BattleHud.push(var2);

         try {
            String var3 = kind.structure.title();
            String var4 = kind == PvdBase.Kind.CORE ? "500 $ из казны" : PvdBase.boxes(kind.price);
            String var5 = "строить 5 мин лопатой";
            String var6 = !seen ? "Смотрите на землю" : why;
            int var7 = 0;
            int var8 = 0;

            for (String[] var12 : KEYS) {
               var7 = Math.max(var7, CockpitHud.capWidth(var12[0]));
               var8 = Math.max(var8, BattleHud.smallWidth(var12[1]));
            }

            int var17 = Math.max(
                  Math.max(Math.max(BattleHud.smallWidth(var3), Math.max(BattleHud.smallWidth(var4), BattleHud.smallWidth(var5))), var7 + 7 + var8),
                  var6 == null ? 0 : BattleHud.smallWidth(var6)
               )
               + 18;
            int var18 = 48 + KEYS.length * 14 + (var6 == null ? 0 : 14);
            int var19 = BattleHud.width() - 8 - var17;
            int var20 = BattleHud.height() - 8 - var18;
            CockpitHud.plate(var2, var19, var20, var17, var18, 1.0F, var6 == null ? -2307672 : -46532);
            BattleHud.small(var2, var3, var19 + 9, var20 + 7, -2307672, true);
            BattleHud.small(var2, var4, var19 + 9, var20 + 19, -1, true);
            BattleHud.small(var2, var5, var19 + 9, var20 + 31, -1, true);
            var20 += 26;

            for (int var13 = 0; var13 < KEYS.length; var13++) {
               CockpitHud.keycap(var2, KEYS[var13][0], var19 + 9, var20 + 17 + var13 * 14, 1.0F);
               BattleHud.small(var2, KEYS[var13][1], var19 + 16 + var7, var20 + 20 + var13 * 14, -1, true);
            }

            if (var6 != null) {
               BattleHud.small(var2, var6, var19 + 9, var20 + 20 + KEYS.length * 14, -46532, true);
            }
         } finally {
            BattleHud.pop(var2);
         }
      }
   }
}
