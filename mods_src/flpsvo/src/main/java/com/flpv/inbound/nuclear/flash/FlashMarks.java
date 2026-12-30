package com.flpv.inbound.nuclear.flash;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public record FlashMarks(List<FlashMarks.Layer> layers) {
   public static final int MAX_CHARS = 4096;
   public static final int MAX_SHADOWS = 96;
   public static final int MAX_LAYERS = 16;
   public static final int CELLS = 16;
   public static final int MASK_LONGS = 8;
   public static final FlashMarks EMPTY = new FlashMarks(List.of());
   public static final Codec<FlashMarks> CODEC = FlashMarks.Layer.CODEC.listOf().xmap(FlashMarks::of, FlashMarks::layers);
   public static final StreamCodec<ByteBuf, FlashMarks> STREAM_CODEC = new StreamCodec<ByteBuf, FlashMarks>() {
      public FlashMarks decode(ByteBuf var1) {
         int var2 = ByteBufCodecs.VAR_INT.decode(var1);
         if (var2 >= 0 && var2 <= 16) {
            ArrayList var3 = new ArrayList(var2);

            for (int var4 = 0; var4 < var2; var4++) {
               int var5 = ByteBufCodecs.VAR_INT.decode(var1);
               long var6 = var1.readLong();
               int[] var8 = ints(var1, 4096);
               int[] var9 = ints(var1, 96);
               long[] var10 = new long[var9.length * 8];

               for (int var11 = 0; var11 < var10.length; var11++) {
                  var10[var11] = var1.readLong();
               }

               var3.add(new FlashMarks.Layer(var5, var6, var8, var9, var10));
            }

            return new FlashMarks(List.copyOf(var3));
         } else {
            throw new IllegalArgumentException("flash marks: " + var2 + " layers");
         }
      }

      public void encode(ByteBuf var1, FlashMarks var2) {
         ByteBufCodecs.VAR_INT.encode(var1, var2.layers.size());

         for (FlashMarks.Layer var4 : var2.layers) {
            ByteBufCodecs.VAR_INT.encode(var1, var4.detonation);
            var1.writeLong(var4.time);
            ByteBufCodecs.VAR_INT.encode(var1, var4.chars.length);

            for (int var8 : var4.chars) {
               var1.writeInt(var8);
            }

            ByteBufCodecs.VAR_INT.encode(var1, var4.shadows.length);

            for (int var16 : var4.shadows) {
               var1.writeInt(var16);
            }

            for (long var17 : var4.masks) {
               var1.writeLong(var17);
            }
         }
      }

      private static int[] ints(ByteBuf var0, int var1) {
         int var2 = ByteBufCodecs.VAR_INT.decode(var0);
         if (var2 >= 0 && var2 <= var1) {
            int[] var3 = new int[var2];

            for (int var4 = 0; var4 < var2; var4++) {
               var3[var4] = var0.readInt();
            }

            return var3;
         } else {
            throw new IllegalArgumentException("flash marks: " + var2 + " entries");
         }
      }
   };
   public static final StreamCodec<FriendlyByteBuf, FlashMarks> FRIENDLY = STREAM_CODEC.cast();
   private static final int[] NO_MARKS = new int[0];
   private static final long[] NO_MASKS = new long[0];

   public boolean isEmpty() {
      return this.layers.isEmpty();
   }

   public int size() {
      int var1 = 0;

      for (FlashMarks.Layer var3 : this.layers) {
         var1 += var3.chars.length + var3.shadows.length;
      }

      return var1;
   }

   public FlashMarks withChars(int var1, long var2, int[] var4) {
      FlashMarks.Layer var5 = this.layer(var1);
      return this.with(new FlashMarks.Layer(var1, var2, var4, var5 == null ? new int[0] : var5.shadows, var5 == null ? new long[0] : var5.masks));
   }

   public FlashMarks withShadows(int var1, long var2, int[] var4, long[] var5) {
      FlashMarks.Layer var6 = this.layer(var1);
      int[] var7 = var6 == null ? NO_MARKS : var6.shadows;
      Int2IntOpenHashMap var8 = new Int2IntOpenHashMap();
      var8.defaultReturnValue(-1);
      IntArrayList var9 = new IntArrayList(var7);
      LongArrayList var10 = new LongArrayList(var6 == null ? NO_MASKS : var6.masks);

      for (int var11 = 0; var11 < var7.length; var11++) {
         var8.put(var7[var11] & 8388607, var11);
      }

      for (int var14 = 0; var14 < var4.length; var14++) {
         int var12 = var8.get(var4[var14] & 8388607);
         if (var12 < 0) {
            var8.put(var4[var14] & 8388607, var9.size());
            var9.add(var4[var14]);

            for (int var15 = 0; var15 < 8; var15++) {
               var10.add(var5[var14 * 8 + var15]);
            }
         } else {
            for (int var13 = 0; var13 < 8; var13++) {
               var10.set(var12 * 8 + var13, maxShade(var10.getLong(var12 * 8 + var13), var5[var14 * 8 + var13]));
            }
         }
      }

      return this.with(new FlashMarks.Layer(var1, var2, var6 == null ? NO_MARKS : var6.chars, var9.toIntArray(), var10.toLongArray()));
   }

   static long maxShade(long var0, long var2) {
      long var4 = 0L;

      for (byte var6 = 0; var6 < 64; var6 += 2) {
         var4 |= Math.max(var0 >>> var6 & 3L, var2 >>> var6 & 3L) << var6;
      }

      return var4;
   }

   private FlashMarks.Layer layer(int var1) {
      for (FlashMarks.Layer var3 : this.layers) {
         if (var3.detonation == var1) {
            return var3;
         }
      }

      return null;
   }

   private FlashMarks with(FlashMarks.Layer var1) {
      ArrayList var2 = new ArrayList(this.layers.size() + 1);

      for (FlashMarks.Layer var4 : this.layers) {
         if (var4.detonation != var1.detonation) {
            var2.add(var4);
         }
      }

      var2.add(var1);
      return of(var2);
   }

   static FlashMarks of(List<FlashMarks.Layer> var0) {
      ArrayList var1 = new ArrayList<>(var0);
      var1.sort(Comparator.comparingInt(FlashMarks.Layer::detonation));
      if (var1.size() > 16) {
         var1.subList(0, var1.size() - 16).clear();
      }

      return new FlashMarks(List.copyOf(capped(var1)));
   }

   private static List<FlashMarks.Layer> capped(List<FlashMarks.Layer> var0) {
      int var1 = 0;
      int var2 = 0;

      for (FlashMarks.Layer var4 : var0) {
         var1 += var4.chars.length;
         var2 += var4.shadows.length;
      }

      if (var1 <= 4096 && var2 <= 96) {
         return var0;
      } else {
         ArrayList<FlashMarks.Layer> var10 = new ArrayList<>(var0);

         for (int var11 = 0; var11 < var10.size() && (var1 > 4096 || var2 > 96); var11++) {
            FlashMarks.Layer var5 = (FlashMarks.Layer)var10.get(var11);
            int[] var6 = strongest(var5.chars, Math.max(0, var5.chars.length - Math.max(0, var1 - 4096)));
            var1 -= var5.chars.length - var6.length;
            int var7 = Math.max(0, var5.shadows.length - Math.max(0, var2 - 96));
            int[] var8 = Arrays.copyOf(var5.shadows, var7);
            long[] var9 = Arrays.copyOf(var5.masks, var7 * 8);
            var2 -= var5.shadows.length - var7;
            var10.set(var11, new FlashMarks.Layer(var5.detonation, var5.time, var6, var8, var9));
         }

         var10.removeIf(FlashMarks.Layer::isEmpty);
         return var10;
      }
   }

   public static int[] strongest(int[] var0, int var1) {
      if (var0.length <= var1) {
         return var0;
      } else {
         Integer[] var2 = new Integer[var0.length];

         for (int var3 = 0; var3 < var0.length; var3++) {
            var2[var3] = var0[var3];
         }

         Arrays.sort(
            var2,
            (var0x, var1x) -> FlashChar.level(var0x) != FlashChar.level(var1x)
               ? Integer.compare(FlashChar.level(var1x), FlashChar.level(var0x))
               : Integer.compare(var0x & 8388607, var1x & 8388607)
         );
         int[] var5 = new int[var1];

         for (int var4 = 0; var4 < var1; var4++) {
            var5[var4] = var2[var4];
         }

         Arrays.sort(var5);
         return var5;
      }
   }

   public FlashMarks pruned(LevelChunk var1) {
      int var2 = var1.getPos().x;
      int var3 = var1.getPos().z;
      MutableBlockPos var4 = new MutableBlockPos();
      return this.without(
         var4x -> !FlashChar.holds(var1.getBlockState(var4.set(var2 << 4 | FlashChar.lx(var4x), FlashChar.y(var4x), var3 << 4 | FlashChar.lz(var4x))), var4x)
      );
   }

   public FlashMarks prunedAt(int var1, int var2, int var3, BlockState var4) {
      int var5 = FlashChar.key(var1, var2, var3, Direction.DOWN) & 1048575;
      return this.without(var2x -> (var2x & 1048575) == var5 && !FlashChar.holds(var4, var2x));
   }

   private FlashMarks without(IntPredicate var1) {
      ArrayList var2 = null;

      for (int var3 = 0; var3 < this.layers.size(); var3++) {
         FlashMarks.Layer var4 = this.layers.get(var3);
         FlashMarks.Layer var5 = var4.without(var1);
         if (var5 != var4 && var2 == null) {
            var2 = new ArrayList<>(this.layers.subList(0, var3));
         }

         if (var2 != null && !var5.isEmpty()) {
            var2.add(var5);
         }
      }

      return var2 == null ? this : new FlashMarks(List.copyOf(var2));
   }

   public record Layer(int detonation, long time, int[] chars, int[] shadows, long[] masks) {
      static final Codec<FlashMarks.Layer> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.INT.fieldOf("detonation").forGetter(FlashMarks.Layer::detonation),
               Codec.LONG.fieldOf("time").forGetter(FlashMarks.Layer::time),
               Codec.INT_STREAM.xmap(IntStream::toArray, IntStream::of).fieldOf("chars").forGetter(FlashMarks.Layer::chars),
               Codec.INT_STREAM.xmap(IntStream::toArray, IntStream::of).fieldOf("shadows").forGetter(FlashMarks.Layer::shadows),
               Codec.LONG_STREAM.xmap(LongStream::toArray, LongStream::of).fieldOf("masks").forGetter(FlashMarks.Layer::masks)
            )
            .apply(var0, FlashMarks.Layer::new)
      );

      boolean isEmpty() {
         return this.chars.length == 0 && this.shadows.length == 0;
      }

      FlashMarks.Layer without(IntPredicate var1) {
         int var2 = 0;
         int var3 = 0;

         for (int var7 : this.chars) {
            if (var1.test(var7)) {
               var2++;
            }
         }

         for (int var18 : this.shadows) {
            if (var1.test(var18)) {
               var3++;
            }
         }

         if (var2 == 0 && var3 == 0) {
            return this;
         } else {
            int[] var13 = new int[this.chars.length - var2];
            int[] var15 = new int[this.shadows.length - var3];
            long[] var17 = new long[var15.length * 8];
            int var19 = 0;

            for (int var11 : this.chars) {
               if (!var1.test(var11)) {
                  var13[var19++] = var11;
               }
            }

            var19 = 0;

            for (int var21 = 0; var21 < this.shadows.length; var21++) {
               if (!var1.test(this.shadows[var21])) {
                  System.arraycopy(this.masks, var21 * 8, var17, var19 * 8, 8);
                  var15[var19++] = this.shadows[var21];
               }
            }

            return new FlashMarks.Layer(this.detonation, this.time, var13, var15, var17);
         }
      }

      public int shade(int var1, int var2, int var3) {
         int var4 = 2 * (var3 * 16 + var2);
         return (int)(this.masks[var1 * 8 + (var4 >> 6)] >>> (var4 & 63)) & 3;
      }
   }
}
