package ivf.forge.client.audio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioFileFormat.Type;
import net.minecraft.Util;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.SOFTLoopback;

public final class GameAudioCapture {
   public static final int RATE = 48000;
   private static long device;
   private static long previous;
   private static ByteArrayOutputStream pcm;
   private static Path output;
   private static double seconds;
   private static volatile String failure;
   private static volatile boolean recording;
   public static volatile LongSupplier clock = Util::getNanos;
   private static CompletableFuture<Void> fence = CompletableFuture.completedFuture(null);

   private GameAudioCapture() {
   }

   public static long open() {
      device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer)null);
      if (device == 0L) {
         throw new IllegalStateException("OpenAL loopback capture unavailable");
      } else {
         return device;
      }
   }

   public static long context(long value) {
      return ALC10.alcCreateContext(value, new int[]{4103, 48000, 6544, 5377, 6545, 5122, 6546, 1, 0});
   }

   public static void begin(Path file) {
      fence.join();
      output = file;
      previous = 0L;
      seconds = 0.0;
      pcm = new ByteArrayOutputStream();
      recording = true;
   }

   public static void frame(Executor executor) {
      long now = clock.getAsLong();
      boolean capture = recording;
      fence = CompletableFuture.runAsync(() -> pump(now, capture), executor);
   }

   private static void pump(long now, boolean capture) {
      try {
         int frames = previous == 0L ? 0 : (int)Math.max(0L, Math.min(96000L, Math.round((now - previous) * 48000L / 1.0E9)));
         previous = now;
         if (frames == 0 || device == 0L) {
            return;
         }

         short[] data = new short[frames * 2];
         SOFTLoopback.alcRenderSamplesSOFT(device, data, frames);
         if (ALC10.alcGetError(device) != 0 || AL10.alGetError() != 0) {
            throw new IllegalStateException("Native mixer capture error");
         }

         if (capture) {
            ByteBuffer bytes = ByteBuffer.allocate(data.length * 2).order(ByteOrder.LITTLE_ENDIAN);

            for (short sample : data) {
               bytes.putShort(sample);
            }

            pcm.writeBytes(bytes.array());
            seconds += frames / 48000.0;
         }
      } catch (Throwable var10) {
         failure = var10.toString();
      }
   }

   public static double end() throws IOException {
      recording = false;
      fence.join();
      if (failure != null) {
         throw new IllegalStateException(failure);
      } else {
         byte[] data = pcm.toByteArray();

         try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(data), new AudioFormat(48000.0F, 16, 2, true, false), data.length / 4)) {
            AudioSystem.write(stream, Type.WAVE, output.toFile());
         }

         return seconds;
      }
   }

   public static String failure() {
      return failure;
   }
}
