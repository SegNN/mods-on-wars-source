package com.flpv.server;

import com.flpv.FLPV;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.server.ServerRagdollSyncManager;
import com.raiiiden.ragdollifiedpr.DownedManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDownedStream {
   private static final int SILENT_DRAG = 20;
   private static final int SILENT_START = 40;
   private static final Map<Integer, FLPVDownedStream.Seen> SEEN = new HashMap<>();
   private static boolean broken;
   private static boolean ready;
   private static Field retained;
   private static Field downed;
   private static Field drags;
   private static Field sample;
   private static Field stream;
   private static Field settled;
   private static Field victim;
   private static Field entityId;
   private static Field dragger;
   private static Method moveTo;
   private static Method follow;

   private FLPVDownedStream() {
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !broken && var0.getServer().getTickCount() % 2 == 0) {
         try {
            if (!ready) {
               find();
            }

            @SuppressWarnings("unchecked")
            Map<Object, Object> var1 = (Map<Object, Object>)downed.get(null);
            if (var1.isEmpty()) {
               SEEN.clear();
               return;
            }

            run(var0.getServer(), var1);
         } catch (Throwable var2) {
            broken = true;
            FLPV.LOGGER.warn("[FLPV] the bodies of the downed cannot be handed to another client", var2);
         }
      }
   }

   private static void run(MinecraftServer var0, Map<Object, Object> var1) throws ReflectiveOperationException {
      long var2 = var0.getTickCount();
      Map var4 = (Map)retained.get(null);
      Map var5 = (Map)drags.get(null);
      HashSet var6 = new HashSet();

      for (Object var10 : var1.keySet().toArray()) {
         Object var11 = var1.get(var10);
         if (var11 != null) {
            int var12 = entityId.getInt(var11);
            var6.add(var12);
            Object var13 = var4.get(var12);
            ServerPlayer var14 = var0.getPlayerList().getPlayer((UUID)var10);
            if (var13 != null && var14 != null) {
               FLPVDownedStream.Seen var15 = SEEN.get(var12);
               if (var15 == null) {
                  SEEN.put(var12, var15 = new FLPVDownedStream.Seen());
                  var15.heard = var2;
               }

               int var16 = sample.getInt(var13);
               Object var17 = var5.get(var12);
               if (var16 != var15.sample) {
                  var15.sample = var16;
                  var15.heard = var2;
               }

               RagdollTransform[] var18 = (RagdollTransform[])stream.get(var13);
               ServerPlayer var19 = null;
               if (var17 != null) {
                  UUID var20 = (UUID)dragger.get(var17);
                  if (!var20.equals(var15.taken) && (var15.taken != null || var2 - var15.heard > 20L)) {
                     var19 = var0.getPlayerList().getPlayer(var20);
                  }
               } else if (var15.taken == null && var18 == null && settled.get(var13) == null && var2 - var15.heard > 40L) {
                  var19 = nearest(var14, var1);
               }

               if (var19 != null) {
                  victim.set(var13, var19.getUUID());
                  var15.taken = var19.getUUID();
                  var15.heard = var2;
                  FLPV.LOGGER.info("[FLPV] downed {}: his client sends no body, {} carries it", var14.getGameProfile().getName(), var19.getGameProfile().getName());
               }

               if (var15.taken != null && var18 != null && var18[0] != null) {
                  Vec3 var21 = new Vec3(var18[0].position.x, var18[0].position.y, var18[0].position.z);
                  if (var21.distanceToSqr(var14.position()) < 4096.0) {
                     var1.put(var10, moveTo.invoke(var11, var21));
                     follow.invoke(null, var14, var21);
                  }
               }
            }
         }
      }

      SEEN.keySet().retainAll(var6);
   }

   private static ServerPlayer nearest(ServerPlayer var0, Map<?, ?> var1) {
      ServerPlayer var2 = null;
      double var3 = 4096.0;

      for (ServerPlayer var6 : var0.serverLevel().players()) {
         double var7 = var6.distanceToSqr(var0);
         if (var6 != var0 && var7 < var3 && !var1.containsKey(var6.getUUID())) {
            var3 = var7;
            var2 = var6;
         }
      }

      return var2;
   }

   private static Field field(Class<?> var0, String var1) throws NoSuchFieldException {
      Field var2 = var0.getDeclaredField(var1);
      var2.setAccessible(true);
      return var2;
   }

   private static void find() throws ReflectiveOperationException {
      Class var0 = Class.forName("com.raiiiden.ragdollified.server.ServerRagdollSyncManager$RetainedRagdoll");
      Class var1 = Class.forName("com.raiiiden.ragdollifiedpr.DownedManager$Downed");
      Class var2 = Class.forName("com.raiiiden.ragdollifiedpr.DownedManager$Drag");
      retained = field(ServerRagdollSyncManager.class, "RETAINED");
      downed = field(DownedManager.class, "DOWNED");
      drags = field(DownedManager.class, "DRAGS");
      sample = field(var0, "ownerInputSampleTick");
      stream = field(var0, "latestStreamTransforms");
      settled = field(var0, "settledTransforms");
      victim = field(var0, "victim");
      entityId = field(var1, "entityId");
      dragger = field(var2, "dragger");
      moveTo = var1.getDeclaredMethod("moveTo", Vec3.class);
      moveTo.setAccessible(true);
      follow = DownedManager.class.getDeclaredMethod("followBody", ServerPlayer.class, Vec3.class);
      follow.setAccessible(true);
      ready = true;
   }

   private static final class Seen {
      int sample = Integer.MIN_VALUE;
      long heard;
      UUID taken;
   }
}
