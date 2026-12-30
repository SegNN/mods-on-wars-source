package ivf.forge.mixin;

import ivf.forge.vehicle.StandingNetwork;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerGamePacketListenerImpl.class})
public abstract class StandingMoveMixin {
   @Inject(
      method = {"handleMovePlayer"},
      at = {@At("HEAD")}
   )
   private void ivf$onVehicle(ServerboundMovePlayerPacket packet, CallbackInfo callback) {
      ServerPlayer player = ((ServerGamePacketListenerImpl)(Object)this).player;
      if (player != null && player.getServer().isSameThread()) {
         MovePacketAccess access = (MovePacketAccess)packet;
         Vec3 target = StandingNetwork.movement(player, packet, access.ivf$hasPos());
         if (target != null) {
            access.ivf$setX(target.x);
            access.ivf$setY(target.y);
            access.ivf$setZ(target.z);
         }
      }
   }
}
