package com.flpv.mixin;

import com.flpv.FLPV;
import com.flpv.block.FLPVBlocks;
import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionWorld;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityKineticBullet.class},
   remap = false,
   priority = 2000
)
public abstract class TaczBulletStructureCollisionMixin {
   private static final ThreadLocal<BlockState> FLPV$STRUCTURE_STATE = new ThreadLocal<>();

   @Inject(
      method = {"onBulletTick"},
      at = {@At("HEAD")}
   )
   private void flpv$clampTickToStructure(CallbackInfo var1) {
      EntityKineticBullet var2 = (EntityKineticBullet)(Object)this;
      if (!var2.level().isClientSide) {
         Vec3 var3 = var2.position();
         Vec3 var4 = var3.add(var2.getDeltaMovement());
         StructureCollisionWorld.StructureHit var5 = StructureCollisionWorld.raycastProjectile(var2.level(), var3, var4);
         if (var5 != null) {
            var2.setDeltaMovement(var5.location().subtract(var3));
            var2.discard();
            FLPV.LOGGER
               .debug("Stopped TACZ bullet {} at FLPV structure collider id={} location={}", new Object[]{var2.getId(), var5.structureId(), var5.location()});
         }
      }
   }

   @Inject(
      method = {"onHitBlock"},
      at = {@At("HEAD")}
   )
   private void flpv$markVirtualStructureHit(BlockHitResult var1, Vec3 var2, Vec3 var3, CallbackInfo var4) {
      FLPV$STRUCTURE_STATE.remove();
      if (var1 != null && var1.getType() != Type.MISS) {
         EntityKineticBullet var5 = (EntityKineticBullet)(Object)this;
         FLPVStructures var6 = StructureCollisionWorld.projectileStructureAt(var5.level(), var1.getLocation());
         if (var6 != null) {
            FLPV$STRUCTURE_STATE.set(materialBlockState(var6));
            var5.discard();
         }
      }
   }

   @ModifyArg(
      method = {"onHitBlock"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/tacz/guns/api/event/server/AmmoHitBlockEvent;<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/level/block/state/BlockState;Lcom/tacz/guns/entity/EntityKineticBullet;)V"
      ),
      index = 2
   )
   private BlockState flpv$reportStructureAsBlock(BlockState var1) {
      BlockState var2 = FLPV$STRUCTURE_STATE.get();
      return var2 != null ? var2 : var1;
   }

   @Inject(
      method = {"onHitBlock"},
      at = {@At("RETURN")}
   )
   private void flpv$clearVirtualStructureHit(BlockHitResult var1, Vec3 var2, Vec3 var3, CallbackInfo var4) {
      boolean var5 = FLPV$STRUCTURE_STATE.get() != null;
      FLPV$STRUCTURE_STATE.remove();
      if (var5) {
         EntityKineticBullet var6 = (EntityKineticBullet)(Object)this;
         if (!var6.isRemoved()) {
            var6.discard();
         }
      }
   }

   private static BlockState materialBlockState(FLPVStructures var0) {
      if (var0 == null) {
         return ((Block)FLPVBlocks.BUILD_COLLISION.get()).defaultBlockState();
      } else {
         return switch (var0) {
            case SANDBAGS_LOW, SANDBAGS_WALL, SAND_BLOCKS -> Blocks.SAND.defaultBlockState();
            case AMMO, MAINTENANCE, RADIO, RADIO_RELAY_STATION -> Blocks.IRON_BLOCK.defaultBlockState();
            case MAIN_TENT_STRUCTURE -> Blocks.WHITE_WOOL.defaultBlockState();
            default -> ((Block)FLPVBlocks.BUILD_COLLISION.get()).defaultBlockState();
         };
      }
   }
}
