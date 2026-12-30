package com.flpv.inbound.client;

import com.flpv.inbound.client.replay.Replay;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.S2C;
import io.netty.channel.Channel;
import io.netty.util.Attribute;
import io.netty.util.AttributeKey;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.Nullable;

public final class ClientLodBatches {
   private static final AttributeKey<ClientLodBatches> STATE = AttributeKey.valueOf("inbound:lod_batches");
   private final ClientLodBatches.LodBatchSizeCalculator calculator = new ClientLodBatches.LodBatchSizeCalculator();
   private int id;
   private boolean active;
   private boolean finished;
   private int chunks;

   ClientLodBatches() {
   }

   void begin(int var1) {
      this.id = var1;
      this.active = true;
      this.finished = false;
      this.calculator.onBatchStart();
   }

   boolean end(S2C.LodBatchFinished var1) {
      if (this.active && !this.finished && this.id == var1.id()) {
         this.chunks = var1.chunks();
         this.finished = true;
         return true;
      } else {
         return false;
      }
   }

   @Nullable
   C2S.LodBatchReceived acknowledge(boolean var1) {
      if (this.active && this.finished && !var1) {
         this.active = false;
         this.calculator.onBatchFinished(this.chunks);
         return new C2S.LodBatchReceived(this.id, this.calculator.getDesiredChunksPerTick());
      } else {
         return null;
      }
   }

   static void start(S2C.LodBatchStart var0, IPayloadContext var1) {
      if (!Replay.active()) {
         Attribute var2 = var1.connection().channel().attr(STATE);
         ClientLodBatches var3 = (ClientLodBatches)var2.get();
         if (var3 == null) {
            var3 = new ClientLodBatches();
            var2.set(var3);
         }

         var3.begin(var0.id());
      }
   }

   static void finish(S2C.LodBatchFinished var0, IPayloadContext var1) {
      if (!Replay.active()) {
         ClientLodBatches var2 = (ClientLodBatches)var1.connection().channel().attr(STATE).get();
         if (var2 != null && var2.end(var0)) {
            var2.replyWhenReady(var1, var0.id());
         }
      }
   }

   private void replyWhenReady(IPayloadContext var1, int var2) {
      Channel var3 = var1.connection().channel();
      if (var3.isActive() && this.active && this.id == var2) {
         boolean var4 = VoxyIngest.backlogged();
         C2S.LodBatchReceived var5 = this.acknowledge(var4);
         if (var5 != null) {
            if (!VoxyIngest.available()) {
               var1.reply(new C2S.LodMods(false));
            }

            var1.reply(var5);
         } else {
            var3.eventLoop().schedule(() -> this.replyWhenReady(var1, var2), 50L, TimeUnit.MILLISECONDS);
         }
      }
   }

   private static final class LodBatchSizeCalculator {
      private static final double TARGET_MILLIS = 7.0;
      private long started;
      private double millisPerChunk = 0.35;

      void onBatchStart() {
         this.started = System.nanoTime();
      }

      void onBatchFinished(int var1) {
         if (var1 > 0 && this.started != 0L) {
            double var2 = (System.nanoTime() - this.started) / 1000000.0 / var1;
            this.millisPerChunk = this.millisPerChunk * 0.75 + Math.max(0.01, var2) * 0.25;
         }
      }

      float getDesiredChunksPerTick() {
         return (float)Math.max(1.0, Math.min(64.0, 7.0 / this.millisPerChunk));
      }
   }
}
