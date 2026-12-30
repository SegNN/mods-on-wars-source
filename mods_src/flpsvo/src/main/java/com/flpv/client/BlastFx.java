package com.flpv.client;

import com.flpv.blast.BlastFxS2CPacket;
import com.flpv.client.render.FLPVLateRenderAccess;
import com.flpv.face.HeartRace;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BlastFx {
   private static final List<BlastFx.Pending> SOUNDS = new ArrayList<>();
   private static final List<BlastFx.Glow> GLOWS = new ArrayList<>();
   private static final List<BlastFx.Far> FARS = new ArrayList<>();
   private static final long FAR_LIFE = 9000L;
   private static final RandomSource RANDOM = RandomSource.create();
   private static int heartTicks;
   private static int nextBeat;
   private static long beatAt;
   private static final float[] RING = new float[]{0.0F, 0.22F, 0.45F, 0.68F, 0.86F, 1.0F};
   private static final int SIDES = 28;
   private static final float[] COS = new float[29];
   private static final float[] SIN = new float[29];
   private static final float[] FADE = new float[RING.length];

   private BlastFx() {
   }

   public static float beat() {
      return Math.max(0.0F, 1.0F - (float)(System.currentTimeMillis() - beatAt) / 330.0F);
   }

   public static void receive(BlastFxS2CPacket var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         Vec3 var2 = var1.player.getEyePosition();
         double var3 = Math.sqrt(var2.distanceToSqr(var0.x(), var0.y(), var0.z()));
         float var5 = Math.max(1.0F, var0.radius());
         boolean var6 = var0.kind() == 1;
         long var7 = System.currentTimeMillis();
         synchronized (GLOWS) {
            if (GLOWS.size() < 24) {
               GLOWS.add(new BlastFx.Glow(var0.x(), var0.y() + 1.0F, var0.z(), var5 * (var6 ? 3.6F : 2.6F), var7));
            }
         }

         double var22 = Math.min(var1.options.getEffectiveRenderDistance() * 16.0 * 0.6, 96.0);
         if (var3 > var22) {
            synchronized (FARS) {
               if (FARS.size() >= 16) {
                  FARS.remove(0);
               }

               FARS.add(new BlastFx.Far(var0.x(), var0.y(), var0.z(), var5 * (var6 ? 1.4F : 1.0F), var7, RANDOM.nextInt()));
            }
         }

         if (!var6) {
            String var23 = var5 < 2.6F ? "mini" : (var5 < 5.5F ? "" : (var5 < 9.0F ? "huge." : "epic."));
            String var12 = var3 < 60.0 ? "close" : (var3 < 320.0 ? "far" : "veryfar");
            String var13 = var23.equals("mini") ? (var3 < 60.0 ? "blastfx.mini" : "blastfx." + var12) : "blastfx." + var23 + var12;
            float var14 = (float)Mth.clamp(var3 < 60.0 ? 1.0 : (var3 < 320.0 ? 1.0 - (var3 - 60.0) / 400.0 : 0.55 - (var3 - 320.0) / 2200.0), 0.12, 1.0)
               * Mth.clamp(var5 / 4.0F, 0.5F, 1.4F);
            long var15 = (long)(var3 / 343.0 * 1000.0);
            synchronized (SOUNDS) {
               if (SOUNDS.size() < 32) {
                  SOUNDS.add(
                     new BlastFx.Pending(
                        var7 + var15,
                        new ResourceLocation("flpv", var13),
                        var0.x(),
                        var0.y(),
                        var0.z(),
                        Math.min(1.0F, var14),
                        0.92F + RANDOM.nextFloat() * 0.16F
                     )
                  );
               }
            }
         }

         float var24 = (float)(var3 * 8.0 / Math.max(1.0F, var5 * (var6 ? 1.5F : 1.0F)));
         if (var24 < 350.0F) {
            FLPVConcussionFX.triggerBlastShake(var24);
         }

         double var25 = Mth.clamp(12.5 * var5, 30.0, 80.0) * (var6 ? 1.3 : 1.0);
         if (var3 < var25) {
            float var26 = (float)Math.pow(1.0 - var3 / var25, 1.2);
            if (var26 > 0.06F) {
               FLPVConcussionFX.apply(var26);
               heartTicks = Math.max(heartTicks, Math.round(60.0F + 140.0F * var26));
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            long var10 = System.currentTimeMillis();
            synchronized (SOUNDS) {
               Iterator var5 = SOUNDS.iterator();

               while (var5.hasNext()) {
                  BlastFx.Pending var6 = (BlastFx.Pending)var5.next();
                  if (var6.at <= var10) {
                     var5.remove();
                     var1.getSoundManager()
                        .play(
                           new SimpleSoundInstance(
                              var6.sound, SoundSource.BLOCKS, var6.volume, var6.pitch, RANDOM, false, 0, Attenuation.NONE, var6.x, var6.y, var6.z, false
                           )
                        );
                  }
               }
            }

            boolean var11 = var1.player.isAlive() && var1.player.getHealth() <= var1.player.getMaxHealth() * 0.3F;
            boolean var12 = var1.player.isAlive() && !var1.isPaused() && HeartRace.on(var1.player);
            if (heartTicks > 0) {
               heartTicks--;
            }

            if ((heartTicks > 0 || var11 || var12) && --nextBeat <= 0) {
               beatAt = var10;
               float var13 = heartTicks > 0 ? Math.min(1.0F, heartTicks / 120.0F) : 0.0F;
               nextBeat = var12 ? 10 : (heartTicks > 0 ? 13 : 18);
               var1.getSoundManager()
                  .play(
                     SimpleSoundInstance.forUI(
                        SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "blastfx.heartbeat")),
                        var12 ? 1.12F : 1.0F,
                        0.35F + 0.5F * Math.max(var13, !var11 && !var12 ? 0.0F : 0.5F)
                     )
                  );
            }
         } else {
            synchronized (SOUNDS) {
               SOUNDS.clear();
            }

            heartTicks = 0;
         }
      }
   }

   public static List<double[]> lights() {
      long var0 = System.currentTimeMillis();
      ArrayList var2 = new ArrayList();
      synchronized (GLOWS) {
         for (BlastFx.Glow var5 : GLOWS) {
            float var6 = 1.0F - (float)(var0 - var5.at) / 700.0F;
            if (!(var6 <= 0.0F)) {
               var2.add(new double[]{var5.x, var5.y, var5.z, var5.size * 3.0, 1.6 * var6, 0.85 * var6, 0.35 * var6, 1.0 * var6});
            }
         }

         return var2;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         long var1 = System.currentTimeMillis();
         ArrayList var3;
         synchronized (GLOWS) {
            GLOWS.removeIf(var2 -> var1 - var2.at > 900L);
            if (GLOWS.isEmpty()) {
               return;
            }

            var3 = new ArrayList<>(GLOWS);
         }

         Camera var28 = var0.getCamera();
         Vec3 var5 = var28.getPosition();
         Vector3f var6 = var28.getLeftVector();
         Vector3f var7 = var28.getUpVector();
         PoseStack var8 = FLPVLateRenderAccess.viewPose(var0);
         BufferSource var9 = Minecraft.getInstance().renderBuffers().bufferSource();
         VertexConsumer var10 = var9.getBuffer(BlastRenderTypes.GLOW);
         Matrix4f var11 = var8.last().pose();

         for (BlastFx.Glow var13 : (List<BlastFx.Glow>)var3) {
            float var14 = (float)(var1 - var13.at) / 900.0F;
            float var15 = var14 < 0.08F ? var14 / 0.08F : (float)Math.pow(1.0F - (var14 - 0.08F) / 0.92F, 2.0);
            if (!(var15 <= 0.0F)) {
               float var16 = (float)(var13.x - var5.x);
               float var17 = (float)(var13.y - var5.y);
               float var18 = (float)(var13.z - var5.z);
               float var19 = (float)Math.sqrt(var16 * var16 + var17 * var17 + var18 * var18);
               float var20 = Math.max(var13.size, var19 * 0.035F) * (0.8F + 0.4F * var15);
               float var21 = Minecraft.getInstance().gameRenderer.getRenderDistance() * 0.9F;
               if (var19 > var21 && var19 > 1.0F) {
                  float var22 = var21 / var19;
                  var16 *= var22;
                  var17 *= var22;
                  var18 *= var22;
                  var20 *= var22;
               }

               disc(var10, var11, var16, var17, var18, var6, var7, var20, var15);
            }
         }

         Object var29 = FLPVLateRenderAccess.begin(var0);

         try {
            var9.endBatch(BlastRenderTypes.GLOW);
         } finally {
            FLPVLateRenderAccess.end(var29);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void renderFar(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_LEVEL) {
         long var1 = System.currentTimeMillis();
         ArrayList var3;
         synchronized (FARS) {
            FARS.removeIf(var2 -> var1 - var2.at > 9000L);
            if (FARS.isEmpty()) {
               return;
            }

            var3 = new ArrayList<>(FARS);
         }

         Camera var38 = var0.getCamera();
         Vec3 var5 = var38.getPosition();
         Vector3f var6 = var38.getLeftVector();
         Vector3f var7 = var38.getUpVector();
         PoseStack var8 = FLPVLateRenderAccess.viewPose(var0);
         Matrix4f var9 = var8.last().pose();
         BufferSource var10 = Minecraft.getInstance().renderBuffers().bufferSource();
         float var11 = Minecraft.getInstance().gameRenderer.getRenderDistance() * 0.9F;
         Object var12 = FLPVLateRenderAccess.begin(var0);

         try {
            VertexConsumer var13 = var10.getBuffer(BlastRenderTypes.FAR_SMOKE);
            float var14 = Minecraft.getInstance().level == null
               ? 1.0F
               : 0.12F + 0.88F * Mth.clamp((Minecraft.getInstance().level.getSkyDarken(var0.getPartialTick()) - 0.2F) / 0.8F, 0.0F, 1.0F);

            for (BlastFx.Far var16 : (List<BlastFx.Far>)var3) {
               float var17 = (float)(var1 - var16.at) / 9000.0F;
               float var18 = (float)(var16.x - var5.x);
               float var19 = (float)(var16.y - var5.y);
               float var20 = (float)(var16.z - var5.z);
               float var21 = (float)Math.sqrt(var18 * var18 + var19 * var19 + var20 * var20);
               float var22 = var21 > var11 && var21 > 1.0F ? var11 / var21 : 1.0F;
               float var23 = Math.max(var16.r * 3.0F, var21 * 0.02F);
               RandomSource var24 = RandomSource.create(var16.seed);

               for (int var25 = 0; var25 < 7; var25++) {
                  float var26 = Mth.clamp(var17 * 1.4F - var25 * 0.05F, 0.0F, 1.0F);
                  if (!(var26 <= 0.0F)) {
                     float var27 = var23 * (0.4F + var25 * 0.75F) * (float)Math.sqrt(var26);
                     float var28 = var23 * (0.7F + 0.25F * var25) * (0.6F + 0.8F * var26);
                     float var29 = (var24.nextFloat() - 0.5F) * var23 * 0.8F * var26;
                     float var30 = (var24.nextFloat() - 0.5F) * var23 * 0.8F * var26;
                     float var31 = (1.0F - var17) * (1.0F - var17) * 0.6F * Math.min(1.0F, var26 * 4.0F);
                     int var32 = Math.round((95 + var24.nextInt(30)) * var14)
                        + Math.round(60.0F * (0.5F + 0.5F * var14) * Math.max(0.0F, 1.0F - var17 * 4.0F));
                     puff(
                        var13,
                        var9,
                        (var18 + var29) * var22,
                        (var19 + var27) * var22,
                        (var20 + var30) * var22,
                        var6,
                        var7,
                        var28 * var22,
                        var32,
                        Math.round(var31 * 255.0F)
                     );
                  }
               }
            }

            var10.endBatch(BlastRenderTypes.FAR_SMOKE);
            VertexConsumer var39 = var10.getBuffer(BlastRenderTypes.GLOW);

            for (BlastFx.Far var42 : (List<BlastFx.Far>)var3) {
               float var44 = (float)(var1 - var42.at) / 1500.0F;
               if (!(var44 >= 1.0F)) {
                  float var46 = (float)(var42.x - var5.x);
                  float var48 = (float)(var42.y - var5.y);
                  float var50 = (float)(var42.z - var5.z);
                  float var52 = (float)Math.sqrt(var46 * var46 + var48 * var48 + var50 * var50);
                  float var54 = var52 > var11 && var52 > 1.0F ? var11 / var52 : 1.0F;
                  float var56 = var44 < 0.1F ? var44 / 0.1F : (float)Math.pow(1.0F - (var44 - 0.1F) / 0.9F, 1.6);
                  float var58 = Math.max(var42.r * 1.8F, var52 * 0.02F) * (0.7F + 0.6F * Math.min(1.0F, var44 * 3.0F));
                  disc(var39, var9, var46 * var54, (var48 + var58 * 0.4F) * var54, var50 * var54, var6, var7, var58 * var54, var56);
               }
            }

            var10.endBatch(BlastRenderTypes.GLOW);
            VertexConsumer var41 = var10.getBuffer(BlastRenderTypes.FAR_FLASH);

            for (BlastFx.Far var45 : (List<BlastFx.Far>)var3) {
               float var47 = (float)(var1 - var45.at) / 900.0F;
               if (!(var47 >= 1.0F)) {
                  float var49 = (float)(var45.x - var5.x);
                  float var51 = (float)(var45.y - var5.y);
                  float var53 = (float)(var45.z - var5.z);
                  float var55 = (float)Math.sqrt(var49 * var49 + var51 * var51 + var53 * var53);
                  float var57 = var55 > var11 && var55 > 1.0F ? var11 / var55 : 1.0F;
                  float var59 = (var47 < 0.06F ? var47 / 0.06F : (float)Math.pow(1.0F - (var47 - 0.06F) / 0.94F, 2.0)) * 0.7F;
                  float var60 = Math.max(var45.r * 10.0F, var55 * 0.1F);
                  disc(var41, var9, var49 * var57, (var51 + var60 * 0.25F) * var57, var53 * var57, var6, var7, var60 * var57, var59);
               }
            }

            var10.endBatch(BlastRenderTypes.FAR_FLASH);
         } finally {
            FLPVLateRenderAccess.end(var12);
         }
      }
   }

   private static void spot(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, Vector3f var5, Vector3f var6, float var7, int var8, int var9, float var10
   ) {
      for (int var11 = 0; var11 + 1 < RING.length; var11++) {
         float var12 = RING[var11] * var7;
         float var13 = RING[var11 + 1] * var7;
         int var14 = mix(var8, var9, RING[var11]);
         int var15 = mix(var8, var9, RING[var11 + 1]);
         int var16 = Math.round(var10 * FADE[var11]);
         int var17 = Math.round(var10 * FADE[var11 + 1]);

         for (int var18 = 0; var18 < 28; var18++) {
            corner(var0, var1, var2, var3, var4, var5, var6, var12 * COS[var18], var12 * SIN[var18], var14, var16);
            corner(var0, var1, var2, var3, var4, var5, var6, var12 * COS[var18 + 1], var12 * SIN[var18 + 1], var14, var16);
            corner(var0, var1, var2, var3, var4, var5, var6, var13 * COS[var18 + 1], var13 * SIN[var18 + 1], var15, var17);
            corner(var0, var1, var2, var3, var4, var5, var6, var13 * COS[var18], var13 * SIN[var18], var15, var17);
         }
      }
   }

   private static void corner(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, Vector3f var5, Vector3f var6, float var7, float var8, int var9, int var10
   ) {
      var0.vertex(var1, var2 + var5.x() * var7 + var6.x() * var8, var3 + var5.y() * var7 + var6.y() * var8, var4 + var5.z() * var7 + var6.z() * var8)
         .color(var9 >> 16 & 0xFF, var9 >> 8 & 0xFF, var9 & 0xFF, var10)
         .endVertex();
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = Math.round((var0 >> 16 & 0xFF) + ((var1 >> 16 & 0xFF) - (var0 >> 16 & 0xFF)) * var2);
      int var4 = Math.round((var0 >> 8 & 0xFF) + ((var1 >> 8 & 0xFF) - (var0 >> 8 & 0xFF)) * var2);
      int var5 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
      return var3 << 16 | var4 << 8 | var5;
   }

   private static void puff(
      VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, Vector3f var5, Vector3f var6, float var7, int var8, int var9
   ) {
      int var10 = var8 << 16 | var8 << 8 | var8;
      spot(var0, var1, var2, var3, var4, var5, var6, var7, var10, var10, Math.min(255.0F, var9 * 1.15F));
   }

   public static int farCount() {
      synchronized (FARS) {
         return FARS.size();
      }
   }

   private static void disc(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, Vector3f var5, Vector3f var6, float var7, float var8) {
      spot(var0, var1, var2, var3, var4, var5, var6, var7, 16772286, 16742430, 255.0F * var8);
   }

   static {
      for (int var0 = 0; var0 <= 28; var0++) {
         COS[var0] = (float)Math.cos(var0 * Math.PI * 2.0 / 28.0);
         SIN[var0] = (float)Math.sin(var0 * Math.PI * 2.0 / 28.0);
      }

      float var2 = (float)Math.exp(-3.2);

      for (int var1 = 0; var1 < RING.length; var1++) {
         FADE[var1] = Math.max(0.0F, ((float)Math.exp(-3.2 * RING[var1] * RING[var1]) - var2) / (1.0F - var2));
      }
   }

   private record Far(float x, float y, float z, float r, long at, int seed) {
   }

   private record Glow(float x, float y, float z, float size, long at) {
   }

   private record Pending(long at, ResourceLocation sound, float x, float y, float z, float volume, float pitch) {
   }
}
