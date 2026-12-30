package com.flpv.client;

import com.flpv.FLPV;
import java.util.Locale;
import org.lwjgl.opengl.ARBSparseTexture;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL45C;

public final class VoxySheet {
   private static final boolean ON = !"false".equals(System.getProperty("flpv.voxySheet"));
   private static final int WIDTH = 12288;
   private static final int HEIGHT = 8192;
   private static final int STEP = 1024;
   private static int sheet;
   private static int given;
   private static int levels;

   private VoxySheet() {
   }

   public static void lay(int var0, int var1, int var2, int var3, int var4) {
      if (ON && var3 == 12288 && var4 == 8192 && var2 == 32856 && var1 <= 4 && fits()) {
         while (GL11C.glGetError() != 0) {
         }

         GL45C.glTextureParameteri(var0, 37286, 1);
         GL45C.glTextureStorage2D(var0, var1, var2, var3, var4);
         int var5 = GL11C.glGetError();
         if (var5 == 0) {
            sheet = var0;
            levels = var1;
            given = 0;
            need(var0, 1);
            FLPV.LOGGER.info("[FLPV] the sheet of Voxy is laid by parts: {} MB instead of {}", mb(given), mb(8192));
            return;
         }

         FLPV.LOGGER.warn("[FLPV] the sheet of Voxy is laid whole: the driver answered {}", var5);
         GL45C.glTextureParameteri(var0, 37286, 0);
      }

      GL45C.glTextureStorage2D(var0, var1, var2, var3, var4);
   }

   public static void need(int var0, int var1) {
      if (var0 == sheet && var1 > given && given < 8192) {
         int var2 = Math.min(8192, (var1 + 1024 - 1) / 1024 * 1024);
         int var3 = GL11C.glGetInteger(32873);
         GL11C.glBindTexture(3553, var0);

         for (int var4 = 0; var4 < levels; var4++) {
            ARBSparseTexture.glTexPageCommitmentARB(3553, var4, 0, given >> var4, 0, 12288 >> var4, var2 - given >> var4, 1, true);
         }

         GL11C.glBindTexture(3553, var3);
         given = var2;
      }
   }

   private static int mb(int var0) {
      return (int)(12288L * var0 * 4L * 4L / 3L >> 20);
   }

   private static boolean fits() {
      if (!GL.getCapabilities().GL_ARB_sparse_texture) {
         return false;
      } else {
         String var0 = String.valueOf(GL11C.glGetString(7936)).toLowerCase(Locale.ROOT);
         if (!var0.contains("nvidia") && !var0.contains("ati ") && !var0.contains("amd")) {
            return false;
         } else {
            int var1 = GL42C.glGetInternalformati(3553, 32856, 37288);
            if (var1 <= 0) {
               return false;
            } else {
               int var2 = GL42C.glGetInternalformati(3553, 32856, 37269);
               int var3 = GL42C.glGetInternalformati(3553, 32856, 37270);
               return var2 > 0 && var3 > 0 && 1536 % var2 == 0 && 128 % var3 == 0;
            }
         }
      }
   }
}
