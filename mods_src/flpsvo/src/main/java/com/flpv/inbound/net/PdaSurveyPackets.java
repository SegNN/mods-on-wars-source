package com.flpv.inbound.net;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.mc120.CustomPacketPayload;
import com.flpv.inbound.compat.mc120.StreamCodec;
import io.netty.buffer.ByteBuf;

public final class PdaSurveyPackets {
   public static final int TILE_BYTES = 104;

   private PdaSurveyPackets() {
   }

   public record Request(int session, int x, int z) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<PdaSurveyPackets.Request> TYPE = new CustomPacketPayload.Type<>(Inbound.id("pda_survey"));
      public static final StreamCodec<ByteBuf, PdaSurveyPackets.Request> CODEC = StreamCodec.of(
         (var0, var1) -> var0.writeInt(var1.session).writeInt(var1.x).writeInt(var1.z),
         var0 -> new PdaSurveyPackets.Request(var0.readInt(), var0.readInt(), var0.readInt())
      );

      @Override
      public CustomPacketPayload.Type<PdaSurveyPackets.Request> type() {
         return TYPE;
      }
   }

   public record Tiles(int session, byte[] samples) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<PdaSurveyPackets.Tiles> TYPE = new CustomPacketPayload.Type<>(Inbound.id("pda_tiles"));
      public static final StreamCodec<ByteBuf, PdaSurveyPackets.Tiles> CODEC = StreamCodec.of(
         (var0, var1) -> var0.writeInt(var1.session).writeBytes(var1.samples), var0 -> {
            int var1 = var0.readInt();
            int var2 = var0.readableBytes();
            if (var2 <= 2600 && var2 % 104 == 0) {
               byte[] var3 = new byte[var2];
               var0.readBytes(var3);
               return new PdaSurveyPackets.Tiles(var1, var3);
            } else {
               throw new IllegalArgumentException("Invalid PDA survey");
            }
         }
      );

      @Override
      public CustomPacketPayload.Type<PdaSurveyPackets.Tiles> type() {
         return TYPE;
      }
   }
}
