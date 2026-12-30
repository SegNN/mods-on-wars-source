package com.flpv.inbound.compat;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.jetbrains.annotations.Nullable;

public final class LodSections {
   static final int BLOCKS = 1;
   static final int BLOCK_LIGHT = 2;
   static final int SKY_LIGHT = 4;
   static final int FULL_SKY = 8;

   private LodSections() {
   }

   public static byte[] ofLoaded(ServerLevel var0, ChunkAccess var1) {
      LevelLightEngine var2 = var0.getLightEngine();
      boolean var3 = var0.dimensionType().hasSkyLight();
      LevelChunkSection[] var4 = var1.getSections();
      FriendlyByteBuf var5 = new FriendlyByteBuf(Unpooled.buffer());
      var5.writeVarInt(var1.getMinSection());
      var5.writeVarInt(var4.length);

      for (int var6 = 0; var6 < var4.length; var6++) {
         SectionPos var7 = SectionPos.of(var1.getPos(), var1.getMinSection() + var6);
         DataLayer var8 = var3 ? var2.getLayerListener(LightLayer.SKY).getDataLayerData(var7) : null;
         write(var5, var4[var6], var2.getLayerListener(LightLayer.BLOCK).getDataLayerData(var7), var8, var3 && var8 == null);
      }

      return bytes(var5);
   }

   public static byte[] ofCopy(ChunkAccess var0, boolean var1) {
      LevelChunkSection[] var2 = var0.getSections();
      CopyLight var3 = CopyLight.of(var2, var1);
      FriendlyByteBuf var4 = new FriendlyByteBuf(Unpooled.buffer());
      var4.writeVarInt(var0.getMinSection());
      var4.writeVarInt(var2.length);

      for (int var5 = 0; var5 < var2.length; var5++) {
         boolean var6 = var1 && var3.fullSky(var5);
         write(var4, var2[var5], var3.blockLayer(var5), var6 ? null : var3.skyLayer(var5), var6);
      }

      return bytes(var4);
   }

   private static void write(FriendlyByteBuf var0, @Nullable LevelChunkSection var1, @Nullable DataLayer var2, @Nullable DataLayer var3, boolean var4) {
      if (var3 != null && var3.isDefinitelyFilledWith(15)) {
         var4 = true;
      }

      if (var2 != null) {
         var2 = var2.copy();
      }

      if (var3 != null) {
         var3 = var3.copy();
      }

      boolean var5 = var1 != null && !var1.hasOnlyAir();
      boolean var6 = var2 != null && !var2.isEmpty();
      boolean var7 = !var4 && var3 != null && !var3.isEmpty();
      var0.writeByte((var5 ? 1 : 0) | (var6 ? 2 : 0) | (var7 ? 4 : 0) | (var4 ? 8 : 0));
      if (var5) {
         var1.write(var0);
      }

      if (var6) {
         var0.writeBytes(var2.getData());
      }

      if (var7) {
         var0.writeBytes(var3.getData());
      }
   }

   private static byte[] bytes(FriendlyByteBuf var0) {
      byte[] var1 = new byte[var0.readableBytes()];
      var0.readBytes(var1);
      var0.release();
      return var1;
   }

   public static List<LodSections.Section> read(byte[] var0, Registry<Biome> var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.wrappedBuffer(var0));
      int var3 = var2.readVarInt();
      int var4 = var2.readVarInt();
      if (var4 >= 0 && var4 <= 4096) {
         ArrayList var5 = new ArrayList(var4);

         for (int var6 = 0; var6 < var4; var6++) {
            short var7 = var2.readUnsignedByte();
            LevelChunkSection var8 = new LevelChunkSection(var1);
            if ((var7 & 1) != 0) {
               var8.read(var2);
            }

            DataLayer var9 = (var7 & 2) != 0 ? layer(var2) : null;
            DataLayer var10 = (var7 & 4) != 0 ? layer(var2) : ((var7 & 8) != 0 ? new DataLayer(15) : null);
            var5.add(new LodSections.Section(var3 + var6, var8, var9, var10));
         }

         if (var2.isReadable()) {
            throw new IllegalArgumentException(var2.readableBytes() + " bytes left");
         } else {
            return var5;
         }
      } else {
         throw new IllegalArgumentException("sections: " + var4);
      }
   }

   private static DataLayer layer(FriendlyByteBuf var0) {
      byte[] var1 = new byte[2048];
      var0.readBytes(var1);
      return new DataLayer(var1);
   }

   public record Section(int y, LevelChunkSection blocks, @Nullable DataLayer blockLight, @Nullable DataLayer skyLight) {
   }
}
