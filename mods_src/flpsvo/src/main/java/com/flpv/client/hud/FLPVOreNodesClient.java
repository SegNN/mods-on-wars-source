package com.flpv.client.hud;

import com.flpv.client.gui.economy.FLPVMiningScreen;
import com.flpv.client.gui.economy.MiningApp;
import com.flpv.client.gui.economy.MiningGameApp;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public final class FLPVOreNodesClient {
   private static final Map<Long, Long> NODES = new HashMap<>();

   private FLPVOreNodesClient() {
   }

   public static synchronized void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 2) {
         int var15 = var1.readVarInt();
         byte var16 = var1.readByte();
         int var18 = var1.readVarInt();
         int var20 = var1.readVarInt();
         int var22 = var1.readVarInt();
         float var24 = var1.readFloat();
         int var26 = var1.readVarInt();
         int var28 = var1.isReadable() ? var1.readVarInt() : 0;
         if (Minecraft.getInstance().screen instanceof FLPVMiningScreen var29 && var29.window() instanceof MiningApp var31) {
            var31.serverState(var15, var16, var18, var20, var22, var24, var26, var28);
         }
      } else if (var0 != 3) {
         if (var0 == 1) {
            NODES.clear();
            long var14 = System.currentTimeMillis();
            int var17 = var1.readVarInt();

            for (int var19 = 0; var19 < var17; var19++) {
               int var21 = var1.readInt();
               int var23 = var1.readInt();
               int var25 = var1.readInt();
               int var27 = var1.readVarInt();
               NODES.put(BlockPos.asLong(var21, var23, var25), var27 <= 0 ? 0L : var14 + var27 * 1000L);
            }
         }
      } else {
         int var2 = var1.readVarInt();
         byte var3 = var1.readByte();
         int var4 = var1.readVarInt();
         int var5 = var1.readVarInt();
         int var6 = var1.readVarInt();
         int var7 = var1.readVarInt();
         int var8 = var1.readVarInt();
         int var9 = Math.min(64, Math.max(0, var1.readVarInt()));
         float[] var10 = new float[var9];

         for (int var11 = 0; var11 < var9; var11++) {
            var10[var11] = var1.readFloat();
         }

         if (Minecraft.getInstance().screen instanceof FLPVMiningScreen var30 && var30.window() instanceof MiningGameApp var12) {
            var12.gameState(var2, var3, var4, var5, var6, var7, var8, var10);
         }
      }
   }

   public static synchronized void clear() {
      NODES.clear();
   }

   public static synchronized boolean isNode(BlockPos var0) {
      return var0 != null && NODES.containsKey(var0.asLong());
   }

   public static synchronized int secondsLeft(BlockPos var0) {
      Long var1 = var0 == null ? null : NODES.get(var0.asLong());
      return var1 != null && var1 > 0L ? (int)Math.max(0L, (var1 - System.currentTimeMillis() + 999L) / 1000L) : 0;
   }
}
