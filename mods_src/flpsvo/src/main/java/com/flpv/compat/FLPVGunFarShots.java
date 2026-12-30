package com.flpv.compat;

import com.flpv.network.FLPVGunFarShotS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.tacz.guns.sound.SoundManager;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVGunFarShots {
   private FLPVGunFarShots() {
   }

   public static void send(LivingEntity var0, int var1, ResourceLocation var2, String var3) {
      boolean var4 = SoundManager.SILENCE_3P_SOUND.equals(var3);
      if (var1 > 64 && var2 != null && (var4 || SoundManager.SHOOT_3P_SOUND.equals(var3)) && var0.level() instanceof ServerLevel var5) {
         List var12 = var0 instanceof ServerPlayer && !(var0 instanceof FakePlayer)
            ? var5.getChunkSource().chunkMap.getPlayers(new ChunkPos(var0.blockPosition()), false)
            : List.of();
         FLPVGunFarShotS2CPacket var7 = null;

         for (ServerPlayer var9 : var5.players()) {
            double var10 = var9.distanceToSqr(var0);
            if (!(var10 < 4096.0) && !(var10 > (double)var1 * var1) && !var12.contains(var9)) {
               if (var7 == null) {
                  var7 = new FLPVGunFarShotS2CPacket(var0.getId(), (float)var0.getX(), (float)var0.getEyeY(), (float)var0.getZ(), var2, var4, var1);
               }

               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var9), var7);
            }
         }
      }
   }
}
