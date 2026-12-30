package com.flpv.client.atmo;

import com.flpv.atmo.FLPVAtmosphereServer;
import com.flpv.client.FLPVBuildMode;
import com.flpv.client.face.FLPVFaceClient;
import com.flpv.optics.client.OpticClient;
import com.fpsvo.client.SvoClient;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVAtmosphere {
   private static final boolean DISABLED = !"true".equalsIgnoreCase(System.getProperty("flpv.atmosphere"));
   private static final float SUN_SCALE = 1.65F;
   private static final float SUN_LOW_EXTRA = 0.22F;
   static final float SUN_BRIGHTNESS = 0.7F;
   private static final ResourceLocation SUN = new ResourceLocation("textures/environment/sun.png");
   private static final ResourceLocation GLOW = new ResourceLocation("flpv", "atmosphere/sun_glow");
   private static DynamicTexture glow;
   private static int mode = 0;
   private static long serverOffset;
   private static float storm;
   private static float stormBefore;
   private static float moistTarget;
   private static float moist;
   private static float moistBefore;
   private static FLPVAtmosphere.StormWind wind;
   private static Method irisInUse;
   private static Object irisApi;
   private static boolean testOff;
   private static float forced = -1.0F;
   private static float lastSunX;
   private static float lastSunY;
   private static float lastSunVisible;
   private static float testMoist = -1.0F;
   private static boolean irisLooked;
   private static final FLPVAtmosphere.StormWind[] winds = new FLPVAtmosphere.StormWind[2];
   private static final int[] LIGHT_COUNT = new int[1];
   private static float indoorSmooth;
   private static long indoorStamp;
   private static float indoorForced = -1.0F;

   public static void testOff(boolean var0) {
      testOff = var0;
   }

   private FLPVAtmosphere() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         mode = var1.readByte();
      } else if (var0 == 2) {
         serverOffset = var1.readLong() - System.currentTimeMillis();
      } else if (var0 == 3) {
         moistTarget = Mth.clamp(var1.readFloat(), 0.0F, 1.0F);
      }
   }

   public static void testMoisture(float var0) {
      testMoist = var0;
      if (var0 >= 0.0F) {
         moist = var0;
         moistBefore = var0;
      }
   }

   public static float testMoisture() {
      return moist;
   }

   private static float wetNow(float var0) {
      return Mth.lerp(var0, moistBefore, moist);
   }

   public static void testForce(float var0) {
      forced = var0;
      if (var0 >= 0.0F) {
         storm = var0;
         stormBefore = var0;
      }
   }

   public static float testStorm() {
      return storm;
   }

   public static float stormStrength() {
      return DISABLED ? SvoClient.stormShare() : storm;
   }

   public static float[] testSun() {
      return new float[]{lastSunX, lastSunY, lastSunVisible};
   }

   public static float scheduledNow() {
      return FLPVAtmosphereServer.scheduled(FLPVAtmosphereServer.realTick(System.currentTimeMillis() + serverOffset));
   }

   private static float smooth(float var0, float var1, float var2) {
      float var3 = Mth.clamp((var2 - var0) / (var1 - var0), 0.0F, 1.0F);
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   static float sunHeight(ClientLevel var0, float var1) {
      return Mth.cos(var0.getTimeOfDay(var1) * (float) (Math.PI * 2));
   }

   private static float day(float var0) {
      return smooth(-0.08F, 0.22F, var0);
   }

   private static float night(float var0) {
      return 1.0F - smooth(-0.34F, 0.02F, var0);
   }

   private static float stormNow(float var0) {
      return Mth.lerp(var0, stormBefore, storm);
   }

   private static boolean active(Minecraft var0) {
      if (DISABLED || testOff || var0.level == null || var0.level.dimension() != Level.OVERWORLD) {
         return false;
      } else {
         return FLPVBuildMode.active ? false : !shaderPack();
      }
   }

   static boolean shaderPackActive() {
      return shaderPack();
   }

   private static boolean stormOnly(Minecraft var0) {
      if (DISABLED || testOff || var0.level == null || var0.level.dimension() != Level.OVERWORLD) {
         return false;
      } else {
         return FLPVBuildMode.active ? false : FLPVShaders.packMode();
      }
   }

   private static boolean shaderPack() {
      if (irisLooked && irisInUse == null) {
         return false;
      } else {
         try {
            if (irisInUse == null) {
               irisLooked = true;
               Class var0 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               irisApi = var0.getMethod("getInstance").invoke(null);
               irisInUse = var0.getMethod("isShaderPackInUse");
            }

            return (Boolean)irisInUse.invoke(irisApi);
         } catch (Throwable var1) {
            return false;
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         stormBefore = storm;
         moistBefore = moist;
         float var2 = testMoist >= 0.0F ? testMoist : (var1.level == null ? 0.0F : Math.max(moistTarget, var1.level.getRainLevel(1.0F) * 0.9F));
         moist = moist + (var2 - moist) * 0.03F;
         if (Math.abs(var2 - moist) < 0.002F) {
            moist = var2;
         }

         if (var1.level == null || !active(var1) && !stormOnly(var1)) {
            storm = storm + (0.0F - storm) * 0.1F;
            if (storm < 0.001F) {
               storm = 0.0F;
            }
         } else {
            float var4 = 0.02F;
            float var3;
            if (forced >= 0.0F) {
               var3 = forced;
            } else if (var1.level.getRainLevel(1.0F) > 0.3F) {
               var3 = 0.0F;
            } else if (mode == 1) {
               var3 = 1.0F;
               var4 = 0.006F;
            } else if (mode == 2) {
               var3 = 0.0F;
               var4 = 0.006F;
            } else {
               var3 = scheduledNow();
            }

            storm = storm + (var3 - storm) * var4;
            if (Math.abs(var3 - storm) < 0.002F) {
               storm = var3;
            }

            if (!var1.isPaused() && var1.player != null) {
               sand(var1);
               wind(var1);
               breath(var1);
            }
         }
      }
   }

   private static void sand(Minecraft var0) {
      if (!(storm < 0.12F)) {
         RandomSource var1 = var0.level.random;
         Vec3 var2 = var0.gameRenderer.getMainCamera().getPosition();
         int var3 = (int)(storm * 7.0F);

         for (int var4 = 0; var4 < var3; var4++) {
            double var5 = var2.x + (var1.nextDouble() - 0.5) * 30.0;
            double var7 = var2.y + (var1.nextDouble() - 0.35) * 9.0;
            double var9 = var2.z + (var1.nextDouble() - 0.5) * 30.0;
            double var11 = 0.35 + var1.nextDouble() * 0.4;
            Particle var13 = var0.particleEngine.createParticle(ParticleTypes.WHITE_ASH, var5, var7, var9, 0.8 * var11, (var1.nextDouble() - 0.5) * 0.04, 0.45 * var11);
            if (var13 != null) {
               var13.scale(0.55F);
               var13.setColor(0.82F, 0.5F, 0.22F);
               var13.setLifetime(18 + var1.nextInt(14));
               var0.particleEngine.add(var13);
            }
         }

         if (!indoors(var0) && !(storm < 0.25F) && !(var1.nextFloat() > storm * 0.6F)) {
            Vec3 var14 = new Vec3(var0.gameRenderer.getMainCamera().getLookVector());
            double var15 = var2.x + var14.x * 1.1 + (var1.nextDouble() - 0.5) * 1.2;
            double var16 = var2.y + var14.y * 1.1 + (var1.nextDouble() - 0.5) * 0.9;
            double var17 = var2.z + var14.z * 1.1 + (var1.nextDouble() - 0.5) * 1.2;
            Particle var18 = var0.particleEngine
               .createParticle(
                  ParticleTypes.WHITE_ASH, var15, var16, var17, 0.22 + var1.nextDouble() * 0.12, (var1.nextDouble() - 0.5) * 0.02, 0.12 + var1.nextDouble() * 0.08
               );
            if (var18 != null) {
               var18.scale(0.16F);
               var18.setColor(0.86F, 0.58F, 0.28F);
               var18.setLifetime(6 + var1.nextInt(6));
               var0.particleEngine.add(var18);
            }
         }
      }
   }

   private static boolean indoors(Minecraft var0) {
      return var0.player == null || var0.level == null || !var0.level.canSeeSky(BlockPos.containing(var0.player.getEyePosition()));
   }

   private static float windVolume(FLPVAtmosphere.StormWind var0) {
      return var0.base * storm * (var0.inside ? 0.6F : 1.0F);
   }

   private static void wind(Minecraft var0) {
      boolean var1 = indoors(var0);
      if (storm > 0.04F) {
         for (int var2 = 0; var2 < 2; var2++) {
            if (winds[var2] == null || winds[var2].isStopped()) {
               winds[var2] = new FLPVAtmosphere.StormWind(
                  var2 == 0 ? SoundEvents.ELYTRA_FLYING : (SoundEvent)SoundEvents.AMBIENT_BASALT_DELTAS_LOOP.value(), var2 == 0 ? 0.6F : 0.7F, var2 == 0 ? 0.62F : 0.55F
               );
               var0.getSoundManager().play(winds[var2]);
            } else if (var0.player != null && var0.player.tickCount % 20 == 0 && !var0.getSoundManager().isActive(winds[var2])) {
               var0.getSoundManager().play(winds[var2]);
            }

            winds[var2].inside = var1;
         }
      }
   }

   public static float[] testWind() {
      Minecraft var0 = Minecraft.getInstance();
      boolean var1 = winds[0] != null && var0.getSoundManager().isActive(winds[0]);
      return new float[]{
         winds[0] == null ? -1.0F : winds[0].getVolume(),
         winds[1] == null ? -1.0F : winds[1].getVolume(),
         var0.level != null && indoors(var0) ? 1.0F : 0.0F,
         var1 ? 1.0F : 0.0F,
         winds[0] == null ? -1.0F : windVolume(winds[0]),
         storm
      };
   }

   public static String testWindInfo() {
      Minecraft var0 = Minecraft.getInstance();
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var2 < 2; var2++) {
         FLPVAtmosphere.StormWind var3 = winds[var2];
         if (var3 == null) {
            var1.append("[").append(var2).append(": none] ");
         } else {
            var1.append("[")
               .append(var2)
               .append(": ")
               .append(var3.getLocation())
               .append(" known=")
               .append(var0.getSoundManager().getSoundEvent(var3.getLocation()) != null)
               .append(" sound=")
               .append(var3.getSound() == null ? "null" : var3.getSound().getLocation())
               .append(" stopped=")
               .append(var3.isStopped())
               .append(" vol=")
               .append(var3.getVolume())
               .append(" canPlay=")
               .append(var3.canPlaySound())
               .append(" active=")
               .append(var0.getSoundManager().isActive(var3))
               .append("] ");
         }
      }

      return var1.toString();
   }

   private static void breath(Minecraft var0) {
      if (var0.level != null && var0.player != null) {
         float var1 = sunHeight(var0.level, 1.0F);
         if (!(night(var1) < 0.55F) && !(storm > 0.2F) && !(var0.level.getRainLevel(1.0F) > 0.3F)) {
            for (AbstractClientPlayer var3 : var0.level.players()) {
               if (!var3.isInvisible() && !var3.isSpectator() && !(var3.distanceToSqr(var0.player) > 576.0) && (var3.tickCount + var3.getId() * 13) % 85 == 0) {
                  boolean var4 = var3 == var0.player && var0.options.getCameraType().isFirstPerson();
                  if (!var4 || FLPVFaceClient.showBeforeEyes(var0)) {
                     Vec3 var5 = Vec3.directionFromRotation(var3.getXRot(), var3.yHeadRot);
                     Vec3 var6 = var3.getEyePosition().add(var5.scale(var4 ? 0.3 : 0.28)).add(0.0, var4 ? -0.2 : -0.16, 0.0);

                     for (int var7 = 0; var7 < 2; var7++) {
                        Particle var8 = var0.particleEngine
                           .createParticle(
                              ParticleTypes.SMOKE,
                              var6.x,
                              var6.y,
                              var6.z,
                              var5.x * 0.012 + (var0.level.random.nextDouble() - 0.5) * 0.006,
                              0.004,
                              var5.z * 0.012 + (var0.level.random.nextDouble() - 0.5) * 0.006
                           );
                        if (var8 != null) {
                           var8.scale(0.16F);
                           var8.setColor(0.95F, 0.97F, 1.0F);
                           var8.setLifetime(14 + var0.level.random.nextInt(8));
                           var0.particleEngine.add(var8);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void fogColor(ComputeFogColor var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active(var1)) {
         float var2 = (float)var0.getPartialTick();
         float var3 = sunHeight(var1.level, var2);
         float var4 = day(var3);
         float var5 = night(var3);
         float var6 = stormNow(var2);
         float var7 = var0.getRed();
         float var8 = var0.getGreen();
         float var9 = var0.getBlue();
         float var10 = wetNow(var2);
         if (var10 > 0.002F) {
            float var11 = 0.3F + 0.7F * var4;
            float var12 = Mth.clamp(var10 * 1.1F, 0.0F, 1.0F) * 0.9F;
            var7 = Mth.lerp(var12, var7, 0.68F * var11);
            var8 = Mth.lerp(var12, var8, 0.73F * var11);
            var9 = Mth.lerp(var12, var9, 0.77F * var11);
         }

         float var23 = var4 * (1.0F - var6) * 0.41F * (1.0F - var10 * 0.85F);
         var7 = Mth.lerp(var23, var7, 0.92F);
         var8 = Mth.lerp(var23, var8, 0.8F);
         var9 = Mth.lerp(var23, var9, 0.62F);
         float var24 = var5 * (1.0F - var6) * 0.5F;
         var7 = Mth.lerp(var24, var7, 0.04F);
         var8 = Mth.lerp(var24, var8, 0.06F);
         var9 = Mth.lerp(var24, var9, 0.11F);
         float var13 = 0.25F + 0.75F * var4;
         var7 = Mth.lerp(var6, var7, 0.8F * var13);
         var8 = Mth.lerp(var6, var8, 0.44F * var13);
         var9 = Mth.lerp(var6, var9, 0.14F * var13);
         var0.setRed(var7);
         var0.setGreen(var8);
         var0.setBlue(var9);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void fog(RenderFog var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active(var1) && var0.getMode() == FogMode.FOG_TERRAIN && var0.getType() == FogType.NONE) {
         float var2 = stormNow((float)var0.getPartialTick());
         float var3 = wetNow((float)var0.getPartialTick());
         if (!(var2 < 0.01F) || !(var3 < 0.01F)) {
            float var4 = var0.getNearPlaneDistance();
            float var5 = var0.getFarPlaneDistance();
            if (var3 >= 0.01F) {
               float var6 = var3 * var3 * (3.0F - 2.0F * var3);
               var4 = Mth.lerp(var6, var4, 0.0F);
               var5 = Mth.lerp(var6, var5, Math.min(var5, 62.0F));
            }

            if (var2 >= 0.01F) {
               var4 = Mth.lerp(var2, var4, 0.0F);
               var5 = Mth.lerp(var2, var5, Math.min(var5, 52.0F));
            }

            float var7 = OpticClient.zoom();
            if (var7 > 1.001F) {
               var5 = Math.min(var0.getFarPlaneDistance(), var5 * var7);
            }

            var0.setNearPlaneDistance(var4);
            var0.setFarPlaneDistance(var5);
            var0.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void level(RenderLevelStageEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0.getStage() == Stage.AFTER_SKY) {
         if (active(var1)) {
            sun(var1, var0);
         }
      } else if (var0.getStage() == Stage.AFTER_LEVEL && FLPVShaders.enabled() && !AtmoPost.broken()) {
         worldPasses(var1, var0);
      }
   }

   public static void afterHand(float var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (active(var1) && FLPVShaders.enabled() && !AtmoPost.broken() && var1.level != null) {
         float var2 = sunHeight(var1.level, var0);
         AtmoPost.applyHand(
            var1, var0, new AtmoPost.HandLook(stormNow(var0), day(var2), night(var2) * (1.0F - (indoorForced >= 0.0F ? indoorForced : indoorSmooth)))
         );
      }
   }

   private static void sun(Minecraft var0, RenderLevelStageEvent var1) {
      ClientLevel var2 = var0.level;
      float var3 = var1.getPartialTick();
      float var4 = sunHeight(var2, var3);
      float var5 = stormNow(var3);
      float var6 = 1.0F - var2.getRainLevel(var3);
      float var7 = smooth(-0.12F, 0.12F, var4);
      float var8 = var7 * var6 * (1.0F - var5 * 0.92F) * 0.7F;
      if (!(var8 < 0.01F)) {
         if (glow == null) {
            makeGlow(var0);
         }

         PoseStack var9 = var1.getPoseStack();
         var9.pushPose();
         var9.mulPose(Axis.YP.rotationDegrees(-90.0F));
         var9.mulPose(Axis.XP.rotationDegrees(var2.getTimeOfDay(var3) * 360.0F));
         Matrix4f var10 = var9.last().pose();
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ONE, DestFactor.ZERO);
         RenderSystem.depthMask(false);
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         float var11 = 1.0F - smooth(0.1F, 0.6F, var4);
         float var12 = 1.65F * (1.0F + 0.22F * var11);
         RenderSystem.setShaderTexture(0, GLOW);
         RenderSystem.setShaderColor(1.0F, Mth.lerp(var11, 0.78F, 0.5F), Mth.lerp(var11, 0.5F, 0.2F), var8 * 0.3F);
         quad(var10, 125.0F * (var12 / 1.65F));
         RenderSystem.setShaderTexture(0, SUN);
         RenderSystem.setShaderColor(1.0F, Mth.lerp(var11, 0.95F, 0.7F), Mth.lerp(var11, 0.84F, 0.44F), var8);
         quad(var10, 30.0F * var12);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.depthMask(true);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         var9.popPose();
      }
   }

   private static void quad(Matrix4f var0, float var1) {
      BufferBuilder var2 = Tesselator.getInstance().getBuilder();
      var2.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var2.vertex(var0, -var1, 100.0F, -var1).uv(0.0F, 0.0F).endVertex();
      var2.vertex(var0, var1, 100.0F, -var1).uv(1.0F, 0.0F).endVertex();
      var2.vertex(var0, var1, 100.0F, var1).uv(1.0F, 1.0F).endVertex();
      var2.vertex(var0, -var1, 100.0F, var1).uv(0.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(var2.end());
   }

   private static void makeGlow(Minecraft var0) {
      NativeImage var1 = new NativeImage(Format.RGBA, 64, 64, false);

      for (int var2 = 0; var2 < 64; var2++) {
         for (int var3 = 0; var3 < 64; var3++) {
            float var4 = (var3 + 0.5F - 32.0F) / 32.0F;
            float var5 = (var2 + 0.5F - 32.0F) / 32.0F;
            float var6 = Mth.sqrt(var4 * var4 + var5 * var5);
            float var7 = Mth.clamp(1.0F - var6, 0.0F, 1.0F);
            var7 = var7 * var7 * (float)Math.exp(-var6 * 2.2F);
            int var8 = (int)(var7 * 255.0F);
            var1.setPixelRGBA(var3, var2, var8 << 24 | 16777215);
         }
      }

      glow = new DynamicTexture(var1);
      var0.getTextureManager().register(GLOW, glow);
      glow.setFilter(true, false);
   }

   private static void worldPasses(Minecraft var0, RenderLevelStageEvent var1) {
      boolean var2 = active(var0);
      boolean var3 = !var2 && stormOnly(var0);
      float var4 = var1.getPartialTick();
      if (var3 && stormNow(var4) < 0.003F) {
         var3 = false;
      }

      int var5 = FLPVShaders.quality() != 0 && !shaderPack() && !FLPVBuildMode.active ? FLPVShaders.quality() - 1 : -1;
      int[] var6 = LIGHT_COUNT;
      float[] var7 = FLPVBuildMode.active ? null : FLPVGlowLights.frame(var1.getCamera(), shaderPack() ? 0.75F : 1.0F, var6);
      if (var2 || var3 || var5 >= 0 || var7 != null) {
         boolean var8 = false;
         if (var2 || var3 || var5 >= 0) {
            AtmoPost.Look var9 = !var2 && !var3 ? null : look(var0, var1, var3);
            var8 = AtmoPost.world(var0, var4, var9, var5);
         }

         if (var7 != null) {
            Matrix4f var10 = RenderSystem.getProjectionMatrix();
            AtmoPost.lights(var0, var4, var7, var6[0], 1.0F / var10.m00(), 1.0F / var10.m11(), var0.gameRenderer.getDepthFar(), var8);
         }
      }
   }

   private static AtmoPost.Look look(Minecraft var0, RenderLevelStageEvent var1, boolean var2) {
      ClientLevel var3 = var0.level;
      float var4 = var1.getPartialTick();
      float var5 = sunHeight(var3, var4);
      float var6 = day(var5);
      float var7 = night(var5);
      float var8 = stormNow(var4);
      float var9 = var3.getTimeOfDay(var4) * (float) (Math.PI * 2);
      float var10 = -Mth.sin(var9);
      float var11 = Mth.cos(var9);
      Camera var12 = var1.getCamera();
      Vector3f var13 = var12.getLookVector();
      Vector3f var14 = var12.getLeftVector();
      Vector3f var15 = var12.getUpVector();
      float var16 = var10 * var13.x() + var11 * var13.y();
      Matrix4f var17 = RenderSystem.getProjectionMatrix();
      float var18 = 0.5F;
      float var19 = 0.5F;
      float var20 = 0.0F;
      if (var16 > 0.02F && !var2) {
         var18 = 0.5F - (var10 * var14.x() + var11 * var14.y()) / var16 * var17.m00() * 0.5F;
         var19 = 0.5F + (var10 * var15.x() + var11 * var15.y()) / var16 * var17.m11() * 0.5F;
         var20 = 1.0F;
      }

      lastSunX = var18;
      lastSunY = var19;
      lastSunVisible = var20;
      return new AtmoPost.Look(
         var8, var6, var7, var18, var19, var20, 0.05F, var0.gameRenderer.getDepthFar(), Util.getMillis() / 1000.0, var2 ? 1.0F : 0.0F, indoorNow(var3, var12)
      );
   }

   static void forceIndoorForTests(float var0) {
      indoorForced = var0;
   }

   private static float indoorNow(ClientLevel var0, Camera var1) {
      if (indoorForced >= 0.0F) {
         return indoorForced;
      } else {
         long var2 = Util.getMillis();
         float var4 = 1.0F - Mth.clamp(var0.getBrightness(LightLayer.SKY, var1.getBlockPosition()) / 15.0F, 0.0F, 1.0F);
         float var5 = indoorStamp == 0L ? 1000.0F : Math.min(1000.0F, (float)(var2 - indoorStamp));
         indoorStamp = var2;
         indoorSmooth = indoorSmooth + (var4 - indoorSmooth) * Math.min(1.0F, var5 / 450.0F);
         return indoorSmooth;
      }
   }

   @SubscribeEvent
   public static void loggedOut(LoggingOut var0) {
      mode = 0;
      storm = 0.0F;
      stormBefore = 0.0F;
      moistTarget = 0.0F;
      moist = 0.0F;
      moistBefore = 0.0F;
      testMoist = -1.0F;
      forced = -1.0F;
      winds[0] = null;
      winds[1] = null;
      AtmoPost.release();
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Reload {
      @SubscribeEvent
      public static void listeners(RegisterClientReloadListenersEvent var0) {
         var0.registerReloadListener((ResourceManagerReloadListener)var0x -> {
            AtmoPost.release();
            FLPVAtmosphere.glow = null;
         });
      }
   }

   private static final class StormWind extends AbstractTickableSoundInstance {
      final float base;
      final float basePitch;
      boolean inside;
      private float level;

      StormWind(SoundEvent var1, float var2, float var3) {
         super(var1, SoundSource.AMBIENT, RandomSource.create());
         this.base = var2;
         this.basePitch = var3;
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.volume = 0.0F;
         this.pitch = var3;
      }

      public void tick() {
         if (FLPVAtmosphere.storm < 0.02F) {
            this.stop();
         } else {
            float var1 = FLPVAtmosphere.windVolume(this);
            this.level = this.level + (var1 - this.level) * 0.08F;
            this.volume = Math.min(1.0F, this.level);
            this.pitch = this.basePitch * (this.inside ? 0.82F : 1.0F);
         }
      }

      public boolean canStartSilent() {
         return true;
      }
   }
}
