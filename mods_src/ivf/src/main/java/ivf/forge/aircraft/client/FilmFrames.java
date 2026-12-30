package ivf.forge.aircraft.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

final class FilmFrames implements AutoCloseable {
   private static final int WIDTH = 1920;
   private static final int HEIGHT = 1080;
   private static final int BYTES = 8294400;
   private final int[] buffers = new int[3];
   private final double[] times = new double[3];
   private final boolean[] pending = new boolean[3];
   private int next;
   private int frames;
   private final ExecutorService writer = Executors.newFixedThreadPool(4);
   private final Semaphore slots = new Semaphore(6);
   private volatile IOException failure;
   private final List<String> log = new ArrayList<>(List.of("frame,seconds"));
   private final Path output;

   FilmFrames(Path output) throws IOException {
      this.output = output;
      STBImageWrite.stbi_flip_vertically_on_write(true);

      for (int i = 0; i < 3; i++) {
         this.buffers[i] = GL15.glGenBuffers();
         GL15.glBindBuffer(35051, this.buffers[i]);
         GL15.glBufferData(35051, 8294400L, 35041);
      }

      GL15.glBindBuffer(35051, 0);
   }

   void capture(RenderTarget target, double time) throws IOException {
      if (this.failure != null) {
         throw this.failure;
      } else {
         int old = GL11.glGetInteger(36010);
         GL30.glBindFramebuffer(36008, target.frameBufferId);
         GL11.glReadBuffer(36064);
         GL15.glBindBuffer(35051, this.buffers[this.next]);
         GL11.glReadPixels(0, 0, 1920, 1080, 6408, 5121, 0L);
         this.times[this.next] = time;
         this.pending[this.next] = true;
         GL30.glBindFramebuffer(36008, old);
         int ready = (this.next + 1) % 3;
         if (this.pending[ready]) {
            this.drain(ready);
         }

         this.next = ready;
         GL15.glBindBuffer(35051, 0);
      }
   }

   private void drain(int index) throws IOException {
      try {
         this.slots.acquire();
      } catch (InterruptedException var5) {
         Thread.currentThread().interrupt();
         throw new IOException(var5);
      }

      GL15.glBindBuffer(35051, this.buffers[index]);
      ByteBuffer mapped = GL30.glMapBufferRange(35051, 0L, 8294400L, 1);
      if (mapped == null) {
         throw new IOException("PBO map failed");
      } else {
         ByteBuffer bytes = MemoryUtil.memAlloc(8294400);
         bytes.put(mapped).flip();
         GL15.glUnmapBuffer(35051);
         this.pending[index] = false;
         int frame = this.frames++;
         this.log.add(String.format(Locale.ROOT, "%d,%.6f", frame, this.times[index]));
         this.writer
            .submit(
               () -> {
                  try {
                     if (!STBImageWrite.stbi_write_jpg(
                        this.output.resolve(String.format(Locale.ROOT, "frame-%05d.jpg", frame)).toString(), 1920, 1080, 4, bytes, 95
                     )) {
                        this.failure = new IOException("Native JPEG write failed");
                     }
                  } finally {
                     MemoryUtil.memFree(bytes);
                     this.slots.release();
                  }
               }
            );
      }
   }

   int frames() {
      return this.frames;
   }

   @Override
   public void close() throws IOException {
      for (int i = 0; i < 3; i++) {
         int j = (this.next + i) % 3;
         if (this.pending[j]) {
            this.drain(j);
         }
      }

      GL15.glBindBuffer(35051, 0);

      for (int id : this.buffers) {
         GL15.glDeleteBuffers(id);
      }

      this.writer.shutdown();

      try {
         if (!this.writer.awaitTermination(60L, TimeUnit.SECONDS)) {
            throw new IOException("encoder writer timeout");
         }
      } catch (InterruptedException var5) {
         Thread.currentThread().interrupt();
         throw new IOException(var5);
      }

      STBImageWrite.stbi_flip_vertically_on_write(false);
      if (this.failure != null) {
         throw this.failure;
      } else {
         Files.write(this.output.resolve("frames.csv"), this.log);
      }
   }
}
