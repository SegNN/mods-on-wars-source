package ivf.forge.client.audio;

import ivf.humvee.Su25Audio;
import ivf.humvee.VehicleAcoustics;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioFileFormat.Type;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.libc.LibCStdlib;

public final class AudioLoopbackProbe {
   private static final int RATE = 48000;

   private AudioLoopbackProbe() {
   }

   public static void main(String[] args) throws Exception {
      Path assets = Path.of(args[0]);
      Path output = Path.of(args[1]);
      Files.createDirectories(output);
      IntBuffer channels = BufferUtils.createIntBuffer(1);
      IntBuffer rate = BufferUtils.createIntBuffer(1);
      ShortBuffer pcm = STBVorbis.stb_vorbis_decode_filename(assets.resolve("sounds/weapons/m2.ogg").toString(), channels, rate);
      if (pcm != null && channels.get(0) == 1) {
         ArrayList<String> report = new ArrayList<>();

         try {
            long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer)null);
            if (device == 0L) {
               throw new IllegalStateException("OpenAL Soft loopback unavailable");
            }

            ALCCapabilities caps = ALC.createCapabilities(device);
            if (!caps.ALC_EXT_EFX) {
               throw new IllegalStateException("EFX unavailable");
            }

            int[] attributes = new int[]{4103, 48000, 6544, 5377, 6545, 5122, 0};
            long context = ALC10.alcCreateContext(device, attributes);
            ALC10.alcMakeContextCurrent(context);
            AL.createCapabilities(caps);

            try {
               AL10.alDistanceModel(0);
               AL10.alListener3f(4100, 0.0F, 0.0F, 0.0F);
               AL10.alListenerfv(4111, new float[]{0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F});
               int buffer = AL10.alGenBuffers();
               AL10.alBufferData(buffer, 4353, pcm, rate.get(0));

               try {
                  short[] left = render(device, buffer, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 4.0);
                  short[] right = render(device, buffer, -40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 4.0);
                  double leftRatio = rms(left, 0) / Math.max(1.0, rms(left, 1));
                  double rightRatio = rms(right, 1) / Math.max(1.0, rms(right, 0));
                  if (leftRatio < 2.0 || rightRatio < 2.0) {
                     throw new IllegalStateException("Stereo pan failed: " + leftRatio + " / " + rightRatio);
                  }

                  AL10.alListenerfv(4111, new float[]{0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F});
                  short[] turned = render(device, buffer, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 4.0);
                  double turnRatio = rms(turned, 1) / Math.max(1.0, rms(turned, 0));
                  if (turnRatio < 2.0) {
                     throw new IllegalStateException("Listener rotation failed " + turnRatio);
                  }

                  AL10.alListenerfv(4111, new float[]{0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F});
                  report.add("PASS mono M2: left/right channel RMS ratios=" + leftRatio + " / " + rightRatio + "; turn 180 degrees=" + turnRatio);
                  ByteArrayOutputStream demo = new ByteArrayOutputStream();

                  for (double distance : new double[]{40.0, 343.0, 800.0}) {
                     double delay = VehicleAcoustics.delay(distance);
                     double gain = VehicleAcoustics.Kind.M2.gain(distance);
                     double high = VehicleAcoustics.Kind.M2.highFrequencyGain(distance);
                     short[] rendered = render(device, buffer, 0.0F, 0.0F, (float)distance, (float)gain, (float)high, 4.0);
                     demo.write(new byte[(int)Math.round(delay * 48000.0) * 4]);
                     demo.write(bytes(rendered));
                     demo.write(new byte[96000]);
                     write(output.resolve("m2-" + (int)distance + "m.wav"), rendered);
                     report.add(
                        String.format(
                           Locale.ROOT,
                           "M2 distance=%.0f m delay=%.6f s gain=%.6f highFrequencyGain=%.6f RMS=%.3f",
                           distance,
                           delay,
                           gain,
                           high,
                           rms(rendered, 0)
                        )
                     );
                  }

                  write(output.resolve("spatial-audio-demo.wav"), demo.toByteArray());
                  write(output.resolve("pan-left.wav"), left);
                  write(output.resolve("pan-right.wav"), right);
                  write(output.resolve("pan-turned.wav"), turned);
               } finally {
                  AL10.alDeleteBuffers(buffer);
               }

               jet(device, assets, output, report);
               double var51 = tone(device, 200, 1.0F);
               double var52 = tone(device, 200, (float)VehicleAcoustics.Kind.M2.highFrequencyGain(800.0));
               double var53 = tone(device, 8000, 1.0F);
               double var54 = tone(device, 8000, (float)VehicleAcoustics.Kind.M2.highFrequencyGain(800.0));
               double lowRatio = var52 / var51;
               double var55 = var54 / var53;
               if (lowRatio < 0.75 || var55 > lowRatio * 0.35) {
                  throw new IllegalStateException("Low-pass failed: " + lowRatio + " / " + var55);
               }

               report.add("PASS real EFX filter: 200 Hz retention=" + lowRatio + "; 8 kHz retention=" + var55);
               if (AL10.alGetError() != 0) {
                  throw new IllegalStateException("OpenAL error");
               }
            } finally {
               ALC10.alcMakeContextCurrent(0L);
               ALC10.alcDestroyContext(context);
               ALC10.alcCloseDevice(device);
            }
         } finally {
            LibCStdlib.free(pcm);
         }

