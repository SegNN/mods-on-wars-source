package com.flpv.kit.client;

import com.flpv.kit.KitCamo;
import com.flpv.kit.KitData;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class KitChest {
   public static final KitChest.Cloth BARE = new KitChest.Cloth(null, null);
   public static final KitChest.Cloth COVERED = new KitChest.Cloth(null, null);
   private static final Map<BakedGeoModel, KitChest.Front> FRONTS = new IdentityHashMap<>();
   private static final Map<Item, KitChest.Cloth[]> CLOTHS = new IdentityHashMap<>();
   private static final Vector3f NORMAL = new Vector3f();
   private static final Vector3f POS = new Vector3f();
   private static final float IN = 0.06F;

   private KitChest() {
   }

   public static KitChest.Cloth of(Player var0) {
      Optional var1 = CuriosApi.getCuriosInventory(var0).resolve();
      if (var1.isEmpty()) {
         return BARE;
      } else {
         Optional var2 = ((ICuriosItemHandler)var1.get()).getStacksHandler(KitSlot.JACKET.curio);
         ItemStack var3 = var2.isPresent() && ((ICurioStacksHandler)var2.get()).getSlots() > 0
            ? ((ICurioStacksHandler)var2.get()).getStacks().getStackInSlot(0)
            : ItemStack.EMPTY;
         if (var3.getItem() instanceof KitWearItem) {
            KitChest.Cloth var5 = cloth(var3);
            return var5 == null ? COVERED : var5;
         } else {
            Optional var4 = ((ICuriosItemHandler)var1.get()).getStacksHandler(KitSlot.UNIFORM.curio);
            return var4.isPresent()
                  && ((ICurioStacksHandler)var4.get()).getSlots() > 0
                  && !((ICurioStacksHandler)var4.get()).getStacks().getStackInSlot(0).isEmpty()
               ? COVERED
               : BARE;
         }
      }
   }

   private static KitChest.Cloth cloth(ItemStack var0) {
      KitArmorRenderer var1 = KitClientItems.bodyRenderer(var0.getItem());
      BakedGeoModel var2 = var1 == null ? null : var1.baked(var0.getItem());
      if (var2 == null) {
         return null;
      } else {
         KitChest.Front var3 = FRONTS.get(var2);
         if (var3 == null) {
            if (FRONTS.containsKey(var2)) {
               return null;
            }

            FRONTS.put(var2, var3 = front(var2));
            CLOTHS.clear();
            if (var3 == null) {
               return null;
            }
         }

         KitCamo var4 = KitData.camo(var0);
         KitChest.Cloth[] var5 = CLOTHS.computeIfAbsent(var0.getItem(), var0x -> new KitChest.Cloth[KitCamo.values().length + 1]);
         int var6 = var4 == null ? var5.length - 1 : var4.ordinal();
         if (var5[var6] == null || var5[var6].front != var3) {
            var5[var6] = new KitChest.Cloth(((KitModelItem)var0.getItem()).piece().texture(var4), var3);
         }

         return var5[var6];
      }
   }

   private static KitChest.Front front(BakedGeoModel var0) {
      GeoBone var1 = (GeoBone)var0.getBone("armorBody").orElse(null);
      if (var1 == null) {
         return null;
      } else {
         KitChest.Front var2 = null;
         float var3 = 0.0F;

         for (GeoCube var5 : var1.getCubes()) {
            for (GeoQuad var9 : var5.quads()) {
               if (var9 != null && var9.direction() == Direction.NORTH) {
                  float var10 = Float.MAX_VALUE;
                  float var11 = -Float.MAX_VALUE;
                  float var12 = Float.MAX_VALUE;
                  float var13 = -Float.MAX_VALUE;
                  float var14 = 0.0F;
                  float var15 = 0.0F;
                  float var16 = 0.0F;
                  float var17 = 0.0F;
                  float var18 = 0.0F;

                  for (GeoVertex var22 : var9.vertices()) {
                     float var23 = -16.0F * var22.position().x();
                     float var24 = 24.0F - 16.0F * var22.position().y();
                     if (var23 < var10) {
                        var10 = var23;
                        var14 = var22.texU();
                     }

                     if (var23 > var11) {
                        var11 = var23;
                        var15 = var22.texU();
                     }

                     if (var24 < var12) {
                        var12 = var24;
                        var16 = var22.texV();
                     }

                     if (var24 > var13) {
                        var13 = var24;
                        var17 = var22.texV();
                     }

                     var18 = 16.0F * var22.position().z();
                  }

                  float var25 = (var11 - var10) * (var13 - var12);
                  if (!(var25 <= var3)) {
                     var3 = var25;
                     var2 = new KitChest.Front(var10, var11, var12, var13, var18, var14, var15, var16, var17);
                  }
               }
            }
         }

         return var3 > 40.0F ? var2 : null;
      }
   }

   public static void render(KitChest.Cloth var0, float var1, float var2, float var3, PoseStack var4, VertexConsumer var5, int var6, int var7) {
      KitChest.Front var8 = var0.front;
      Matrix4f var9 = var4.last().pose();
      Matrix3f var10 = var4.last().normal();
      float var11 = var8.x0 + 0.06F;
      float var12 = var8.x1 - 0.06F;
      float var13 = var8.u(var11);
      float var14 = var8.u(var12);
      float var15 = var8.v(var1);
      float var16 = var8.v(var1 + var2);
      float var17 = var8.v(var1 + var2 + Math.min(var3, 2.5F));
      float var18 = Math.min(1.5F, var3);
      float var19 = var8.u(var11 + var18);
      float var20 = var8.u(var12 - var18);
      normal(var10, 0.0F, 0.0F, -1.0F);
      put(var5, var9, var6, var7, var11, 0.0F, 0.0F, var13, var15);
      put(var5, var9, var6, var7, var12, 0.0F, 0.0F, var14, var15);
      put(var5, var9, var6, var7, var12, var2, 0.0F, var14, var16);
      put(var5, var9, var6, var7, var11, var2, 0.0F, var13, var16);
      normal(var10, 0.0F, 1.0F, 0.0F);
      put(var5, var9, var6, var7, var11, var2, 0.0F, var13, var16);
      put(var5, var9, var6, var7, var12, var2, 0.0F, var14, var16);
      put(var5, var9, var6, var7, var12, var2, var3, var14, var17);
      put(var5, var9, var6, var7, var11, var2, var3, var13, var17);
      normal(var10, -1.0F, 0.0F, 0.0F);
      put(var5, var9, var6, var7, var11, 0.0F, var3, var19, var15);
      put(var5, var9, var6, var7, var11, 0.0F, 0.0F, var13, var15);
      put(var5, var9, var6, var7, var11, var2, 0.0F, var13, var16);
      put(var5, var9, var6, var7, var11, var2, var3, var19, var16);
      normal(var10, 1.0F, 0.0F, 0.0F);
      put(var5, var9, var6, var7, var12, 0.0F, 0.0F, var14, var15);
      put(var5, var9, var6, var7, var12, 0.0F, var3, var20, var15);
      put(var5, var9, var6, var7, var12, var2, var3, var20, var16);
      put(var5, var9, var6, var7, var12, var2, 0.0F, var14, var16);
   }

   private static void normal(Matrix3f var0, float var1, float var2, float var3) {
      NORMAL.set(var1, var2, var3).mul(var0);
   }

   private static void put(VertexConsumer var0, Matrix4f var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8) {
      POS.set(var4 / 16.0F, var5 / 16.0F, var6 / 16.0F).mulPosition(var1);
      var0.vertex(POS.x(), POS.y(), POS.z())
         .color(1.0F, 1.0F, 1.0F, 1.0F)
         .uv(var7, var8)
         .overlayCoords(var3)
         .uv2(var2)
         .normal(NORMAL.x(), NORMAL.y(), NORMAL.z())
         .endVertex();
   }

   public record Cloth(ResourceLocation texture, KitChest.Front front) {
      public float z() {
         return this.front.z;
      }
   }

   private record Front(float x0, float x1, float y0, float y1, float z, float u0, float u1, float v0, float v1) {
      float u(float var1) {
         return this.u0 + (this.u1 - this.u0) * Math.max(0.0F, Math.min(1.0F, (var1 - this.x0) / (this.x1 - this.x0)));
      }

      float v(float var1) {
         return this.v0 + (this.v1 - this.v0) * Math.max(0.0F, Math.min(1.0F, (var1 - this.y0) / (this.y1 - this.y0)));
      }
   }
}
