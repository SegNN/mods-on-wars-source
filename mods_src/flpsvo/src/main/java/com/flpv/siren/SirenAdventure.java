package com.flpv.siren;

import com.flpv.FLPV;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.item.FLPVItems;
import com.flpv.server.FLPVAdventureUse;
import com.flpv.server.FLPVBases;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class SirenAdventure {
   private SirenAdventure() {
   }

   public static boolean isSirenItem(ItemStack var0) {
      return var0 != null && !var0.isEmpty()
         ? FLPVItems.S40_SIREN.isPresent() && var0.is((Item)FLPVItems.S40_SIREN.get())
            || FLPVItems.SIREN_PANEL.isPresent() && var0.is((Item)FLPVItems.SIREN_PANEL.get())
         : false;
   }

   public static boolean placeAllowed(EntityPlaceEvent var0) {
      BlockState var1 = var0.getPlacedBlock();
      if (!(var1.getBlock() instanceof SirenBlock) && !(var1.getBlock() instanceof SirenPanelBlock)) {
         return false;
      } else if (var0.getEntity() instanceof ServerPlayer var2) {
         BlockPos var8 = var0.getPos();
         FLPVTeam var4 = SirenAlarm.sideOf(var2.getUUID());

         for (MapBase var6 : FLPVBases.all()) {
            if (!(var8.getX() < var6.minX())
               && !(var8.getX() > var6.maxX())
               && !(var8.getZ() < var6.minZ())
               && !(var8.getZ() > var6.maxZ())) {
               FLPVTeam var7 = var6.team() == MapBase.Team.BLUE ? FLPVTeam.BLUE : FLPVTeam.RED;
               if (var7 != var4) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onUse(RightClickBlock var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!var1.isSpectator() && !var1.getAbilities().mayBuild) {
            InteractionHand var8 = var0.getHand();
            ItemStack var3 = var1.getItemInHand(var8);
            if (isSirenItem(var3)) {
               BlockState var4 = var1.level().getBlockState(var0.getPos());
               if (var1.isSecondaryUseActive() || !(var4.getBlock() instanceof SirenBlock) && !(var4.getBlock() instanceof SirenPanelBlock)) {
                  InteractionResult var5;
                  try {
                     var5 = FLPVAdventureUse.use(var1, var8, var0.getHitVec());
                  } catch (Throwable var7) {
                     FLPV.LOGGER.warn("A siren could not be placed by {}: {}", var1.getGameProfile().getName(), var7.toString());
                     return;
                  }

                  if (!var5.consumesAction()) {
                     var1.displayClientMessage(Component.literal("§cЗдесь нельзя ставить: база, зона спавна или место занято."), true);
                  } else {
                     var0.setCanceled(true);
                     var0.setCancellationResult(var5);
                  }
               }
            }
         }
      }
   }
}
