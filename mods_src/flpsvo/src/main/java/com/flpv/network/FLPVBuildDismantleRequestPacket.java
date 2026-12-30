package com.flpv.network;

import com.flpv.FLPV;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBuild;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVBuildDismantleRequestPacket(long structureId) {
   public static void encode(FLPVBuildDismantleRequestPacket var0, FriendlyByteBuf var1) {
      var1.writeLong(var0.structureId);
   }

   public static FLPVBuildDismantleRequestPacket decode(FriendlyByteBuf var0) {
      return new FLPVBuildDismantleRequestPacket(var0.readLong());
   }

   public static void handle(FLPVBuildDismantleRequestPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(() -> {
         try {
            ServerPlayer var2x = var2.getSender();
            if (var2x == null || !FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               return;
            }

            ServerLevel var3 = var2x.serverLevel();
            FLPVBuild.PlacedStructureState var4 = FLPVBuild.findPlacedById(var0.structureId);
            if (var4 != null) {
               double var5 = var2x.getX() - var4.x;
               double var7 = var2x.getY() - var4.y;
               double var9 = var2x.getZ() - var4.z;
               if (var5 * var5 + var7 * var7 + var9 * var9 > 100.0) {
                  return;
               }

               if (MtsProjectileCompat.isPosInBase(var4.x, var4.z) || MtsProjectileCompat.isPosInBase(var2x.getX(), var2x.getZ())) {
                  var2x.sendSystemMessage(Component.literal("§cНельзя демонтировать постройки на главной базе!"));
                  return;
               }

               if (!FLPVBuild.isStructureOwnerOrAdmin(var2x, var4)) {
                  var2x.sendSystemMessage(Component.literal("§cУ вас нет прав для демонтажа этой постройки!"));
                  return;
               }

               String var11 = var4.structure.title();
               if (FLPVBuild.removePlaced(var3, var4, true)) {
                  var3.playSound(null, var4.x, var4.y, var4.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F);
                  var3.sendParticles(ParticleTypes.CRIT, var4.x, var4.y + 1.0, var4.z, 20, 0.5, 0.5, 0.5, 0.1);
                  var2x.sendSystemMessage(Component.literal("§aПостройка " + var11 + " успешно демонтирована."));
               }
            }
         } catch (Throwable var12) {
            FLPV.LOGGER.error("FLPV: dismantle request failed", var12);
         }
      });
      var2.setPacketHandled(true);
   }
}
