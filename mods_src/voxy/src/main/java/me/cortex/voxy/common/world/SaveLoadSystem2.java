package me.cortex.voxy.common.world;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.Arrays;
import me.cortex.voxy.client.core.util.ExpansionUgly;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.util.MemoryBuffer;
import me.cortex.voxy.common.util.UnsafeUtil;
import me.cortex.voxy.common.world.other.Mapper;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

public class SaveLoadSystem2 {
   private static final ThreadLocal<SaveLoadSystem2.SerialCache> SERIALIZE_CACHE = ThreadLocal.withInitial(() -> new SaveLoadSystem2.SerialCache());
   private static final ThreadLocal<SaveLoadSystem2.DeserialCache> DESERIALIZE_CACHE = ThreadLocal.withInitial(() -> new SaveLoadSystem2.DeserialCache());

   public static int lin2z(int i) {
      int x = i & 31;
      int y = i >> 10 & 31;
      int z = i >> 5 & 31;
      return ExpansionUgly.expand(x, 4681) | ExpansionUgly.expand(y, 9362) | ExpansionUgly.expand(z, 18724);
   }

   public static int z2lin(int i) {
      int x = ExpansionUgly.compress(i, 4681);
      int y = ExpansionUgly.compress(i, 9362);
      int z = ExpansionUgly.compress(i, 18724);
      return x | y << 10 | z << 5;
   }

   public static MemoryBuffer serialize(WorldSection section) {
      SaveLoadSystem2.SerialCache cache = SERIALIZE_CACHE.get();
      long[] data = new long[32768];
      section.copyDataTo(data);
      boolean allSameBlockLight = true;
      boolean allSameSkyLight = true;
      byte[] blockLight = new byte[16384];
      byte[] skyLight = new byte[16384];
      short[] blocks = new short[32768];
      short[] biome = new short[32768];
      Int2IntOpenHashMap blockMapping = new Int2IntOpenHashMap();
      blockMapping.defaultReturnValue(-1);
      Int2IntOpenHashMap biomeMapping = new Int2IntOpenHashMap();
      biomeMapping.defaultReturnValue(-1);
      int[] blockLutVals = new int[32768];
      int[] biomeLutVals = new int[32768];
      long hash = 12345L;

      for (int i = 0; i < 32768; i++) {
         long state = data[lin2z(i)];
         hash ^= state * 1892671L + 19827911L;
         hash *= 198729111L;
         hash ^= hash >>> 32;
         byte bl = (byte)(Mapper.getLightId(state) >> 4 & 15);
         blockLight[i >> 1] = (byte)(blockLight[i >> 1] | (byte)(bl << (i & 1) * 4));
         byte sl = (byte)(Mapper.getLightId(state) & 15);
         skyLight[i >> 1] = (byte)(skyLight[i >> 1] | (byte)(sl << (i & 1) * 4));
         if (i != 0) {
            allSameBlockLight &= (blockLight[0] & 15) == bl;
            allSameSkyLight &= (skyLight[0] & 15) == sl;
         }

         int bid = blockMapping.putIfAbsent(Mapper.getBlockId(state), blockMapping.size());
         if (bid == -1) {
            bid = blockMapping.size() - 1;
            blockLutVals[bid] = Mapper.getBlockId(state);
         }

         blocks[i] = (short)bid;
         bid = biomeMapping.putIfAbsent(Mapper.getBiomeId(state), biomeMapping.size());
         if (bid == -1) {
            bid = biomeMapping.size() - 1;
            biomeLutVals[bid] = Mapper.getBiomeId(state);
         }

         biome[i] = (short)bid;
      }

      MemoryBuffer res = new MemoryBuffer(263168L);
      long ptr = res.address;
      MemoryUtil.memPutLong(ptr, section.key);
      ptr += 8L;
      MemoryUtil.memPutLong(ptr, hash);
      ptr += 8L;
      int meta = 0;
      meta |= allSameBlockLight ? 1 : 0;
      meta |= allSameSkyLight ? 2 : 0;
      meta |= biomeMapping.size() - 1 << 2;
      meta |= blockMapping.size() - 1 << 11;
      meta |= Byte.toUnsignedInt(section.nonEmptyChildren) << 23;
      MemoryUtil.memPutInt(ptr, meta);
      ptr += 4L;
      if (allSameBlockLight) {
         MemoryUtil.memPutByte(ptr, (byte)(blockLight[0] & 15));
         ptr++;
      } else {
         UnsafeUtil.memcpy(blockLight, ptr);
         ptr += (long)blockLight.length;
      }

      if (allSameSkyLight) {
         MemoryUtil.memPutByte(ptr, (byte)(skyLight[0] & 15));
         ptr++;
      } else {
         UnsafeUtil.memcpy(skyLight, ptr);
         ptr += (long)skyLight.length;
      }

      int rem = 32;
      int batch = 0;
      int SIZE = 20;

      for (int i = 0; i < blockMapping.size(); i++) {
         int b = blockLutVals[i];
         if (rem != 0) {
            batch |= b << 32 - rem;
         }

         if (rem < SIZE) {
            MemoryUtil.memPutInt(ptr, batch);
            ptr += 4L;
            batch = b >> rem;
            rem = 32 - (SIZE - rem);
         } else {
            rem -= SIZE;
         }
      }

      SIZE = 9;

      for (int i = 0; i < biomeMapping.size(); i++) {
         int bx = biomeLutVals[i];
         if (rem != 0) {
            batch |= bx << 32 - rem;
         }

         if (rem < SIZE) {
            MemoryUtil.memPutInt(ptr, batch);
            ptr += 4L;
            batch = bx >> rem;
            rem = 32 - (SIZE - rem);
         } else {
            rem -= SIZE;
         }
      }

      if (rem != 32) {
         MemoryUtil.memPutInt(ptr, batch);
         ptr += 4L;
      }

      rem = Mth.smallestEncompassingPowerOfTwo(Mth.log2(Mth.smallestEncompassingPowerOfTwo(blockMapping.size())));
      batch = 32;
      SIZE = 0;

      for (int bxx : blocks) {
         if (batch != 0) {
            SIZE |= bxx << 32 - batch;
         }

         if (batch < rem) {
            MemoryUtil.memPutInt(ptr, SIZE);
            ptr += 4L;
            SIZE = bxx >> batch;
            batch = 32 - (rem - batch);
         } else {
            batch -= rem;
         }
      }

      if (batch != 32) {
         MemoryUtil.memPutInt(ptr, SIZE);
         ptr += 4L;
      }

      if (biomeMapping.size() != 1) {
         rem = Mth.smallestEncompassingPowerOfTwo(Mth.log2(Mth.smallestEncompassingPowerOfTwo(biomeMapping.size())));
         batch = 32;
         SIZE = 0;

         for (int bxx : biome) {
            if (batch != 0) {
               SIZE |= bxx << 32 - batch;
            }

            if (batch < rem) {
               MemoryUtil.memPutInt(ptr, SIZE);
               ptr += 4L;
               SIZE = bxx >> batch;
               batch = 32 - (rem - batch);
            } else {
               batch -= rem;
            }
         }

         if (batch != 32) {
            MemoryUtil.memPutInt(ptr, SIZE);
            ptr += 4L;
         }
      }

      return res.subSize(ptr - res.address);
   }

