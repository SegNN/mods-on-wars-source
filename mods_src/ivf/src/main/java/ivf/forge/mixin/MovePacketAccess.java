package ivf.forge.mixin;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ServerboundMovePlayerPacket.class})
public interface MovePacketAccess {
   @Accessor("hasPos")
   boolean ivf$hasPos();

   @Mutable
   @Accessor("x")
   void ivf$setX(double var1);

   @Mutable
   @Accessor("y")
   void ivf$setY(double var1);

   @Mutable
   @Accessor("z")
   void ivf$setZ(double var1);
}
