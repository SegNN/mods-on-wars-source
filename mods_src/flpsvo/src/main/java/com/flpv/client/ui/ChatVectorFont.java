package com.flpv.client.ui;

import com.flpv.FLPV;
import com.flpv.util.FLPVPlayerText;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryUtil;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ChatVectorFont {
   private static final float SIZE = 10.0F;
   private static final ResourceLocation[] FONTS = new ResourceLocation[]{FLPVPlayerText.CHAT_FONT, FLPVPlayerText.CHAT_TEN};
   private static Field fontManagerField;
   private static Field fontSetsField;
   private static Field providersField;
   private static final Set<GlyphProvider> OURS = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final FontSet[] patched = new FontSet[FONTS.length];
   private static final List<GlyphProvider>[] originals = new List[FONTS.length];
   private static final int[] generation = new int[]{-1, -1};
   private static final int[] scale = new int[]{-1, -1};
   private static boolean broken;

   private ChatVectorFont() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !broken) {
         Minecraft var1 = Minecraft.getInstance();

         try {
            for (int var2 = 0; var2 < FONTS.length; var2++) {
               patch(var1, var2);
            }
         } catch (Throwable var3) {
            broken = true;
            FLPV.LOGGER.warn("Chat vector font is off: {}", var3.toString());
         }
      }
   }

   private static void patch(Minecraft var0, int var1) throws Exception {
      FontSet var2 = fontSet(var0, FONTS[var1]);
      if (var2 != null) {
         boolean var3 = UiFont.vector();
         int var4 = (int)Math.max(1L, Math.round(var0.getWindow().getGuiScale()));
         if (var2 != patched[var1]) {
            patched[var1] = var2;
            originals[var1] = new ArrayList<>(providers(var2));
            generation[var1] = -1;
         }

         if (generation[var1] != UiFont.generation() || var3 && scale[var1] != var4) {
            generation[var1] = UiFont.generation();
            scale[var1] = var4;
            ArrayList var5 = new ArrayList();
            if (var3) {
               GlyphProvider var6 = bahnschrift(Math.max(2, var4));
               if (var6 != null) {
                  var5.add(var6);
               }

               for (String var10 : new String[]{"segoeui.ttf", "seguisym.ttf"}) {
                  GlyphProvider var11 = ttfFile(var10, Math.max(2, var4));
                  if (var11 != null) {
                     var5.add(var11);
                  }
               }
            }

            for (GlyphProvider var14 : originals[var1]) {
               var5.add(new ChatVectorFont.Kept(var14));
            }

            List<GlyphProvider> var13 = (List<GlyphProvider>)providersField.get(var2);
            ArrayList<GlyphProvider> var15 = new ArrayList<>();

            for (GlyphProvider var17 : var13) {
               if (OURS.remove(var17)) {
                  var15.add(var17);
               }
            }

            var13.clear();
            var13.addAll(var15);
            var2.reload(var5);
         }
      }
   }

   private static FontSet fontSet(Minecraft var0, ResourceLocation var1) throws Exception {
      if (fontManagerField == null) {
         fontManagerField = ObfuscationReflectionHelper.findField(Minecraft.class, "f_91045_");
         fontSetsField = ObfuscationReflectionHelper.findField(FontManager.class, "f_94999_");
         providersField = ObfuscationReflectionHelper.findField(FontSet.class, "f_95055_");
      }

      Object var2 = fontManagerField.get(var0);
      if (var2 == null) {
         return null;
      } else {
         Map var3 = (Map)fontSetsField.get(var2);
         return (FontSet)var3.get(var1);
      }
   }

   private static List<GlyphProvider> providers(FontSet var0) throws Exception {
      ArrayList var1 = new ArrayList();

      for (GlyphProvider var3 : (List<GlyphProvider>)providersField.get(var0)) {
         if (var3 instanceof ChatVectorFont.Kept var4) {
            var1.add(var4.inner);
         } else if (!OURS.contains(var3)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   private static GlyphProvider bahnschrift(int var0) {
      return ttfFile("bahnschrift.ttf", var0);
   }

   private static GlyphProvider ttfFile(String var0, int var1) {
      String var2 = System.getenv("WINDIR");
      Path var3 = Path.of(var2 == null ? "C:\\Windows" : var2, "Fonts", var0);
      if (!Files.isRegularFile(var3)) {
         return null;
      } else {
         ByteBuffer var4 = null;
         STBTTFontinfo var5 = null;

         try {
            byte[] var6 = Files.readAllBytes(var3);
            var4 = MemoryUtil.memAlloc(var6.length);
            var4.put(var6).flip();
            var5 = STBTTFontinfo.malloc();
            if (!STBTruetype.stbtt_InitFont(var5, var4)) {
               throw new IllegalStateException("stbtt_InitFont");
            } else {
               TrueTypeGlyphProvider var7 = new TrueTypeGlyphProvider(var4, var5, 10.0F, var1, 0.0F, 1.0F, "");
               OURS.add(var7);
               return var7;
            }
         } catch (Throwable var8) {
            if (var5 != null) {
               var5.free();
            }

            if (var4 != null) {
               MemoryUtil.memFree(var4);
            }

            FLPV.LOGGER.warn("{} for the chat: {}", var0, var8.toString());
            return null;
         }
      }
   }

   private record Kept(GlyphProvider inner) implements GlyphProvider {
      public GlyphInfo getGlyph(int var1) {
         return this.inner.getGlyph(var1);
      }

      public IntSet getSupportedGlyphs() {
         return this.inner.getSupportedGlyphs();
      }

      public void close() {
      }
   }
}
