package com.flpv.ragdoll.client;

import com.flpv.client.ui.FLPVFont;
import com.flpv.network.FLPVNetwork;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.flpv.ragdoll.net.FLPVRagdollInteractPacket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class RagdollReviveClient {
   private static final Map<Integer, Float> REVIVE_PROGRESS = new ConcurrentHashMap<>();
   private static int activeTargetId = -1;
   private static int holdTicks = 0;
   private static final int TOTAL_HOLD_TICKS = 80;

   private RagdollReviveClient() {
   }

   public static void setProgress(int var0, float var1) {
      if (var1 < 0.0F) {
         REVIVE_PROGRESS.remove(var0);
      } else {
         REVIVE_PROGRESS.put(var0, var1);
      }
   }

   public static RagdollEntity getTargetKnockedRagdoll() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null) {
         if (var0.player.getVehicle() instanceof RagdollEntity) {
            return null;
         } else {
            Vec3 var1 = var0.player.getEyePosition();
            Vec3 var2 = var0.player.getViewVector(1.0F);
            Vec3 var3 = var1.add(var2.scale(3.5));
            AABB var4 = var0.player.getBoundingBox().inflate(4.0);
            RagdollEntity var5 = null;
            double var6 = Double.MAX_VALUE;

            for (Entity var9 : var0.level.getEntities(var0.player, var4, var0x -> var0x instanceof RagdollEntity)) {
               if (var9 instanceof RagdollEntity var10 && var10.isKnockedLiving()) {
                  AABB var11 = var10.getBoundingBox().inflate(0.3);
                  if (var11.clip(var1, var3).isPresent()) {
                     double var12 = var1.distanceToSqr(var10.position());
                     if (var12 < var6) {
                        var6 = var12;
                        var5 = var10;
                     }
                  }
               }
            }

            return var5;
         }
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            RagdollEntity var2 = getTargetKnockedRagdoll();
            boolean var3 = var1.options.keyUse.isDown();
            if (var2 != null && var3) {
               if (activeTargetId != var2.getId()) {
                  activeTargetId = var2.getId();
                  holdTicks = 0;
               }

               holdTicks++;
               FLPVNetwork.CHANNEL.sendToServer(new FLPVRagdollInteractPacket(var2.getId(), FLPVRagdollInteractPacket.Action.REVIVE_TICK));
            } else {
               if (activeTargetId != -1) {
                  FLPVNetwork.CHANNEL.sendToServer(new FLPVRagdollInteractPacket(activeTargetId, FLPVRagdollInteractPacket.Action.REVIVE_CANCEL));
                  activeTargetId = -1;
               }

               holdTicks = 0;
            }
         } else {
            activeTargetId = -1;
            holdTicks = 0;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderOverlay(Post var0) {
      if (var0.getOverlay() == VanillaGuiOverlay.CROSSHAIR.type()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null) {
            RagdollEntity var2 = getTargetKnockedRagdoll();
            if (var2 != null) {
               GuiGraphics var3 = var0.getGuiGraphics();
               int var4 = var1.getWindow().getGuiScaledWidth();
               int var5 = var1.getWindow().getGuiScaledHeight();
               int var6 = var4 / 2;
               int var7 = var5 / 2 + 25;
               float var8 = REVIVE_PROGRESS.getOrDefault(var2.getId(), holdTicks / 80.0F);
               var8 = Math.min(1.0F, Math.max(0.0F, var8));
               FLPVFont var9 = FLPVFont.get(10.0F);
               String var10 = "ПОДНЯТЬ [ЗАЖМИТЕ ПКМ]";
               if (var2.ownerProfile() != null && !var2.ownerProfile().getName().isEmpty()) {
                  var10 = "ПОДНЯТЬ " + var2.ownerProfile().getName() + " [ПКМ]";
               }

               int var11 = (int)var9.getWidth(var10);
               var9.draw(var3.pose(), var10, var6 - var11 / 2.0F, var7 - 14.0F, -1);
               byte var12 = 100;
               byte var13 = 5;
               int var14 = var6 - var12 / 2;
               var3.fill(var14 - 1, var7 - 1, var14 + var12 + 1, var7 + var13 + 1, -871294937);
               var3.fill(var14, var7, var14 + var12, var7 + var13, -14735049);
               int var16 = (int)(var12 * var8);
               if (var16 > 0) {
                  var3.fill(var14, var7, var14 + var16, var7 + var13, -14498466);
               }
            }
         }
      }
   }
}