   public static boolean deserialize(WorldSection section, MemoryBuffer data) {
      SaveLoadSystem2.DeserialCache cache = DESERIALIZE_CACHE.get();
      long ptr = data.address;
      long pos = MemoryUtil.memGetLong(ptr);
      ptr += 8L;
      if (section.key != pos) {
         Logger.error("Section pos not the same as requested, got " + pos + " expected " + section.key);
         return false;
      } else {
         long chash = MemoryUtil.memGetLong(ptr);
         ptr += 8L;
         int meta = MemoryUtil.memGetInt(ptr);
         ptr += 4L;
         boolean allSameBlockLight = (meta & 1) != 0;
         boolean allSameSkyLight = (meta & 2) != 0;
         int biomeMapSize = (meta >> 2 & 511) + 1;
         int blockMapSize = (meta >> 11 & 4095) + 1;
         section._unsafeSetNonEmptyChildren((byte)(meta >> 23 & 0xFF));
         long blockLight;
         if (allSameBlockLight) {
            blockLight = Byte.toUnsignedLong(MemoryUtil.memGetByte(ptr)) << 4;
            ptr++;
         } else {
            blockLight = ptr;
            ptr += 16384L;
         }

         long skyLight;
         if (allSameSkyLight) {
            skyLight = (long)MemoryUtil.memGetByte(ptr);
            ptr++;
         } else {
            skyLight = ptr;
            ptr += 16384L;
         }

         int[] blockLut = new int[blockMapSize];
         int[] biomeLut = new int[biomeMapSize];
         int rem = 32;
         int batch = MemoryUtil.memGetInt(ptr);
         ptr += 4L;
         int SIZE = 20;
         int msk = (1 << SIZE) - 1;

         for (int i = 0; i < blockMapSize; i++) {
            int val = batch & msk;
            batch >>>= SIZE;
            rem -= SIZE;
            if (rem < 0) {
               batch = MemoryUtil.memGetInt(ptr);
               ptr += 4L;
               val |= (batch & (1 << -rem) - 1) << SIZE + rem;
               batch >>>= -rem;
               rem += 32;
            }

            blockLut[i] = val;
         }

         SIZE = 9;
         msk = (1 << SIZE) - 1;

         for (int i = 0; i < biomeMapSize; i++) {
            int val = batch & msk;
            batch >>>= SIZE;
            rem -= SIZE;
            if (rem < 0) {
               batch = MemoryUtil.memGetInt(ptr);
               ptr += 4L;
               val |= (batch & (1 << -rem) - 1) << SIZE + rem;
               batch >>>= -rem;
               rem += 32;
            }

            biomeLut[i] = val;
         }

         short[] blocks = new short[32768];
         short[] biomes = new short[32768];
         SIZE = Mth.smallestEncompassingPowerOfTwo(Mth.log2(Mth.smallestEncompassingPowerOfTwo(blockMapSize)));
         msk = 32;
         int batchx = MemoryUtil.memGetInt(ptr);
         ptr += 4L;
         int mskx = (1 << SIZE) - 1;

         for (int i = 0; i < blocks.length; i++) {
            int val = batchx & mskx;
            batchx >>>= SIZE;
            msk -= SIZE;
            if (msk < 0) {
               batchx = MemoryUtil.memGetInt(ptr);
               ptr += 4L;
               val |= (batchx & (1 << -msk) - 1) << SIZE + msk;
               batchx >>>= -msk;
               msk += 32;
            }

            blocks[i] = (short)val;
         }

         if (biomeMapSize == 1) {
            Arrays.fill(biomes, (short)0);
         } else {
            SIZE = Mth.smallestEncompassingPowerOfTwo(Mth.log2(Mth.smallestEncompassingPowerOfTwo(biomeMapSize)));
            msk = 32;
            batchx = MemoryUtil.memGetInt(ptr);
            ptr += 4L;
            mskx = (1 << SIZE) - 1;

            for (int i = 0; i < biomes.length; i++) {
               int val = batchx & mskx;
               batchx >>>= SIZE;
               msk -= SIZE;
               if (msk < 0) {
                  batchx = MemoryUtil.memGetInt(ptr);
                  ptr += 4L;
                  val |= (batchx & (1 << -msk) - 1) << SIZE + msk;
                  batchx >>>= -msk;
                  msk += 32;
               }

               biomes[i] = (short)val;
            }
         }

         long hash = 12345L;

         for (int i = 0; i < 32768; i++) {
            byte light = 0;
            if (allSameBlockLight) {
               light = (byte)(light | (byte)((int)(blockLight & 240L)));
            } else {
               light = (byte)(light | (byte)((Byte.toUnsignedInt(MemoryUtil.memGetByte(blockLight + (long)(i >> 1))) >> (i & 1) * 4 & 15) << 4));
            }

            if (allSameSkyLight) {
               light = (byte)(light | (byte)((int)(skyLight & 15L)));
            } else {
               light = (byte)(light | (byte)(Byte.toUnsignedInt(MemoryUtil.memGetByte(skyLight + (long)(i >> 1))) >> (i & 1) * 4 & 15));
            }

            int block = blockLut[blocks[i]];
            int biome = biomeLut[biomes[i]];
            long state = Mapper.composeMappingId(light, block, biome);
            long var46 = hash ^ state * 1892671L + 19827911L;
            long var47 = var46 * 198729111L;
            hash = var47 ^ var47 >>> 32;
            section.data[lin2z(i)] = state;
         }

         if (chash != hash) {
            Logger.error("Hash does not match what is expected, got: " + hash + " expected: " + chash);
            return false;
         } else {
            return true;
         }
      }
   }

