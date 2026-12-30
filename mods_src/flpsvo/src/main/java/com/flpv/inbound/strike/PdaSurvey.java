package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.PdaSurveyPackets;
import com.flpv.inbound.util.Terrain;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Comparator;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;

public final class PdaSurvey {
   private static final TicketType<UUID> TICKET = TicketType.<UUID>create("inbound_pda_map", Comparator.naturalOrder());
   private static final WeakHashMap<ServerPlayer, PdaSurvey.View> VIEWS = new WeakHashMap<>();

   private PdaSurvey() {
   }

   public static void request(PdaSurveyPackets.Request var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3
         && !var3.isSpectator()
         && ServerActions.mayUse(var3)
         && (var3.getMainHandItem().getItem() instanceof DesignatorItem || var3.getOffhandItem().getItem() instanceof DesignatorItem)) {
         long var4 = var0.x() * 16L + 8L;
         long var6 = var0.z() * 16L + 8L;
         if (ServerActions.groundInRange(var3, var4, var6)) {
            ServerLevel var8 = var3.serverLevel();
            long var9 = var8.getGameTime();
            PdaSurvey.View var11 = VIEWS.get(var3);
            if (var11 == null || var11.level != var8 || var9 - var11.time >= 10L) {
               ChunkPos var12 = new ChunkPos(var0.x(), var0.z());
               AreaLoader.Area var13 = new AreaLoader.Area(TICKET, var12, 2, var3.getUUID(), false);
               if (var11 != null && (var11.level != var8 || !var11.area.equals(var13))) {
                  StrikeWorld.get(var11.level).areas().release(var11.level, var11.area);
               }

               AreaLoader var14 = StrikeWorld.get(var8).areas();
               var14.hold(var8, var13, var9 + 60L);
               var14.renew(var13, var9 + 60L);
               VIEWS.put(var3, new PdaSurvey.View(var8, var13, var9));
               ByteBuf var15 = Unpooled.buffer();

               try {
                  MutableBlockPos var16 = new MutableBlockPos();

                  for (int var17 = -2; var17 <= 2; var17++) {
                     for (int var18 = -2; var18 <= 2; var18++) {
                        int var19 = var12.x + var18;
                        int var20 = var12.z + var17;
                        if (Terrain.ready(var8, var19, var20)) {
                           LevelChunk var21 = var8.getChunkSource().getChunkNow(var19, var20);
                           if (var21 != null) {
                              var15.writeInt(var19).writeInt(var20);

                              for (int var22 = 0; var22 < 4; var22++) {
                                 for (int var23 = 0; var23 < 4; var23++) {
                                    int var24 = (var19 << 4) + var23 * 4 + 2;
                                    int var25 = (var20 << 4) + var22 * 4 + 2;
                                    int var26 = var21.getHeight(Types.MOTION_BLOCKING, var24 & 15, var25 & 15);
                                    var16.set(var24, var26, var25);
                                    MapColor var27 = var21.getBlockState(var16).getMapColor(var21, var16);
                                    var15.writeShort(var26 + 1).writeInt(var27.col);
                                 }
                              }
                           }
                        }
                     }
                  }

                  byte[] var31 = new byte[var15.readableBytes()];
                  var15.readBytes(var31);
                  InboundNetwork.sendToPlayer(var3, new PdaSurveyPackets.Tiles(var0.session(), var31));
               } finally {
                  var15.release();
               }
            }
         }
      }
   }

   private record View(ServerLevel level, AreaLoader.Area area, long time) {
   }
}
