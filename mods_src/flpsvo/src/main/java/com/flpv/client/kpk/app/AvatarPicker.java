package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import java.awt.Color;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.HeadlessException;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class AvatarPicker {
   private static final long MAX_FILE = 26214400L;
   private static final int[] SIZES = new int[]{128, 96, 64};
   private static volatile boolean busy;
   private static volatile String status = "";
   private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(6L)).build();

   private AvatarPicker() {
   }

   public static boolean busy() {
      return busy;
   }

   public static String status() {
      return status;
   }

   private static void run(String var0, AvatarPicker.Job var1, Consumer<byte[]> var2, Consumer<String> var3, String var4) {
      if (!busy) {
         busy = true;
         status = var0;
         Thread var5 = new Thread(() -> {
            try {
               byte[] var4x = var1.run();
               Minecraft.getInstance().execute(() -> {
                  if (var4x == null) {
                     var3.accept(var4);
                  } else {
                     var2.accept(var4x);
                  }
               });
            } catch (AvatarPicker.CancelledException var10) {
            } catch (Throwable var11) {
               FLPV.LOGGER.warn("Avatar: {}", var11.toString());
               String var5x = var11 instanceof HeadlessException ? "Эта функция недоступна на вашей системе: перетащите картинку на окно игры" : var4;
               Minecraft.getInstance().execute(() -> var3.accept(var5x));
            } finally {
               busy = false;
               status = "";
            }
         }, "flpv-avatar");
         var5.setDaemon(true);
         var5.start();
      }
   }

   public static void pick(Consumer<byte[]> var0, Consumer<String> var1) {
      run("Открыто окно выбора файла: ищите его на панели задач", () -> {
         String var0x = dialog();
         if (var0x != null && !var0x.isBlank()) {
            status = "Читаю картинку…";
            return encode(Path.of(var0x));
         } else {
            throw new AvatarPicker.CancelledException();
         }
      }, var0, var1, "Не удалось прочитать картинку");
   }

   public static void drop(Path var0, Consumer<byte[]> var1, Consumer<String> var2) {
      run("Читаю картинку…", () -> encode(var0), var1, var2, "Не удалось прочитать картинку");
   }

   public static void clipboard(Consumer<byte[]> var0, Consumer<String> var1) {
      run("Беру из буфера обмена…", AvatarPicker::fromClipboard, var0, var1, "В буфере обмена нет картинки, файла или ссылки на картинку");
   }

   public static void url(String var0, Consumer<byte[]> var1, Consumer<String> var2) {
      run("Скачиваю картинку…", () -> download(var0), var1, var2, "Не удалось скачать картинку по ссылке");
   }

   private static String dialog() {
      try {
         MemoryStack var0 = MemoryStack.stackPush();

         String var2;
         try {
            PointerBuffer var6 = var0.mallocPointer(7);
            var6.put(var0.UTF8("*.png"))
               .put(var0.UTF8("*.jpg"))
               .put(var0.UTF8("*.jpeg"))
               .put(var0.UTF8("*.bmp"))
               .put(var0.UTF8("*.gif"))
               .put(var0.UTF8("*.tga"))
               .put(var0.UTF8("*.psd"));
            var6.flip();
            var2 = TinyFileDialogs.tinyfd_openFileDialog("Выберите картинку для аватарки", "", var6, "Картинки (png, jpg, gif, bmp...)", false);
         } catch (Throwable var4) {
            if (var0 != null) {
               try {
                  var0.close();
               } catch (Throwable var3) {
                  var4.addSuppressed(var3);
               }
            }

            throw var4;
         }

         if (var0 != null) {
            var0.close();
         }

         return var2;
      } catch (Throwable var5) {
         FileDialog var1 = new FileDialog((Frame)null, "Выберите картинку для аватарки", 0);
         var1.setVisible(true);
         return var1.getFile() == null ? null : new File(var1.getDirectory(), var1.getFile()).getAbsolutePath();
      }
   }

   private static byte[] fromClipboard() throws Exception {
      Transferable var0 = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
      if (var0 == null) {
         return null;
      } else {
         if (var0.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            for (File var3 : (List<File>)var0.getTransferData(DataFlavor.javaFileListFlavor)) {
               byte[] var4 = encode(var3.toPath());
               if (var4 != null) {
                  return var4;
               }
            }
         }

         if (var0.isDataFlavorSupported(DataFlavor.imageFlavor)) {
            Image var5 = (Image)var0.getTransferData(DataFlavor.imageFlavor);
            BufferedImage var7 = toBuffered(var5);
            if (var7 != null) {
               return encodeImage(var7);
            }
         }

         if (var0.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            String var6 = ((String)var0.getTransferData(DataFlavor.stringFlavor)).trim();
            if (var6.length() > 2 && var6.startsWith("\"") && var6.endsWith("\"")) {
               var6 = var6.substring(1, var6.length() - 1);
            }

            if (var6.toLowerCase(Locale.ROOT).startsWith("http://") || var6.toLowerCase(Locale.ROOT).startsWith("https://")) {
               return download(var6);
            }

            if (var6.toLowerCase(Locale.ROOT).startsWith("file:///")) {
               var6 = Path.of(URI.create(var6)).toString();
            }

            Path var8 = Path.of(var6);
            if (Files.isRegularFile(var8)) {
               return encode(var8);
            }
         }

         return null;
      }
   }

   private static BufferedImage toBuffered(Image var0) {
      if (var0 instanceof BufferedImage var5) {
         return var5;
      } else {
         int var1 = var0.getWidth(null);
         int var2 = var0.getHeight(null);
         if (var1 >= 4 && var2 >= 4) {
            BufferedImage var3 = new BufferedImage(var1, var2, 2);
            Graphics2D var4 = var3.createGraphics();
            var4.drawImage(var0, 0, 0, null);
            var4.dispose();
            return var3;
         } else {
            return null;
         }
      }
   }

   private static byte[] download(String var0) throws Exception {
      URI var1 = URI.create(var0.trim());
      String var2 = var1.getScheme() == null ? "" : var1.getScheme().toLowerCase(Locale.ROOT);
      if (!var2.equals("http") && !var2.equals("https")) {
         return null;
      } else {
         HttpRequest var3 = HttpRequest.newBuilder(var1).timeout(Duration.ofSeconds(12L)).header("User-Agent", "Mozilla/5.0 FLPV-Tablet").GET().build();
         HttpResponse var4 = HTTP.send(var3, BodyHandlers.ofInputStream());
         if (var4.statusCode() != 200) {
            return null;
         } else {
            byte[] var12;
            try (InputStream var5 = (InputStream)var4.body()) {
               ByteArrayOutputStream var6 = new ByteArrayOutputStream();
               byte[] var7 = new byte[16384];

               int var8;
               while ((var8 = var5.read(var7)) > 0) {
                  var6.write(var7, 0, var8);
                  if (var6.size() > 26214400L) {
                     return null;
                  }
               }

               var12 = encodeBytes(var6.toByteArray());
            }

            return var12;
         }
      }
   }

   static byte[] encode(Path var0) {
      try {
         return Files.isRegularFile(var0) && Files.size(var0) <= 26214400L ? encodeBytes(Files.readAllBytes(var0)) : null;
      } catch (Throwable var2) {
         return null;
      }
   }

   static byte[] encodeBytes(byte[] var0) {
      try {
         BufferedImage var1 = decode(var0);
         if (var1 != null && var1.getWidth() >= 4 && var1.getHeight() >= 4) {
            var1 = rotate(var1, exifOrientation(var0));
            return encodeImage(var1);
         } else {
            return null;
         }
      } catch (Throwable var2) {
         return null;
      }
   }

   private static BufferedImage decode(byte[] var0) {
      try {
         label419: {
            BufferedImage var9;
            try (ImageInputStream var1 = ImageIO.createImageInputStream(new ByteArrayInputStream(var0))) {
               Iterator var2 = ImageIO.getImageReaders(var1);
               if (!var2.hasNext()) {
                  break label419;
               }

               ImageReader var3 = (ImageReader)var2.next();

               try {
                  var3.setInput(var1, true, true);
                  int var4 = var3.getWidth(0);
                  int var5 = var3.getHeight(0);
                  ImageReadParam var6 = var3.getDefaultReadParam();
                  int var7 = Math.max(1, Math.max(var4, var5) / 1024);
                  var6.setSourceSubsampling(var7, var7, 0, 0);
                  BufferedImage var8 = var3.read(0, var6);
                  if (var8 == null) {
                     break label419;
                  }

                  var9 = var8;
               } finally {
                  var3.dispose();
               }
            }

            return var9;
         }
      } catch (Throwable var53) {
      }

      ByteBuffer var54 = MemoryUtil.memAlloc(var0.length);

      try {
         var54.put(var0).flip();
         MemoryStack var55 = MemoryStack.stackPush();

         Object var61;
         label442: {
            BufferedImage var65;
            label443: {
               Object var63;
               try {
                  IntBuffer var56 = var55.mallocInt(1);
                  IntBuffer var57 = var55.mallocInt(1);
                  IntBuffer var58 = var55.mallocInt(1);
                  ByteBuffer var59 = STBImage.stbi_load_from_memory(var54, var56, var57, var58, 4);
                  if (var59 == null) {
                     var61 = null;
                     break label442;
                  }

                  try {
                     int var60 = var56.get(0);
                     int var62 = var57.get(0);
                     if (var60 >= 1 && var62 >= 1 && (long)var60 * var62 <= 64000000L) {
                        int var64 = Math.max(1, Math.max(var60, var62) / 1024);
                        int var10 = var60 / var64;
                        int var11 = var62 / var64;
                        BufferedImage var12 = new BufferedImage(var10, var11, 2);

                        for (int var13 = 0; var13 < var11; var13++) {
                           for (int var14 = 0; var14 < var10; var14++) {
                              int var15 = (var13 * var64 * var60 + var14 * var64) * 4;
                              int var16 = var59.get(var15) & 255;
                              int var17 = var59.get(var15 + 1) & 255;
                              int var18 = var59.get(var15 + 2) & 255;
                              int var19 = var59.get(var15 + 3) & 255;
                              var12.setRGB(var14, var13, var19 << 24 | var16 << 16 | var17 << 8 | var18);
                           }
                        }

                        var65 = var12;
                        break label443;
                     }

                     var63 = null;
                  } finally {
                     STBImage.stbi_image_free(var59);
                  }
               } catch (Throwable var49) {
                  if (var55 != null) {
                     try {
                        var55.close();
                     } catch (Throwable var46) {
                        var49.addSuppressed(var46);
                     }
                  }

                  throw var49;
               }

               if (var55 != null) {
                  var55.close();
               }

               return (BufferedImage)var63;
            }

            if (var55 != null) {
               var55.close();
            }

            return var65;
         }

         if (var55 != null) {
            var55.close();
         }

         return (BufferedImage)var61;
      } finally {
         MemoryUtil.memFree(var54);
      }
   }

   static int exifOrientation(byte[] var0) {
      try {
         if (var0.length < 12 || (var0[0] & 255) != 255 || (var0[1] & 255) != 216) {
            return 1;
         }

         int var1 = 2;

         while (var1 + 4 < var0.length) {
            if ((var0[var1] & 255) != 255) {
               return 1;
            }

            int var2 = var0[var1 + 1] & 255;
            int var3 = (var0[var1 + 2] & 255) << 8 | var0[var1 + 3] & 255;
            if (var2 == 225 && var3 > 14 && var0[var1 + 4] == 69 && var0[var1 + 5] == 120 && var0[var1 + 6] == 105 && var0[var1 + 7] == 102) {
               int var4 = var1 + 10;
               boolean var5 = var0[var4] == 73;
               int var6 = var4 + read32(var0, var4 + 4, var5);
               int var7 = read16(var0, var6, var5);

               for (int var8 = 0; var8 < var7 && var8 < 64; var8++) {
                  int var9 = var6 + 2 + var8 * 12;
                  if (read16(var0, var9, var5) == 274) {
                     return Math.max(1, Math.min(8, read16(var0, var9 + 8, var5)));
                  }
               }

               return 1;
            }

            if (var2 == 218) {
               return 1;
            }

            var1 += 2 + var3;
         }
      } catch (Throwable var10) {
      }

      return 1;
   }

   private static int read16(byte[] var0, int var1, boolean var2) {
      int var3 = var0[var1] & 255;
      int var4 = var0[var1 + 1] & 255;
      return var2 ? var4 << 8 | var3 : var3 << 8 | var4;
   }

   private static int read32(byte[] var0, int var1, boolean var2) {
      int var3 = read16(var0, var1, var2);
      int var4 = read16(var0, var1 + 2, var2);
      return var2 ? var4 << 16 | var3 : var3 << 16 | var4;
   }

   private static BufferedImage rotate(BufferedImage var0, int var1) {
      if (var1 <= 1) {
         return var0;
      } else {
         int var2 = var0.getWidth();
         int var3 = var0.getHeight();
         boolean var4 = var1 >= 5;
         BufferedImage var5 = new BufferedImage(var4 ? var3 : var2, var4 ? var2 : var3, 2);

         AffineTransform var6 = switch (var1) {
            case 2 -> new AffineTransform(-1.0F, 0.0F, 0.0F, 1.0F, (float)var2, 0.0F);
            case 3 -> new AffineTransform(-1.0F, 0.0F, 0.0F, -1.0F, (float)var2, (float)var3);
            case 4 -> new AffineTransform(1.0F, 0.0F, 0.0F, -1.0F, 0.0F, (float)var3);
            case 5 -> new AffineTransform(0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F);
            case 6 -> new AffineTransform(0.0F, 1.0F, -1.0F, 0.0F, (float)var3, 0.0F);
            case 7 -> new AffineTransform(0.0F, -1.0F, -1.0F, 0.0F, (float)var3, (float)var2);
            default -> new AffineTransform(0.0F, -1.0F, 1.0F, 0.0F, 0.0F, (float)var2);
         };
         Graphics2D var7 = var5.createGraphics();
         var7.drawImage(var0, var6, null);
         var7.dispose();
         return var5;
      }
   }

   static byte[] encodeImage(BufferedImage var0) throws Exception {
      int var1 = Math.min(var0.getWidth(), var0.getHeight());
      int var2 = (var0.getWidth() - var1) / 2;
      int var3 = (var0.getHeight() - var1) / 2;

      for (int var7 : SIZES) {
         BufferedImage var8 = new BufferedImage(var7, var7, 1);
         Graphics2D var9 = var8.createGraphics();
         var9.setColor(Color.WHITE);
         var9.fillRect(0, 0, var7, var7);
         var9.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         var9.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         var9.drawImage(var0, 0, 0, var7, var7, var2, var3, var2 + var1, var3 + var1, null);
         var9.dispose();
         byte[] var10 = jpeg(var8, var7 >= 128 ? 0.85F : 0.7F);
         if (var10.length <= 24000) {
            return var10;
         }
      }

      return null;
   }

   static byte[] jpeg(BufferedImage var0, float var1) throws Exception {
      ImageWriter var2 = ImageIO.getImageWritersByFormatName("jpeg").next();
      ImageWriteParam var3 = var2.getDefaultWriteParam();
      var3.setCompressionMode(2);
      var3.setCompressionQuality(var1);
      ByteArrayOutputStream var4 = new ByteArrayOutputStream();

      try (MemoryCacheImageOutputStream var5 = new MemoryCacheImageOutputStream(var4)) {
         var2.setOutput(var5);
         var2.write(null, new IIOImage(var0, null, null), var3);
      } finally {
         var2.dispose();
      }

      return var4.toByteArray();
   }

   public static byte[] testEncode(Path var0) {
      return encode(var0);
   }

   public static byte[] testEncodeBytes(byte[] var0) {
      return encodeBytes(var0);
   }

   private static final class CancelledException extends RuntimeException {
   }

   private interface Job {
      byte[] run() throws Exception;
   }
}
