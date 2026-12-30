package com.flpv.mixin;

import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionWorld;
import com.tacz.guns.client.particle.BulletHoleParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {BulletHoleParticle.class},
   remap = false
)
public abstract class TaczBulletHoleParticleMixin {
   @Inject(
      method = {"shouldRemove"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flpv$keepDecalOnStructure(CallbackInfoReturnable<Boolean> var1) {
      Particle var2 = (Particle)(Object)this;
      Vec3 var3 = var2.getPos();
      if (StructureCollisionWorld.isMovementCollisionNear(Minecraft.getInstance().level, var3)) {
         var1.setReturnValue(false);
      }
   }

   @Inject(
      method = {"getSprite"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void flpv$useMaterialTextureForStructureHit(BlockPos var1, CallbackInfoReturnable<TextureAtlasSprite> var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.level != null) {
         if (var3.level.getBlockState(var1).isAir()) {
            Vec3 var4 = Vec3.atCenterOf(var1);
            FLPVStructures var5 = StructureCollisionWorld.structureNear(var3.level, var4);
            if (var5 != null) {
               BlockState var6 = materialState(var5);
               TextureAtlasSprite var7 = var3.getBlockRenderer().getBlockModelShaper().getTexture(var6, var3.level, var1);
               var2.setReturnValue(var7);
            }
         }
      }
   }

   private static BlockState materialState(FLPVStructures var0) {
      return switch (var0) {
         case SANDBAGS_LOW, SANDBAGS_WALL, SAND_BLOCKS -> Blocks.SAND.defaultBlockState();
         case AMMO, MAINTENANCE, RADIO, RADIO_RELAY_STATION -> Blocks.IRON_BLOCK.defaultBlockState();
         case MAIN_TENT_STRUCTURE -> Blocks.WHITE_WOOL.defaultBlockState();
         default -> Blocks.STONE.defaultBlockState();
      };
   }
}
