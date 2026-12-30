package com.flpv.client.guitar;

import com.flpv.FLPV;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class Recording {
   private float[] out = new float[262144];
   private int size;
   private double step;
   private double phase;
   private double sum;
   private int count;
   private static final int[] KBPS = new int[]{0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320};
   private static final int[] KBPS2 = new int[]{0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160};
   private static final int[] HZ = new int[]{44100, 48000, 32000};

   private Recording() {
   }

   private void rate(int var1) throws IOException {
      if (var1 >= 4000 && var1 <= 384000) {
         this.step = 22050.0 / var1;
      } else {
         throw new IOException("странная частота записи");
      }
   }

   private boolean put(float var1) {
      this.sum += var1;
      this.count++;

      for (this.phase = this.phase + this.step; this.phase >= 1.0; this.count = 0) {
         this.phase--;
         if (this.size >= 6615000) {
            return false;
         }

         if (this.size == this.out.length) {
            this.out = Arrays.copyOf(this.out, this.size * 2);
         }

         this.out[this.size++] = this.count > 0 ? (float)(this.sum / this.count) : (this.size > 0 ? this.out[this.size - 1] : 0.0F);
         this.sum = 0.0;
      }

      return true;
   }

   static float[] read(byte[] var0, String var1) throws IOException {
      Recording var2 = new Recording();
      switch (var1) {
         case "wav":
            var2.wav(var0);
            break;
         case "ogg":
            var2.ogg(var0);
            break;
         case "mp3":
            var2.mp3(var0);
            break;
         default:
            throw new IOException("нужен mid, mp3, ogg или wav");
      }

      if (var2.size < 22050) {
         throw new IOException("в записи меньше секунды звука");
      } else {
         return Arrays.copyOf(var2.out, var2.size);
      }
   }

   private static int le(byte[] var0, int var1, int var2) {
      int var3 = 0;

      for (int var4 = 0; var4 < var2; var4++) {
         var3 |= (var0[var1 + var4] & 255) << 8 * var4;
      }

      return var3;
   }

   private void wav(byte[] var1) throws IOException {
      if (var1.length >= 44 && var1[0] == 82 && var1[1] == 73 && var1[2] == 70 && var1[3] == 70 && var1[8] == 87) {
         int var2 = 0;
         int var3 = 0;
         int var4 = 0;
         int var5 = 12;

         while (var5 + 8 <= var1.length) {
            int var6 = le(var1, var5 + 4, 4);
            int var7 = var5 + 8;
            boolean var8 = var1[var5] == 102 && var1[var5 + 1] == 109 && var1[var5 + 2] == 116;
            boolean var9 = var1[var5] == 100 && var1[var5 + 1] == 97 && var1[var5 + 2] == 116 && var1[var5 + 3] == 97;
            if (var8 && var7 + 16 <= var1.length) {
               var2 = le(var1, var7, 2);
               var3 = le(var1, var7 + 2, 2);
               this.rate(le(var1, var7 + 4, 4));
               var4 = le(var1, var7 + 14, 2);
               if (var2 == 65534 && var6 >= 26 && var7 + 26 <= var1.length) {
                  var2 = le(var1, var7 + 24, 2);
               }
            }

            if (var9) {
               int var10 = var4 / 8;
               int var11 = var10 * var3;
               int var12 = var6 >= 0 && (long)var7 + var6 <= var1.length ? var7 + var6 : var1.length;
               boolean var13 = var2 == 3 && var4 == 32;
               if (var3 >= 1 && var3 <= 8 && (var13 || var2 == 1 && var10 >= 1 && var10 <= 4)) {
                  for (int var14 = var7; var14 + var11 <= var12; var14 += var11) {
                     float var15 = 0.0F;

                     for (int var16 = 0; var16 < var3; var16++) {
                        int var17 = var14 + var16 * var10;
                        if (var13) {
                           var15 += Math.max(-1.0F, Math.min(1.0F, Float.intBitsToFloat(le(var1, var17, 4))));
                        } else if (var10 == 1) {
                           var15 += ((var1[var17] & 255) - 128) / 128.0F;
                        } else {
                           var15 += (le(var1, var17, var10) << 32 - var4) / 2.1474836E9F;
                        }
                     }

                     if (!this.put(var15 / var3)) {
                        return;
                     }
                  }

                  return;
               }

               throw new IOException("такой WAV не читается, нужен обычный PCM");
            }

            if (var6 < 0) {
               break;
            }

            var5 = var7 + var6 + (var6 & 1);
            if (var5 < var7) {
               break;
            }
         }

         throw new IOException("в WAV нет звука");
      } else {
         throw new IOException("это не файл WAV");
      }
   }

   private void ogg(byte[] var1) throws IOException {
      ByteBuffer var2 = MemoryUtil.memAlloc(var1.length);
      ShortBuffer var3 = null;
      long var4 = 0L;

      try {
         MemoryStack var6 = MemoryStack.stackPush();

         label146: {
            try {
               var2.put(var1).flip();
               IntBuffer var7 = var6.mallocInt(1);
               var4 = STBVorbis.stb_vorbis_open_memory(var2, var7, null);
               if (var4 == 0L) {
                  throw new IOException("такой OGG не читается, нужен Vorbis");
               }

               STBVorbisInfo var8 = STBVorbisInfo.malloc(var6);
               STBVorbis.stb_vorbis_get_info(var4, var8);
               int var9 = var8.channels();
               this.rate(var8.sample_rate());
               var3 = MemoryUtil.memAllocShort(4096 * var9);

               int var10;
               while ((var10 = STBVorbis.stb_vorbis_get_samples_short_interleaved(var4, var9, var3)) > 0) {
                  if (!this.shorts(var3, var10, var9)) {
                     break label146;
                  }
               }
            } catch (Throwable var16) {
               if (var6 != null) {
                  try {
                     var6.close();
                  } catch (Throwable var15) {
                     var16.addSuppressed(var15);
                  }
               }

               throw var16;
            }

            if (var6 != null) {
               var6.close();
            }

            return;
         }

         if (var6 != null) {
            var6.close();
         }
      } finally {
         if (var4 != 0L) {
            STBVorbis.stb_vorbis_close(var4);
         }

         if (var3 != null) {
            MemoryUtil.memFree(var3);
         }

         MemoryUtil.memFree(var2);
      }
   }

   private boolean shorts(ShortBuffer var1, int var2, int var3) {
      for (int var4 = 0; var4 < var2; var4++) {
         float var5 = 0.0F;

         for (int var6 = 0; var6 < var3; var6++) {
            var5 += var1.get(var4 * var3 + var6) / 32768.0F;
         }

         if (!this.put(var5 / var3)) {
            return false;
         }
      }

      return true;
   }

   private void mp3(byte[] var1) throws IOException {
      int var2 = var1.length > 10 && var1[0] == 73 && var1[1] == 68 && var1[2] == 51
         ? 10 + ((var1[6] & 127) << 21 | (var1[7] & 127) << 14 | (var1[8] & 127) << 7 | var1[9] & 127)
         : 0;
      int var3 = frames(var1, var2);
      if (var3 <= var2) {
         throw new IOException("это не файл MP3");
      } else {
         short[] var4;
         AudioFormat var5;
         try {
            VoicechatApi var6 = FLPVVoicechatPlugin.anyApi();
            Object var7 = Class.forName("de.maxhenkel.voicechat.api.VoicechatApi")
               .getMethod("createMp3Decoder", InputStream.class)
               .invoke(var6, new ByteArrayInputStream(var1, var2, var3 - var2));
            Class var8 = Class.forName("de.maxhenkel.voicechat.api.mp3.Mp3Decoder");
            var4 = (short[])var8.getMethod("decode").invoke(var7);
            var5 = (AudioFormat)var8.getMethod("getAudioFormat").invoke(var7);
         } catch (Throwable var9) {
            FLPV.LOGGER.info("[Guitar] no mp3 decoder: {}", var9.toString());
            throw new IOException("mp3 здесь не открывается, сохраните запись как ogg или wav");
         }

         if (var4 != null && var5 != null && var4.length != 0) {
            this.rate((int)var5.getSampleRate());
            this.shorts(ShortBuffer.wrap(var4), var4.length / var5.getChannels(), var5.getChannels());
         } else {
            throw new IOException("в MP3 нет звука");
         }
      }
   }

   private static int frames(byte[] var0, int var1) {
      double var2 = 0.0;
      int var4 = 0;

      while (var1 + 4 <= var0.length && var2 < 301.0) {
         int var5 = (var0[var1] & 255) << 24 | (var0[var1 + 1] & 255) << 16 | (var0[var1 + 2] & 255) << 8 | var0[var1 + 3] & 255;
         int var6 = var5 >> 19 & 3;
         int var7 = var5 >> 12 & 15;
         int var8 = var5 >> 10 & 3;
         if (var5 >>> 21 == 2047 && var6 != 1 && (var5 >> 17 & 3) == 1 && var7 != 0 && var7 != 15 && var8 != 3) {
            int var9 = HZ[var8] >> (var6 == 3 ? 0 : (var6 == 2 ? 1 : 2));
            int var10 = var6 == 3 ? 1152 : 576;
            var1 += var10 / 8 * (var6 == 3 ? KBPS : KBPS2)[var7] * 1000 / var9 + (var5 >> 9 & 1);
            var2 += (double)var10 / var9;
            var4 = Math.min(var1, var0.length);
         } else {
            var1++;
         }
      }

      return var4;
   }
}
