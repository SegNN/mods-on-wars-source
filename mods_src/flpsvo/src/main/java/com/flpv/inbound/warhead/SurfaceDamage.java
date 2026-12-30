package com.flpv.inbound.warhead;

import com.flpv.inbound.compat.mc120.LevelTickEvent;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModEntities;
import com.flpv.inbound.util.Terrain;
import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class SurfaceDamage {
   public static final Codec<List<SurfaceDamage.Mark>> CODEC = SurfaceDamage.Mark.CODEC.listOf();
   public static final int DISPLAY_CAP = 256;
   private static final int DISPLAY_RANGE = 64;

   private SurfaceDamage() {
   }

   public static void mark(ServerLevel var0, BlockPos var1, BlockState var2, double var3) {
      if (Terrain.ready(var0, var1) && var3 > 0.0 && !var2.isAir() && !var2.getCollisionShape(var0, var1).isEmpty() && !(var2.getBlock().defaultDestroyTime() < 0.0F)) {
         LevelChunk var5 = var0.getChunkAt(var1);
         ArrayList<SurfaceDamage.Mark> var6 = new ArrayList<>(ModAttachments.get(var5, ModAttachments.SURFACE_DAMAGE));
         double var7 = depth(var0, var1);

         for (SurfaceDamage.Mark var10 : var6) {
            if (var10.pos().equals(var1)) {
               if (var10.state().equals(var2) && var10.depth() >= var3 && var10.rubble().isEmpty()) {
                  show(var0, var10);
                  return;
               }

               discardRubble(var0, var10);
            }
         }

         var6.removeIf(var1x -> var1x.pos().equals(var1));
         double var14 = Math.min(1.0, Math.max(var7, var3));
         SurfaceDamage.Mark var11 = new SurfaceDamage.Mark(var1.immutable(), var2, var14);
         var6.add(var11);
         ModAttachments.set(var5, ModAttachments.SURFACE_DAMAGE, List.copyOf(var6));
         var5.setUnsaved(true);
         show(var0, var11);

         for (ServerPlayer var13 : var0.players()) {
            send(var13, var11, stage(var11.depth()));
         }
      }
   }

   private static void show(ServerLevel var0, SurfaceDamage.Mark var1) {
      BlockPos var2 = var1.pos();
      if (Terrain.ready(var0, var2.above()) && var0.getBlockState(var2.above()).getCollisionShape(var0, var2.above()).isEmpty()) {
         Map<BlockPos, SurfaceDamage.Visible> var3 = ModAttachments.get(var0, ModAttachments.SURFACE_DISPLAYS).live;
         SurfaceDamage.Visible var4 = var3.get(var2);
         if (var4 == null || var4.entity().isRemoved()) {
            var3.remove(var2);
            if (var3.size() >= 256) {
               var3.values().removeIf(var0x -> var0x.entity().isRemoved());
            }

            if (var3.size() < 256) {
               BlockDisplay var5 = (BlockDisplay)((EntityType)ModEntities.SURFACE_DAMAGE.get()).create(var0);
               if (var5 != null) {
                  CompoundTag var6 = new CompoundTag();
                  var6.put("block_state", NbtUtils.writeBlockState(var1.state()));
                  float var7 = (float)Math.sqrt(var1.depth());
                  float var8 = (float)Math.min(0.15, var1.depth() * 0.3);
                  Transformation var9 = new Transformation(
                     new Vector3f((1.0F - var7) / 2.0F, 0.0F, (1.0F - var7) / 2.0F),
                     new Quaternionf(),
                     new Vector3f(var7, var8 / 0.15F, var7),
                     new Quaternionf()
                  );
                  var6.put("transformation", (Tag)Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, var9).getOrThrow(false, var0x -> {
                     throw new IllegalStateException(var0x);
                  }));
                  var6.putFloat("view_range", 4.0F);
                  var6.putFloat("width", 2.0F);
                  var6.putFloat("height", 1.0F);
                  var5.load(var6);
                  var5.setPos(var2.getX(), var2.getY() + 1, var2.getZ());
                  if (var0.addFreshEntity(var5)) {
                     var3.put(var2, new SurfaceDamage.Visible(var1.state(), var5));
                  }
               }
            }
         }
      }
   }

   public static void onEntityJoin(EntityJoinLevelEvent var0) {
      if (var0.getLevel() instanceof ServerLevel
         && var0.getEntity().getType() == EntityType.BLOCK_DISPLAY
         && var0.getEntity().getPersistentData().contains("inbound_surface_pos")) {
         var0.setCanceled(true);
      }
   }

   private static void discardRubble(ServerLevel var0, SurfaceDamage.Mark var1) {
      SurfaceDamage.Visible var2 = ModAttachments.get(var0, ModAttachments.SURFACE_DISPLAYS).live.remove(var1.pos());
      if (var2 != null) {
         var2.entity().discard();
      }

      for (UUID var4 : var1.rubble()) {
         Entity var5 = var0.getEntity(var4);
         if (var5 != null) {
            var5.discard();
         }
      }
   }

   public static double depth(ServerLevel var0, BlockPos var1) {
      if (!Terrain.ready(var0, var1)) {
         return 0.0;
      } else {
         for (SurfaceDamage.Mark var3 : ModAttachments.get(var0.getChunkAt(var1), ModAttachments.SURFACE_DAMAGE)) {
            if (var3.pos().equals(var1) && var0.getBlockState(var1).equals(var3.state())) {
               return var3.depth();
            }
         }

         return 0.0;
      }
   }

   private static int stage(double var0) {
      return Mth.clamp((int)Math.ceil(var0 * 10.0) - 1, 0, 8);
   }

   private static void send(ServerPlayer var0, SurfaceDamage.Mark var1, int var2) {
      if (!(var0.distanceToSqr(var1.pos().getX() + 0.5, var1.pos().getY() + 0.5, var1.pos().getZ() + 0.5) > 1024.0)) {
         int var3 = Long.hashCode(var1.pos().asLong()) | -2147483648;
         var0.connection.send(new ClientboundBlockDestructionPacket(var3, var1.pos(), var2));
      }
   }

   public static void onLevelTick(LevelTickEvent.Post var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && var2.getGameTime() % 20L == 0L) {
         Map<BlockPos, SurfaceDamage.Visible> var3 = ModAttachments.get(var2, ModAttachments.SURFACE_DISPLAYS).live;
         var3.entrySet()
            .removeIf(
               var1 -> {
                  BlockDisplay var2x = var1.getValue().entity();
                  if (var2x.isRemoved()) {
                     return true;
                  } else if (Terrain.ready(var2, var1.getKey())
                     && var2.getBlockState(var1.getKey()).equals(var1.getValue().state())
                     && (
                        !Terrain.ready(var2, var1.getKey().above())
                           || var2.getBlockState(var1.getKey().above()).getCollisionShape(var2, var1.getKey().above()).isEmpty()
                     )) {
                     if (var2.getGameTime() % 100L == 0L && var2.players().stream().noneMatch(var1x -> var1x.distanceToSqr(var2x) <= 4096.0)) {
                        var2x.discard();
                        return true;
                     } else {
                        return false;
                     }
                  } else {
                     var2x.discard();
                     return true;
                  }
               }
            );
         if (var2.getGameTime() % 100L == 0L) {
            for (ServerPlayer var5 : var2.players()) {
               int var6 = var5.chunkPosition().x;
               int var7 = var5.chunkPosition().z;

               for (int var8 = var6 - 4; var8 <= var6 + 4; var8++) {
                  for (int var9 = var7 - 4; var9 <= var7 + 4; var9++) {
                     LevelChunk var10 = var2.getChunkSource().getChunkNow(var8, var9);
                     if (var10 != null && ModAttachments.has(var10, ModAttachments.SURFACE_DAMAGE)) {
                        List<SurfaceDamage.Mark> var11 = ModAttachments.get(var10, ModAttachments.SURFACE_DAMAGE);
                        ArrayList<SurfaceDamage.Mark> var12 = new ArrayList<>();

                        for (SurfaceDamage.Mark var14 : var11) {
                           boolean var15 = var2.getBlockState(var14.pos()).equals(var14.state());
                           send(var5, var14, var15 ? stage(var14.depth()) : -1);
                           if (var15) {
                              if (!var14.rubble().isEmpty()) {
                                 discardRubble(var2, var14);
                              }

                              SurfaceDamage.Mark var16 = var14.rubble().isEmpty() ? var14 : new SurfaceDamage.Mark(var14.pos(), var14.state(), var14.depth());
                              var12.add(var16);
                              if (var5.distanceToSqr(var14.pos().getCenter()) <= 4096.0) {
                                 show(var2, var16);
                              }
                           } else {
                              discardRubble(var2, var14);
                           }
                        }

                        if (!var12.equals(var11)) {
                           ModAttachments.set(var10, ModAttachments.SURFACE_DAMAGE, List.copyOf(var12));
                           var10.setUnsaved(true);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void onPlace(EntityPlaceEvent var0) {
      clear(var0);
   }

   public static void onBreak(BreakEvent var0) {
      clear(var0);
   }

   private static void clear(BlockEvent var0) {
      if (var0.getLevel() instanceof ServerLevel var2 && Terrain.ready(var2, var0.getPos())) {
         LevelChunk var3 = var2.getChunkAt(var0.getPos());
         if (ModAttachments.has(var3, ModAttachments.SURFACE_DAMAGE)) {
            ArrayList<SurfaceDamage.Mark> var4 = new ArrayList<>(ModAttachments.get(var3, ModAttachments.SURFACE_DAMAGE));
            var4.removeIf(var2x -> {
               if (!var2x.pos().equals(var0.getPos())) {
                  return false;
               } else {
                  discardRubble(var2, var2x);

                  for (ServerPlayer var4x : var2.players()) {
                     send(var4x, var2x, -1);
                  }

                  return true;
               }
            });
            ModAttachments.set(var3, ModAttachments.SURFACE_DAMAGE, List.copyOf(var4));
            var3.setUnsaved(true);
         }
      }
   }

   public static final class Displays {
      private final Map<BlockPos, SurfaceDamage.Visible> live = new LinkedHashMap<>();
   }

   public record Mark(BlockPos pos, BlockState state, double depth, List<UUID> rubble) {
      static final Codec<SurfaceDamage.Mark> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               BlockPos.CODEC.fieldOf("pos").forGetter(SurfaceDamage.Mark::pos),
               BlockState.CODEC.fieldOf("state").forGetter(SurfaceDamage.Mark::state),
               Codec.doubleRange(0.0, 1.0).fieldOf("depth").forGetter(SurfaceDamage.Mark::depth),
               UUIDUtil.CODEC.listOf().optionalFieldOf("rubble", List.of()).forGetter(SurfaceDamage.Mark::rubble)
            )
            .apply(var0, SurfaceDamage.Mark::new)
      );

      public Mark(BlockPos var1, BlockState var2, double var3) {
         this(var1, var2, var3, List.of());
      }
   }

   private record Visible(BlockState state, BlockDisplay entity) {
   }
}
