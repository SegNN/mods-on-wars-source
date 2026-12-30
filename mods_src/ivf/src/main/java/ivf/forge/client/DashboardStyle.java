package ivf.forge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class DashboardStyle {
   public static final int EDGE = -12632257;
   public static final int FILL = -233104613;
   public static final int HIGHLIGHT = -14013910;
   public static final int SHADE = -15461356;
   public static final int TEXT = -1776412;
   public static final int MUTED = -7368817;
   public static final int GOOD = -8529089;
   public static final int BAD = -37024;
   public static final int GOLD = -1007600;
   static final ResourceLocation FONT = new ResourceLocation("ivf", "dashboard");
   private static volatile Map<Integer, DashboardStyle.Glyph> glyphs = Map.of();
   private static Map<Integer, DashboardStyle.Glyph> measuredGlyphs;
   private static final Map<String, DashboardStyle.Bounds> measured = new HashMap<>();
   public static float alpha = 1.0F;

   public static int a(int color) {
      return scaleAlpha(color, alpha);
   }

   static int scaleAlpha(int color, float factor) {
      if (factor >= 1.0F) {
         return color;
      } else {
         int value = Math.round((color >>> 24) * Math.max(0.0F, factor));
         return value << 24 | color & 16777215;
      }
   }

   private DashboardStyle() {
   }

   public static Component literal(String value) {
      return Component.literal(value).withStyle(s -> s.withFont(FONT));
   }

   public static Component translated(String key, Object... args) {
      return Component.translatable(key, args).withStyle(s -> s.withFont(FONT));
   }

   public static void pixels(GuiGraphics g, int x, int y, int w, int h, int steps, int color) {
      color = a(color);
      steps = Math.max(0, Math.min(steps, (Math.min(w, h) - 1) / 2));

      for (int i = 0; i < steps; i++) {
         int inset = steps - i;
         g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
         g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
      }

      g.fill(x, y + steps, x + w, y + h - steps, color);
   }

   public static void plate(GuiGraphics g, int x, int y, int w, int h, int steps, boolean shadow) {
      plate(g, x, y, w, h, steps, -12632257, -233104613, -14013910, -15461356, shadow);
   }

   public static void plate(GuiGraphics g, int x, int y, int w, int h, int steps, int edge, int fill, int light, int shade, boolean shadow) {
      if (shadow) {
         pixels(g, x, y + 2, w, h, steps, 1711276032);
      }

      pixels(g, x, y, w, h, steps, edge);
      pixels(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, steps - 1), fill);
      g.fill(x + steps, y + 1, x + w - steps, y + 2, a(light));
      g.fill(x + steps, y + h - 2, x + w - steps, y + h - 1, a(shade));
   }

   public static void text(GuiGraphics g, Component text, float x, float y, int color, int scale) {
      color = a(color);
      if (color >>> 24 >= 8) {
         g.pose().pushPose();
         g.pose().translate(x, y, 0.0F);
         g.pose().scale(scale, scale, 1.0F);
         g.drawString(Minecraft.getInstance().font, text, 0, 0, color, false);
         g.pose().popPose();
      }
   }

   public static void inBox(GuiGraphics g, Component text, int x, int y, int width, int height, int color, int scale, boolean center) {
      DashboardStyle.Bounds b = bounds(text);
      float tx = (center ? x + (width - (b.right() - b.left()) * scale) / 2.0F : x) - b.left() * scale;
      float ty = y + (height - (b.bottom() - b.top()) * scale) / 2.0F - b.top() * scale;
      double gui = Minecraft.getInstance().getWindow().getGuiScale();
      double px = Math.abs(g.pose().last().pose().m00()) * gui;
      double py = Math.abs(g.pose().last().pose().m11()) * gui;
      text(g, text, (float)(Math.round(tx * px) / px), (float)(Math.round(ty * py) / py), color, scale);
   }

   private static DashboardStyle.Bounds bounds(Component text) {
      Map<Integer, DashboardStyle.Glyph> current = glyphs;
      if (measuredGlyphs != current) {
         measuredGlyphs = current;
         measured.clear();
      }

      String value = text.getString();
      DashboardStyle.Bounds cached = measured.get(value);
      if (cached != null) {
         return cached;
      } else {
         float advance = 0.0F;
         float left = Float.POSITIVE_INFINITY;
         float top = Float.POSITIVE_INFINITY;
         float right = Float.NEGATIVE_INFINITY;
         float bottom = Float.NEGATIVE_INFINITY;
         int i = 0;

         while (i < value.length()) {
            int cp = value.codePointAt(i);
            i += Character.charCount(cp);
            DashboardStyle.Glyph glyph = current.get(cp);
            if (glyph == null) {
               int w = Minecraft.getInstance().font.width(literal(new String(Character.toChars(cp))));
               glyph = new DashboardStyle.Glyph((float)w, 0.0F, 0.0F, (float)w, 8.0F);
            }

            if (glyph.right() > glyph.left()) {
               left = Math.min(left, advance + glyph.left());
               right = Math.max(right, advance + glyph.right());
               top = Math.min(top, glyph.top());
               bottom = Math.max(bottom, glyph.bottom());
            }

            advance += glyph.advance();
         }

         DashboardStyle.Bounds result = Float.isFinite(left)
            ? new DashboardStyle.Bounds(left, top, right, bottom)
            : new DashboardStyle.Bounds(0.0F, 0.0F, 0.0F, 0.0F);
         if (measured.size() >= 256) {
            measured.clear();
         }

         measured.put(value, result);
         return result;
      }
   }

   static void reload(ResourceManager manager) {
      HashMap<Integer, DashboardStyle.Glyph> next = new HashMap<>();

      try (
         InputStream input = manager.open(new ResourceLocation("ivf", "font/dashboard.json"));
         InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
      ) {
         for (JsonElement entry : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("providers")) {
            JsonObject provider = entry.getAsJsonObject();
            String type = provider.get("type").getAsString();
            if (type.equals("space")) {
               for (Entry<String, JsonElement> space : provider.getAsJsonObject("advances").entrySet()) {
                  next.putIfAbsent(space.getKey().codePointAt(0), new DashboardStyle.Glyph(space.getValue().getAsFloat(), 0.0F, 0.0F, 0.0F, 0.0F));
               }
            } else if (type.equals("bitmap")) {
               JsonArray rows = provider.getAsJsonArray("chars");
               int columns = rows.get(0).getAsString().codePointCount(0, rows.get(0).getAsString().length());
               ResourceLocation file = new ResourceLocation(provider.get("file").getAsString()).withPrefix("textures/");

               try (InputStream imageInput = manager.open(file)) {
                  NativeImage image = NativeImage.read(imageInput);

                  try {
                     int cw = image.getWidth() / columns;
                     int ch = image.getHeight() / rows.size();
                     float ratio = provider.get("height").getAsFloat() / ch;
                     float bearing = 7.0F - provider.get("ascent").getAsFloat();

                     for (int row = 0; row < rows.size(); row++) {
                        int[] chars = rows.get(row).getAsString().codePoints().toArray();

                        for (int col = 0; col < chars.length; col++) {
                           int l = cw;
                           int t = ch;
                           int r = 0;
                           int b = 0;

                           for (int iy = 0; iy < ch; iy++) {
                              for (int ix = 0; ix < cw; ix++) {
                                 if (image.getPixelRGBA(col * cw + ix, row * ch + iy) >>> 24 != 0) {
                                    l = Math.min(l, ix);
                                    t = Math.min(t, iy);
                                    r = Math.max(r, ix + 1);
                                    b = Math.max(b, iy + 1);
                                 }
                              }
                           }

                           float advance = (int)(0.5 + r * ratio) + 1;
                           next.putIfAbsent(
                              chars[col],
                              r == 0
                                 ? new DashboardStyle.Glyph(advance, 0.0F, 0.0F, 0.0F, 0.0F)
                                 : new DashboardStyle.Glyph(advance, l * ratio, bearing + t * ratio, r * ratio, bearing + b * ratio)
                           );
                        }
                     }
                  } catch (Throwable var30) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var29) {
                           var30.addSuppressed(var29);
                        }
                     }

                     throw var30;
                  }

                  if (image != null) {
                     image.close();
                  }
               }
            }
         }
      } catch (RuntimeException | IOException var34) {
         throw new IllegalStateException("Cannot read IVF dashboard bitmap metrics", var34);
      }

      glyphs = Map.copyOf(next);
   }

   private record Bounds(float left, float top, float right, float bottom) {
   }

   private record Glyph(float advance, float left, float top, float right, float bottom) {
   }
}
