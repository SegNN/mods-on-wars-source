package com.flpv.couple;

import com.flpv.knock.FLPVKnockState;
import com.flpv.kpk.FLPVKpkState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVAppS2CPacket;
import com.flpv.network.FLPVNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVHugs {
   public static final int HUG = 0;
   public static final int KISS = 1;
   public static final int HEARTS = 2;
   public static final int PROPOSE = 3;
   public static final int WED = 4;
   private static final double STEP = 0.4;
   private static final double RINGS = 2.6;
   private static final List<FLPVHugs.Act> ACTS = new ArrayList<>();
   private static final Map<UUID, Long> LAST = new HashMap<>();

   private FLPVHugs() {
   }

   static void clear() {
      ACTS.clear();
      LAST.clear();
   }

   static void forget(UUID var0) {
      LAST.remove(var0);
      ACTS.removeIf(var1 -> var1.a.getUUID().equals(var0) || var1.b.getUUID().equals(var0));
   }

   static boolean busy(UUID var0) {
      for (FLPVHugs.Act var2 : ACTS) {
         if (var2.kind != 3 && (var2.a.getUUID().equals(var0) || var2.b.getUUID().equals(var0))) {
            return true;
         }
      }

      return false;
   }

   static String start(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      CoupleConfig.Data var3 = CoupleConfig.get();
      if (!FLPVCouples.couple(var0.getUUID(), var1.getUUID())) {
         return "Это можно только со своей парой.";
      } else if (FLPVCouples.closed(var1.getUUID())) {
         return FLPVCouples.name(var1) + " сейчас не хочет.";
      } else if (var0.level() == var1.level()
         && !(var0.distanceToSqr(var1) > var3.hugReach * var3.hugReach)
         && !(Math.abs(var0.getY() - var1.getY()) > 0.6)
         && var0.hasLineOfSight(var1)) {
         String var4 = FLPVCarry.unfit(var0, true);
         if (var4 == null) {
            var4 = FLPVCarry.unfit(var1, false);
         }

         if (var4 != null) {
            return var4;
         } else {
            long var5 = System.currentTimeMillis();
            Long var7 = LAST.get(var0.getUUID());
            if (var7 != null && var5 - var7 < var3.hugPauseSeconds * 1000L) {
               return "Чуть позже.";
            } else {
               if (LAST.size() > 512) {
                  LAST.values().removeIf(var2x -> var5 - var2x > 600000L);
               }

               float var8 = var2 ? 1.5F : 2.5F;
               LAST.put(var0.getUUID(), var5 + Math.round(var8 * 1000.0F));
               begin(var0, var1, var8, var2 ? 1 : 0);
               return null;
            }
         }
      } else {
         return "Подойдите вплотную.";
      }
   }

   private static void begin(ServerPlayer var0, ServerPlayer var1, float var2, int var3) {
      ACTS.removeIf(var3x -> var3x.kind == 3 && (var3x.a == var0 || var3 != 3 && var3x.a == var1));
      ACTS.add(new FLPVHugs.Act(var0, var1, var2, var3));
      send(var0, var1, var3);
   }

   static void propose(ServerPlayer var0, ServerPlayer var1, int var2) {
      begin(var0, var1, var2, 3);
   }

   static void endProposal(UUID var0) {
      for (FLPVHugs.Act var2 : new ArrayList<>(ACTS)) {
         if (var2.kind == 3 && var2.a.getUUID().equals(var0)) {
            stop(var2);
         }
      }
   }

   static String ceremony(ServerPlayer var0, ServerPlayer var1) {
      if (var0.level() == var1.level()
         && !(var0.distanceToSqr(var1) > 6.760000000000001)
         && !(Math.abs(var0.getY() - var1.getY()) > 0.6)
         && var0.hasLineOfSight(var1)) {
         String var2 = FLPVCarry.unfit(var1, true);
         return var2 != null ? var2 : FLPVCarry.unfit(var0, false);
      } else {
         return "Подойдите вплотную друг к другу.";
      }
   }

   static void wed(ServerPlayer var0, ServerPlayer var1) {
      begin(var0, var1, 6.6F, 4);
   }

   static void hearts(ServerPlayer var0, ServerPlayer var1) {
      send(var0, var1, 2);
   }

   private static void send(ServerPlayer var0, ServerPlayer var1, int var2) {
      both(var0, var1, FLPVCarry.packet(5, var3 -> {
         var3.writeVarInt(var0.getId());
         var3.writeVarInt(var1.getId());
         var3.writeByte(var2);

         for (ServerPlayer var7 : new ServerPlayer[]{var0, var1}) {
            var3.writeDouble(var7.getX());
            var3.writeDouble(var7.getY());
            var3.writeDouble(var7.getZ());
         }
      }));
   }

   private static void both(ServerPlayer var0, ServerPlayer var1, FLPVAppS2CPacket var2) {
      FLPVNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> var0), var2);
      if (var1.connection != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), var2);
      }
   }

   static void tick(MinecraftServer var0) {
      if (!ACTS.isEmpty()) {
         long var1 = System.currentTimeMillis();

         for (FLPVHugs.Act var4 : new ArrayList<>(ACTS)) {
            if (var1 >= var4.until && var4.kind != 3) {
               ACTS.remove(var4);
            } else if (var1 >= var4.until
               || var4.over
               || !stands(var4.a, var4.pa)
               || (var4.kind == 3 ? var4.b.isRemoved() || var4.a.isVehicle() : !stands(var4.b, var4.pb))
               || var4.a.level() != var4.b.level()) {
               stop(var4);
            }
         }
      }
   }

   private static void stop(FLPVHugs.Act var0) {
      ACTS.remove(var0);
      both(var0.a, var0.b, FLPVCarry.packet(6, var1 -> {
         var1.writeVarInt(var0.a.getId());
         var1.writeVarInt(var0.b.getId());
      }));
   }

   private static boolean stands(ServerPlayer var0, Vec3 var1) {
      return !var0.isRemoved()
         && var0.isAlive()
         && !var0.isPassenger()
         && var0.position().distanceToSqr(var1) < 0.16000000000000003
         && FLPVKpkState.handsFree(var0)
         && !FLPVKnockState.isKnocked(var0.getUUID())
         && !FLPVKpz.isCuffed(var0.getUUID());
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onHurt(LivingHurtEvent var0) {
      if (!ACTS.isEmpty() && !(var0.getAmount() <= 0.0F)) {
         for (FLPVHugs.Act var2 : ACTS) {
            if (var2.a == var0.getEntity() || var2.b == var0.getEntity()) {
               var2.over = true;
            }
         }
      }
   }

   private static final class Act {
      final ServerPlayer a;
      final ServerPlayer b;
      final Vec3 pa;
      final Vec3 pb;
      final long until;
      final int kind;
      boolean over;

      Act(ServerPlayer var1, ServerPlayer var2, float var3, int var4) {
         this.a = var1;
         this.b = var2;
         this.kind = var4;
         this.pa = var1.position();
         this.pb = var2.position();
         this.until = System.currentTimeMillis() + Math.round(var3 * 1000.0F);
      }
   }
}
