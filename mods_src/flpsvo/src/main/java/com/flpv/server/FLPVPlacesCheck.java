package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.block.FLPVBlocks;
import com.flpv.hangar.FLPVGarageTerminals;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;

final class FLPVPlacesCheck {
   private FLPVPlacesCheck() {
   }

   static void run(MinecraftServer var0, List<FLPVPlacesCheck.Ask> var1, Consumer<List<FLPVPlacesCheck.Ask>> var2) {
      if (!var1.isEmpty()) {
         Path var3 = var0.getWorldPath(LevelResource.ROOT);
         Thread var4 = new Thread(() -> {
            ArrayList var4x = new ArrayList();
            HashMap var5 = new HashMap();

            for (FLPVPlacesCheck.Ask var7 : var1) {
               try {
                  if (Boolean.FALSE.equals(there(var3, var7, var5))) {
                     var4x.add(var7);
                  }
               } catch (Exception var9) {
                  FLPV.LOGGER.warn("[FLPV] places: {} {} {} could not be checked: {}", new Object[]{var7.x(), var7.y(), var7.z(), var9.toString()});
               }
            }

            var0.execute(() -> var2.accept(var4x));
         }, "FLPV places");
         var4.setDaemon(true);
         var4.setPriority(1);
         var4.start();
      }
   }

   static ServerLevel level(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   static Boolean there(Path var0, FLPVPlacesCheck.Ask var1, Map<String, CompoundTag> var2) throws IOException {
      ResourceLocation var3 = ResourceLocation.tryParse(var1.dim());
      if (var3 == null) {
         return null;
      } else {
         Path var4 = DimensionType.getStorageFolder(ResourceKey.create(Registries.DIMENSION, var3), var0).resolve(var1.npc() != null ? "entities" : "region");
         if (!Files.isDirectory(var4)) {
            return null;
         } else {
            int var5 = var1.x() >> 4;
            int var6 = var1.z() >> 4;
            String var7 = var4 + "/" + var5 + "/" + var6;
            if (!var2.containsKey(var7)) {
               var2.put(var7, chunk(var4, var5, var6));
            }

            CompoundTag var8 = (CompoundTag)var2.get(var7);
            if (var8 == null) {
               return null;
            } else if (var1.npc() != null) {
               return hasEntity(var8.getList("Entities", 10), var1.npc());
            } else if (var8.isEmpty()) {
               return false;
            } else if (!var8.contains("sections", 9)) {
               return null;
            } else {
               for (Tag var10 : var8.getList("sections", 10)) {
                  CompoundTag var11 = (CompoundTag)var10;
                  if (var11.getByte("Y") == (byte)(var1.y() >> 4)) {
                     return hasBlock(var11.getCompound("block_states"), var1);
                  }
               }

               return false;
            }
         }
      }
   }

   private static boolean hasEntity(ListTag var0, UUID var1) {
      for (Tag var3 : var0) {
         CompoundTag var4 = (CompoundTag)var3;
         if (var4.hasUUID("UUID") && var4.getUUID("UUID").equals(var1) || hasEntity(var4.getList("Passengers", 10), var1)) {
            return true;
         }
      }

      return false;
   }

   private static Boolean hasBlock(CompoundTag var0, FLPVPlacesCheck.Ask var1) {
      ListTag var2 = var0.getList("palette", 10);
      if (var2.isEmpty()) {
         return null;
      } else {
         int var3 = 0;
         if (var2.size() > 1) {
            long[] var4 = var0.getLongArray("data");
            int var5 = Math.max(4, 32 - Integer.numberOfLeadingZeros(var2.size() - 1));
            int var6 = 64 / var5;
            int var7 = (var1.y() & 15) << 8 | (var1.z() & 15) << 4 | var1.x() & 15;
            if (var7 / var6 >= var4.length) {
               return null;
            }

            var3 = (int)(var4[var7 / var6] >>> var7 % var6 * var5 & (1L << var5) - 1L);
            if (var3 >= var2.size()) {
               return null;
            }
         }

         ResourceLocation var8 = ResourceLocation.tryParse(var2.getCompound(var3).getString("Name"));
         return var8 != null && var1.block().test(((Block)BuiltInRegistries.BLOCK.get(var8)).defaultBlockState());
      }
   }

   private static CompoundTag chunk(Path var0, int var1, int var2) throws IOException {
      Path var3 = var0.resolve("r." + (var1 >> 5) + "." + (var2 >> 5) + ".mca");
      if (Files.exists(var3) && Files.size(var3) != 0L) {
         CompoundTag var13;
         try (RandomAccessFile var4 = new RandomAccessFile(var3.toFile(), "r")) {
            if (var4.length() < 8192L) {
               return null;
            }

            var4.seek(4L * ((var1 & 31) + (var2 & 31) * 32));
            int var5 = var4.readInt();
            if (var5 == 0) {
               return new CompoundTag();
            }

            long var6 = (var5 >>> 8) * 4096L;
            if (var6 + 5L > var4.length()) {
               return null;
            }

            var4.seek(var6);
            int var8 = var4.readInt() - 1;
            byte var9 = var4.readByte();
            if (var8 <= 0 || var8 > (var5 & 0xFF) * 4096 || var6 + 5L + var8 > var4.length()) {
               return null;
            }

            byte[] var10 = new byte[var8];
            var4.readFully(var10);
            ByteArrayInputStream var11 = new ByteArrayInputStream(var10);

            var11 = (ByteArrayInputStream)(switch (var9) {
               case 1 -> new GZIPInputStream(var11);
               case 2 -> new InflaterInputStream(var11);
               case 3 -> var11;
               default -> null;
            });
            if (var11 == null) {
               return null;
            }

            try (DataInputStream var12 = new DataInputStream(new BufferedInputStream(var11))) {
               var13 = NbtIo.read(var12);
            }
         }

         return var13;
      } else {
         return new CompoundTag();
      }
   }

   static void terminals(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();
      HashMap var2 = new HashMap();

      for (FLPVGarageTerminals.Entry var4 : FLPVGarageTerminals.all()) {
         ServerLevel var5 = level(var0, var4.dim);
         if (var5 != null && var5.getChunkSource().getChunkNow(var4.x >> 4, var4.z >> 4) == null) {
            String var6 = var4.dim + " " + var4.x + " " + var4.y + " " + var4.z;
            var2.put(var6, var4);
            var1.add(new FLPVPlacesCheck.Ask(var6, var4.dim, var4.x, var4.y, var4.z, null, var0x -> var0x.is((Block)FLPVBlocks.GARAGE_TERMINAL.get())));
         }
      }

      run(var0, var1, var1x -> {
         for (FLPVPlacesCheck.Ask var3 : var1x) {
            ((FLPVGarageTerminals.Entry)var2.get(var3.key())).gone = true;
            FLPV.LOGGER.info("[FLPV] places: no garage terminal at {} {} {} in the world, no marks to it", new Object[]{var3.x(), var3.y(), var3.z()});
         }
      });
   }

   static void look(MinecraftServer var0) {
      for (FLPVGarageTerminals.Entry var2 : FLPVGarageTerminals.all()) {
         ServerLevel var3 = level(var0, var2.dim);
         LevelChunk var4 = var3 == null ? null : var3.getChunkSource().getChunkNow(var2.x >> 4, var2.z >> 4);
         if (var4 != null) {
            var2.gone = !var4.getBlockState(new BlockPos(var2.x, var2.y, var2.z)).is((Block)FLPVBlocks.GARAGE_TERMINAL.get());
         }
      }
   }

   record Ask(String key, String dim, int x, int y, int z, UUID npc, Predicate<BlockState> block) {
   }
}
