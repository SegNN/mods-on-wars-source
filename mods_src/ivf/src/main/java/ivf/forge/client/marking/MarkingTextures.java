package ivf.forge.client.marking;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.VehicleMarkings;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

public final class MarkingTextures {
   static final ResourceLocation GLYPHS = new ResourceLocation("ivf", "textures/markings/glyphs.png");
   static final ResourceLocation EMBLEMS = new ResourceLocation("ivf", "textures/markings/emblems.png");
   static final int CELL = 32;
   static final int EMBLEM_CELL = 48;
   static final int COLUMNS = 16;
   private static final int CAP = 24;
   private static final int GAP = 3;
   private static final int STROKE = 4;
   private static final int CLEAR = 4;
   private static MarkingTextures.Sheet glyphs;
   private static MarkingTextures.Sheet emblems;
   private static boolean sheetsTried;
   private static final Map<String, MarkingTextures.Picture> PICTURES = new HashMap<>();
   private static int made;

   private MarkingTextures() {
   }

   public static MarkingTextures.Picture picture(String text, int frame, int color) {
      String key = frame + "|" + Integer.toHexString(color & 16777215) + "|" + text;
      MarkingTextures.Picture p = PICTURES.get(key);
      if (p == null) {
         if (PICTURES.size() >= 400) {
            clear();
         }

         p = make(text, frame, color);
         PICTURES.put(key, p);
      }

      return p;
   }

   static void clear() {
      TextureManager textures = Minecraft.getInstance().getTextureManager();

      for (MarkingTextures.Picture p : PICTURES.values()) {
         textures.release(p.texture());
      }

      PICTURES.clear();

      for (MarkingTextures.Sheet sheet : new MarkingTextures.Sheet[]{glyphs, emblems}) {
         if (sheet != null) {
            sheet.image().close();
         }
      }

      emblems = null;
      glyphs = null;
      sheetsTried = false;
   }

   private static void loadSheets() {
      if (!sheetsTried) {
         sheetsTried = true;
         glyphs = load(GLYPHS, 32, VehicleMarkings.GLYPHS.length());
         emblems = load(EMBLEMS, 48, VehicleMarkings.COLOURED.length());
      }
   }

   private static MarkingTextures.Sheet load(ResourceLocation location, int cell, int count) {
      NativeImage image;
      try (InputStream in = Minecraft.getInstance().getResourceManager().open(location)) {
         image = NativeImage.read(in);
      } catch (Exception var13) {
         LoggerFactory.getLogger("ivf-markings").error("Could not load the marking sheet {}", location, var13);
         return null;
      }

      int[] first = new int[count];
      int[] last = new int[count];

      for (int i = 0; i < count; i++) {
         first[i] = -1;
         last[i] = -1;
         int cx = i % 16 * cell;
         int cy = i / 16 * cell;
         if (cy + cell <= image.getHeight()) {
            for (int x = 0; x < cell; x++) {
               for (int y = 0; y < cell; y++) {
                  if (alpha(image.getPixelRGBA(cx + x, cy + y)) > 127) {
                     if (first[i] < 0) {
                        first[i] = x;
                     }

                     last[i] = x;
                     break;
                  }
               }
            }
         }
      }

      return new MarkingTextures.Sheet(image, cell, first, last);
   }

   private static int alpha(int abgr) {
      return abgr >>> 24;
   }

