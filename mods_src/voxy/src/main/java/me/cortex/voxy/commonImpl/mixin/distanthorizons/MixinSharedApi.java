package me.cortex.voxy.commonImpl.mixin.distanthorizons;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.world.service.VoxelIngestService;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.seibel.distanthorizons.core.api.internal.SharedApi"},
   remap = false
)
public class MixinSharedApi {
   @Inject(
      method = {"queueChunkUpdate"},
      at = {@At(
         value = "NEW",
         target = "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateData;"
      )},
      remap = false
   )
   private static void beforeChunkUpdateCreation(
      Object chunkWrapper, ArrayList<?> neighborChunkList, Object dhLevel, boolean canGetNeighboringChunks, CallbackInfo ci
   ) {
      ChunkAccess chunkAccess = extractChunkAccess(chunkWrapper);
      if (chunkAccess != null) {
         if (chunkAccess instanceof LevelChunk wc) {
            if (VoxelIngestService.tryAutoIngestChunk(wc)) {
            }
         } else {
            Logger.error("DH MixinSharedApi: ChunkAccess is not LevelChunk: " + chunkAccess.getClass().getName());
         }
      }
   }

   private static ChunkAccess extractChunkAccess(Object chunkWrapper) {
      try {
         Method getChunk = chunkWrapper.getClass().getMethod("getChunk");
         Object chunk = getChunk.invoke(chunkWrapper);
         if (chunk instanceof ChunkAccess) {
            return (ChunkAccess)chunk;
         }

         Logger.error("DH MixinSharedApi: getChunk returned unexpected type: " + chunk.getClass().getName());
      } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException var4) {
         Logger.error("DH MixinSharedApi: Failed to inspect chunk wrapper " + chunkWrapper.getClass().getName(), var4);
      }

      return null;
   }
}
