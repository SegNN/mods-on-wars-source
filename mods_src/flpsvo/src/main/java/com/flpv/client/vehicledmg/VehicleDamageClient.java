package com.flpv.client.vehicledmg;

import com.flpv.FLPV;
import com.flpv.vehicledmg.PackParticles;
import com.flpv.vehicledmg.VehicleDamageHooks;
import com.flpv.vehicledmg.VehicleProfiles;
import com.flpv.vehicledmg.net.VehicleHitDebugS2CPacket;
import com.flpv.vehicledmg.net.VehicleStateS2CPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import mcinterface1201.BuilderEntityExisting;
import mcinterface1201.InterfaceInterface;
import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.rendering.RenderableData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class VehicleDamageClient {
   private static final int PARTICLE_BUDGET = 18;
   private static final double SMOKE_RANGE = 80.0;
   private static final double FAR_RANGE = 40.0;
   private static final long FIRE_SECONDS = 45L;
   private static final Map<Integer, VehicleDamageClient.State> BY_ENTITY = new HashMap<>();
   private static final Map<AEntityB_Existing, VehicleDamageClient.State> BY_VEHICLE = new WeakHashMap<>();
   private static final Deque<VehicleDamageClient.DebugHit> DEBUG = new ArrayDeque<>();
   private static int emitted;
   private static int pass;

   private VehicleDamageClient() {
   }

   public static void accept(VehicleStateS2CPacket var0) {
      VehicleDamageClient.State var1 = BY_ENTITY.computeIfAbsent(var0.entityId(), var0x -> new VehicleDamageClient.State());
      var1.entityId = var0.entityId();
      var1.stage = var0.stage();
      var1.healthPermille = var0.healthPermille();
      var1.smoke = var0.smoke();
      var1.fire = var0.fire();
      var1.darken = var0.darken();
      var1.flags = var0.flags();
      var1.power = var0.power();
      var1.sx = var0.smokeX();
      var1.sy = var0.smokeY();
      var1.sz = var0.smokeZ();
      long var2 = System.currentTimeMillis();
      var1.lastUpdateMs = var2;
      var1.destroyedAtMs = var0.wreckAgeSec() >= 0 ? var2 - var0.wreckAgeSec() * 1000L : -1L;
      VehicleDamageHooks.clientPower = VehicleDamageClient::powerOf;
      bind(var1);
   }

   public static void acceptDebug(VehicleHitDebugS2CPacket var0) {
      synchronized (DEBUG) {
         DEBUG.addFirst(new VehicleDamageClient.DebugHit(var0, System.currentTimeMillis() + 9000L));

         while (DEBUG.size() > 12) {
            DEBUG.removeLast();
         }
      }
   }

   private static void bind(VehicleDamageClient.State var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null) {
         if (var1.level.getEntity(var0.entityId) instanceof BuilderEntityExisting var3) {
            try {
               AEntityB_Existing var4 = InterfaceInterface.toInternal(var3);
               if (var4 != null) {
                  BY_VEHICLE.put(var4, var0);
               }
            } catch (Throwable var5) {
            }
         }
      }
   }

   public static double powerOf(EntityVehicleF_Physics var0) {
      VehicleDamageClient.State var1 = BY_VEHICLE.get(var0);
      return var1 == null ? 1.0 : var1.power / 100.0;
   }

   private static AEntityB_Existing vehicleOf(AEntityD_Definable<?> var0) {
      if (var0 instanceof EntityVehicleF_Physics) {
         return var0;
      } else {
         return var0 instanceof APart ? ((APart)var0).vehicleOn : null;
      }
   }

   public static void applyTint(RenderableData var0, AEntityD_Definable<?> var1) {
      try {
         AEntityB_Existing var2 = vehicleOf(var1);
         VehicleDamageClient.State var3 = var2 == null ? null : BY_VEHICLE.get(var2);
         float var4 = 1.0F;
         float var5 = 1.0F;
         float var6 = 1.0F;
         if (var3 != null && var3.darken > 0) {
            float var7 = Math.min(1.0F, var3.darken / 100.0F);
            var4 = 1.0F - 0.78F * var7;
            var5 = 1.0F - 0.84F * var7;
            var6 = 1.0F - 0.88F * var7;
         }

         int var11 = Math.round(var4 * 255.0F);
         int var8 = Math.round(var5 * 255.0F);
         int var9 = Math.round(var6 * 255.0F);
         if (Math.abs(var0.color.red - var11 / 255.0F) > 0.003F
            || Math.abs(var0.color.green - var8 / 255.0F) > 0.003F
            || Math.abs(var0.color.blue - var9 / 255.0F) > 0.003F) {
            var0.setColor(new ColorRGB(var11, var8, var9));
         }
      } catch (Throwable var10) {
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null && !var1.isPaused()) {
            if (!PackParticles.applied()) {
               try {
                  int var2 = PackParticles.apply();
                  FLPV.LOGGER
                     .info(
                        "[VehicleDamage] destruction effects of the vehicle packs: particles ({}), explosion sounds ({}): {} definitions adjusted, {} sounds silenced",
                        new Object[]{
                           PackParticles.mode(), PackParticles.silencePackExplosions() ? "silenced" : "as in the pack", var2, PackParticles.lastSilenced()
                        }
                     );
               } catch (Throwable var10) {
                  FLPV.LOGGER.warn("[VehicleDamage] cannot adjust the destruction particles of the vehicle packs", var10);
               }
            }

            emitted = 0;
            pass++;
            long var11 = System.currentTimeMillis();
            Iterator var4 = BY_ENTITY.entrySet().iterator();

            while (var4.hasNext()) {
               Entry var5 = (Entry)var4.next();
               VehicleDamageClient.State var6 = (VehicleDamageClient.State)var5.getValue();
               Entity var7 = var1.level.getEntity((Integer)var5.getKey());
               if (!(var7 instanceof BuilderEntityExisting)) {
                  if (var11 - var6.lastUpdateMs > 60000L) {
                     var4.remove();
                  }
               } else {
                  if (!BY_VEHICLE.containsValue(var6) && pass % 20 == 0) {
                     bind(var6);
                  }

                  if (var6.smoke > 0 || var6.fire > 0) {
                     double var8 = Math.sqrt(var7.distanceToSqr(var1.player));
                     if (!(var8 > 80.0)) {
                        if (emitted >= 18) {
                           break;
                        }

                        emitFor(var1, var7, var6, var8, var11);
                     }
                  }
               }
            }
         }
      }
   }

   private static EntityVehicleF_Physics vehicleOfCarrier(Entity var0) {
      try {
         return InterfaceInterface.toInternal((BuilderEntityExisting)var0) instanceof EntityVehicleF_Physics var2 ? var2 : null;
      } catch (Throwable var3) {
         return null;
      }
   }

   private static Vec3 spawnPoint(Entity var0, EntityVehicleF_Physics var1, VehicleDamageClient.State var2, VehicleDamageClient.Spot var3, RandomSource var4) {
      if (var1 == null) {
         return new Vec3(
            var0.getX() + (var4.nextDouble() - 0.5) * 0.8, var0.getY() + var0.getBbHeight() * 0.6, var0.getZ() + (var4.nextDouble() - 0.5) * 0.8
         );
      } else {
         VehicleProfiles.HullExtents var11 = VehicleProfiles.extents(var1);
         double var5;
         double var7;
         double var9;
         if (var3 == VehicleDamageClient.Spot.HULL) {
            var5 = var11.cx + (var4.nextDouble() * 2.0 - 1.0) * var11.hx * 0.55;
            var7 = var11.cy + (-0.1 + var4.nextDouble() * 0.8) * var11.hy;
            var9 = var11.cz + (var4.nextDouble() * 2.0 - 1.0) * var11.hz * 0.6;
         } else {
            var5 = clamp(var2.sx / 100.0 + (var4.nextDouble() - 0.5) * 0.6, var11.cx - var11.hx, var11.cx + var11.hx);
            var7 = clamp(var2.sy / 100.0 + var4.nextDouble() * 0.3, var11.cy - var11.hy, var11.cy + var11.hy);
            var9 = clamp(var2.sz / 100.0 + (var4.nextDouble() - 0.5) * 0.6, var11.cz - var11.hz, var11.cz + var11.hz);
         }

         Point3D var12 = new Point3D(var5, var7, var9).rotate(var1.orientation).add(var1.position);
         double var13 = var4.nextDouble();
         if (var1.prevPosition != null) {
            var12.x = var12.x + (var1.prevPosition.x - var1.position.x) * var13;
            var12.y = var12.y + (var1.prevPosition.y - var1.position.y) * var13;
            var12.z = var12.z + (var1.prevPosition.z - var1.position.z) * var13;
         }

         return new Vec3(var12.x, var12.y, var12.z);
      }
   }

   private static double clamp(double var0, double var2, double var4) {
      return var0 < var2 ? var2 : Math.min(var0, var4);
   }

   private static void emitFor(Minecraft var0, Entity var1, VehicleDamageClient.State var2, double var3, long var5) {
      boolean var7 = (var2.flags & 1) != 0;
      long var8 = var7 && var2.destroyedAtMs > 0L ? Math.max(0L, (var5 - var2.destroyedAtMs) / 1000L) : 0L;
      double var10 = var2.smoke / 100.0;
      double var12 = var2.fire / 100.0;
      if (var7) {
         var12 *= var8 < 45L ? Math.min(1.0, (45L - var8) / 15.0) : 0.0;
         var10 *= var8 < 45L ? 1.0 : Math.max(0.25, 1.0 - (var8 - 45L) / 600.0);
      }

      double var14 = var3 > 40.0 ? 0.5 : 1.0;
      EntityVehicleF_Physics var16 = vehicleOfCarrier(var1);
      RandomSource var17 = var0.level.random;
      double var18 = var10 * 1.5 * var14;
      int var20 = (int)var18 + (var17.nextDouble() < var18 - (int)var18 ? 1 : 0);

      for (int var21 = 0; var21 < var20 && emitted < 18; var21++) {
         Vec3 var22 = spawnPoint(var1, var16, var2, var7 ? VehicleDamageClient.Spot.HULL : VehicleDamageClient.Spot.ENGINE, var17);
         var0.level
            .addParticle(
               var10 > 0.65 && var17.nextInt(3) == 0 ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.LARGE_SMOKE,
               var22.x,
               var22.y,
               var22.z,
               (var17.nextDouble() - 0.5) * 0.01,
               0.04 + var17.nextDouble() * 0.06,
               (var17.nextDouble() - 0.5) * 0.01
            );
         emitted++;
      }

      double var26 = var12 * 1.4 * var14;
      int var23 = (int)var26 + (var17.nextDouble() < var26 - (int)var26 ? 1 : 0);

      for (int var24 = 0; var24 < var23 && emitted < 18; var24++) {
         Vec3 var25 = spawnPoint(var1, var16, var2, VehicleDamageClient.Spot.HULL, var17);
         var0.level
            .addParticle(
               ParticleTypes.FLAME,
               var25.x,
               var25.y,
               var25.z,
               (var17.nextDouble() - 0.5) * 0.01,
               0.02 + var17.nextDouble() * 0.02,
               (var17.nextDouble() - 0.5) * 0.01
            );
         emitted++;
      }

      if (var12 > 0.3 && var17.nextInt(8) == 0 && emitted < 18) {
         Vec3 var27 = spawnPoint(var1, var16, var2, VehicleDamageClient.Spot.HULL, var17);
         var0.level
            .addParticle(
               ParticleTypes.ELECTRIC_SPARK,
               var27.x,
               var27.y,
               var27.z,
               (var17.nextDouble() - 0.5) * 0.08,
               0.05 + var17.nextDouble() * 0.08,
               (var17.nextDouble() - 0.5) * 0.08
            );
         emitted++;
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      long var1 = System.currentTimeMillis();
      Object var3 = null;
      synchronized (DEBUG) {
         DEBUG.removeIf(var2 -> var2.until < var1);
         var3 = DEBUG.peekFirst();
      }

      if (var3 != null) {
         Minecraft var12 = Minecraft.getInstance();
         GuiGraphics var5 = var0.getGuiGraphics();
         byte var6 = 6;
         int var7 = 40;
         var5.drawString(
            var12.font,
            "[vdmg] " + ((VehicleDamageClient.DebugHit)var3).p.headline(),
            var6,
            var7,
            resultColor(((VehicleDamageClient.DebugHit)var3).p.result()),
            true
         );
         var7 += 11;

         for (String var9 : ((VehicleDamageClient.DebugHit)var3).p.lines()) {
            var5.drawString(var12.font, var9, var6 + 4, var7, 14737632, true);
            var7 += 10;
            if (var7 > var12.getWindow().getGuiScaledHeight() - 20) {
               break;
            }
         }
      }
   }

   private static int resultColor(byte var0) {
      switch (var0) {
         case 0:
            return 16732240;
         case 1:
            return 16752704;
         case 2:
         case 3:
            return 6340863;
         case 4:
         default:
            return 10526880;
         case 5:
            return 16764992;
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_PARTICLES) {
         long var1 = System.currentTimeMillis();
         synchronized (DEBUG) {
            if (!DEBUG.isEmpty()) {
               Minecraft var4 = Minecraft.getInstance();
               PoseStack var5 = var0.getPoseStack();
               Vec3 var6 = var0.getCamera().getPosition();
               BufferSource var7 = var4.renderBuffers().bufferSource();
               VertexConsumer var8 = var7.getBuffer(RenderType.lines());

               for (VehicleDamageClient.DebugHit var10 : DEBUG) {
                  if (var10.until >= var1) {
                     float var11 = 1.0F;
                     float var12 = 0.3F;
                     float var13 = 0.3F;
                     switch (var10.p.result()) {
                        case 0:
                           break;
                        case 1:
                           var11 = 1.0F;
                           var12 = 0.7F;
                           var13 = 0.2F;
                           break;
                        case 2:
                        case 3:
                           var11 = 0.3F;
                           var12 = 0.8F;
                           var13 = 1.0F;
                           break;
                        case 4:
                        default:
                           var11 = 0.7F;
                           var12 = 0.7F;
                           var13 = 0.7F;
                           break;
                        case 5:
                           var11 = 1.0F;
                           var12 = 0.9F;
                           var13 = 0.2F;
                     }

                     double var14 = 0.12;
                     AABB var16 = new AABB(
                        var10.p.x() - var14 - var6.x,
                        var10.p.y() - var14 - var6.y,
                        var10.p.z() - var14 - var6.z,
                        var10.p.x() + var14 - var6.x,
                        var10.p.y() + var14 - var6.y,
                        var10.p.z() + var14 - var6.z
                     );
                     LevelRenderer.renderLineBox(var5, var8, var16, var11, var12, var13, 1.0F);
                  }
               }

               var7.endBatch(RenderType.lines());
            }
         }
      }
   }

   public static int knownVehicles() {
      return BY_ENTITY.size();
   }

   private static final class DebugHit {
      final VehicleHitDebugS2CPacket p;
      final long until;

      DebugHit(VehicleHitDebugS2CPacket var1, long var2) {
         this.p = var1;
         this.until = var2;
      }
   }

   private static enum Spot {
      ENGINE,
      HULL;
   }

   static final class State {
      int entityId;
      int stage;
      int healthPermille = 1000;
      int smoke;
      int fire;
      int darken;
      int flags;
      int power = 100;
      short sx;
      short sy = 150;
      short sz = 100;
      long destroyedAtMs = -1L;
      long lastUpdateMs;
   }
}