   public static void main2(String[] args) {
      MemoryBuffer aa = new MemoryBuffer(502400L);
      int blockMapSize = 100000;
      long ptr = aa.address;
      int rem = 32;
      int batch = 0;
      int SIZE = 20;

      for (int i = 0; i < blockMapSize; i++) {
         if (rem != 0) {
            batch |= i << 32 - rem;
         }

         if (rem < SIZE) {
            MemoryUtil.memPutInt(ptr, batch);
            ptr += 4L;
            batch = i >> rem;
            rem = 32 - (SIZE - rem);
         } else {
            rem -= SIZE;
         }
      }

      if (rem != 32) {
         MemoryUtil.memPutInt(ptr, batch);
         ptr += 4L;
      }

      System.err.println(ptr - aa.address);
      ptr = aa.address;
      rem = 32;
      batch = MemoryUtil.memGetInt(ptr);
      ptr += 4L;
      SIZE = 20;
      int msk = (1 << SIZE) - 1;

      for (int i = 0; i < blockMapSize; i++) {
         int val = batch & msk;
         batch >>>= SIZE;
         rem -= SIZE;
         if (rem < 0) {
            batch = MemoryUtil.memGetInt(ptr);
            ptr += 4L;
            val |= (batch & (1 << -rem) - 1) << SIZE + rem;
            batch >>>= -rem;
            rem += 32;
         }

         if (val != i) {
            throw new IllegalStateException();
         }
      }

      System.err.println(ptr - aa.address);
   }

   public static void main(String[] args) {
      WorldSection test = WorldSection._createRawUntrackedUnsafeSection(0, 1, 2, 3);
      test._unsafeSetNonEmptyChildren((byte)-77);

      for (int i = 0; i < 32768; i++) {
         test.data[i] = Mapper.composeMappingId((byte)(i % 256), 12 + i % 1666, i % 300);
      }

      MemoryBuffer res = serialize(test);
      WorldSection test2 = WorldSection._createRawUntrackedUnsafeSection(test.lvl, test.x, test.y, test.z);
      System.out.println(deserialize(test2, res));
      int a = 0;

      for (int i = 0; i < 32768; i++) {
         if (test.data[i] != test2.data[i]) {
            throw new IllegalStateException();
         }
      }
   }

   private static record DeserialCache() {
   }

   private static record SerialCache() {
   }
}
