package ivf.forge.client.radio;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisComment;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;

public final class RadioStream implements Runnable {
   public static final int MAX_FILE = 31457280;
   public static final int MAX_REDIRECTS = 5;
   public static final int CONNECT_TIMEOUT = 8000;
   public static final int READ_TIMEOUT = 15000;
   public final ArrayBlockingQueue<RadioStream.Chunk> queue = new ArrayBlockingQueue<>(32);
   private final String url;
   private long skipFrames = -1L;
   private long skipMs;
   private volatile boolean stopped;
   private volatile boolean finished;
   private volatile String error;
   private volatile String title;
   private volatile InputStream open;
   private Thread thread;
   private final RadioStream.Push push;
   private short[] chunk;
   private int filled;
   private int chunkRate;
   private long emitted;
   private static final String JL = "minecrafttransportsimulator.shadow.javazoom.jl.decoder.";
   private static Constructor<?> bitstreamNew;
   private static Constructor<?> decoderNew;
   private static Method readFrame;
   private static Method decodeFrame;
   private static Method closeFrame;
   private static Method getBuffer;
   private static Method getBufferLength;
   private static Method getChannels;
   private static Method getRate;
   private static boolean mp3Checked;
   private static boolean mp3;

   public RadioStream(String url, long skipMs) {
      this.url = url;
      this.skipMs = Math.max(0L, skipMs);
      this.push = null;
   }

   public RadioStream(RadioStream.Push push) {
      this.url = null;
      this.push = push;
      this.skipFrames = 0L;
   }

   public void start() {
      this.thread = new Thread(this, "IVF radio");
      this.thread.setDaemon(true);
      this.thread.setPriority(4);
      this.thread.start();
   }

   public void stop() {
      this.stopped = true;
      if (this.push != null) {
         this.push.close();
      }

      InputStream in = this.open;
      if (in != null) {
         Thread closer = new Thread(() -> {
            try {
               in.close();
            } catch (RuntimeException | IOException var2x) {
            }
         }, "IVF radio close");
         closer.setDaemon(true);
         closer.start();
      }

      if (this.thread != null) {
         this.thread.interrupt();
      }

      this.queue.clear();
   }

   public String error() {
      return this.error;
   }

   public String title() {
      return this.title;
   }

   public boolean finished() {
      return this.finished;
   }

   @Override
   public void run() {
      int failures = 0;
      if (this.push != null) {
         try {
            while (!this.stopped && !this.push.closed) {
               this.decodeOgg(this.push);
            }
         } catch (InterruptedException var21) {
         } catch (RuntimeException | IOException var22) {
            if (!this.stopped) {
               this.error = "radio.ivf.error.format";
            }
         } finally {
            this.finished = true;
         }
      } else {
         try {
            for (; !this.stopped; Thread.sleep(Math.min(8000L, 1000L * failures + 500L))) {
               try {
                  if (this.play()) {
                     return;
                  }

                  failures = 0;
               } catch (InterruptedException var24) {
                  return;
               } catch (RadioStream.RadioException var25) {
                  if (!this.stopped) {
                     this.error = var25.getMessage();
                  }

                  return;
               } catch (RuntimeException | IOException var26) {
                  if (this.stopped) {
                     return;
                  }

                  if (++failures >= 5) {
                     this.error = var26 instanceof SocketTimeoutException
                        ? "radio.ivf.error.timeout"
                        : (var26 instanceof UnknownHostException ? "radio.ivf.error.host" : "radio.ivf.error.network");
                     return;
                  }
               }
            }
         } catch (InterruptedException var27) {
         } finally {
            this.finished = true;
         }
      }
   }

