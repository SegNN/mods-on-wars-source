package com.flpv.inbound.registry;

import com.flpv.inbound.Inbound;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockDataMap<T> {
   private final ResourceLocation id;
   private final Codec<T> codec;
   private volatile Map<ResourceLocation, T> blocks = Map.of();
   private volatile Map<ResourceLocation, T> tags = Map.of();

   BlockDataMap(ResourceLocation var1, Codec<T> var2) {
      this.id = var1;
      this.codec = var2;
   }

   ResourceLocation id() {
      return this.id;
   }

   public T get(BlockState var1) {
      ResourceLocation var2 = BuiltInRegistries.BLOCK.getKey(var1.getBlock());
      Object var3 = this.blocks.get(var2);
      if (var3 != null) {
         return (T)var3;
      } else {
         for (Entry var5 : this.tags.entrySet()) {
            if (var1.is(TagKey.create(Registries.BLOCK, (ResourceLocation)var5.getKey()))) {
               return (T)var5.getValue();
            }
         }

         return null;
      }
   }

   public Map<Block, T> entries() {
      LinkedHashMap var1 = new LinkedHashMap();
      this.tags
         .forEach(
            (var1x, var2) -> BuiltInRegistries.BLOCK
               .getTag(TagKey.create(Registries.BLOCK, var1x))
               .ifPresent(var2x -> var2x.forEach(var2xx -> var1.put((Block)var2xx.value(), var2)))
         );
      this.blocks.forEach((var1x, var2) -> {
         Block var3 = (Block)BuiltInRegistries.BLOCK.get(var1x);
         if (var3 != null) {
            var1.put(var3, var2);
         }
      });
      return var1;
   }

   void load(JsonObject var1) {
      LinkedHashMap var2 = new LinkedHashMap();
      LinkedHashMap var3 = new LinkedHashMap();
      JsonObject var4 = var1.getAsJsonObject("values");
      if (var4 != null) {
         var4.entrySet()
            .forEach(
               var3x -> {
                  String var4x = (String)var3x.getKey();
                  this.codec
                     .parse(JsonOps.INSTANCE, (JsonElement)var3x.getValue())
                     .resultOrPartial(var2xx -> Inbound.LOG.error("Invalid {} data map entry {}: {}", new Object[]{this.id, var4x, var2xx}))
                     .ifPresent(var3xx -> {
                        if (var4x.startsWith("#")) {
                           var3.put(new ResourceLocation(var4x.substring(1)), var3xx);
                        } else {
                           var2.put(new ResourceLocation(var4x), var3xx);
                        }
                     });
               }
            );
      }

      this.blocks = Map.copyOf(var2);
      this.tags = Map.copyOf(var3);
   }

   static final class Reload extends SimpleJsonResourceReloadListener {
      Reload() {
         super(new Gson(), "data_maps/block");
      }

      public void apply(Map<ResourceLocation, JsonElement> var1, ResourceManager var2, ProfilerFiller var3) {
         for (BlockDataMap var5 : ModDataMaps.ALL) {
            JsonElement var6 = (JsonElement)var1.get(var5.id());
            if (var6 != null && var6.isJsonObject()) {
               var5.load(var6.getAsJsonObject());
            }
         }
      }
   }
}
