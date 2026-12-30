package com.flpv.weed;

import com.flpv.apps.FLPVApps;
import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.flpv.network.FLPVPacketLimiter;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedTable {
   public static final int C_BAG = 20;
   public static final int C_BUD = 21;
   public static final int C_TAPE = 22;
   public static final int C_SEED = 23;
   public static final int C_CLOSE = 24;
   public static final int C_ROLL = 25;
   public static final int C_MAKE = 26;
   public static final int SEED = 0;
   public static final int CIGARETTES = 1;
   public static final int CIGAR = 2;
   public static final int NICOTINE = 3;
   public static final int PIPES = 4;
   public static final int CIGARETTES_OF_LEAF = 4;
   public static final int LEAVES = 3;
   public static final int S_OPEN = 14;
   public static final int S_STATE = 15;
   public static final int EMPTY = 0;
   public static final int BAG = 1;
   public static final int FULL = 2;
   public static final int COCOON = 3;
   private static final long WIND_MIN_MS = 1200L;
   private static final long STEP_MIN_MS = 200L;
   private static final Map<UUID, WeedTable.Session> SESSIONS = new ConcurrentHashMap<>();

   private WeedTable() {
   }

   static void open(ServerPlayer var0, BlockPos var1) {
      if (WeedGuard.allowed(var0)) {
         WeedTable.Session var2 = SESSIONS.remove(var0.getUUID());
         if (var2 != null) {
            giveBack(var0, var2);
         }

         SESSIONS.put(var0.getUUID(), new WeedTable.Session(var1.immutable()));
         FLPVApps.send(var0, "weed", 14, var1x -> var1x.writeBlockPos(var1));
         sendState(var0);
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      WeedTable.Session var3 = SESSIONS.get(var0.getUUID());
      if (var3 != null) {
         if (var1 == 24
            || var0.distanceToSqr(var3.pos.getX() + 0.5, var3.pos.getY() + 0.5, var3.pos.getZ() + 0.5) > 36.0
            || !(var0.level().getBlockState(var3.pos).getBlock() instanceof WeedTableBlock)) {
            SESSIONS.remove(var0.getUUID());
            giveBack(var0, var3);
         } else if (System.currentTimeMillis() - var3.since >= 200L && FLPVPacketLimiter.allow(var0, "weedtable", 6.0, 10.0)) {
            switch (var1) {
               case 20:
                  boolean var7 = var2.readBoolean();
                  if (var3.stage == 0) {
                     if (var7) {
                        if (take(var0, (Item)FLPVItems.WEED_ZIPBAG_FULL.get())) {
                           var3.stage(2);
                        }
                     } else if (count(var0, (Item)FLPVItems.WEED_ZIPBAG.get()) > 0) {
                        var3.stage(1);
                     }
                  }
                  break;
               case 21:
                  if (var3.stage == 1 && count(var0, (Item)FLPVItems.WEED_BUD.get()) > 0 && count(var0, (Item)FLPVItems.WEED_ZIPBAG.get()) > 0) {
                     take(var0, (Item)FLPVItems.WEED_BUD.get());
                     take(var0, (Item)FLPVItems.WEED_ZIPBAG.get());
                     give(var0, new ItemStack((ItemLike)FLPVItems.WEED_ZIPBAG_FULL.get()));
                     var3.stage(0);
                     var0.level().playSound(null, var3.pos, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.0F);
                  }
                  break;
               case 22:
                  byte var6 = var2.readByte();
                  label101:
                  if (System.currentTimeMillis() - var3.since >= 1200L) {
                     if (var6 == 0 && var3.stage == 2 && wear(var0, (Item)FLPVItems.WEED_TAPE_BLACK.get())) {
                        var3.stage(3);
                     } else {
                        if (var6 != 1 || var3.stage != 3 || !wear(var0, (Item)FLPVItems.WEED_TAPE_ORANGE.get())) {
                           break label101;
                        }

                        var3.stage(0);
                        give(var0, new ItemStack((ItemLike)FLPVItems.WEED_STASH.get()));
                     }

                     var0.level().playSound(null, var3.pos, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.4F);
                  }
                  break;
               case 23:
                  if (var3.stage == 0 && count(var0, (Item)FLPVItems.WEED_BUD.get()) > 0) {
                     take(var0, (Item)FLPVItems.WEED_BUD.get());
                     var3.stage(0);
                     give(var0, new ItemStack((ItemLike)FLPVItems.WEED_SEED.get()));
                     var0.level().playSound(null, var3.pos, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.7F, 1.4F);
                  }
               case 24:
               default:
                  break;
               case 25:
                  if (var3.stage == 0
                     && count(var0, (Item)FLPVItems.WEED_BUD.get()) > 0
                     && count(var0, Items.PAPER) > 0
                     && System.currentTimeMillis() - var3.since >= 1200L) {
                     take(var0, (Item)FLPVItems.WEED_BUD.get());
                     take(var0, Items.PAPER);
                     var3.stage(0);
                     give(var0, new ItemStack((ItemLike)FLPVItems.JOINT.get()));
                     var0.level().playSound(null, var3.pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.3F);
                  }
                  break;
               case 26:
                  int var4 = var2.readVarInt();
                  if (var3.stage == 0 && (var4 == 0 || System.currentTimeMillis() - var3.since >= 1200L)) {
                     ItemStack var5 = make(var0, var4);
                     if (!var5.isEmpty()) {
                        var3.stage(0);
                        give(var0, var5);
                        var0.level()
                           .playSound(
                              null,
                              var3.pos,
                              var4 == 3 ? SoundEvents.BOTTLE_FILL : (var4 >= 4 ? SoundEvents.AXE_STRIP : (var4 == 0 ? SoundEvents.SHEEP_SHEAR : SoundEvents.BOOK_PAGE_TURN)),
                              SoundSource.PLAYERS,
                              0.7F,
                              1.3F
                           );
                     }
                  }
            }

            sendState(var0);
         } else {
            sendState(var0);
         }
      }
   }

   private static ItemStack make(ServerPlayer var0, int var1) {
      Item var2 = (Item)FLPVItems.TOBACCO_LEAF.get();
      int var3 = var1 != 0 && var1 != 1 ? (var1 != 2 && var1 != 3 ? 0 : 3) : 1;
      if (count(var0, var2) < var3) {
         return ItemStack.EMPTY;
      } else {
         ItemStack var4;
         switch (var1) {
            case 0:
               var4 = new ItemStack((ItemLike)FLPVItems.TOBACCO_SEED.get());
               break;
            case 1:
               if (!take(var0, Items.PAPER)) {
                  return ItemStack.EMPTY;
               }

               var4 = new ItemStack((ItemLike)FLPVItems.CIGARETTE.get(), 4);
               break;
            case 2:
               var4 = new ItemStack(smoke(SmokeKind.CIGAR));
               break;
            case 3:
               if (!take(var0, Items.GLASS_BOTTLE)) {
                  return ItemStack.EMPTY;
               }

               var4 = new ItemStack((ItemLike)FLPVItems.NICOTINE.get());
               break;
            default:
               int var5 = var1 - 4;
               if (var5 < 0
                  || var5 >= SmokeKind.PIPES.size()
                  || count(var0, (Item)FLPVItems.PIPE_BLANK.get()) <= 0
                  || !wear(var0, (Item)FLPVItems.WEED_PRUNER.get())) {
                  return ItemStack.EMPTY;
               }

               take(var0, (Item)FLPVItems.PIPE_BLANK.get());
               var4 = new ItemStack(smoke(SmokeKind.PIPES.get(var5)));
         }

         for (int var6 = 0; var6 < var3; var6++) {
            take(var0, var2);
         }

         return var4;
      }
   }

   private static Item smoke(SmokeKind var0) {
      return (Item)FLPVItems.SMOKES.get(var0.ordinal() - SmokeKind.CIGAR.ordinal()).get();
   }

   static void abandon(ServerPlayer var0) {
      WeedTable.Session var1 = SESSIONS.remove(var0.getUUID());
      if (var1 != null) {
         giveBack(var0, var1);
      }
   }

   private static void giveBack(ServerPlayer var0, WeedTable.Session var1) {
      if (var1.stage == 2 || var1.stage == 3) {
         give(var0, new ItemStack((ItemLike)FLPVItems.WEED_ZIPBAG_FULL.get()));
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         WeedTable.Session var3 = SESSIONS.remove(var1.getUUID());
         if (var3 != null) {
            giveBack(var1, var3);
         }
      }
   }

   private static void sendState(ServerPlayer var0) {
      WeedTable.Session var1 = SESSIONS.get(var0.getUUID());
      int var2 = var1 == null ? 0 : var1.stage;
      int var3 = count(var0, (Item)FLPVItems.WEED_ZIPBAG.get());
      int var4 = count(var0, (Item)FLPVItems.WEED_ZIPBAG_FULL.get());
      int var5 = count(var0, (Item)FLPVItems.WEED_BUD.get());
      int var6 = uses(var0, (Item)FLPVItems.WEED_TAPE_BLACK.get());
      int var7 = uses(var0, (Item)FLPVItems.WEED_TAPE_ORANGE.get());
      int var8 = uses(var0, (Item)FLPVItems.WEED_PRUNER.get());
      int var9 = count(var0, Items.PAPER);
      int var10 = count(var0, (Item)FLPVItems.TOBACCO_LEAF.get());
      int var11 = count(var0, (Item)FLPVItems.PIPE_BLANK.get());
      int var12 = count(var0, Items.GLASS_BOTTLE);
      FLPVApps.send(var0, "weed", 15, var11x -> {
         var11x.writeByte(var2);
         var11x.writeVarInt(var3);
         var11x.writeVarInt(var4);
         var11x.writeVarInt(var5);
         var11x.writeVarInt(var6);
         var11x.writeVarInt(var7);
         var11x.writeVarInt(var8);
         var11x.writeVarInt(var9);
         var11x.writeVarInt(var10);
         var11x.writeVarInt(var11);
         var11x.writeVarInt(var12);
      });
   }

   private static int count(ServerPlayer var0, Item var1) {
      int var2 = 0;

      for (ItemStack var4 : var0.getInventory().items) {
         if (var4.is(var1)) {
            var2 += var4.getCount();
         }
      }

      return var2;
   }

   private static int uses(ServerPlayer var0, Item var1) {
      int var2 = 0;

      for (ItemStack var4 : var0.getInventory().items) {
         if (var4.is(var1)) {
            var2 += var4.getMaxDamage() - var4.getDamageValue();
         }
      }

      return var2;
   }

   private static boolean take(ServerPlayer var0, Item var1) {
      for (ItemStack var3 : var0.getInventory().items) {
         if (var3.is(var1)) {
            var3.shrink(1);
            return true;
         }
      }

      return false;
   }

   private static boolean wear(ServerPlayer var0, Item var1) {
      ItemStack var2 = null;

      for (ItemStack var4 : var0.getInventory().items) {
         if (var4.is(var1) && (var2 == null || var4.getDamageValue() > var2.getDamageValue())) {
            var2 = var4;
         }
      }

      if (var2 == null) {
         return false;
      } else {
         var2.hurtAndBreak(1, var0, var0x -> {});
         return true;
      }
   }

   private static void give(ServerPlayer var0, ItemStack var1) {
      if (!var0.getInventory().add(var1)) {
         var0.drop(var1, false);
      }
   }

   private static final class Session {
      final BlockPos pos;
      int stage = 0;
      long since = System.currentTimeMillis();

      Session(BlockPos var1) {
         this.pos = var1;
      }

      void stage(int var1) {
         this.stage = var1;
         this.since = System.currentTimeMillis();
      }
   }
}
