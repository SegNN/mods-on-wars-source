package me.cortex.voxy.common.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class LoadedPositionTracker {
   private final Supplier<Object> factory;
   private static final Object SENTINEL_LOCK = new Object();
   private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
   private transient long[] key;
   private transient Object[] value;
   private transient int mask;
   private transient Object zeroObj;
   private static final long LONG_PHI = -7046029254386353131L;
   private static final VarHandle LONG_ARR_HANDLE = MethodHandles.arrayElementVarHandle(long[].class);
   private static final VarHandle ZERO_OBJ_HANDLE;

   public LoadedPositionTracker(Supplier<Object> factory) {
      this.factory = factory;
      this.setSize(12);
   }

   private void setSize(int bits) {
      this.mask = (1 << bits) - 1;
      this.key = new long[1 << bits];
      this.value = new Object[1 << bits];
      this.zeroObj = null;
   }

   public Object getSecOrMakeLoader(long loc) {
      loc = mix(loc);
      if (loc == 0L) {
         Object var = this.zeroObj;
         if (var == null) {
            Object replace = this.factory.get();

            do {
               var = (Object)ZERO_OBJ_HANDLE.compareAndExchange((LoadedPositionTracker)this, (Void)null, (Object)replace);
            } while (var == SENTINEL_LOCK);

            if (var == null) {
               var = replace;
            }
         }

         return var;
      } else {
         this.aReadLock();
         int pos = this.findAcquire(loc);
         if (pos < 0) {
            pos = -pos - 1;
            if (this.value[pos] == null) {
               throw new IllegalStateException();
            } else {
               Object val = this.value[pos] = this.factory.get();
               VarHandle.releaseFence();
               this.rReadLock();
               return val;
            }
         } else {
            Object val;
            while ((val = this.value[pos]) == null || val == SENTINEL_LOCK) {
               Thread.onSpinWait();
               VarHandle.acquireFence();
            }

            this.rReadLock();
            return val;
         }
      }
   }

   public Object exchange(long loc, Object with) {
      if (with == null) {
         throw new IllegalArgumentException("with cannot be null");
      } else {
         loc = mix(loc);
         if (loc != 0L) {
            this.aReadLock();
            int pos = this.find(loc);
            this.rReadLock();
            if (pos < 0) {
               throw new IllegalStateException("Position not found");
            } else {
               Object val = this.value[pos];
               this.value[pos] = with;
               this.rReadLock();
               if (val == null) {
                  throw new IllegalStateException("Value was null");
               } else {
                  return val;
               }
            }
         } else {
            Object val;
            do {
               val = (Object)ZERO_OBJ_HANDLE.get((LoadedPositionTracker)this);
            } while (val == SENTINEL_LOCK || !ZERO_OBJ_HANDLE.compareAndSet((LoadedPositionTracker)this, (Object)val, (Object)with));

            if (val == null) {
               throw new IllegalStateException();
            } else {
               return val;
            }
         }
      }
   }

   public Object removeIfCondition(long loc, Predicate<Object> test) {
      loc = mix(loc);
      if (loc == 0L) {
         Object[] val = this.value;
         return test.test(val) ? (Object)ZERO_OBJ_HANDLE.compareAndExchange((LoadedPositionTracker)this, (Object[])val, (Void)null) : null;
      } else {
         this.aReadLock();
         int pos = this.find(loc);
         this.rReadLock();
         if (pos < 0) {
            return null;
         } else {
            this.aWriteLock();
            Object val = this.value[pos];
            if (test.test(val)) {
               this.value[pos] = null;
               this.shiftKeys(pos);
               this.rWriteLock();
               return val;
            } else {
               this.rWriteLock();
               return null;
            }
         }
      }
   }

   private void aReadLock() {
   }

   private void rReadLock() {
   }

   private void aWriteLock() {
   }

   private void rWriteLock() {
   }

   private int find(long k) {
      long[] key = this.key;
      int msk = this.mask;
      long curr;
      int pos;
      if ((curr = key[pos = (int)k & msk]) == 0L) {
         return -(pos + 1);
      } else if (k == curr) {
         return pos;
      } else {
         while ((curr = key[pos = pos + 1 & msk]) != 0L) {
            if (k == curr) {
               return pos;
            }
         }

         return -(pos + 1);
      }
   }

   private int findAcquire(long k) {
      long[] key = this.key;
      int msk = this.mask;
      int pos = (int)k & msk;
      long curr;
      if ((curr = key[pos]) == 0L) {
         curr = (long)LONG_ARR_HANDLE.compareAndExchange((long[])key, (int)pos, (int)0, (long)k);
         if (curr == 0L) {
            return -(pos + 1);
         }
      }

      if (k == curr) {
         return pos;
      } else {
         do {
            if ((curr = key[pos = pos + 1 & msk]) == 0L) {
               curr = (long)LONG_ARR_HANDLE.compareAndExchange((long[])key, (int)pos, (int)0, (long)k);
               if (curr == 0L) {
                  return -(pos + 1);
               }
            }
         } while (k != curr);

         return pos;
      }
   }

   private void shiftKeys(int pos) {
      long[] key = this.key;
      Object[] value = this.value;
      int msk = this.mask;

      label30:
      while (true) {
         int last = pos;

         long curr;
         for (pos = pos + 1 & msk; (curr = key[pos]) != 0L; pos = pos + 1 & msk) {
            int slot = (int)curr & msk;
            if (last <= pos ? last >= slot || slot > pos : last >= slot && slot > pos) {
               key[last] = curr;
               value[last] = value[pos];
               continue label30;
            }
         }

         key[last] = 0L;
         value[last] = null;
         return;
      }
   }

   public static long mix(long x) {
      long h = x * -7046029254386353131L;
      h ^= h >>> 32;
      return h ^ h >>> 16;
   }

   public static void main(String[] args) throws InterruptedException, IOException {
      LoadedPositionTracker map = new LoadedPositionTracker(AtomicInteger::new);
      Thread[] t = new Thread[20];
      Long2ObjectOpenHashMap<Object> a = new Long2ObjectOpenHashMap(3000);
      ReentrantLock l = new ReentrantLock();

      for (int j = 0; j < t.length; j++) {
         int finalJ = j;
         t[j] = new Thread(() -> {
            Random r = new Random((long)((finalJ + 1) * 1482791));

            for (int i = 0; i < 20024000; i++) {
               long p = (long)r.nextInt(3000) * 5981754211L;
               Object entry = map.getSecOrMakeLoader(p);
               if (entry instanceof AtomicInteger) {
                  AtomicInteger aixx = (AtomicInteger)entry;
                  if (aixx.incrementAndGet() > 2) {
                     map.exchange(p, new AtomicInteger[]{aixx});
                  }
               } else {
                  if (!(entry instanceof AtomicInteger[] aia)) {
                     throw new IllegalStateException();
                  }

                  AtomicInteger aix = aia[0];
                  aix.incrementAndGet();
               }
            }
         });
         t[j].start();
      }

      long start = System.currentTimeMillis();

      for (Thread tt : t) {
         tt.join();
      }

      System.err.println(System.currentTimeMillis() - start);
      ObjectIterator var14 = a.long2ObjectEntrySet().iterator();

      while (var14.hasNext()) {
         Entry<Object> entries = (Entry<Object>)var14.next();
         Object val = map.getSecOrMakeLoader(entries.getLongKey());
         int iv = 0;
         if (val instanceof AtomicInteger ai) {
            iv = ai.get();
         } else {
            iv = ((AtomicInteger[])val)[0].get();
         }

         val = entries.getValue();
         int iv2 = 0;
         if (val instanceof AtomicInteger ai) {
            iv2 = ai.get();
         } else {
            iv2 = ((AtomicInteger[])val)[0].get();
         }

         if (iv != iv2) {
            throw new IllegalStateException();
         }
      }
   }

   static {
      try {
         ZERO_OBJ_HANDLE = MethodHandles.lookup().findVarHandle(LoadedPositionTracker.class, "zeroObj", Object.class);
      } catch (IllegalAccessException | NoSuchFieldException var1) {
         throw new RuntimeException(var1);
      }
   }
}