         Files.write(output.resolve("loopback-results.txt"), report);
         report.forEach(System.out::println);
      } else {
         throw new IllegalStateException("M2 must be original mono audio");
      }
   }

   private static void jet(long device, Path assets, Path output, List<String> report) throws IOException {
      for (Su25Audio.Layer layer : Su25Audio.Layer.values()) {
         IntBuffer channels = BufferUtils.createIntBuffer(1);
         IntBuffer rate = BufferUtils.createIntBuffer(1);
         Path file = assets.resolve("sounds/" + layer.sound().replace('.', '/') + ".ogg");
         ShortBuffer pcm = STBVorbis.stb_vorbis_decode_filename(file.toString(), channels, rate);
         if (pcm == null) {
            throw new IllegalStateException("Missing Su-25 audio: " + file);
         }

         try {
            if (channels.get(0) != 1) {
               throw new IllegalStateException("Su-25 spatial layer must be mono: " + layer);
            }

            if (layer == Su25Audio.Layer.ROAR) {
               int buffer = AL10.alGenBuffers();

               try {
                  AL10.alBufferData(buffer, 4353, pcm, rate.get(0));
                  short[] left = render(device, buffer, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0);
                  short[] right = render(device, buffer, -40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0);
                  double l = rms(left, 0) / Math.max(1.0, rms(left, 1));
                  double r = rms(right, 1) / Math.max(1.0, rms(right, 0));
                  AL10.alListenerfv(4111, new float[]{0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F});
                  short[] turned = render(device, buffer, 40.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0);
                  double turn = rms(turned, 1) / Math.max(1.0, rms(turned, 0));
                  AL10.alListenerfv(4111, new float[]{0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F});
                  if (!(l < 2.0) && !(r < 2.0) && !(turn < 2.0)) {
                     short[] near = render(device, buffer, 0.0F, 0.0F, 20.0F, (float)layer.gain(1.0, 20.0, 0.0), 1.0F, 1.0);
                     short[] far = render(device, buffer, 0.0F, 0.0F, 250.0F, (float)layer.gain(1.0, 250.0, 0.0), 1.0F, 1.0);
                     short[] outside = render(device, buffer, 0.0F, 0.0F, 500.0F, (float)layer.gain(1.0, 500.0, 0.0), 1.0F, 1.0);
                     short[] idle = render(device, buffer, 0.0F, 0.0F, 200.0F, (float)layer.gain(0.33, 200.0, 0.0), 1.0F, 1.0);
                     if (rms(near, 0) > 6.0 * rms(far, 0) && rms(far, 0) > 0.0 && rms(outside, 0) < 1.0 && rms(idle, 0) < 1.0) {
                        write(output.resolve("su25-left.wav"), left);
                        write(output.resolve("su25-right.wav"), right);
                        write(output.resolve("su25-20m.wav"), near);
                        write(output.resolve("su25-250m.wav"), far);
                        write(output.resolve("su25-500m.wav"), outside);
                        report.add(
                           "PASS Su-25 real engine: left/right RMS ratios="
                              + l
                              + " / "
                              + r
                              + "; turn 180="
                              + turn
                              + "; RMS 20/250/500m="
                              + rms(near, 0)
                              + " / "
                              + rms(far, 0)
                              + " / "
                              + rms(outside, 0)
                              + "; idle 200m="
                              + rms(idle, 0)
                        );
                        continue;
                     }

                     throw new IllegalStateException(
                        "Su-25 near/far/cutoff RMS=" + rms(near, 0) + " / " + rms(far, 0) + " / " + rms(outside, 0) + " / " + rms(idle, 0)
                     );
                  }

                  throw new IllegalStateException("Su-25 world-space pan/rotation failed: " + l + " / " + r + " / " + turn);
               } finally {
                  AL10.alDeleteBuffers(buffer);
               }
            }
         } finally {
            LibCStdlib.free(pcm);
         }
      }

      report.add("PASS all eight Su-25 engine/airflow recordings decode as mono for positional playback");
   }

   private static short[] render(long device, int buffer, float x, float y, float z, float gain, float high, double seconds) {
      SOFTLoopback.alcRenderSamplesSOFT(device, new short[9600], 4800);
      int source = AL10.alGenSources();
      int filter = EXTEfx.alGenFilters();

      short[] var14;
      try {
         AL10.alSourcei(source, 4105, buffer);
         AL10.alSourcei(source, 514, 0);
         AL10.alSource3f(source, 4100, x, y, z);
         AL10.alSourcef(source, 4106, gain);
         EXTEfx.alFilteri(filter, 32769, 1);
         EXTEfx.alFilterf(filter, 1, 1.0F);
         EXTEfx.alFilterf(filter, 2, high);
         AL10.alSourcei(source, 131077, filter);
         AL10.alSourcePlay(source);
         int frames = (int)Math.round(48000.0 * seconds);
         short[] data = new short[frames * 2];
         SOFTLoopback.alcRenderSamplesSOFT(device, data, frames);
         var14 = data;
      } finally {
         AL10.alSourceStop(source);
         AL10.alSourcei(source, 131077, 0);
         AL10.alDeleteSources(source);
         EXTEfx.alDeleteFilters(filter);
         if (EXTEfx.alIsFilter(filter)) {
            throw new IllegalStateException("Filter leaked");
         }
      }

      return var14;
   }

   private static double tone(long device, int frequency, float high) {
      ShortBuffer pcm = BufferUtils.createShortBuffer(48000);

      for (int i = 0; i < 48000; i++) {
         pcm.put((short)(Math.sin(i * 2 * Math.PI * frequency / 48000.0) * 8000.0));
      }

      pcm.flip();
      int buffer = AL10.alGenBuffers();

      double var6;
      try {
         AL10.alBufferData(buffer, 4353, pcm, 48000);
         var6 = rms(render(device, buffer, 0.0F, 0.0F, 40.0F, 1.0F, high, 1.0), 0);
      } finally {
         AL10.alDeleteBuffers(buffer);
      }

      return var6;
   }

   private static double rms(short[] samples, int channel) {
      double sum = 0.0;

      for (int i = channel; i < samples.length; i += 2) {
         sum += (double)samples[i] * samples[i];
      }

      return Math.sqrt(sum / (samples.length / 2));
   }

   private static byte[] bytes(short[] data) {
      ByteBuffer bytes = ByteBuffer.allocate(data.length * 2).order(ByteOrder.LITTLE_ENDIAN);

      for (short value : data) {
         bytes.putShort(value);
      }

      return bytes.array();
   }

   private static void write(Path path, short[] data) throws IOException {
      write(path, bytes(data));
   }

   private static void write(Path path, byte[] data) throws IOException {
      try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(data), new AudioFormat(48000.0F, 16, 2, true, false), data.length / 4)) {
         AudioSystem.write(stream, Type.WAVE, path.toFile());
      }
   }
}
