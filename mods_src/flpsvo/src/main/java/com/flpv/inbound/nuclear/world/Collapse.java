package com.flpv.inbound.nuclear.world;

import com.flpv.inbound.nuclear.Detonation;
import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import it.unimi.dsi.fastutil.ints.Int2ByteMap.Entry;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class Collapse {
   static final int C = 8;
   static final int INF = 9;
   private static final int SIDE = 48;
   private static final int LO = 16;
   private static final int HI = 32;
   private static final int MAX_DRAIN = 4096;
   private static final int DRAIN_WIDTH = 16;
   private static final int LEAF_REACH = 6;
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final ThreadLocal<Collapse.Buffers> BUFFERS = ThreadLocal.withInitial(Collapse.Buffers::new);
   private byte[] before;
   private byte[] after;
   private int[] ring;
   final RuinWindow w;
   final Blast[] blasts = new Blast[9];
   final int yb;
   final int yt;
   final int h;
   final int surface;
   final long[] gone;
   final long[] drained;
   final Long2ObjectOpenHashMap<BlockState> changes = new Long2ObjectOpenHashMap();
   final int[] removed = new int[256];
   final int[] wood = new int[256];
   final int[] ground = new int[256];
   final LongArrayList leaves = new LongArrayList();
   final LongArrayList fluidTicks = new LongArrayList();
   private final Detonation d;
   private final boolean blockDamage;

   private Collapse(RuinContext.Grid var1) {
      this.w = var1.windowOf(0, 0);
      this.d = var1.ctx().d;
      this.blockDamage = var1.blockDamage();

      for (int var2 = 0; var2 < 9; var2++) {
         if (this.w.present(var2)) {
            this.blasts[var2] = var1.blast(var2 % 3 - 1, var2 / 3 - 1);
         }
      }

      int var13 = Integer.MAX_VALUE;
      int var3 = this.w.minY;

      for (int var4 = 0; var4 < 48; var4++) {
         for (int var5 = 0; var5 < 48; var5++) {
            int var6 = this.w.solid(var5, var4);
            int var7 = this.w.top(var5, var4);
            if (var6 != Integer.MIN_VALUE) {
               var13 = Math.min(var13, var6);
            }

            if (var7 != Integer.MIN_VALUE) {
               var3 = Math.max(var3, var7);
            }
         }
      }

      for (int var14 = 0; var14 < 9; var14++) {
         if (this.blasts[var14] != null && this.blasts[var14].removed().length != 0) {
            int var16 = this.blasts[var14].removed()[0];
            var13 = Math.min(var13, this.w.minY + (var16 >>> 12 << 4) + (var16 >> 8 & 15));
         }
      }

      if (var13 == Integer.MAX_VALUE) {
         var13 = var3;
      }

      int var15 = Integer.MAX_VALUE;

      for (int var17 = 0; var17 < 48; var17++) {
         for (int var19 = 0; var19 < 48; var19++) {
            int var21 = this.w.solid(var19, var17);
            if (var21 != Integer.MIN_VALUE && this.w.has(var19, var17)) {
               var15 = Math.min(var15, var21);
            }
         }
      }

      this.surface = var15 == Integer.MAX_VALUE ? this.w.minY - 1 : var15;
      this.yb = Math.max(this.w.minY, var13 - 16);
      this.yt = Math.min(this.w.maxY - 1, Math.max(var3, this.yb) + 1);
      this.h = this.yt - this.yb + 1;
      this.gone = new long[2304 * this.h + 63 >> 6];
      this.drained = new long[this.gone.length];

      for (int var18 = 0; var18 < 9; var18++) {
         if (this.blasts[var18] != null) {
            int var20 = var18 % 3 << 4;
            int var22 = var18 / 3 << 4;

            for (int var11 : this.blasts[var18].removed()) {
               int var12 = this.w.minY + (var11 >>> 12 << 4) + (var11 >> 8 & 15);
               if (var12 >= this.yb && var12 <= this.yt) {
                  set(this.gone, this.idx(var20 + (var11 & 15), var12, var22 + (var11 >> 4 & 15)));
               }
            }
         }
      }
   }

   static Collapse solve(RuinContext.Grid var0) {
      Collapse var1 = new Collapse(var0);
      var1.run();
      return var1;
   }

   RuinWindow.Stamp stamp() {
      return this.w.stamp();
   }

   Blast blast() {
      return this.blasts[4];
   }

   int idx(int var1, int var2, int var3) {
      return ((var2 - this.yb) * 48 + var3) * 48 + var1;
   }

   boolean inside(int var1, int var2, int var3) {
      return var1 >= 0 && var1 < 48 && var3 >= 0 && var3 < 48 && var2 >= this.yb && var2 <= this.yt;
   }

   static boolean bit(long[] var0, int var1) {
      return (var0[var1 >> 6] & 1L << (var1 & 63)) != 0L;
   }

   static void set(long[] var0, int var1) {
      var0[var1 >> 6] = var0[var1 >> 6] | 1L << (var1 & 63);
   }

   boolean isGone(int var1, int var2, int var3) {
      return this.inside(var1, var2, var3) && bit(this.gone, this.idx(var1, var2, var3));
   }

   Blast.Props props(int var1, int var2, int var3) {
      return this.w.props(var1, var2, var3);
   }

   private void run() {
      IntArrayList var1 = new IntArrayList();

      for (int var2 = 0; var2 < 9; var2++) {
         Blast var3 = this.blasts[var2];
         if (var3 != null) {
            int var4 = var2 % 3 << 4;
            int var5 = var2 / 3 << 4;

            for (int var9 : var3.removed()) {
               int var10 = var4 + (var9 & 15);
               int var11 = var5 + (var9 >> 4 & 15);
               int var12 = this.w.minY + (var9 >>> 12 << 4) + (var9 >> 8 & 15);
               if (this.inside(var10, var12, var11)) {
                  var1.add(this.idx(var10, var12, var11));
               }
            }
         }
      }

      if (!var1.isEmpty()) {
         for (int var20 : Blast.remnants(this.w, this.d, this.blasts, 9, this.blockDamage)) {
            int var22 = var20 & 63;
            int var24 = var20 >> 6 & 63;
            int var26 = this.w.minY + (var20 >>> 12);
            if (this.inside(var22, var26, var24) && !this.isGone(var22, var26, var24)) {
               set(this.gone, this.idx(var22, var26, var24));
               var1.add(this.idx(var22, var26, var24));
            }
         }
      }

      boolean var14 = false;
      boolean var16 = false;

      for (int var18 = 0; var18 < var1.size(); var18++) {
         int var21 = var1.getInt(var18);
         int var23 = var21 % 48;
         int var25 = var21 / 48 % 48;
         int var27 = var21 / 2304 + this.yb;
         Blast.Props var28 = this.props(var23, var27, var25);
         if (var28.log()) {
            var14 = true;
         }

         if (!var16
            && var28.bearing()
            && !var28.log()
            && (
               this.standing(var23, var27 + 1, var25)
                  || this.standing(var23 + 1, var27, var25)
                  || this.standing(var23 - 1, var27, var25)
                  || this.standing(var23, var27, var25 + 1)
                  || this.standing(var23, var27, var25 - 1)
            )) {
            var16 = true;
         }
      }

      if (!var14) {
         for (int var19 = 0; var19 < 9 && !var14; var19++) {
            var14 = this.blasts[var19] != null && !this.blasts[var19].trees().isEmpty();
         }
      }

      if (var16) {
         this.support();
      }

      if (var14) {
         this.leaves();
      }

      if (!var1.isEmpty()) {
         this.drain();
      }

      this.attachments();
      this.collect();
   }

   private boolean standing(int var1, int var2, int var3) {
      return this.inside(var1, var2, var3) && !this.isGone(var1, var2, var3) && this.props(var1, var2, var3).bearing();
   }

   private void support() {
      int var1 = 2304 * this.h;
      this.buffers(var1);
      long[] var2 = this.fixedCells();
      this.distances(this.before, false, var1, var2);
      this.distances(this.after, true, var1, var2);
      long[] var3 = new long[this.gone.length];
      IntArrayList var4 = new IntArrayList();
      IntArrayList var5 = new IntArrayList();

      for (int var6 = this.yb; var6 <= this.yt; var6++) {
         for (int var7 = 8; var7 < 40; var7++) {
            for (int var8 = 8; var8 < 40; var8++) {
               int var9 = this.idx(var8, var6, var7);
               if (!bit(this.gone, var9)) {
                  Blast.Props var10 = this.props(var8, var6, var7);
                  if (var10.bearing()) {
                     if (this.falls(var9, this.after[var9], var10)) {
                        var4.add(var9);
                        set(var3, var9);
                     } else if (this.after[var9] > 0
                        && var10.span() > 0
                        && !var10.fixed()
                        && var10.response().kind() == BlockResponse.Kind.GROUND
                        && this.spanned(var8, var6, var7, false, var3)) {
                        var5.add(var9);
                     }
                  }
               }
            }
         }
      }

      while (true) {
         int var21 = var4.size();
         if (!this.unspanned(var5, var3, var4)) {
            IntArrayList var23 = new IntArrayList();

            for (int var25 = this.yb; var25 <= this.yt; var25++) {
               for (int var29 = 8; var29 < 40; var29++) {
                  for (int var32 = 8; var32 < 40; var32++) {
                     int var34 = this.idx(var32, var25, var29);
                     if (this.unsupported(var34, var32, var25, var29, var3)
                        && (this.touches(var32, var25, var29, this.gone) || this.touches(var32, var25, var29, var3))) {
                        set(var3, var34);
                        var23.add(var34);
                     }
                  }
               }
            }

            for (int var26 = 0; var26 < var23.size(); var26++) {
               int var30 = var23.getInt(var26);
               int var33 = var30 % 48;
               int var35 = var30 / 48 % 48;
               int var36 = var30 / 2304 + this.yb;
               var4.add(var30);

               for (Direction var16 : Direction.values()) {
                  int var17 = var33 + var16.getStepX();
                  int var18 = var36 + var16.getStepY();
                  int var19 = var35 + var16.getStepZ();
                  if (var17 >= 8 && var17 < 40 && var19 >= 8 && var19 < 40 && this.inside(var17, var18, var19)) {
                     int var20 = this.idx(var17, var18, var19);
                     if (this.unsupported(var20, var17, var18, var19, var3)) {
                        set(var3, var20);
                        var23.add(var20);
                     }
                  }
               }
            }

            for (int var27 = 0; var27 < var4.size(); var27++) {
               set(this.gone, var4.getInt(var27));
            }

            return;
         }

         IntArrayList var22 = this.reroute(var4, var21, var3);

         for (int var24 = 0; var24 < var22.size(); var24++) {
            int var28 = var22.getInt(var24);
            int var31 = var28 % 48;
            int var11 = var28 / 48 % 48;
            int var12 = var28 / 2304 + this.yb;
            if (var31 >= 8
               && var31 < 40
               && var11 >= 8
               && var11 < 40
               && !bit(var3, var28)
               && this.falls(var28, this.after[var28], this.props(var31, var12, var11))) {
               var4.add(var28);
               set(var3, var28);
            }
         }
      }
   }

   private boolean unsupported(int var1, int var2, int var3, int var4, long[] var5) {
      if (!bit(this.gone, var1) && !bit(var5, var1) && this.before[var1] >= 9 && this.after[var1] >= 9) {
         Blast.Props var6 = this.props(var2, var3, var4);
         return var6.bearing() && !var6.fixed() && var6.response().kind() != BlockResponse.Kind.GROUND;
      } else {
         return false;
      }
   }

   private boolean touches(int var1, int var2, int var3, long[] var4) {
      for (Direction var8 : Direction.values()) {
         int var9 = var1 + var8.getStepX();
         int var10 = var2 + var8.getStepY();
         int var11 = var3 + var8.getStepZ();
         if (this.inside(var9, var10, var11) && bit(var4, this.idx(var9, var10, var11)) && this.props(var9, var10, var11).bearing()) {
            return true;
         }
      }

      return false;
   }

   private boolean falls(int var1, int var2, Blast.Props var3) {
      if (var3.fixed()) {
         return false;
      } else {
         byte var4 = this.before[var1];
         return var2 <= var3.span()
            ? var2 > var4 && var3.response().kind() == BlockResponse.Kind.GROUND
            : var4 <= var3.span() || var4 < 9 && var2 >= Math.min(var4 + 3, 9);
      }
   }

   private boolean unspanned(IntArrayList var1, long[] var2, IntArrayList var3) {
      boolean var4 = false;
      boolean var5 = true;

      while (var5) {
         var5 = false;

         for (int var6 = 0; var6 < var1.size(); var6++) {
            int var7 = var1.getInt(var6);
            if (!bit(var2, var7)) {
               int var8 = var7 % 48;
               int var9 = var7 / 48 % 48;
               int var10 = var7 / 2304 + this.yb;
               if (!this.standingAfter(var8, var10 - 1, var9, var2) && !this.spanned(var8, var10, var9, true, var2)) {
                  set(var2, var7);
                  var3.add(var7);
                  var4 = true;
                  var5 = true;
               }
            }
         }
      }

      return var4;
   }

   private IntArrayList reroute(IntArrayList var1, int var2, long[] var3) {
      long[] var4 = new long[this.gone.length];
      long[] var5 = new long[this.gone.length];
      LongHeapPriorityQueue var6 = new LongHeapPriorityQueue();
      IntArrayList var7 = new IntArrayList();

      for (int var8 = var2; var8 < var1.size(); var8++) {
         this.successors(var1.getInt(var8), var6, var3, var5);
      }

      while (!var6.isEmpty()) {
         int var25 = (int)var6.dequeueLong();
         if (!bit(var4, var25)) {
            set(var4, var25);
            int var9 = var25 % 48;
            int var10 = var25 / 48 % 48;
            int var11 = var25 / 2304 + this.yb;
            boolean var12 = false;

            for (Direction var16 : Direction.values()) {
               int var17 = var9 + var16.getStepX();
               int var18 = var11 + var16.getStepY();
               int var19 = var10 + var16.getStepZ();
               if (this.standingAfter(var17, var18, var19, var3)) {
                  int var20 = this.idx(var17, var18, var19);
                  if (!bit(var5, var20) && this.after[var20] + (var16 == Direction.DOWN ? 0 : 1) == this.after[var25] && this.leads(var20, var17, var18, var19)
                     )
                   {
                     var12 = true;
                     break;
                  }
               }
            }

            if (!var12) {
               set(var5, var25);
               var7.add(var25);
               if (this.leads(var25, var9, var11, var10)) {
                  this.successors(var25, var6, var3, var5);
               }
            }
         }
      }

      IntArrayList[] var26 = new IntArrayList[9];

      for (int var27 = 0; var27 < var7.size(); var27++) {
         this.after[var7.getInt(var27)] = 9;
      }

      for (int var28 = 0; var28 < var7.size(); var28++) {
         int var30 = var7.getInt(var28);
         int var32 = var30 % 48;
         int var34 = var30 / 48 % 48;
         int var36 = var30 / 2304 + this.yb;
         int var38 = 9;

         for (Direction var46 : Direction.values()) {
            int var48 = var32 + var46.getStepX();
            int var50 = var36 + var46.getStepY();
            int var21 = var34 + var46.getStepZ();
            if (this.standingAfter(var48, var50, var21, var3)) {
               int var22 = this.idx(var48, var50, var21);
               if (!bit(var5, var22) && this.leads(var22, var48, var50, var21)) {
                  var38 = Math.min(var38, this.after[var22] + (var46 == Direction.DOWN ? 0 : 1));
               }
            }
         }

         if (var38 <= 8) {
            this.after[var30] = (byte)var38;
            (var26[var38] == null ? (var26[var38] = new IntArrayList()) : var26[var38]).add(var30);
         }
      }

      for (int var29 = 1; var29 <= 8; var29++) {
         IntArrayList var31 = var26[var29];

         for (int var33 = 0; var31 != null && var33 < var31.size(); var33++) {
            int var35 = var31.getInt(var33);
            int var37 = var35 % 48;
            int var39 = var35 / 48 % 48;
            int var41 = var35 / 2304 + this.yb;
            if (this.after[var35] == var29 && this.leads(var35, var37, var41, var39)) {
               for (Direction var49 : Direction.values()) {
                  int var51 = var37 + var49.getStepX();
                  int var52 = var41 + var49.getStepY();
                  int var53 = var39 + var49.getStepZ();
                  if (this.standingAfter(var51, var52, var53, var3)) {
                     int var23 = this.idx(var51, var52, var53);
                     int var24 = var29 + (var49 == Direction.UP ? 0 : 1);
                     if (bit(var5, var23) && var24 <= 8 && this.after[var23] > var24) {
                        this.after[var23] = (byte)var24;
                        (var26[var24] == null ? (var26[var24] = new IntArrayList()) : var26[var24]).add(var23);
                     }
                  }
               }
            }
         }
      }

      return var7;
   }

   private void successors(int var1, LongHeapPriorityQueue var2, long[] var3, long[] var4) {
      int var5 = var1 % 48;
      int var6 = var1 / 48 % 48;
      int var7 = var1 / 2304 + this.yb;
      byte var8 = this.after[var1];

      for (Direction var12 : Direction.values()) {
         int var13 = var5 + var12.getStepX();
         int var14 = var7 + var12.getStepY();
         int var15 = var6 + var12.getStepZ();
         if (this.standingAfter(var13, var14, var15, var3)) {
            int var16 = this.idx(var13, var14, var15);
            int var17 = var8 + (var12 == Direction.UP ? 0 : 1);
            if (!bit(var4, var16) && var17 <= 8 && this.after[var16] == var17) {
               var2.enqueue((long)(var17 * this.h + var14 - this.yb) << 32 | var16);
            }
         }
      }
   }

   private boolean leads(int var1, int var2, int var3, int var4) {
      return this.after[var1] == 0 || this.after[var1] < 9 && !this.falls(var1, this.after[var1], this.props(var2, var3, var4));
   }

   private boolean standingAfter(int var1, int var2, int var3, long[] var4) {
      if (!this.inside(var1, var2, var3)) {
         return false;
      } else {
         int var5 = this.idx(var1, var2, var3);
         return !bit(this.gone, var5) && !bit(var4, var5) && this.props(var1, var2, var3).bearing();
      }
   }

   private boolean spanned(int var1, int var2, int var3, boolean var4, long[] var5) {
      int var6 = this.props(var1, var2, var3).span();
      return this.reaches(var1, var2, var3, 1, 0, var6, var4, var5) && this.reaches(var1, var2, var3, -1, 0, var6, var4, var5)
         || this.reaches(var1, var2, var3, 0, 1, var6, var4, var5) && this.reaches(var1, var2, var3, 0, -1, var6, var4, var5);
   }

   private boolean reaches(int var1, int var2, int var3, int var4, int var5, int var6, boolean var7, long[] var8) {
      byte[] var9 = var7 ? this.after : this.before;

      for (int var10 = 1; var10 <= var6; var10++) {
         int var11 = var1 + var4 * var10;
         int var12 = var3 + var5 * var10;
         if (!this.inside(var11, var2, var12)) {
            return false;
         }

         int var13 = this.idx(var11, var2, var12);
         Blast.Props var14 = this.props(var11, var2, var12);
         if (var7 ? !this.standingAfter(var11, var2, var12, var8) || !this.leads(var13, var11, var2, var12) : !var14.bearing()) {
            return false;
         }

         if (var9[var13] == 0 && var14.span() > 0) {
            return true;
         }
      }

      return false;
   }

   private boolean bearing(int var1, int var2, int var3, int var4, boolean var5) {
      return var5 && bit(this.gone, var1) ? false : this.props(var2, var3, var4).bearing();
   }

   private long[] fixedCells() {
      long[] var1 = new long[this.gone.length];

      for (int var2 = 0; var2 < 9; var2++) {
         if (this.w.present(var2)) {
            int var3 = var2 % 3 << 4;
            int var4 = var2 / 3 << 4;

            for (int var5 = this.yb - this.w.minY >> 4; var5 <= this.yt - this.w.minY >> 4; var5++) {
               if (this.w.mayHave(var2, var5, var1x -> this.w.view.get(var1x).fixed() && this.w.view.get(var1x).bearing())) {
                  for (int var6 = Math.max(this.yb, this.w.minY + (var5 << 4)); var6 <= Math.min(this.yt, this.w.minY + (var5 << 4) + 15); var6++) {
                     for (int var7 = 0; var7 < 16; var7++) {
                        for (int var8 = 0; var8 < 16; var8++) {
                           Blast.Props var9 = this.props(var3 + var8, var6, var4 + var7);
                           if (var9.fixed() && var9.bearing()) {
                              set(var1, this.idx(var3 + var8, var6, var4 + var7));
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return var1;
   }

   private void distances(byte[] var1, boolean var2, int var3, long[] var4) {
      Arrays.fill(var1, 0, var3, (byte)9);
      int var5 = var3 + 1;
      int var6 = 0;
      int var7 = 0;

      for (int var8 = this.yb; var8 <= this.yt; var8++) {
         boolean var9 = var8 == this.yb || var8 <= this.surface;

         for (int var10 = 0; var10 < 48; var10++) {
            for (int var11 = 0; var11 < 48; var11++) {
               int var12 = this.idx(var11, var8, var10);
               if ((var9 || bit(var4, var12)) && this.bearing(var12, var11, var8, var10, var2)) {
                  var1[var12] = 0;
                  this.ring[var7] = var12;
                  var7 = (var7 + 1) % var5;
               }
            }
         }

         if (!var9 && var8 > this.surface) {
            int var25 = (var8 - this.yb) * 48 * 48 >> 6;

            for (int var27 = (this.yt - this.yb + 1) * 48 * 48 + 63 >> 6; var25 < var27; var25++) {
               long var29 = var4[var25];

               while (var29 != 0L) {
                  int var14 = var25 << 6 | Long.numberOfTrailingZeros(var29);
                  var29 &= var29 - 1L;
                  if (var14 < var3 && var1[var14] != 0) {
                     int var15 = var14 % 48;
                     int var16 = var14 / 48 % 48;
                     int var17 = var14 / 2304 + this.yb;
                     if (this.bearing(var14, var15, var17, var16, var2)) {
                        var1[var14] = 0;
                        this.ring[var7] = var14;
                        var7 = (var7 + 1) % var5;
                     }
                  }
               }
            }
            break;
         }
      }

      while (var6 != var7) {
         int var23 = this.ring[var6];
         var6 = (var6 + 1) % var5;
         byte var24 = var1[var23];
         int var26 = var23 % 48;
         int var28 = var23 / 48 % 48;
         int var30 = var23 / 2304 + this.yb;
         if (!var2 || var24 <= 0 || !this.falls(var23, var24, this.props(var26, var30, var28))) {
            for (Direction var33 : Direction.values()) {
               int var34 = var26 + var33.getStepX();
               int var18 = var30 + var33.getStepY();
               int var19 = var28 + var33.getStepZ();
               if (this.inside(var34, var18, var19)) {
                  int var20 = var33 == Direction.UP ? 0 : 1;
                  int var21 = var24 + var20;
                  if (var21 <= 8) {
                     int var22 = this.idx(var34, var18, var19);
                     if (var1[var22] > var21 && this.bearing(var22, var34, var18, var19, var2)) {
                        var1[var22] = (byte)var21;
                        if (var20 == 0) {
                           var6 = (var6 - 1 + var5) % var5;
                           this.ring[var6] = var22;
                        } else {
                           this.ring[var7] = var22;
                           var7 = (var7 + 1) % var5;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void buffers(int var1) {
      Collapse.Buffers var2 = BUFFERS.get();
      if (var2.before.length < var1) {
         var2.before = new byte[var1];
         var2.after = new byte[var1];
         var2.ring = new int[var1 + 1];
      }

      this.before = var2.before;
      this.after = var2.after;
      this.ring = var2.ring;
   }

   static void releaseBuffers() {
      Collapse.Buffers var0 = BUFFERS.get();
      var0.before = var0.after = new byte[0];
      var0.ring = new int[0];
   }

   private void leaves() {
      IntArrayList var1 = new IntArrayList();

      for (int var2 = 0; var2 < this.gone.length; var2++) {
         long var3 = this.gone[var2];

         while (var3 != 0L) {
            int var5 = var2 << 6 | Long.numberOfTrailingZeros(var3);
            var3--;
            int var6 = var5 % 48;
            int var7 = var5 / 48 % 48;
            int var8 = var5 / 2304 + this.yb;
            Blast.Props var9 = this.props(var6, var8, var7);
            if (var9.leaves() || var9.log()) {
               var1.add(var5);
            }
         }
      }

      if (!var1.isEmpty()) {
         Int2ByteOpenHashMap var21 = new Int2ByteOpenHashMap();
         IntArrayList var22 = new IntArrayList();
         IntArrayList var4 = new IntArrayList();
         IntListIterator var23 = var1.iterator();

         while (var23.hasNext()) {
            int var25 = var23.next();
            var21.put(var25, (byte)0);
            var4.add(var25);
         }

         for (int var26 = 0; var26 < var4.size(); var26++) {
            int var29 = var4.getInt(var26);
            byte var31 = var21.get(var29);
            if (var31 <= 12) {
               int var33 = var29 % 48;
               int var10 = var29 / 48 % 48;
               int var11 = var29 / 2304 + this.yb;

               for (Direction var15 : Direction.values()) {
                  int var16 = var33 + var15.getStepX();
                  int var17 = var11 + var15.getStepY();
                  int var18 = var10 + var15.getStepZ();
                  if (this.inside(var16, var17, var18)) {
                     int var19 = this.idx(var16, var17, var18);
                     if (!var21.containsKey(var19)) {
                        Blast.Props var20 = this.props(var16, var17, var18);
                        if (var20.log()) {
                           var21.put(var19, (byte)(var31 + 1));
                           var22.add(var19);
                        } else if (var20.leaves()) {
                           var21.put(var19, (byte)(var31 + 1));
                           var4.add(var19);
                        }
                     }
                  }
               }
            }
         }

         var23 = var1.iterator();

         while (var23.hasNext()) {
            int var27 = var23.next();
            if (this.props(var27 % 48, var27 / 2304 + this.yb, var27 / 48 % 48).log()) {
               var22.add(var27);
            }
         }

         Int2ByteOpenHashMap var28 = this.leafDistances(var21, var22, false);
         Int2ByteOpenHashMap var30 = this.leafDistances(var21, var22, true);
         ObjectIterator var32 = var21.int2ByteEntrySet().iterator();

         while (var32.hasNext()) {
            Entry var34 = (Entry)var32.next();
            int var35 = var34.getIntKey();
            if (var34.getByteValue() <= 6 && !bit(this.gone, var35)) {
               int var36 = var35 % 48;
               int var37 = var35 / 48 % 48;
               int var38 = var35 / 2304 + this.yb;
               if (var36 >= 8
                  && var36 < 40
                  && var37 >= 8
                  && var37 < 40
                  && this.props(var36, var38, var37).leaves()
                  && var28.getOrDefault(var35, (byte)7) <= 6
                  && var30.getOrDefault(var35, (byte)7) > 6) {
                  set(this.gone, var35);
               }
            }
         }
      }
   }

   private Int2ByteOpenHashMap leafDistances(Int2ByteOpenHashMap var1, IntArrayList var2, boolean var3) {
      Int2ByteOpenHashMap var4 = new Int2ByteOpenHashMap();
      IntArrayList var5 = new IntArrayList();
      IntListIterator var6 = var2.iterator();

      while (var6.hasNext()) {
         int var7 = var6.next();
         if ((!var3 || !bit(this.gone, var7)) && !var4.containsKey(var7)) {
            var4.put(var7, (byte)0);
            var5.add(var7);
         }
      }

      for (int var21 = 0; var21 < var5.size(); var21++) {
         int var8 = var5.getInt(var21);
         byte var9 = var4.get(var8);
         if (var9 < 6) {
            int var10 = var8 % 48;
            int var11 = var8 / 48 % 48;
            int var12 = var8 / 2304 + this.yb;

            for (Direction var16 : Direction.values()) {
               int var17 = var10 + var16.getStepX();
               int var18 = var12 + var16.getStepY();
               int var19 = var11 + var16.getStepZ();
               if (this.inside(var17, var18, var19)) {
                  int var20 = this.idx(var17, var18, var19);
                  if (var1.containsKey(var20) && !var4.containsKey(var20) && (!var3 || !bit(this.gone, var20)) && this.props(var17, var18, var19).leaves()) {
                     var4.put(var20, (byte)(var9 + 1));
                     var5.add(var20);
                  }
               }
            }
         }
      }

      return var4;
   }

   private void drain() {
      long[] var1 = new long[this.gone.length];
      long[] var2 = new long[this.gone.length];
      IntArrayList var3 = new IntArrayList();

      for (int var4 = this.yb; var4 <= this.yt; var4++) {
         for (int var5 = 16; var5 < 32; var5++) {
            for (int var6 = 16; var6 < 32; var6++) {
               int var7 = this.idx(var6, var4, var5);
               if (!bit(var1, var7) && !bit(this.gone, var7) && this.props(var6, var4, var5).fluid()) {
                  var3.clear();
                  var3.add(var7);
                  set(var1, var7);
                  boolean var8 = false;
                  boolean var9 = false;
                  int var10 = var6;
                  int var11 = var6;
                  int var12 = var5;
                  int var13 = var5;

                  for (int var14 = 0; var14 < var3.size() && !var8; var14++) {
                     int var15 = var3.getInt(var14);
                     int var16 = var15 % 48;
                     int var17 = var15 / 48 % 48;
                     int var18 = var15 / 2304 + this.yb;

                     for (Direction var22 : Direction.values()) {
                        int var23 = var16 + var22.getStepX();
                        int var24 = var18 + var22.getStepY();
                        int var25 = var17 + var22.getStepZ();
                        if (!this.inside(var23, var24, var25)) {
                           if (var24 <= this.yt && this.props(var23, var24, var25).fluid()) {
                              var8 = true;
                           }
                        } else {
                           int var26 = this.idx(var23, var24, var25);
                           if (bit(this.gone, var26)) {
                              var9 = true;
                           } else if (this.props(var23, var24, var25).fluid()) {
                              if (bit(var2, var26)) {
                                 var8 = true;
                              }

                              if (!bit(var1, var26)) {
                                 set(var1, var26);
                                 var3.add(var26);
                                 var10 = Math.min(var10, var23);
                                 var11 = Math.max(var11, var23);
                                 var12 = Math.min(var12, var25);
                                 var13 = Math.max(var13, var25);
                              }
                           }
                        }
                     }

                     if (var3.size() > 4096 || var11 - var10 >= 16 || var13 - var12 >= 16) {
                        var8 = true;
                     }
                  }

                  if (var8) {
                     for (int var28 = 0; var28 < var3.size(); var28++) {
                        set(var2, var3.getInt(var28));
                     }
                  } else if (var9) {
                     for (int var27 = 0; var27 < var3.size(); var27++) {
                        set(this.drained, var3.getInt(var27));
                        set(this.gone, var3.getInt(var27));
                     }
                  }
               }
            }
         }
      }
   }

   private void attachments() {
      for (int var1 = 0; var1 < 2; var1++) {
         for (int var2 = Math.max(this.yb, this.w.minY + 1); var2 <= this.yt; var2++) {
            for (int var3 = 16; var3 < 32; var3++) {
               for (int var4 = 16; var4 < 32; var4++) {
                  int var5 = this.idx(var4, var2, var3);
                  if (!bit(this.gone, var5)) {
                     Blast.Props var6 = this.props(var4, var2, var3);
                     if (!var6.air()
                        && !var6.fluid()
                        && !var6.fixed()
                        && (!var6.bearing() && !var6.leaves() || attached(this.w.get(var4, var2, var3)))
                        && this.detached(var4, var2, var3, this.w.get(var4, var2, var3), var6)) {
                        set(this.gone, var5);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean attached(BlockState var0) {
      Block var1 = var0.getBlock();
      return var1 instanceof DoorBlock
         || var1 instanceof DoublePlantBlock
         || var1 instanceof BedBlock
         || var1 instanceof FaceAttachedHorizontalDirectionalBlock
         || var1 instanceof WallTorchBlock
         || var1 instanceof WallSignBlock
         || var1 instanceof WallBannerBlock
         || var1 instanceof LadderBlock;
   }

   private boolean detached(int var1, int var2, int var3, BlockState var4, Blast.Props var5) {
      if (var5.fixed()) {
         return false;
      } else {
         Block var6 = var4.getBlock();
         if ((var6 instanceof DoorBlock || var6 instanceof DoublePlantBlock) && var4.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            boolean var11 = var4.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER;
            return this.isGone(var1, var11 ? var2 + 1 : var2 - 1, var3) || var11 && this.isGone(var1, var2 - 1, var3);
         } else if (var6 instanceof BedBlock) {
            Direction var10 = (Direction)var4.getValue(BedBlock.FACING);
            Direction var12 = var4.getValue(BedBlock.PART) == BedPart.FOOT ? var10 : var10.getOpposite();
            return this.isGone(var1 + var12.getStepX(), var2, var3 + var12.getStepZ()) || this.isGone(var1, var2 - 1, var3);
         } else if (var6 instanceof FaceAttachedHorizontalDirectionalBlock) {
            AttachFace var9 = (AttachFace)var4.getValue(BlockStateProperties.ATTACH_FACE);
            if (var9 == AttachFace.FLOOR) {
               return this.isGone(var1, var2 - 1, var3);
            } else if (var9 == AttachFace.CEILING) {
               return this.isGone(var1, var2 + 1, var3);
            } else {
               Direction var8 = ((Direction)var4.getValue(BlockStateProperties.HORIZONTAL_FACING)).getOpposite();
               return this.isGone(var1 + var8.getStepX(), var2, var3 + var8.getStepZ());
            }
         } else if (!(var6 instanceof WallTorchBlock)
            && !(var6 instanceof WallSignBlock)
            && !(var6 instanceof WallBannerBlock)
            && !(var6 instanceof LadderBlock)) {
            return !var5.bearing() && !var5.leaves() ? this.isGone(var1, var2 - 1, var3) : false;
         } else {
            Direction var7 = ((Direction)var4.getValue(BlockStateProperties.HORIZONTAL_FACING)).getOpposite();
            return this.isGone(var1 + var7.getStepX(), var2, var3 + var7.getStepZ());
         }
      }
   }

   private void collect() {
      Arrays.fill(this.ground, Integer.MIN_VALUE);
      Blast var1 = this.blasts[4];

      for (int var2 = 16; var2 < 32; var2++) {
         for (int var3 = 16; var3 < 32; var3++) {
            int var4 = var2 - 16 << 4 | var3 - 16;

            for (int var5 = this.yt; var5 >= this.yb; var5--) {
               int var6 = this.idx(var3, var5, var2);
               Blast.Props var7 = this.props(var3, var5, var2);
               if (bit(this.gone, var6)) {
                  if (!var7.air()) {
                     long var8 = BlockPos.asLong(this.w.x0 + var3, var5, this.w.z0 + var2);
                     this.changes.put(var8, var7.waterlogged() && this.wet(var3, var5, var2) ? Blocks.WATER.defaultBlockState() : AIR);
                     if (var7.leaves() && var1 != null && var1.gone(var3 - 16, var5, var2 - 16)) {
                        this.leaves.add(var8);
                     }

                     if (!var7.fluid() && !var7.leaves() && !var7.log() && var7.rubble()) {
                        this.removed[var4]++;
                        if (var7.wood()) {
                           this.wood[var4]++;
                        }
                     }
                  }
               } else if (this.ground[var4] == Integer.MIN_VALUE && var7.bearing() && !var7.log()) {
                  this.ground[var4] = var5;
               }
            }
         }
      }

      for (int var15 = this.yb; var15 <= this.yt; var15++) {
         for (int var16 = 15; var16 <= 32; var16++) {
            for (int var17 = 15; var17 <= 32; var17++) {
               int var18 = this.idx(var17, var15, var16);
               if (!bit(this.gone, var18) && this.props(var17, var15, var16).fluid()) {
                  boolean var19 = var17 >= 16 && var17 < 32 && var16 >= 16 && var16 < 32;
                  boolean var20 = false;

                  for (Direction var11 : Direction.values()) {
                     int var12 = var17 + var11.getStepX();
                     int var13 = var15 + var11.getStepY();
                     int var14 = var16 + var11.getStepZ();
                     if (this.isGone(var12, var13, var14) && (var19 || var12 >= 16 && var12 < 32 && var14 >= 16 && var14 < 32)) {
                        var20 = true;
                     }
                  }

                  if (var20) {
                     this.fluidTicks.add(BlockPos.asLong(this.w.x0 + var17, var15, this.w.z0 + var16));
                  }
               }
            }
         }
      }
   }

   private boolean wet(int var1, int var2, int var3) {
      for (Direction var7 : Direction.values()) {
         if (var7 != Direction.DOWN) {
            int var8 = var1 + var7.getStepX();
            int var9 = var2 + var7.getStepY();
            int var10 = var3 + var7.getStepZ();
            if (this.inside(var8, var9, var10) && !bit(this.drained, this.idx(var8, var9, var10))) {
               Blast.Props var11 = this.props(var8, var9, var10);
               if ((var11.fluid() || var11.waterlogged()) && !this.isGone(var8, var9, var10)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static final class Buffers {
      byte[] before = new byte[0];
      byte[] after = new byte[0];
      int[] ring = new int[0];
   }
}
