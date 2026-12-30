package com.flpv.gunsmith;

import com.flpv.FLPV;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.exam.FLPVExams;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.server.combat.FLPVPvpMode;
import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Close;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class FLPVRangeGun {
   public static final String TAG = "FlpvRangeGun";
   public static final String OWNER = "FlpvRangeOwner";
   public static final String EXAM = "FlpvExamGun";
   public static final String BULLET = "flpv_range_bullet";
   private static final Set<UUID> HOLDERS = ConcurrentHashMap.newKeySet();
   private static final long TOLD_MS = 2000L;
   private static final Map<UUID, Long> TOLD = new ConcurrentHashMap<>();

   private FLPVRangeGun() {
   }

   public static boolean is(ItemStack var0) {
      return var0 != null && !var0.isEmpty() && var0.hasTag() && var0.getTag().getBoolean("FlpvRangeGun");
   }

   public static boolean isExam(ItemStack var0) {
      return is(var0) && var0.getTag().getBoolean("FlpvExamGun");
   }

   public static boolean ownedBy(ItemStack var0, UUID var1) {
      return is(var0) && var0.getTag().hasUUID("FlpvRangeOwner") && var0.getTag().getUUID("FlpvRangeOwner").equals(var1);
   }

   public static int holdersCount() {
      return HOLDERS.size();
   }

   public static void markHolder(UUID var0) {
      HOLDERS.add(var0);
   }

   public static boolean isHolder(UUID var0) {
      return HOLDERS.contains(var0);
   }

   public static int stripAll(ServerPlayer var0) {
      int var1 = stripInventory(var0.getInventory(), -1);
      var1 += stripCurios(var0);
      var1 += stripForeign(var0.containerMenu, var0);
      AbstractContainerMenu var2 = var0.containerMenu;
      if (var2 != null && is(var2.getCarried())) {
         var2.setCarried(ItemStack.EMPTY);
         var1++;
      }

      if (var2 != var0.inventoryMenu && var0.inventoryMenu != null && is(var0.inventoryMenu.getCarried())) {
         var0.inventoryMenu.setCarried(ItemStack.EMPTY);
         var1++;
      }

      HOLDERS.remove(var0.getUUID());
      if (var1 > 0) {
         var0.containerMenu.broadcastChanges();
      }

      return var1;
   }

   private static int stripInventory(Inventory var0, int var1) {
      return stripInventory(var0, var1, false);
   }

   private static int stripInventory(Inventory var0, int var1, boolean var2) {
      int var3 = 0;

      for (int var4 = 0; var4 < var0.getContainerSize(); var4++) {
         ItemStack var5 = var0.getItem(var4);
         if (!var5.isEmpty()) {
            if (is(var5)) {
               if (var4 != var1 && (!var2 || !isExam(var5))) {
                  var0.setItem(var4, ItemStack.EMPTY);
                  var3++;
               }
            } else {
               var3 += stripBackpack(var5);
            }
         }
      }

      return var3;
   }

   private static int stripBackpack(ItemStack var0) {
      if (!FLPVBackpackRules.isBackpack(var0)) {
         return 0;
      } else {
         int[] var1 = new int[]{0};

         try {
            var0.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(var1x -> {
               for (int var2 = 0; var2 < var1x.getSlots(); var2++) {
                  if (is(var1x.getStackInSlot(var2))) {
                     var1x.extractItem(var2, var1x.getStackInSlot(var2).getCount(), false);
                     var1[0]++;
                  }
               }
            });
         } catch (Throwable var3) {
            FLPV.LOGGER.debug("Range gun: backpack scan failed: {}", var3.toString());
         }

         return var1[0];
      }
   }

   private static int stripCurios(ServerPlayer var0) {
      int var1 = 0;

      try {
         ICuriosItemHandler var2 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
         if (var2 == null) {
            return 0;
         }

         for (ICurioStacksHandler var4 : var2.getCurios().values()) {
            for (IItemHandlerModifiable var8 : new IItemHandlerModifiable[]{var4.getStacks(), var4.getCosmeticStacks()}) {
               for (int var9 = 0; var9 < var8.getSlots(); var9++) {
                  ItemStack var10 = var8.getStackInSlot(var9);
                  if (!var10.isEmpty()) {
                     if (is(var10)) {
                        var8.setStackInSlot(var9, ItemStack.EMPTY);
                        var1++;
                     } else {
                        var1 += stripBackpack(var10);
                     }
                  }
               }
            }
         }
      } catch (Throwable var11) {
      }

      return var1;
   }

   public static int stripForeign(AbstractContainerMenu var0, ServerPlayer var1) {
      if (var0 == null) {
         return 0;
      } else {
         int var2 = 0;

         for (Slot var4 : var0.slots) {
            if (var4.container != var1.getInventory()) {
               ItemStack var5 = var4.getItem();
               if (!var5.isEmpty()) {
                  if (is(var5)) {
                     var4.set(ItemStack.EMPTY);
                     var2++;
                  } else {
                     var2 += stripBackpack(var5);
                  }
               }
            }
         }

         return var2;
      }
   }

   private static boolean told(UUID var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = TOLD.get(var0);
      if (var3 != null && var1 - var3 < 2000L) {
         return false;
      } else {
         TOLD.put(var0, var1);
         return true;
      }
   }

   public static int stripAndTell(ServerPlayer var0, String var1) {
      int var2 = stripAll(var0);
      if (var2 > 0 && var1 != null && var0.isAlive() && told(var0.getUUID())) {
         var0.displayClientMessage(Component.literal("§6Тестовое оружие убрано: " + var1 + "."), true);
         var0.sendSystemMessage(Component.literal("§6[Оружейник] §fТестовое оружие убрано: " + var1 + ". Взять новое можно у оружейника в тире."));
      }

      return var2;
   }

   public static String dropReason(ServerPlayer var0) {
      if (!var0.isAlive() || var0.getHealth() <= 0.0F) {
         return "смерть";
      } else if (var0.isSpectator()) {
         return "режим наблюдателя";
      } else if (!FLPVGunsmithConfig.get().opsLimited && var0.hasPermissions(2)) {
         return null;
      } else if (!FLPVRange.inRange(var0)) {
         return "вы вышли из зоны тира";
      } else if (var0.getVehicle() != null) {
         return "вы сели в технику";
      } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
         return "вы ранены";
      } else if (FLPVKpz.handsTied(var0) || FLPVKpz.isJailed(var0.getUUID()) || FLPVKpz.isEscorted(var0.getUUID())) {
         return "вы задержаны";
      } else {
         return FLPVPvpMode.active(var0) ? "вы в PvP battle" : null;
      }
   }

   private static boolean check(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      int var2 = -1;
      int var3 = 0;

      for (int var4 = 0; var4 < var1.getContainerSize(); var4++) {
         ItemStack var5 = var1.getItem(var4);
         if (isExam(var5)) {
            if (!FLPVExams.examGunAllowed(var0, var5)) {
               var1.setItem(var4, ItemStack.EMPTY);
            }
         } else if (is(var5)) {
            var3++;
            if (var2 < 0) {
               var2 = var4;
            }
         }
      }

      if (var3 == 0) {
         if ((HOLDERS.contains(var0.getUUID()) || var0.containerMenu != var0.inventoryMenu) && stripForeign(var0.containerMenu, var0) > 0) {
            var0.containerMenu.broadcastChanges();
         }

         HOLDERS.remove(var0.getUUID());
         return false;
      } else {
         String var6 = dropReason(var0);
         if (var6 != null) {
            stripAndTell(var0, var6);
            return false;
         } else {
            ItemStack var7 = var1.getItem(var2);
            if (var3 > 1 || !ownedBy(var7, var0.getUUID())) {
               stripInventory(var1, ownedBy(var7, var0.getUUID()) ? var2 : -1, true);
               if (!ownedBy(var7, var0.getUUID())) {
                  stripAndTell(var0, "оно чужое");
                  return false;
               }
            }

            HOLDERS.add(var0.getUUID());
            if (var0.containerMenu != var0.inventoryMenu && stripForeign(var0.containerMenu, var0) > 0) {
               var0.containerMenu.broadcastChanges();
               if (told(var0.getUUID())) {
                  var0.displayClientMessage(Component.literal("§6Тестовое оружие нельзя убрать в контейнер."), true);
               }
            }

            FLPVGunsmith.refill(var7);
            return true;
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && !var1.level().isClientSide) {
         int var5 = HOLDERS.contains(var1.getUUID()) ? FLPVGunsmithConfig.get().checkTicks : 40;
         if ((var1.tickCount + var1.getId()) % var5 == 0) {
            try {
               check(var1);
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("Range gun guard failed for {}: {}", var1.getGameProfile().getName(), var4.toString());
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onToss(ItemTossEvent var0) {
      ItemStack var1 = var0.getEntity().getItem();
      if (is(var1)) {
         var0.setCanceled(true);
         ServerPlayer var2 = var0.getPlayer() instanceof ServerPlayer var3 ? var3 : null;
         if (var2 != null) {
            if (isExam(var1)) {
               if (FLPVExams.examGunAllowed(var2, var1)) {
                  var2.getInventory().add(var1.copy());
                  if (told(var2.getUUID())) {
                     var2.displayClientMessage(Component.literal("§6Оружие экзамена нельзя выбросить."), true);
                  }
               }
            } else {
               if (ownedBy(var1, var2.getUUID()) && FLPVRange.inRange(var2)) {
                  if (!var2.getInventory().add(var1.copy())) {
                     HOLDERS.remove(var2.getUUID());
                  }

                  if (told(var2.getUUID())) {
                     var2.displayClientMessage(Component.literal("§6Тестовое оружие нельзя выбросить."), true);
                  }
               } else {
                  HOLDERS.remove(var2.getUUID());
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onJoin(EntityJoinLevelEvent var0) {
      Entity var1 = var0.getEntity();
      if (!var1.level().isClientSide) {
         if (var1 instanceof ItemEntity var2) {
            if (is(var2.getItem())) {
               var0.setCanceled(true);
            }
         } else if (var1 instanceof EntityKineticBullet var3 && var3.getOwner() instanceof ServerPlayer var4 && is(var4.getMainHandItem())) {
            var3.getPersistentData().putBoolean("flpv_range_bullet", true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteract(EntityInteract var0) {
      if (is(var0.getItemStack()) && !(var0.getTarget() instanceof FLPVDummyEntity)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onEntityInteractSpecific(EntityInteractSpecific var0) {
      if (is(var0.getItemStack()) && !(var0.getTarget() instanceof FLPVDummyEntity)) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onMelee(LivingAttackEvent var0) {
      if (!var0.getEntity().level().isClientSide) {
         if (var0.getSource().getEntity() instanceof ServerPlayer var1 && var0.getSource().getDirectEntity() == var1 && is(var1.getMainHandItem())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onGunMelee(GunMeleeEvent var0) {
      if (var0.getLogicalSide().isServer() && is(var0.getGunItemStack())) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onClose(Close var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide) {
         stripForeign(var0.getContainer(), var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST,
      receiveCanceled = true
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.level().isClientSide) {
         stripAll(var1);
      }
   }

   public static void atDeath(ServerPlayer var0) {
      if (var0 != null && !var0.level().isClientSide) {
         stripAll(var0);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDrops(LivingDropsEvent var0) {
      var0.getDrops().removeIf(var0x -> is(var0x.getItem()));
   }

   @SubscribeEvent
   public static void onClone(Clone var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripAll(var1);
      }
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripAll(var1);
      }
   }

   @SubscribeEvent
   public static void onDimension(PlayerChangedDimensionEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripAndTell(var1, "вы сменили мир");
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripAll(var1);
         TOLD.remove(var1.getUUID());
         FLPVRangeScore.forget(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripAll(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onShoot(GunShootEvent var0) {
      if (var0.getLogicalSide().isServer() && is(var0.getGunItemStack())) {
         if (var0.getShooter() instanceof ServerPlayer var1) {
            if (isExam(var0.getGunItemStack())) {
               if (!FLPVExams.mayShootExamGun(var1, var0.getGunItemStack())) {
                  var0.setCanceled(true);
               }
            } else {
               String var3 = dropReason(var1);
               if (var3 != null) {
                  var0.setCanceled(true);
                  stripAndTell(var1, var3);
               }
            }
         } else {
            var0.setCanceled(true);
         }
      }
   }

   public static boolean fromRangeGun(Entity var0, Entity var1) {
      if (var0 != null && var0.getPersistentData().getBoolean("flpv_range_bullet")) {
         return true;
      } else {
         Entity var2 = var1;
         if (var1 == null && var0 instanceof EntityKineticBullet var3) {
            var2 = var3.getOwner();
         }

         return var2 instanceof LivingEntity var4 && is(var4.getMainHandItem());
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onGunHit(Pre var0) {
      Entity var1 = var0.getHurtEntity();
      if (var1 != null && !var1.level().isClientSide) {
         if (fromRangeGun(var0.getBullet(), var0.getAttacker())) {
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onBlockHit(AmmoHitBlockEvent var0) {
      if (!var0.getLevel().isClientSide()) {
         EntityKineticBullet var1 = var0.getAmmo();
         if (fromRangeGun(var1, var1.getOwner())) {
            var0.setCanceled(true);
            BlockState var2 = var0.getState();
            if (isTarget(var2)) {
               boolean var3 = FLPVRangeScore.standing(var2);

               try {
                  var2.getBlock().onProjectileHit(var0.getLevel(), var2, var0.getHitResult(), var1);
               } catch (Throwable var7) {
                  FLPV.LOGGER.debug("Range gun: target hit failed: {}", var7.toString());
               }

               try {
                  if (var1.getOwner() instanceof ServerPlayer var4) {
                     FLPVRangeScore.hit(var4, var2, var0.getHitResult(), var3);
                  }
               } catch (Throwable var6) {
                  FLPV.LOGGER.debug("Range gun: score failed: {}", var6.toString());
               }
            }

            var1.discard();
         }
      }
   }

   public static boolean isTarget(BlockState var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = String.valueOf(BuiltInRegistries.BLOCK.getKey(var0.getBlock()));
         return var1.equals("tacz:target") || var1.equals("minecraft:target");
      }
   }

   public static int countIn(ServerPlayer var0) {
      int var1 = 0;
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         if (is(var2.getItem(var3))) {
            var1++;
         }
      }

      return var1;
   }

   public static ItemStack gunOf(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();

      for (int var2 = 0; var2 < var1.getContainerSize(); var2++) {
         if (is(var1.getItem(var2))) {
            return var1.getItem(var2);
         }
      }

      return ItemStack.EMPTY;
   }

   public static boolean checkNowForTests(ServerPlayer var0) {
      return check(var0);
   }

   public static CompoundTag tagOf(ItemStack var0) {
      return var0.getTag();
   }

   public static String gunIdOf(ItemStack var0) {
      IGun var1 = IGun.getIGunOrNull(var0);
      return var1 == null ? "" : String.valueOf(var1.getGunId(var0));
   }
}
