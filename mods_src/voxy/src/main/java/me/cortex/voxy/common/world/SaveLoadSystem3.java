package me.cortex.voxy.common.world;

import it.unimi.dsi.fastutil.longs.Long2ShortOpenHashMap;
import me.cortex.voxy.client.core.util.ExpansionUtil;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.common.util.MemoryBuffer;
import me.cortex.voxy.common.util.ThreadLocalMemoryBuffer;
import me.cortex.voxy.common.world.other.Mapper;
import org.lwjgl.system.MemoryUtil;

public class SaveLoadSystem3 {
   public static final int STORAGE_VERSION = 0;
   private static final ThreadLocal<SaveLoadSystem3.SerializationCache> CACHE = ThreadLocal.withInitial(SaveLoadSystem3.SerializationCache::new);

   public static int lin2z(int i) {
      int x = i & 31;
      int y = i >> 10 & 31;
      int z = i >> 5 & 31;
      return ExpansionUtil.expand(x, 4681) | ExpansionUtil.expand(y, 9362) | ExpansionUtil.expand(z, 18724);
   }

   public static int z2lin(int i) {
      int x = ExpansionUtil.compress(i, 4681);
      int y = ExpansionUtil.compress(i, 9362);
      int z = ExpansionUtil.compress(i, 18724);
      return x | y << 10 | z << 5;
   }

   public static MemoryBuffer serialize(WorldSection section) {
      SaveLoadSystem3.SerializationCache cache = CACHE.get();
      long[] data = section.data;
      Long2ShortOpenHashMap LUT = cache.lutMapCache;
      LUT.clear();
      MemoryBuffer buffer = cache.memoryBuffer().createUntrackedUnfreeableReference();
      long ptr = buffer.address;
      MemoryUtil.memPutLong(ptr, section.key);
      ptr += 8L;
      ptr += 8L;
      long blockPtr = ptr;
      ptr += 65536L;
      long prev = data[0];
      MemoryUtil.memPutLong(ptr, prev);
      ptr += 8L;
      LUT.put(prev, (short)0);
      short mapping = 0;

      for (long block : data) {
         if (prev != block) {
            prev = block;
            mapping = LUT.putIfAbsent(block, (short)LUT.size());
            if (mapping == -1) {
               mapping = (short)(LUT.size() - 1);
               MemoryUtil.memPutLong(ptr, block);
               ptr += 8L;
            }
         }

         MemoryUtil.memPutShort(blockPtr, mapping);
         blockPtr += 2L;
      }

      if (LUT.size() >= 65536) {
         throw new IllegalStateException();
      } else {
         long metadata = 0L;
         metadata |= Integer.toUnsignedLong(LUT.size());
         metadata |= Byte.toUnsignedLong(section.getNonEmptyChildren()) << 16;
         MemoryUtil.memPutLong(ptr, metadata);
         return buffer.subSize(ptr - buffer.address);
      }
   }

   public static boolean deserialize(WorldSection section, MemoryBuffer data) {
      long ptr = data.address;
      long key = MemoryUtil.memGetLong(ptr);
      ptr += 8L;
      if (section.key != key) {
         Logger.error("Decompressed section not the same as requested. got: " + key + " expected: " + section.key);
         return false;
      } else {
         long metadata = MemoryUtil.memGetLong(ptr);
         ptr += 8L;
         section.nonEmptyChildren = (byte)((int)(metadata >>> 16 & 255L));
         long lutBasePtr = ptr + 65536L;
         long[] blockData = section.data;

         for (int i = 0; i < 32768; i++) {
            blockData[i] = MemoryUtil.memGetLong(lutBasePtr + Short.toUnsignedLong(MemoryUtil.memGetShort(ptr)) * 8L);
            ptr += 2L;
         }

         if (section.lvl == 0) {
            int emptyBlockCount = 0;

            for (long block : blockData) {
               emptyBlockCount += Mapper.isAir(block) ? 1 : 0;
            }

            section.nonEmptyBlockCount = 32768 - emptyBlockCount;
         }

         ptr = lutBasePtr + (metadata & 65535L) * 8L;
         return true;
      }
   }

   private static record SerializationCache(Long2ShortOpenHashMap lutMapCache, MemoryBuffer memoryBuffer) {
      public SerializationCache() {
         this(new Long2ShortOpenHashMap(1024), ThreadLocalMemoryBuffer.create(328704L));
         this.lutMapCache.defaultReturnValue((short)-1);
      }
   }
}
