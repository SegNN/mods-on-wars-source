package com.flpv.compat.c4;

import com.flpv.ivf.IvfFleet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVC4Rules {
   public static final ResourceLocation C4 = new ResourceLocation("allah", "c4");
   public static final ResourceLocation NOKIA = new ResourceLocation("allah", "nokia");
   public static final ResourceLocation VEST = new ResourceLocation("allah", "armor_smertnika");
   public static final double IV_REACH = 3.5;
   public static final String HINT = "C4: ПКМ по технике — сесть, Shift + ПКМ — прилепить C4";
   private static volatile Item testC4;
   private static volatile Item testNokia;
   private static volatile EntityType<?> testVehicle;
   private static final Set<UUID> HINTED = ConcurrentHashMap.newKeySet();
   public static volatile int hintsShown;
   public static volatile int throwsBlocked;
   public static volatile int phoneClicksPassed;

   private FLPVC4Rules() {
   }

   public static void setTestItems(Item var0, Item var1) {
      testC4 = var0;
      testNokia = var1;
   }

   public static void setTestVehicle(EntityType<?> var0) {
      testVehicle = var0;
   }

   private static boolean is(ItemStack var0, ResourceLocation var1, Item var2) {
      if (var0 == null || var0.isEmpty()) {
         return false;
      } else if (var2 != null && var0.is(var2)) {
         return true;
      } else {
         ResourceLocation var3 = ForgeRegistries.ITEMS.getKey(var0.getItem());
         return var1.equals(var3);
      }
   }

   public static boolean isC4(ItemStack var0) {
      return is(var0, C4, testC4);
   }

   public static boolean isNokia(ItemStack var0) {
      return is(var0, NOKIA, testNokia);
   }

   public static boolean wearsVest(Player var0) {
      ItemStack var1 = var0.getItemBySlot(EquipmentSlot.CHEST);
      return !var1.isEmpty() && VEST.equals(ForgeRegistries.ITEMS.getKey(var1.getItem()));
   }

   public static boolean isVehicle(Entity var0) {
      if (var0 == null) {
         return false;
      } else if (testVehicle != null && var0.getType() == testVehicle) {
         return true;
      } else {
         String var1 = var0.getClass().getName();
         if (var1.equals("mcinterface1201.BuilderEntityExisting") || var1.equals("mcinterface1201.BuilderEntityLinkedSeat")) {
            return true;
         } else if (!var1.startsWith("ivf.")) {
            return false;
         } else {
            try {
               if (IvfFleet.available()) {
                  return IvfFleet.isIvfVehicle(var0);
               }
            } catch (Throwable var3) {
            }

            return var1.startsWith("ivf.forge.vehicle.");
         }
      }
   }

   public static Entity vehicleOf(Entity var0) {
      if (var0 == null) {
         return null;
      } else if (isVehicle(var0)) {
         return var0;
      } else {
         Entity var1 = var0.getRootVehicle();
         return var1 != var0 && isVehicle(var1) ? var1 : (var0.getVehicle() != null && isVehicle(var0.getVehicle()) ? var0.getVehicle() : null);
      }
   }

   public static double reach(Player var0) {
      double var1 = 3.5;

      try {
         var1 = Math.max(var1, var0.getEntityReach());
      } catch (Throwable var4) {
      }

      return var1;
   }

   public static Entity aimedVehicle(Player var0) {
      double var1 = reach(var0);
      Vec3 var3 = var0.getEyePosition();
      Vec3 var4 = var3.add(var0.getLookAngle().scale(var1));
      BlockHitResult var5 = var0.level().clip(new ClipContext(var3, var4, Block.OUTLINE, Fluid.NONE, var0));
      double var6 = var5.getType() == Type.MISS ? var1 * var1 : var3.distanceToSqr(var5.getLocation());
      AABB var8 = var0.getBoundingBox().expandTowards(var4.subtract(var3)).inflate(1.0);
      Entity var9 = null;
      double var10 = var6;
      Entity var12 = var0.getRootVehicle();

      for (Entity var14 : var0.level().getEntities(var0, var8, var0x -> !var0x.isSpectator() && (var0x.isPickable() || isVehicle(var0x)))) {
         if ((var14.getRootVehicle() != var12 || var12 == var0) && !var14.getClass().getName().startsWith("com.example.remotec4.")) {
            AABB var15 = var14.getBoundingBox().inflate(var14.getPickRadius());
            double var16;
            if (var15.contains(var3)) {
               if (var0.isPassenger()) {
                  continue;
               }

               var16 = 0.0;
            } else {
               Optional var18 = var15.clip(var3, var4);
               if (var18.isEmpty()) {
                  continue;
               }

               var16 = var3.distanceToSqr((Vec3)var18.get());
            }

            if (var16 <= var10) {
               var10 = var16;
               var9 = var14;
            }
         }
      }

      return var9 == null ? null : vehicleOf(var9);
   }

   public static boolean seated(Player var0) {
      Entity var1 = var0.getVehicle();
      return var1 != null && (isVehicle(var1) || isVehicle(var0.getRootVehicle()));
   }

   public static boolean throwBlocked(Player var0, ItemStack var1) {
      return isC4(var1) && !var0.isShiftKeyDown() && (seated(var0) || aimedVehicle(var0) != null);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void useItem(RightClickItem var0) {
      Player var1 = var0.getEntity();
      ItemStack var2 = var0.getItemStack();
      if (isC4(var2)) {
         if (throwBlocked(var1, var2)) {
            var0.setCancellationResult(InteractionResult.PASS);
            var0.setCanceled(true);
            if (var1 instanceof ServerPlayer var3) {
               throwsBlocked++;
               hint(var3);
            }
         }
      }
   }

   private static void hint(ServerPlayer var0) {
      if (HINTED.add(var0.getUUID())) {
         hintsShown++;
         var0.displayClientMessage(Component.literal("C4: ПКМ по технике — сесть, Shift + ПКМ — прилепить C4"), true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void phoneUse(RightClickItem var0) {
      if (!var0.getLevel().isClientSide && isNokia(var0.getItemStack())) {
         if (var0.getEntity() instanceof ServerPlayer var1 && !var1.getCooldowns().isOnCooldown(var0.getItemStack().getItem())) {
            FLPVC4Phone.beep(var1);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interactAt(EntityInteractSpecific var0) {
      InteractionResult var1 = handOver(var0.getEntity(), var0.getTarget(), var0.getHand());
      if (var1 != null) {
         var0.setCancellationResult(var1);
         var0.setCanceled(true);
      } else {
         boardHint(var0.getEntity(), var0.getTarget(), var0.getHand());
      }
   }

   private static void boardHint(Player var0, Entity var1, InteractionHand var2) {
      if (var2 == InteractionHand.MAIN_HAND
         && !var0.level().isClientSide
         && var0 instanceof ServerPlayer var3
         && isC4(var0.getMainHandItem())
         && !var0.isShiftKeyDown()
         && vehicleOf(var1) != null) {
         hint(var3);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interact(EntityInteract var0) {
      Player var1 = var0.getEntity();
      Entity var2 = var0.getTarget();
      InteractionResult var3 = handOver(var1, var2, var0.getHand());
      if (var3 != null) {
         var0.setCancellationResult(var3);
         var0.setCanceled(true);
      } else if (var0.getHand() == InteractionHand.MAIN_HAND) {
         ItemStack var4 = var1.getMainHandItem();
         boardHint(var1, var2, var0.getHand());
         if (!var0.getLevel().isClientSide
            && isNokia(var4)
            && !var1.isShiftKeyDown()
            && var2 instanceof Player var5
            && wearsVest(var5)
            && var1 instanceof ServerPlayer var6
            && !var6.getCooldowns().isOnCooldown(var4.getItem())) {
            FLPVC4Phone.beep(var6);
         }

         if (!var0.getLevel().isClientSide && isC4(var4) && !var1.isShiftKeyDown() && !isVehicle(var2)) {
            Entity var7 = vehicleOf(var2);
            if (var7 != null && var1.getRootVehicle() != var7 && var7.getClass().getName().startsWith("ivf.")) {
               InteractionResult var8 = var7.interact(var1, InteractionHand.MAIN_HAND);
               if (var8.consumesAction()) {
                  var0.setCancellationResult(var8);
                  var0.setCanceled(true);
               }
            }
         }
      }
   }

   public static InteractionResult handOver(Player var0, Entity var1, InteractionHand var2) {
      if (var2 == InteractionHand.MAIN_HAND && isVehicle(var1)) {
         ItemStack var3 = var0.getMainHandItem();
         if (isNokia(var3) && var0.isPassenger() && var1.getRootVehicle() == var0.getRootVehicle()) {
            phoneClicksPassed++;
            return InteractionResult.PASS;
         } else {
            return isC4(var3) && var0.isShiftKeyDown() ? InteractionResult.PASS : null;
         }
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void attack(AttackEntityEvent var0) {
      Player var1 = var0.getEntity();
      if (!var1.level().isClientSide && !var1.isShiftKeyDown() && isNokia(var1.getMainHandItem())) {
         if (var0.getTarget() instanceof Player var2 && var2 != var1 && wearsVest(var2) && var1 instanceof ServerPlayer var3) {
            FLPVC4Phone.beep(var3);
         }
      }
   }

   @SubscribeEvent
   public static void mount(EntityMountEvent var0) {
      if (var0.isMounting()
         && var0.getEntityMounting() instanceof ServerPlayer var1
         && isC4(var1.getMainHandItem())
         && vehicleOf(var0.getEntityBeingMounted()) != null) {
         hint(var1);
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      HINTED.remove(var0.getEntity().getUUID());
   }

   public static void resetHints() {
      HINTED.clear();
   }
}
