package com.flpv.inbound.grid;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.registry.ModAttachments;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLongArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Strategy;
import net.minecraftforge.event.level.ChunkDataEvent.Load;
import net.minecraftforge.event.level.ChunkDataEvent.Save;

public final class ChunkSaves {
   private static final Codec<PalettedContainer<BlockState>> BLOCK_STATES = PalettedContainer.codecRW(
      Block.BLOCK_STATE_REGISTRY, BlockState.CODEC, Strategy.SECTION_STATES, Blocks.AIR.defaultBlockState()
   );
   private static final String BLOCK_TICKS = "block_ticks";
   private static final String TWIN_PREFIX = "flpv:unlit_";
   private static boolean failureLogged;
   private static boolean foreignLogged;
   public static final int OFF_THREAD = 0;
   public static final int COPY = 1;
   private static final AtomicLongArray FOREIGN_READS = new AtomicLongArray(2);
   private static final AtomicIntegerArray FOREIGN_LOGGED = new AtomicIntegerArray(2);

   private ChunkSaves() {
   }

   public static void onSave(Save var0) {
      if (var0.getChunk() instanceof LevelChunk var2 && var0.getLevel() instanceof ServerLevel) {
         if (ChunkLights.anyUnlit(var2.getSections())) {
            CompoundTag var3 = var0.getData();
            if (var3.contains("sections", 9)) {
               ListTag var4 = var3.getList("sections", 10);

               try {
                  boolean var5 = false;

                  for (int var6 = 0; var6 < var4.size(); var6++) {
                     CompoundTag var7 = var4.getCompound(var6);
                     if (var7.contains("Y", 99) && var7.contains("block_states", 10)) {
                        int var8 = var2.getSectionIndexFromSectionY(var7.getByte("Y"));
                        if (var8 >= 0 && var8 < var2.getSectionsCount()) {
                           LevelChunkSection var9 = var2.getSection(var8);
                           if (ChunkLights.needs(var9, false)) {
                              if (!var7.getCompound("block_states")
                                 .equals(BLOCK_STATES.encodeStart(NbtOps.INSTANCE, var9.getStates()).getOrThrow(false, var0x -> {
                                    throw new IllegalStateException(var0x);
                                 }))) {
                                 if (!foreignLogged) {
                                    foreignLogged = true;
                                    Inbound.LOG
                                       .warn(
                                          "Blackout: section {} of chunk {} in the save differs from memory (another mod changes the tag) — its unlit lamps are saved as they are",
                                          var7.getByte("Y"),
                                          var2.getPos()
                                       );
                                 }
                              } else {
                                 PalettedContainer<BlockState> var10 = BLOCK_STATES.parse(NbtOps.INSTANCE, var7.getCompound("block_states"))
                                    .getOrThrow(false, var0x -> {
                                       throw new IllegalStateException(var0x);
                                    });
                                 if (ChunkLights.apply(var10, false) != 0) {
                                    var7.put("block_states", (Tag)BLOCK_STATES.encodeStart(NbtOps.INSTANCE, var10).getOrThrow(false, var0x -> {
                                       throw new IllegalStateException(var0x);
                                    }));
                                    var5 = true;
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (var5) {
                     var3.putBoolean("isLightOn", false);
                     if (var3.contains("block_ticks", 9)) {
                        var3.getList("block_ticks", 10).removeIf(var0x -> var0x instanceof CompoundTag var1 && var1.getString("i").startsWith("flpv:unlit_"));
                     }
                  }
               } catch (RuntimeException var11) {
                  if (!failureLogged) {
                     failureLogged = true;
                     Inbound.LOG.error("Blackout: chunk {} saved with unlit lamps — could not restore them in the tag", var2.getPos(), var11);
                  }
               }
            }
         }
      }
   }

   public static void onLoad(Load var0) {
      if (var0.getChunk() instanceof LevelChunk var2 && var0.getLevel() instanceof ServerLevel var4) {
         if (!var4.getServer().isSameThread()) {
            foreignRead(0, var2.getPos(), "thread " + Thread.currentThread().getName());
         } else {
            boolean var5 = BlackoutWorld.inMemory(var4, var2.getPos().toLong()) != null;
            if (var5) {
               foreignRead(1, var2.getPos(), "chunk already in the world");
            }

            PowerGrid var6 = PowerGrid.get(var4);
            LevelChunkSection[] var7 = var2.getSections();
            if (!var6.outages().isEmpty() || ChunkLights.anyUnlit(var7)) {
               ChunkPos var8 = var2.getPos();
               boolean var9 = var6.dark(var8.x, var8.z, var4.getGameTime());
               LongArrayList var10 = new LongArrayList();
               int[] var11 = new int[]{0};

               for (int var12 = 0; var12 < var7.length; var12++) {
                  LevelChunkSection var13 = var7[var12];
                  if (var13 != null && ChunkLights.needs(var13, var9)) {
                     int var14 = var8.getMinBlockX();
                     int var15 = SectionPos.sectionToBlockCoord(var2.getSectionYFromSectionIndex(var12));
                     int var16 = var8.getMinBlockZ();
                     ChunkLights.scan(var13, var9, (var7x, var8x, var9x, var10x) -> {
                        var13.setBlockState(var7x, var8x, var9x, var10x, false);
                        if (var9) {
                           var10.add(BlockPos.asLong(var14 + var7x, var15 + var8x, var16 + var9x));
                        } else {
                           var11[0]++;
                        }
                     });
                  }
               }

               if (var11[0] > 0) {
                  var2.setLightCorrect(false);
                  var2.setUnsaved(true);
               }

               if (!var5) {
                  if (!var10.isEmpty() || ModAttachments.has(var4, ModAttachments.BLACKOUT_WORLD)) {
                     BlackoutWorld.get(var4).staleLight(var8, var10);
                  }

                  if (var9 && ChunkLights.anyUnlit(var7)) {
                     ModAttachments.set(var2, ModAttachments.GRID_DARK, true);
                  }
               }
            }
         }
      }
   }

   private static void foreignRead(int var0, ChunkPos var1, String var2) {
      FOREIGN_READS.incrementAndGet(var0);
      if (FOREIGN_LOGGED.compareAndSet(var0, 0, 1)) {
         Inbound.LOG
            .info(
               "Blackout: chunk {} read from disk not for the world ({}) — the blackout queue ignores it",
               new Object[]{var1, var2, new Throwable("who reads it")}
            );
      }
   }

   public static long foreignReads(int var0) {
      return FOREIGN_READS.get(var0);
   }
}