   private boolean play() throws IOException, InterruptedException {
      HttpURLConnection connection = this.connect();

      boolean var12;
      try {
         String type = String.valueOf(connection.getContentType()).toLowerCase(Locale.ROOT);
         int metaint = parseInt(connection.getHeaderField("icy-metaint"));
         long length = connection.getContentLengthLong();
         String name = connection.getHeaderField("icy-name");
         if (name != null && !name.isBlank() && this.title == null) {
            this.title = name.trim();
         }

         InputStream raw = new BufferedInputStream(connection.getInputStream(), 65536);
         this.open = raw;
         if (metaint > 0 || length <= 0L) {
            this.skipFrames = 0L;
            InputStream in = (InputStream)(metaint > 0 ? new RadioStream.IcyStream(raw, metaint) : raw);
            in = new BufferedInputStream(in, 16384);
            this.decode(format(type, in), in);
            return false;
         }

         if (length > 31457280L) {
            throw new RadioStream.RadioException("radio.ivf.error.too_big");
         }

         byte[] data = this.readAll(raw, (int)length);
         RadioStream.Format format = format(type, new ByteArrayInputStream(data));
         if (this.skipFrames < 0L) {
            this.skipFrames = 0L;
         }

         long played;
         do {
            played = this.decode(format, new ByteArrayInputStream(data));
         } while (!this.stopped && played > 0L);

         if (!this.stopped && played == 0L) {
            throw new RadioStream.RadioException("radio.ivf.error.format");
         }

         var12 = true;
      } finally {
         this.open = null;
         connection.disconnect();
      }

      return var12;
   }

   private HttpURLConnection connect() throws IOException {
      String address = this.url;

      for (int hop = 0; hop <= 5; hop++) {
         URL u;
         try {
            u = new URI(address).toURL();
         } catch (IllegalArgumentException | URISyntaxException var10) {
            throw new RadioStream.RadioException("radio.ivf.error.url");
         }

         String scheme = u.getProtocol().toLowerCase(Locale.ROOT);
         if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new RadioStream.RadioException("radio.ivf.error.url");
         }

         HttpURLConnection c = (HttpURLConnection)u.openConnection(Proxy.NO_PROXY);
         c.setInstanceFollowRedirects(false);
         c.setConnectTimeout(8000);
         c.setReadTimeout(15000);
         c.setRequestProperty("User-Agent", "IVF-Radio/1.0");
         c.setRequestProperty("Icy-MetaData", "1");
         c.setRequestProperty("Accept", "audio/*,*/*;q=0.5");
         int code = c.getResponseCode();
         if (code < 300 || code >= 400) {
            if (code != 200 && code != 206) {
               c.disconnect();
               throw new RadioStream.RadioException(code == 404 ? "radio.ivf.error.not_found" : "radio.ivf.error.http");
            }

            return c;
         }

         String next = c.getHeaderField("Location");
         c.disconnect();
         if (next == null) {
            throw new RadioStream.RadioException("radio.ivf.error.http");
         }

         try {
            address = u.toURI().resolve(next.trim()).toString();
         } catch (IllegalArgumentException | URISyntaxException var9) {
            throw new RadioStream.RadioException("radio.ivf.error.url");
         }
      }

