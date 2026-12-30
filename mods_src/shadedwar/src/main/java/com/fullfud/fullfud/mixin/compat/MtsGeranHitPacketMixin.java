package com.fullfud.fullfud.mixin.compat;

import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.common.entity.Geran5RayTrace;
import com.fullfud.fullfud.core.MtsGeranHitBridge;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.mcinterface.AWrapperWorld;
import minecrafttransportsimulator.mcinterface.IWrapperEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"minecrafttransportsimulator.packets.instances.PacketEntityBulletHitExternalEntity"},
   remap = false
)
public abstract class MtsGeranHitPacketMixin {
   @Shadow
   @Final
   private UUID gunID;
   @Shadow
   @Final
   private UUID entityID;
   @Shadow
   @Final
   private double amount;
   @Unique
   private static final int FULLFUD_TRACE_MAGIC = 1196569928;
   @Unique
   private Geran5RayTrace fullfud$trace;

   @Inject(
      method = {"<init>(Lminecrafttransportsimulator/mcinterface/IWrapperEntity;Lminecrafttransportsimulator/baseclasses/Damage;)V"},
      at = {@At("RETURN")},
      require = 1
   )
   private void fullfud$capture(IWrapperEntity entity, Damage damage, CallbackInfo ci) {
      this.fullfud$trace = MtsGeranHitBridge.trace(entity);
   }

   @Inject(
      method = {"writeToBuffer"},
      at = {@At("RETURN")},
      require = 1
   )
   private void fullfud$writeTrace(ByteBuf buffer, CallbackInfo ci) {
      if (this.fullfud$trace != null) {
         buffer.writeInt(1196569928);
         this.fullfud$trace.write(buffer);
      }
   }

   @Inject(
      method = {"<init>(Lio/netty/buffer/ByteBuf;)V"},
      at = {@At("RETURN")},
      require = 1
   )
   private void fullfud$readTrace(ByteBuf buffer, CallbackInfo ci) {
      if (buffer.readableBytes() >= 93 && buffer.getInt(buffer.readerIndex()) == 1196569928) {
         buffer.readInt();
         this.fullfud$trace = Geran5RayTrace.read(buffer);
      }
   }

   @Inject(
      method = {"handle"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 1
   )
   private void fullfud$applyTrace(AWrapperWorld world, CallbackInfo ci) {
      if (MtsGeranHitBridge.unwrap(world.getExternalEntity(this.entityID)) instanceof Geran5Entity geran) {
         MtsGeranHitBridge.attackReported(geran, world.getBulletGun(this.gunID), this.amount, this.fullfud$trace);
         ci.cancel();
      }
   }
}
