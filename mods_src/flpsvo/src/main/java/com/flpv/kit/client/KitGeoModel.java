package com.flpv.kit.client;

import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitPiece;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

public class KitGeoModel<T extends Item & GeoAnimatable & KitModelItem> extends GeoModel<T> {
   public static final ResourceLocation NO_ANIMATION = new ResourceLocation("flpv", "animations/kit/none.animation.json");
   public static final String PIECE_BONE = "kit_piece";
   private static final Map<BakedGeoModel, float[]> BOUNDS = new IdentityHashMap<>();
   private KitPiece geoOf;
   private ResourceLocation geo;

   public ResourceLocation getModelResource(T var1) {
      KitPiece var2 = ((KitModelItem)var1).piece();
      if (var2 != this.geoOf) {
         this.geo = var2.geoLocation();
         this.geoOf = var2;
      }

      return this.geo;
   }

   public ResourceLocation getTextureResource(T var1) {
      return ((KitModelItem)var1).piece().texture(null);
   }

   public ResourceLocation getAnimationResource(T var1) {
      return NO_ANIMATION;
   }

   public static void place(BakedGeoModel var0, float[] var1, boolean var2, boolean var3) {
      GeoBone var4 = (GeoBone)var0.getBone("kit_piece").orElse(null);
      if (var4 != null) {
         var4.setPosX(var1[0]);
         var4.setPosY(var1[1]);
         var4.setPosZ(var1[2]);
         var4.setScaleX(var2 ? -1.0F : 1.0F);
         var4.setScaleY(1.0F);
         var4.setScaleZ(var3 ? -1.0F : 1.0F);
         var4.markPositionAsChanged();
         var4.markScaleAsChanged();
      }
   }

   public static float[] bounds(BakedGeoModel var0) {
      return BOUNDS.computeIfAbsent(var0, var0x -> {
         float[] var1 = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

         for (GeoBone var3 : var0x.topLevelBones()) {
            grow(var3, var1);
         }

         return var1[0] > var1[3] ? new float[]{-0.25F, 0.0F, -0.25F, 0.25F, 0.5F, 0.25F} : var1;
      });
   }

   private static void grow(GeoBone var0, float[] var1) {
      for (GeoCube var3 : var0.getCubes()) {
         for (GeoQuad var7 : var3.quads()) {
            if (var7 != null) {
               for (GeoVertex var11 : var7.vertices()) {
                  float var12 = var11.position().x();
                  float var13 = var11.position().y();
                  float var14 = var11.position().z();
                  var1[0] = Math.min(var1[0], var12);
                  var1[1] = Math.min(var1[1], var13);
                  var1[2] = Math.min(var1[2], var14);
                  var1[3] = Math.max(var1[3], var12);
                  var1[4] = Math.max(var1[4], var13);
                  var1[5] = Math.max(var1[5], var14);
               }
            }
         }
      }

      for (GeoBone var16 : var0.getChildBones()) {
         grow(var16, var1);
      }
   }

   public static boolean mirrored(float var0, float var1) {
      return Math.abs(var0) > 0.5F && Math.abs(var1) > 0.5F && Math.signum(var0) != Math.signum(var1);
   }

   static Vec3 center(float[] var0) {
      return new Vec3((var0[0] + var0[3]) / 2.0F, (var0[1] + var0[4]) / 2.0F, (var0[2] + var0[5]) / 2.0F);
   }
}
