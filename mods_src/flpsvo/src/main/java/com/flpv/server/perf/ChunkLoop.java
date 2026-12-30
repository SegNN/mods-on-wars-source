package com.flpv.server.perf;

import com.flpv.FLPV;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class ChunkLoop {
   private static final int SHARE = Math.max(1, Math.min(100, Integer.getInteger("flpv.chunkShare", 20)));
   private static final int ROUNDS = Math.max(1, (30 + SHARE / 2) / SHARE);
   private static final boolean ON = !"false".equals(System.getProperty("flpv.ownChunkPass"));
   private static final int TOO_MANY = 160000;
   private static boolean told;
   private final ReferenceLinkedOpenHashSet<ChunkHolder> changed = new ReferenceLinkedOpenHashSet();
   private ChunkHolder[] round = new ChunkHolder[0];
   private int count;
   private int next;
   private int step;
   private int rounds;
   private final MutableBlockPos top = new MutableBlockPos();
   private final MutableBlockPos ground = new MutableBlockPos();
   private double[] players = new double[0];
   private int playerCount;
   public static boolean walking;
   private Object foreign;
   private Method forget;
   private boolean looked;
   private boolean foreignFails;

   public static void changed(ServerLevel var0, ChunkHolder var1) {
      if (Thread.currentThread() == var0.getServer().getRunningThread() && var0.getChunkSource() instanceof ChunkLoop.Host var2) {
         var2.flpv$chunkLoop().changed.add(var1);
      }
   }

   public boolean run(ServerLevel var1, ChunkMap var2) {
      GameRules var3 = var1.getGameRules();
      if (ON && !var3.getBoolean(GameRules.RULE_DOMOBSPAWNING) && this.emptyForeign(var2)) {
         if (!told) {
            told = true;
            FLPV.LOGGER.info("Chunk loop: 1/{} of the chunks a tick", SHARE);
         }

         if (this.next >= this.count) {
            if (this.count != 0 && ++this.rounds < ROUNDS) {
               this.next = 0;
            } else {
               this.begin(var2);
            }
         }

         int var4 = Math.min(this.count, this.next + this.step);
         if (this.next < var4) {
            this.readPlayers(var1);
            int var5 = var3.getInt(GameRules.RULE_RANDOMTICKING);
            int var6 = var1.isRaining() ? Math.min(8, var3.getInt(GameRules.RULE_SNOW_ACCUMULATION_HEIGHT)) : -1;
            boolean var7 = var1.isThundering();

            for (int var8 = !var7 && var5 <= 0 ? 0 : 1; this.next < var4; this.next++) {
               ChunkHolder var9 = this.round[this.next];
               LevelChunk var10 = var9.getFullChunk();
               if (var10 != null) {
                  ChunkPos var11 = var10.getPos();
                  long var12 = var11.toLong();
                  if (var1.shouldTickBlocksAt(var12) && (this.near(var11) && var1.isNaturalSpawningAllowed(var11) || var2.getDistanceManager().shouldForceTicks(var12))) {
                     var10.incrementInhabitedTime(SHARE);

                     for (int var14 = var8; var14 < SHARE; var14++) {
                        if (var7) {
                           var1.tickChunk(var10, 0);
                        } else if (var1.random.nextInt(16) == 0) {
                           this.column(var1, var10, var11, var6);
                        }
                     }

                     if (var8 == 1) {
                        var1.tickChunk(var10, var5 * SHARE);
                     }
                  }

                  var9.broadcastChanges(var10);
               }
            }
         }

         if (!this.changed.isEmpty()) {
            ChunkHolder[] var15 = (ChunkHolder[])this.changed.toArray(new ChunkHolder[0]);
            this.changed.clear();

            for (ChunkHolder var19 : var15) {
               LevelChunk var20 = var19.getFullChunk();
               if (var20 != null) {
                  var19.broadcastChanges(var20);
               }
            }
         }

         return true;
      } else {
         this.changed.clear();
         return false;
      }
   }

   private void column(ServerLevel var1, LevelChunk var2, ChunkPos var3, int var4) {
      int var5 = var1.random.nextInt(16);
      int var6 = var1.random.nextInt(16);
      int var7 = var2.getHeight(Types.MOTION_BLOCKING, var5, var6) + 1;
      this.top.set(var3.getMinBlockX() + var5, var7, var3.getMinBlockZ() + var6);
      this.ground.setWithOffset(this.top, Direction.DOWN);
      BlockState var8 = var2.getBlockState(this.ground);
      boolean var9 = var8.getBlock() instanceof LiquidBlock && var8.getFluidState().getType() == Fluids.WATER;
      boolean var10 = false;
      if (var4 > 0) {
         BlockState var11 = var2.getBlockState(this.top);
         var10 = var11.isAir()
            ? Blocks.SNOW.defaultBlockState().canSurvive(var1, this.top)
            : var11.is(Blocks.SNOW) && (Integer)var11.getValue(SnowLayerBlock.LAYERS) < var4;
      }

      boolean var17 = var4 >= 0 && var8.getBlock() instanceof AbstractCauldronBlock;
      if (var9 || var10 || var17) {
         if ((var5 != 0 || !absent(var1, var3.x - 1, var3.z))
            && (var5 != 15 || !absent(var1, var3.x + 1, var3.z))
            && (var6 != 0 || !absent(var1, var3.x, var3.z - 1))
            && (var6 != 15 || !absent(var1, var3.x, var3.z + 1))) {
            BlockPos var12 = this.top.immutable();
            BlockPos var13 = this.ground.immutable();
            Biome var14 = (Biome)var1.getBiome(var12).value();
            if (var9 && var14.shouldFreeze(var1, var13)) {
               var1.setBlockAndUpdate(var13, Blocks.ICE.defaultBlockState());
            }

            if (var10 && var14.shouldSnow(var1, var12)) {
               BlockState var15 = var1.getBlockState(var12);
               if (var15.is(Blocks.SNOW)) {
                  BlockState var16 = (BlockState)var15.setValue(SnowLayerBlock.LAYERS, (Integer)var15.getValue(SnowLayerBlock.LAYERS) + 1);
                  Block.pushEntitiesUp(var15, var16, var1, var12);
                  var1.setBlockAndUpdate(var12, var16);
               } else {
                  var1.setBlockAndUpdate(var12, Blocks.SNOW.defaultBlockState());
               }
            }

            Precipitation var18 = var17 ? var14.getPrecipitationAt(var13) : Precipitation.NONE;
            if (var18 != Precipitation.NONE) {
               var8.getBlock().handlePrecipitation(var8, var1, var13, var18);
            }
         }
      }
   }

   private static boolean absent(ServerLevel var0, int var1, int var2) {
      return var0.getChunkSource().getChunkNow(var1, var2) == null;
   }

   private boolean emptyForeign(ChunkMap var1) {
      if (!this.looked) {
         this.looked = true;

         for (Field var5 : ChunkMap.class.getDeclaredFields()) {
            if (var5.getType().getName().equals("ru.frontpole.chunktick.NearChunks")) {
               try {
                  var5.setAccessible(true);
                  this.foreign = var5.get(var1);
                  this.forget = var5.getType().getMethod("forget");
                  FLPV.LOGGER.info("Chunk loop: the queue of fpchunktick is emptied here");
               } catch (RuntimeException | ReflectiveOperationException var8) {
                  this.foreignFails = true;
                  FLPV.LOGGER.error("Chunk loop: the queue of fpchunktick cannot be emptied, its own pass runs", var8);
               }
            }
         }
      }

      if (this.foreign != null && !this.foreignFails) {
         try {
            this.forget.invoke(this.foreign);
         } catch (ReflectiveOperationException var7) {
            this.foreignFails = true;
            FLPV.LOGGER.error("Chunk loop: the queue of fpchunktick cannot be emptied, its own pass runs", var7);
         }

         return !this.foreignFails;
      } else {
         return !this.foreignFails;
      }
   }

   private void begin(ChunkMap var1) {
      int var2 = this.count;
      int var3 = 0;
      this.count = this.next = this.rounds = 0;

      for (ChunkHolder var5 : var1.getChunks()) {
         var3++;
         if (var5.getTicketLevel() <= 33) {
            if (this.count == this.round.length) {
               this.round = Arrays.copyOf(this.round, Math.max(1024, this.count * 2));
            }

            this.round[this.count++] = var5;
         }
      }

      if (var2 > this.count) {
         Arrays.fill(this.round, this.count, var2, null);
      }

      this.step = (this.count + SHARE - 1) / SHARE;
      if (var3 > 160000 && !this.foreignFails) {
         this.foreignFails = true;
         FLPV.LOGGER.error("Chunk loop: {} chunks in memory, nobody lets them go: the pass of the game runs from now on", var3);
      }
   }

   private void readPlayers(ServerLevel var1) {
      List<ServerPlayer> var2 = var1.players();
      if (this.players.length < var2.size() * 2) {
         this.players = new double[var2.size() * 2 + 32];
      }

      this.playerCount = 0;

      for (ServerPlayer var4 : var2) {
         if (!var4.isSpectator()) {
            this.players[this.playerCount * 2] = var4.getX();
            this.players[this.playerCount * 2 + 1] = var4.getZ();
            this.playerCount++;
         }
      }
   }

   private boolean near(ChunkPos var1) {
      double var2 = SectionPos.sectionToBlockCoord(var1.x, 8);
      double var4 = SectionPos.sectionToBlockCoord(var1.z, 8);

      for (int var6 = 0; var6 < this.playerCount; var6++) {
         double var7 = this.players[var6 * 2] - var2;
         double var9 = this.players[var6 * 2 + 1] - var4;
         if (var7 * var7 + var9 * var9 < 16384.0) {
            return true;
         }
      }

      return false;
   }

   public static int chunksAtOnce(int var0) {
      return ON && ServerLifecycleHooks.getCurrentServer() instanceof DedicatedServer
         ? Math.max(1, Math.min(256, Integer.getInteger("flpv.chunksAtOnce", 32)))
         : var0;
   }

   public static int ticketRadius(int var0) {
      try {
         if (ON && ServerLifecycleHooks.getCurrentServer() instanceof DedicatedServer var1) {
            int var4 = var1.getProperties().simulationDistance;
            var4 = Math.max(var4, var1.getProperties().viewDistance);
            return var4 <= 13 ? Math.min(var0, 16) : var0;
         } else {
            return var0;
         }
      } catch (Throwable var3) {
         return var0;
      }
   }

   public interface Host {
      ChunkLoop flpv$chunkLoop();
   }

   public interface Walker {
      boolean flpv$looksAgain();
   }
}
