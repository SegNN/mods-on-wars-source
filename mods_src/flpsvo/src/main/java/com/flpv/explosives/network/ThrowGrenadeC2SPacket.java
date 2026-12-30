package com.flpv.explosives.network;

import com.flpv.explosives.Explosives;
import com.flpv.explosives.entity.GrenadeEntity;
import com.flpv.explosives.item.GrenadeItem;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVServerEvents;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent.Context;

public class ThrowGrenadeC2SPacket {
   public static void encode(ThrowGrenadeC2SPacket var0, FriendlyByteBuf var1) {
   }

   public static ThrowGrenadeC2SPacket decode(FriendlyByteBuf var0) {
      return new ThrowGrenadeC2SPacket();
   }

   public static void handle(ThrowGrenadeC2SPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> {
               ServerPlayer var1x = ((Context)var1.get()).getSender();
               if (var1x != null
                  && FLPVAuthStorage.isAuthenticated(var1x.getUUID())
                  && !var1x.isSpectator()
                  && !FLPVServerEvents.isPlayerKnocked(var1x.getUUID())) {
                  ItemStack var2 = var1x.getMainHandItem();
                  if (var1x.getCooldowns().isOnCooldown(var2.getItem())) {
                     return;
                  }

                  if (var2.getItem() instanceof GrenadeItem var4) {
                     GrenadeEntity var5 = new GrenadeEntity(
                        (EntityType<? extends ThrowableItemProjectile>)Explosives.GRENADE_ENTITY.get(), var1x, var1x.level()
                     );
                     var5.setItem(var2.copyWithCount(1));
                     var5.setConfiguration(
                        var4.getFuseTime(),
                        var4.isImpact(),
                        var4.getShrapnelCount(),
                        var4.getShrapnelDamage(),
                        var4.getShrapnelRange(),
                        var4.getBlastLethalRadius(),
                        var4.getBlastMaxRadius(),
                        var4.getShrapnelSpeedCap()
                     );
                     float var6 = 0.6F;
                     float var7 = -10.0F;
                     float var8 = 0.1F;
                     var5.shootFromRotation(var1x, var7, var1x.getYRot(), 0.0F, var6, var8);
                     var1x.level().addFreshEntity(var5);
                     if (!var1x.getAbilities().instabuild) {
                        var2.shrink(1);
                     }

                     var1x.getCooldowns().addCooldown(var2.getItem(), 10);
                  }
               }
            }
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
