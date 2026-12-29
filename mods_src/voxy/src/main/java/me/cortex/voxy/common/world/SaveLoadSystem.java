package me.cortex.voxy.common.world;

import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import me.cortex.voxy.client.core.util.ExpansionUgly;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.util.MemoryBuffer;
import me.cortex.voxy.common.util.UnsafeUtil;
import me.cortex.voxy.common.world.other.Mapper;
import me.cortex.voxy.commonImpl.VoxyCommon;
import org.lwjgl.system.MemoryUtil;

public class SaveLoadSystem {
   public static final boolean VERIFY_HASH_ON_LOAD = VoxyCommon.isVerificationFlagOn("verifySectionHash");
   public static final boolean VERIFY_MEMORY_ACCESS = VoxyCommon.isVerificationFlagOn("verifyMemoryAccess");
   public static final int BIGGEST_SERIALIZED_SECTION_SIZE = 524296;
   private static final ThreadLocal<SaveLoadSystem.SerializationCache> CACHE = ThreadLocal.withInitial(SaveLoadSystem.SerializationCache::new);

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
      SaveLoadSystem.SerializationCache cache = CACHE.get();
      long[] data = cache.blockStateCache;
      section.copyDataTo(data);
      short[] compressed = cache.compressedCache;
      Long2ShortOpenHashMap LUT = cache.lutMapCache;
      LUT.clear();
      long[] lutValues = cache.lutCache;
      short lutIndex = 0;
      long pHash = 99L;

      for (int i = 0; i < data.length; i++) {
         long block = data[i];
         short mapping = LUT.putIfAbsent(block, lutIndex);
         if (mapping == -1) {
            mapping = lutIndex++;
            lutValues[mapping] = block;
         }

         compressed[lin2z(i)] = mapping;
         pHash *= 127817112311121L;
         pHash ^= pHash >> 31;
         pHash += 9918322711L;
         pHash ^= block;
      }

      MemoryBuffer raw = new MemoryBuffer((long)compressed.length * 2L + (long)lutIndex * 8L + 512L);
      long ptr = raw.address;
      long hash = section.key ^ (long)lutIndex * 1293481298141L;
      MemoryUtil.memPutLong(ptr, section.key);
      ptr += 8L;
      long metadata = 0L;
      metadata |= Byte.toUnsignedLong(section.nonEmptyChildren);
      MemoryUtil.memPutLong(ptr, metadata);
      ptr += 8L;
      hash ^= metadata;
      hash *= 1242629872171L;
      MemoryUtil.memPutInt(ptr, lutIndex);
      ptr += 4L;

      for (int i = 0; i < lutIndex; i++) {
         long id = lutValues[i];
         MemoryUtil.memPutLong(ptr, id);
         ptr += 8L;
         hash *= 1230987149811L;
         hash += 12831L;
         hash ^= id;
      }

      hash ^= pHash;
      UnsafeUtil.memcpy(compressed, ptr);
      ptr += (long)compressed.length * 2L;
      MemoryUtil.memPutLong(ptr, hash);
      ptr += 8L;
      return raw.subSize(ptr - raw.address);
   }

   public static boolean deserialize(WorldSection section, MemoryBuffer data) {
      long ptr = data.address;
      long key = MemoryUtil.memGetLong(ptr);
      ptr += 8L;
      if (VERIFY_MEMORY_ACCESS && data.size <= ptr - data.address) {
         throw new IllegalStateException("Memory access OOB");
      } else {
         long metadata = MemoryUtil.memGetLong(ptr);
         ptr += 8L;
         if (VERIFY_MEMORY_ACCESS && data.size <= ptr - data.address) {
            throw new IllegalStateException("Memory access OOB");
         } else {
            section.nonEmptyChildren = (byte)((int)(metadata & 255L));
            int lutLen = MemoryUtil.memGetInt(ptr);
            ptr += 4L;
            if (VERIFY_MEMORY_ACCESS && data.size <= ptr - data.address) {
               throw new IllegalStateException("Memory access OOB");
            } else if (lutLen > 32768) {
               throw new IllegalStateException("lutLen impossibly large, max size should be 32768 but got size " + lutLen);
            } else {
               long[] lut = CACHE.get().lutCache;
               long hash = 0L;
               if (VERIFY_HASH_ON_LOAD) {
                  hash = key ^ (long)lutLen * 1293481298141L;
                  hash ^= metadata;
                  hash *= 1242629872171L;
               }

               for (int i = 0; i < lutLen; i++) {
                  lut[i] = MemoryUtil.memGetLong(ptr);
                  ptr += 8L;
                  if (VERIFY_MEMORY_ACCESS && data.size <= ptr - data.address) {
                     throw new IllegalStateException("Memory access OOB");
                  }

                  if (VERIFY_HASH_ON_LOAD) {
                     hash *= 1230987149811L;
                     hash += 12831L;
                     hash ^= lut[i];
                  }
               }

               if (section.key != key) {
                  Logger.error("Decompressed section not the same as requested. got: " + key + " expected: " + section.key);
                  return false;
               } else {
                  int nonEmptyBlockCount = 0;

                  for (int i = 0; i < 32768; i++) {
                     long state = lut[Short.toUnsignedInt(MemoryUtil.memGetShort(ptr))];
                     ptr += 2L;
                     if (VERIFY_MEMORY_ACCESS && data.size <= ptr - data.address) {
                        throw new IllegalStateException("Memory access OOB");
                     }

                     nonEmptyBlockCount += Mapper.isAir(state) ? 0 : 1;
                     section.data[z2lin(i)] = state;
                  }

                  section.nonEmptyBlockCount = nonEmptyBlockCount;
                  if (VERIFY_HASH_ON_LOAD) {
                     long pHash = 99L;

                     for (long block : section.data) {
                        pHash *= 127817112311121L;
                        pHash ^= pHash >> 31;
                        pHash += 9918322711L;
                        pHash ^= block;
                     }

                     hash ^= pHash;
                     long expectedHash = MemoryUtil.memGetLong(ptr);
                     ptr += 8L;
                     if (VERIFY_MEMORY_ACCESS && data.size < ptr - data.address) {
                        throw new IllegalStateException("Memory access OOB");
                     }

                     if (expectedHash != hash) {
                        Logger.error("Hash mismatch got: " + hash + " expected: " + expectedHash + " removing region");
                        return false;
                     }
                  }

                  return true;
               }
            }
         }
      }
   }

   private static record SerializationCache(long[] blockStateCache, short[] compressedCache, long[] lutCache, Long2ShortOpenHashMap lutMapCache) {
      public SerializationCache() {
         this(new long[32768], new short[32768], new long[32768], new Long2ShortOpenHashMap(512));
         this.lutMapCache.defaultReturnValue((short)-1);
      }
   }
}