      throw new RadioStream.RadioException("radio.ivf.error.http");
   }

   private static RadioStream.Format format(String type, InputStream in) throws IOException {
      in.mark(4);
      byte[] head = new byte[4];
      int n = in.readNBytes(head, 0, 4);
      in.reset();
      if (n >= 4 && head[0] == 79 && head[1] == 103 && head[2] == 103 && head[3] == 83) {
         return RadioStream.Format.OGG;
      } else if (type.contains("ogg") || type.contains("vorbis") || type.contains("opus")) {
         return RadioStream.Format.OGG;
      } else if (!type.contains("mpeg") && !type.contains("mp3")) {
         if ((n < 3 || head[0] != 73 || head[1] != 68 || head[2] != 51) && (n < 2 || (head[0] & 255) != 255 || (head[1] & 224) != 224)) {
            if (type.contains("text/html")) {
               throw new RadioStream.RadioException("radio.ivf.error.page");
            } else {
               throw new RadioStream.RadioException("radio.ivf.error.format");
            }
         } else {
            return RadioStream.Format.MP3;
         }
      } else {
         return RadioStream.Format.MP3;
      }
   }

   private long decode(RadioStream.Format format, InputStream in) throws IOException, InterruptedException {
      return format == RadioStream.Format.OGG ? this.decodeOgg(in) : this.decodeMp3(in);
   }

   private void put(float sample, int rate) throws InterruptedException {
      this.emitted++;
      if (this.skipFrames < 0L && this.skipMs > 0L) {
         this.skipFrames = this.skipMs * rate / 1000L;
      }

      if (this.skipFrames > 0L) {
         this.skipFrames--;
      } else {
         if (this.chunk == null || this.chunkRate != rate) {
            this.flush();
            this.chunkRate = rate;
            this.chunk = new short[Math.max(1024, rate / 4)];
            this.filled = 0;
         }

         this.chunk[this.filled++] = (short)Math.max(-32768, Math.min(32767, Math.round(sample * 32767.0F)));
         if (this.filled == this.chunk.length) {
            this.flush();
         }
      }
   }

   private void flush() throws InterruptedException {
      if (this.chunk != null && this.filled > 0) {
         RadioStream.Chunk c = new RadioStream.Chunk(this.chunk, this.filled, this.chunkRate);

         while (!this.stopped && !this.queue.offer(c, 200L, TimeUnit.MILLISECONDS)) {
         }

         this.chunk = new short[this.chunk.length];
         this.filled = 0;
      }

      if (this.stopped) {
         throw new InterruptedException();
      }
   }

   private long decodeOgg(InputStream in) throws IOException, InterruptedException {
      long start = this.emitted;
      int capacity = 65536;
      ByteBuffer buffer = MemoryUtil.memAlloc(capacity);
      PointerBuffer output = MemoryUtil.memAllocPointer(1);
      int[] used = new int[1];
      int[] error = new int[1];
      int[] channels = new int[1];
      int[] samples = new int[1];
      int have = 0;
      int rate = 44100;
      long handle = 0L;
      byte[] read = new byte[8192];
      boolean eof = false;
      float[][] planes = new float[0][];

      try {
         while (!this.stopped) {
            buffer.position(0).limit(have);
            if (handle == 0L) {
               handle = STBVorbis.stb_vorbis_open_pushdata(buffer, used, error, null);
               if (handle == 0L) {
                  if (error[0] != 1) {
                     int next = nextPage(buffer, have);
                     if (next < 0 && eof) {
                        break;
                     }

                     have = compact(buffer, have, next < 0 ? Math.max(0, have - 3) : next);
                     if (next < 0 && !eof) {
                        int r = this.fill(buffer, have, capacity, in, read);
                        if (r < 0) {
                           eof = true;
                        } else {
                           have = r;
                        }
                     }
                  } else {
                     if (eof) {
                        break;
                     }

                     if (have == capacity) {
                        if (capacity >= 1048576) {
                           throw new RadioStream.RadioException("radio.ivf.error.format");
                        }

                        capacity *= 2;
                        buffer = MemoryUtil.memRealloc(buffer, capacity);
                     }

                     int r = this.fill(buffer, have, capacity, in, read);
                     if (r < 0) {
                        eof = true;
                     } else {
                        have = r;
                     }
                  }
               } else {
                  have = compact(buffer, have, used[0]);
                  STBVorbisInfo info = STBVorbisInfo.malloc();

                  try {
                     STBVorbis.stb_vorbis_get_info(handle, info);
                     rate = info.sample_rate();
                  } catch (Throwable var30) {
                     if (info != null) {
                        try {
                           info.close();
                        } catch (Throwable var29) {
                           var30.addSuppressed(var29);
                        }
                     }

                     throw var30;
                  }

                  if (info != null) {
                     info.close();
                  }

                  String tagged = tags(handle);
                  if (tagged != null || this.push != null) {
                     this.title = tagged;
                  }
               }
            } else {
               int n = STBVorbis.stb_vorbis_decode_frame_pushdata(handle, buffer, channels, output, samples);
               if (n == 0 && samples[0] == 0) {
                  if (eof) {
                     break;
                  }

                  if (have == capacity) {
                     if (capacity >= 1048576) {
                        STBVorbis.stb_vorbis_close(handle);
                        handle = 0L;
                        have = 0;
                        continue;
                     }

                     capacity *= 2;
                     buffer = MemoryUtil.memRealloc(buffer, capacity);
                  }

                  int r = this.fill(buffer, have, capacity, in, read);
                  if (r < 0) {
                     eof = true;
                  } else {
                     have = r;
                  }
               } else {
                  have = compact(buffer, have, n);
                  int frames = samples[0];
                  int count = channels[0];
                  if (frames > 0 && count > 0) {
                     if (planes.length != count) {
                        planes = new float[count][];
                     }

                     long pointers = output.get(0);

                     for (int c = 0; c < count; c++) {
                        FloatBuffer plane = MemoryUtil.memFloatBuffer(MemoryUtil.memGetAddress(pointers + (long)c * Pointer.POINTER_SIZE), frames);
                        if (planes[c] == null || planes[c].length < frames) {
                           planes[c] = new float[frames];
                        }

                        plane.get(planes[c], 0, frames);
                     }

                     this.emitFrames(planes, frames, rate);
                  } else if (STBVorbis.stb_vorbis_get_error(handle) != 0 && STBVorbis.stb_vorbis_get_error(handle) != 1) {
                     STBVorbis.stb_vorbis_close(handle);
                     handle = 0L;
                  }
               }
            }
         }
      } finally {
         if (handle != 0L) {
            STBVorbis.stb_vorbis_close(handle);
         }

         MemoryUtil.memFree(buffer);
         MemoryUtil.memFree(output);
      }

      this.flush();
      return this.emitted - start;
   }

   private static String tags(long handle) {
      String artist = null;
      String name = null;

      try {
         STBVorbisComment comments;
         label100: {
            comments = STBVorbisComment.malloc();

            Object list;
            try {
               STBVorbis.stb_vorbis_get_comment(handle, comments);
               int count = Math.min(64, comments.comment_list_length());
               if (count > 0 && comments.comment_list() != null) {
                  PointerBuffer listx = comments.comment_list();
                  int i = 0;

                  while (true) {
                     if (i >= count) {
                        break label100;
                     }

                     long address = listx.get(i);
                     if (address != 0L) {
                        String entry = MemoryUtil.memUTF8Safe(address);
                        if (entry != null) {
                           int eq = entry.indexOf(61);
                           if (eq > 0) {
                              String key = entry.substring(0, eq).toUpperCase(Locale.ROOT);
                              String value = entry.substring(eq + 1).replaceAll("\\p{Cntrl}", "").trim();
                              if (!value.isEmpty()) {
                                 if (key.equals("TITLE") && name == null) {
                                    name = value;
                                 } else if (key.equals("ARTIST") && artist == null) {
                                    artist = value;
                                 }
                              }
                           }
                        }
                     }

                     i++;
                  }
               }

               list = null;
            } catch (Throwable var15) {
               if (comments != null) {
                  try {
                     comments.close();
                  } catch (Throwable var14) {
                     var15.addSuppressed(var14);
                  }
               }

               throw var15;
            }

            if (comments != null) {
               comments.close();
            }

            return (String)list;
         }

         if (comments != null) {
            comments.close();
         }
      } catch (RuntimeException var16) {
         return null;
      }

      if (name == null) {
         return null;
      } else {
         String text = artist == null ? name : artist + " – " + name;
         return text.length() > 200 ? text.substring(0, 200) : text;
      }
   }

   private void emitFrames(float[][] planes, int frames, int rate) throws InterruptedException {
      for (int i = 0; i < frames; i++) {
         float sum = 0.0F;

         for (float[] c : planes) {
            sum += c[i];
         }

         this.put(sum / planes.length, rate);
      }
   }

   private static int nextPage(ByteBuffer b, int have) {
      for (int i = 1; i + 3 < have; i++) {
         if (b.get(i) == 79 && b.get(i + 1) == 103 && b.get(i + 2) == 103 && b.get(i + 3) == 83) {
            return i;
         }
      }

      return -1;
   }

   private static int compact(ByteBuffer b, int have, int used) {
      if (used <= 0) {
         return have;
      } else {
         int rest = have - used;
         b.limit(Math.max(b.limit(), have));

         for (int i = 0; i < rest; i++) {
            b.put(i, b.get(used + i));
         }

         return rest;
      }
   }

   private int fill(ByteBuffer b, int have, int capacity, InputStream in, byte[] read) throws IOException {
      int n = in.read(read, 0, Math.min(read.length, capacity - have));
      if (n < 0) {
         return -1;
      } else {
         b.limit(capacity);

         for (int i = 0; i < n; i++) {
            b.put(have + i, read[i]);
         }

         return have + n;
      }
   }

   public static synchronized boolean mp3Available() {
      if (mp3Checked) {
         return mp3;
      } else {
         mp3Checked = true;

         try {
            ClassLoader loader = RadioStream.class.getClassLoader();
            Class<?> bitstream = Class.forName("minecrafttransportsimulator.shadow.javazoom.jl.decoder.Bitstream", true, loader);
            Class<?> decoder = Class.forName("minecrafttransportsimulator.shadow.javazoom.jl.decoder.Decoder", true, loader);
            Class<?> header = Class.forName("minecrafttransportsimulator.shadow.javazoom.jl.decoder.Header", true, loader);
            Class<?> samples = Class.forName("minecrafttransportsimulator.shadow.javazoom.jl.decoder.SampleBuffer", true, loader);
            bitstreamNew = bitstream.getConstructor(InputStream.class);
            decoderNew = decoder.getConstructor();
            readFrame = bitstream.getMethod("readFrame");
            closeFrame = bitstream.getMethod("closeFrame");
            decodeFrame = decoder.getMethod("decodeFrame", header, bitstream);
            getBuffer = samples.getMethod("getBuffer");
            getBufferLength = samples.getMethod("getBufferLength");
            getChannels = samples.getMethod("getChannelCount");
            getRate = samples.getMethod("getSampleFrequency");
            mp3 = true;
         } catch (LinkageError | ReflectiveOperationException var5) {
            mp3 = false;
         }

         return mp3;
      }
   }

   private long decodeMp3(InputStream in) throws IOException, InterruptedException {
      if (!mp3Available()) {
         throw new RadioStream.RadioException("radio.ivf.error.no_mp3");
      } else {
         long start = this.emitted;
         int bad = 0;

         try {
            Object bitstream = bitstreamNew.newInstance(in);
            Object decoder = decoderNew.newInstance();

            label121:
            while (true) {
               Object header;
               while (true) {
                  if (this.stopped) {
                     break label121;
                  }

                  try {
                     header = readFrame.invoke(bitstream);
                     break;
                  } catch (InvocationTargetException var22) {
                     if (this.stopped || var22.getCause() instanceof IOException || ++bad > 64) {
                        break label121;
                     }
                  }
               }

               if (header == null) {
                  break;
               }

               try {
                  Object out = decodeFrame.invoke(decoder, header, bitstream);
                  short[] pcm = (short[])getBuffer.invoke(out);
                  int length = (Integer)getBufferLength.invoke(out);
                  int count = Math.max(1, (Integer)getChannels.invoke(out));
                  int rate = (Integer)getRate.invoke(out);

                  for (int i = 0; i + count <= length; i += count) {
                     int sum = 0;

                     for (int c = 0; c < count; c++) {
                        sum += pcm[i + c];
                     }

                     this.put((float)sum / count / 32768.0F, rate);
                  }

                  bad = 0;
               } catch (InvocationTargetException var23) {
                  if (++bad > 64) {
                     break;
                  }
               } finally {
                  closeFrame.invoke(bitstream);
               }
            }
         } catch (InstantiationException | IllegalAccessException var25) {
            throw new RadioStream.RadioException("radio.ivf.error.no_mp3");
         } catch (InvocationTargetException var26) {
            throw new IOException(var26.getCause());
         }

         this.flush();
         return this.emitted - start;
      }
   }

   private static int parseInt(String s) {
      try {
         return s == null ? 0 : Integer.parseInt(s.trim());
      } catch (NumberFormatException var2) {
         return 0;
      }
   }

   private byte[] readAll(InputStream in, int length) throws IOException {
      byte[] data = new byte[length];
      int at = 0;

      while (at < length && !this.stopped) {
         int n = in.read(data, at, length - at);
         if (n < 0) {
            break;
         }

         at += n;
      }

      if (at < length) {
         byte[] cut = new byte[at];
         System.arraycopy(data, 0, cut, 0, at);
         return cut;
      } else {
         return data;
      }
   }

   public record Chunk(short[] pcm, int length, int rate) {
   }

   private static enum Format {
      OGG,
      MP3;
   }

   private final class IcyStream extends FilterInputStream {
      private final int metaint;
      private int left;

      IcyStream(InputStream in, int metaint) {
         super(in);
         this.metaint = metaint;
         this.left = metaint;
      }

      @Override
      public int read() throws IOException {
         byte[] one = new byte[1];
         int n = this.read(one, 0, 1);
         return n < 0 ? -1 : one[0] & 0xFF;
      }

      @Override
      public int read(byte[] b, int off, int len) throws IOException {
         if (this.left == 0) {
            this.meta();
            this.left = this.metaint;
         }

         int n = super.read(b, off, Math.min(len, this.left));
         if (n > 0) {
            this.left -= n;
         }

         return n;
      }

      private void meta() throws IOException {
         int size = this.in.read();
         if (size < 0) {
            throw new EOFException();
         } else {
            size *= 16;
            if (size != 0) {
               byte[] text = this.in.readNBytes(size);
               if (text.length < size) {
                  throw new EOFException();
               } else {
                  String s = new String(text, StandardCharsets.UTF_8);
                  int a = s.indexOf("StreamTitle='");
                  if (a >= 0) {
                     int b = s.indexOf("';", a + 13);
                     String t = (b < 0 ? s.substring(a + 13) : s.substring(a + 13, b)).trim();
                     if (!t.isEmpty()) {
                        RadioStream.this.title = t.length() > 120 ? t.substring(0, 120) : t;
                     }
                  }
               }
            }
         }
      }

      @Override
      public boolean markSupported() {
         return false;
      }
   }

   public static final class Push extends InputStream {
      public static final int MAX_QUEUED = 4194304;
      private static final byte[] END = new byte[0];
      private final LinkedBlockingQueue<byte[]> chunks = new LinkedBlockingQueue<>();
      private final AtomicInteger queued = new AtomicInteger();
      private volatile boolean closed;
      private boolean started;
      private byte[] current;
      private int at;

      public synchronized void offer(boolean trackStart, byte[] data) {
         if (!this.closed) {
            if (trackStart) {
               if (this.started) {
                  this.chunks.add(END);
               }

               this.started = true;
            }

            if (this.started && data.length != 0 && this.queued.get() + data.length <= 4194304) {
               this.queued.addAndGet(data.length);
               this.chunks.add(data);
            }
         }
      }

      @Override
      public void close() {
         this.closed = true;
      }

      @Override
      public int read() throws IOException {
         byte[] one = new byte[1];
         int n = this.read(one, 0, 1);
         return n < 0 ? -1 : one[0] & 0xFF;
      }

      @Override
      public int read(byte[] b, int off, int len) throws IOException {
         if (len == 0) {
            return 0;
         } else {
            while (this.current == null || this.at >= this.current.length) {
               if (this.closed) {
                  return -1;
               }

               try {
                  this.current = this.chunks.poll(200L, TimeUnit.MILLISECONDS);
               } catch (InterruptedException var5) {
                  this.closed = true;
                  return -1;
               }

               this.at = 0;
               if (this.current == END) {
                  this.current = null;
                  return -1;
               }

               if (this.current != null) {
                  this.queued.addAndGet(-this.current.length);
               }
            }

            int n = Math.min(len, this.current.length - this.at);
            System.arraycopy(this.current, this.at, b, off, n);
            this.at += n;
            return n;
         }
      }
   }

   static final class RadioException extends IOException {
      private static final long serialVersionUID = 1L;

      RadioException(String key) {
         super(key);
      }
   }

   public static enum Status {
      BUFFERING,
      PLAYING,
      ERROR,
      ENDED;
   }
}
