package com.flpv.compat.voicechat;

import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoderMode;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RadioVoiceFx {
   private static final boolean ENABLED = !"false".equalsIgnoreCase(System.getProperty("flpv.radioFx"));
   private static final float HISS = 0.007F;
   private static final float CRACKLE = 0.06F;
   private static final float BURST = 0.14F;
   private static final double CRACKLE_RATE = 2.0E-4;
   private static final int BURST_RAMP = 240;
   private static final float LIMIT_KNEE = 0.6F;
   private static final float LIMIT_ROOM = 0.35F;
   private static final int HEAD_FRAMES = 3;
   private static final int TAIL_FRAMES = 3;
   private static final int FRAME = 960;
   private static final long GAP_MS = 400L;
   private static final float A_HP = 0.0448F;
   private static final float A_LP = 0.343F;
   private static final float A_NOISE = 0.22F;
   private static final Map<UUID, RadioVoiceFx.State> STATES = new ConcurrentHashMap<>();

   private RadioVoiceFx() {
   }

   private static RadioVoiceFx.State state(VoicechatServerApi var0, UUID var1) {
      RadioVoiceFx.State var2 = STATES.get(var1);
      if (var2 != null && !var2.dec.isClosed() && !var2.enc.isClosed()) {
         return var2;
      } else {
         var2 = new RadioVoiceFx.State(var0.createDecoder(), var0.createEncoder(OpusEncoderMode.VOIP));
         STATES.put(var1, var2);
         return var2;
      }
   }

   public static byte[][] process(VoicechatServerApi var0, UUID var1, byte[] var2) {
      if (ENABLED && var0 != null && var1 != null && var2 != null && var2.length != 0) {
         try {
            RadioVoiceFx.State var3 = state(var0, var1);
            synchronized (var3) {
               long var5 = System.currentTimeMillis();
               boolean var7 = var5 - var3.lastPacketMs > 400L;
               var3.lastPacketMs = var5;
               short[] var8 = var3.dec.decode(var2);
               if (var8 != null && var8.length != 0) {
                  if (var7) {
                     var3.dec.resetState();
                  }

                  filter(var3, var8);
                  if (!var7) {
                     return new byte[][]{var3.enc.encode(var8)};
                  } else {
                     byte[][] var9 = new byte[4][];

                     for (int var10 = 0; var10 < 3; var10++) {
                        var9[var10] = var3.enc.encode(burst(var3, var10, 3));
                     }

                     var9[3] = var3.enc.encode(var8);
                     return var9;
                  }
               } else {
                  return new byte[][]{var2};
               }
            }
         } catch (Throwable var13) {
            return new byte[][]{var2};
         }
      } else {
         return new byte[][]{var2};
      }
   }

   public static byte[][] tail(UUID var0) {
      RadioVoiceFx.State var1 = STATES.get(var0);
      if (ENABLED && var1 != null && !var1.enc.isClosed()) {
         try {
            synchronized (var1) {
               if (System.currentTimeMillis() - var1.lastPacketMs > 1500L) {
                  return null;
               } else {
                  var1.lastPacketMs = 0L;
                  byte[][] var3 = new byte[3][];

                  for (int var4 = 0; var4 < 3; var4++) {
                     var3[var4] = var1.enc.encode(burst(var1, var4, 3));
                  }

                  return var3;
               }
            }
         } catch (Throwable var7) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void forget(UUID var0) {
      RadioVoiceFx.State var1 = STATES.remove(var0);
      if (var1 != null) {
         synchronized (var1) {
            try {
               var1.dec.close();
               var1.enc.close();
            } catch (Throwable var5) {
            }
         }
      }
   }

   private static short[] burst(RadioVoiceFx.State var0, int var1, int var2) {
      short[] var3 = new short[960];
      int var4 = var2 * 960;

      for (int var5 = 0; var5 < 960; var5++) {
         int var6 = var1 * 960 + var5;
         float var7 = Math.min(1.0F, var6 / 240.0F) * (1.0F - (float)var6 / var4);
         var0.noiseLp = var0.noiseLp + 0.22F * (var0.white() - var0.noiseLp);
         var3[var5] = clip(var0.noiseLp * 0.14F * var7 * 2.2F);
      }

      return var3;
   }

   private static float limit(float var0) {
      float var1 = Math.abs(var0);
      if (var1 <= 0.6F) {
         return var0;
      } else {
         float var2 = 0.6F + 0.35F * (float)Math.tanh((var1 - 0.6F) / 0.35F);
         return var0 < 0.0F ? -var2 : var2;
      }
   }

   private static void filter(RadioVoiceFx.State var0, short[] var1) {
      double var2 = 0.0;

      for (short var7 : var1) {
         var2 += (double)var7 * var7;
      }

      float var8 = Math.sqrt(var2 / var1.length) / 32768.0 < 0.003 ? 0.35F : 1.0F;

      for (int var9 = 0; var9 < var1.length; var9++) {
         float var10 = var1[var9] / 32768.0F;
         var0.hp = var0.hp + 0.0448F * (var10 - var0.hp);
         float var11 = var10 - var0.hp;
         var0.lp1 = var0.lp1 + 0.343F * (var11 - var0.lp1);
         var0.lp2 = var0.lp2 + 0.343F * (var0.lp1 - var0.lp2);
         var11 = var0.lp2;
         if (var0.holdLeft-- <= 0) {
            var0.holdLeft = 2;
            var0.last = var11;
         }

         var11 = var0.last * 1.7F;
         var11 /= 1.0F + Math.abs(var11);
         var0.crk *= 0.97F;
         if (Math.abs(var0.white()) < 2.0E-4) {
            var0.crk = var0.crk + var0.white() * 0.06F;
         }

         var0.lp3 = var0.lp3 + 0.343F * (var11 + var0.crk - var0.lp3);
         var11 = var0.lp3;
         var0.hissGain = var0.hissGain + 3.0E-4F * (var8 - var0.hissGain);
         var0.noiseLp = var0.noiseLp + 0.22F * (var0.white() - var0.noiseLp);
         var11 += var0.noiseLp * 0.007F * 3.2F * var0.hissGain;
         var1[var9] = clip(limit(var11));
      }
   }

   private static short clip(float var0) {
      int var1 = Math.round(var0 * 32767.0F);
      return (short)Math.max(-32768, Math.min(32767, var1));
   }

   private static final class State {
      final OpusDecoder dec;
      final OpusEncoder enc;
      float hp;
      float lp1;
      float lp2;
      float lp3;
      float noiseLp;
      float last;
      float crk;
      float hissGain = 1.0F;
      int holdLeft;
      int seed = 625341585 ^ (int)System.nanoTime();
      long lastPacketMs;

      State(OpusDecoder var1, OpusEncoder var2) {
         this.dec = var1;
         this.enc = var2;
      }

      float white() {
         this.seed = this.seed ^ this.seed << 13;
         this.seed = this.seed ^ this.seed >>> 17;
         this.seed = this.seed ^ this.seed << 5;
         return this.seed * 4.656613E-10F;
      }
   }
}
