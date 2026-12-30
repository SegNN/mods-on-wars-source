package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVOreNodes;
import com.flpv.ivf.IvfFleet;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPalkaBot {
   private static final String TAG = "flpv_palkabot";

   private FLPVPalkaBot() {
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("palkabot").requires(var0x -> var0x.hasPermission(2)))
               .executes(
                  var0x -> {
                     ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
                     ItemStack var2 = new ItemStack(Items.STICK);
                     CompoundTag var3 = var2.getOrCreateTag();
                     var3.putBoolean("flpv_palkabot", true);
                     var2.setHoverName(Component.literal("Палка удаления").withStyle(ChatFormatting.RED));
                     if (!var1.getInventory().add(var2)) {
                        var1.drop(var2, false);
                     }

                     var1.sendSystemMessage(
                        Component.literal(
                           "§c[Палка] Удаляет всё, кроме игроков: ударь или нажми ПКМ по NPC, боту, технике, стойке. Станок, постройка, жила руды: наведись и нажми ЛКМ или ПКМ."
                        )
                     );
                     return 1;
                  }
               )
         );
   }

   public static boolean isStick(ItemStack var0) {
      return var0.is(Items.STICK) && var0.hasTag() && var0.getTag().getBoolean("flpv_palkabot");
   }

   private static ServerPlayer holder(Player var0) {
      return var0 instanceof ServerPlayer var1 && isStick(var1.getMainHandItem()) && var1.hasPermissions(2) ? var1 : null;
   }

   private static boolean firstThisTick(ServerPlayer var0) {
      long var1 = var0.level().getGameTime();
      if (var0.getPersistentData().getLong("flpv_palka_t") == var1) {
         return false;
      } else {
         var0.getPersistentData().putLong("flpv_palka_t", var1);
         return true;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hit(AttackEntityEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2 && isStick(var2.getMainHandItem())) {
         var0.setCanceled(true);
         if (var2.hasPermissions(2) && firstThisTick(var2)) {
            removeEntity(var2, var0.getTarget());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useOnEntity(EntityInteract var0) {
      ServerPlayer var1 = holder(var0.getEntity());
      if (var1 != null) {
         var0.setCanceled(true);
         if (firstThisTick(var1)) {
            removeEntity(var1, var0.getTarget());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useOnEntityAt(EntityInteractSpecific var0) {
      ServerPlayer var1 = holder(var0.getEntity());
      if (var1 != null) {
         var0.setCanceled(true);
         if (firstThisTick(var1)) {
            removeEntity(var1, var0.getTarget());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void clickBlock(LeftClickBlock var0) {
      ServerPlayer var1 = holder(var0.getEntity());
      if (var1 != null) {
         var0.setCanceled(true);
         if (firstThisTick(var1)) {
            removeLookedAt(var1, var0.getPos());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useOnBlock(RightClickBlock var0) {
      ServerPlayer var1 = holder(var0.getEntity());
      if (var1 != null) {
         var0.setCanceled(true);
         if (firstThisTick(var1)) {
            removeLookedAt(var1, var0.getPos());
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void useStick(RightClickItem var0) {
      ServerPlayer var1 = holder(var0.getEntity());
      if (var1 != null) {
         var0.setCanceled(true);
         if (firstThisTick(var1)) {
            removeLookedAt(var1, null);
         }
      }
   }

   private static void removeEntity(ServerPlayer var0, Entity var1) {
      if (var1 != null) {
         if (var1 instanceof Player) {
            var0.displayClientMessage(Component.literal("§cПалка не удаляет игроков"), true);
         } else {
            Entity var2 = var1 instanceof LivingEntity ? null : IvfFleet.vehicleOf(var1);
            if (var2 != null && var2 != var1 && !(var2 instanceof Player)) {
               var1 = var2;
            }

            for (Entity var4 : var1.getPassengers()) {
               var4.stopRiding();
            }

            String var7 = var1.getName().getString();
            BlockPos var8 = var1.blockPosition();

            try {
               if (var2 != null) {
                  IvfFleet.remove(var1);
               }
            } catch (Throwable var6) {
            }

            if (!var1.isRemoved()) {
               var1.discard();
            }

            done(var0, var7, var8);
         }
      }
   }

   private static void removeLookedAt(ServerPlayer var0, BlockPos var1) {
      String var2 = FLPVFactoryPlant.removeMachineLookedAt(var0);
      if (var2 != null) {
         done(var0, "станок " + var2, var0.blockPosition());
      } else {
         String var3 = removeStructure(var0);
         if (var3 != null) {
            done(var0, "постройка " + var3, var0.blockPosition());
         } else if (var1 != null && var0.level() instanceof ServerLevel var4 && FLPVOreNodes.removeNode(var4, var1)) {
            done(var0, "жила руды", var1);
         } else {
            var0.displayClientMessage(Component.literal("§7[Палка] Здесь нечего удалять"), true);
         }
      }
   }

   private static String removeStructure(ServerPlayer var0) {
      try {
         Vec3 var1 = var0.getEyePosition(1.0F);
         Vec3 var2 = var1.add(var0.getViewVector(1.0F).scale(12.0));
         StructureCollisionWorld.StructureHit var3 = StructureCollisionWorld.raycastMovement(var0.level(), var1, var2);
         if (var3 == null) {
            return null;
         } else {
            FLPVBuild.PlacedStructureState var4 = FLPVBuild.findPlacedById(var3.structureId());
            if (var4 == null) {
               return null;
            } else {
               String var5 = var4.structure.title();
               return FLPVBuild.removePlaced(var0.level(), var4, true) ? var5 : null;
            }
         }
      } catch (Throwable var6) {
         FLPV.LOGGER.warn("[FLPV] /palkabot structure: {}", var6.toString());
         return null;
      }
   }

   private static void done(ServerPlayer var0, String var1, BlockPos var2) {
      var0.displayClientMessage(Component.literal("§a[Палка] Удалено: " + var1), true);
      FLPV.LOGGER
         .info(
            "[FLPV] /palkabot: {} removed {} at {} {} {}", new Object[]{var0.getGameProfile().getName(), var1, var2.getX(), var2.getY(), var2.getZ()}
         );
   }
}
