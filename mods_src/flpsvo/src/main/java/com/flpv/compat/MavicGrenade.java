package com.flpv.compat;

import com.flpv.apps.FLPVApps;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.entity.GrenadeEntity;
import com.flpv.explosives.item.GrenadeItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.FLPVPacketLimiter;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class MavicGrenade {
   public static final String APP = "mavic";
   public static final int C_DROP = 1;
   public static final int S_HANGS = 1;
   private static final ResourceLocation DRONE = new ResourceLocation("fullfud", "camera_drone");
   private static final String KEY = "flpv_grenade";
   private static final int FUSE = 600;
   private static EntityType<?> type;
   private static boolean looked;
   private static Method pilot;
   private static Method flying;

   private MavicGrenade() {
   }

   public static boolean isMavic(Entity var0) {
      if (!looked) {
         looked = true;
         if (ForgeRegistries.ENTITY_TYPES.containsKey(DRONE)) {
            type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(DRONE);
         }
      }

      return type != null && var0 != null && var0.getType() == type;
   }

   private static boolean flies(Entity var0) {
      try {
         if (flying == null) {
            flying = var0.getClass().getMethod("isFlying");
         }

         return (Boolean)flying.invoke(var0);
      } catch (ReflectiveOperationException var2) {
         return true;
      }
   }

   private static Object pilotOf(Entity var0) {
      try {
         if (pilot == null) {
            pilot = var0.getClass().getMethod("resolvePilot");
         }

         return pilot.invoke(var0);
      } catch (ReflectiveOperationException var2) {
         return null;
      }
   }

   public static ItemStack hangs(Entity var0) {
      CompoundTag var1 = var0.getPersistentData();
      return var1.contains("flpv_grenade") ? ItemStack.of(var1.getCompound("flpv_grenade")) : ItemStack.EMPTY;
   }

   private static void hang(Entity var0, ItemStack var1) {
      if (var1.isEmpty()) {
         var0.getPersistentData().remove("flpv_grenade");
      } else {
         var0.getPersistentData().put("flpv_grenade", var1.save(new CompoundTag()));
      }

      if (var0.level().getServer() != null) {
         for (ServerPlayer var3 : var0.level().getServer().getPlayerList().getPlayers()) {
            if (var3.level() == var0.level()) {
               tell(var3, var0, var1);
            }
         }
      }
   }

   private static void tell(ServerPlayer var0, Entity var1, ItemStack var2) {
      FLPVApps.send(var0, "mavic", 1, var2x -> {
         var2x.writeVarInt(var1.getId());
         var2x.writeItem(var2);
      });
   }

   @SubscribeEvent
   public static void onTracked(StartTracking var0) {
      if (isMavic(var0.getTarget()) && var0.getEntity() instanceof ServerPlayer var1) {
         ItemStack var3 = hangs(var0.getTarget());
         if (!var3.isEmpty()) {
            tell(var1, var0.getTarget(), var3);
         }
      }
   }

   @SubscribeEvent
   public static void onTouched(EntityInteract var0) {
      Entity var1 = var0.getTarget();
      if (var0.getHand() == InteractionHand.MAIN_HAND && isMavic(var1) && var0.getEntity() instanceof ServerPlayer var2) {
         ItemStack var7 = var2.getMainHandItem();
         ItemStack var4 = hangs(var1);
         boolean var5 = var7.getItem() instanceof GrenadeItem;
         if ((var5 || var7.isEmpty() && !var4.isEmpty()) && !flies(var1)) {
            var0.setCanceled(true);
            var0.setCancellationResult(InteractionResult.SUCCESS);
            if (var5) {
               String var6 = FLPVUnitPerks.droneUseRefusal(var2, true);
               if (var6 == null && !var4.isEmpty()) {
                  var6 = "На дроне уже висит граната. Снять: ПКМ пустой рукой.";
               }

               if (var6 != null) {
                  var2.displayClientMessage(Component.literal("§c" + var6), true);
                  return;
               }

               hang(var1, var7.copyWithCount(1));
               if (!var2.getAbilities().instabuild) {
                  var7.shrink(1);
               }

               var2.displayClientMessage(Component.literal("§aГраната закреплена. §fСброс в полёте: клавиша B"), true);
            } else {
               hang(var1, ItemStack.EMPTY);
               if (!var2.getInventory().add(var4)) {
                  var2.drop(var4, false);
               }

               var2.displayClientMessage(Component.literal("§fГраната снята"), true);
            }

            var2.level().playSound(null, var1.getX(), var1.getY(), var1.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.6F, 1.3F);
         }
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1 && FLPVPacketLimiter.allow(var0, "mavic", 4.0, 8.0)) {
         UUID var3 = var2.readUUID();
         Entity var4 = var0.serverLevel().getEntity(var3);
         if (isMavic(var4)
            && var4.isAlive()
            && var0.isAlive()
            && !var0.isSpectator()
            && !FLPVKnockState.isKnocked(var0.getUUID())
            && flies(var4)
            && pilotOf(var4) == var0) {
            ItemStack var5 = hangs(var4);
            if (var5.getItem() instanceof GrenadeItem var6) {
               hang(var4, ItemStack.EMPTY);
               GrenadeEntity var8 = new GrenadeEntity(
                  (EntityType<? extends ThrowableItemProjectile>)Explosives.GRENADE_ENTITY.get(),
                  var4.getX(),
                  var4.getY() - 0.25,
                  var4.getZ(),
                  var4.level()
               );
               var8.setOwner(var0);
               var8.setItem(var5);
               var8.setConfiguration(
                  600,
                  true,
                  var6.getShrapnelCount(),
                  var6.getShrapnelDamage(),
                  var6.getShrapnelRange(),
                  var6.getBlastLethalRadius(),
                  var6.getBlastMaxRadius(),
                  var6.getShrapnelSpeedCap()
               );
               var8.letGoBy(var4);
               var8.setDeltaMovement(var4.getDeltaMovement());
               var4.level().addFreshEntity(var8);
               var4.level().playSound(null, var4.getX(), var4.getY(), var4.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.7F, 1.5F);
            }
         }
      }
   }
}
