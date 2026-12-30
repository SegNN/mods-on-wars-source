package com.flpv.weed;

import com.flpv.apps.FLPVApps;
import com.flpv.item.FLPVItems;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WeedFarm {
   public static final int C_PLANT_DONE = 10;
   public static final int C_PLANT_CANCEL = 11;
   public static final int C_DUMP_START = 12;
   public static final int C_DUMP_DONE = 13;
   public static final int C_DUMP_STOP = 14;
   public static final int C_CUT = 15;
   public static final int C_CUT_CLOSE = 16;
   public static final int C_POUR_DONE = 17;
   public static final int C_POUR_CANCEL = 18;
   public static final int C_WATER = 19;
   public static final int S_POUR = 18;
   public static final int S_WATER = 19;
   private static final long POUR_MIN_MS = 1500L;
   private static final long POUR_MAX_MS = 120000L;
   public static final int S_CUT = 12;
   public static final int S_CUT_STATE = 13;
   private static final long CUT_MIN_MS = 250L;
   public static final int DUMP_TICKS = 30;
   public static final int S_PLANT = 10;
   private static final long PLANT_MIN_MS = 2000L;
   private static final long PLANT_MAX_MS = 120000L;
   private static final Map<UUID, WeedFarm.Session> SESSIONS = new ConcurrentHashMap<>();
   private static final Map<UUID, WeedFarm.Session> CUTTING = new ConcurrentHashMap<>();
   private static final Map<UUID, WeedFarm.Session> POURING = new ConcurrentHashMap<>();
   private static final Map<UUID, WeedFarm.Session> WATERING = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> DUMPING = new ConcurrentHashMap<>();

   private WeedFarm() {
   }

   static String plantRefusal(BlockState var0) {
      if (!(var0.getBlock() instanceof WeedPotBlock)) {
         return "Это не горшок";
      } else {
         int var1 = (Integer)var0.getValue(WeedPotBlock.SOIL);
         if (var1 == 3) {
            return "Земля отравлена";
         } else if (var1 != 2) {
            return "Нужно 2 ведра земли";
         } else if ((Boolean)var0.getValue(WeedPotBlock.PLANTED) || (Integer)var0.getValue(WeedPotBlock.STAGE) > 0) {
            return "Здесь уже посажено";
         } else {
            return !var0.getValue(WeedPotBlock.WET) ? "Сначала пролей землю лейкой" : null;
         }
      }
   }

   static void beginPlant(ServerPlayer var0, BlockPos var1, Item var2) {
      if (WeedGuard.allowed(var0)) {
         String var3 = plantRefusal(var0.level().getBlockState(var1));
         if (var3 != null) {
            WeedNotes.bad(var0, var2, "НЕЛЬЗЯ ПОСАДИТЬ", var3, "");
         } else {
            boolean var4 = var2 == FLPVItems.TOBACCO_SEED.get();
            SESSIONS.put(var0.getUUID(), new WeedFarm.Session(var1.immutable(), System.currentTimeMillis(), var4));
            FLPVApps.send(var0, "weed", 10, var2x -> {
               var2x.writeBlockPos(var1);
               var2x.writeBoolean(var4);
            });
         }
      }
   }

   static void beginPour(ServerPlayer var0, BlockPos var1) {
      if (WeedGuard.allowed(var0)) {
         POURING.put(var0.getUUID(), new WeedFarm.Session(var1.immutable(), System.currentTimeMillis()));
         int var2 = (Integer)var0.level().getBlockState(var1).getValue(WeedPotBlock.SOIL);
         FLPVApps.send(var0, "weed", 18, var2x -> {
            var2x.writeBlockPos(var1);
            var2x.writeVarInt(var2);
         });
      }
   }

   static void beginWater(ServerPlayer var0, BlockPos var1) {
      if (WeedGuard.allowed(var0)) {
         WATERING.put(var0.getUUID(), new WeedFarm.Session(var1.immutable(), System.currentTimeMillis()));
         FLPVApps.send(var0, "weed", 19, var1x -> var1x.writeBlockPos(var1));
      }
   }

   static boolean seen(ServerPlayer var0, BlockPos var1) {
      if (var0.distanceToSqr(var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5) > 36.0) {
         return false;
      } else {
         Vec3 var2 = var0.getEyePosition();
         Vec3 var3 = new Vec3(var1.getX() + 0.5, var1.getY() + 0.4, var1.getZ() + 0.5);
         BlockHitResult var4 = var0.level().clip(new ClipContext(var2, var3, Block.COLLIDER, Fluid.NONE, var0));
         return var4.getType() == Type.MISS || var4.getBlockPos().equals(var1);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         abandon(var1);
      }
   }

   static void abandon(ServerPlayer var0) {
      SESSIONS.remove(var0.getUUID());
      CUTTING.remove(var0.getUUID());
      POURING.remove(var0.getUUID());
      WATERING.remove(var0.getUUID());
      DUMPING.remove(var0.getUUID());
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 19) {
         boolean var15 = var2.readBoolean();
         BlockPos var17 = var2.readBlockPos();
         WeedFarm.Session var19 = WATERING.remove(var0.getUUID());
         long var20 = var19 == null ? 0L : System.currentTimeMillis() - var19.started();
         if (var19 != null && var19.pos().equals(var17) && var20 <= 120000L && (!var15 || var20 >= 1500L)) {
            if (seen(var0, var17)) {
               WeedWateringCanItem.watered(var0, var17, var15, var2.readBoolean());
            }
         }
      } else if (var1 == 15) {
         cut(var0, var2.readBlockPos(), var2.readVarInt());
      } else if (var1 == 16) {
         CUTTING.remove(var0.getUUID());
      } else if (var1 == 12) {
         ItemStack var14 = var0.getMainHandItem();
         if (WeedPotItem.hasSoil(var14)) {
            if (!var0.level().canSeeSky(var0.blockPosition().above())) {
               WeedNotes.bad(var0, var14.getItem(), "НЕЛЬЗЯ ВЫСЫПАТЬ", "Землю высыпают на улице", "Выйди под открытое небо");
            } else {
               DUMPING.put(var0.getUUID(), System.currentTimeMillis());
            }
         }
      } else if (var1 == 14) {
         DUMPING.remove(var0.getUUID());
      } else if (var1 == 13) {
         Long var13 = DUMPING.remove(var0.getUUID());
         if (var13 != null && System.currentTimeMillis() - var13 >= 1200L) {
            dump(var0);
         }
      } else if (var1 == 18) {
         POURING.remove(var0.getUUID());
      } else if (var1 == 17) {
         BlockPos var12 = var2.readBlockPos();
         int var16 = Math.max(0, Math.min(100, var2.readVarInt()));
         WeedFarm.Session var18 = POURING.remove(var0.getUUID());
         long var6 = var18 == null ? 0L : System.currentTimeMillis() - var18.started();
         if (var18 != null && var18.pos().equals(var12) && var6 >= 1500L && var6 <= 120000L) {
            if (seen(var0, var12)) {
               WeedBucketItem.poured(var0, var12, var16);
            }
         }
      } else if (var1 == 11) {
         SESSIONS.remove(var0.getUUID());
      } else if (var1 == 10) {
         BlockPos var3 = var2.readBlockPos();
         WeedFarm.Session var4 = SESSIONS.remove(var0.getUUID());
         long var5 = var4 == null ? 0L : System.currentTimeMillis() - var4.started();
         if (var4 != null && var4.pos().equals(var3) && var5 >= 2000L && var5 <= 120000L) {
            if (seen(var0, var3)) {
               Level var7 = var0.level();
               BlockState var8 = var7.getBlockState(var3);
               String var9 = plantRefusal(var8);
               if (var9 != null) {
                  WeedNotes.bad(var0, var4.seed(), "НЕЛЬЗЯ ПОСАДИТЬ", var9, "");
               } else if (!takeSeed(var0, var4.seed())) {
                  WeedNotes.bad(var0, var4.seed(), "НЕТ СЕМЕЧКА", "Семена продаёт чёрный торговец", "");
               } else {
                  var7.setBlock(var3, (BlockState)((BlockState)var8.setValue(WeedPotBlock.PLANTED, true)).setValue(WeedPotBlock.STAGE, 0), 3);
                  if (var7.getBlockEntity(var3) instanceof WeedGeoBlockEntity var10) {
                     var10.planted(var4.tobacco());
                     if ((Boolean)var8.getValue(WeedPotBlock.WET)) {
                        var10.startGrowing(var7.getGameTime());
                     } else {
                        var10.resetGrowth();
                     }
                  }

                  var7.playSound(null, var3, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
               }
            }
         }
      }
   }

   private static boolean takeSeed(Player var0, Item var1) {
      if (var0.getAbilities().instabuild) {
         return true;
      } else {
         for (ItemStack var3 : var0.getInventory().items) {
            if (var3.is(var1)) {
               var3.shrink(1);
               return true;
            }
         }

         return false;
      }
   }

   static void beginCut(ServerPlayer var0, BlockPos var1) {
      if (WeedGuard.allowed(var0)) {
         BlockState var2 = var0.level().getBlockState(var1);
         if (var2.getBlock() instanceof WeedPotBlock && var0.level().getBlockEntity(var1) instanceof WeedGeoBlockEntity var3) {
            if ((Boolean)var2.getValue(WeedPotBlock.DEAD)) {
               WeedNotes.bad(var0, (Item)FLPVItems.WEED_PRUNER.get(), "КУСТ ЗАСОХ", "Срезать нечего", "");
            } else if ((Integer)var2.getValue(WeedPotBlock.STAGE) >= 4 && (Integer)var2.getValue(WeedPotBlock.SOIL) == 2) {
               CUTTING.put(var0.getUUID(), new WeedFarm.Session(var1.immutable(), 0L));
               int var5 = var3.cutMask();
               FLPVApps.send(var0, "weed", 12, var2x -> {
                  var2x.writeBlockPos(var1);
                  var2x.writeVarInt(var5);
               });
            } else {
               WeedNotes.bad(var0, (Item)FLPVItems.WEED_PRUNER.get(), "РАНО", "Куст ещё не созрел", "Срезают на 4-й стадии");
            }
         }
      }
   }

   private static void cut(ServerPlayer var0, BlockPos var1, int var2) {
      WeedFarm.Session var3 = CUTTING.get(var0.getUUID());
      long var4 = System.currentTimeMillis();
      if (var3 != null && var3.pos().equals(var1) && var4 - var3.started() >= 250L) {
         if (seen(var0, var1)) {
            ItemStack var6 = var0.getMainHandItem();
            Level var7 = var0.level();
            BlockState var8 = var7.getBlockState(var1);
            if (!(
               var6.getItem() instanceof WeedPrunerItem
                  && var8.getBlock() instanceof WeedPotBlock
                  && (Integer)var8.getValue(WeedPotBlock.STAGE) >= 4
                  && (Integer)var8.getValue(WeedPotBlock.SOIL) == 2
                  && var7.getBlockEntity(var1) instanceof WeedGeoBlockEntity var9
            )) {
               CUTTING.remove(var0.getUUID());
            } else if (var9.cut(var2)) {
               CUTTING.put(var0.getUUID(), new WeedFarm.Session(var1, var4));
               var6.hurtAndBreak(1, var0, var0x -> var0x.broadcastBreakEvent(InteractionHand.MAIN_HAND));
               ItemStack var13 = new ItemStack(var9.tobacco() ? (ItemLike)FLPVItems.TOBACCO_LEAF.get() : (ItemLike)FLPVItems.WEED_BUD.get());
               if (!var0.getInventory().add(var13)) {
                  var0.drop(var13, false);
               }

               var7.playSound(null, var1, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.7F, 1.3F);
               boolean var11 = var9.allCut();
               if (var11) {
                  var7.setBlock(
                     var1,
                     (BlockState)((BlockState)((BlockState)((BlockState)var8.setValue(WeedPotBlock.SOIL, 3)).setValue(WeedPotBlock.STAGE, 0))
                           .setValue(WeedPotBlock.PLANTED, false))
                        .setValue(WeedPotBlock.WET, false),
                     3
                  );
                  var9.resetGrowth();
                  if (var7 instanceof ServerLevel var12) {
                     var12.sendParticles(
                        new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA_LEAVES.defaultBlockState()),
                        var1.getX() + 0.5,
                        var1.getY() + 1.4,
                        var1.getZ() + 0.5,
                        60,
                        0.3,
                        0.7,
                        0.3,
                        0.05
                     );
                  }

                  var7.playSound(null, var1, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
                  CUTTING.remove(var0.getUUID());
               }

               int var14 = var11 ? 511 : var9.cutMask();
               FLPVApps.send(var0, "weed", 13, var2x -> {
                  var2x.writeBlockPos(var1);
                  var2x.writeVarInt(var14);
               });
            }
         }
      }
   }

   static void dump(ServerPlayer var0) {
      ItemStack var1 = var0.getMainHandItem();
      if (WeedPotItem.hasSoil(var1)) {
         Level var2 = var0.level();
         if (!var2.canSeeSky(var0.blockPosition().above())) {
            WeedNotes.bad(var0, var1.getItem(), "НЕЛЬЗЯ ВЫСЫПАТЬ", "Землю высыпают на улице", "Выйди под открытое небо");
         } else {
            WeedPotItem.empty(var1);
            Vec3 var3 = var0.getLookAngle();
            WeedPotBlock.dump(var2, var0.getX() + var3.x * 0.8, var0.getEyeY() - 0.7, var0.getZ() + var3.z * 0.8);
         }
      }
   }

   static String waterRefusal(BlockState var0) {
      if (!(var0.getBlock() instanceof WeedPotBlock)) {
         return "Это не горшок";
      } else if ((Boolean)var0.getValue(WeedPotBlock.DEAD)) {
         return "Куст засох, его не спасти";
      } else {
         int var1 = (Integer)var0.getValue(WeedPotBlock.SOIL);
         if (var1 == 3) {
            return "Земля отравлена";
         } else if (var1 != 2) {
            return "Нужно 2 ведра земли";
         } else if ((Integer)var0.getValue(WeedPotBlock.STAGE) >= 4) {
            return "Куст готов, поливать не нужно";
         } else {
            return var0.getValue(WeedPotBlock.WET) ? "Земля ещё сырая" : null;
         }
      }
   }

   static void water(Level var0, BlockPos var1, BlockState var2) {
      var0.setBlock(var1, (BlockState)var2.setValue(WeedPotBlock.WET, true), 3);
      if ((Boolean)var2.getValue(WeedPotBlock.PLANTED) && var0.getBlockEntity(var1) instanceof WeedGeoBlockEntity var3) {
         var3.startGrowing(var0.getGameTime());
      }

      var0.playSound(null, var1, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.4F);
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(Commands.literal("weedpot").then(Commands.literal("skip").executes(var0x -> skip((CommandSourceStack)var0x.getSource()))))
         );
   }

   private static int skip(CommandSourceStack var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         HitResult var6 = var1.pick(6.0, 1.0F, false);
         if (var6 instanceof BlockHitResult var3
            && var6.getType() == Type.BLOCK
            && var1.level().getBlockEntity(var3.getBlockPos()) instanceof WeedGeoBlockEntity var4
            && var1.level().getBlockState(var3.getBlockPos()).getBlock() instanceof WeedPotBlock) {
            var4.skip(var1.level().getGameTime());
            var4.update(var1.level(), var3.getBlockPos(), var1.level().getBlockState(var3.getBlockPos()));
            var0.sendSuccess(() -> Component.literal("§aТаймер горшка сброшен."), false);
            return 1;
         } else {
            var0.sendFailure(Component.literal("Смотри на горшок."));
            return 0;
         }
      } else {
         return 0;
      }
   }

   private record Session(BlockPos pos, long started, boolean tobacco) {
      Session(BlockPos var1, long var2) {
         this(var1, var2, false);
      }

      Item seed() {
         return this.tobacco ? (Item)FLPVItems.TOBACCO_SEED.get() : (Item)FLPVItems.WEED_SEED.get();
      }
   }
}
