package com.flpv.kit.client;

import com.flpv.FLPV;
import com.flpv.client.diag.ClientFaults;
import com.flpv.client.look.ClientLook;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import top.theillusivec4.curios.api.CuriosApi;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class KitBodyRender {
   public static boolean preview;
   private static final boolean[] SAVED = new boolean[10];
   private static final Map<String, ResourceLocation> NAKED = new HashMap<>();
   private static final int LO = -6;
   private static final int HI = 4;

   private KitBodyRender() {
   }

   private static boolean undressed(Player var0) {
      return preview && var0 == Minecraft.getInstance().player;
   }

   @SubscribeEvent
   public static void pre(Pre var0) {
      PlayerModel var1 = (PlayerModel)var0.getRenderer().getModel();
      Player var2 = var0.getEntity();
      save(var1);
      if (undressed(var2)) {
         var1.body.visible = var1.leftArm.visible = var1.rightArm.visible = var1.leftLeg.visible = var1.rightLeg.visible = false;
         var1.jacket.visible = var1.leftSleeve.visible = var1.rightSleeve.visible = var1.leftPants.visible = var1.rightPants.visible = false;
      } else {
         if (wearsJacket(var2)) {
            var1.jacket.visible = var1.leftSleeve.visible = var1.rightSleeve.visible = false;
         }

         if (var2.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof KitArmorItem || var2.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof KitArmorItem) {
            var1.leftPants.visible = var1.rightPants.visible = false;
         }
      }
   }

   @SubscribeEvent
   public static void post(Post var0) {
      PlayerModel var1 = (PlayerModel)var0.getRenderer().getModel();
      restore(var1);
      if (var0.getEntity() instanceof AbstractClientPlayer var2 && undressed(var2)) {
         ResourceLocation var16 = naked(var2.getSkinTextureLocation(), "slim".equals(var2.getModelName()));
         if (var16 != null) {
            PoseStack var4 = var0.getPoseStack();
            var4.pushPose();
            float var5 = Mth.rotLerp(var0.getPartialTick(), var2.yBodyRotO, var2.yBodyRot);
            var4.mulPose(Axis.YP.rotationDegrees(180.0F - var5));
            var4.scale(-1.0F, -1.0F, 1.0F);
            float var6 = 0.9375F * ClientLook.renderScale(var2);
            var4.scale(var6, var6, var6);
            var4.translate(0.0F, -1.501F, 0.0F);
            VertexConsumer var7 = var0.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(var16));
            int var8 = var0.getPackedLight();
            var1.body.render(var4, var7, var8, OverlayTexture.NO_OVERLAY);
            var1.leftArm.render(var4, var7, var8, OverlayTexture.NO_OVERLAY);
            var1.rightArm.render(var4, var7, var8, OverlayTexture.NO_OVERLAY);
            float var9 = !(var2.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof KitArmorItem)
                  && !(var2.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof KitArmorItem)
               ? 1.0F
               : 0.9F;

            for (ModelPart var13 : new ModelPart[]{var1.leftLeg, var1.rightLeg}) {
               float var14 = var13.xScale;
               float var15 = var13.zScale;
               var13.xScale = var14 * var9;
               var13.zScale = var15 * var9;
               var13.render(var4, var7, var8, OverlayTexture.NO_OVERLAY);
               var13.xScale = var14;
               var13.zScale = var15;
            }

            var4.popPose();
         }
      }
   }

   static boolean wearsJacket(Player var0) {
      return CuriosApi.getCuriosInventory(var0)
         .resolve()
         .flatMap(var0x -> var0x.getStacksHandler(KitSlot.JACKET.curio))
         .map(var0x -> var0x.getSlots() > 0 && var0x.getStacks().getStackInSlot(0).getItem() instanceof KitWearItem)
         .orElse(false);
   }

   private static void save(PlayerModel<?> var0) {
      boolean[] var1 = new boolean[]{
         var0.body.visible,
         var0.leftArm.visible,
         var0.rightArm.visible,
         var0.leftLeg.visible,
         var0.rightLeg.visible,
         var0.jacket.visible,
         var0.leftSleeve.visible,
         var0.rightSleeve.visible,
         var0.leftPants.visible,
         var0.rightPants.visible
      };
      System.arraycopy(var1, 0, SAVED, 0, var1.length);
   }

   private static void restore(PlayerModel<?> var0) {
      var0.body.visible = SAVED[0];
      var0.leftArm.visible = SAVED[1];
      var0.rightArm.visible = SAVED[2];
      var0.leftLeg.visible = SAVED[3];
      var0.rightLeg.visible = SAVED[4];
      var0.jacket.visible = SAVED[5];
      var0.leftSleeve.visible = SAVED[6];
      var0.rightSleeve.visible = SAVED[7];
      var0.leftPants.visible = SAVED[8];
      var0.rightPants.visible = SAVED[9];
   }

   private static ResourceLocation naked(ResourceLocation var0, boolean var1) {
      String var2 = var0 + (var1 ? "#slim" : "#wide");
      ResourceLocation var3 = NAKED.get(var2);
      if (var3 != null) {
         return var3;
      } else {
         Minecraft var4 = Minecraft.getInstance();
         AbstractTexture var5 = var4.getTextureManager().getTexture(var0);
         RenderSystem.bindTexture(var5.getId());
         int var7 = GL11.glGetTexLevelParameteri(3553, 0, 4096);
         int var8 = GL11.glGetTexLevelParameteri(3553, 0, 4097);
         int var6;
         if (var7 >= 64 && var8 >= 32 && var7 <= 1024 && var8 <= 1024) {
            var6 = readTone(var7, var8);
         } else {
            var6 = -3762560;
         }

         ResourceLocation var9 = new ResourceLocation("flpv", "textures/kit/body_shade_" + (var1 ? "slim" : "wide") + ".png");

         NativeImage var10;
         try (InputStream var11 = var4.getResourceManager().getResourceOrThrow(var9).open()) {
            NativeImage var12 = NativeImage.read(var11);

            try {
               int[][] var13 = new int[][]{null, skinRamp(var6), flatRamp(-12828870), flatRamp(-14013399)};
               var10 = new NativeImage(var12.getWidth(), var12.getHeight(), true);

               for (int var14 = 0; var14 < var12.getHeight(); var14++) {
                  for (int var15 = 0; var15 < var12.getWidth(); var15++) {
                     int var16 = var12.getPixelRGBA(var15, var14);
                     int var17 = var16 & 0xFF;
                     int var18 = Mth.clamp((var16 >> 8 & 0xFF) - 8, -6, 4);
                     var10.setPixelRGBA(var15, var14, var16 >>> 24 != 0 && var17 >= 1 && var17 <= 3 ? abgr(var13[var17][var18 - -6]) : 0);
                  }
               }
            } catch (Throwable var21) {
               if (var12 != null) {
                  try {
                     var12.close();
                  } catch (Throwable var20) {
                     var21.addSuppressed(var20);
                  }
               }

               throw var21;
            }

            if (var12 != null) {
               var12.close();
            }
         } catch (IOException var23) {
            FLPV.LOGGER.warn("kit: no body shade map {}", var9, var23);
            return null;
         }

         ResourceLocation var24 = new ResourceLocation("flpv", "kit_naked/" + Integer.toHexString(var2.hashCode()));
         var4.getTextureManager().register(var24, new DynamicTexture(var10));
         if (NAKED.size() > 24) {
            NAKED.values().forEach(var4.getTextureManager()::release);
            NAKED.clear();
         }

         NAKED.put(var2, var24);
         return var24;
      }
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static int readTone(int var0, int var1) {
      int[] var2 = new int[]{3330, 3331, 3332, 3333};
      int[] var3 = new int[var2.length];
      int var4 = GL11.glGetInteger(35053);

      for (int var5 = 0; var5 < var2.length; var5++) {
         var3[var5] = GL11.glGetInteger(var2[var5]);
      }

      boolean var14 = false /* VF: Semaphore variable */;

      int var21;
      label144: {
         try {
            var14 = true;
            NativeImage var19 = new NativeImage(var0, var1, true);

            try {
               GL15.glBindBuffer(35051, 0);

               for (int var20 = 0; var20 < var2.length; var20++) {
                  GL11.glPixelStorei(var2[var20], var20 == 3 ? 4 : 0);
               }

               var19.downloadTexture(0, false);
               var21 = faceTone(var19, var0 / 64);
            } catch (Throwable var16) {
               try {
                  var19.close();
               } catch (Throwable var15) {
                  var16.addSuppressed(var15);
               }

               throw var16;
            }

            var19.close();
            var14 = false;
            break label144;
         } catch (RuntimeException var17) {
            ClientFaults.caught("locker.skin", var17);
            var21 = -3762560;
            var14 = false;
         } finally {
            if (var14) {
               GL15.glBindBuffer(35051, var4);

               for (int var9 = 0; var9 < var2.length; var9++) {
                  GL11.glPixelStorei(var2[var9], var3[var9]);
               }
            }
         }

         GL15.glBindBuffer(35051, var4);

         for (int var7 = 0; var7 < var2.length; var7++) {
            GL11.glPixelStorei(var2[var7], var3[var7]);
         }

         return var21;
      }

      GL15.glBindBuffer(35051, var4);

      for (int var22 = 0; var22 < var2.length; var22++) {
         GL11.glPixelStorei(var2[var22], var3[var22]);
      }

      return var21;
   }

   private static int[] skinRamp(int var0) {
      float[] var1 = Color.RGBtoHSB(var0 >> 16 & 0xFF, var0 >> 8 & 0xFF, var0 & 0xFF, null);
      int[] var2 = new int[11];

      for (int var3 = -6; var3 <= 4; var3++) {
         float var4 = var1[0] + (var3 > 0 ? 0.005F : 0.008F) * var3;
         float var5 = Mth.clamp(var1[1] * (1.0F - 0.05F * var3), 0.0F, 1.0F);
         float var6 = Math.min(1.0F, var1[2] * (float)Math.pow(1.045, var3));
         var2[var3 - -6] = 0xFF000000 | Color.HSBtoRGB(var4 - (float)Math.floor(var4), var5, var6) & 16777215;
      }

      return var2;
   }

   private static int[] flatRamp(int var0) {
      int[] var1 = new int[11];

      for (int var2 = -6; var2 <= 4; var2++) {
         var1[var2 - -6] = shade(var0, (float)Math.pow(1.06, var2));
      }

      return var1;
   }

   private static int faceTone(NativeImage var0, int var1) {
      HashMap<Integer, Integer> var2 = new HashMap<>();
      var1 = Math.max(1, var1);

      for (int var3 = 13; var3 < 16; var3++) {
         for (int var4 = 8; var4 < 16; var4++) {
            int var5 = argb(var0.getPixelRGBA(var4 * var1, var3 * var1));
            if (var5 >>> 24 > 200) {
               var2.merge(var5 | 0xFF000000, var4 != 8 && var4 != 15 ? 1 : 2, Integer::sum);
            }
         }
      }

      return var2.entrySet().stream().max(Entry.comparingByValue()).map(Entry::getKey).orElse(-3762560);
   }

   private static int shade(int var0, float var1) {
      int var2 = Math.min(255, Math.round((var0 >> 16 & 0xFF) * var1));
      int var3 = Math.min(255, Math.round((var0 >> 8 & 0xFF) * var1));
      int var4 = Math.min(255, Math.round((var0 & 0xFF) * var1));
      return 0xFF000000 | var2 << 16 | var3 << 8 | var4;
   }

   private static int abgr(int var0) {
      return var0 & -16711936 | var0 >> 16 & 0xFF | (var0 & 0xFF) << 16;
   }

   private static int argb(int var0) {
      return abgr(var0);
   }
}
