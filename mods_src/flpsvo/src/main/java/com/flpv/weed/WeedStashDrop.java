package com.flpv.weed;

import com.flpv.item.FLPVItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedStashDrop {
   public static final int C_PHOTO = 33;
   public static final double RADIUS = 2.0;
   public static final double CLIMB = 2.5;
   public static final double THROW_REACH = 14.0;
   public static final double PHOTO_REACH = 6.5;
   public static final double PHOTO_CONE = 30.0;
   private static final long FLY_MAX_MS = 10000L;
   private static final long PHOTO_GAP_MS = 800L;
   private static final long THROW_GAP_MS = 5000L;
   private static final Map<UUID, WeedStashDrop.Thrown> THROWN = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_PHOTO = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_THROW = new ConcurrentHashMap<>();
   private static int ticks;

   private WeedStashDrop() {
   }

   private static int pointNear(ServerPlayer var0, double var1) {
      List var3 = WeedOrders.routeOf(var0);
      String var4 = var0.level().dimension().location().toString();
      int var5 = -1;
      double var6 = var1 * var1;

      for (int var8 = 0; var8 < var3.size(); var8++) {
         WeedOrders.Spot var9 = (WeedOrders.Spot)var3.get(var8);
         if (var9 != null && !WeedOrders.doneAt(var0, var8) && var4.equals(var9.dim)) {
            double var10 = (var9.x - var0.getX()) * (var9.x - var0.getX()) + (var9.z - var0.getZ()) * (var9.z - var0.getZ());
            if (var10 <= var6) {
               var6 = var10;
               var5 = var8;
            }
         }
      }

      return var5;
   }

   @SubscribeEvent
   public static void onToss(ItemTossEvent var0) {
      if (var0.getPlayer() instanceof ServerPlayer var1) {
         ItemEntity var4 = var0.getEntity();
         if (var4.getItem().is((Item)FLPVItems.WEED_STASH.get())
            && !var4.getItem().hasTag()
            && pointNear(var1, 14.0) >= 0
            && WeedGuard.refusal(var1) == null) {
            var0.setCanceled(true);
            ItemStack var3 = var4.getItem().copy();
            if (throwOne(var1)) {
               var3.shrink(1);
            }

            if (!var3.isEmpty() && !var1.getInventory().add(var3)) {
               var1.drop(var3, false);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onUse(RightClickItem var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         ItemStack var3 = var0.getItemStack();
         if (var3.is((Item)FLPVItems.WEED_STASH.get()) && !var3.hasTag() && pointNear(var1, 14.0) >= 0 && WeedGuard.refusal(var1) == null) {
            var0.setCanceled(true);
            if (throwOne(var1)) {
               var3.shrink(1);
               var1.swing(var0.getHand(), true);
            }
         }
      }
   }

   private static boolean throwOne(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_THROW.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 5000L) {
         long var7 = (5000L - (var1 - var3) + 999L) / 1000L;
         var0.displayClientMessage(Component.literal("§7Следующую закладку — через " + var7 + " с"), true);
         return false;
      } else {
         LAST_THROW.put(var0.getUUID(), var1);
         Vec3 var4 = var0.getLookAngle();
         Vec3 var5 = var0.getEyePosition().add(0.0, -0.3, 0.0).add(var4.scale(0.3));
         WeedStashEntity var6 = new WeedStashEntity(var0.level(), var5, var4.scale(0.38).add(0.0, 0.12, 0.0), var0.getYRot());
         var0.level().addFreshEntity(var6);
         THROWN.put(var6.getUUID(), new WeedStashDrop.Thrown(var0.getUUID(), WeedOrders.currentId(var0)));
         var0.level().playSound(null, var0.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.7F);
         return true;
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 5 == 0 && !THROWN.isEmpty()) {
         long var1 = System.currentTimeMillis();

         for (Entry var4 : new ArrayList<>(THROWN.entrySet())) {
            WeedStashDrop.Thrown var5 = (WeedStashDrop.Thrown)var4.getValue();
            WeedStashEntity var6 = find(var0.getServer(), (UUID)var4.getKey());
            ServerPlayer var7 = var0.getServer().getPlayerList().getPlayer(var5.player);
            if (var6 == null || !var6.isAlive()) {
               THROWN.remove(var4.getKey());
            } else if (var5.point == -1) {
               if (var7 == null || var1 - var5.at > 10000L) {
                  var5.point = -2;
               } else if (var6.onGround() || !(var6.getDeltaMovement().lengthSqr() > 1.0E-4)) {
                  int var8 = circleOf(var7, var6.position());
                  if (var8 >= 0) {
                     var5.point = var8;
                     var5.spot = WeedOrders.spotId(var7, var8);
                     WeedNotes.ok(
                        var7,
                        (Item)FLPVItems.WEED_STASH.get(),
                        "ЗАКЛАДКА В КРУГЕ",
                        "Точка " + (var8 + 1) + " · лежит 5 минут",
                        "Сфотографируй её: КПК → «Камера»"
                     );
                  } else {
                     var5.point = -2;
                     WeedNotes.bad(var7, (Item)FLPVItems.WEED_STASH.get(), "МИМО КРУГА", "Закладка пропала", "Бросай внутрь зелёного круга");
                  }
               }
            }
         }
      }
   }

   private static WeedStashEntity find(MinecraftServer var0, UUID var1) {
      for (ServerLevel var3 : var0.getAllLevels()) {
         if (var3.getEntity(var1) instanceof WeedStashEntity var5) {
            return var5;
         }
      }

      return null;
   }

   private static int circleOf(ServerPlayer var0, Vec3 var1) {
      List var2 = WeedOrders.routeOf(var0);

      for (int var3 = 0; var3 < var2.size(); var3++) {
         WeedOrders.Spot var4 = (WeedOrders.Spot)var2.get(var3);
         if (var4 != null && !WeedOrders.doneAt(var0, var3)) {
            double var5 = var1.x - var4.x;
            double var7 = var1.z - var4.z;
            double var9 = var1.y - var4.y;
            if (var5 * var5 + var7 * var7 <= 4.0 && var9 > -1.0 && var9 < 2.5) {
               return var3;
            }
         }
      }

      return -1;
   }

   static void photo(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_PHOTO.get(var0.getUUID());
      if (var3 == null || var1 - var3 >= 800L) {
         LAST_PHOTO.put(var0.getUUID(), var1);
         Vec3 var4 = var0.getEyePosition();
         Vec3 var5 = var0.getLookAngle();
         double var6 = Math.cos(Math.toRadians(30.0));

         for (Entry var9 : THROWN.entrySet()) {
            WeedStashDrop.Thrown var10 = (WeedStashDrop.Thrown)var9.getValue();
            if (var10.player.equals(var0.getUUID()) && var10.point >= 0) {
               int var11 = WeedOrders.indexOfSpot(var0, var10.orderId, var10.spot);
               if (var11 < 0) {
                  THROWN.remove(var9.getKey());
               } else if (!WeedOrders.doneAt(var0, var11) && var0.serverLevel().getEntity((UUID)var9.getKey()) instanceof WeedStashEntity var12 && var12.isAlive()) {
                  Vec3 var18 = var12.position().add(0.0, 0.15, 0.0).subtract(var4);
                  double var14 = var18.length();
                  if (!(var14 > 6.5) && !(var18.normalize().dot(var5) < var6)) {
                     BlockHitResult var16 = var0.level().clip(new ClipContext(var4, var4.add(var18), Block.COLLIDER, Fluid.NONE, var0));
                     if (var16.getType() != Type.BLOCK || !(var16.getLocation().distanceTo(var4) < var14 - 0.3)) {
                        THROWN.remove(var9.getKey());
                        WeedNotes.ok(var0, (Item)FLPVItems.WEED_STASH.get(), "СНИМОК ПРИНЯТ", "Точка " + (var11 + 1) + " разложена", "Следующая — на карте КПК");
                        WeedOrders.pointDone(var0, var11);
                        return;
                     }
                  }
               }
            }
         }

         WeedNotes.bad(var0, (Item)FLPVItems.WEED_STASH.get(), "НЕТ ЗАКЛАДКИ В КАДРЕ", "Подойди ближе 6 блоков", "Закладка должна лежать в круге");
      }
   }

   static void forget(UUID var0) {
      THROWN.values().removeIf(var1 -> var1.player.equals(var0));
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST_PHOTO.remove(var0.getEntity().getUUID());
      LAST_THROW.remove(var0.getEntity().getUUID());
   }

   private static final class Thrown {
      final UUID player;
      final int orderId;
      String spot = "";
      final long at = System.currentTimeMillis();
      int point = -1;

      Thrown(UUID var1, int var2) {
         this.player = var1;
         this.orderId = var2;
      }
   }
}
