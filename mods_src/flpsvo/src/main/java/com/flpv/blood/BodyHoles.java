package com.flpv.blood;

import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVNetwork;
import com.raiiiden.ragdollifiedpc.entity.CorpseEntity;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.PacketDistributor;

public final class BodyHoles {
   public static final int MAX_PER_BODY = 12;
   private static final int MAX_PER_TICK = 16;
   private static final long PENDING_MS = 60000L;
   private static final long CORPSE_MS = 900000L;
   private static final String CORPSE_CLASS = "com.raiiiden.ragdollifiedpc.entity.CorpseEntity";
   private static final Map<UUID, BodyHoles.Body> BODIES = new HashMap<>();
   private static final Map<UUID, BodyHoles.Body> PENDING = new HashMap<>();
   private static long budgetTick = Long.MIN_VALUE;
   private static int budgetLeft;
   private static int tick;
   static int testCalibre = -1;

   private BodyHoles() {
   }

   static int calibre(Entity var0, float var1) {
      if (testCalibre >= 0) {
         return testCalibre;
      } else {
         String var2 = "";
         if (var0 instanceof EntityKineticBullet var3 && var3.getAmmoId() != null) {
            var2 = var3.getAmmoId().getPath().toLowerCase(Locale.ROOT);
         }

         if (has(var2, "50bmg", "127x108", "127x99", "127x55", "145x114", "20x102", "408cheytac", "416barrett", "950jdj", "50beowulf", "458hamr", "458winmag")) {
            return 2;
         } else if (has(
            var2,
            "762x54",
            "308",
            "30_06",
            "300winmag",
            "338",
            "792x57",
            "65creedmoor",
            "68x51",
            "6arc",
            "86blk",
            "3030win",
            "45_70",
            "458socom",
            "500",
            "50ae",
            "454casull",
            "68tvcm"
         )) {
            return 1;
         } else {
            return var1 >= 16.0F ? 1 : 0;
         }
      }
   }

   private static boolean has(String var0, String... var1) {
      for (String var5 : var1) {
         if (var0.contains(var5)) {
            return true;
         }
      }

      return false;
   }

   static void onHit(LivingEntity var0, Entity var1, float var2, double[] var3, double var4) {
      if ((var0 instanceof Player || var0 instanceof Mob) && var0.level() instanceof ServerLevel var6) {
         int var16 = (int)var3[4];
         if (var16 >= 0) {
            int var8 = calibre(var1, var2);
            if (var8 != 0) {
               long var9 = var6.getGameTime();
               if (budgetTick != var9) {
                  budgetTick = var9;
                  budgetLeft = 16;
               }

               if (budgetLeft > 0) {
                  budgetLeft--;
                  double var11 = var4 / 32.0;
                  byte[] var13 = record(var16, var3[0] / var11, var3[1] / var11, var3[2] / var11, (int)var3[3], var8 == 2 ? 26 : 15, false);
                  byte[] var14 = record(var16, var3[5] / var11, var3[6] / var11, var3[7] / var11, (int)var3[8], var8 == 2 ? 42 : 22, true);
                  BodyHoles.Body var15 = BODIES.computeIfAbsent(var0.getUUID(), var0x -> new BodyHoles.Body());
                  var15.entityId = var0.getId();
                  var15.level = var6.dimension();
                  if (var13 != null) {
                     add(var15, var13);
                  }

                  if (var14 != null) {
                     add(var15, var14);
                  }

                  send(var0, var15);
               }
            }
         }
      }
   }

   static void mark(Entity var0, boolean var1, BodyPose.Hit var2, int var3) {
      put(
         var0,
         var1,
         raw(var2.part(), var2.x(), var2.y(), var2.z(), var2.face(), var3 == 2 ? 26 : (var3 == 1 ? 15 : 9)),
         var3 == 0 ? null : raw(var2.part(), var2.ex(), var2.ey(), var2.ez(), var2.exitFace(), (var3 == 2 ? 42 : 22) | 128)
      );
   }

   static void cut(Entity var0, boolean var1, BodyPose.Hit var2, int var3, int var4) {
      put(var0, var1, raw(var2.part(), var2.x(), var2.y(), var2.z(), var2.face() | 8 | (var3 & 3) << 4, var4), null);
   }

   private static void put(Entity var0, boolean var1, byte[] var2, byte[] var3) {
      BodyHoles.Body var4 = BODIES.computeIfAbsent(var0.getUUID(), var0x -> new BodyHoles.Body());
      var4.entityId = var0.getId();
      var4.level = var0.level().dimension();
      var4.corpse = var1;
      var4.since = System.currentTimeMillis();
      add(var4, var2);
      if (var3 != null) {
         add(var4, var3);
      }

      send(var0, var4);
   }

   private static byte[] raw(int var0, double var1, double var3, double var5, int var7, int var8) {
      byte[] var9 = new byte[9];
      var9[0] = (byte)var0;
      putShort(var9, 1, var1 * 100.0);
      putShort(var9, 3, var3 * 100.0);
      putShort(var9, 5, var5 * 100.0);
      var9[7] = (byte)var7;
      var9[8] = (byte)var8;
      return var9;
   }

   private static void add(BodyHoles.Body var0, byte[] var1) {
      if (var0.holes.size() >= 12) {
         var0.holes.remove(0);
      }

      var0.holes.add(var1);
   }