   private static MarkingTextures.Picture make(String text, int frame, int color) {
      loadSheets();
      boolean coloured = false;

      for (int k = 0; k < text.length(); k++) {
         coloured |= VehicleMarkings.COLOURED.indexOf(text.charAt(k)) >= 0;
      }

      int scale = coloured ? 2 : 1;
      ArrayList<MarkingTextures.Piece> pieces = new ArrayList<>();
      int textW = 0;

      for (int k = 0; k < text.length(); k++) {
         char c = text.charAt(k);
         int g = VehicleMarkings.GLYPHS.indexOf(c);
         int e = VehicleMarkings.COLOURED.indexOf(c);
         MarkingTextures.Piece piece = null;
         if (g >= 0 && glyphs != null && glyphs.first()[g] >= 0) {
            piece = new MarkingTextures.Piece(glyphs, g, scale, -4 * scale);
         } else if (e >= 0 && emblems != null && emblems.first()[e] >= 0) {
            piece = new MarkingTextures.Piece(emblems, e, 1, 0);
         }

         if (piece != null) {
            textW += (pieces.isEmpty() ? 0 : 3 * scale) + piece.width();
            pieces.add(piece);
         }
      }

      int top = 0;
      int bottom = 24 * scale - 1;

      for (MarkingTextures.Piece p : pieces) {
         MarkingTextures.Sheet sh = p.sheet();

         for (int y = 0; y < sh.cell(); y++) {
            for (int x = sh.first()[p.index()]; x <= sh.last()[p.index()]; x++) {
               if (sh.at(p.index(), x, y)) {
                  top = Math.min(top, y * p.scale() + p.rowShift());
                  bottom = Math.max(bottom, (y + 1) * p.scale() - 1 + p.rowShift());
                  break;
               }
            }
         }
      }

      int stroke = 4 * scale;
      int clear = 4 * scale;
      int h = bottom - top + 1;
      int w = Math.max(textW, pieces.isEmpty() ? 0 : 1);
      int inner = Math.max(w, pieces.isEmpty() ? 24 * scale : 0);
      int width;
      int height;
      double cx;
      double cy;
      switch (frame) {
         case 1: {
            int side = Math.max(inner, h) + 2 * (clear + stroke);
            height = side;
            width = side;
            cx = side / 2.0;
            cy = side / 2.0;
            break;
         }
         case 2: {
            int d = (int)Math.ceil(Math.sqrt((double)inner * inner + (double)h * h)) + 2 * (2 * scale + stroke);
            height = d;
            width = d;
            cx = d / 2.0;
            cy = d / 2.0;
            break;
         }
         case 3:
         case 4: {
            double sideIn = inner + 2 * clear + (clear + h) * 2 / Math.sqrt(3.0);
            double side = sideIn + 2 * stroke * Math.sqrt(3.0);
            width = (int)Math.ceil(side);
            height = (int)Math.ceil(side * Math.sqrt(3.0) / 2.0);
            cx = width / 2.0;
            double base = stroke + clear + h / 2.0;
            cy = frame == 3 ? height - base : base;
            break;
         }
         case 5: {
            double aIn = (inner + h) / 2.0 + clear;
            int d = (int)Math.ceil(2.0 * (aIn + stroke * Math.sqrt(2.0)));
            height = d;
            width = d;
            cx = d / 2.0;
            cy = d / 2.0;
            break;
         }
         default:
            width = Math.max(w, 1);
            height = h;
            cx = width / 2.0;
            cy = h / 2.0;
      }

      int pad = 1;
      NativeImage image = new NativeImage(width + 2 * pad, height + 2 * pad, true);
      image.fillRect(0, 0, image.getWidth(), image.getHeight(), 0);
      int paint = 0xFF000000 | (color & 0xFF) << 16 | (color >> 8 & 0xFF) << 8 | color >> 16 & 0xFF;

      for (int y = 0; y < height; y++) {
         for (int xx = 0; xx < width; xx++) {
            if (inFrame(frame, xx + 0.5, y + 0.5, width, height, stroke)) {
               image.setPixelRGBA(xx + pad, y + pad, paint);
            }
         }
      }

      int x0 = (int)Math.round(cx - w / 2.0);
      int y0 = (int)Math.round(cy - h / 2.0);
      int at = 0;

      for (MarkingTextures.Piece p : pieces) {
         MarkingTextures.Sheet sh = p.sheet();
         int i = p.index();
         int f = sh.first()[i];
         int k = p.scale();

         for (int xxx = f; xxx <= sh.last()[i]; xxx++) {
            for (int y = 0; y < sh.cell(); y++) {
               int texel = sh.texel(i, xxx, y);
               if (alpha(texel) > 127) {
                  int value = sh == emblems ? texel | 0xFF000000 : paint;

                  for (int dx = 0; dx < k; dx++) {
                     for (int dy = 0; dy < k; dy++) {
                        int px = x0 + at + (xxx - f) * k + dx + pad;
                        int py = y0 + y * k + dy + p.rowShift() - top + pad;
                        if (px >= 0 && py >= 0 && px < image.getWidth() && py < image.getHeight()) {
                           image.setPixelRGBA(px, py, value);
                        }
                     }
                  }
               }
            }
         }

         at += p.width() + 3 * scale;
      }

      DynamicTexture texture = new DynamicTexture(image);
      ResourceLocation location = new ResourceLocation("ivf", "dynamic/marking_" + made++);
      Minecraft.getInstance().getTextureManager().register(location, texture);
      return new MarkingTextures.Picture(location, image.getWidth(), image.getHeight(), RenderType.entityCutoutNoCull(location));
   }

   private static boolean inFrame(int frame, double x, double y, int w, int h, int s) {
      switch (frame) {
         case 1:
            return x < s || y < s || x > w - s || y > h - s;
         case 2:
            double r = w / 2.0;
            double d = Math.hypot(x - r, y - r);
            return d <= r && d >= r - s;
         case 3:
         case 4:
            double yy = frame == 3 ? y : h - y;
            double half = yy / h * (w / 2.0);
            boolean outer = yy >= 0.0 && yy <= h && Math.abs(x - w / 2.0) <= half;
            double inTop = 2 * s;
            double inBase = h - s;
            double halfIn = (yy - inTop) / (h - 3 * s) * (w / 2.0 - s * Math.sqrt(3.0));
            boolean in = yy >= inTop && yy <= inBase && Math.abs(x - w / 2.0) <= halfIn;
            return outer && !in;
         case 5:
            double a = w / 2.0;
            double dx = Math.abs(x - a);
            double dy = Math.abs(y - a);
            double aIn = a - s * Math.sqrt(2.0);
            return dx + dy <= a && dx + dy >= aIn;
         default:
            return false;
      }
   }

   public record Picture(ResourceLocation texture, int width, int height, RenderType type) {
      public float aspect() {
         return (float)this.width / this.height;
      }
   }

   private record Piece(MarkingTextures.Sheet sheet, int index, int scale, int rowShift) {
      int width() {
         return (this.sheet.last()[this.index] - this.sheet.first()[this.index] + 1) * this.scale;
      }
   }

   private record Sheet(NativeImage image, int cell, int[] first, int[] last) {
      boolean at(int i, int x, int y) {
         return MarkingTextures.alpha(this.texel(i, x, y)) > 127;
      }

      int texel(int i, int x, int y) {
         return this.image.getPixelRGBA(i % 16 * this.cell + x, i / 16 * this.cell + y);
      }
   }
}
