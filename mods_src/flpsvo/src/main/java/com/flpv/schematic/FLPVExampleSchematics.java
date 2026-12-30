package com.flpv.schematic;

import com.flpv.FLPV;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVExampleSchematics {
   public static final String GUARD_POST = "example_guard_post";

   private FLPVExampleSchematics() {
   }

   public static FLPVSchematic guardPost() {
      LinkedHashMap<BlockState, Integer> var0 = new LinkedHashMap<>();
      var0.put(Blocks.AIR.defaultBlockState(), 0);
      int[] var1 = new int[486];
      BlockState var2 = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
      BlockState var3 = Blocks.OAK_PLANKS.defaultBlockState();
      BlockState var4 = Blocks.SANDSTONE.defaultBlockState();
      BlockState var5 = Blocks.CUT_SANDSTONE.defaultBlockState();
      BlockState var6 = Blocks.GLASS.defaultBlockState();
      BlockState var7 = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
      BlockState var8 = (BlockState)Blocks.SMOOTH_SANDSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
      BlockState var9 = Blocks.LANTERN.defaultBlockState();
      BlockState var10 = (BlockState)((BlockState)((BlockState)Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH))
            .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT))
         .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
      BlockState var11 = (BlockState)var10.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
      BlockState var12 = (BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST);
      BlockState var13 = Blocks.CRAFTING_TABLE.defaultBlockState();
      BlockState var14 = Blocks.BARREL.defaultBlockState();
      BlockState var15 = (BlockState)((BlockState)Blocks.SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH))
         .setValue(StairBlock.HALF, Half.BOTTOM);

      for (int var16 = 0; var16 < 6; var16++) {
         for (int var17 = 0; var17 < 9; var17++) {
            for (int var18 = 0; var18 < 9; var18++) {
               boolean var19 = var18 == 0 || var17 == 0 || var18 == 8 || var17 == 8;
               boolean var20 = (var18 == 0 || var18 == 8) && (var17 == 0 || var17 == 8);
               BlockState var21 = Blocks.AIR.defaultBlockState();
               if (var16 == 0) {
                  var21 = var19 ? var2 : var3;
               } else if (var16 >= 1 && var16 <= 3 && var19) {
                  var21 = var20 ? var5 : var4;
                  if (var16 == 2) {
                     boolean var22 = var17 == 0 && (var18 == 2 || var18 == 6)
                        || var17 == 8 && (var18 == 2 || var18 == 4 || var18 == 6)
                        || (var18 == 0 || var18 == 8) && var17 == 4;
                     if (var22) {
                        var21 = var6;
                     }
                  }

                  if (var17 == 0 && var18 == 4 && var16 == 1) {
                     var21 = var10;
                  }

                  if (var17 == 0 && var18 == 4 && var16 == 2) {
                     var21 = var11;
                  }
               } else if (var16 == 4) {
                  var21 = var7;
               } else if (var16 == 5 && var19) {
                  var21 = var8;
               }

               var1[(var16 * 9 + var17) * 9 + var18] = var0.computeIfAbsent(var21, var1x -> var0.size());
            }
         }
      }

      int[][] var23 = new int[][]{{1, 5, 1}, {7, 5, 1}, {1, 5, 7}, {7, 5, 7}, {4, 1, 1}};

      for (int[] var31 : var23) {
         var1[(var31[1] * 9 + var31[2]) * 9 + var31[0]] = var0.computeIfAbsent(var9, var1x -> var0.size());
      }

      var1[142] = var0.computeIfAbsent(var12, var1x -> var0.size());
      var1[106] = var0.computeIfAbsent(var13, var1x -> var0.size());
      var1[136] = var0.computeIfAbsent(var14, var1x -> var0.size());

      for (int var25 = 3; var25 <= 5; var25++) {
         var1[144 + var25] = var0.computeIfAbsent(var15, var1x -> var0.size());
      }

      HashMap var26 = new HashMap();
      CompoundTag var28 = new CompoundTag();
      var28.putString("id", "minecraft:chest");
      ListTag var30 = new ListTag();
      var30.add(item(0, "minecraft:bread", 8));
      var30.add(item(1, "minecraft:iron_ingot", 16));
      var30.add(item(2, "minecraft:torch", 24));
      var28.put("Items", var30);
      var26.put(BlockPos.asLong(7, 1, 6), var28);
      return new FLPVSchematic("example_guard_post", 9, 6, 9, var0.keySet().toArray(new BlockState[0]), var1, var26);
   }

   private static CompoundTag item(int var0, String var1, int var2) {
      CompoundTag var3 = new CompoundTag();
      var3.putByte("Slot", (byte)var0);
      var3.putString("id", var1);
      var3.putByte("Count", (byte)var2);
      return var3;
   }

   public static boolean writeIfMissing(Path var0) throws IOException {
      Path var1 = var0.resolve("example_guard_post.litematic");
      if (Files.exists(var1)) {
         return false;
      } else {
         FLPVSchematicWriter.write(guardPost(), var1, "Сторожевой пост", "FLPV", "Пример: 9x6x9, песчаный стиль, дверь, окна, сундук с припасами");
         return true;
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      try {
         Path var1 = FLPVSchematicStore.dir();
         Files.createDirectories(var1);

         boolean var2;
         try (Stream<Path> var3 = Files.list(var1)) {
            var2 = var3.anyMatch(var0x -> {
               String var1x = var0x.getFileName().toString().toLowerCase(Locale.ROOT);
               return var1x.endsWith(".litematic") || var1x.endsWith(".nbt");
            });
         }

         if (!var2 && writeIfMissing(var1)) {
            FLPV.LOGGER.info("[Schematic] the folder was empty: wrote the example {} to {}", "example_guard_post", var1);
         }

         FLPVDefaultBuildings.writeMissing(var1);
      } catch (IOException var8) {
         FLPV.LOGGER.error("Cannot write the example schematic", var8);
      }
   }
}
