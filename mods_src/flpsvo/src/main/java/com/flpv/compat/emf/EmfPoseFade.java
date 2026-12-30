package com.flpv.compat.emf;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class EmfPoseFade {
   private static final float TAU_SECONDS = 0.07F;
   private static final float MAX_FRAME_SECONDS = 0.1F;
   private static final float CUT_ROTATION_SPEED = 45.0F;
   private static final float CUT_TRANSLATION_SPEED = 60.0F;
   private static final float DONE_WEIGHT = 0.02F;
   private static final float PI = (float) Math.PI;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final Map<UUID, Map<String, EmfPoseFade.PartFade>> STATES = new HashMap<>();
   private static float lastFrameMarker = Float.NaN;
   private static long lastFrameNanos;
   private static float frameSeconds;
   private static long frameId;

   private EmfPoseFade() {
   }

   public static boolean claim(UUID var0) {
      if (!EmfPoseCompat.FADE) {
         STATES.remove(var0);
         return false;
      } else {
         return true;
      }
   }

   public static boolean isActive(UUID var0) {
      return !STATES.isEmpty() && STATES.containsKey(var0);
   }

   public static void beginFrame(float var0) {
      if (var0 != lastFrameMarker) {
         lastFrameMarker = var0;
         frameId++;
         long var1 = System.nanoTime();
         long var3 = lastFrameNanos;
         lastFrameNanos = var1;
         if (var3 == 0L) {
            frameSeconds = 0.0F;
         } else {
            float var5 = (float)(var1 - var3) / 1.0E9F;
            boolean var6 = var5 <= 0.0F || var5 > 0.1F || Minecraft.getInstance().isPaused();
            frameSeconds = var6 ? 0.0F : var5;
         }
      }
   }

   public static void applyPart(UUID var0, String var1, ModelPart var2, EmfPose var3) {
      if (var3.rotationOnly) {
         blend(var0, var1, var2, var3, var3.xRot, var3.yRot, var3.zRot, false, 0.0F, 0.0F, 0.0F);
      } else {
         float var4 = var2.xScale;
         float var5 = var2.yScale;
         float var6 = var2.zScale;
         blend(var0, var1, var2, var3, var3.xRot, var3.yRot, var3.zRot, true, var3.x, var3.y, var3.z);
         applyScaleAndVisibility(var2, var3, var4, var5, var6);
      }
   }

   private static void applyScaleAndVisibility(ModelPart var0, EmfPose var1, float var2, float var3, float var4) {
      if (var1.selfBlended && var1.weight < 1.0F) {
         var0.xScale = lerp(var2, var1.xScale, var1.weight);
         var0.yScale = lerp(var3, var1.yScale, var1.weight);
         var0.zScale = lerp(var4, var1.zScale, var1.weight);
         if (var1.weight >= 0.5F) {
            var0.visible = var1.visible;
            var0.skipDraw = var1.skipDraw;
         }
      } else {
         var0.xScale = var1.xScale;
         var0.yScale = var1.yScale;
         var0.zScale = var1.zScale;
         var0.visible = var1.visible;
         var0.skipDraw = var1.skipDraw;
      }
   }

   public static void applyArm(UUID var0, String var1, ModelPart var2, EmfPose var3, @Nullable Vector3f var4) {
      if (var4 == null) {
         blend(var0, var1, var2, var3, var3.xRot, var3.yRot, var3.zRot, false, 0.0F, 0.0F, 0.0F);
      } else {
         blend(var0, var1, var2, var3, var3.xRot, var3.yRot, var3.zRot, true, var3.x + var4.x, var3.y + var4.y, var3.z + var4.z);
         var2.xScale = var3.xScale;
         var2.yScale = var3.yScale;
         var2.zScale = var3.zScale;
         var2.visible = var3.visible;
      }
   }

   public static void fadeReleased(UUID var0, Map<String, ? extends ModelPart> var1) {
      Map var2 = STATES.get(var0);
      if (var2 != null) {
         Iterator var3 = var2.entrySet().iterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            EmfPoseFade.PartFade var5 = (EmfPoseFade.PartFade)var4.getValue();
            if (var5.posedFrame != frameId) {
               ModelPart var6 = (ModelPart)var1.get(var4.getKey());
               if (var6 == null) {
                  var3.remove();
               } else {
                  var5.sourceWeight = Float.NaN;
                  emit(var5, var6, false, 0.0F, 0.0F, 0.0F, var5.blendsPosition, 0.0F, 0.0F, 0.0F);
                  if (!var5.posed && var5.weight <= 0.02F) {
                     var3.remove();
                  }
               }
            }
         }

         if (var2.isEmpty()) {
            STATES.remove(var0);
         }
      }
   }

   public static void copyBlended(UUID var0, String var1, ModelPart var2) {
      Map var3 = STATES.get(var0);
      if (var3 != null) {
         EmfPoseFade.PartFade var4 = (EmfPoseFade.PartFade)var3.get(var1);
         if (var4 != null) {
            var2.xRot = var4.outXRot;
            var2.yRot = var4.outYRot;
            var2.zRot = var4.outZRot;
            if (var4.blendsPosition) {
               var2.x = var4.outX;
               var2.y = var4.outY;
               var2.z = var4.outZ;
            }
         }
      }
   }

   public static void retainOnly(Collection<UUID> var0) {
      STATES.keySet().retainAll(var0);
   }

   private static void blend(
      UUID var0, String var1, ModelPart var2, EmfPose var3, float var4, float var5, float var6, boolean var7, float var8, float var9, float var10
   ) {
      EmfPoseFade.PartFade var11 = STATES.computeIfAbsent(var0, var0x -> new HashMap<>()).computeIfAbsent(var1, var0x -> new EmfPoseFade.PartFade());
      var11.sourceWeight = var3.selfBlended ? var3.weight : Float.NaN;
      emit(var11, var2, true, var4, var5, var6, var7, var8, var9, var10);
   }

   private static void emit(
      EmfPoseFade.PartFade var0, ModelPart var1, boolean var2, float var3, float var4, float var5, boolean var6, float var7, float var8, float var9
   ) {
      if (var2) {
         var0.posedFrame = frameId;
      }

      if (var0.frame != frameId) {
         var0.frame = frameId;
         if (var2 && !Float.isNaN(var0.sourceWeight)) {
            if (!var0.selfBlended && (var0.posed || var0.weight > 0.02F)) {
               var0.handoverXRot = var0.outXRot;
               var0.handoverYRot = var0.outYRot;
               var0.handoverZRot = var0.outZRot;
               var0.handoverX = var0.outX;
               var0.handoverY = var0.outY;
               var0.handoverZ = var0.outZ;
               var0.handover = 0.0F;
            }

            var0.selfBlended = true;
            var0.blendsPosition = var6;
            var0.baseIsLive = true;
            var0.poseXRot = var3;
            var0.poseYRot = var4;
            var0.poseZRot = var5;
            if (var6) {
               var0.poseX = var7;
               var0.poseY = var8;
               var0.poseZ = var9;
            }

            var0.posed = true;
            var0.weight = var0.sourceWeight;
         } else if (var2) {
            var0.selfBlended = false;
            var0.handover = 1.0F;
            if (var6 != var0.blendsPosition) {
               var0.blendsPosition = var6;
               var0.baseIsLive = true;
               var0.weight = 0.0F;
            } else if (!var0.posed) {
               if (var0.weight > 0.0F) {
                  freezeBase(var0);
               } else {
                  var0.baseIsLive = true;
               }

               var0.weight = 0.0F;
            } else if (isCut(var0, var3, var4, var5, var6, var7, var8, var9)) {
               freezeBase(var0);
               var0.weight = 0.0F;
            }

            var0.poseXRot = var3;
            var0.poseYRot = var4;
            var0.poseZRot = var5;
            if (var6) {
               var0.poseX = var7;
               var0.poseY = var8;
               var0.poseZ = var9;
            }

            var0.posed = true;
         } else if (var0.posed && var0.selfBlended) {
            var0.selfBlended = false;
            var0.posed = false;
         } else if (var0.posed) {
            var0.selfBlended = false;
            var0.handover = 1.0F;
            var0.poseXRot = var0.outXRot;
            var0.poseYRot = var0.outYRot;
            var0.poseZRot = var0.outZRot;
            var0.poseX = var0.outX;
            var0.poseY = var0.outY;
            var0.poseZ = var0.outZ;
            var0.baseIsLive = true;
            var0.weight = 1.0F;
            var0.posed = false;
         }

         float var10 = 1.0F - (float)Math.exp(-frameSeconds / 0.07F);
         if (!var2 || Float.isNaN(var0.sourceWeight)) {
            var0.weight = var0.weight + ((var0.posed ? 1.0F : 0.0F) - var0.weight) * var10;
         }

         if (var0.handover < 1.0F) {
            var0.handover = var0.handover + (1.0F - var0.handover) * var10;
            if (var0.handover > 0.98F) {
               var0.handover = 1.0F;
            }
         }
      }

      float var11 = var0.weight;
      var0.outXRot = lerpAngle(var0.baseIsLive ? var1.xRot : var0.baseXRot, var0.poseXRot, var11);
      var0.outYRot = lerpAngle(var0.baseIsLive ? var1.yRot : var0.baseYRot, var0.poseYRot, var11);
      var0.outZRot = lerpAngle(var0.baseIsLive ? var1.zRot : var0.baseZRot, var0.poseZRot, var11);
      if (var0.handover < 1.0F) {
         var0.outXRot = lerpAngle(var0.handoverXRot, var0.outXRot, var0.handover);
         var0.outYRot = lerpAngle(var0.handoverYRot, var0.outYRot, var0.handover);
         var0.outZRot = lerpAngle(var0.handoverZRot, var0.outZRot, var0.handover);
      }

      var1.xRot = var0.outXRot;
      var1.yRot = var0.outYRot;
      var1.zRot = var0.outZRot;
      if (var0.blendsPosition) {
         var0.outX = lerp(var0.baseIsLive ? var1.x : var0.baseX, var0.poseX, var11);
         var0.outY = lerp(var0.baseIsLive ? var1.y : var0.baseY, var0.poseY, var11);
         var0.outZ = lerp(var0.baseIsLive ? var1.z : var0.baseZ, var0.poseZ, var11);
         if (var0.handover < 1.0F) {
            var0.outX = lerp(var0.handoverX, var0.outX, var0.handover);
            var0.outY = lerp(var0.handoverY, var0.outY, var0.handover);
            var0.outZ = lerp(var0.handoverZ, var0.outZ, var0.handover);
         }

         var1.x = var0.outX;
         var1.y = var0.outY;
         var1.z = var0.outZ;
      }
   }

   private static void freezeBase(EmfPoseFade.PartFade var0) {
      var0.baseXRot = var0.outXRot;
      var0.baseYRot = var0.outYRot;
      var0.baseZRot = var0.outZRot;
      var0.baseX = var0.outX;
      var0.baseY = var0.outY;
      var0.baseZ = var0.outZ;
      var0.baseIsLive = false;
   }

   private static boolean isCut(EmfPoseFade.PartFade var0, float var1, float var2, float var3, boolean var4, float var5, float var6, float var7) {
      if (frameSeconds <= 0.0F) {
         return false;
      } else {
         float var8 = 45.0F * frameSeconds;
         if (Math.abs(wrap(var1 - var0.poseXRot)) > var8 || Math.abs(wrap(var2 - var0.poseYRot)) > var8 || Math.abs(wrap(var3 - var0.poseZRot)) > var8) {
            return true;
         } else if (!var4) {
            return false;
         } else {
            float var9 = 60.0F * frameSeconds;
            return Math.abs(var5 - var0.poseX) > var9 || Math.abs(var6 - var0.poseY) > var9 || Math.abs(var7 - var0.poseZ) > var9;
         }
      }
   }

   private static float lerpAngle(float var0, float var1, float var2) {
      if (Float.isFinite(var0) && Float.isFinite(var1)) {
         return var0 + wrap(var1 - var0) * var2;
      } else {
         return Float.isFinite(var1) ? var1 : 0.0F;
      }
   }

   private static float lerp(float var0, float var1, float var2) {
      if (Float.isFinite(var0) && Float.isFinite(var1)) {
         return var0 + (var1 - var0) * var2;
      } else {
         return Float.isFinite(var1) ? var1 : 0.0F;
      }
   }

   private static float wrap(float var0) {
      float var1 = (var0 + (float) Math.PI) % (float) (Math.PI * 2);
      if (var1 < 0.0F) {
         var1 += (float) (Math.PI * 2);
      }

      return var1 - (float) Math.PI;
   }

   private static final class PartFade {
      float baseXRot;
      float baseYRot;
      float baseZRot;
      float baseX;
      float baseY;
      float baseZ;
      float poseXRot;
      float poseYRot;
      float poseZRot;
      float poseX;
      float poseY;
      float poseZ;
      float outXRot;
      float outYRot;
      float outZRot;
      float outX;
      float outY;
      float outZ;
      boolean baseIsLive = true;
      boolean posed;
      long posedFrame = -1L;
      boolean blendsPosition;
      float weight;
      long frame = -1L;
      float sourceWeight = Float.NaN;
      boolean selfBlended;
      float handoverXRot;
      float handoverYRot;
      float handoverZRot;
      float handoverX;
      float handoverY;
      float handoverZ;
      float handover = 1.0F;
   }
}
