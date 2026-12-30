package com.flpv.pvd;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.economy.FLPVShadedWar;
import com.flpv.inbound.defense.DefenseWorld;
import com.flpv.inbound.defense.FireControl;
import com.flpv.inbound.defense.InterceptorSpec;
import com.flpv.inbound.defense.PointShot;
import com.flpv.inbound.defense.Radar;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.FLPVBuild;
import com.flpv.server.admin.FLPVActionLog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class PvdSky {
   private static final double SEES = 400.0;
   private static final double SEES_DRONES = 600.0;
   private static final double SHOOTS = 250.0;
   private static final int RADAR_TICKS = 200;
   private static final int AIM_TICKS = 10;
   private static final int PAUSE_TICKS = 40;
   private static final float[] REST = new float[]{0.0F, 12.0F};
   private static final Map<Long, PvdSky.Launcher> LAUNCHERS = new HashMap<>();
   private static final Map<Entity, Vec3> DRONES = new HashMap<>();
   private static final List<PointShot> SHOTS = new ArrayList<>();
   private static int ticks;
   private static int failedAt;

   private PvdSky() {
   }

   static float[] aim(long var0) {
      PvdSky.Launcher var2 = LAUNCHERS.get(var0);
      return var2 == null ? REST : var2.aim;
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && FLPVShadedWar.kindOf(var0.getEntity()) != null) {
         DRONES.put(var0.getEntity(), var0.getEntity().position());
      }
   }

   @SubscribeEvent
   public static void onGone(EntityLeaveLevelEvent var0) {
      if (!var0.getLevel().isClientSide() && !DRONES.isEmpty()) {
         DRONES.remove(var0.getEntity());
      }
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent var0) {
      DRONES.clear();
      SHOTS.clear();
      LAUNCHERS.clear();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         ticks++;

         try {
            ServerLevel var1 = var0.getServer().overworld();
            Iterator var2 = SHOTS.iterator();

            while (var2.hasNext()) {
               PointShot var3 = (PointShot)var2.next();
               int var4 = var3.tick(var1);
               if (var4 != 0) {
                  var2.remove();
                  if (var4 > 0) {
                     down(var1, var3.target);
                  }
               }
            }

            if (ticks % 10 != 0) {
               return;
            }

            List<FLPVPvdPosts.Post> var7 = PvdBase.posts();
            if (var7.isEmpty()) {
               return;
            }

            boolean var8 = false;

            for (FLPVPvdPosts.Post var5 : var7) {
               if (PvdBase.Kind.AA.id.equals(var5.kind)) {
                  var8 |= watch(var1, var5);
               } else if (PvdBase.Kind.RADAR.id.equals(var5.kind) && ticks % 200 == 0 && PvdBase.works(var5)) {
                  scan(var0.getServer(), var1, var5);
               }
            }

            if (var8) {
               PvdBase.tellNow(var0.getServer());
            }
         } catch (Throwable var6) {
            if (failedAt == 0 || ticks - failedAt > 1200) {
               FLPV.LOGGER.error("The air defence of the forward bases failed", var6);
            }

            failedAt = ticks;
         }
      }
   }

   private static boolean hostile(Entity var0, String var1, Vec3 var2) {
      UUID var3 = FLPVShadedWar.operatorOf(var0);
      if (var3 != null) {
         return PvdOwner.enemy(var1, var3);
      } else {
         Vec3 var4 = DRONES.get(var0);
         return var4 != null && var4.distanceToSqr(var2) > 160000.0;
      }
   }

   private static void scan(MinecraftServer var0, ServerLevel var1, FLPVPvdPosts.Post var2) {
      FLPVBuild.PlacedStructureState var3 = FLPVBuild.findPlacedById(var2.structureId);
      Vec3 var4 = new Vec3(var3.x, var3.y + 5.0, var3.z);
      ArrayList var5 = new ArrayList();

      record Contact(double x, double z, String what) {
      }

      for (ServerPlayer var7 : var1.players()) {
         if (var7.isPassenger() && !var7.isSpectator() && !(var7.distanceToSqr(var4) > 160000.0)) {
            Entity var8 = PvdOwner.enemy(var2.side, var7.getUUID()) ? IvfFleet.ridden(var7) : null;
            if (var8 != null && var8.getFirstPassenger() == var7) {
               var5.add(new Contact(var8.getX(), var8.getZ(), String.valueOf(IvfFleet.modelId(var8))));
            }
         }
      }

      for (Entity var12 : DRONES.keySet()) {
         if (var12.level() == var1 && var12.distanceToSqr(var4) < 360000.0 && hostile(var12, var2.side, var4)) {
            var5.add(new Contact(var12.getX(), var12.getZ(), "drone"));
         }
      }

      for (Radar.Track var13 : Radar.scan(var1, var4, 600.0, 250.0, owner(var2))) {
         if (var13.hostile()) {
            var5.add(new Contact(var13.position().x, var13.position().z, "missile"));
         }
      }

      for (ServerPlayer var14 : var0.getPlayerList().getPlayers()) {
         if (PvdOwner.of(var14).equals(var2.side)) {
            FLPVApps.send(var14, "pvd", 3, var2x -> {
               var2x.writeVarInt((int)var2.structureId);
               int var3x = Math.min(24, var5.size());
               var2x.writeVarInt(var3x);

               for (int var4x = 0; var4x < var3x; var4x++) {
                  var2x.writeInt((int)((Contact)var5.get(var4x)).x);
                  var2x.writeInt((int)((Contact)var5.get(var4x)).z);
                  var2x.writeUtf(((Contact)var5.get(var4x)).what, 80);
               }
            });
         }
      }
   }

   private static UUID owner(FLPVPvdPosts.Post var0) {
      try {
         return var0.owner != null && !var0.owner.isEmpty() ? UUID.fromString(var0.owner) : null;
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static boolean watch(ServerLevel var0, FLPVPvdPosts.Post var1) {
      PvdSky.Launcher var2 = LAUNCHERS.computeIfAbsent(var1.structureId, var0x -> new PvdSky.Launcher());
      var2.ready -= 10;
      FLPVBuild.PlacedStructureState var3 = FLPVBuild.findPlacedById(var1.structureId);
      FLPVPvdPosts.Post var4 = PvdBase.post(var1.side, var1.point, PvdBase.Kind.RADAR);
      if (var3 != null && var4 != null && PvdBase.works(var1) && PvdBase.works(var4) && var1.materials > 0) {
         Vec3 var5 = PvdBase.world(var3, new double[]{0.0, 2.6, 0.0});
         Entity var6 = null;
         double var7 = 62500.0;

         for (Entity var10 : DRONES.keySet()) {
            if (!var10.isRemoved() && var10.level() == var0 && !(var10.getY() < var3.y + 1.5) && !shotAt(var10)) {
               double var11 = var10.distanceToSqr(var5);
               if (var11 < var7 && var10.getDeltaMovement().lengthSqr() > 1.0E-4 && hostile(var10, var1.side, var5)) {
                  var7 = var11;
                  var6 = var10;
               }
            }
         }

         Radar.Track var17 = var6 != null ? null : FireControl.pick(Radar.scan(var0, var5, 600.0, 250.0, owner(var1)), DefenseWorld.get(var0));
         Object var18 = var6 != null ? var6 : (var17 == null ? null : var17.projectile());
         boolean var19 = aim(var2, var3, (Entity)var18);
         if (var18 == null) {
            var2.target = null;
            return var19;
         } else if (var2.target != var18) {
            var2.target = (Entity)var18;
            var2.ready = Math.max(var2.ready, 20);
            return true;
         } else if (var2.ready > 0) {
            return var19;
         } else {
            var2.ready = 40;
            var1.materials--;
            PvdBase.changed();
            double var12 = Math.toRadians(var2.aim[0]);
            double var14 = (var1.materials & 1) == 0 ? 0.7 : -0.7;
            Vec3 var16 = var5.add(-Math.sin(var12) * 1.4 + Math.cos(var12) * var14, 0.8, -Math.cos(var12) * 1.4 - Math.sin(var12) * var14);
            if (var6 != null) {
               SHOTS.add(new PointShot(var6, var16));
            } else {
               FireControl.launch(var0, var16, var17, owner(var1), "ПВД «" + var1.pointName + "»", InterceptorSpec.SAM);
            }

            var0.playSound(null, var16.x, var16.y, var16.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 6.0F, 0.6F);
            return true;
         }
      } else {
         return aim(var2, var3, null);
      }
   }

   private static boolean shotAt(Entity var0) {
      for (PointShot var2 : SHOTS) {
         if (var2.target == var0) {
            return true;
         }
      }

      return false;
   }

   private static boolean aim(PvdSky.Launcher var0, FLPVBuild.PlacedStructureState var1, Entity var2) {
      if (var1 == null) {
         return false;
      } else {
         float var3 = var0.aim[0];
         float var4 = REST[1];
         if (var2 != null) {
            double var5 = var2.getX() - var1.x;
            double var7 = var2.getY() - var1.y - 2.6;
            double var9 = var2.getZ() - var1.z;
            var3 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(-var5, -var9)));
            var4 = (float)Mth.clamp(Math.toDegrees(Math.atan2(var7, Math.hypot(var5, var9))), 5.0, 70.0);
         }

         if (Math.abs(Mth.wrapDegrees(var3 - var0.aim[0])) < 2.0F && Math.abs(var4 - var0.aim[1]) < 2.0F) {
            return false;
         } else {
            var0.aim[0] = var3;
            var0.aim[1] = var4;
            return true;
         }
      }
   }

   private static void down(ServerLevel var0, Entity var1) {
      if (!var1.isRemoved()) {
         String var2 = FLPVShadedWar.kindOf(var1) == null ? "цель" : FLPVShadedWar.kindOf(var1).label;
         var1.hurt(var0.damageSources().generic(), 1000.0F);
         if (!var1.isRemoved() && var1.isAlive()) {
            var1.discard();
         }

         FLPVActionLog.log("ПВО ПВД", "ПВД", "сбита цель", var2 + " " + (int)var1.getX() + " " + (int)var1.getZ());
      }
   }

   private static final class Launcher {
      final float[] aim = new float[]{0.0F, 12.0F};
      int ready;
      Entity target;
   }
}
