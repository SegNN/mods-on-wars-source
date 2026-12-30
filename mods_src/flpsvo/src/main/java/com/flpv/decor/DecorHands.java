package com.flpv.decor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class DecorHands {
   public static final String APP = "decor";
   public static final int C_PLACE = 1;
   public static final int C_AIM = 2;
   public static final int LOW = -16;
   public static final int HIGH = 32;
   public static final int STEP = 5;
   public static final int ROUND = 15;
   private static final int FRESH = 40;
   private static final Map<UUID, DecorHands.Want> WANTS = new HashMap<>();
   private static final Map<UUID, DecorHands.Aim> AIMS = new HashMap<>();

   private DecorHands() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         int var3 = Math.floorMod(var2.readShort(), 360);
         int var4 = Math.floorMod(var2.readShort(), 360);
         int var5 = Mth.clamp(var2.readByte(), -16, 32);
         WANTS.put(var0.getUUID(), new DecorHands.Want(var3 - var3 % 5, var4 - var4 % 5, var5, var0.level().getGameTime()));
      } else if (var1 == 2) {
         AIMS.put(var0.getUUID(), new DecorHands.Aim(var2.readBlockPos(), var2.readVarInt()));
      }
   }

   static void forget(UUID var0) {
      WANTS.remove(var0);
      AIMS.remove(var0);
   }

   public static int facing(float var0) {
      return Math.floorMod(Math.round(var0 / 15.0F) * 15, 360);
   }

   static DecorHands.Want take(Player var0) {
      DecorHands.Want var1 = WANTS.remove(var0.getUUID());
      return var1 != null && Math.abs(var0.level().getGameTime() - var1.time) <= 40L ? var1 : new DecorHands.Want(facing(var0.getYRot()), 0, 0, 0L);
   }

   static DecorPiece aimed(Player var0, DecorFreeBlockEntity var1) {
      DecorHands.Aim var2 = AIMS.get(var0.getUUID());
      if (var2 != null && var2.cell.equals(var1.getBlockPos())) {
         return var1.find(var2.id);
      } else {
         DecorPiece var3 = looked(var0, var1);
         return var3 != null ? var3 : var1.pieces().get(var1.pieces().size() - 1);
      }
   }

   static DecorPiece looked(Player var0, DecorFreeBlockEntity var1) {
      Vec3 var2 = var0.getEyePosition();
      DecorPiece.Hit var3 = var1.clip(var2, var2.add(var0.getViewVector(1.0F).scale(8.0)));
      return var3 == null ? null : var3.piece();
   }

   private record Aim(BlockPos cell, int id) {
   }

   public record Want(int yaw, int turn, int lift, long time) {
   }
}
