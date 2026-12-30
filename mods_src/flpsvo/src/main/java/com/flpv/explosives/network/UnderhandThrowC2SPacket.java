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

public class UnderhandThrowC2SPacket {
   private final int durationTicks;

   public UnderhandThrowC2SPacket(int var1) {
      this.durationTicks = var1;
   }

   public static void encode(UnderhandThrowC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeVarInt(var0.durationTicks);
   }

   public static UnderhandThrowC2SPacket decode(FriendlyByteBuf var0) {
      return new UnderhandThrowC2SPacket(var0.readVarInt());
   }

   public static void handle(UnderhandThrowC2SPacket var0, Supplier<Context> var1) {
      ((Context)var1.get())
         .enqueueWork(
            () -> {
               ServerPlayer var2 = ((Context)var1.get()).getSender();
               if (var2 != null && FLPVAuthStorage.isAuthenticated(var2.getUUID()) && !var2.isSpectator() && !FLPVServerEvents.isPlayerKnocked(var2.getUUID())) {
                  ItemStack var3 = var2.getMainHandItem();
                  if (var2.getCooldowns().isOnCooldown(var3.getItem())) {
                     return;
                  }

                  if (var3.getItem() instanceof GrenadeItem var5) {
                     GrenadeEntity var6 = new GrenadeEntity(
                        (EntityType<? extends ThrowableItemProjectile>)Explosives.GRENADE_ENTITY.get(), var2, var2.level()
                     );
                     var6.setItem(var3.copyWithCount(1));
                     int var7 = Math.max(0, Math.min(var0.durationTicks, 120));
                     int var8 = Math.max(20, var5.getFuseTime() - var7);
                     var6.setConfiguration(
                        var8,
                        var5.isImpact(),
                        var5.getShrapnelCount(),
                        var5.getShrapnelDamage(),
                        var5.getShrapnelRange(),
                        var5.getBlastLethalRadius(),
                        var5.getBlastMaxRadius(),
                        var5.getShrapnelSpeedCap()
                     );
                     float var9 = Math.min(0.2F + var7 / 40.0F, 0.9F);
                     float var10 = -10.0F;
                     float var11 = 0.15F;
                     var6.shootFromRotation(var2, var10, var2.getYRot(), 0.0F, var9, var11);
                     var2.level().addFreshEntity(var6);
                     if (!var2.getAbilities().instabuild) {
                        var3.shrink(1);
                     }

                     var2.getCooldowns().addCooldown(var3.getItem(), 10);
                  }
               }
            }
         );
      ((Context)var1.get()).setPacketHandled(true);
   }
}
