package com.flpv.face;

import com.flpv.apps.FLPVApps;
import com.flpv.item.EnergyDrinkItem;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.server.combat.FLPVCombatDamagePipeline;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVDrinks {
   public static final int BOOST_TICKS = 600;
   public static final int BOOST_LEVEL = 1;
   private static final double RANGE = 48.0;
   private static final String LAST = "flpvDrinkLast";
   private static final String ROW = "flpvDrinkRow";
   private static final Map<UUID, FLPVDrinks.Drink> DRINKING = new ConcurrentHashMap<>();
   private static final ResourceKey<DamageType> HEART = ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("flpv", "heart"));

   private FLPVDrinks() {
   }

   public static boolean drinking(ServerPlayer var0) {
      return DRINKING.containsKey(var0.getUUID());
   }

   public static void start(ServerPlayer var0, EnergyDrinkItem var1) {
      if (!DRINKING.containsKey(var0.getUUID())) {
         if (!can(var0)) {
            FLPVApps.send(var0, "face", 4, var1x -> {
               var1x.writeVarInt(var0.getId());
               var1x.writeByte(0);
            });
         } else {
            DRINKING.put(var0.getUUID(), new FLPVDrinks.Drink(var0.serverLevel().getGameTime(), var0.getInventory().selected, var1));
            tell(var0, var1.kind.ordinal() + 1);
         }
      }
   }

   private static boolean can(ServerPlayer var0) {
      return var0.isAlive() && !var0.isSpectator() && !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.handsTied(var0) && !EnergyDrinkItem.handsTaken(var0);
   }

   private static void stop(ServerPlayer var0) {
      if (DRINKING.remove(var0.getUUID()) != null) {
         tell(var0, 0);
      }
   }

   private static void tell(ServerPlayer var0, int var1) {
      for (ServerPlayer var3 : var0.serverLevel().players()) {
         if (var3 == var0 || !(var3.distanceToSqr(var0) > 2304.0)) {
            FLPVApps.send(var3, "face", 4, var2 -> {
               var2.writeVarInt(var0.getId());
               var2.writeByte(var1);
            });
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         if (!DRINKING.isEmpty()) {
            tick(var1);
         }

         if (var1.tickCount % 20 == 0) {
            heart(var1);
         }
      }
   }

   static void tick(ServerPlayer var0) {
      FLPVDrinks.Drink var1 = DRINKING.get(var0.getUUID());
      if (var1 != null) {
         ItemStack var2 = var0.getMainHandItem();
         if (can(var0) && var0.getInventory().selected == var1.slot && var2.is(var1.can)) {
            if (var0.serverLevel().getGameTime() - var1.since >= DrinkTimeline.DONE_AT) {
               DRINKING.remove(var0.getUUID());
               if (!var0.getAbilities().instabuild) {
                  var2.shrink(1);
               }

               var0.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1, false, false, true));
               int var3 = count(var0);
               if (var3 < 6 || !stop(var0, var3)) {
                  var0.displayClientMessage(
                     var3 > 3
                        ? Component.translatable("flpv.drink.near", new Object[]{var3, 6})
                        : Component.translatable(var3 == 3 ? "flpv.drink.over" : (var3 == 2 ? "flpv.drink.second" : "flpv.drink.done")),
                     true
                  );
               }
            }
         } else {
            stop(var0);
         }
      }
   }

   private static boolean stop(ServerPlayer var0, int var1) {
      Optional var2 = var0.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(HEART);
      DamageSource var3 = var2.isPresent() ? new DamageSource((Holder)var2.get()) : var0.damageSources().generic();
      if (!var0.isCreative() && !var0.isSpectator()) {
         var0.getCombatTracker().recordDamage(var3, var0.getHealth());
      }

      FLPVCombatDamagePipeline.killPlayerCleanly(var0, var3);
      return !var0.isAlive();
   }

   private static int count(ServerPlayer var0) {
      CompoundTag var1 = var0.getPersistentData();
      long var2 = var0.serverLevel().getGameTime();
      long var4 = var2 - var1.getLong("flpvDrinkLast");
      int var6 = var1.getInt("flpvDrinkRow") > 0 && var4 >= 0L && var4 < 2400L ? var1.getInt("flpvDrinkRow") + 1 : 1;
      var1.putInt("flpvDrinkRow", var6);
      var1.putLong("flpvDrinkLast", var2);
      heart(var0);
      return var6;
   }

   private static void heart(ServerPlayer var0) {
      CompoundTag var1 = var0.getPersistentData();
      int var2 = var1.getInt("flpvDrinkRow");
      if (var2 != 0) {
         long var3 = var0.serverLevel().getGameTime() - var1.getLong("flpvDrinkLast");
         if (var3 >= 0L && var3 < 2400L) {
            if (var2 >= 3) {
               HeartRace.set(var0, true);
            }
         } else {
            var1.remove("flpvDrinkRow");
            var1.remove("flpvDrinkLast");
            if (HeartRace.on(var0)) {
               HeartRace.set(var0, false);
               var0.displayClientMessage(Component.translatable("flpv.drink.calm"), true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         DRINKING.remove(var1.getUUID());
      }
   }

   public static void testTick(ServerPlayer var0) {
      tick(var0);
   }

   public static int testCount(ServerPlayer var0) {
      return count(var0);
   }

   public static void testPast(ServerPlayer var0, int var1) {
      var0.getPersistentData().putLong("flpvDrinkLast", var0.serverLevel().getGameTime() - var1);
      heart(var0);
   }

   private record Drink(long since, int slot, EnergyDrinkItem can) {
   }
}
