package com.flpv.client.decor;

import com.flpv.FLPV;
import com.flpv.client.hud.HousingPlotsClient;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.decor.DecorBlock;
import com.flpv.decor.DecorFreeBlock;
import com.flpv.decor.DecorFreeBlockEntity;
import com.flpv.decor.DecorHands;
import com.flpv.decor.DecorItem;
import com.flpv.decor.DecorPiece;
import com.flpv.decor.DecorPlace;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DecorAim {
   private static DecorFreeBlockEntity cell;
   private static DecorPiece piece;
   private static BlockPos toldCell;
   private static int toldId;
   private static boolean broken;
   private static DecorBlock kind;
   private static DecorBlock last;
   private static int turn;
   private static int lift;
   private static int yaw;
   private static DecorPlace.Plan plan;
   private static BlockHitResult click;
   private static long[] key = new long[0];
   private static boolean pressed;

   private DecorAim() {
   }

   public static DecorPiece piece() {
      return piece;
   }

   static BlockPos at() {
      return cell == null ? null : cell.getBlockPos();
   }

   public static DecorPlace.Plan plan() {
      return plan;
   }

   public static DecorBlock kind() {
      return kind;
   }

   public static void afterPick(float var0) {
      if (!broken) {
         try {
            Minecraft var1 = Minecraft.getInstance();
            cell = null;
            piece = null;
            if (var1.level == null || var1.player == null || var1.gameMode == null || var1.getCameraEntity() == null) {
               plan = null;
               kind = null;
               return;
            }

            look(var1, var1.level, var1.getCameraEntity(), var0);
            place(var1, var0);
         } catch (Throwable var2) {
            broken = true;
            forget();
            FLPV.LOGGER.error("[Decor] the search under the crosshair failed, it is off until the game restarts", var2);
         }
      }
   }

   private static void look(Minecraft var0, ClientLevel var1, Entity var2, float var3) {
      double var4 = var0.gameMode.getPickRange();
      Vec3 var6 = var2.getEyePosition(var3);
      Vec3 var7 = var6.add(var2.getViewVector(var3).scale(var4));
      HitResult var8 = var0.hitResult;
      if (var8 instanceof BlockHitResult var9 && var9.getType() == Type.BLOCK && var1.getBlockState(var9.getBlockPos()).getBlock() instanceof DecorFreeBlock) {
         var0.hitResult = (HitResult)(var8 = new DecorAim.Bare(var1).clip(new ClipContext(var6, var7, Block.OUTLINE, Fluid.NONE, var2)));
      }

      double var25 = var8 != null && var8.getType() != Type.MISS ? var8.getLocation().distanceToSqr(var6) : var4 * var4;
      double var11 = (var4 + 5.0) * (var4 + 5.0);
      DecorPiece.Hit var13 = null;
      int var14 = Mth.floor(Math.min(var6.x, var7.x) - 4.0) >> 4;
      int var15 = Mth.floor(Math.max(var6.x, var7.x) + 4.0) >> 4;
      int var16 = Mth.floor(Math.min(var6.z, var7.z) - 4.0) >> 4;
      int var17 = Mth.floor(Math.max(var6.z, var7.z) + 4.0) >> 4;

      for (int var18 = var14; var18 <= var15; var18++) {
         for (int var19 = var16; var19 <= var17; var19++) {
            LevelChunk var20 = var1.getChunkSource().getChunkNow(var18, var19);
            if (var20 != null) {
               for (BlockEntity var22 : var20.getBlockEntities().values()) {
                  if (var22 instanceof DecorFreeBlockEntity var23 && !(var23.getBlockPos().distToCenterSqr(var6) > var11)) {
                     DecorPiece.Hit var24 = var23.clip(var6, var7);
                     if (var24 != null && !(var24.distance() > var25)) {
                        var25 = var24.distance();
                        var13 = var24;
                        cell = var23;
                     }
                  }
               }
            }
         }
      }

      if (var13 != null) {
         piece = var13.piece();
         var0.hitResult = new BlockHitResult(var13.at(), var13.face(), cell.getBlockPos(), false);
         var0.crosshairPickEntity = null;
      }
   }

   private static void place(Minecraft var0, float var1) {
      DecorBlock var2 = var0.player.getMainHandItem().getItem() instanceof DecorItem var4
            && var4.getBlock() instanceof DecorBlock var3
            && !var0.player.isSecondaryUseActive()
            && !var0.player.isSpectator()
         ? var3
         : null;
      if (var2 != kind && var2 != null && var2 != last) {
         lift = 0;
         turn = 0;
      }

      if (var2 != null) {
         last = var2;
      }

      kind = var2;
      if (var2 != null && var0.hitResult instanceof BlockHitResult var7 && var7.getType() == Type.BLOCK) {
         yaw = Math.floorMod(DecorHands.facing(var0.player.getViewYRot(var1)) + turn, 360);
         Vec3 var9 = var7.getLocation();
         long[] var11 = new long[]{
            var2.hashCode(),
            Math.round(var9.x * 16.0),
            Math.round(var9.y * 16.0),
            Math.round(var9.z * 16.0),
            var7.getDirection().ordinal(),
            var7.getBlockPos().asLong(),
            yaw,
            turn,
            lift,
            var0.level.getGameTime() / 4L
         };
         if (plan == null || !Arrays.equals(var11, key)) {
            key = var11;
            click = click(var0.level, var7);
            DecorPlace.Plan var6 = click == null
               ? null
               : DecorPlace.plan(var0.level, var0.player, var2, click.getBlockPos(), click.getDirection(), var9, yaw, turn, lift);
            if (var6 == null) {
               click = var7;
               var6 = DecorPlace.plan(var0.level, var0.player, var2, var7.getBlockPos(), var7.getDirection(), var9, yaw, turn, lift);
               var6 = new DecorPlace.Plan(var6.cell(), var6.piece(), "flpv.decor.far", 0);
            } else if (var6.why() == null && (!mine(var0, var7.getBlockPos()) || !mine(var0, var6.cell()))) {
               var6 = new DecorPlace.Plan(var6.cell(), var6.piece(), "flpv.decor.foreign", 0);
            }

            plan = var6;
         }
      } else {
         plan = null;
      }
   }

   private static BlockHitResult click(Level var0, BlockHitResult var1) {
      if (near(var1.getLocation(), var1.getBlockPos())) {
         return var1;
      } else {
         Direction var2 = var1.getDirection();
         BlockPos var3 = BlockPos.containing(var1.getLocation().add(var2.getStepX() * 0.01, var2.getStepY() * 0.01, var2.getStepZ() * 0.01));
         BlockState var4 = var0.getBlockState(var3);
         return !var4.isAir() && !(var4.getBlock() instanceof SnowLayerBlock) && !(var4.getBlock() instanceof DecorFreeBlock)
            ? null
            : new BlockHitResult(var1.getLocation(), var2, var3, false);
      }
   }

   private static boolean near(Vec3 var0, BlockPos var1) {
      return Math.abs(var0.x - var1.getX() - 0.5) < 0.999
         && Math.abs(var0.y - var1.getY() - 0.5) < 0.999
         && Math.abs(var0.z - var1.getZ() - 0.5) < 0.999;
   }

   private static boolean mine(Minecraft var0, BlockPos var1) {
      if (var0.gameMode.getPlayerMode() != GameType.ADVENTURE) {
         return true;
      } else if (!var0.player.getAbilities().mayBuild) {
         return false;
      } else {
         ChunkPos var2 = new ChunkPos(var1);
         if (var2.equals(var0.player.chunkPosition())) {
            return true;
         } else {
            HousingPlotsClient.Plot var3 = HousingPlotsClient.of(var0.level.dimension().location().toString()).get(var2.toLong());
            return var3 != null && var3.mine();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onWheel(MouseScrollingEvent var0) {
      int var1 = (int)Math.signum(var0.getScrollDelta());
      if (kind != null && var1 != 0 && Minecraft.getInstance().screen == null) {
         if (Screen.hasAltDown()) {
            turn(var1 * 5);
         } else {
            if (!Screen.hasControlDown()) {
               return;
            }

            lift(var1);
         }

         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onKey(Key var0) {
      if (kind != null && var0.getKey() == 82 && var0.getAction() != 0 && Minecraft.getInstance().screen == null) {
         turn(15);
      }
   }

   public static void turn(int var0) {
      turn = Math.floorMod(turn + var0, 360);
   }

   public static void lift(int var0) {
      lift = Mth.clamp(lift + var0, -16, 32);
   }

   @SubscribeEvent
   public static void onClick(InteractionKeyMappingTriggered var0) {
      if (var0.isAttack()) {
         tellAim();
      } else if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND && plan != null) {
         if (pressed) {
            var0.setCanceled(true);
            var0.setSwingHand(false);
            return;
         }

         pressed = true;
         Minecraft.getInstance().hitResult = click;
         tellPlace();
      }
   }

   public static void tellPlace() {
      int var0 = yaw;
      int var1 = turn;
      int var2 = lift;
      AppsClient.send("decor", 1, var3 -> {
         var3.writeShort(var0);
         var3.writeShort(var1);
         var3.writeByte(var2);
      });
   }

   public static void tellAim() {
      if (piece != null && (!cell.getBlockPos().equals(toldCell) || piece.id != toldId)) {
         toldCell = cell.getBlockPos();
         toldId = piece.id;
         AppsClient.send("decor", 2, var0 -> {
            var0.writeBlockPos(toldCell);
            var0.writeVarInt(toldId);
         });
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.START && !Minecraft.getInstance().options.keyUse.isDown()) {
         pressed = false;
      }
   }

   @SubscribeEvent
   public static void onLeave(LoggingOut var0) {
      forget();
   }

   private static void forget() {
      cell = null;
      piece = null;
      plan = null;
      kind = null;
      toldCell = null;
   }

   private record Bare(Level level) implements BlockGetter {
      public BlockEntity getBlockEntity(BlockPos var1) {
         return this.level.getBlockEntity(var1);
      }

      public BlockState getBlockState(BlockPos var1) {
         BlockState var2 = this.level.getBlockState(var1);
         return var2.getBlock() instanceof DecorFreeBlock ? Blocks.AIR.defaultBlockState() : var2;
      }

      public FluidState getFluidState(BlockPos var1) {
         return Fluids.EMPTY.defaultFluidState();
      }

      public int getHeight() {
         return this.level.getHeight();
      }

      public int getMinBuildHeight() {
         return this.level.getMinBuildHeight();
      }
   }
}
