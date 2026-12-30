package com.flpv.explosives.event;

import com.flpv.compat.MtsProjectileCompat;
import com.flpv.explosives.entity.BaseMineEntity;
import com.flpv.explosives.entity.IDefusableMine;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "explosives",
   bus = Bus.FORGE
)
public class MineEventHandler {
   private static final List<MineEventHandler.PendingMineExplosion> PENDING_MINE_EXPLOSIONS = new ArrayList<>();

   public static void markMineExplosion(Level var0, double var1, double var3, double var5) {
      if (!var0.isClientSide) {
         PENDING_MINE_EXPLOSIONS.add(new MineEventHandler.PendingMineExplosion(var0.dimension(), new Vec3(var1, var3, var5)));
      }
   }

   @SubscribeEvent
   public static void onEntityInteract(EntityInteract var0) {
      Player var1 = var0.getEntity();
      Entity var2 = var0.getTarget();
      InteractionHand var3 = var0.getHand();
      ItemStack var4 = var1.getItemInHand(var3);
      if (var2 instanceof IDefusableMine var5 && var4.getItem() instanceof ShovelItem && !var1.level().isClientSide) {
         if (!var5.isBuried() && var5.canBeDefused()) {
            var5.setBuried(true);
            var1.displayClientMessage(Component.literal("Мина закопана!").withStyle(ChatFormatting.GREEN), true);
            var4.hurtAndBreak(1, var1, var1x -> var1x.broadcastBreakEvent(var3));
            var0.setCanceled(true);
         } else if (var5.isBuried()) {
            var5.setBuried(false);
            var1.displayClientMessage(Component.literal("Мина откопана!").withStyle(ChatFormatting.YELLOW), true);
            var4.hurtAndBreak(1, var1, var1x -> var1x.broadcastBreakEvent(var3));
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void onMineExplosionDetonate(Detonate var0) {
      if (isMineExplosion(var0)) {
         var0.getAffectedEntities().removeIf(MtsProjectileCompat::isMtsBuilderEntity);
      }
   }

   private static boolean isMineExplosion(Detonate var0) {
      Vec3 var1 = var0.getExplosion().getPosition();
      if (consumeMarkedMineExplosion(var0.getLevel().dimension(), var1)) {
         return true;
      } else {
         Entity var2 = var0.getExplosion().getDirectSourceEntity();
         if (var2 instanceof BaseMineEntity) {
            return true;
         } else {
            LivingEntity var3 = var0.getExplosion().getIndirectSourceEntity();
            if ((Object)var3 instanceof BaseMineEntity) {
               return true;
            } else {
               AABB var4 = new AABB(var1, var1).inflate(2.0);
               return !var0.getLevel().getEntitiesOfClass(BaseMineEntity.class, var4).isEmpty();
            }
         }
      }
   }

   private static boolean consumeMarkedMineExplosion(ResourceKey<Level> var0, Vec3 var1) {
      Iterator var2 = PENDING_MINE_EXPLOSIONS.iterator();

      while (var2.hasNext()) {
         MineEventHandler.PendingMineExplosion var3 = (MineEventHandler.PendingMineExplosion)var2.next();
         if (var3.dimension.equals(var0) && var3.position.distanceToSqr(var1) <= 4.0) {
            var2.remove();
            return true;
         }
      }

      return false;
   }

   private static class PendingMineExplosion {
      private final ResourceKey<Level> dimension;
      private final Vec3 position;

      private PendingMineExplosion(ResourceKey<Level> var1, Vec3 var2) {
         this.dimension = var1;
         this.position = var2;
      }
   }
}
