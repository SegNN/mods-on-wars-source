package com.flpv.client.gunskin;

import com.flpv.FLPV;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.GunDisplayInstance;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class GunSkinRender {
   @SuppressWarnings("unchecked")
   private static final Function<ResourceLocation, RenderType>[] CHANNELS = new Function[]{
      (Function<ResourceLocation, RenderType>)RenderType::entityCutout,
      (Function<ResourceLocation, RenderType>)RenderType::entityCutoutNoCull,
      (Function<ResourceLocation, RenderType>)RenderType::entityTranslucent,
      (Function<ResourceLocation, RenderType>)RenderType::entityTranslucentCull,
      (Function<ResourceLocation, RenderType>)RenderType::itemEntityTranslucentCull,
      (Function<ResourceLocation, RenderType>)RenderType::entitySolid,
      (Function<ResourceLocation, RenderType>)RenderType::entityCutoutNoCullZOffset,
      (Function<ResourceLocation, RenderType>)RenderType::entitySmoothCutout
   };
   private static final int NONE = -1;
   private static final IdentityHashMap<RenderType, Integer> CHANNEL_OF = new IdentityHashMap<>();
   private static volatile RenderType pickType;
   private static final Set<RenderType> MADE = Collections.newSetFromMap(new IdentityHashMap<>());
   private static final Set<String> UNMATCHED = ConcurrentHashMap.newKeySet();
   private static final Set<String> WHY = new HashSet<>();

   private GunSkinRender() {
   }

   public static boolean skinNear(ItemStack var0, ItemDisplayContext var1, PoseStack var2) {
      if (var0 == null || !var0.hasTag() || !var0.getTag().contains("FlpvSkin")) {
         return false;
      } else if (var1 == null || var1.firstPerson() || var1 == ItemDisplayContext.GUI || var1 == ItemDisplayContext.FIXED || var1 == ItemDisplayContext.NONE) {
         return true;
      } else if (var2 == null) {
         return true;
      } else {
         Matrix4f var3 = var2.last().pose();
         float var4 = var3.m30();
         float var5 = var3.m31();
         float var6 = var3.m32();
         return var4 * var4 + var5 * var5 + var6 * var6 < 576.0F;
      }
   }

   public static RenderType apply(RenderType var0, ItemStack var1) {
      if (var0 != null && MADE.contains(var0)) {
         return var0;
      } else {
         try {
            CompoundTag var2 = var1.getTag();
            if (var2 == null) {
               return var0;
            } else {
               String var3 = var2.getString("FlpvSkin");
               if (var3.isEmpty()) {
                  return var0;
               } else {
                  RenderType var4 = pickType;
                  if (var4 != null && "gs__edit".equals(var3)) {
                     return var4;
                  } else {
                     ResourceLocation var5 = GunSkinClient.textureOf(var3);
                     if (var5 == null) {
                        why(var3, "no texture for the skin yet");
                        return var0;
                     } else {
                        Optional var6 = TimelessAPI.getGunDisplay(var1);
                        if (var6.isEmpty()) {
                           why(var3, "no gun display for the stack");
                           return var0;
                        } else {
                           ResourceLocation var7 = ((GunDisplayInstance)var6.get()).getModelTexture();
                           if (var7 == null) {
                              why(var3, "the gun display has no model texture");
                              return var0;
                           } else {
                              int var8 = channelOf(var0, var7);
                              if (var8 == -1) {
                                 if (UNMATCHED.size() < 400 && UNMATCHED.add(var3 + "|" + var7)) {
                                    why(var3, "the render type " + var0 + " of the gun is none of the known channels (texture " + var7 + ")");
                                 }

                                 return var0;
                              } else {
                                 RenderType var9 = CHANNELS[var8].apply(var5);
                                 if (MADE.size() > 512) {
                                    MADE.clear();
                                 }

                                 MADE.add(var9);
                                 return var9;
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Throwable var10) {
            why("?", "error " + var10);
            return var0;
         }
      }
   }

   private static void why(String var0, String var1) {
      synchronized (WHY) {
         if (WHY.size() > 200) {
            WHY.clear();
         }

         if (WHY.add(var0 + "|" + var1)) {
            FLPV.LOGGER.info("Gun skin {}: drawn without the skin: {}", var0, var1);
         }
      }
   }

   private static int channelOf(RenderType var0, ResourceLocation var1) {
      synchronized (CHANNEL_OF) {
         Integer var3 = CHANNEL_OF.get(var0);
         if (var3 != null) {
            return var3;
         } else {
            int var4 = -1;

            for (int var5 = 0; var5 < CHANNELS.length && var4 == -1; var5++) {
               if (CHANNELS[var5].apply(var1) == var0) {
                  var4 = var5;
               }
            }

            if (CHANNEL_OF.size() > 256) {
               CHANNEL_OF.clear();
            }

            CHANNEL_OF.put(var0, var4);
            return var4;
         }
      }
   }

   public static RenderType pickTypeFor(ResourceLocation var0) {
      return RenderType.create(
         "flpv_gunpick",
         DefaultVertexFormat.NEW_ENTITY,
         Mode.QUADS,
         256,
         false,
         false,
         CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getRendertypeEyesShader))
            .setTextureState(new TextureStateShard(var0, false, false))
            .setCullState(new CullStateShard(false))
            .createCompositeState(false)
      );
   }

   public static void setPick(RenderType var0) {
      pickType = var0;
   }
}
