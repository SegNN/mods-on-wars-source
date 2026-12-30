package ivf.forge.client.film;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

final class FilmCapture implements AutoCloseable {
   final int width;
   final int height;
   private final ByteBuffer pixels;
   private final Process ffmpeg;
   private final WritableByteChannel pipe;
   private int frames;

   FilmCapture(String ffmpegPath, RenderTarget target, int fps, int crf, Path video, Path log) throws IOException {
      this.width = target.width;
      this.height = target.height;
      this.pixels = MemoryUtil.memAlloc(this.width * this.height * 4);
      List<String> command = List.of(
         ffmpegPath,
         "-hide_banner",
         "-loglevel",
         "warning",
         "-y",
         "-f",
         "rawvideo",
         "-pix_fmt",
         "rgba",
         "-video_size",
         this.width + "x" + this.height,
         "-framerate",
         fps + "",
         "-i",
         "pipe:0",
         "-vf",
         "vflip,crop=trunc(iw/2)*2:trunc(ih/2)*2",
         "-c:v",
         "libx264",
         "-preset",
         "fast",
         "-crf",
         crf + "",
         "-pix_fmt",
         "yuv420p",
         "-movflags",
         "+faststart",
         video.toString()
      );
      this.ffmpeg = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
      this.pipe = Channels.newChannel(this.ffmpeg.getOutputStream());
   }

   void frame(RenderTarget target) throws IOException {
      if (target.width == this.width && target.height == this.height) {
         int old = GL11.glGetInteger(36010);
         GL30.glBindFramebuffer(36008, target.frameBufferId);
         GL11.glReadBuffer(36064);
         GL11.glPixelStorei(3333, 1);
         this.pixels.clear();
         GL11.glReadPixels(0, 0, this.width, this.height, 6408, 5121, this.pixels);
         GL30.glBindFramebuffer(36008, old);
         this.pixels.position(0).limit(this.width * this.height * 4);

         while (this.pixels.hasRemaining()) {
            this.pipe.write(this.pixels);
         }

         this.frames++;
      } else {
         throw new IOException("the framebuffer changed its size during a take: " + target.width + "x" + target.height);
      }
   }

   int frames() {
      return this.frames;
   }

   @Override
   public void close() throws IOException {
      try {
         this.pipe.close();
         if (!this.ffmpeg.waitFor(180L, TimeUnit.SECONDS)) {
            this.ffmpeg.destroyForcibly();
            throw new IOException("ffmpeg did not finish");
         }

         if (this.ffmpeg.exitValue() != 0) {
            throw new IOException("ffmpeg exit " + this.ffmpeg.exitValue());
         }
      } catch (InterruptedException var5) {
         Thread.currentThread().interrupt();
         throw new IOException(var5);
      } finally {
         MemoryUtil.memFree(this.pixels);
      }
   }
}