   private static byte[] record(int var0, double var1, double var3, double var5, int var7, int var8, boolean var9) {
      if (var7 >= 0 && var7 <= 5) {
         double var12 = 24.0 - var3;
         double var14 = -var5;
         double var17 = 0.0;
         double var19 = 0.0;
         int var16;
         switch (var0) {
            case 0:
               var16 = 0;
               break;
            case 1:
               var16 = 1;
               break;
            case 2:
               var16 = 2;
               var17 = -5.0;
               var19 = 2.0;
               break;
            case 3:
               var16 = 3;
               var17 = 5.0;
               var19 = 2.0;
               break;
            default:
               var16 = var1 < 0.0 ? 4 : 5;
               var17 = var16 == 4 ? -1.9 : 1.9;
               var19 = 12.0;
         }

         int var21 = var7 >> 1;
         boolean var22 = (var7 & 1) == 1;
         if (var21 != 0) {
            var22 = !var22;
         }

         byte[] var23 = new byte[9];
         var23[0] = (byte)var16;
         putShort(var23, 1, (var1 - var17) * 100.0);
         putShort(var23, 3, (var12 - var19) * 100.0);
         putShort(var23, 5, var14 * 100.0);
         var23[7] = (byte)(var21 * 2 + (var22 ? 1 : 0));
         var23[8] = (byte)(Math.min(127, var8) | (var9 ? 128 : 0));
         return var23;
      } else {
         return null;
      }
   }

   private static void putShort(byte[] var0, int var1, double var2) {
      int var4 = (int)Math.max(-32768L, Math.min(32767L, Math.round(var2)));
      var0[var1] = (byte)(var4 >> 8);
      var0[var1 + 1] = (byte)var4;
   }

   private static byte[] pack(BodyHoles.Body var0) {
      byte[] var1 = new byte[var0.holes.size() * 9];

      for (int var2 = 0; var2 < var0.holes.size(); var2++) {
         System.arraycopy(var0.holes.get(var2), 0, var1, var2 * 9, 9);
      }

      return var1;
   }

   private static void send(Entity var0, BodyHoles.Body var1) {
      FLPVNetwork.CHANNEL
         .send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), new BodyHoleS2CPacket(var0.getId(), var1 == null ? new byte[0] : pack(var1)));
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         BodyHoles.Body var3 = BODIES.get(var0.getTarget().getUUID());
         if (var3 != null && !var3.holes.isEmpty()) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new BodyHoleS2CPacket(var0.getTarget().getId(), pack(var3)));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (!var0.isCanceled() && !var0.getEntity().level().isClientSide) {
         BodyHoles.Body var1 = BODIES.remove(var0.getEntity().getUUID());
         if (var1 != null) {
            if (var0.getEntity() instanceof ServerPlayer) {
               var1.since = System.currentTimeMillis();
               PENDING.put(var0.getEntity().getUUID(), var1);
            }

            send(var0.getEntity(), null);
         }
      }
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (!var0.getLevel().isClientSide && !PENDING.isEmpty() && "com.raiiiden.ragdollifiedpc.entity.CorpseEntity".equals(var0.getEntity().getClass().getName())) {
         if (var0.getLevel() instanceof ServerLevel var1 && ModList.get().isLoaded("ragdollifiedpc")) {
            Entity var4 = var0.getEntity();
            MinecraftServer var3 = var1.getServer();
            var3.tell(new TickTask(var3.getTickCount() + 1, () -> {
               UUID var2 = BodyHoles.Corpses.owner(var4);
               BodyHoles.Body var3x = var2 == null ? null : PENDING.remove(var2);
               if (var3x != null && !var4.isRemoved()) {
                  var3x.entityId = var4.getId();
                  var3x.level = var1.dimension();
                  var3x.corpse = true;
                  var3x.since = System.currentTimeMillis();
                  BODIES.put(var4.getUUID(), var3x);
                  send(var4, var3x);
               }
            }));
         }
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      forget(var0.getEntity());
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      BODIES.remove(var0.getEntity().getUUID());
      PENDING.remove(var0.getEntity().getUUID());
   }

   private static void forget(Entity var0) {
      if (BODIES.remove(var0.getUUID()) != null) {
         send(var0, null);
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tick % 10 == 0 && (!BODIES.isEmpty() || !PENDING.isEmpty())) {
         MinecraftServer var1 = var0.getServer();
         long var2 = System.currentTimeMillis();
         PENDING.values().removeIf(var2x -> var2 - var2x.since > 60000L);
         Iterator var4 = BODIES.entrySet().iterator();

         while (var4.hasNext()) {
            Entry var5 = (Entry)var4.next();
            BodyHoles.Body var6 = (BodyHoles.Body)var5.getValue();
            ServerLevel var7 = var1.getLevel(var6.level);
            Entity var8 = var7 == null ? null : var7.getEntity((UUID)var5.getKey());
            if (var8 != null && !var8.isRemoved() && (!var6.corpse || var2 - var6.since <= 900000L)) {
               if (!var6.corpse && var8 instanceof LivingEntity var9 && var9.isAlive()) {
                  boolean var10 = var8 instanceof ServerPlayer && FLPVKnockState.isKnocked(var8.getUUID());
                  if (var10) {
                     var6.knockedSeen = true;
                  } else if (var6.knockedSeen || var9.getHealth() >= var9.getMaxHealth()) {
                     var4.remove();
                     send(var8, null);
                  }
               }
            } else {
               var4.remove();
            }
         }
      }
   }

   public static int testCount(UUID var0) {
      BodyHoles.Body var1 = BODIES.get(var0);
      return var1 == null ? -1 : var1.holes.size();
   }

   public static void testReset() {
      BODIES.clear();
      PENDING.clear();
   }

   private static final class Body {
      int entityId;
      ResourceKey<Level> level;
      final List<byte[]> holes = new ArrayList<>();
      boolean knockedSeen;
      boolean corpse;
      long since = System.currentTimeMillis();
   }

   private static final class Corpses {
      static UUID owner(Entity var0) {
         return var0 instanceof CorpseEntity var1 ? var1.getOwnerUUID() : null;
      }
   }
}
