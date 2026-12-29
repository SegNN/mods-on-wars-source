package me.cortex.voxy.client.mixin.sodium;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import me.cortex.voxy.client.ICheekyClientChunkCache;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.VoxyRenderSystem;
import me.cortex.voxy.common.world.service.VoxelIngestService;
import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import me.jellysquid.mods.sodium.client.render.chunk.compile.executor.ChunkBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.data.BuiltSectionInfo;
import me.jellysquid.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.core.SectionPos;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {RenderSectionManager.class},
   remap = false
)
public class MixinRenderSectionManager {
   @Unique
   private static final boolean BOBBY_INSTALLED = FabricLoader.getInstance().isModLoaded("bobby");
   @Shadow
   @Final
   private ClientLevel world;
   @Shadow
   @Final
   private ChunkBuilder builder;
   @Unique
   private long cachedChunkPos = -1L;
   @Unique
   private int cachedChunkStatus;
   @Unique
   private int bottomSectionY;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void voxy$resetChunkTracker(ClientLevel level, int renderDistance, CommandList commandList, CallbackInfo ci) {
      if (level.levelRenderer != null) {
         VoxyRenderSystem system = ((IGetVoxyRenderSystem)level.levelRenderer).voxy$getRenderSystem();
         if (system != null) {
            system.chunkBoundRenderer.reset();
         }
      }

      this.bottomSectionY = this.world.getMinBuildHeight() >> 4;
   }

   @Inject(
      method = {"onChunkRemoved"},
      at = {@At("HEAD")}
   )
   private void voxy$injectIngest(int x, int z, CallbackInfo ci) {
      if (VoxyConfig.CONFIG.ingestEnabled && !BOBBY_INSTALLED) {
         ICheekyClientChunkCache cccm = (ICheekyClientChunkCache)this.world.getChunkSource();
         if (cccm != null) {
            LevelChunk chunk = cccm.voxy$cheekyGetChunk(x, z);
            if (chunk != null) {
               VoxelIngestService.tryAutoIngestChunk(chunk);
            }
         }
      }
   }

   @Inject(
      method = {"onChunkAdded"},
      at = {@At("HEAD")}
   )
   private void voxy$ingestOnAdd(int x, int z, CallbackInfo ci) {
      if (this.world.levelRenderer != null && VoxyConfig.CONFIG.ingestEnabled) {
         ClientChunkCache cccm = this.world.getChunkSource();
         if (cccm != null) {
            LevelChunk chunk = cccm.getChunk(x, z, ChunkStatus.FULL, false);
            if (chunk != null) {
               VoxelIngestService.tryAutoIngestChunk(chunk);
            }
         }
      }
   }

   @Redirect(
      method = {"updateSectionInfo"},
      at = @At(
         value = "INVOKE",
         target = "Lme/jellysquid/mods/sodium/client/render/chunk/RenderSection;setInfo(Lme/jellysquid/mods/sodium/client/render/chunk/data/BuiltSectionInfo;)V"
      )
   )
   private void voxy$updateOnUpload(RenderSection instance, BuiltSectionInfo info) {
      boolean wasBuilt = instance.getFlags() != 0;
      int flags = instance.getFlags();
      instance.setInfo(info);
      if (wasBuilt != (instance.getFlags() != 0)) {
         flags |= instance.getFlags();
         if (flags != 0) {
            VoxyRenderSystem system = ((IGetVoxyRenderSystem)this.world.levelRenderer).voxy$getRenderSystem();
            if (system != null) {
               int x = instance.getChunkX();
               int y = instance.getChunkY();
               int z = instance.getChunkZ();
               if (wasBuilt && VoxyConfig.CONFIG.ingestEnabled) {
                  Long2IntOpenHashMap tracker = ((AccessorChunkTracker)ChunkTrackerHolder.get(this.world)).getChunkStatus();
                  long key = ChunkPos.asLong(x, z);
                  if (key != this.cachedChunkPos) {
                     this.cachedChunkPos = key;
                     this.cachedChunkStatus = tracker.getOrDefault(key, 0);
                  }

                  if (this.cachedChunkStatus == 3) {
                     LevelChunkSection section = this.world.getChunk(x, z).getSection(y - this.bottomSectionY);
                     LevelLightEngine lp = this.world.getLightEngine();
                     SectionPos csp = SectionPos.of(x, y, z);
                     DataLayer blp = lp.getLayerListener(LightLayer.BLOCK).getDataLayerData(csp);
                     DataLayer slp = lp.getLayerListener(LightLayer.SKY).getDataLayerData(csp);
                     VoxelIngestService.rawIngest(
                        system.getEngine(), section, x, y, z, blp == null ? null : blp.copy(), slp == null ? null : slp.copy()
                     );
                  }
               }

               long pos = SectionPos.asLong(x, y, z);
               if (wasBuilt) {
                  system.chunkBoundRenderer.removeSection(pos);
               } else {
                  system.chunkBoundRenderer.addSection(pos);
                  if (VoxyConfig.CONFIG.ingestEnabled) {
                     Long2IntOpenHashMap trackerx = ((AccessorChunkTracker)ChunkTrackerHolder.get(this.world)).getChunkStatus();
                     long keyx = ChunkPos.asLong(x, z);
                     if (keyx != this.cachedChunkPos) {
                        this.cachedChunkPos = keyx;
                        this.cachedChunkStatus = trackerx.getOrDefault(keyx, 0);
                     }

                     if (this.cachedChunkStatus == 3) {
                        LevelChunkSection section = this.world.getChunk(x, z).getSection(y - this.bottomSectionY);
                        LevelLightEngine lp = this.world.getLightEngine();
                        SectionPos csp = SectionPos.of(x, y, z);
                        DataLayer blp = lp.getLayerListener(LightLayer.BLOCK).getDataLayerData(csp);
                        DataLayer slp = lp.getLayerListener(LightLayer.SKY).getDataLayerData(csp);
                        VoxelIngestService.rawIngest(
                           system.getEngine(), section, x, y, z, blp == null ? null : blp.copy(), slp == null ? null : slp.copy()
                        );
                     }
                  }
               }
            }
         }
      }
   }
}
