package com.flpv.inbound.client.sound;

import com.flpv.inbound.Inbound;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

public final class Envelopes extends SimplePreparableReloadListener<Envelopes.Prepared> {
   public static final Envelopes INSTANCE = new Envelopes();
   static final List<String> EVENTS = List.of(
      "blast.near", "blast.mid", "blast.far", "blast.sub", "bomb.impact", "bomb.deep", "bomb.vent", "bomb.cave", "bomb.quake", "debris.fall"
   );
   static final int FALLBACK_TICKS = 600;
   private volatile Envelopes.Prepared prepared = new Envelopes.Prepared(Map.of(), Map.of());

   private Envelopes() {
   }

   static float[] of(ResourceLocation var0) {
      float[] var1 = INSTANCE.prepared.events().get(var0.getPath());
      if (var1 != null) {
         return var1;
      } else {
         float[] var2 = new float[600];
         Arrays.fill(var2, (float)Mix.CEILING);
         return var2;
      }
   }

   static float[] energy(SoundEvent var0, long var1) {
      WeighedSoundEvents var3 = Minecraft.getInstance().getSoundManager().getSoundEvent(var0.getLocation());
      Sound var4 = var3 == null ? null : var3.getSound(RandomSource.create(var1));
      return energy(var4 == null ? null : var4.getLocation(), var0.getLocation());
   }

   static float[] energy(@Nullable ResourceLocation var0, ResourceLocation var1) {
      float[] var2 = var0 == null ? null : INSTANCE.prepared.energy().get(var0);
      return var2 != null ? var2 : of(var1);
   }

   public Envelopes.Prepared prepare(ResourceManager var1, ProfilerFiller var2) {
      HashMap var3 = new HashMap();
      HashMap var4 = new HashMap();
      JsonObject var5 = sounds(var1);
      if (var5 == null) {
         return new Envelopes.Prepared(var3, var4);
      } else {
         for (String var7 : EVENTS) {
            JsonObject var8 = var5.getAsJsonObject(var7);
            if (var8 != null) {
               float[] var9 = null;

               for (JsonElement var11 : var8.getAsJsonArray("sounds")) {
                  String var12 = var11.isJsonObject() ? var11.getAsJsonObject().get("name").getAsString() : var11.getAsString();
                  ResourceLocation var13 = new ResourceLocation(var12);
                  float[][] var14 = read(var1, var13);
                  if (var14 != null) {
                     var9 = var9 == null ? var14[0] : max(var9, var14[0]);
                     var4.put(var13, var14[1]);
                  }
               }

               if (var9 != null) {
                  var3.put(var7, var9);
               }
            }
         }

         return new Envelopes.Prepared(var3, var4);
      }
   }

   public void apply(Envelopes.Prepared var1, ResourceManager var2, ProfilerFiller var3) {
      this.prepared(var1);
   }

   Envelopes.Prepared prepared() {
      return this.prepared;
   }

   void prepared(Envelopes.Prepared var1) {
      this.prepared = new Envelopes.Prepared(Map.copyOf(var1.events()), Map.copyOf(var1.energy()));
   }

   @Nullable
   private static JsonObject sounds(ResourceManager var0) {
      Optional var1 = var0.getResource(Inbound.id("sounds.json"));
      if (var1.isEmpty()) {
         return null;
      } else {
         try {
            JsonObject var3;
            try (InputStreamReader var2 = new InputStreamReader(((Resource)var1.get()).open(), StandardCharsets.UTF_8)) {
               var3 = JsonParser.parseReader(var2).getAsJsonObject();
            }

            return var3;
         } catch (IOException | RuntimeException var7) {
            Inbound.LOG.warn("Blast sound envelopes: sounds.json unreadable: {}", var7.toString());
            return null;
         }
      }
   }

   @Nullable
   private static float[][] read(ResourceManager var0, ResourceLocation var1) {
      ResourceLocation var2 = new ResourceLocation(var1.getNamespace(), "sounds/" + var1.getPath() + ".ogg");
      Optional var3 = var0.getResource(var2);
      if (var3.isEmpty()) {
         return null;
      } else {
         try {
            float[][] var7;
            try (InputStream var4 = ((Resource)var3.get()).open()) {
               float[][] var5 = new float[1][];
               int var6 = Envelope.read(var4, var5);
               var7 = new float[][]{Envelope.of(var5[0], var6), Envelope.energy(var5[0], var6)};
            }

            return var7;
         } catch (IOException | RuntimeException var10) {
            Inbound.LOG.warn("Blast sound envelope of {} unreadable: {}", var2, var10.toString());
            return null;
         }
      }
   }

   static float[] max(float[] var0, float[] var1) {
      float[] var2 = new float[Math.max(var0.length, var1.length)];

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = Math.max(var3 < var0.length ? var0[var3] : 0.0F, var3 < var1.length ? var1[var3] : 0.0F);
      }

      return var2;
   }

   record Prepared(Map<String, float[]> events, Map<ResourceLocation, float[]> energy) {
   }
}
