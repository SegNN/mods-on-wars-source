package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.server.network.ServerPacketHandler;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.raiiiden.ragdollifiedpc.server.PendingCorpse;
import com.raiiiden.ragdollifiedpc.server.PendingCorpseStore;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

public final class FLPVCorpseFast {
   public static final int DELAY_TICKS = 40;
   private static final Map<UUID, Long> SEEN = new HashMap<>();
   private static Method spawnFlat;
   private static Method spawnCaptured;
   private static boolean broken;
   private static final Map<UUID, FLPVCorpseFast.Wanted> WANTED = new HashMap<>();
   private static final int WANTED_TICKS = 18;
   private static Field retainedMap;
   private static Field settledField;
   private static Field streamedField;
   private static boolean poseBroken;

   private FLPVCorpseFast() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && !broken) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && (!WANTED.isEmpty() || var1.getTickCount() % 5 == 0)) {
            if (ModList.get().isLoaded("ragdollifiedpc")) {
               try {
                  tick(var1);
                  if (!WANTED.isEmpty()) {
                     open(var1);
                  }
               } catch (Throwable var3) {
                  broken = true;
                  FLPV.LOGGER.warn("[FLPV] fast corpses are off: {}", var3.toString());
               }
            }
         }
      }
   }

   public static void loot(ServerPlayer var0, int var1) {
      if (var1 >= 0 && WANTED.size() <= 100) {
         UUID var2 = null;

         for (Entry var4 : PendingCorpseStore.get(var0.server.overworld()).pending.entrySet()) {
            if (var4.getValue() != null && ((PendingCorpse)var4.getValue()).deathEntityId == var1) {
               var2 = (UUID)var4.getKey();
            }
         }

         WANTED.put(var0.getUUID(), new FLPVCorpseFast.Wanted(var1, var2, var0.server.getTickCount() + (var2 == null ? 1L : 60L)));
      }
   }

   private static void open(MinecraftServer var0) {
      long var1 = var0.getTickCount();
      Iterator var3 = WANTED.entrySet().iterator();

      while (var3.hasNext()) {
         Entry var4 = (Entry)var3.next();
         ServerPlayer var5 = var0.getPlayerList().getPlayer((UUID)var4.getKey());
         if (var5 != null && var5.isAlive()) {
            CorpseEntity var6 = null;

            for (CorpseEntity var8 : var5.level().getEntitiesOfClass(CorpseEntity.class, var5.getBoundingBox().inflate(5.0))) {
               if (var8.getRagdollEntityId() == ((FLPVCorpseFast.Wanted)var4.getValue()).ragdollId
                  && (
                     ((FLPVCorpseFast.Wanted)var4.getValue()).owner != null
                        ? ((FLPVCorpseFast.Wanted)var4.getValue()).owner.equals(var8.getOwnerUUID())
                        : var8.tickCount < 200
                  )
                  && (var6 == null || var8.tickCount < var6.tickCount)) {
                  var6 = var8;
               }
            }

            if (var6 != null) {
               var3.remove();
               ServerPacketHandler.openInventory(var5, var6.getId());
            } else if (var1 > ((FLPVCorpseFast.Wanted)var4.getValue()).until) {
               var3.remove();
               var5.displayClientMessage(Component.literal("§7При нём ничего нет"), true);
            }
         } else {
            var3.remove();
         }
      }
   }

   private static boolean wanted(MinecraftServer var0, PendingCorpse var1) {
      for (Entry var3 : WANTED.entrySet()) {
         if (((FLPVCorpseFast.Wanted)var3.getValue()).ragdollId == var1.deathEntityId) {
            ServerPlayer var4 = var0.getPlayerList().getPlayer((UUID)var3.getKey());
            if (var4 != null && var4.level().dimension().equals(var1.dimension)) {
               Object[] var5 = retainedPose(var1.deathEntityId);
               if (var4.position().distanceToSqr(var5 != null ? (Vec3)var5[0] : var1.deathPos) < 36.0) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static Vec3 down(ServerLevel var0, Vec3 var1, RagdollTransform[] var2) {
      double var3 = 0.0;

      for (int var5 = 0; var5 < 6; var5++) {
         if (var2[var5] != null) {
            var3 = Math.min(var3, (double)var2[var5].position.y);
         }
      }

      BlockHitResult var8 = var0.clip(new ClipContext(var1.add(0.0, 0.2, 0.0), var1.add(0.0, -6.0, 0.0), Block.COLLIDER, Fluid.NONE, null));
      if (var8.getType() != Type.BLOCK) {
         return var1;
      } else {
         double var6 = var1.y + var3 - 0.14 - var8.getLocation().y;
         return var6 > 0.1 ? var1.add(0.0, -var6, 0.0) : var1;
      }
   }

   private static void tick(MinecraftServer var0) throws Exception {
      PendingCorpseStore var1 = PendingCorpseStore.get(var0.overworld());
      if (var1.pending.isEmpty()) {
         SEEN.clear();
      } else {
         long var2 = var0.getTickCount();
         SEEN.keySet().retainAll(var1.pending.keySet());
         boolean var4 = false;
         Iterator var5 = var1.pending.entrySet().iterator();

         while (var5.hasNext()) {
            Entry var6 = (Entry)var5.next();
            long var7 = SEEN.computeIfAbsent((UUID)var6.getKey(), var2x -> var2);
            PendingCorpse var9 = (PendingCorpse)var6.getValue();
            if (var9 != null
               && var9.dimension != null
               && var0.getLevel(var9.dimension) != null
               && (var2 - var7 >= 40L || var2 - var7 >= 18L && !WANTED.isEmpty() && wanted(var0, var9))) {
               if (spawnFlat == null) {
                  Class var10 = Class.forName("com.raiiiden.ragdollifiedpc.server.CorpseManager");

                  for (Method var14 : var10.getDeclaredMethods()) {
                     if (var14.getName().equals("spawnFlat") && var14.getParameterCount() == 2) {
                        spawnFlat = var14;
                     }

                     if (var14.getName().equals("spawnCaptured") && var14.getParameterCount() == 4) {
                        spawnCaptured = var14;
                     }
                  }

                  if (spawnFlat == null) {
                     throw new IllegalStateException("CorpseManager.spawnFlat not found");
                  }

                  spawnFlat.setAccessible(true);
                  if (spawnCaptured != null) {
                     spawnCaptured.setAccessible(true);
                  }
               }

               if (var9.settleOrigin != null && var9.settleTransforms != null && spawnCaptured != null && var9.settleRevision == var9.impulseRevision) {
                  spawnCaptured.invoke(null, var0, var9, var9.settleOrigin, var9.settleTransforms);
               } else {
                  Object[] var15 = spawnCaptured == null ? null : retainedPose(var9.deathEntityId);
                  if (var15 != null) {
                     spawnCaptured.invoke(null, var0, var9, down(var0.getLevel(var9.dimension), (Vec3)var15[0], (RagdollTransform[])var15[1]), var15[1]);
                  } else {
                     spawnFlat.invoke(null, var0, var9);
                  }
               }

               var5.remove();
               SEEN.remove(var6.getKey());
               var4 = true;
            }
         }

         if (var4) {
            var1.setDirty();
         }
      }
   }

   public static Object[] retainedPose(int var0) {
      if (!poseBroken && var0 >= 0) {
         try {
            if (retainedMap == null) {
               Class var1 = Class.forName("com.raiiiden.ragdollified.server.ServerRagdollSyncManager");
               Field var2 = var1.getDeclaredField("RETAINED");
               var2.setAccessible(true);
               retainedMap = var2;
            }

            Object var8 = ((Map)retainedMap.get(null)).get(var0);
            if (var8 == null) {
               return null;
            } else {
               if (settledField == null) {
                  settledField = var8.getClass().getDeclaredField("settledTransforms");
                  settledField.setAccessible(true);
                  streamedField = var8.getClass().getDeclaredField("latestStreamTransforms");
                  streamedField.setAccessible(true);
               }

               RagdollTransform[] var9 = (RagdollTransform[])settledField.get(var8);
               if (var9 == null) {
                  var9 = (RagdollTransform[])streamedField.get(var8);
               }

               if (var9 != null && var9.length >= 10) {
                  for (int var3 = 0; var3 < 10; var3++) {
                     if (var9[var3] == null || var9[var3].position == null || var9[var3].rotation == null) {
                        return null;
                     }
                  }

                  Vector3f var10 = var9[0].position;
                  RagdollTransform[] var4 = new RagdollTransform[10];

                  for (int var5 = 0; var5 < var4.length && var5 < var9.length; var5++) {
                     RagdollTransform var6 = var9[var5];
                     if (var6 != null) {
                        var4[var5] = new RagdollTransform(
                           var5, new Vector3f(var6.position.x - var10.x, var6.position.y - var10.y, var6.position.z - var10.z), new Quat4f(var6.rotation)
                        );
                     }
                  }

                  return new Object[]{new Vec3(var10.x, var10.y, var10.z), var4};
               } else {
                  return null;
               }
            }
         } catch (Throwable var7) {
            poseBroken = true;
            FLPV.LOGGER.warn("[FLPV] fast corpses: the ragdoll pose cannot be read, corpses lie flat: {}", var7.toString());
            return null;
         }
      } else {
         return null;
      }
   }

   private record Wanted(int ragdollId, UUID owner, long until) {
   }
}
