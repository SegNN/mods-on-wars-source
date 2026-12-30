package com.fullfud.fullfud.client.sound;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class AirPathStream implements AudioStream {
   private static final float BLOCK_SECONDS = 0.12F;
   private static final int SMOOTH_BLOCK = 32;
   private static final float OPEN_HZ = 18000.0F;
   private static final float PRESENCE_HZ = 2600.0F;
   private final AudioStream source;
   private final AudioFormat format;
   private final int channels;
   private final float rate;
   private final int blockBytes;
   private final AirPathStream.Biquad[] lowA;
   private final AirPathStream.Biquad[] lowB;
   private final AirPathStream.Biquad[] presence;
   private volatile float targetCutoff = 18000.0F;
   private volatile float targetStrain;
   private float cutoff = 18000.0F;
   private float strain;

   public AirPathStream(AudioStream source) {
      this.source = source;
      this.format = source.getFormat();
      this.channels = Math.max(1, this.format.getChannels());
      this.rate = this.format.getSampleRate();
      int frameBytes = this.channels * 2;
      this.blockBytes = Math.max(frameBytes * 256, (int)(this.rate * 0.12F) * frameBytes);
      this.lowA = new AirPathStream.Biquad[this.channels];
      this.lowB = new AirPathStream.Biquad[this.channels];
      this.presence = new AirPathStream.Biquad[this.channels];

      for (int c = 0; c < this.channels; c++) {
         this.lowA[c] = new AirPathStream.Biquad();
         this.lowB[c] = new AirPathStream.Biquad();
         this.presence[c] = new AirPathStream.Biquad();
      }
   }

   public void setCutoff(float hz) {
      this.targetCutoff = Math.max(120.0F, Math.min(18000.0F, hz));
   }

   public void setStrain(float value) {
      this.targetStrain = Math.max(0.0F, Math.min(1.0F, value));
   }

   public AudioFormat getFormat() {
      return this.format;
   }

   public ByteBuffer read(int size) throws IOException {
      ByteBuffer buffer = this.source.read(Math.min(size, this.blockBytes));
      if (buffer != null && this.format.getSampleSizeInBits() == 16) {
         this.process(buffer);
         return buffer;
      } else {
         return buffer;
      }
   }

   private void process(ByteBuffer buffer) {
      ByteBuffer pcm = buffer.duplicate().order(buffer.order() == null ? ByteOrder.nativeOrder() : buffer.order());
      int start = pcm.position();
      int frames = (pcm.limit() - start) / (this.channels * 2);
      float wantCutoff = this.targetCutoff;
      float wantStrain = this.targetStrain;

      for (int f0 = 0; f0 < frames; f0 += 32) {
         this.cutoff = (float)Math.exp(Math.log(this.cutoff) + (Math.log(wantCutoff) - Math.log(this.cutoff)) * 0.08);
         this.strain = this.strain + (wantStrain - this.strain) * 0.06F;
         boolean open = this.cutoff >= 17640.0F;
         float presenceDb = 9.0F * this.strain;
         float drive = 1.0F + 3.0F * this.strain;
         float driveNorm = (float)(1.0 / Math.tanh(drive));

         for (int c = 0; c < this.channels; c++) {
            if (!open) {
               this.lowA[c].lowPass(this.cutoff, 0.5412F, this.rate);
               this.lowB[c].lowPass(this.cutoff, 1.3066F, this.rate);
            }

            this.presence[c].peak(2600.0F, 1.1F, presenceDb, this.rate);
         }

         int f1 = Math.min(frames, f0 + 32);

         for (int f = f0; f < f1; f++) {
            for (int c = 0; c < this.channels; c++) {
               int at = start + (f * this.channels + c) * 2;
               float s = pcm.getShort(at) / 32768.0F;
               if (this.strain > 0.002F) {
                  s = this.presence[c].run(s);
                  float driven = (float)Math.tanh(s * drive) * driveNorm;
                  s += (driven - s) * this.strain;
               }

               if (!open) {
                  s = this.lowB[c].run(this.lowA[c].run(s));
               } else {
                  this.lowA[c].reset();
                  this.lowB[c].reset();
               }

               pcm.putShort(at, (short)Math.max(-32768, Math.min(32767, Math.round(s * 32767.0F))));
            }
         }
      }
   }

   public void close() throws IOException {
      this.source.close();
   }

   private static final class Biquad {
      private float b0 = 1.0F;
      private float b1;
      private float b2;
      private float a1;
      private float a2;
      private float x1;
      private float x2;
      private float y1;
      private float y2;

      void lowPass(float hz, float q, float rate) {
         double w = (Math.PI * 2) * Math.min(hz, rate * 0.45F) / rate;
         double alpha = Math.sin(w) / (2.0 * q);
         double cos = Math.cos(w);
         double a0 = 1.0 + alpha;
         this.b0 = (float)((1.0 - cos) / 2.0 / a0);
         this.b1 = (float)((1.0 - cos) / a0);
         this.b2 = this.b0;
         this.a1 = (float)(-2.0 * cos / a0);
         this.a2 = (float)((1.0 - alpha) / a0);
      }

      void peak(float hz, float q, float gainDb, float rate) {
         double a = Math.pow(10.0, gainDb / 40.0);
         double w = (Math.PI * 2) * Math.min(hz, rate * 0.45F) / rate;
         double alpha = Math.sin(w) / (2.0 * q);
         double cos = Math.cos(w);
         double a0 = 1.0 + alpha / a;
         this.b0 = (float)((1.0 + alpha * a) / a0);
         this.b1 = (float)(-2.0 * cos / a0);
         this.b2 = (float)((1.0 - alpha * a) / a0);
         this.a1 = (float)(-2.0 * cos / a0);
         this.a2 = (float)((1.0 - alpha / a) / a0);
      }

      float run(float x) {
         float y = this.b0 * x + this.b1 * this.x1 + this.b2 * this.x2 - this.a1 * this.y1 - this.a2 * this.y2;
         this.x2 = this.x1;
         this.x1 = x;
         this.y2 = this.y1;
         this.y1 = Math.abs(y) < 1.0E-20F ? 0.0F : y;
         return this.y1;
      }

      void reset() {
         this.x1 = this.x2 = this.y1 = this.y2 = 0.0F;
      }
   }
}
